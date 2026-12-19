package com.devyash.studyapp

import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.ComponentActivity

/** Fail closed if Android or the device vendor forces Vigil into multi-window or PiP. */
abstract class SingleWindowActivity : ComponentActivity() {
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        if (isInMultiWindowMode) {
            Toast.makeText(this, "Split-screen is disabled for Vigil.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            Toast.makeText(this, "Picture-in-picture is disabled for Vigil.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
