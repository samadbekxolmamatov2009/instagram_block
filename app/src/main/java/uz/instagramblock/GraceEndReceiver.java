package uz.instagramblock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** +5 daqiqa tugaganda va telefon qayta yonganda Device Owner taqiqlarini yangilaydi. */
public class GraceEndReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        // Signal (+5 tugadi) — action'siz; telefon qayta yonganda — BOOT_COMPLETED.
        if (action == null || Intent.ACTION_BOOT_COMPLETED.equals(action)) Owner.apply(context);
    }
}
