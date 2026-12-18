package uz.instagramblock;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

/** Qurilma administratori: yoqilgan bo'lsa, ilovani to'g'ridan-to'g'ri o'chirib tashlab bo'lmaydi. */
public class AdminReceiver extends DeviceAdminReceiver {
    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        // Bloklash yoqiq bo'lsa, administratorni bekor qilish oynasi ustidan "Ruxsat yo'q" ni ochamiz.
        if (new Store(context).isBlocking()) {
            try {
                Intent i = new Intent(context, BlockActivity.class);
                i.putExtra(BlockActivity.EXTRA_REASON, BlockActivity.REASON_PROTECT);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                context.startActivity(i);
            } catch (RuntimeException ignored) {
                // fon cheklovi: maxsus imkoniyatlar xizmati baribir yopadi
            }
        }
        return "Avval Instagram Block ilovasida parol bilan bloklashni o'chiring.";
    }
}
