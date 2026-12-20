package com.devyash.studyapp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import java.io.File
import java.io.FileOutputStream

object AppIconCache {
    private val memory = LruCache<String, Bitmap>(96)

    fun load(context: Context, packageName: String): Bitmap? {
        memory.get(packageName)?.let { return it }
        val file = cacheFile(context, packageName)
        val cached = if (file.isFile) BitmapFactory.decodeFile(file.absolutePath) else null
        if (cached != null) {
            memory.put(packageName, cached)
            return cached
        }
        val loaded = runCatching {
            context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96)
        }.getOrNull() ?: return null
        runCatching {
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { loaded.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        memory.put(packageName, loaded)
        return loaded
    }

    fun prewarm(context: Context) {
        val packages = runCatching {
            context.packageManager.getInstalledApplications(0).map { it.packageName }.distinct()
        }.getOrDefault(emptyList())
        packages.forEach { load(context, it) }
    }

    private fun cacheFile(context: Context, packageName: String): File {
        val safe = packageName.replace(Regex("[^A-Za-z0-9_.-]"), "_")
        return File(File(context.cacheDir, "app-icons"), "$safe.png")
    }
}
