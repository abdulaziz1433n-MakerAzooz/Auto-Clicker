package com.makerazooz.autoclicker

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.*
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    // لوحة ألوان داكنة زرقاء مع تباين واضح.
    private val blue = Color.rgb(45, 135, 255)
    private val cyan = Color.rgb(70, 190, 235)
    private val ink = Color.rgb(232, 241, 252)
    private val muted = Color.rgb(151, 174, 201)
    private val page = Color.rgb(9, 18, 32)
    private val panel = Color.rgb(17, 32, 53)
    private val field = Color.rgb(12, 25, 43)
    private val border = Color.rgb(43, 67, 96)
    private val executor = Executors.newSingleThreadScheduledExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var clickTask: ScheduledFuture<*>? = null
    private var clickCount = 0L
    private var maxClicks = 0L
    private var running = false
    private var intervalMs = 1000L

    private lateinit var countLabel: TextView
    private lateinit var statusLabel: TextView
    private lateinit var intervalLabel: TextView
    private lateinit var hourInput: EditText
    private lateinit var minuteInput: EditText
    private lateinit var secondInput: EditText
    private lateinit var milliInput: EditText
    private lateinit var limitInput: EditText
    private lateinit var scriptInput: EditText
    private lateinit var scriptOutput: TextView
    private lateinit var startButton: Button
    private lateinit var content: LinearLayout
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildShell()
        showClickPage()
    }

    private fun buildShell() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(page)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(14))
            setBackgroundColor(panel)
        }
        header.addView(label("AUTO-CLICKER", 12, cyan, true))
        header.addView(label("أداة النقر والتخصيص", 22, ink, true).apply {
            gravity = Gravity.RIGHT
            textDirection = View.TEXT_DIRECTION_RTL
        })
        root.addView(header)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
        }
        root.addView(ScrollView(this).apply { addView(content) },
            LinearLayout.LayoutParams(-1, 0, 1f))

        val nav = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(6), dp(6), dp(6))
            setBackgroundColor(panel)
        }
        nav.addView(navButton("Click") { showClickPage() }, weightParams())
        nav.addView(navButton("Script") { showScriptPage() }, weightParams())
        nav.addView(navButton("Customize") { showCustomizePage() }, weightParams())
        nav.addView(navButton("Settings") { showSettingsPage() }, weightParams())
        root.addView(nav)
        val screen = FrameLayout(this)
        screen.addView(root, FrameLayout.LayoutParams(-1, -1))
        addFloatingControl(screen, "●", "floating_play", 58) {
            if (running) stopClicks() else {
                if (::hourInput.isInitialized) startClicks()
                else toast("افتح صفحة Click أولًا.")
            }
        }
        addFloatingControl(screen, "▦", "floating_panel", 52) {
            showSettingsPage()
        }
        setContentView(screen)
    }

    private fun showClickPage() {
        content.removeAllViews()
        content.addView(sectionTitle("التحكم بالنقر"))
        content.addView(card().apply {
            addView(label("الفاصل بين النقرات", 17, ink, true))
            addView(label("حدد الساعات والدقائق والثواني والميلي ثانية", 13, muted))
            val fields = LinearLayout(this@MainActivity)
            hourInput = numberField("0", "ساعة")
            minuteInput = numberField("0", "دقيقة")
            secondInput = numberField("1", "ثانية")
            milliInput = numberField("0", "ms")
            listOf(hourInput, minuteInput, secondInput, milliInput).forEach {
                fields.addView(it, LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                    marginStart = dp(3); marginEnd = dp(3)
                })
            }
            addView(fields)
            addView(label("أقل فاصل مسموح: 50 ميلي ثانية", 12, muted))
            addView(label("عدد النقرات (0 = غير محدود)", 14, ink, true))
            limitInput = numberField("0", "العدد")
            addView(limitInput, LinearLayout.LayoutParams(-1, dp(52)))
            intervalLabel = label("الفاصل الحالي: 1000 ms", 13, blue, true)
            addView(intervalLabel)
        })
        content.addView(card().apply {
            countLabel = label("0", 38, ink, true).apply { gravity = Gravity.CENTER }
            addView(countLabel)
            addView(label("إجمالي النقرات التجريبية داخل التطبيق", 13, muted).apply {
                gravity = Gravity.CENTER
            })
            statusLabel = label("متوقف", 14, muted, true).apply { gravity = Gravity.CENTER }
            addView(statusLabel)
            startButton = Button(this@MainActivity).apply {
                text = "▶ تشغيل"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(blue, 24)
                setOnClickListener { if (running) stopClicks() else startClicks() }
            }
            addView(startButton, LinearLayout.LayoutParams(-1, dp(54)).apply {
                topMargin = dp(12)
            })
            addView(Button(this@MainActivity).apply {
                text = "إعادة العداد"
                isAllCaps = false
                setTextColor(ink)
                background = rounded(Color.rgb(35, 55, 80), 18)
                setOnClickListener {
                    clickCount = 0
                    countLabel.text = "0"
                }
            })
        })
        content.addView(label(
            "هذا الإصدار يعدّ النقرات داخل التطبيق فقط، ولا يتحكم بالتطبيقات الأخرى.",
            12, muted
        ))
    }

    private fun showScriptPage() {
        content.removeAllViews()
        content.addView(sectionTitle("Script — أوامر Click"))
        content.addView(card().apply {
            addView(label("اكتب أمرًا في كل سطر:", 15, ink, true))
            scriptInput = EditText(this@MainActivity).apply {
                setText("SET_INTERVAL 1000\nSET_COUNT 0\nSTART")
                gravity = Gravity.TOP or Gravity.START
                textSize = 14f
                minLines = 7
                setPadding(dp(12), dp(12), dp(12), dp(12))
                setTextColor(ink)
                setHintTextColor(muted)
                background = rounded(field, 14, border)
                typeface = Typeface.MONOSPACE
            }
            addView(scriptInput, LinearLayout.LayoutParams(-1, dp(190)))
            addView(Button(this@MainActivity).apply {
                text = "تنفيذ الأوامر"
                isAllCaps = false
                setOnClickListener { executeScript(scriptInput.text.toString()) }
            })
            addView(label(
                "الأوامر:\nSET_INTERVAL 1000  — الفاصل بالميلي ثانية\n" +
                    "SET_COUNT 100 — عدد النقرات، و0 بلا حد\n" +
                    "START — تشغيل\nSTOP — إيقاف\nRESET — تصفير العداد",
                13, muted
            ))
            scriptOutput = label("جاهز لتنفيذ الأوامر.", 13, blue)
            addView(scriptOutput)
        })
    }

    private fun showCustomizePage() {
        content.removeAllViews()
        content.addView(sectionTitle("تخصيص Click"))
        content.addView(card().apply {
            addView(label("إعدادات النقر", 17, ink, true))
            addView(label(
                "غيّر الفاصل من صفحة Click أو باستخدام SET_INTERVAL في صفحة Script.",
                14, muted
            ))
            addView(label(
                "عدد النقرات: " + if (maxClicks == 0L) "غير محدود" else maxClicks.toString(),
                14, blue, true
            ))
            addView(label("الحد الأدنى للفاصل 50 ms لتقليل ضغط المعالج.", 13, muted))
        })
    }

    private fun showSettingsPage() {
        content.removeAllViews()
        content.addView(sectionTitle("الإعدادات"))
        content.addView(card().apply {
            addView(label("الأدوات العائمة", 17, ink, true))
            addView(label("إظهار دائرة ومربع قابلين للسحب فوق التطبيقات الأخرى. هذه أدوات تحكم مرئية فقط ولا تنفذ نقرات داخل التطبيقات.", 13, muted))
            addView(Button(this@MainActivity).apply {
                text = "إظهار الأدوات العائمة"
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = rounded(blue, 18)
                setOnClickListener {
                    if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + packageName))
                        startActivity(intent)
                        toast("فعّل السماح بالظهور فوق التطبيقات، ثم ارجع إلى التطبيق.")
                    } else {
                        startService(Intent(this@MainActivity, FloatingOverlayService::class.java))
                        toast("تم تشغيل الأدوات العائمة.")
                    }
                }
            })
            addView(Button(this@MainActivity).apply {
                text = "إخفاء الأدوات العائمة"
                isAllCaps = false
                setTextColor(ink)
                background = rounded(Color.rgb(35, 55, 80), 18)
                setOnClickListener {
                    stopService(Intent(this@MainActivity, FloatingOverlayService::class.java))
                    toast("تم إخفاء الأدوات العائمة.")
                }
            })
        })
        content.addView(card().apply {
            addView(label("حماية الأداء", 17, ink, true))
            addView(label(
                "مؤقت واحد فقط، تحديثات واجهة عبر Main Thread، وإلغاء المؤقت عند مغادرة التطبيق.",
                13, muted
            ))
            addView(label("الإصدار 1.0", 12, muted))
        })
    }

    private fun startClicks() {
        if (running) return
        val h = hourInput.text.toString().toLongOrNull() ?: 0L
        val m = minuteInput.text.toString().toLongOrNull() ?: 0L
        val s = secondInput.text.toString().toLongOrNull() ?: 0L
        val ms = milliInput.text.toString().toLongOrNull() ?: 0L
        if (h !in 0..23 || m !in 0..59 || s !in 0..59 || ms !in 0..999) {
            toast("تحقق من القيم المدخلة.")
            return
        }
        intervalMs = h * 3_600_000L + m * 60_000L + s * 1000L + ms
        if (intervalMs < 50L) {
            intervalMs = 50L
            toast("تم ضبط الفاصل إلى الحد الأدنى 50 ms.")
        }
        maxClicks = limitInput.text.toString().toLongOrNull() ?: 0L
        if (maxClicks < 0L) {
            toast("عدد النقرات لا يمكن أن يكون سالبًا.")
            return
        }
        intervalLabel.text = "الفاصل الحالي: $intervalMs ms"
        running = true
        statusLabel.text = "يعمل الآن"
        startButton.text = "■ إيقاف"
        clickTask = executor.scheduleAtFixedRate({
            if (running) {
                clickCount += 1
                val done = maxClicks > 0L && clickCount >= maxClicks
                mainHandler.post {
                    if (!isFinishing && !isDestroyed) {
                        countLabel.text = clickCount.toString()
                        if (done) stopClicks()
                    }
                }
            }
        }, intervalMs, intervalMs, TimeUnit.MILLISECONDS)
    }

    private fun stopClicks() {
        running = false
        clickTask?.cancel(false)
        clickTask = null
        if (::statusLabel.isInitialized) statusLabel.text = "متوقف"
        if (::startButton.isInitialized) startButton.text = "▶ تشغيل"
    }

    private fun executeScript(source: String) {
        try {
            val commands = source.lines().map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") }
            for (line in commands) {
                val parts = line.split(Regex("\\s+"), limit = 2)
                when (parts[0].uppercase()) {
                    "SET_INTERVAL" -> {
                        val value = parts.getOrNull(1)?.toLongOrNull()
                            ?: error("SET_INTERVAL يحتاج رقمًا.")
                        require(value in 50L..86_399_999L) { "الفاصل يجب أن يكون بين 50 و86399999 ms." }
                        intervalMs = value
                        if (::intervalLabel.isInitialized) intervalLabel.text = "الفاصل الحالي: $intervalMs ms"
                    }
                    "SET_COUNT" -> {
                        val value = parts.getOrNull(1)?.toLongOrNull()
                            ?: error("SET_COUNT يحتاج عددًا صحيحًا.")
                        require(value >= 0L) { "عدد النقرات لا يمكن أن يكون سالبًا." }
                        maxClicks = value
                    }
                    "START" -> {
                        if (!::hourInput.isInitialized) {
                            toast("افتح صفحة Click أولًا ثم نفّذ START.")
                            return
                        }
                        val totalSeconds = intervalMs / 1000L
                        hourInput.setText((totalSeconds / 3600L).toString())
                        minuteInput.setText(((totalSeconds % 3600L) / 60L).toString())
                        secondInput.setText((totalSeconds % 60L).toString())
                        milliInput.setText((intervalMs % 1000L).toString())
                        limitInput.setText(maxClicks.toString())
                        startClicks()
                    }
                    "STOP" -> stopClicks()
                    "RESET" -> {
                        clickCount = 0L
                        if (::countLabel.isInitialized) countLabel.text = "0"
                    }
                    else -> error("أمر غير معروف: ${parts[0]}")
                }
            }
            if (::scriptOutput.isInitialized) scriptOutput.text = "تم تنفيذ الأوامر."
        } catch (e: Exception) {
            if (::scriptOutput.isInitialized) scriptOutput.text = "خطأ: ${e.message}"
        }
    }


    // أزرار عائمة داخل التطبيق فقط؛ لا ترسل لمسًا إلى تطبيقات أخرى.
    private fun addFloatingControl(
        parent: FrameLayout,
        caption: String,
        preferenceKey: String,
        sizeDp: Int,
        action: () -> Unit
    ) {
        val prefs = getSharedPreferences("floating_controls", MODE_PRIVATE)
        val button = TextView(this).apply {
            text = caption
            textSize = if (sizeDp > 54) 25f else 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(
                if (caption == "●") blue else ink,
                sizeDp
            )
            elevation = dp(8).toFloat()
            contentDescription = if (caption == "●") "تشغيل أو إيقاف العداد التجريبي" else "فتح الإعدادات"
        }
        val savedX = prefs.getInt("${preferenceKey}_x", -1)
        val savedY = prefs.getInt("${preferenceKey}_y", -1)
        val params = FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp), Gravity.TOP or Gravity.END).apply {
            rightMargin = if (savedX >= 0) savedX else dp(18)
            topMargin = if (savedY >= 0) savedY else dp(if (caption == "●") 220 else 292)
        }
        parent.addView(button, params)

        var downRawX = 0f
        var downRawY = 0f
        var startRight = params.rightMargin
        var startTop = params.topMargin
        var dragged = false
        button.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startRight = (view.layoutParams as FrameLayout.LayoutParams).rightMargin
                    startTop = (view.layoutParams as FrameLayout.LayoutParams).topMargin
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downRawX).toInt()
                    val dy = (event.rawY - downRawY).toInt()
                    if (kotlin.math.abs(dx) > dp(4) || kotlin.math.abs(dy) > dp(4)) dragged = true
                    if (dragged) {
                        val p = view.layoutParams as FrameLayout.LayoutParams
                        p.rightMargin = (startRight - dx).coerceAtLeast(0)
                        p.topMargin = (startTop + dy).coerceAtLeast(0)
                        view.layoutParams = p
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragged) {
                        val p = view.layoutParams as FrameLayout.LayoutParams
                        prefs.edit()
                            .putInt("${preferenceKey}_x", p.rightMargin)
                            .putInt("${preferenceKey}_y", p.topMargin)
                            .apply()
                    } else {
                        view.performClick()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
        button.setOnClickListener { action() }
    }

    private fun sectionTitle(text: String) = label(text, 21, ink, true).apply {
        gravity = Gravity.RIGHT
        textDirection = View.TEXT_DIRECTION_RTL
        setPadding(0, 0, 0, dp(12))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(panel, 20, border)
        elevation = dp(2).toFloat()
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(14)
        }
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun numberField(value: String, hintText: String) = EditText(this).apply {
        setText(value)
        hint = hintText
        textSize = 14f
        gravity = Gravity.CENTER
        inputType = android.text.InputType.TYPE_CLASS_NUMBER
        setSingleLine(true)
        setPadding(dp(3), dp(4), dp(3), dp(4))
        setTextColor(ink)
        setHintTextColor(muted)
        background = rounded(field, 12, border)
    }

    private fun navButton(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 11f
        setTextColor(ink)
        background = rounded(Color.rgb(28, 47, 72), 14)
        setOnClickListener { action() }
    }

    private fun weightParams() = LinearLayout.LayoutParams(0, dp(48), 1f)

    private fun rounded(color: Int, radius: Int, stroke: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onPause() {
        super.onPause()
        stopClicks()
    }

    override fun onDestroy() {
        stopClicks()
        executor.shutdownNow()
        super.onDestroy()
    }
}
