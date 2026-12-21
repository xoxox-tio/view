package com.viewpad.app

import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvStatusDetail: TextView
    private lateinit var tvLog: TextView
    private lateinit var spinnerPkg: Spinner
    private lateinit var seekDelay: SeekBar
    private lateinit var tvDelay: TextView
    private lateinit var rgRatio: RadioGroup
    private lateinit var rgMode: RadioGroup
    private lateinit var btnRun: Button

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val packages = linkedMapOf(
        "PUBG Global (com.tencent.ig)" to "com.tencent.ig",
        "PUBG Korea (com.pubg.krmobile)" to "com.pubg.krmobile",
        "PUBG Vietnam (com.vng.pubgmobile)" to "com.vng.pubgmobile",
        "PUBG Taiwan (com.rekoo.pubgm)" to "com.rekoo.pubgm",
        "BGMI (com.pubg.imobile)" to "com.pubg.imobile"
    )

    // ratio -> left,top,right,bottom (16:10 default)
    private val ratios = mapOf(
        R.id.rb169 to Ratio("16:9", 50, 50, 1330, 770),
        R.id.rb32 to Ratio("3:2", 50, 50, 1250, 850),
        R.id.rb1610 to Ratio("16:10", 50, 50, 1330, 850),
        R.id.rb43 to Ratio("4:3", 50, 50, 1074, 818)
    )

    data class Ratio(val name: String, val left: Int, val top: Int, val right: Int, val bottom: Int)

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        mainHandler.post { onShizukuReady() }
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        mainHandler.post { updateStatus("Shizuku: binder mati / tidak berjalan.", false) }
    }
    private val permResultListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        mainHandler.post {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            log(if (granted) "[SHIZUKU] Izin diberikan." else "[SHIZUKU] Izin ditolak.")
            refreshStatus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvStatusDetail = findViewById(R.id.tvStatusDetail)
        tvLog = findViewById(R.id.tvLog)
        spinnerPkg = findViewById(R.id.spinnerPkg)
        seekDelay = findViewById(R.id.seekDelay)
        tvDelay = findViewById(R.id.tvDelay)
        rgRatio = findViewById(R.id.rgRatio)
        rgMode = findViewById(R.id.rgMode)
        btnRun = findViewById(R.id.btnRun)

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, packages.keys.toList())
        spinnerPkg.adapter = adapter
        spinnerPkg.setSelection(0) // default PUBG Global

        seekDelay.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvDelay.text = "Jeda waktu full size: ${progress + 1} detik"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        tvDelay.text = "Jeda waktu full size: ${seekDelay.progress + 1} detik"

        findViewById<Button>(R.id.btnCheck).setOnClickListener { refreshStatus() }
        findViewById<Button>(R.id.btnRequestPerm).setOnClickListener { requestShizukuPermission() }
        findViewById<Button>(R.id.btnPairGuide).setOnClickListener { showPairingGuide(force = false) }
        findViewById<Button>(R.id.btnPreview).setOnClickListener { showPreview() }
        findViewById<Button>(R.id.btnEnableGms).setOnClickListener { enableGmsOnly() }
        btnRun.setOnClickListener { onRunClicked() }

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permResultListener)

        // Wajib: tampilkan panduan pairing/usb debugging sebelum lanjut
        if (!isPairingAcknowledged()) {
            showPairingGuide(force = true)
        } else {
            refreshStatus()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permResultListener)
    }

    private fun prefs() = getSharedPreferences("viewpad", Context.MODE_PRIVATE)
    private fun isPairingAcknowledged() = prefs().getBoolean("pairing_ack", false)
    private fun setPairingAcknowledged() = prefs().edit().putBoolean("pairing_ack", true).apply()

    private fun onShizukuReady() {
        log("[SHIZUKU] Binder diterima. Shizuku berjalan.")
        refreshStatus()
    }

    private fun refreshStatus() {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) {
            updateStatus("Status: Shizuku BELUM berjalan / belum terpasang.", false)
            tvStatusDetail.text = "Mulai Shizuku via ADB: adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh\nAtau gunakan Wireless debugging (Android 11+). Ketuk 'Panduan Pairing' untuk langkah lengkap."
            return
        }
        val granted = try {
            if (Shizuku.isPreV11()) true else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) { false }

        if (granted) {
            updateStatus("Status: SIAP (Shizuku aktif, izin diberikan)", true)
            tvStatusDetail.text = "Perintah shell akan dijalankan melalui Shizuku."
        } else {
            updateStatus("Status: Shizuku aktif, IZIN BELUM diberikan.", false)
            tvStatusDetail.text = "Tekan 'Minta Izin Shizuku' lalu izinkan. Pastikan aplikasi ini diberi izin di Shizuku."
        }
    }

    private fun updateStatus(text: String, ok: Boolean) {
        tvStatus.text = text
        tvStatus.setTextColor(if (ok) 0xFF7CFC9A.toInt() else 0xFFFFB86B.toInt())
    }

    private fun requestShizukuPermission() {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) {
            toast("Shizuku belum berjalan. Lihat panduan pairing.")
            log("[ERR] Shizuku tidak berjalan.")
            showPairingGuide(force = false)
            return
        }
        try {
            if (Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast("Izin Shizuku sudah diberikan.")
                refreshStatus()
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                toast("Izin sebelumnya ditolak. Izinkan dari aplikasi Shizuku.")
                log("[SHIZUKU] Perlu izinkan manual dari app Shizuku.")
            } else {
                Shizuku.requestPermission(1001)
            }
        } catch (e: Throwable) {
            log("[ERR] Gagal minta izin: ${e.message}")
        }
    }

    private fun hasShellAccess(): Boolean {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) return false
        return try { Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Throwable) { false }
    }

    private fun showPairingGuide(force: Boolean) {
        val msg = """
PANDUAN PAIRING / USB DEBUGGING (WAJIB BACA)

Aplikasi ini butuh akses shell (am/pm/wm/input/dumpsys) untuk menjalankan View Pad. Cara yang DIREKOMENDASIKAN: pakai Shizuku (gratis, di Play Store) yang dijalankan via ADB.

A. PERSIAPAN DI HP (Developer Options)
1. Settings > About phone.
2. Ketuk "Build number" 7x sampai jadi developer.
3. Buka Settings > System > Developer options.

B. MODE USB DEBUGGING (KABEL USB) - DIREKOMENDASIKAN
1. Aktifkan "USB debugging".
2. Hubungkan HP ke laptop dengan kabel USB data.
3. Di HP, izinkan popup "Allow USB debugging?" (centang Always allow) lalu OK.
4. Di laptop (dengan adb terpasang) jalankan:
   adb devices   (pastikan status: device)
5. Install & jalankan Shizuku, lalu start Shizuku via ADB:
   adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh
   (atau ikuti instruksi "Start via ADB" di aplikasi Shizuku)
6. Kembali ke aplikasi ini, tekan "Cek Status" lalu "Minta Izin Shizuku".

C. MODE WIRELESS DEBUGGING (PAIRING CODE) - ANDROID 11+
1. Aktifkan "Wireless debugging" di Developer options.
2. Ketuk "Wireless debugging" > "Pair device with pairing code".
3. Di laptop: adb pair IP:PORT  lalu masukkan PAIRING CODE.
4. Lalu: adb connect IP:PORT  (port koneksi, bukan port pairing).
5. Cek: adb devices (status device).
6. Start Shizuku via adb (lihat langkah B5), lalu beri izin di aplikasi ini.
   (Alternatif: Shizuku juga punya pairing wireless sendiri di Android 11+.)

D. CATATAN PENTING
- Tanpa Shizuku/root, aplikasi Android biasa TIDAK bisa menjalankan perintah shell sistem.
- Gunakan kabel USB data yang bagus. Jika "unauthorized", cabut-pasang & izinkan ulang.
- Izin Shizuku hilang setelah reboot; start ulang Shizuku via ADB.
- Saat menjalankan fitur, GMS akan dinonaktifkan sementara lalu diaktifkan kembali otomatis (sesuai script).

Dengan menekan "Saya Mengerti & Lanjut", Anda menyatakan sudah membaca panduan ini.
""".trimIndent()

        val builder = AlertDialog.Builder(this)
            .setTitle("Wajib: Panduan Pairing / USB Debugging")
            .setMessage(msg)
            .setCancelable(!force)
            .setPositiveButton("Saya Mengerti & Lanjut") { d, _ ->
                setPairingAcknowledged()
                d.dismiss()
                refreshStatus()
            }
        if (force) {
            builder.setNegativeButton("Keluar") { _, _ -> finish() }
        } else {
            builder.setNegativeButton("Tutup") { d, _ -> d.dismiss() }
        }
        builder.show()
    }
    private fun getSelectedRatio(): Ratio {
        return ratios[rgRatio.checkedRadioButtonId] ?: ratios[R.id.rb1610]!!
    }

    private fun getSelectedPackage(): String {
        val key = spinnerPkg.selectedItem?.toString() ?: packages.keys.first()
        return packages[key] ?: "com.tencent.ig"
    }

    private fun getDelay(): Int = seekDelay.progress + 1

    private fun getMode(): Int = if (rgMode.checkedRadioButtonId == R.id.rbModeDirect) 1 else 2

    private fun buildScript(pkg: String, jeda: Int, ratio: Ratio, mode: Int): String {
        val totalGms = 30
        val disableBlock = if (mode == 1) {
            """
# 1. Nonaktifkan Layanan Google Play (langsung via pm)
pm disable-user --user 0 ${'$'}GMS >/dev/null 2>&1 || pm disable ${'$'}GMS >/dev/null 2>&1
sleep 1
""".trimIndent()
        } else {
            """
# 1. Nonaktifkan Layanan Google Play lalu kembali ke Home
am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:${'$'}GMS
sleep 1.2
input tap ${'$'}X1 ${'$'}Y1
sleep 0.8
input tap ${'$'}X2 ${'$'}Y2
sleep 0.8
input keyevent 3
""".trimIndent()
        }

        return """
JEDA=$jeda
TOTAL_GMS=$totalGms
PKG="$pkg"
GMS="com.google.android.gms"
ACT=${'$'}(cmd package resolve-activity --brief ${'$'}PKG | tail -n 1)

# Deteksi resolusi layar otomatis untuk titik tap tombol Nonaktifkan
SIZE=${'$'}(wm size | grep -oE "[0-9]+x[0-9]+" | tail -n 1)
W=${'$'}(echo ${'$'}SIZE | cut -dx -f1)
H=${'$'}(echo ${'$'}SIZE | cut -dx -f2)

X1=${'$'}((W * 62 / 100))
Y1=${'$'}((H * 95 / 100))
X2=${'$'}((W * 71 / 100))
Y2=${'$'}((H * 91 / 100))

# Resolusi View Pad (${ratio.name})
LEFT=${ratio.left}
TOP=${ratio.top}
RIGHT=${ratio.right}
BOTTOM=${ratio.bottom}

$disableBlock

# 2. Tutup paksa aplikasi target
am force-stop ${'$'}PKG
sleep 1

# 3. Buka Mode Mengambang & Resize
am start --windowingMode 5 -n ${'$'}ACT
sleep 1.5

TID=${'$'}(dumpsys activity activities | grep -E "Task\{.*${'$'}PKG" | head -n 1 | sed -E "s/.*#([0-9]+).*/\1/")
if [ -n "${'$'}TID" ]; then
    am task resize ${'$'}TID ${'$'}LEFT ${'$'}TOP ${'$'}RIGHT ${'$'}BOTTOM
fi

# 4. Tahan layar mengambang sesuai jeda
sleep ${'$'}JEDA

# 5. Lepas ke Layar Penuh (Fullscreen)
am start --windowingMode 1 -n ${'$'}ACT

# 6. Tunggu sisa detik hingga total 30 detik lalu aktifkan Google Play
SISA=${'$'}((TOTAL_GMS - JEDA - 5))
if [ ${'$'}SISA -gt 0 ]; then
    sleep ${'$'}SISA
fi

pm enable ${'$'}GMS
""".trimIndent()
    }

    private fun showPreview() {
        val pkg = getSelectedPackage()
        val script = buildScript(pkg, getDelay(), getSelectedRatio(), getMode())
        AlertDialog.Builder(this)
            .setTitle("Preview Perintah")
            .setMessage(script)
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun onRunClicked() {
        if (!isPairingAcknowledged()) {
            showPairingGuide(force = true)
            return
        }
        if (!hasShellAccess()) {
            log("[ERR] Belum ada akses shell (Shizuku belum siap/izin belum diberikan).")
            toast("Shizuku belum siap. Baca panduan & beri izin.")
            showPairingGuide(force = false)
            refreshStatus()
            return
        }

        val pkg = getSelectedPackage()
        val jeda = getDelay()
        val ratio = getSelectedRatio()
        val mode = getMode()
        val modeName = if (mode == 1) "Langsung disable GMS (pm)" else "Virtual tap konfirmasi"
        val script = buildScript(pkg, jeda, ratio, mode)

        log("==================================================")
        log("[RUN] Paket : $pkg")
        log("[RUN] Jeda  : $jeda detik | Ratio: ${ratio.name} | Mode: $modeName")
        log("[RUN] Mengirim perintah via Shizuku...")

        btnRun.isEnabled = false
        btnRun.text = "MENJALANKAN..."

        executor.execute {
            val result = runShell(script)
            mainHandler.post {
                btnRun.isEnabled = true
                btnRun.text = "JALANKAN VIEW PAD"
                if (result.ok) {
                    log("[OK] Script selesai dikirim/dijalankan.")
                    if (result.output.isNotBlank()) log(result.output.trim())
                    log("[INFO] Selesai. GMS seharusnya sudah diaktifkan kembali oleh script.")
                } else {
                    log("[ERR] ${result.output}")
                }
            }
        }
    }

    private fun enableGmsOnly() {
        if (!hasShellAccess()) {
            toast("Shizuku belum siap / izin belum diberikan.")
            log("[ERR] Tidak ada akses shell.")
            return
        }
        log("[GMS] Mengaktifkan kembali GMS...")
        executor.execute {
            val result = runShell("pm enable com.google.android.gms")
            mainHandler.post {
                if (result.ok) log("[GMS] OK: ${result.output.trim()}") else log("[GMS] ERR: ${result.output}")
            }
        }
    }

    private data class ShellResult(val ok: Boolean, val output: String, val exitCode: Int)

    private fun runShell(command: String): ShellResult {
        return try {
            val process = newShizukuProcess(arrayOf("sh", "-c", command))
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).readText()
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).readText()
            val code = process.waitFor()
            val out = (stdout + if (stderr.isNotBlank()) "\n$stderr" else "").trim()
            ShellResult(code == 0, if (out.isBlank()) "(exit=$code)" else out, code)
        } catch (e: Throwable) {
            ShellResult(false, "Gagal menjalankan shell: ${e.message}", -1)
        }
    }

    @Suppress("PrivateApi")
    private fun newShizukuProcess(cmd: Array<String>): Process {
        // Shizuku.newProcess is the supported API (reflect to be resilient across minor versions)
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            method.invoke(null, cmd, null, null) as Process
        } catch (_: Throwable) {
            // Fallback for API signature variants
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java
            )
            method.isAccessible = true
            method.invoke(null, cmd, null) as Process
        }
    }

    private fun log(msg: String) {
        val current = tvLog.text.toString()
        val next = if (current.isBlank()) msg else current + "\n" + msg
        // keep log bounded
        val trimmed = if (next.length > 12000) next.takeLast(10000) else next
        tvLog.text = trimmed
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
