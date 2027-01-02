package com.devyash.studyapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.graphics.PixelFormat
import android.view.Gravity
import kotlin.math.abs

internal class ScreenSelectionOverlay(
    context: Context,
    private val screenshot: Bitmap,
    private val onSelected: (Bitmap) -> Unit,
    private val onCancel: () -> Unit
) : View(context) {
    private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99000000.toInt() }
    private val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.TRANSPARENT; xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 3f
    }
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textSize = 42f; textAlign = Paint.Align.CENTER; typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private var startX = 0f
    private var startY = 0f
    private var endX = 0f
    private var endY = 0f
    private var selecting = false
    private var complete = false

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val dst = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawBitmap(screenshot, null, dst, null)
        canvas.drawRect(dst, shade)
        if (selecting || complete) {
            val rect = RectF(minOf(startX,endX), minOf(startY,endY), maxOf(startX,endX), maxOf(startY,endY))
            val save = canvas.saveLayer(dst, null)
            canvas.drawRect(rect, clear)
            canvas.restoreToCount(save)
            canvas.drawRect(rect, outline)
        } else {
            canvas.drawText("Drag to select a screen area", width/2f, height/2f, hint)
            hint.textSize = 27f
            canvas.drawText("Tap outside the selection to cancel", width/2f, height/2f+52f, hint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX=event.x; startY=event.y; endX=startX; endY=startY; selecting=true; invalidate(); return true
            }
            MotionEvent.ACTION_MOVE -> { endX=event.x; endY=event.y; invalidate(); return true }
            MotionEvent.ACTION_UP -> {
                endX=event.x; endY=event.y; selecting=false
                val left=minOf(startX,endX).coerceIn(0f,width.toFloat())
                val top=minOf(startY,endY).coerceIn(0f,height.toFloat())
                val right=maxOf(startX,endX).coerceIn(0f,width.toFloat())
                val bottom=maxOf(startY,endY).coerceIn(0f,height.toFloat())
                if (abs(right-left)<36f || abs(bottom-top)<36f) { onCancel(); return true }
                val sx=screenshot.width.toFloat()/width.coerceAtLeast(1)
                val sy=screenshot.height.toFloat()/height.coerceAtLeast(1)
                val crop=Bitmap.createBitmap(screenshot,
                    (left*sx).toInt().coerceIn(0,screenshot.width-1),
                    (top*sy).toInt().coerceIn(0,screenshot.height-1),
                    ((right-left)*sx).toInt().coerceIn(1,screenshot.width-(left*sx).toInt().coerceAtLeast(0)),
                    ((bottom-top)*sy).toInt().coerceIn(1,screenshot.height-(top*sy).toInt().coerceAtLeast(0)))
                onSelected(crop)
                return true
            }
        }
        return true
    }

    companion object {
        fun attach(context: Context, screenshot: Bitmap, onSelected: (Bitmap)->Unit, onCancel: ()->Unit): Pair<ScreenSelectionOverlay, WindowManager> {
            val wm=context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val view=ScreenSelectionOverlay(context,screenshot,onSelected,onCancel)
            val params=WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.START }
            wm.addView(view,params)
            return view to wm
        }
    }
}
