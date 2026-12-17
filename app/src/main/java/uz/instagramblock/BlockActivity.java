package uz.instagramblock;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Instagram ochilganda ko'rsatiladigan to'liq ekranli "bloklangan" oyna. */
public class BlockActivity extends Activity {
    static final String EXTRA_REASON = "reason";
    static final int REASON_INSTAGRAM = 0;
    static final int REASON_PROTECT = 1;

    private TextView message;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#1C1C1E"));

        int pad = dp(32);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(Color.parseColor("#1C1C1E"));

        TextView icon = new TextView(this);
        icon.setText("\uD83D\uDEAB");
        icon.setTextSize(72);
        icon.setGravity(Gravity.CENTER);
        root.addView(icon);

        TextView title = new TextView(this);
        title.setText("Instagram bloklangan");
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(16), 0, dp(8));
        root.addView(title);

        message = new TextView(this);
        message.setTextColor(Color.parseColor("#AEAEB2"));
        message.setTextSize(16);
        message.setGravity(Gravity.CENTER);
        root.addView(message);

        Button home = new Button(this);
        home.setText("Bosh ekranga qaytish");
        home.setTextColor(Color.WHITE);
        home.setBackgroundResource(R.drawable.btn_bg);
        home.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.topMargin = dp(32);
        root.addView(home, lp);
        home.setOnClickListener(v -> goHome());

        setContentView(root);
        applyReason(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        applyReason(intent);
    }

    private void applyReason(Intent intent) {
        int reason = intent == null ? REASON_INSTAGRAM : intent.getIntExtra(EXTRA_REASON, REASON_INSTAGRAM);
        if (reason == REASON_PROTECT) {
            message.setText("Bloklash yoqilganda bu sozlamani o'zgartirib bo'lmaydi.\n"
                    + "Avval Instagram Block ilovasini ochib, parol bilan bloklashni o'chiring.");
        } else {
            message.setText("Hozir Instagramga kirish mumkin emas.\n"
                    + "Bloklashni faqat parol bilan o'chirish mumkin.");
        }
    }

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

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
