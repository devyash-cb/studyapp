package com.devyash.studyapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class BlockedSiteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
        val domain = intent.getStringExtra("domain").orEmpty()
        window.statusBarColor = android.graphics.Color.parseColor(if (dark) "#13100D" else "#F4EFE6")
        window.navigationBarColor = android.graphics.Color.parseColor(if (dark) "#13100D" else "#F4EFE6")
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
