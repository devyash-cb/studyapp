package com.devyash.studyapp

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.os.Handler
import android.os.Looper
import kotlin.math.abs

/**
 * Lightweight floating control owned by the enabled accessibility service.
 * It uses one window and updates only when the service asks it to refresh.
 */
internal class AssistiveBallController(
    private val context: Context,
    private val onScreenSelect: () -> Unit,
    private val onOpenVigil: () -> Unit,
    private val onOpenStudyBrowser: () -> Unit,
    private val onTimerAction: (String) -> Unit
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val prefs = context.getSharedPreferences("vigil_assistive_ball", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private var ball: TextView? = null
    private var menu: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0
    private var moved = false
    private var holdTriggered = false
    private var holdTask: Runnable? = null
    private var lastMoveX = 0f
    private var lastMoveY = 0f
    private var lastMoveAt = 0L
    private var velocityX = 0f
    private var velocityY = 0f
    private var flingTask: Runnable? = null
    private var cachedIconUri: String? = null
    private var cachedIcon: Drawable? = null

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
    private fun size() = prefs.getInt("size_dp", 54).coerceIn(42, 84)
    private fun border() = prefs.getInt("border_dp", 3).coerceIn(1, 8)

    fun show() {
        if (ball != null) return
        val view = TextView(context).apply {
            text = "V"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            elevation = dp(12).toFloat()
            contentDescription = "Vigil assistive ball. Tap for controls. Hold for screen selection."
        }
        val p = WindowManager.LayoutParams(
            dp(size()), dp(size()), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("x", dp(18)).coerceAtLeast(0)
            y = prefs.getInt("y", dp(180)).coerceAtLeast(0)
        }
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startX = p.x; startY = p.y
                    lastMoveX = e.rawX; lastMoveY = e.rawY; lastMoveAt = android.os.SystemClock.uptimeMillis()
                    velocityX = 0f; velocityY = 0f
                    flingTask?.let(handler::removeCallbacks); flingTask = null
                    moved = false; holdTriggered = false
                    val task = Runnable {
                        if (!moved) {
                            holdTriggered = true
                            closeMenu()
                            onScreenSelect()
                        }
                    }
                    holdTask = task
                    handler.postDelayed(task, 3_000L)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt()
                    val dy = (e.rawY - downY).toInt()
                    if (abs(dx) + abs(dy) > dp(7)) {
                        moved = true
                        holdTask?.let(handler::removeCallbacks)
                        p.x = (startX + dx).coerceIn(0, (context.resources.displayMetrics.widthPixels - v.width).coerceAtLeast(0))
                        p.y = (startY + dy).coerceIn(0, (context.resources.displayMetrics.heightPixels - v.height).coerceAtLeast(0))
                        val now = android.os.SystemClock.uptimeMillis()
                        val dt = (now - lastMoveAt).coerceAtLeast(1L).toFloat()
                        velocityX = (e.rawX - lastMoveX) / dt * 16f
                        velocityY = (e.rawY - lastMoveY) / dt * 16f
                        lastMoveX = e.rawX; lastMoveY = e.rawY; lastMoveAt = now
                        runCatching { wm.updateViewLayout(v, p) }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    holdTask?.let(handler::removeCallbacks)
                    prefs.edit().putInt("x", p.x).putInt("y", p.y).apply()
                    if (moved && e.actionMasked == MotionEvent.ACTION_UP) fling(v, p, velocityX, velocityY)
                    if (!moved && !holdTriggered && e.actionMasked == MotionEvent.ACTION_UP) toggleMenu()
                    true
                }
                else -> true
            }
        }
        params = p
        runCatching { wm.addView(view, p); ball = view }.onFailure {
            Toast.makeText(context, "Vigil ball could not be displayed. Check overlay permission.", Toast.LENGTH_SHORT).show()
        }
    }

    fun refresh(timerActive: Boolean, phase: String, secondsRemaining: Long = 0L) {
        val view = ball ?: return
        val running = timerActive
        val p = params
        if (running) {
            view.textSize = 10f
            view.text = String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", secondsRemaining.coerceAtLeast(0L) / 3600L, (secondsRemaining.coerceAtLeast(0L) / 60L) % 60L, secondsRemaining.coerceAtLeast(0L) % 60L)
            p?.let { it.width = dp(92); it.height = dp(48); it.x = it.x.coerceIn(0, (context.resources.displayMetrics.widthPixels - it.width).coerceAtLeast(0)); runCatching { wm.updateViewLayout(view, it) } }
        } else {
            view.textSize = 20f
            view.text = "V"
            p?.let { it.width = dp(size()); it.height = dp(size()); runCatching { wm.updateViewLayout(view, it) } }
        }
        val color = when (phase) {
            "unexpected" -> Color.rgb(239, 68, 68)
            "break" -> Color.rgb(245, 158, 11)
            "study", "overtime" -> Color.rgb(16, 185, 129)
            "paused" -> Color.rgb(148, 163, 184)
            "select" -> Color.rgb(99, 102, 241)
            else -> Color.rgb(99, 102, 241)
        }
        if (phase == "select") {
            val outer = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(
                Color.rgb(34, 211, 238), Color.rgb(99, 102, 241), Color.rgb(217, 70, 239), Color.rgb(34, 211, 238)
            )).apply { shape = GradientDrawable.OVAL }
            val inner = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.rgb(18, 24, 39)) }
            view.background = android.graphics.drawable.LayerDrawable(arrayOf(outer, inner)).apply {
                val inset = dp(border()).coerceAtLeast(1)
                setLayerInset(1, inset, inset, inset, inset)
            }
        } else {
            view.background = GradientDrawable().apply {
                shape = if (running) GradientDrawable.RECTANGLE else GradientDrawable.OVAL
                cornerRadius = if (running) dp(18).toFloat() else dp(size()).toFloat()
                setColor(Color.rgb(18, 24, 39))
                setStroke(dp(border()), color)
            }
        }
        applyCustomIcon(view, running)
    }

    private fun applyCustomIcon(view: TextView, running: Boolean) {
        val raw = prefs.getString("custom_icon_uri", null)
        if (raw.isNullOrBlank()) {
            cachedIconUri = null; cachedIcon = null
            view.setCompoundDrawables(null, null, null, null)
            if (!FocusTimerStore.snapshot(context).active) view.text = "V"
            return
        }
        val cropKey = raw + ":" + prefs.getInt("icon_crop_x", 50) + ":" + prefs.getInt("icon_crop_y", 50) + ":" + prefs.getInt("icon_crop_zoom", 100)
        if (cachedIconUri != cropKey) {
            cachedIcon = runCatching {
                val uri = Uri.parse(raw)
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 640) sample *= 2
                val options = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                val bitmap = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, options) }
                if (bitmap == null) null else CircleCropIcon(bitmap, dp((size() * 0.66f).toInt()).coerceAtLeast(dp(24)), prefs.getInt("icon_crop_x", 50), prefs.getInt("icon_crop_y", 50), prefs.getInt("icon_crop_zoom", 100))
            }.getOrNull()
            cachedIconUri = cropKey
        }
        val drawable = cachedIcon
        if (drawable != null) { if (!running) view.text = ""; view.setCompoundDrawables(null, drawable, null, null) }
        else { prefs.edit().remove("custom_icon_uri").apply(); cachedIconUri = null; view.text = if (running) view.text else "V" }
    }

    private fun fling(view: View, p: WindowManager.LayoutParams, initialX: Float, initialY: Float) {
        var vx = initialX.coerceIn(-30f, 30f)
        var vy = initialY.coerceIn(-30f, 30f)
        if (abs(vx) + abs(vy) < 5f) return
        val maxX = (context.resources.displayMetrics.widthPixels - view.width).coerceAtLeast(0)
        val maxY = (context.resources.displayMetrics.heightPixels - view.height).coerceAtLeast(0)
        var frames = 0
        val task = object : Runnable {
            override fun run() {
                if (ball !== view || frames++ > 42) return
                p.x += vx.toInt(); p.y += vy.toInt()
                if (p.x < 0 || p.x > maxX) { p.x = p.x.coerceIn(0,maxX); vx = -vx * .48f }
                if (p.y < 0 || p.y > maxY) { p.y = p.y.coerceIn(0,maxY); vy = -vy * .48f }
                runCatching { wm.updateViewLayout(view,p) }
                vx *= .88f; vy *= .88f
                prefs.edit().putInt("x",p.x).putInt("y",p.y).apply()
                if (abs(vx)+abs(vy)>1.2f) handler.postDelayed(this,16L) else flingTask=null
            }
        }
        flingTask=task
        handler.post(task)
    }

    private fun toggleMenu() {
        if (menu != null) { closeMenu(); return }
        val state = FocusTimerStore.snapshot(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(17, 23, 37))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(77, 88, 119))
            }
            elevation = dp(18).toFloat()
        }
        fun item(label: String, action: () -> Unit) {
            val row = TextView(context).apply {
                text = label; textSize = 14f; setTextColor(Color.WHITE)
                setPadding(dp(16), dp(12), dp(16), dp(12))
                setOnClickListener { closeMenu(); action() }
            }
            root.addView(row, LinearLayout.LayoutParams(dp(220), -2))
        }
        if (state.active) {
            item("⏸  " + if (state.paused) "Resume timer" else "Pause timer") { onTimerAction("toggle_pause") }
            when (state.phase) {
                "unexpected" -> item("✓  End unexpected break") { onTimerAction("end_unexpected") }
                "break" -> item("▶  Resume study") { onTimerAction("resume_study") }
                else -> {
                    item("☕  Take a break") { onTimerAction("break") }
                    item("!  Unexpected break") { onTimerAction("unexpected") }
                }
            }
            item("Finish timer") { onTimerAction("finish") }
        } else {
            item("▶  Start timer") { onTimerAction("start") }
        }
        item("Open Vigil") { onOpenVigil() }
        item("Open PW") { onTimerAction("open_pw") }
        if (!state.active) item("Open study browser") { onOpenStudyBrowser() }
        item("Ball size & border") { showAppearanceMenu() }
        item("Choose custom PNG/JPEG icon") { runCatching { context.startActivity(Intent(context, AssistiveIconPickerActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { Toast.makeText(context, "Could not open image picker.", Toast.LENGTH_SHORT).show() } }
        if (prefs.getString("custom_icon_uri", null) != null) item("Use default Vigil icon") { prefs.edit().remove("custom_icon_uri").apply(); refresh(state.active, state.phase) }
        val screen = context.resources.displayMetrics
        val p = WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (prefs.getInt("x", dp(18)) + dp(size()) + dp(8)).coerceAtMost(screen.widthPixels - dp(240))
            y = prefs.getInt("y", dp(180)).coerceIn(dp(24), screen.heightPixels - dp(360))
        }
        runCatching { wm.addView(root, p); menu = root }
    }

    private fun showAppearanceMenu() {
        closeMenu()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply { setColor(Color.rgb(17,23,37)); cornerRadius=dp(16).toFloat() }
        }
        fun control(title: String, key: String, initial: Int, min: Int, max: Int) {
            val label = TextView(context).apply { setTextColor(Color.WHITE); textSize=13f; setPadding(0,dp(8),0,dp(4)); text="$title: $initial" }
            val seek = android.widget.SeekBar(context).apply {
                this.max = max-min; progress=initial-min
                setOnSeekBarChangeListener(object: android.widget.SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: android.widget.SeekBar?, p: Int, fromUser: Boolean) {
                        val value=min+p; label.text="$title: $value"
                        if(fromUser) prefs.edit().putInt(key,value).apply()
                    }
                    override fun onStartTrackingTouch(s: android.widget.SeekBar?) {}
                    override fun onStopTrackingTouch(s: android.widget.SeekBar?) { rebuildBall() }
                })
            }
            root.addView(label); root.addView(seek)
        }
        control("Ball size (dp)","size_dp",size(),42,84)
        control("Border width (dp)","border_dp",border(),1,8)
        val done=TextView(context).apply { text="DONE";setTextColor(Color.WHITE);gravity=Gravity.END;setPadding(dp(8),dp(12),dp(8),dp(6));setOnClickListener{runCatching{wm.removeView(root)};rebuildBall()} }
        root.addView(done)
        val p=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT)
            .apply { gravity=Gravity.CENTER }
        runCatching { wm.addView(root,p);menu=root }
    }

    private fun rebuildBall() {
        val old=ball ?: return
        val p=params ?: return
        runCatching { wm.removeView(old) }
        ball=null;params=null
        show()
        val current=FocusTimerStore.snapshot(context)
        refresh(current.active,current.phase)
    }

    private fun closeMenu() {
        menu?.let { runCatching { wm.removeView(it) } }
        menu=null
    }

    fun raiseAboveAppOverlays() {
        val view = ball ?: return
        val layout = params ?: return
        runCatching {
            wm.removeView(view)
            wm.addView(view, layout)
            ball = view
        }
    }

    fun hide() {
        holdTask?.let(handler::removeCallbacks); holdTask=null
        flingTask?.let(handler::removeCallbacks); flingTask=null
        closeMenu()
        ball?.let { runCatching { wm.removeView(it) } }
        ball=null;params=null
    }
}


private class CircleCropIcon(private val bitmap: Bitmap, private val dimension: Int, private val cropX: Int, private val cropY: Int, private val zoom: Int) : Drawable() {
    private val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = this@CircleCropIcon.shader }
    private val rect = RectF()
    private val matrix = android.graphics.Matrix()
    override fun draw(canvas: Canvas) {
        rect.set(bounds)
        val side = minOf(rect.width(), rect.height())
        val scale = maxOf(side / bitmap.width.toFloat(), side / bitmap.height.toFloat()) * (zoom / 100f)
        val extraX = (bitmap.width * scale - side).coerceAtLeast(0f)
        val extraY = (bitmap.height * scale - side).coerceAtLeast(0f)
        matrix.setScale(scale, scale)
        matrix.postTranslate(rect.left - extraX * cropX / 100f, rect.top - extraY * cropY / 100f)
        shader.setLocalMatrix(matrix)
        canvas.drawCircle(rect.centerX(), rect.centerY(), side / 2f, paint)
    }
    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter }
    @Deprecated("Deprecated by Android") override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    override fun getIntrinsicWidth(): Int = dimension
    override fun getIntrinsicHeight(): Int = dimension
}
