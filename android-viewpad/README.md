# View Pad (Android)

Aplikasi Android untuk menjalankan "View Pad" (floating window PUBG) langsung di HP, memakai skrip shell yang sama.

## Penting (kenapa perlu Shizuku)
Aplikasi Android biasa (tanpa root) **tidak bisa** menjalankan perintah shell sistem seperti `am`, `pm`, `wm`, `input`, `dumpsys`.
Aplikasi ini memakai **Shizuku** agar bisa menjalankan perintah tersebut dengan izin ADB (shell) secara legal.

## Fitur
1. **Wajib panduan pairing / USB debugging** tampil sebagai popup sebelum lanjut (wajib dibaca & konfirmasi).
2. Jika sudah siap (Shizuku berjalan + izin diberikan), bisa lanjut ke fitur:
   - Pilih jenis PUBG (default **PUBG Global** `com.tencent.ig`)
   - Slider jeda waktu full size (mengambang sebelum fullscreen)
   - Pilihan ratio jendela: 16:9, 3:2, **16:10 (default)**, 4:3
   - Mode peluncur:
     1. Nonaktif langsung GMS (`pm disable-user/pm disable`)
     2. Nonaktif menggunakan virtual tap konfirmasi (urutan cmd: buka settings GMS -> tap -> tap -> Home)
3. Tombol "Enable GMS (pemulihan)" untuk mengaktifkan kembali GMS manual.

## Urutan perintah yang dijalankan (inti)
- Ambil activity PUBG: `cmd package resolve-activity --brief <PKG>`
- Deteksi resolusi: `wm size` -> hitung titik tap (62%x95% & 71%x91%)
- Mode 2: `am start ... APPLICATION_DETAILS_SETTINGS -d package:com.google.android.gms` + `input tap` + `keyevent 3`
  Mode 1: `pm disable-user --user 0 com.google.android.gms` (fallback `pm disable`)
- `am force-stop <PKG>`
- `am start --windowingMode 5 -n <ACT>` -> ambil Task ID via `dumpsys activity activities` -> `am task resize`
- `sleep JEDA` -> `am start --windowingMode 1 -n <ACT>` (fullscreen)
- tunggu sisa sampai total 30 detik -> `pm enable com.google.android.gms`

## Cara pakai (ringkas)
1. Aktifkan **USB debugging** di HP (Developer options).
2. Hubungkan HP ke laptop, izinkan USB debugging.
3. Install & jalankan **Shizuku** di HP, lalu start Shizuku via ADB dari laptop:
   `adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh`
4. Buka aplikasi View Pad -> "Minta Izin Shizuku" -> izinkan.
5. Pilih pengaturan -> **JALANKAN VIEW PAD**.

Catatan: izin Shizuku hilang setelah reboot; start ulang Shizuku via ADB.
