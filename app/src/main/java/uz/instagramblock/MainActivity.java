package uz.instagramblock;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int MIN_LEN = 4;
    private static final int MAX_TRIES = 5;
    private static final long LOCKOUT_MS = 30_000;

    private Store store;
    private DevicePolicyManager dpm;
    private ComponentName admin;
    private LinearLayout content;

    private int wrongTries;
    private long lockedUntil;

    // Avtomatik sozlash: har bir ruxsat ilova ochilganda bir martadan so'raladi.
    private boolean askedAdmin;
    private boolean askedService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        admin = new ComponentName(this, AdminReceiver.class);
        // Birinchi ishga tushganda parol avtomatik o'rnatiladi.
        if (!store.hasPassword()) store.setPassword(Store.DEFAULT_PASSWORD);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F2F2F7"));
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int p = dp(20);
        content.setPadding(p, dp(28), p, p);
        scroll.addView(content);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Owner.apply(this);
        render();
        autoSetup();
        // Ilova jarayoni endi ishga tushgan bo'lsa, tizim xizmatni biroz kechroq ulaydi: holatni yangilaymiz.
        content.postDelayed(() -> {
            if (!isFinishing()) render();
        }, 1500);
    }

    // ---------------------------------------------------------------- UI

    private void render() {
        content.removeAllViews();
        TextView title = text("Instagram Block", 28, Color.parseColor("#1C1C1E"));
        title.setTypeface(Typeface.DEFAULT_BOLD);
        content.addView(title);

        renderMain();
    }

    /**
     * Ruxsatlarni o'zi so'raydi va ikkalasi berilgach bloklashni o'zi yoqadi.
     * Android ruxsatlarni foydalanuvchining tasdig'isiz berishga yo'l qo'ymaydi, shuning uchun
     * har biri uchun bir marta "Yoqish"/"Faollashtirish" bosish kerak.
     */
    private void autoSetup() {
        if (store.isManuallyOff()) return;
        boolean adminOn = dpm.isAdminActive(admin);
        boolean service = isServiceEnabled();
        if (!adminOn && !askedAdmin) {
            askedAdmin = true;
            requestAdmin();
        } else if (!service && !askedService) {
            askedService = true;
            openAccessibilitySettings();
        } else if (service && !store.isBlocking()) {
            store.setBlocking(true);
            Owner.apply(this);
            toast("Instagram bloklandi");
            render();
        }
    }

    private void renderMain() {
        boolean blocking = store.isBlocking();
        boolean service = isServiceEnabled();
        boolean running = BlockerService.running;
        boolean adminOn = dpm.isAdminActive(admin);
        boolean owner = Owner.isOwner(this);

        // Holat kartasi
        LinearLayout status = card();
        TextView big = text(blocking ? "\uD83D\uDD12  Instagram bloklangan" : "\uD83D\uDD13  Bloklash o'chirilgan",
                20, blocking ? Color.parseColor("#C13584") : Color.parseColor("#1C1C1E"));
        big.setTypeface(Typeface.DEFAULT_BOLD);
        status.addView(big);
        status.addView(text(blocking
                        ? "Instagram ilovasi va instagram.com sayti ochilmaydi. O'chirish uchun parol kerak."
                        : "Bloklashni yoqing — shundan keyin Instagramga kira olmaysiz.",
                14, Color.parseColor("#636366")));
        if (blocking) {
            long graceMs = store.graceRemainingMs();
            if (graceMs > 0) {
                status.addView(text("\u23F3 Instagram vaqtinchalik ochiq: yana "
                        + (graceMs / 60_000 + 1) + " daqiqa", 14, Color.parseColor("#FF9500")));
            }
            status.addView(text("+" + Store.GRACE_MINUTES + " daqiqa: bugun " + store.graceLeftToday()
                    + "/" + Store.GRACE_PER_DAY + " qoldi",
                    13, Color.parseColor("#8E8E93")));
        }
        if (blocking && !service) {
            status.addView(text("\u26A0\uFE0F Maxsus imkoniyatlar xizmati o'chib qolgan! Bloklash ishlamayapti — quyida qayta yoqing.",
                    14, Color.parseColor("#FF3B30")));
        } else if (service && !running) {
            status.addView(text("\u26A0\uFE0F Xizmat Sozlamalarda yoqiq, lekin telefon uni to'xtatib qo'ygan — "
                    + "Instagram bloklanmayapti! Maxsus imkoniyatlarda Instagram Block'ni O'CHIRIB, QAYTA YOQING"
                    + (isXiaomi() ? " va pastdagi \"Avtomatik ishga tushirish\" ni yoqing." : "."),
                    14, Color.parseColor("#FF3B30")));
        }
        content.addView(status);

        // Ruxsatlar
        LinearLayout perms = card();
        perms.addView(sectionTitle("Kerakli ruxsatlar"));
        perms.addView(permRow("1. Maxsus imkoniyatlar (Accessibility)",
                service && !running ? "Yoqiq, lekin ishlamayapti — o'chirib, qayta yoqing."
                        : "Instagramni aniqlab, yopish uchun kerak.", service && running,
                v -> openAccessibilitySettings()));
        perms.addView(permRow("2. Qurilma administratori",
                "Ilovani parolsiz o'chirib tashlashdan himoya qiladi.", adminOn,
                v -> requestAdmin()));
        if (isXiaomi()) {
            perms.addView(permRow("Avtomatik ishga tushirish (Xiaomi)",
                    "Xiaomi/Redmi/POCO xizmatni to'xtatmasligi uchun YOQING. Batareya tejashni ham \"Cheklovsiz\" qiling.",
                    false, v -> openAutostart(), "Ochish"));
        }
        perms.addView(permRow("3. To'liq himoya (Device Owner)",
                owner ? "Xavfsiz rejim, zavod sozlamalari, ADB va ilovani o'chirish taqiqlangan."
                      : "Ixtiyoriy. Kompyuter orqali bir marta yoqiladi.", owner,
                v -> showOwnerHelp(), "Qanday?"));
        content.addView(perms);

        if (blocking) {
            int left = store.graceLeftToday();
            boolean inGrace = store.inGrace();
            Button extra = primaryButton("+" + Store.GRACE_MINUTES + " daqiqa  (qoldi: " + left + "/"
                    + Store.GRACE_PER_DAY + ")", v -> {
                if (store.startGrace()) {
                    BlockActivity.openInstagram(this); // Owner.apply ham shu yerda chaqiriladi
                    render();
                } else {
                    toast("Bugungi limit tugadi");
                }
            });
            if (left <= 0 || inGrace) {
                extra.setEnabled(false);
                extra.setAlpha(0.4f);
            }
            content.addView(extra);
        }

        if (blocking) {
            content.addView(secondaryButton("Bloklashni o'chirish (parol)", v -> askPassword("Bloklashni o'chirish", () -> {
                store.setBlocking(false);
                store.setManuallyOff(true);
                if (Owner.isOwner(this)) Owner.apply(this);
                else if (dpm.isAdminActive(admin)) dpm.removeActiveAdmin(admin);
                toast("Bloklash o'chirildi");
                render();
            })));
        } else {
            content.addView(primaryButton("Bloklashni yoqish", v -> {
                store.setManuallyOff(false);
                if (!isServiceEnabled()) {
                    toast("Avval maxsus imkoniyatlar xizmatini yoqing (1-band)");
                    openAccessibilitySettings();
                } else if (!dpm.isAdminActive(admin)) {
                    toast("Avval qurilma administratorini yoqing (2-band)");
                    requestAdmin();
                } else {
                    store.setBlocking(true);
                    Owner.apply(this);
                    toast("Instagram bloklandi");
                    render();
                }
            }));
            if (owner) {
                content.addView(secondaryButton("To'liq himoyani bekor qilish (o'chirib tashlash uchun)",
                        v -> askPassword("To'liq himoyani bekor qilish", () -> {
                            Owner.release(this);
                            toast("To'liq himoya bekor qilindi. Endi ilovani o'chirib tashlash mumkin");
                            render();
                        })));
            }
        }

        content.addView(secondaryButton("Parolni o'zgartirish", v -> changePassword()));
    }

    private View permRow(String name, String hint, boolean ok, View.OnClickListener enable) {
        return permRow(name, hint, ok, enable, "Yoqish");
    }

    private View permRow(String name, String hint, boolean ok, View.OnClickListener enable, String action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView n = text(name, 15, Color.parseColor("#1C1C1E"));
        n.setPadding(0, 0, 0, 0);
        texts.addView(n);
        TextView h = text(hint, 13, Color.parseColor("#8E8E93"));
        h.setPadding(0, dp(2), 0, 0);
        texts.addView(h);
        row.addView(texts, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        if (ok) {
            TextView done = text("\u2705", 20, Color.BLACK);
            done.setPadding(dp(8), 0, 0, 0);
            row.addView(done);
        } else {
            Button b = new Button(this);
            b.setText(action);
            b.setAllCaps(false);
            b.setTextColor(Color.WHITE);
            b.setBackgroundResource(R.drawable.btn_bg);
            b.setOnClickListener(enable);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(96), dp(40));
            lp.leftMargin = dp(8);
            row.addView(b, lp);
        }
        return row;
    }

    // ---------------------------------------------------------------- Parol dialoglari

    private void askPassword(String title, Runnable onSuccess) {
        long left = lockedUntil - SystemClock.elapsedRealtime();
        if (left > 0) {
            toast("Juda ko'p noto'g'ri urinish. " + (left / 1000 + 1) + " soniyadan keyin qayta urinib ko'ring");
            return;
        }
        LinearLayout box = dialogBox();
        EditText field = passwordField("Parol");
        box.addView(field);
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("Tasdiqlash", null)
                .setNegativeButton("Bekor qilish", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (store.checkPassword(field.getText().toString())) {
                wrongTries = 0;
                d.dismiss();
                onSuccess.run();
            } else {
                wrongTries++;
                field.setText("");
                if (wrongTries >= MAX_TRIES) {
                    wrongTries = 0;
                    lockedUntil = SystemClock.elapsedRealtime() + LOCKOUT_MS;
                    d.dismiss();
                    toast("Juda ko'p noto'g'ri urinish. 30 soniya kuting");
                } else {
                    field.setError("Parol noto'g'ri (" + (MAX_TRIES - wrongTries) + " ta urinish qoldi)");
                }
            }
        }));
        d.show();
    }

    private void changePassword() {
        askPassword("Joriy parolni kiriting", () -> {
            LinearLayout box = dialogBox();
            EditText p1 = passwordField("Yangi parol");
            EditText p2 = passwordField("Yangi parolni takrorlang");
            box.addView(p1);
            box.addView(p2);
            AlertDialog d = new AlertDialog.Builder(this)
                    .setTitle("Yangi parol")
                    .setView(box)
                    .setPositiveButton("Saqlash", null)
                    .setNegativeButton("Bekor qilish", null)
                    .create();
            d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String a = p1.getText().toString();
                if (a.length() < MIN_LEN) {
                    p1.setError("Kamida " + MIN_LEN + " ta belgi");
                } else if (!a.equals(p2.getText().toString())) {
                    p2.setError("Parollar mos kelmadi");
                } else {
                    store.setPassword(a);
                    d.dismiss();
                    toast("Parol o'zgartirildi");
                }
            }));
            d.show();
        });
    }

    // ---------------------------------------------------------------- Tizim

    private boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (TextUtils.isEmpty(enabled)) return false;
        ComponentName me = new ComponentName(this, BlockerService.class);
        TextUtils.SimpleStringSplitter split = new TextUtils.SimpleStringSplitter(':');
        split.setString(enabled);
        for (String s : split) {
            ComponentName c = ComponentName.unflattenFromString(s);
            if (me.equals(c)) return true;
        }
        return false;
    }

    private static boolean isXiaomi() {
        String m = (android.os.Build.MANUFACTURER + " " + android.os.Build.BRAND).toLowerCase(java.util.Locale.ROOT);
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco");
    }

    /** Xiaomi'ning "Avtomatik ishga tushirish" sahifasi; topilmasa — ilova sozlamalari. */
    private void openAutostart() {
        try {
            Intent i = new Intent();
            i.setComponent(new ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"));
            startActivity(i);
            toast("Ro'yxatdan Instagram Block'ni topib, yoqing");
        } catch (RuntimeException e) {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", getPackageName(), null));
            startActivity(i);
            toast("\"Avtomatik ishga tushirish\" ni yoqing");
        }
    }

    private void openAccessibilitySettings() {
        new AlertDialog.Builder(this)
                .setTitle("Maxsus imkoniyatlar")
                .setMessage("Ochilgan oynada \"O'rnatilgan ilovalar\" bo'limidan \"Instagram Block\" ni tanlang va yoqing.\n\n"
                        + "Agar tugma kulrang (bloklangan) bo'lsa: Sozlamalar → Ilovalar → Instagram Block → "
                        + "yuqori o'ngdagi ⋮ → \"Cheklangan sozlamalarga ruxsat berish\" ni bosing, so'ng qayta urinib ko'ring.")
                .setPositiveButton("Ochish", (d, w) ->
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("Bekor qilish", null)
                .show();
    }

    /** Device Owner rejimini yoqish bo'yicha yo'riqnoma (kompyuterda bitta buyruq). */
    private void showOwnerHelp() {
        String cmd = "adb shell dpm set-device-owner " + getPackageName() + "/.AdminReceiver";
        new AlertDialog.Builder(this)
                .setTitle("To'liq himoya (Device Owner)")
                .setMessage("Bu rejimda Android'ning o'zi taqiqlaydi: xavfsiz rejim, Sozlamalardan zavod "
                        + "sozlamalariga qaytarish, dasturchi rejimi/ADB, Instagram va shu ilovani o'chirish, "
                        + "yangi foydalanuvchi qo'shish, sana-vaqtni o'zgartirish. Instagram esa \"to'xtatilgan\" bo'ladi.\n\n"
                        + "Yoqish (bir marta, kompyuter kerak):\n"
                        + "1. Sozlamalar → Hisoblar: barcha hisoblarni (Google, Xiaomi, Samsung) vaqtincha o'chiring.\n"
                        + "2. Sozlamalar → Telefon haqida → \"Build raqami\" ni 7 marta bosing → Dasturchi rejimi → "
                        + "\"USB orqali tuzatish\" ni yoqing.\n"
                        + "3. Telefonni kompyuterga ulang va kompyuterda buyruqni bajaring:\n\n" + cmd + "\n\n"
                        + "4. \"Success\" chiqsa, hisoblarni qaytadan qo'shing va bu ilovani oching.\n\n"
                        + "Bekor qilish: bloklashni parol bilan o'chiring → \"To'liq himoyani bekor qilish\".")
                .setPositiveButton("Buyruqni nusxalash", (d, w) -> {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("adb", cmd));
                    toast("Nusxalandi");
                })
                .setNegativeButton("Yopish", null)
                .show();
    }

    private void requestAdmin() {
        Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
        i.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, getString(R.string.admin_desc));
        startActivity(i);
    }

    // ---------------------------------------------------------------- Yordamchilar

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundResource(R.drawable.card_bg);
        int p = dp(16);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        c.setLayoutParams(lp);
        return c;
    }

    private LinearLayout dialogBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        return box;
    }

    private TextView sectionTitle(String s) {
        TextView t = text(s, 13, Color.parseColor("#8E8E93"));
        t.setAllCaps(true);
        t.setPadding(0, 0, 0, dp(4));
        return t;
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(0, dp(6), 0, 0);
        return t;
    }

    private EditText passwordField(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private Button primaryButton(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(Color.WHITE);
        b.setBackgroundResource(R.drawable.btn_bg);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        lp.topMargin = dp(20);
        b.setLayoutParams(lp);
        return b;
    }

    private Button secondaryButton(String label, View.OnClickListener l) {
        Button b = primaryButton(label, l);
        b.setTextColor(Color.parseColor("#C13584"));
        b.setBackgroundResource(R.drawable.btn_outline);
        ((LinearLayout.LayoutParams) b.getLayoutParams()).topMargin = dp(12);
        return b;
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
