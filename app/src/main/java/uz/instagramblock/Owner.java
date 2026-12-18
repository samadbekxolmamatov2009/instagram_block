package uz.instagramblock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.UserManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * "Device Owner" (qurilma egasi) rejimi: ilova kompyuterdan bir marta
 * {@code adb shell dpm set-device-owner uz.instagramblock/.AdminReceiver} bilan shu rejimga o'tkaziladi.
 * Shunda bloklash yoqiq turganda Android'ning o'zi quyidagilarni taqiqlaydi:
 *  - Instagram ilovasini ochish (ilova "to'xtatilgan" bo'ladi; +5 daqiqada vaqtincha ochiladi);
 *  - Instagram Block va Instagram'ni o'chirib tashlash;
 *  - xavfsiz rejim (Safe mode), Sozlamalardan zavod sozlamalariga qaytarish;
 *  - dasturchi rejimi va USB orqali boshqarish (ADB);
 *  - yangi foydalanuvchi/mehmon qo'shish va ularga o'tish;
 *  - sana va vaqtni qo'lda o'zgartirish (+5 limitini aldamaslik uchun).
 * Device Owner bo'lmasa, bu sinfning hamma metodlari hech narsa qilmaydi.
 */
final class Owner {
    private static final String TAG = "InstagramBlock";

    /** Bloklanadigan ilovalar. */
    static final String[] INSTAGRAM = {
            "com.instagram.android", "com.instagram.lite", "com.instagram.layout", "com.instagram.boomerang"};

    private static final String RESTRICTION_DATE_TIME = "no_config_date_time"; // API 28
    private static final String RESTRICTION_USER_SWITCH = "no_user_switch";    // API 28

    /** Oxirgi qo'yilgan holat: o'zgarmagan bo'lsa, tizimga qayta murojaat qilmaymiz. */
    private static String lastKey;

    private Owner() {
    }

    static boolean isOwner(Context ctx) {
        DevicePolicyManager dpm = dpm(ctx);
        return dpm != null && dpm.isDeviceOwnerApp(ctx.getPackageName());
    }

    /** Joriy holatga (bloklash / +5 daqiqa) qarab barcha taqiqlarni qo'yadi yoki olib tashlaydi. */
    static void apply(Context ctx) {
        if (!isOwner(ctx)) return;
        Store store = new Store(ctx);
        boolean blocking = store.isBlocking();
        boolean suspend = blocking && !store.inGrace();
        List<String> installedNow = installedInstagram(ctx);
        String key = blocking + "|" + suspend + "|" + installedNow;
        if (key.equals(lastKey)) {
            scheduleGraceEnd(ctx, store);
            return;
        }
        try {
            DevicePolicyManager dpm = dpm(ctx);
            ComponentName admin = admin(ctx);
            for (String r : restrictions()) {
                if (blocking) dpm.addUserRestriction(admin, r);
                else dpm.clearUserRestriction(admin, r);
            }
            dpm.setUninstallBlocked(admin, ctx.getPackageName(), blocking);
            List<String> installed = installedNow;
            for (String p : installed) dpm.setUninstallBlocked(admin, p, blocking);
            if (!installed.isEmpty()) {
                dpm.setPackagesSuspended(admin, installed.toArray(new String[0]), suspend);
            }
            lastKey = key;
        } catch (RuntimeException e) {
            Log.w(TAG, "Device Owner taqiqlarini qo'yib bo'lmadi", e);
        }
        scheduleGraceEnd(ctx, store);
    }

    /** Bloklash o'chirilgandan keyin: Device Owner rejimini butunlay bekor qiladi (ilovani o'chirsa bo'ladi). */
    static void release(Context ctx) {
        if (!isOwner(ctx)) return;
        DevicePolicyManager dpm = dpm(ctx);
        ComponentName admin = admin(ctx);
        try {
            for (String r : restrictions()) dpm.clearUserRestriction(admin, r);
            dpm.setUninstallBlocked(admin, ctx.getPackageName(), false);
            List<String> installed = installedInstagram(ctx);
            for (String p : installed) dpm.setUninstallBlocked(admin, p, false);
            if (!installed.isEmpty()) dpm.setPackagesSuspended(admin, installed.toArray(new String[0]), false);
        } catch (RuntimeException e) {
            Log.w(TAG, "Taqiqlarni olib bo'lmadi", e);
        }
        lastKey = null;
        dpm.clearDeviceOwnerApp(ctx.getPackageName());
    }

    private static List<String> restrictions() {
        List<String> list = new ArrayList<>();
        list.add(UserManager.DISALLOW_SAFE_BOOT);
        list.add(UserManager.DISALLOW_FACTORY_RESET);
        list.add(UserManager.DISALLOW_DEBUGGING_FEATURES);
        list.add(UserManager.DISALLOW_ADD_USER);
        if (Build.VERSION.SDK_INT >= 28) {
            list.add(RESTRICTION_USER_SWITCH);
            list.add(RESTRICTION_DATE_TIME);
        }
        return list;
    }

    private static List<String> installedInstagram(Context ctx) {
        List<String> out = new ArrayList<>();
        PackageManager pm = ctx.getPackageManager();
        for (String p : INSTAGRAM) {
            try {
                pm.getPackageInfo(p, PackageManager.MATCH_UNINSTALLED_PACKAGES);
                out.add(p);
            } catch (PackageManager.NameNotFoundException ignored) {
                // o'rnatilmagan
            }
        }
        return out;
    }

    /** +5 daqiqa tugaganda Instagram'ni qayta to'xtatish uchun signal qo'yadi. */
    private static void scheduleGraceEnd(Context ctx, Store store) {
        long left = store.graceRemainingMs();
        if (left <= 0) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, GraceEndReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + left + 1000, pi);
    }

    static ComponentName admin(Context ctx) {
        return new ComponentName(ctx, AdminReceiver.class);
    }

    private static DevicePolicyManager dpm(Context ctx) {
        return (DevicePolicyManager) ctx.getSystemService(Context.DEVICE_POLICY_SERVICE);
    }
}
