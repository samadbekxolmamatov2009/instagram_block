# instagram_block

Android ilova: **Instagramni parol bilan bloklaydi.**

- Parol avtomatik o'rnatiladi: `hechkim`. Uni ilova ichida "Parolni o'zgartirish" orqali almashtirish mumkin.
- "Bloklashni yoqish" bosilgach Instagram ilovasi (va Instagram Lite) ochilmaydi —
  darhol bosh ekranga qaytaradi va "Instagram bloklangan" oynasini ko'rsatadi.
- Brauzerda `instagram.com` ochilsa ham bloklanadi (Chrome, Firefox, Opera, Samsung, Yandex, Edge, Brave va boshqalar).
- **+5 daqiqa**: Instagram ochilganda chiqadigan ekranda tugma bor. Parolsiz bosiladi va Instagram
  5 daqiqaga ochiladi (masalan, xabarlarga javob berish uchun). Kuniga 4 marta, har kuni qaytadan 4 ta bo'ladi.
- Bloklashni **faqat parol bilan** o'chirish mumkin. 5 marta noto'g'ri kiritilsa — 30 soniya kutiladi.
- Bloklash yoqilganda Sozlamalarda shu ilovaning sahifasi (o'chirib tashlash, maxsus imkoniyatlarni
  o'chirish, administratorni bekor qilish) ham ochilmaydi, ya'ni parolsiz chetlab o'tib bo'lmaydi.

## O'rnatish

1. APK ni yuklab oling (GitHub → **Actions** → oxirgi "APK yig'ish" → `instagram_block-apk`) va telefoningizga o'rnating.
2. Ilovani oching (parol avtomatik `hechkim` bo'ladi).
3. **1. Maxsus imkoniyatlar** → "Yoqish" → ro'yxatdan *Instagram Block* ni yoqing.
   - Android 13+ da tugma kulrang bo'lsa: Sozlamalar → Ilovalar → Instagram Block → ⋮ →
     **"Cheklangan sozlamalarga ruxsat berish"**, keyin qayta urinib ko'ring.
4. **2. Qurilma administratori** → "Yoqish" → "Faollashtirish".
5. **Bloklashni yoqish** ni bosing.

Bloklashni o'chirganingizda administrator huquqi ham avtomatik olib tashlanadi, shundan keyin ilovani oddiy o'chirib tashlash mumkin.

## Cheklovlar

- Faqat Android (iPhone'da bunday bloklash Apple ruxsatisiz imkonsiz).
- Xavfsiz rejim (Safe mode) yoki telefonni zavod sozlamalariga qaytarish bloklashni chetlab o'tadi — buni hech bir oddiy ilova to'xtata olmaydi.
- Ba'zi telefonlar (Xiaomi, Huawei, Oppo) fon ilovalarini o'chirib qo'yadi: ilova uchun "Avtomatik ishga tushirish"ni yoqing va batareya tejashni "Cheklovsiz" qiling.

## Yig'ish

```bash
./gradlew assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`
