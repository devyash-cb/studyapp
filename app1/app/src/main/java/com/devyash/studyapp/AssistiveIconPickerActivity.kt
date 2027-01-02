package com.devyash.studyapp

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class AssistiveIconPickerActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("vigil_assistive_ball", MODE_PRIVATE) }
    private var chosen: Uri? = null
    private var bitmap: Bitmap? = null
    private lateinit var preview: ImageView
    private var xPosition = 50
    private var yPosition = 50
    private var zoom = 100
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"; addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) }
        runCatching { startActivityForResult(picker, 7301) }.onFailure { finish() }
    }

    @Deprecated("Activity result API retained for this lightweight picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 7301 || resultCode != RESULT_OK || data?.data == null) { finish(); return }
        chosen = data.data
        runCatching { contentResolver.takePersistableUriPermission(chosen!!, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        bitmap = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(chosen!!)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1200) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            contentResolver.openInputStream(chosen!!)?.use { BitmapFactory.decodeStream(it, null, options) }
        }.getOrNull()
        if (bitmap == null) { Toast.makeText(this, "Could not read that image.", Toast.LENGTH_SHORT).show(); finish(); return }
        showCropEditor()
    }

    private fun showCropEditor() {
        val image = bitmap ?: return
        xPosition = prefs.getInt("icon_crop_x", 50); yPosition = prefs.getInt("icon_crop_y", 50); zoom = prefs.getInt("icon_crop_zoom", 100)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(dp(20), dp(20), dp(20), dp(16)); setBackgroundColor(0xff101827.toInt()) }
        val title = TextView(this).apply { text = "CROP YOUR BALL ICON"; textSize = 16f; setTextColor(-1); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14)) }
        root.addView(title)
        preview = ImageView(this).apply { setImageBitmap(image); scaleType = ImageView.ScaleType.MATRIX; background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xff202b40.toInt()) }; clipToOutline = true; outlineProvider = ViewOutlineProvider.BACKGROUND }
        root.addView(preview, LinearLayout.LayoutParams(dp(230), dp(230)))
        preview.post { updateCropMatrix() }
        fun slider(label: String, initial: Int, changed: (Int) -> Unit) {
            root.addView(TextView(this).apply { text = label; setTextColor(0xffdbeafe.toInt()); textSize = 12f; setPadding(0, dp(12), 0, dp(3)) })
            root.addView(SeekBar(this).apply { max = 100; progress = initial; setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener { override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if (user) { changed(p); updateCropMatrix() } }; override fun onStartTrackingTouch(s: SeekBar?) {}; override fun onStopTrackingTouch(s: SeekBar?) {} }) })
        }
        slider("Horizontal crop", xPosition) { xPosition = it }
        slider("Vertical crop", yPosition) { yPosition = it }
        slider("Zoom", zoom - 100) { zoom = 100 + it }
        val save = TextView(this).apply { text = "SAVE ICON"; gravity = Gravity.CENTER; textSize = 14f; setTextColor(-1); setPadding(0, dp(16), 0, dp(8)); setOnClickListener {
            prefs.edit().putString("custom_icon_uri", chosen.toString()).putInt("icon_crop_x", xPosition).putInt("icon_crop_y", yPosition).putInt("icon_crop_zoom", zoom).apply()
            Toast.makeText(this@AssistiveIconPickerActivity, "Assistive ball icon saved.", Toast.LENGTH_SHORT).show(); finish()
        } }
        root.addView(save, LinearLayout.LayoutParams(-1, -2))
        val cancel = TextView(this).apply { text = "CANCEL"; gravity = Gravity.CENTER; setTextColor(0xffa5b4fc.toInt()); setPadding(0, dp(8), 0, dp(8)); setOnClickListener { finish() } }
        root.addView(cancel, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun updateCropMatrix() {
        if (!::preview.isInitialized) return
        val image = bitmap ?: return
        val w = preview.width.toFloat(); val h = preview.height.toFloat()
        if (w <= 0f || h <= 0f) return
        val base = maxOf(w / image.width, h / image.height)
        val scale = base * (zoom / 100f)
        val extraX = (image.width * scale - w).coerceAtLeast(0f)
        val extraY = (image.height * scale - h).coerceAtLeast(0f)
        val matrix = Matrix().apply { setScale(scale, scale); postTranslate(-extraX * xPosition / 100f, -extraY * yPosition / 100f) }
        preview.imageMatrix = matrix
    }

    override fun onDestroy() { super.onDestroy(); bitmap?.recycle(); bitmap = null }
}
