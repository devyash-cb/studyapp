package com.devyash.studyapp

import android.app.Application
import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/** Permanent local crash capture. Reports survive process death and app restarts. */
class VigilApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}

object CrashReporter {
    private const val PREFS = "vigil_crash_context"
    private const val PAGE_KEY = "last_page"
    private const val REPORT_FILE = "vigil_last_crash.txt"
    private val installed = AtomicBoolean(false)

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { save(app, thread, error) }
            if (previous != null) previous.uncaughtException(thread, error)
            else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
    }

    fun setCurrentPage(context: Context, page: String) {
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(PAGE_KEY, page).commit()
        }
    }

    private fun save(context: Context, thread: Thread, error: Throwable) {
        val page = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(PAGE_KEY, "Unknown") ?: "Unknown"
        val stack = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault()).format(Date())
        val report = buildString {
            appendLine("VIGIL CRASH REPORT")
            appendLine("Time: $timestamp")
            appendLine("Page: $page")
            appendLine("Thread: ${thread.name} (id=${thread.id})")
            appendLine("App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine()
            appendLine("Exception:")
            append(stack)
        }
        val target = File(context.filesDir, REPORT_FILE)
        val temp = File(context.filesDir, "$REPORT_FILE.tmp")
        temp.writeText(report, Charsets.UTF_8)
        if (!temp.renameTo(target)) target.writeText(report, Charsets.UTF_8)
    }

    fun readReport(context: Context): String? = runCatching {
        File(context.filesDir, REPORT_FILE).takeIf { it.isFile }?.readText(Charsets.UTF_8)
    }.getOrNull()?.takeIf { it.isNotBlank() }
}
