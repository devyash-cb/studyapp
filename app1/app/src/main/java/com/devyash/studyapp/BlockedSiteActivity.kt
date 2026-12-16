package com.devyash.studyapp

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class BlockedSiteActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF0B1020.toInt())
        }
        box.addView(TextView(this).apply {
            text = "Site blocked by Vigil"
            textSize = 24f
            setTextColor(-1)
            gravity = Gravity.CENTER
        })
        box.addView(TextView(this).apply {
            text = intent.getStringExtra("domain").orEmpty() + " is on your distraction blocklist."
            textSize = 16f
            setTextColor(0xFFB8C1D9.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 16)
        })
        box.addView(Button(this).apply {
            text = "Open Vigil browser"
            setOnClickListener {
                startActivity(android.content.Intent(this@BlockedSiteActivity, BrowserActivity::class.java))
                finish()
            }
        })
        box.addView(Button(this).apply {
            text = "Close"
            setOnClickListener { finish() }
        })
        setContentView(box)
    }
}
