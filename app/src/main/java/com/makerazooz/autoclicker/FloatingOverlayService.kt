package com.makerazooz.autoclicker

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * واجهة عائمة مرئية فقط.
 * لا تستخدم Accessibility ولا ترسل إيماءات أو نقرات إلى التطبيقات الأخرى.
 */
class FloatingOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var circleView: TextView? = null
    private var squareView: TextView? = null
    private var panelView: LinearLayout? = null

    private val blue = Color.rgb(45, 135, 255)
    private val dark = Color.rgb(17, 32, 53)
    private val light = Color.rgb(232, 241, 252)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (circleView == null) createControls()
        return START_NOT_STICKY
    }

    private fun createControls() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        circleView = makeControl("●", blue, 58).also { view ->
            addOverlay(view, 18, 230)
            view.setOnClickListener { togglePanel() }
            makeDraggable(view)
        }

        squareView = makeControl("▦", Color.rgb(32, 55, 82), 52).also { view ->
            addOverlay(view, 18, 300)
            view.setOnClickListener { togglePanel() }
            makeDraggable(view)
        }
    }

    private fun makeControl(text: String, color: Int, sizeDp: Int) =
        TextView(this).apply {
            this.text = text
            textSize = if (sizeDp > 54) 24f else 21f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = shape(color, sizeDp)
            elevation = dp(8).toFloat()
            contentDescription = "زر عائم قابل للسحب"
        }

    private fun addOverlay(view: View, xDp: Int, yDp: Int) {
        val params = WindowManager.LayoutParams(
            dp(if (view === circleView) 58 else 52),
            dp(if (view === circleView) 58 else 52),
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(xDp)
            y = dp(yDp)
        }
        windowManager.addView(view, params)
    }

    private fun makeDraggable(view: View) {
        var downX = 0f
        var downY = 0f
        var initialX = 0
        var initialY = 0
        var moved = false
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    val p = v.layoutParams as WindowManager.LayoutParams
                    initialX = p.x
                    initialY = p.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) > dp(4) || kotlin.math.abs(dy) > dp(4)) moved = true
                    if (moved) {
                        val p = v.layoutParams as WindowManager.LayoutParams
                        p.x = (initialX + dx).coerceAtLeast(0)
                        p.y = (initialY + dy).coerceAtLeast(0)
                        windowManager.updateViewLayout(v, p)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) v.performClick()
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
    }

    private fun togglePanel() {
        if (panelView != null) {
            removePanel()
            return
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = roundedRect(dark, 20)
            elevation = dp(12).toFloat()
        }
        panel.addView(TextView(this).apply {
            text = "لوحة التحكم العائمة"
            textSize = 17f
            setTextColor(light)
            setTypeface(typeface, Typeface.BOLD)
        })
        panel.addView(TextView(this).apply {
            text = "واجهة تجريبية مرئية فقط. لا تنفذ نقرات داخل التطبيقات الأخرى."
            textSize = 13f
            setTextColor(Color.rgb(151, 174, 201))
            setPadding(0, dp(8), 0, dp(8))
        })
        panel.addView(TextView(this).apply {
            text = "إغلاق اللوحة"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = roundedRect(blue, 14)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setOnClickListener { removePanel() }
        })
        panelView = panel
        val params = WindowManager.LayoutParams(
            dp(250), WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(110)
        }
        windowManager.addView(panel, params)
    }

    private fun removePanel() {
        panelView?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
        }
        panelView = null
    }

    private fun overlayType() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

    private fun shape(color: Int, sizeDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(sizeDp / 2).toFloat()
    }

    private fun roundedRect(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        removePanel()
        circleView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        squareView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        circleView = null
        squareView = null
        super.onDestroy()
    }
}
