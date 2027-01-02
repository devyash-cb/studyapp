package com.devyash.studyapp

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

class AssistiveIconPickerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        runCatching { startActivityForResult(picker, 7301) }.onFailure {
            Toast.makeText(this, "Image picker unavailable.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @Deprecated("Activity result API retained for this tiny transparent picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 7301 && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data
            if (uri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                getSharedPreferences("vigil_assistive_ball", MODE_PRIVATE).edit()
                    .putString("custom_icon_uri", uri.toString()).apply()
            }
        }
        finish()
    }
}
