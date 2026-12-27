package com.viewpad.app

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.animation.AnimationUtils
import android.view.animation.DecelerateInterpolator
import android.animation.ValueAnimator
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.*
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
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
    private lateinit var tvDeviceInfo: TextView
    private lateinit var tvFreeform: TextView
    private lateinit var tvPreviewLabel: TextView
    private lateinit var tvPreviewRect: TextView
    private lateinit var tvCustomHint: TextView
    private lateinit var tvLog: TextView
    private lateinit var spinnerPkg: Spinner
    private lateinit var seekDelay: SeekBar
    private lateinit var tvDelay: TextView
    private lateinit var rgRatio: RadioGroup
    private lateinit var rowCustom: View
    private lateinit var etCustomW: EditText
    private lateinit var etCustomH: EditText
    private lateinit var rgMode: RadioGroup
    private lateinit var rgScale: RadioGroup
    private lateinit var btnRun: Button
    private lateinit var btnTheme: ImageButton
    private var darkMode = false

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var cachedScreen: Pair<Int, Int>? = null
    private var tone: ToneGenerator? = null

    private val packages = linkedMapOf(
        "PUBG Global" to "com.tencent.ig",
        "PUBG Flash" to "com.tencent.igfit",
        "PUBG Korea" to "com.pubg.krmobile",
        "PUBG Vietnam" to "com.vng.pubgmobile",
        "PUBG Taiwan" to "com.rekoo.pubgm",
        "BGMI" to "com.pubg.imobile"
    )

    // ratio -> left,top,right,bottom (16:10 default)
    private val ratios = mapOf(
        R.id.rb169 to Ratio("16:9", 50, 50, 1330, 770),
        R.id.rb32 to Ratio("3:2", 50, 50, 1250, 850),
        R.id.rb1610 to Ratio("16:10", 50, 50, 1330, 850),
        R.id.rb43 to Ratio("4:3", 50, 50, 1074, 818)
    )

    data class Ratio(
        val name: String,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int
    ) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
    }

    companion object {
        const val MIN_W = 320
        const val MIN_H = 240
        const val MARGIN = 24
        const val MAX_W_CAP = 4096
        const val MAX_H_CAP = 2400
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        mainHandler.post {
            appendLog("Shizuku terhubung.")
            refreshStatus()
            refreshDeviceInfo()
        }
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        mainHandler.post { updateStatus("Shizuku belum berjalan.", false) }
    }
    private val permResultListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        mainHandler.post {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            appendLog(if (granted) "Izin Shizuku diberikan." else "Izin Shizuku ditolak.")
            refreshStatus()
            refreshDeviceInfo()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        tone = try { ToneGenerator(AudioManager.STREAM_MUSIC, 80) } catch (_: Throwable) { null }

        tvStatus = findViewById(R.id.tvStatus)
        tvStatusDetail = findViewById(R.id.tvStatusDetail)
        tvStatusPill = findViewById(R.id.tvStatusPill)
        tvDeviceInfo = findViewById(R.id.tvDeviceInfo)
        tvFreeform = findViewById(R.id.tvFreeform)
        tvPreviewLabel = findViewById(R.id.tvPreviewLabel)
        tvPreviewRect = findViewById(R.id.tvPreviewRect)
        tvCustomHint = findViewById(R.id.tvCustomHint)
        tvLog = findViewById(R.id.tvLog)
        spinnerPkg = findViewById(R.id.spinnerPkg)
        seekDelay = findViewById(R.id.seekDelay)
        tvDelay = findViewById(R.id.tvDelay)
        rgRatio = findViewById(R.id.rgRatio)
        rowCustom = findViewById(R.id.rowCustom)
        etCustomW = findViewById(R.id.etCustomW)
        etCustomH = findViewById(R.id.etCustomH)
        rgMode = findViewById(R.id.rgMode)
        rgScale = findViewById(R.id.rgScale)
        btnRun = findViewById(R.id.btnRun)
        btnTheme = findViewById(R.id.btnTheme)

        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.7"
        } catch (_: Throwable) { "1.7" }
        findViewById<TextView>(R.id.tvVersion).text = "v$versionName"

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

        rgRatio.setOnCheckedChangeListener { _, _ ->
            playClick()
            updateCustomUi()
            updatePreview()
        }
        rgScale.setOnCheckedChangeListener { _, _ ->
            playClick()
            updatePreview()
        }
        rgMode.setOnCheckedChangeListener { _, _ -> playClick() }
        val customWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { updatePreview() }
        }
        etCustomW.addTextChangedListener(customWatcher)
        etCustomH.addTextChangedListener(customWatcher)

        findViewById<Button>(R.id.btnCheck).setOnClickListener { playClick(); animateTap(it); refreshStatus(); refreshDeviceInfo() }
        findViewById<Button>(R.id.btnRequestPerm).setOnClickListener { playClick(); animateTap(it); requestShizukuPermission() }
        findViewById<Button>(R.id.btnPairGuide).setOnClickListener { playClick(); animateTap(it); showPairingGuide(force = false) }
        findViewById<Button>(R.id.btnEnableFreeform).setOnClickListener { playClick(); animateTap(it); enableFreeform() }
        findViewById<Button>(R.id.btnRefreshDevice).setOnClickListener { playClick(); animateTap(it); refreshDeviceInfo() }
        findViewById<Button>(R.id.btnEnableGms).setOnClickListener { playClick(); animateTap(it); enableGmsOnly() }
        btnRun.setOnClickListener { playClick(); animateTap(it); onRunClicked() }

        findViewById<View>(R.id.tvWatermark).setOnClickListener { v ->
            playClick()
            animateTap(v)
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.tiktok_url))))
            } catch (_: ActivityNotFoundException) {
                toast("Tidak ada aplikasi untuk membuka tautan.")
            }
        }

        darkMode = prefs().getBoolean("dark_mode", false)
        btnTheme.setOnClickListener { v ->
            playClick(); animateTap(v)
            darkMode = !darkMode
            prefs().edit().putBoolean("dark_mode", darkMode).apply()
            applyTheme()
        }
        applyTheme()

        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permResultListener)

        playIntroAnimation()
        updateCustomUi()
        findViewById<View>(R.id.previewStage).post { updatePreview(animate = false) }
        refreshDeviceInfo()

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
        try { tone?.release() } catch (_: Throwable) {}
        tone = null
    }

    private fun prefs() = getSharedPreferences("viewpad", Context.MODE_PRIVATE)
    private fun isPairingAcknowledged() = prefs().getBoolean("pairing_ack", false)
    private fun setPairingAcknowledged() = prefs().edit().putBoolean("pairing_ack", true).apply()

    private fun playIntroAnimation() {
        animateTitle()
        val views = listOf(
            findViewById<View>(R.id.headerCard),
            findViewById<View>(R.id.cardDevice),
            findViewById<View>(R.id.cardPreview),
            findViewById<View>(R.id.cardConnection),
            findViewById<View>(R.id.cardSettings),
            btnRun,
            findViewById<View>(R.id.cardLog)
        )
        views.forEachIndexed { index, v ->
            v.postDelayed({
                v.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_slide_up))
            }, index * 65L)
        }
    }

    private fun animateTap(v: View) {
        v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(70).withEndAction {
            v.animate().scaleX(1f).scaleY(1f).setDuration(130).start()
        }.start()
    }

    private fun playClick() {
        try { tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 90) } catch (_: Throwable) {}
    }

    private fun animateTitle() {
        val t = findViewById<TextView>(R.id.tvTitle)
        t.animate().cancel()
        t.alpha = 0f
        t.translationY = -24f
        t.scaleX = 0.96f
        t.scaleY = 0.96f
        t.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(700).setInterpolator(DecelerateInterpolator()).start()
        t.postDelayed(object : Runnable {
            override fun run() {
                if (isFinishing || isDestroyed) return
                t.animate().scaleX(1.03f).scaleY(1.03f).setDuration(900).withEndAction {
                    if (!isFinishing && !isDestroyed) {
                        t.animate().scaleX(1f).scaleY(1f).setDuration(900).start()
                    }
                }.start()
                t.postDelayed(this, 2600)
            }
        }, 1200)
    }

    private fun applyTheme() {
        val root = findViewById<ScrollView>(R.id.rootScroll)
        val textMain = if (darkMode) 0xFFF1F5F9.toInt() else 0xFF1F2937.toInt()
        val textSub = if (darkMode) 0xFFD5DEE8.toInt() else 0xFF526277.toInt()
        val textMuted = if (darkMode) 0xFFAAB7C7.toInt() else 0xFF64748B.toInt()
        val textOnPrimary = if (darkMode) 0xFFF6F8FB.toInt() else 0xFF1F2937.toInt()
        val ghostText = if (darkMode) 0xFFE6EDF5.toInt() else 0xFF334155.toInt()
        val accent = if (darkMode) 0xFF9CC7FF.toInt() else 0xFF3F5F7A.toInt()
        val hint = if (darkMode) 0xFF93A4B8.toInt() else 0xFF94A3B8.toInt()

        root.setBackgroundResource(if (darkMode) R.drawable.bg_screen_dark else R.drawable.bg_screen)
        window.statusBarColor = if (darkMode) 0xFF141A24.toInt() else 0xFFEEF3F8.toInt()
        window.navigationBarColor = if (darkMode) 0xFF141A24.toInt() else 0xFFEEF3F8.toInt()
        WindowInsetsControllerCompat(window, root).apply {
            isAppearanceLightStatusBars = !darkMode
            isAppearanceLightNavigationBars = !darkMode
        }

        val cardBg = if (darkMode) R.drawable.bg_glass_card_dark else R.drawable.bg_glass_card
        val innerBg = if (darkMode) R.drawable.bg_glass_inner_dark else R.drawable.bg_glass_inner
        val chipBg = if (darkMode) R.drawable.bg_chip_dark else R.drawable.bg_chip
        val ghostBg = if (darkMode) R.drawable.bg_button_ghost_dark else R.drawable.bg_button_ghost
        val primaryBg = if (darkMode) R.drawable.bg_button_primary_dark else R.drawable.bg_button_primary

        listOf(R.id.headerCard, R.id.cardDevice, R.id.cardPreview, R.id.cardConnection, R.id.cardSettings, R.id.cardLog).forEach {
            findViewById<View>(it).setBackgroundResource(cardBg)
        }
        listOf(R.id.tvFreeform, R.id.previewStage, R.id.imgHeader, R.id.spinnerPkg, R.id.tvLog, R.id.rowCustom).forEach {
            findViewById<View>(it).setBackgroundResource(innerBg)
        }
        listOf(R.id.tvStatusPill, R.id.previewBox, R.id.etCustomW, R.id.etCustomH).forEach {
            findViewById<View>(it).setBackgroundResource(chipBg)
        }
        listOf(R.id.btnEnableFreeform, R.id.btnRefreshDevice, R.id.btnCheck, R.id.btnRequestPerm, R.id.btnPairGuide, R.id.btnEnableGms).forEach { id ->
            (findViewById<View>(id) as TextView).apply {
                setBackgroundResource(ghostBg)
                setTextColor(ghostText)
            }
        }
        btnTheme.setBackgroundResource(ghostBg)
        btnTheme.setImageResource(if (darkMode) R.drawable.ic_sun else R.drawable.ic_moon)
        btnRun.setBackgroundResource(primaryBg)
        btnRun.setTextColor(textOnPrimary)

        fun tintGroup(group: ViewGroup, main: Int, sub: Int, muted: Int, accentColor: Int, hintColor: Int) {
            for (i in 0 until group.childCount) {
                val v = group.getChildAt(i)
                when (v) {
                    is RadioButton -> v.setTextColor(main)
                    is EditText -> { v.setTextColor(main); v.setHintTextColor(hintColor) }
                    is TextView -> {
                        val c = when (v.id) {
                            R.id.tvTitle, R.id.tvPreviewLabel -> textMain
                            R.id.tvVersion, R.id.tvPreviewRect, R.id.tvStatusDetail, R.id.tvDeviceInfo, R.id.tvCustomHint -> muted
                            R.id.tvStatusPill -> sub
                            R.id.tvLog -> sub
                            R.id.tvFreeform, R.id.tvStatus -> main
                            R.id.tvWatermark -> accentColor
                            R.id.tvDelay -> main
                            else -> {
                                val cur = v.currentTextColor
                                when (cur) {
                                    0xFF1F2937.toInt(), 0xFFF1F5F9.toInt() -> textMain
                                    0xFF526277.toInt(), 0xFFD5DEE8.toInt() -> sub
                                    0xFF64748B.toInt(), 0xFFAAB7C7.toInt() -> muted
                                    0xFF334155.toInt(), 0xFFE6EDF5.toInt() -> main
                                    0xFF3F5F7A.toInt(), 0xFF9CC7FF.toInt() -> accentColor
                                    else -> main
                                }
                            }
                        }
                        v.setTextColor(c)
                    }
                    is ViewGroup -> tintGroup(v, main, sub, muted, accentColor, hintColor)
                }
            }
        }
        tintGroup(findViewById(R.id.mainContainer), textMain, textSub, textMuted, accent, hint)
        // keep specific contrasts
        findViewById<TextView>(R.id.tvTitle).setTextColor(textMain)
        findViewById<TextView>(R.id.tvPreviewLabel).setTextColor(textMain)
        findViewById<TextView>(R.id.tvStatusPill).setTextColor(textSub)
        findViewById<TextView>(R.id.tvVersion).setTextColor(textMuted)
        findViewById<TextView>(R.id.tvStatusDetail).setTextColor(textMuted)
        findViewById<TextView>(R.id.tvDeviceInfo).setTextColor(textMuted)
        findViewById<TextView>(R.id.tvPreviewRect).setTextColor(textMuted)
        findViewById<TextView>(R.id.tvCustomHint).setTextColor(accent)
        findViewById<TextView>(R.id.tvWatermark).setTextColor(accent)
        findViewById<TextView>(R.id.tvDelay).setTextColor(textMain)
        findViewById<TextView>(R.id.tvFreeform).setTextColor(textMain)
        findViewById<TextView>(R.id.tvStatus).setTextColor(textMain)
        findViewById<TextView>(R.id.tvLog).setTextColor(textSub)
        spinnerPkg.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                (view as? TextView)?.setTextColor(if (darkMode) 0xFFF1F5F9.toInt() else 0xFF1F2937.toInt())
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        (spinnerPkg.selectedView as? TextView)?.setTextColor(textMain)
        refreshStatus()
    }

    // ---------- Perangkat & resolusi ----------

    private fun screenSize(): Pair<Int, Int> {
        cachedScreen?.let { return it }
        val dm = resources.displayMetrics
        return dm.widthPixels to dm.heightPixels
    }

    private fun readScreenSize(): Pair<Int, Int> {
        if (hasShellAccess()) {
            val res = runShell("wm size")
            Regex("(\\d+)x(\\d+)").find(res.output)?.let {
                val w = it.groupValues[1].toIntOrNull() ?: 0
                val h = it.groupValues[2].toIntOrNull() ?: 0
                if (w >= MIN_W && h >= MIN_H) {
                    cachedScreen = w to h
                    return w to h
                }
            }
        }
        val dm = resources.displayMetrics
        val fallback = dm.widthPixels to dm.heightPixels
        cachedScreen = fallback
        return fallback
    }

    private fun customBounds(): Pair<Int, Int> {
        val (sw, sh) = screenSize()
        val maxW = maxOf(MIN_W, minOf(sw - MARGIN * 2, MAX_W_CAP))
        val maxH = maxOf(MIN_H, minOf(sh - MARGIN * 2, MAX_H_CAP))
        return maxW to maxH
    }

    private fun refreshDeviceInfo() {
        executor.execute {
            val shellReady = hasShellAccess()
            val (sw, sh) = readScreenSize()
            val (maxW, maxH) = customBounds()
            val info = buildString {
                append("${Build.BRAND.replaceFirstChar { it.uppercase() }} ${Build.MODEL}\n")
                append("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\n")
                append("Layar: ${sw} × ${sh} px")
                if (shellReady) append(" • via Shizuku") else append(" • estimasi")
            }
            val freeform = checkFreeformState()
            mainHandler.post {
                tvDeviceInfo.text = info
                tvCustomHint.text = "Dasar x skala = hasil (min ${MIN_W}x${MIN_H}, maks ${maxW}x${maxH})"
                tvFreeform.text = freeform
                updatePreview()
            }
        }
    }

    private fun checkFreeformState(): String {
        if (!hasShellAccess()) {
            return "Jendela mengambang: belum dicek (Shizuku belum aktif)"
        }
        val res = runShell(
            "echo A=${'$'}(settings get global enable_freeform_support); " +
                "echo B=${'$'}(settings get global force_resizable_activities); " +
                "echo C=${'$'}(pm list features | grep -ci freeform_window)"
        )
        val a = Regex("A=(\\S+)").find(res.output)?.groupValues?.get(1) == "1"
        val b = Regex("B=(\\S+)").find(res.output)?.groupValues?.get(1) == "1"
        val feat = Regex("C=(\\d+)").find(res.output)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return when {
            a && b -> "Jendela mengambang: AKTIF (format bebas siap)"
            a || b || feat > 0 -> "Jendela mengambang: didukung, belum aktif penuh"
            else -> "Jendela mengambang: tidak terdeteksi di ROM ini"
        }
    }

    private fun enableFreeform() {
        if (!hasShellAccess()) {
            appendLog("Buka Shizuku dulu untuk mengaktifkan jendela bebas.")
            openShizukuApp()
            return
        }
        executor.execute {
            val res = runShell(
                "settings put global enable_freeform_support 1; " +
                    "settings put global force_resizable_activities 1; echo OK"
            )
            mainHandler.post {
                if (res.ok) {
                    appendLog("Format jendela bebas diaktifkan.")
                    toast("Jendela bebas diaktifkan.")
                } else {
                    appendLog("Gagal mengaktifkan jendela bebas.")
                }
                refreshDeviceInfo()
            }
        }
    }

    // ---------- Preview & pilihan rasio ----------

    private fun updateCustomUi() {
        rowCustom.visibility = if (rgRatio.checkedRadioButtonId == R.id.rbCustom) View.VISIBLE else View.GONE
    }

    private fun getSelectedRatio(): Ratio {
        val scale = getScale()
        if (rgRatio.checkedRadioButtonId == R.id.rbCustom) {
            val (sw, sh) = screenSize()
            val (maxW, maxH) = customBounds()
            var cw = etCustomW.text.toString().trim().toIntOrNull() ?: 1000
            var ch = etCustomH.text.toString().trim().toIntOrNull() ?: 625

            cw = (cw * scale).coerceIn(MIN_W, maxW)
            ch = (ch * scale).coerceIn(MIN_H, maxH)
            if (cw > ch * 3) cw = (ch * 3).coerceIn(MIN_W, maxW)
            if (ch > cw * 3) ch = (cw * 3).coerceIn(MIN_H, maxH)

            val left = maxOf(MARGIN, (sw - cw) / 2)
            val top = minOf(50, maxOf(MARGIN, (sh - ch) / 2))
            val right = minOf(sw - MARGIN, left + cw)
            val bottom = minOf(sh - MARGIN, top + ch)
            return Ratio("Custom x$scale", left, top, right, bottom)
        }
        val base = ratios[rgRatio.checkedRadioButtonId] ?: ratios[R.id.rb1610]!!
        val (sw, sh) = screenSize()
        val (maxW, maxH) = customBounds()
        var cw = (base.width * scale).coerceIn(MIN_W, maxW)
        var ch = (base.height * scale).coerceIn(MIN_H, maxH)
        val left = maxOf(MARGIN, (sw - cw) / 2)
        val top = minOf(50, maxOf(MARGIN, (sh - ch) / 2))
        val right = minOf(sw - MARGIN, left + cw)
        val bottom = minOf(sh - MARGIN, top + ch)
        return Ratio("${base.name} x$scale", left, top, right, bottom)
    }

    private fun updatePreview(animate: Boolean = true) {
        val r = getSelectedRatio()
        tvPreviewLabel.text = "${r.name}  •  ${r.width}x${r.height}"
        tvPreviewRect.text = "Posisi: ${r.left},${r.top} -> ${r.right},${r.bottom}"

        val stage = findViewById<View>(R.id.previewStage)
        val box = findViewById<View>(R.id.previewBox)
        val maxPw = (stage.width - 28).coerceAtLeast(120)
        val maxPh = (stage.height - 20).coerceAtLeast(100)
        val scale = minOf(maxPw.toFloat() / r.width, maxPh.toFloat() / r.height, 1f)
        val tw = maxOf(40, (r.width * scale).toInt())
        val th = maxOf(30, (r.height * scale).toInt())

        val lp = box.layoutParams
        if (!animate || lp.width <= 0) {
            lp.width = tw
            lp.height = th
            box.layoutParams = lp
            return
        }
        val startW = lp.width
        val startH = lp.height
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 280
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                val p = box.layoutParams
                p.width = (startW + (tw - startW) * f).toInt()
                p.height = (startH + (th - startH) * f).toInt()
                box.layoutParams = p
            }
            start()
        }
    }

    // ---------- Status & izin Shizuku ----------

    private fun refreshStatus() {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) {
            updateStatus("Shizuku belum berjalan.", false)
            tvStatusDetail.text = "Buka Shizuku lalu tekan Start via Wireless debugging."
            tvStatusPill.text = "Belum siap"
            return
        }
        val granted = try {
            if (Shizuku.isPreV11()) true else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) { false }

        if (granted) {
            updateStatus("Siap digunakan.", true)
            tvStatusDetail.text = "Izin Shizuku aktif."
            tvStatusPill.text = "Siap"
        } else {
            updateStatus("Izin Shizuku belum diberikan.", false)
            tvStatusDetail.text = "Tekan Minta Izin Shizuku lalu pilih Allow."
            tvStatusPill.text = "Butuh izin"
        }
    }

    private fun updateStatus(text: String, ok: Boolean) {
        tvStatus.text = "Status: $text"
        val okColor = if (darkMode) 0xFF7DD9A8.toInt() else 0xFF2E7D5B.toInt()
        val badColor = if (darkMode) 0xFFFFB088.toInt() else 0xFFB85C3B.toInt()
        tvStatus.setTextColor(if (ok) okColor else badColor)
    }

    private fun openShizukuApp(): Boolean {
        for (pkg in listOf("moe.shizuku.privileged.api", "moe.shizuku.manager")) {
            try {
                val intent = packageManager.getLaunchIntentForPackage(pkg) ?: continue
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                toast("Membuka Shizuku...")
                appendLog("Membuka aplikasi Shizuku...")
                return true
            } catch (_: Throwable) {
                continue
            }
        }
        toast("Shizuku belum terpasang. Lihat tutorial.")
        return false
    }

    private fun requestShizukuPermission() {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) {
            updateStatus("Shizuku belum berjalan.", false)
            if (!openShizukuApp()) showPairingGuide(force = false)
            refreshStatus()
            return
        }
        try {
            if (Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                toast("Izin sudah diberikan.")
                refreshStatus()
            } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                toast("Izinkan dari aplikasi Shizuku.")
                appendLog("Izin perlu diberikan dari aplikasi Shizuku.")
                openShizukuApp()
            } else {
                Shizuku.requestPermission(1001)
            }
        } catch (e: Throwable) {
            appendLog("Gagal meminta izin: ${e.message}")
            openShizukuApp()
        }
    }

    private fun hasShellAccess(): Boolean {
        val binderAlive = try { Shizuku.pingBinder() } catch (_: Throwable) { false }
        if (!binderAlive) return false
        return try { Shizuku.isPreV11() || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (_: Throwable) { false }
    }

    // ---------- Tutorial wajib ----------

    private fun showPairingGuide(force: Boolean) {
        val msg = """
1. Settings > About phone > ketuk "Build number" 7x.
2. Settings > System > Developer options > nyalakan "Wireless debugging".
3. Install Shizuku > buka > Start > "Start via Wireless debugging" > masukkan kode pairing.
4. Kembali ke View Pad > tekan "Minta Izin Shizuku" > pilih "Allow".
5. Aktifkan format jendela bebas: Developer options > nyalakan "Freeform window" / "Force activities to be resizable" (atau tekan "Aktifkan Jendela Bebas").
6. Pilih versi PUBG, jeda, rasio, mode GMS > tekan "Mulai View Pad".
""".trimIndent()

        val builder = AlertDialog.Builder(this)
            .setTitle("Tutorial View Pad")
            .setMessage(msg)
            .setCancelable(!force)
            .setPositiveButton("Saya sudah paham") { d, _ ->
                setPairingAcknowledged()
                d.dismiss()
                refreshStatus()
                refreshDeviceInfo()
            }
        if (force) {
            builder.setNegativeButton("Keluar") { _, _ -> finish() }
        } else {
            builder.setNegativeButton("Tutup") { d, _ -> d.dismiss() }
        }
        builder.show()
    }

    // ---------- Skrip utama ----------

    private fun getSelectedPackage(): String {
        val key = spinnerPkg.selectedItem?.toString() ?: packages.keys.first()
        return packages[key] ?: "com.tencent.ig"
    }

    private fun getDelay(): Int = seekDelay.progress + 1

    private fun getMode(): Int = if (rgMode.checkedRadioButtonId == R.id.rbModeDirect) 1 else 2

    private fun getScale(): Int {
        return when (rgScale.checkedRadioButtonId) {
            R.id.rbS2 -> 2
            R.id.rbS4 -> 4
            R.id.rbS6 -> 6
            R.id.rbS8 -> 8
            else -> 1
        }
    }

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
            appendLog("Akses Shizuku belum siap.")
            if (!openShizukuApp()) showPairingGuide(force = false)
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
        val scale = getScale()

        // Bersihkan log setiap mulai run baru
        clearLog()
        appendLog("Mulai menyiapkan View Pad...")
        appendLog("Aplikasi: $pkgName")
        appendLog("Jeda: $jeda detik • Ratio: ${ratio.name} (${ratio.width}x${ratio.height}) • Skala: x$scale")
        appendLog("Mode: $modeName")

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
                    appendLog("GMS akan aktif kembali otomatis.")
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
            openShizukuApp()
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
