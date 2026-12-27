# View Pad

Aplikasi Android untuk membuka PUBG dalam jendela mengambang (floating), lalu kembali fullscreen otomatis. Versi saat ini: **1.7 (versionCode 7)**.

## Tutorial
1. Settings > About phone > ketuk **Build number** 7x.
2. Settings > System > Developer options > nyalakan **Wireless debugging**.
3. Install **Shizuku** > buka > **Start** > **Start via Wireless debugging** > masukkan kode pairing.
4. Kembali ke **View Pad** > tekan **Minta Izin Shizuku** > pilih **Allow**.
5. Aktifkan format jendela bebas: Developer options > nyalakan **Freeform window** / **Force activities to be resizable** (atau tekan **Aktifkan Jendela Bebas**).
6. Pilih versi PUBG, jeda, rasio, mode GMS > tekan **Mulai View Pad**.

## Fitur
- Tampilan liquid glass (gaya frosted/glossy) + animasi header
- Pilihan tema terang/gelap (ikon pojok kanan atas), teks menyesuaikan kontras (hitam di terang, putih di gelap)
- Pratinjau ukuran & posisi jendela sesuai rasio
- Detail perangkat & status dukungan jendela mengambang
- Rasio 16:9, 3:2, 16:10, 4:3, Custom
- Skala resolusi x1/x2/x4/x6/x8 untuk mengalikan ukuran (contoh 100x50 x2 = 200x100) + batas maks lebih besar
- Suara klik menu
- Pilihan PUBG: Global, Flash (com.tencent.igfit), Korea, Vietnam, Taiwan, BGMI
- Mode nonaktif GMS: langsung atau tap konfirmasi + tombol **Aktifkan GMS Lagi**

## Update tanpa uninstall
Tanda tangan APK menggunakan keystore tetap yang disimpan di `app/debug.keystore` dan dikonfigurasi di `app/build.gradle`. `applicationId` tetap `com.viewpad.app`, `versionCode` dinaikkan tiap rilis. Install APK baru langsung di atas APK lama.

by [Tio](https://www.tiktok.com/@tiooxy)
