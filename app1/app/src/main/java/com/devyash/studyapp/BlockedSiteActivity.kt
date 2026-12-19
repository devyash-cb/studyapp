package com.devyash.studyapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class BlockedSiteActivity : SingleWindowActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
        val domain = intent.getStringExtra("domain").orEmpty()
        window.statusBarColor = android.graphics.Color.parseColor(if (dark) "#13100D" else "#F4EFE6")
        window.navigationBarColor = android.graphics.Color.parseColor(if (dark) "#13100D" else "#F4EFE6")
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (dark) 0 else
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        setContent {
            VigilAtelierTheme(dark) {
                BlockedSiteScreen(
                    domain = domain,
                    onBrowser = {
                        startActivity(android.content.Intent(this, BrowserActivity::class.java))
                        finish()
                    },
                    onClose = { finish() }
                )
            }
        }
    }
}
