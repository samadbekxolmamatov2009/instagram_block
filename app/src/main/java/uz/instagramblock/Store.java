package uz.instagramblock;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Parol (tuzli SHA-256 xesh) va bloklash holatini saqlaydi. */
final class Store {
    private static final String PREFS = "instagram_block";
    private static final String KEY_HASH = "pwd_hash";
    private static final String KEY_SALT = "pwd_salt";
    private static final String KEY_BLOCKING = "blocking";
    private static final String KEY_MANUAL_OFF = "manual_off";
    private static final String KEY_GRACE_UNTIL = "grace_until";
    private static final String KEY_GRACE_DAY = "grace_day";
    private static final String KEY_GRACE_COUNT = "grace_count";

    /** Ilova birinchi ochilganda avtomatik o'rnatiladigan parol. */
    static final String DEFAULT_PASSWORD = "hechkim";

    /** "+5 daqiqa": bir martada qancha vaqt ochiladi. */
    static final int GRACE_MINUTES = 5;
    /** "+5 daqiqa": kuniga necha marta ishlatish mumkin. */
    static final int GRACE_PER_DAY = 4;
    private static final long GRACE_MS = GRACE_MINUTES * 60_000L;

    private final SharedPreferences prefs;

    Store(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    boolean hasPassword() {
        return prefs.contains(KEY_HASH);
    }

    void setPassword(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        prefs.edit()
                .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_HASH, hash(password, salt))
                .apply();
    }

    boolean checkPassword(String password) {
        String saltStr = prefs.getString(KEY_SALT, null);
        String stored = prefs.getString(KEY_HASH, null);
        if (saltStr == null || stored == null) return false;
        String actual = hash(password, Base64.decode(saltStr, Base64.NO_WRAP));
        return MessageDigest.isEqual(
                stored.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    boolean isBlocking() {
        return prefs.getBoolean(KEY_BLOCKING, false);
    }

    void setBlocking(boolean on) {
        prefs.edit().putBoolean(KEY_BLOCKING, on).apply();
    }

    /**
     * Foydalanuvchi bloklashni parol bilan o'zi o'chirganmi. Shunda ilova bloklashni
     * avtomatik qayta yoqmaydi va ruxsatlarni qayta so'ramaydi.
     */
    boolean isManuallyOff() {
        return prefs.getBoolean(KEY_MANUAL_OFF, false);
    }

    void setManuallyOff(boolean off) {
        prefs.edit().putBoolean(KEY_MANUAL_OFF, off).apply();
    }

    // ------------------------------------------------------------ +5 daqiqa

    /** Bugun "+5 daqiqa" necha marta ishlatilgan. */
    int graceUsedToday() {
        if (!today().equals(prefs.getString(KEY_GRACE_DAY, ""))) return 0;
        return prefs.getInt(KEY_GRACE_COUNT, 0);
    }

    int graceLeftToday() {
        return Math.max(0, GRACE_PER_DAY - graceUsedToday());
    }

    /** Vaqtinchalik ochishni boshlaydi. Bugungi limit tugagan bo'lsa false. */
    boolean startGrace() {
        int used = graceUsedToday();
        if (used >= GRACE_PER_DAY) return false;
        prefs.edit()
                .putString(KEY_GRACE_DAY, today())
                .putInt(KEY_GRACE_COUNT, used + 1)
                .putLong(KEY_GRACE_UNTIL, System.currentTimeMillis() + GRACE_MS)
                .apply();
        return true;
    }

    /** Vaqtinchalik ochiq qolgan millisoniyalar (0 = ochiq emas). */
    long graceRemainingMs() {
        long left = prefs.getLong(KEY_GRACE_UNTIL, 0) - System.currentTimeMillis();
        // Soat orqaga surilgan bo'lsa (left > 5 daqiqa), ochiq vaqtni bekor qilamiz.
        if (left <= 0 || left > GRACE_MS) return 0;
        return left;
    }

    boolean inGrace() {
        return graceRemainingMs() > 0;
    }

    void endGrace() {
        prefs.edit().putLong(KEY_GRACE_UNTIL, 0).apply();
    }

    private static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(new Date());
    }

    private static String hash(String password, byte[] salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] out = md.digest(password.getBytes(StandardCharsets.UTF_8));
            for (int i = 0; i < 10000; i++) {
                md.reset();
                md.update(salt);
                out = md.digest(out);
            }
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
