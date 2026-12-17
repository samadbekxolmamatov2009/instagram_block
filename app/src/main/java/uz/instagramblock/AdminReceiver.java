package uz.instagramblock;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

/** Qurilma administratori: yoqilgan bo'lsa, ilovani to'g'ridan-to'g'ri o'chirib tashlab bo'lmaydi. */
public class AdminReceiver extends DeviceAdminReceiver {
    @Override
    public CharSequence onDisableRequested(Context context, Intent intent) {
        return "Avval Instagram Block ilovasida parol bilan bloklashni o'chiring.";
    }
}
