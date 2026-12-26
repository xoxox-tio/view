# View Pad

Aplikasi Android untuk membuka PUBG dalam jendela mengambang (floating), lalu kembali fullscreen otomatis. Versi saat ini: **1.4 (versionCode 4)**.

## Tutorial
1. Settings > About phone > ketuk **Build number** 7x.
2. Settings > System > Developer options > nyalakan **Wireless debugging**.
3. Install **Shizuku** > buka > **Start** > **Start via Wireless debugging** > masukkan kode pairing.
4. Kembali ke **View Pad** > tekan **Minta Izin Shizuku** > pilih **Allow**.
5. Aktifkan format jendela bebas: Developer options > nyalakan **Freeform window** / **Force activities to be resizable** (atau tekan **Aktifkan Jendela Bebas**).
6. Pilih versi PUBG, jeda, rasio, mode GMS > tekan **Mulai View Pad**.

## Fitur
- Pratinjau ukuran & posisi jendela sesuai rasio
- Detail perangkat & status dukungan jendela mengambang
- Rasio 16:9, 3:2, 16:10, 4:3, Custom (min 320×240, maks mengikuti layar)
- Mode nonaktif GMS: langsung atau tap konfirmasi + tombol **Aktifkan GMS Lagi**

## Update tanpa uninstall
Tanda tangan APK menggunakan keystore tetap yang disimpan di `app/debug.keystore` dan dikonfigurasi di `app/build.gradle`. `applicationId` tetap `com.viewpad.app`, `versionCode` dinaikkan tiap rilis. Install APK baru langsung di atas APK lama.

by [Tio](https://www.tiktok.com/@tiooxy)
