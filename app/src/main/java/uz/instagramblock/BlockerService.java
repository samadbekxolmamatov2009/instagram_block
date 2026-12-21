package uz.instagramblock;

import android.accessibilityservice.AccessibilityService;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.List;
import java.util.Set;

/**
 * Asosiy bloklovchi xizmat (Accessibility Service).
 *  - Instagram ilovasi oldinga chiqsa: bosh ekranga qaytaradi va "bloklangan" oynasini ko'rsatadi.
 *  - Brauzerda instagram.com ochilsa: xuddi shunday.
 *  - Bloklash yoqilganda Sozlamalarda shu ilova sahifasi (o'chirish, maxsus imkoniyatlarni
 *    o'chirish, administratorni bekor qilish) ochilsa: uni ham yopadi.
 */
public class BlockerService extends AccessibilityService {

    private static final Set<String> INSTAGRAM = new HashSet<>(Arrays.asList(Owner.INSTAGRAM));

    private static final Set<String> BROWSERS = new HashSet<>(Arrays.asList(
            "com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary",
            "org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.focus",
            "com.opera.browser", "com.opera.mini.native", "com.opera.gx",
            "com.sec.android.app.sbrowser", "com.yandex.browser", "ru.yandex.searchplugin",
            "com.microsoft.emmx", "com.brave.browser", "com.duckduckgo.mobile.android",
            "com.UCMobile.intl", "com.uc.browser.en", "com.mi.globalbrowser", "com.android.browser",
            "com.vivaldi.browser", "com.kiwibrowser.browser", "com.huawei.browser",
            "com.heytap.browser", "com.google.android.googlequicksearchbox"));

    private static final Set<String> SETTINGS = new HashSet<>(Arrays.asList(
            "com.android.settings", "com.miui.securitycenter", "com.miui.securitymanager",
            "com.samsung.android.lool", "com.coloros.safecenter", "com.oplus.safecenter",
            "com.huawei.systemmanager", "com.hihonor.systemmanager", "com.iqoo.secure",
            "com.vivo.permissionmanager", "com.transsion.phonemaster",
            "com.google.android.packageinstaller", "com.android.packageinstaller",
            "com.google.android.permissioncontroller", "com.android.permissioncontroller"));

    /** Sozlamalar / ilovani o'chirish oynasimi (turli brendlar uchun nom bo'yicha ham tekshiramiz). */
    static boolean isSettingsPackage(String pkg) {
        if (SETTINGS.contains(pkg)) return true;
        String p = pkg.toLowerCase(Locale.ROOT);
        return p.contains("settings") || p.contains("packageinstaller") || p.contains("permissioncontroller")
                || p.contains("securitycenter") || p.contains("safecenter") || p.contains("systemmanager");
    }

    private static final String BLOCKED_HOST = "instagram.com";

    private Store store;
    private String appName;
    private long lastScan;
    private long lastBlock;
    private long connectedAt;
    private DevicePolicyManager dpm;
    private ComponentName admin;
    private long lastOwnerApply;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ownerTick = new Runnable() {
        @Override
        public void run() {
            // Device Owner rejimida +5 daqiqa tugashini kutmasdan aniq vaqtida Instagram'ni to'xtatadi.
            Owner.apply(BlockerService.this);
            handler.postDelayed(this, 15_000);
        }
    };

    /** Xizmat haqiqatan ishlab turibdimi (Sozlamalarda "yoqiq" bo'lsa ham, Xiaomi uni to'xtatib qo'yishi mumkin). */
    static volatile boolean running;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        running = true;
        store = new Store(this);
        appName = getString(R.string.app_name).toLowerCase(Locale.ROOT);
        connectedAt = SystemClock.uptimeMillis();
        dpm = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        admin = new ComponentName(this, AdminReceiver.class);
        handler.post(ownerTick);

        // Xizmat birinchi marta yoqilganda bloklash avtomatik yoqiladi (parol bilan o'chirilmagan
        // bo'lsa) va foydalanuvchi Sozlamalardan ilovaga qaytariladi. Telefon qayta yonganda xizmat
        // yana ulanadi, lekin bloklash allaqachon yoqiq: unda ilova oynasi ochilmaydi.
        if (!store.isManuallyOff() && !store.isBlocking()) {
            if (!store.hasPassword()) store.setPassword(Store.DEFAULT_PASSWORD);
            store.setBlocking(true);
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (store == null || !store.isBlocking() || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        long t = SystemClock.uptimeMillis();
        if (INSTAGRAM.contains(pkg) && t - lastOwnerApply > 3000) {
            // Yangi o'rnatilgan Instagram (masalan, Lite) ham darhol to'xtatiladi.
            lastOwnerApply = t;
            Owner.apply(this);
        }
        if (pkg.equals(getPackageName())) return;

        // "+5 daqiqa" faol bo'lsa, Instagram va brauzerga ruxsat (Sozlamalar himoyasi ishlayveradi).
        boolean grace = store.inGrace();

        if (INSTAGRAM.contains(pkg)) {
            if (!grace && isForeground(event, pkg)) block(BlockActivity.REASON_INSTAGRAM);
            return;
        }

        boolean browser = BROWSERS.contains(pkg) && !grace;
        // Sozlamalar himoyasi faqat administrator yoqilganda ishlaydi (aks holda administratorni
        // yoqish oynasining o'zi ham yopilib qolardi) va xizmat yoqilgan zahoti emas.
        boolean settings = isSettingsPackage(pkg)
                && dpm != null && dpm.isAdminActive(admin)
                && SystemClock.uptimeMillis() - connectedAt > 3000;
        if (!browser && !settings) return;

        // Tezkor yo'l: oyna sarlavhasida ilova nomi bo'lsa (masalan, "Instagram Block'ni o'chirasizmi?").
        if (settings && eventMentionsApp(event)) {
            protect();
            return;
        }

        // Kontent o'zgarish hodisalari juda ko'p keladi: tekshiruvni cheklaymiz, lekin tashlab
        // yubormaymiz — sahifa kech chizilsa ham, oxirgi holati albatta tekshiriladi.
        long now = SystemClock.uptimeMillis();
        if (now - lastScan < 400) {
            scheduleScan(browser, settings);
            return;
        }
        lastScan = now;
        scan(browser, settings);
        // Ilova haqida sahifasi ma'lumotlarni kechroq yuklaydi: bir oz keyin yana tekshiramiz.
        if (settings) scheduleScan(false, true);
    }

    private boolean pendingBrowser;
    private boolean pendingSettings;
    private boolean scanScheduled;
    private final Runnable delayedScan = () -> {
        scanScheduled = false;
        lastScan = SystemClock.uptimeMillis();
        scan(pendingBrowser, pendingSettings);
        pendingBrowser = false;
        pendingSettings = false;
    };

    private void scheduleScan(boolean browser, boolean settings) {
        pendingBrowser |= browser;
        pendingSettings |= settings;
        if (!scanScheduled) {
            scanScheduled = true;
            handler.postDelayed(delayedScan, 450);
        }
    }

    /** Ekrandagi barcha oynalarni (dialoglar ham) ko'rib chiqadi. */
    private void scan(boolean browser, boolean settings) {
        if (store == null || !store.isBlocking()) return;
        if (browser && store.inGrace()) browser = false;
        for (AccessibilityNodeInfo root : roots()) {
            CharSequence p = root.getPackageName();
            String pkg = p == null ? "" : p.toString();
            if (browser && BROWSERS.contains(pkg) && findUrl(root, 0)) {
                block(BlockActivity.REASON_INSTAGRAM);
                return;
            }
            if (settings && isSettingsPackage(pkg) && dpm != null && dpm.isAdminActive(admin)
                    && findText(root, appName, 0)) {
                protect();
                return;
            }
        }
    }

    private List<AccessibilityNodeInfo> roots() {
        List<AccessibilityNodeInfo> out = new ArrayList<>();
        try {
            for (AccessibilityWindowInfo w : getWindows()) {
                AccessibilityNodeInfo r = w.getRoot();
                if (r != null) out.add(r);
            }
        } catch (RuntimeException ignored) {
            // ba'zi telefonlarda oynalar ro'yxati berilmaydi
        }
        if (out.isEmpty()) {
            AccessibilityNodeInfo r = getRootInActiveWindow();
            if (r != null) out.add(r);
        }
        return out;
    }

    private boolean eventMentionsApp(AccessibilityEvent event) {
        for (CharSequence t : event.getText()) {
            if (t != null && t.toString().toLowerCase(Locale.ROOT).contains(appName)) return true;
        }
        CharSequence d = event.getContentDescription();
        return d != null && d.toString().toLowerCase(Locale.ROOT).contains(appName);
    }

    /**
     * Sozlamalarda shu ilovani o'chirish/administratorni bekor qilish/xizmatni o'chirish oynasi ochilsa:
     * orqaga qaytaradi (dialog yopiladi), bosh ekranga chiqaradi va "Ruxsat yo'q" oynasini ko'rsatadi.
     */
    private void protect() {
        long now = SystemClock.uptimeMillis();
        if (now - lastBlock < 800) return;
        performGlobalAction(GLOBAL_ACTION_BACK);
        performGlobalAction(GLOBAL_ACTION_HOME);
        handler.postDelayed(() -> {
            lastBlock = 0;
            block(BlockActivity.REASON_PROTECT);
        }, 350);
        lastBlock = now;
    }

    /** Brauzerning manzil satri (yoki tahrirlanadigan maydon) instagram.com ni o'z ichiga oladimi. */
    private boolean findUrl(AccessibilityNodeInfo node, int depth) {
        if (node == null || depth > 40) return false;
        CharSequence text = node.getText();
        if (text != null) {
            String id = node.getViewIdResourceName();
            boolean urlField = node.isEditable()
                    || (id != null && (id.contains("url") || id.contains("address") || id.contains("search")));
            if (urlField && isInstagramUrl(text.toString())) return true;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            if (findUrl(node.getChild(i), depth + 1)) return true;
        }
        return false;
    }

    static boolean isInstagramUrl(String raw) {
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.contains(" ")) return false; // qidiruv so'rovi, manzil emas
        s = s.replaceFirst("^[a-z]+://", "");
        int slash = s.indexOf('/');
        String host = slash >= 0 ? s.substring(0, slash) : s;
        return host.equals(BLOCKED_HOST) || host.endsWith("." + BLOCKED_HOST)
                || host.equals("instagr.am") || host.endsWith(".instagr.am");
    }

    private boolean findText(AccessibilityNodeInfo node, String needle, int depth) {
        if (node == null || depth > 40) return false;
        CharSequence text = node.getText();
        if (text != null && text.toString().toLowerCase(Locale.ROOT).contains(needle)) return true;
        CharSequence desc = node.getContentDescription();
        if (desc != null && desc.toString().toLowerCase(Locale.ROOT).contains(needle)) return true;
        for (int i = 0; i < node.getChildCount(); i++) {
            if (findText(node.getChild(i), needle, depth + 1)) return true;
        }
        return false;
    }

    /**
     * Hodisa kelgan ilova haqiqatan ham ekranda (oldinda)mi. Bloklash oynasi ochilgach ham
     * Instagram orqada hodisa yuborib turadi; ularni e'tiborsiz qoldiramiz.
     */
    private boolean isForeground(AccessibilityEvent event, String pkg) {
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return true;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        return root != null && root.getPackageName() != null && pkg.equals(root.getPackageName().toString());
    }

    /**
     * Bloklash oynasini Instagram ustidan ochadi. Bosh ekranga (HOME) o'tkazmaymiz: aks holda
     * Instagramdan kelgan keyingi hodisalar bloklash oynasini ham yopib yuborardi.
     */
    private void block(int reason) {
        long now = SystemClock.uptimeMillis();
        if (now - lastBlock < 800) return;
        lastBlock = now;
        Intent i = new Intent(this, BlockActivity.class);
        i.putExtra(BlockActivity.EXTRA_REASON, reason);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        running = false;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(ownerTick);
        super.onDestroy();
    }

    @Override
    public void onInterrupt() {
    }
}
