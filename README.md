# Eldorado Alert (Android)

App Android yang pantau Gmail awak di latar belakang dan bunyikan **alarm kuat berulang**
(juga pada skrin kunci) bila emel order Eldorado masuk. Tiada PC atau server diperlukan.

## Cara bina APK
1. Pasang **Android Studio** (percuma) di PC.
2. File > Open > pilih folder `EldoradoAlert`. Biar Gradle sync (kalau tanya "create wrapper", terima).
3. Sambung telefon (USB debugging) lalu tekan Run, ATAU
   Build > Build APK(s), hantar fail `app-debug.apk` ke telefon dan pasang.

## Sebelum guna
1. Gmail: hidupkan 2-Step Verification, buat **App Password** (myaccount.google.com/apppasswords).
2. Eldorado: pastikan notifikasi emel order dihidupkan.
3. Buka satu emel order sebenar, tengok alamat pengirim dan subjek, kemudian isi
   "Tapis pengirim" dan "Kata kunci" dalam app ikut emel itu.

## Dalam app
1. Isi emel + App Password, tekan **SIMPAN & MULA PANTAU**.
2. Tekan **BERI KEBENARAN**: kebenaran notifikasi, abaikan pengoptimuman bateri (penting!),
   dan skrin penuh.
3. Tekan **UJI ALARM** untuk pastikan bunyi kuat.
4. Bila alarm bunyi, tekan **TERIMA** (atau auto berhenti selepas 2 minit).

## Nota
- Emel hanya dibaca (READ_ONLY), tidak ditanda dibaca atau dipadam.
- Semak emel baru setiap ~20 saat. Emel yang masuk semasa app mati akan dialarm bila app jalan semula.
- App Password disimpan dalam storan disulitkan di telefon sahaja.
- Selepas reboot, buka app sekali jika pemantauan tak mula sendiri (sesetengah Android sekat ini).
- Jika telefon jenama Xiaomi/Oppo/Vivo/Samsung: dalam tetapan bateri, set app ini kepada
  "Tiada had / Auto-start dibenarkan", kalau tidak sistem mungkin membunuh app.

## Tiada laptop? Bina APK guna telefon sahaja (GitHub Actions)
1. Buat akaun GitHub percuma, buat repo **private** baru (cth. `eldorado-alert`).
2. Upload semua fail projek ke repo (termasuk folder `.github`). Cara mudah di telefon: Termux
   (`pkg install git unzip`, `unzip EldoradoAlert-Android.zip`, `cd EldoradoAlert`, `git init`,
   `git add .`, `git commit -m init`, `git remote add origin <url repo>`, `git push -u origin main`).
3. Di GitHub > tab **Actions** > tunggu "Build APK" siap (~5 minit) > buka run > bahagian **Artifacts** >
   muat turun `EldoradoAlert-APK` (zip, ekstrak untuk dapat `app-debug.apk`) > pasang di telefon.
