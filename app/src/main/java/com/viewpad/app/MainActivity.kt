package com.viewpad.app

import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvStatusDetail: TextView
    private lateinit var tvStatusPill: TextView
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
        "PUBG Global" to "com.tencent.ig",
        "PUBG Korea" to "com.pubg.krmobile",
        "PUBG Vietnam" to "com.vng.pubgmobile",
        "PUBG Taiwan" to "com.rekoo.pubgm",
        "BGMI" to "com.pubg.imobile",
        "PUBG FLASH" to "com.tencent.igfit"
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
        mainHandler.post { updateStatus("Shizuku belum berjalan.", false) }
    }
    private val permResultListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        mainHandler.post {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            appendLog(if (granted) "Izin Shizuku diberikan." else "Izin Shizuku ditolak.")
            refreshStatus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvStatusDetail = findViewById(R.id.tvStatusDetail)
        tvStatusPill = findViewById(R.id.tvStatusPill)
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
                tvDelay.text = "Jeda sebelum fullscreen: ${progress + 1} detik"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        tvDelay.text = "Jeda sebelum fullscreen: ${seekDelay.progress + 1} detik"

        findViewById<Button>(R.id.btnCheck).setOnClickListener { animateTap(it); refreshStatus() }
        findViewById<Button>(R.id.btnRequestPerm).setOnClickListener { animateTap(it); requestShizukuPermission() }
        findViewById<Button>(R.id.btnPairGuide).setOnClickListener { animateTap(it); showPairingGuide(force = false) }
        findViewById<Button>(R.id.btnEnableGms).setOnClickListener { animateTap(it); enableGmsOnly() }
        btnRun.setOnClickListener { animateTap(it); onRunClicked() }

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permResultListener)

        playIntroAnimation()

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

    private fun playIntroAnimation() {
        val header = findViewById<View>(R.id.headerCard)
        val c1 = findViewById<View>(R.id.cardConnection)
        val c2 = findViewById<View>(R.id.cardSettings)
        val c3 = findViewById<View>(R.id.cardLog)
        val anim = AnimationUtils.loadAnimation(this, R.anim.fade_slide_up)
        header.startAnimation(anim)
        c1.postDelayed({ c1.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up)) }, 80)
        c2.postDelayed({ c2.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up)) }, 160)
        btnRun.postDelayed({ btnRun.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up)) }, 240)
        c3.postDelayed({ c3.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up)) }, 320)
    }

    private fun animateTap(v: View) {
        v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70).withEndAction {
            v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
        }.start()
    }

    private fun onShizukuReady() {
        appendLog("Shizuku terhubung.")
        refreshStatus()
    }

    private fun refreshStatus() {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) {
            updateStatus("Shizuku belum berjalan.", false)
            tvStatusDetail.text = "Mulai Shizuku via ADB, lalu kembali ke sini dan tekan Cek Status."
            tvStatusPill.text = "Belum siap"
            return
        }
        val granted = try {
            if (Shizuku.isPreV11()) true else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) { false }

        if (granted) {
            updateStatus("Siap digunakan.", true)
            tvStatusDetail.text = "Izin Shizuku aktif. Kamu bisa langsung menjalankan View Pad."
            tvStatusPill.text = "Siap"
        } else {
            updateStatus("Izin Shizuku belum diberikan.", false)
            tvStatusDetail.text = "Tekan Minta Izin, lalu izinkan akses untuk aplikasi ini."
            tvStatusPill.text = "Butuh izin"
        }
    }

    private fun updateStatus(text: String, ok: Boolean) {
        tvStatus.text = "Status: $text"
        tvStatus.setTextColor(if (ok) 0xFF9BE7A8.toInt() else 0xFFFFC48A.toInt())
    }

    private fun requestShizukuPermission() {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) {
            toast("Shizuku belum berjalan.")
            appendLog("Shizuku belum berjalan.")
            showPairingGuide(force = false)
            return
        }
        try {
            if (Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast("Izin sudah diberikan.")
                refreshStatus()
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                toast("Izinkan dari aplikasi Shizuku.")
                appendLog("Izin perlu diberikan dari aplikasi Shizuku.")
            } else {
                Shizuku.requestPermission(1001)
            }
        } catch (e: Throwable) {
            appendLog("Gagal meminta izin: ${e.message}")
        }
    }

    private fun hasShellAccess(): Boolean {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) return false
        return try { Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Throwable) { false }
    }

    private fun showPairingGuide(force: Boolean) {
        val msg = """
Sebelum mulai, selesaikan langkah ini dulu:

1. Aktifkan Developer Options
- Buka Settings > About phone
- Ketuk Build number 7x

2. Aktifkan USB debugging
- Buka Developer options
- Nyalakan USB debugging wireless
- Sambungkan pairing code shizuku

3. Jalankan Shizuku (disarankan)
- Install aplikasi Shizuku
- run shizuku

4. Kembali ke aplikasi ini
- Tekan Cek Status
- Tekan Minta Izin, lalu izinkan

Catatan:
- Tanpa Shizuku/root, aplikasi tidak bisa menjalankan perintah sistem.
- Setelah reboot, Shizuku perlu dijalankan ulang.
""".trimIndent()

        val builder = AlertDialog.Builder(this)
            .setTitle("Panduan Pairing USB Debugging")
            .setMessage(msg)
            .setCancelable(!force)
            .setPositiveButton("Saya sudah paham") { d, _ ->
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
# Nonaktifkan GMS langsung
pm disable-user --user 0 ${'$'}GMS >/dev/null 2>&1 || pm disable ${'$'}GMS >/dev/null 2>&1
sleep 1
""".trimIndent()
        } else {
            """
# Nonaktifkan GMS lewat layar pengaturan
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

# Deteksi ukuran layar untuk posisi tap
SIZE=${'$'}(wm size | grep -oE "[0-9]+x[0-9]+" | tail -n 1)
W=${'$'}(echo ${'$'}SIZE | cut -dx -f1)
H=${'$'}(echo ${'$'}SIZE | cut -dx -f2)

X1=${'$'}((W * 62 / 100))
Y1=${'$'}((H * 95 / 100))
X2=${'$'}((W * 71 / 100))
Y2=${'$'}((H * 91 / 100))

# Ukuran jendela (${ratio.name})
LEFT=${ratio.left}
TOP=${ratio.top}
RIGHT=${ratio.right}
BOTTOM=${ratio.bottom}

$disableBlock

# Tutup paksa aplikasi target
am force-stop ${'$'}PKG
sleep 1

# Buka mode mengambang lalu atur ukuran
am start --windowingMode 5 -n ${'$'}ACT
sleep 1.5

TID=${'$'}(dumpsys activity activities | grep -E "Task\{.*${'$'}PKG" | head -n 1 | sed -E "s/.*#([0-9]+).*/\1/")
if [ -n "${'$'}TID" ]; then
    am task resize ${'$'}TID ${'$'}LEFT ${'$'}TOP ${'$'}RIGHT ${'$'}BOTTOM
fi

# Tahan mode mengambang sesuai jeda
sleep ${'$'}JEDA

# Kembali ke layar penuh
am start --windowingMode 1 -n ${'$'}ACT

# Aktifkan kembali GMS setelah total 30 detik
SISA=${'$'}((TOTAL_GMS - JEDA - 5))
if [ ${'$'}SISA -gt 0 ]; then
    sleep ${'$'}SISA
fi

pm enable ${'$'}GMS
""".trimIndent()
    }

    private fun onRunClicked() {
        if (!isPairingAcknowledged()) {
            showPairingGuide(force = true)
            return
        }
        if (!hasShellAccess()) {
            appendLog("Akses belum siap. Selesaikan pairing/izin dulu.")
            toast("Selesaikan pairing dan izin Shizuku dulu.")
            showPairingGuide(force = false)
            refreshStatus()
            return
        }

        val pkg = getSelectedPackage()
        val jeda = getDelay()
        val ratio = getSelectedRatio()
        val mode = getMode()
        val script = buildScript(pkg, jeda, ratio, mode)
        val pkgName = packages.entries.find { it.value == pkg }?.key ?: pkg
        val modeName = if (mode == 1) "Langsung" else "Tap konfirmasi"

        // Bersihkan log setiap kali run baru dimulai
        clearLog()
        appendLog("Mulai menyiapkan View Pad...")
        appendLog("Aplikasi: $pkgName")
        appendLog("Jeda: $jeda detik • Ratio: ${ratio.name} • Mode: $modeName")

        btnRun.isEnabled = false
        btnRun.text = "Sedang berjalan..."
        btnRun.alpha = 0.7f

        executor.execute {
            val result = runShell(script)
            mainHandler.post {
                btnRun.isEnabled = true
                btnRun.text = "Mulai View Pad"
                btnRun.alpha = 1f
                if (result.ok) {
                    appendLog("Perintah berhasil dikirim.")
                    appendLog("Tunggu proses selesai. GMS akan aktif kembali otomatis.")
                    tvStatusPill.text = "Berjalan"
                    toast("View Pad dijalankan.")
                } else {
                    appendLog("Gagal menjalankan perintah.")
                    val detail = result.output.trim()
                    if (detail.isNotBlank() && detail != "(exit=0)") {
                        appendLog("Detail: ${detail.take(220)}")
                    }
                    tvStatusPill.text = "Gagal"
                    toast("Gagal menjalankan. Cek izin Shizuku.")
                }
            }
        }
    }

    private fun enableGmsOnly() {
        if (!hasShellAccess()) {
            toast("Izin Shizuku belum siap.")
            appendLog("Tidak bisa mengaktifkan GMS: izin belum siap.")
            return
        }
        clearLog()
        appendLog("Mengaktifkan kembali Google Play Services...")
        executor.execute {
            val result = runShell("pm enable com.google.android.gms")
            mainHandler.post {
                if (result.ok) {
                    appendLog("Google Play Services sudah diaktifkan.")
                    toast("GMS aktif kembali.")
                } else {
                    appendLog("Gagal mengaktifkan GMS.")
                    val detail = result.output.trim()
                    if (detail.isNotBlank()) appendLog("Detail: ${detail.take(220)}")
                }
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
            ShellResult(false, "Gagal menjalankan perintah: ${e.message}", -1)
        }
    }

    @Suppress("PrivateApi")
    private fun newShizukuProcess(cmd: Array<String>): Process {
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
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java
            )
            method.isAccessible = true
            method.invoke(null, cmd, null) as Process
        }
    }

    private fun clearLog() {
        tvLog.text = ""
    }

    private fun appendLog(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val line = "[$time] $msg"
        val current = tvLog.text.toString().trim()
        tvLog.text = if (current.isBlank() || current == "Belum ada aktivitas.") line else "$current\n$line"
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
