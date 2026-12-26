# View Pad

Aplikasi Android untuk membuka PUBG dalam jendela mengambang (floating), lalu kembali fullscreen otomatis. Versi saat ini: **1.2 (versionCode 2)**.

## Cara pakai
1. Aktifkan **Developer Options** (ketuk *Build number* 7x) lalu nyalakan **USB debugging**.
2. Hubungkan HP ke laptop, izinkan popup USB debugging di HP.
3. Install dan jalankan **Shizuku**, lalu di laptop jalankan:
   ```bash
   adb devices
   adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
   ```
4. Buka **View Pad**, tekan **Minta Izin Shizuku** (jika Shizuku belum terkonek, aplikasi akan membukanya otomatis).
5. Di dashboard, pastikan status **Jendela mengambang: AKTIF**. Jika belum, tekan **Aktifkan Jendela Bebas** atau nyalakan *Freeform window / Force activities to be resizable* di Developer options.
6. Pilih versi PUBG, jeda, rasio (atau **Custom** dengan batas aman), mode GMS, lalu tekan **Mulai View Pad**.

## Fitur dashboard
- Pratinjau ukuran & posisi jendela sesuai rasio yang dipilih
- Detail perangkat (brand/model, Android, resolusi layar)
- Status dukungan jendela mengambang + tombol aktivasi format bebas
- Custom resolusi: minimum **320×240**, maksimum mengikuti layar (dibatasi maks **2560×1600** dan margin 24dp) agar tidak error saat resize
- Pilihan rasio 16:9, 3:2, 16:10 (default), 4:3, Custom
- Mode nonaktif GMS: langsung atau lewat tap konfirmasi
- Tombol **Aktifkan GMS Lagi**

## Update tanpa uninstall
`applicationId` tetap `com.viewpad.app`, `versionCode` dinaikkan setiap rilis. Cukup install APK baru di atas APK lama (tanpa uninstall). Build GitHub Actions memakai debug keystore yang distabilkan lewat cache agar tanda tangan APK konsisten antar build.

## Catatan
- Aplikasi membutuhkan Shizuku (izin ADB/shell) untuk perintah sistem. Setelah restart HP, Shizuku perlu dijalankan ulang.
- Beberapa ROM membatasi freeform; jika jendela tidak mengambang, beri izin *Display pop-up windows / Float window* untuk aplikasi ini.
- Google Play Services dinonaktifkan sementara lalu diaktifkan kembali otomatis setelah ~30 detik.

by [Tio](https://www.tiktok.com/@tiooxy)
