package uz.instagramblock;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Instagram ochilganda ko'rsatiladigan to'liq ekranli "bloklangan" oyna.
 * Shu yerda "+5 daqiqa" tugmasi bor: parolsiz bosiladi va Instagram 5 daqiqaga ochiladi
 * (kuniga ko'pi bilan {@link Store#GRACE_PER_DAY} marta).
 */
public class BlockActivity extends Activity {
    static final String EXTRA_REASON = "reason";
    static final int REASON_INSTAGRAM = 0;
    static final int REASON_PROTECT = 1;

    private static final int BG = Color.parseColor("#1C1C1E");
    private static final int MUTED = Color.parseColor("#AEAEB2");
    private static final int ACCENT = Color.parseColor("#C13584");

    private Store store;
    private LinearLayout root;
    private int reason;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new Store(this);
        getWindow().setStatusBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        int pad = dp(32);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);
        setContentView(scroll);

        reason = readReason(getIntent());
        showBlocked();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        reason = readReason(intent);
        showBlocked();
    }

    private static int readReason(Intent intent) {
        return intent == null ? REASON_INSTAGRAM : intent.getIntExtra(EXTRA_REASON, REASON_INSTAGRAM);
    }

    // ---------------------------------------------------------------- Bloklangan ekran

    private void showBlocked() {
        root.removeAllViews();
        root.addView(label("\uD83D\uDEAB", 72, Color.WHITE));
        TextView title = label(reason == REASON_PROTECT ? "Ruxsat yo'q" : "Instagram bloklangan", 26, Color.WHITE);
        title.setPadding(0, dp(16), 0, dp(8));
        root.addView(title);

        if (reason == REASON_PROTECT) {
            root.addView(label("Bloklash yoqilganda bu sozlamani o'zgartirib bo'lmaydi.\n"
                    + "Avval Instagram Block ilovasini ochib, parol bilan bloklashni o'chiring.", 16, MUTED));
        } else {
            root.addView(label("Hozir Instagramga kirish mumkin emas.\n"
                    + "Bloklashni faqat parol bilan o'chirish mumkin.", 16, MUTED));

            int left = store.graceLeftToday();
            Button extra = button("+" + Store.GRACE_MINUTES + " daqiqa  (qoldi: " + left + "/"
                    + Store.GRACE_PER_DAY + ")", false);
            if (left > 0) {
                extra.setOnClickListener(v -> grantGrace());
            } else {
                extra.setEnabled(false);
                extra.setAlpha(0.4f);
            }
            root.addView(extra);
            TextView hint = label(left > 0
                    ? "Bosing — Instagram " + Store.GRACE_MINUTES + " daqiqaga ochiladi. Har kuni "
                            + Store.GRACE_PER_DAY + " marta."
                    : "Bugungi limit tugadi. Ertaga yana " + Store.GRACE_PER_DAY + " marta bo'ladi.",
                    13, MUTED);
            hint.setPadding(0, dp(8), 0, 0);
            root.addView(hint);
        }

        Button home = button("Bosh ekranga qaytish", true);
        home.setOnClickListener(v -> goHome());
        root.addView(home);
    }

    private void grantGrace() {
        if (!store.startGrace()) {
            Toast.makeText(this, "Bugungi limit tugadi", Toast.LENGTH_LONG).show();
            showBlocked();
            return;
        }
        openInstagram(this);
        finish();
    }

    /** "+5 daqiqa" boshlangach Instagramni ochadi (o'rnatilmagan bo'lsa, faqat xabar chiqaradi). */
    static void openInstagram(Context ctx) {
        Owner.apply(ctx); // Device Owner rejimida Instagram'ni 5 daqiqaga "to'xtatilgan"dan chiqaradi
        Toast.makeText(ctx, "Instagram " + Store.GRACE_MINUTES + " daqiqaga ochildi", Toast.LENGTH_LONG).show();
        Intent launch = ctx.getPackageManager().getLaunchIntentForPackage("com.instagram.android");
        if (launch == null) launch = ctx.getPackageManager().getLaunchIntentForPackage("com.instagram.lite");
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(launch);
        }
    }

    // ---------------------------------------------------------------- Yordamchilar

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        goHome();
    }

    private void goHome() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
        finish();
    }

    private TextView label(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Button button(String text, boolean filled) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(16);
        b.setTextColor(filled ? Color.WHITE : ACCENT);
        b.setBackgroundResource(filled ? R.drawable.btn_bg : R.drawable.btn_outline);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.topMargin = dp(filled ? 24 : 16);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
