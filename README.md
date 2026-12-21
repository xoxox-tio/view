# View Pad

Aplikasi Android untuk membuka PUBG dalam mode jendela mengambang (floating), lalu kembali fullscreen otomatis.

## Cara pakai
1. Aktifkan **USB debugging** di HP (Developer options).
2. Install dan jalankan **Shizuku**.
3. Sambungkan HP ke laptop, lalu jalankan:
   ```bash
   adb devices
   adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
   ```
4. Buka aplikasi **View Pad**.
5. Beri izin Shizuku.
6. Pilih pengaturan, lalu tekan **Mulai View Pad**.

## Fitur
- Pilihan versi PUBG (default: PUBG Global)
- Atur jeda sebelum kembali fullscreen
- Pilihan ratio jendela: 16:9, 3:2, 16:10 (default), 4:3
- Mode nonaktifkan GMS: langsung atau lewat tap konfirmasi
- Tombol untuk mengaktifkan kembali GMS

## Catatan
- Aplikasi membutuhkan Shizuku (izin ADB/shell) untuk menjalankan perintah sistem.
- Setelah HP restart, Shizuku perlu dijalankan ulang.
- Saat dijalankan, Google Play Services akan dinonaktifkan sementara lalu diaktifkan kembali otomatis.
