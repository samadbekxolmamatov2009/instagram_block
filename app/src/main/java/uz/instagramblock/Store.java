package uz.instagramblock;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Parol (tuzli SHA-256 xesh) va bloklash holatini saqlaydi. */
final class Store {
    private static final String PREFS = "instagram_block";
    private static final String KEY_HASH = "pwd_hash";
    private static final String KEY_SALT = "pwd_salt";
    private static final String KEY_BLOCKING = "blocking";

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
