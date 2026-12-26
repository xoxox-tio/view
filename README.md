# View Pad

Aplikasi Android untuk membuka PUBG dalam jendela mengambang (floating), lalu kembali fullscreen otomatis. Versi saat ini: **1.3 (versionCode 3)**.

## Cara pakai (tanpa laptop / CMD / ADB)
1. Aktifkan **Developer Options**: buka *Settings > About phone*, ketuk *Build number* 7x, lalu buka *Settings > System > Developer options*.
2. Nyalakan **Wireless debugging** di Developer options dan izinkan notifikasinya.
3. Install **Shizuku** dari Play Store, buka Shizuku → **Start** → **Start via Wireless debugging**, lalu ikuti panduan di layar (masukkan kode pairing dari *Pair device with pairing code* langsung di Shizuku).
4. Kembali ke **View Pad**, tekan **Minta Izin Shizuku** → **Allow** (jika Shizuku belum nyala, aplikasi akan membukanya otomatis).
5. Pastikan status **Jendela mengambang: AKTIF**. Jika belum, nyalakan *Freeform window / Force activities to be resizable* di Developer options atau tekan **Aktifkan Jendela Bebas** di dashboard.
6. Pilih versi PUBG, jeda, rasio (atau **Custom** dengan batas aman), mode GMS, lalu tekan **Mulai View Pad**.

## Fitur dashboard
- Pratinjau ukuran & posisi jendela sesuai rasio yang dipilih
- Detail perangkat (brand/model, Android, resolusi layar)
- Status dukungan jendela mengambang + tombol aktivasi format bebas
- Custom resolusi: minimum **320×240**, maksimum mengikuti layar (dibatasi maks **2560×1600** dan margin 24px) agar tidak error saat resize
- Pilihan rasio 16:9, 3:2, 16:10 (default), 4:3, Custom
- Mode nonaktif GMS: langsung atau lewat tap konfirmasi
- Tombol **Aktifkan GMS Lagi**

## Update tanpa uninstall
`applicationId` tetap `com.viewpad.app`, `versionCode` dinaikkan setiap rilis. Cukup install APK baru di atas APK lama (tanpa uninstall). Build GitHub Actions memakai debug keystore yang distabilkan lewat cache agar tanda tangan APK konsisten antar build.

## Catatan
- Semua pengaturan dilakukan lewat **Developer options** dan aplikasi **Shizuku**; tidak perlu CMD, ADB, atau laptop.
- Setelah restart HP, buka Shizuku → *Start via Wireless debugging*, lalu izinkan lagi di View Pad.
- Beberapa ROM membatasi freeform; jika jendela tidak mengambang, beri izin *Display pop-up windows / Float window* untuk aplikasi ini.
- Google Play Services dinonaktifkan sementara lalu diaktifkan kembali otomatis setelah ~30 detik.

by [Tio](https://www.tiktok.com/@tiooxy)
