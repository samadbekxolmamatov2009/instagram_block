# instagram_block

Android ilova: **Instagramni parol bilan bloklaydi.**

- Parol avtomatik o'rnatiladi: `hechkim`. Uni ilova ichida "Parolni o'zgartirish" orqali almashtirish mumkin.
- Ruxsatlar berilishi bilan bloklash avtomatik yoqiladi: Instagram ilovasi (va Instagram Lite) ochilsa,
  ustidan "Instagram bloklangan" oynasi chiqadi.
- Brauzerda `instagram.com` ochilsa ham bloklanadi (Chrome, Firefox, Opera, Samsung, Yandex, Edge, Brave va boshqalar).
- **+5 daqiqa**: Instagram ochilganda chiqadigan ekranda tugma bor. Parolsiz bosiladi va Instagram
  5 daqiqaga ochiladi (masalan, xabarlarga javob berish uchun). Kuniga 4 marta, har kuni qaytadan 4 ta bo'ladi.
- Bloklashni **faqat parol bilan** o'chirish mumkin. 5 marta noto'g'ri kiritilsa — 30 soniya kutiladi.
- Bloklash yoqilganda Sozlamalarda shu ilovaning sahifasi (o'chirib tashlash, maxsus imkoniyatlarni
  o'chirish, administratorni bekor qilish) ham ochilmaydi, ya'ni parolsiz chetlab o'tib bo'lmaydi.

## O'rnatish

1. APK ni yuklab oling (GitHub → **Actions** → oxirgi "APK yig'ish" → `instagram_block-apk`) va telefoningizga o'rnating.
2. Ilovani oching (parol avtomatik `hechkim` bo'ladi). Ilova ruxsatlarni o'zi so'raydi:
   - **Qurilma administratori** oynasida "Faollashtirish" ni bosing.
   - **Maxsus imkoniyatlar** ro'yxatidan *Instagram Block* ni yoqing.
     Android 13+ da tugma kulrang bo'lsa: Sozlamalar → Ilovalar → Instagram Block → ⋮ →
     **"Cheklangan sozlamalarga ruxsat berish"**, keyin qayta urinib ko'ring.
3. Shundan keyin bloklash **avtomatik yoqiladi**, tugma bosish shart emas.

Android ruxsatlarni foydalanuvchi tasdig'isiz berishga yo'l qo'ymaydi, shuning uchun har biri uchun bir marta tasdiqlash kerak.

### To'liq avtomatik o'rnatish (kompyuter orqali)

Telefonda "Dasturchi sozlamalari" → "USB orqali tuzatish" yoqilgan bo'lsa, kompyuterdan o'rnatib,
ruxsatlarni berib, bloklashni yoqish mumkin. Telefonda hech narsa bosish shart emas va Play Protect to'smaydi:

```bash
adb install -r instagram_block.apk
adb shell dpm set-active-admin uz.instagramblock/.AdminReceiver
adb shell settings put secure enabled_accessibility_services uz.instagramblock/.BlockerService
adb shell settings put secure accessibility_enabled 1
```

Eslatma: uchinchi buyruq boshqa yoqilgan maxsus imkoniyat xizmatlarini o'chiradi (ular bo'lsa, qo'lda qayta yoqing).

Bloklashni o'chirganingizda administrator huquqi ham avtomatik olib tashlanadi, shundan keyin ilovani oddiy o'chirib tashlash mumkin.

## To'liq himoya (Device Owner)

Ixtiyoriy, lekin eng kuchli rejim. Ilova "qurilma egasi" bo'ladi va bloklash yoqiq turganda **Android'ning o'zi** taqiqlaydi:

| Aylanib o'tish yo'li | Holat |
|---|---|
| Instagram ilovasi | "To'xtatilgan" — ochilmaydi (+5 daqiqada vaqtincha ochiladi) |
| Instagram Block / Instagram'ni o'chirib tashlash | Taqiqlangan (Sozlamalar, Play Market, ADB) |
| Xavfsiz rejim (Safe mode) | Taqiqlangan |
| Sozlamalardan zavod sozlamalariga qaytarish | Taqiqlangan |
| Dasturchi rejimi va USB orqali tuzatish (ADB) | Taqiqlangan |
| Yangi foydalanuvchi / mehmon | Taqiqlangan (Android 9+ da o'tish ham) |
| Sana-vaqtni o'zgartirish (+5 limitini aldash) | Taqiqlangan (Android 9+) |

Yoqish (bir marta, kompyuter kerak):

1. Sozlamalar → Hisoblar: **barcha hisoblarni** (Google, Xiaomi, Samsung va h.k.) vaqtincha olib tashlang — Android hisob bor telefonda bu rejimga ruxsat bermaydi.
2. Dasturchi rejimi → "USB orqali tuzatish" ni yoqing, telefonni kompyuterga ulang.
3. Ilovani o'rnating (yoki allaqachon o'rnatilgan bo'lsa, shu qadamni o'tkazing) va buyruqni bajaring:

```bash
adb shell dpm set-device-owner uz.instagramblock/.AdminReceiver
```

4. `Success` chiqsa, hisoblarni qaytadan qo'shing va Instagram Block ilovasini oching (holat "3. To'liq himoya ✅").

Bekor qilish: ilovada bloklashni parol bilan o'chiring → **"To'liq himoyani bekor qilish"**. Shundan keyin ilovani odatdagidek o'chirib tashlash mumkin.

## Cheklovlar

- Faqat Android (iPhone'da bunday bloklash Apple ruxsatisiz imkonsiz).
- Oddiy rejimda xavfsiz rejim (Safe mode) yoki zavod sozlamalariga qaytarish bloklashni chetlab o'tadi. "To'liq himoya" rejimi bularni taqiqlaydi.
- To'liq himoyada ham recovery rejimi (tugmalar bilan) orqali telefonni butunlay tozalash mumkin — buni hech bir ilova to'xtata olmaydi. Bunda telefondagi hamma narsa o'chadi va eski Google hisobi so'raladi.
- Brauzerdagi instagram.com maxsus imkoniyatlar xizmati orqali bloklanadi; uni o'chirishga urinishni ilova yopib turadi.
- Ba'zi telefonlar (Xiaomi, Huawei, Oppo) fon ilovalarini o'chirib qo'yadi: ilova uchun "Avtomatik ishga tushirish"ni yoqing va batareya tejashni "Cheklovsiz" qiling.

## Yig'ish

```bash
./gradlew assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`
