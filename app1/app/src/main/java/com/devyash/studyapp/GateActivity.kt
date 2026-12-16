package com.devyash.studyapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Build
import android.app.PictureInPictureParams
import android.util.Rational
import android.os.CountDownTimer
import android.speech.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.util.Locale
import java.util.Date
import java.text.DateFormat
import kotlin.math.ceil

class GateActivity : SingleWindowActivity() {
    override fun allowsCounterWindowMode(): Boolean =
        intent.getStringExtra("counter_window_mode")?.let { it == "split" || it == "pip" } == true

    private var tier = 1
    private var cooldownMode = false
    private var layers = emptyList<GateUiLayer>()
    private var layerIndex by mutableIntStateOf(0)
    private var pauseSeconds by mutableIntStateOf(10)
    private var pauseLabel by mutableStateOf("")
    private var status by mutableStateOf("Read the text aloud (70% word match required).")
    private var typed by mutableStateOf("")
    private var speechVerified by mutableStateOf(false)
    private var canContinue by mutableStateOf(false)
    private var selected by mutableStateOf(false)
    private var timer: CountDownTimer? = null
    private var recognizer: SpeechRecognizer? = null
    private val targetPackage by lazy { intent.getStringExtra("target_package").orEmpty() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UsageTracker.closeSiteSession(this)
        tier = intent.getIntExtra("tier", 1)
        cooldownMode = intent.getBooleanExtra("cooldown_mode", false)
        layers = loadLayers()
        applySystemBars()
        setContent {
            val dark = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
            VigilAtelierTheme(dark) {
                if (cooldownMode && tier in 1..2) {
                    CooldownScreen(targetPackage, tier) {
                        packageManager.getLaunchIntentForPackage(targetPackage)?.let { launch ->
                            startActivity(launch)
                        }
                        finish()
                    }
                } else {
                    val lock = AppPolicy.end(this)
                    val days = if (lock > 0L) ceil((lock - System.currentTimeMillis()).coerceAtLeast(0L) / 86400000.0).toInt() else null
                    GateScreen(
                        tier = tier,
                        targetDate = lock,
                        targetText = if (lock > 0L) DateFormat.getDateInstance(DateFormat.LONG).format(Date(lock)) else "Not configured",
                        daysRemaining = days,
                        layer = layers.getOrNull(layerIndex),
                        layerIndex = layerIndex,
                        layerCount = layers.size,
                        pauseSeconds = pauseSeconds,
                        pauseLabel = pauseLabel,
                        status = status,
                        typed = typed,
                        speechVerified = speechVerified,
                        canContinue = canContinue,
                        onChoice = ::choose,
                        onTypedChange = { typed = it },
                        onVerify = { verify(typed) },
                        onListen = ::listenToPrompt,
                        onNext = ::nextLayer,
                        onReturn = ::returnToStudy
                    )
                }
            }
        }
        resetLayer()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            intent.getStringExtra("counter_window_mode") == "pip"
        ) {
            window.decorView.post {
                if (!isFinishing && !isInPictureInPictureMode) {
                    runCatching {
                        enterPictureInPictureMode(
                            PictureInPictureParams.Builder()
                                .setAspectRatio(Rational(16, 9))
                                .build()
                        )
                    }
                }
            }
        }
    }

    private fun applySystemBars() {
        val dark = getSharedPreferences("vigil_appearance", MODE_PRIVATE).getBoolean("espresso", false)
        window.statusBarColor = android.graphics.Color.parseColor(if (dark) "#13100D" else "#F4EFE6")
        window.navigationBarColor = android.graphics.Color.parseColor(if (dark) "#13100D" else "#F4EFE6")
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (dark) 0 else
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    private fun returnToStudy() {
        if (tier == 3) startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
        finish()
    }

    private fun choose(penalty: Int) {
        if (tier == 1) {
            grant(10)
            finish()
            return
        }
        if (tier != 2 || !speechVerified || selected || layers.getOrNull(layerIndex)?.type != "question") return
        selected = true
        pauseSeconds = (pauseSeconds + penalty).coerceAtMost(60)
        startPause()
    }

    private fun nextLayer() {
        if (tier != 2 || !canContinue) return
        if (layerIndex < layers.lastIndex) {
            layerIndex++
            resetLayer()
        } else {
            grant(10)
            Toast.makeText(this, "Gate completed. Ten-minute access granted.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun resetLayer() {
        timer?.cancel()
        speechVerified = false
        selected = false
        canContinue = false
        pauseLabel = ""
        typed = ""
        status = "Read the text aloud (70% word match required)."
    }

    private fun loadLayers(): List<GateUiLayer> {
        return try {
            val json = JSONObject(assets.open("gate_layers.json").bufferedReader().use { it.readText() })
            val array = json.getJSONArray("layers")
            (0 until array.length()).map { i ->
                val item = array.getJSONObject(i)
                val options = item.optJSONArray("options")
                val choices = if (options == null) emptyList() else (0 until options.length()).map { j ->
                    val option = options.getJSONObject(j)
                    GateUiOption(option.getString("label"), option.optInt("addSeconds", 0))
                }
                GateUiLayer(item.getString("type"), item.getString("text"), choices)
            }
        } catch (_: Exception) {
            listOf(GateUiLayer("statement", "I can choose one useful task and return to it now.", emptyList()))
        }
    }

    private fun verify(spoken: String) {
        val target = layers.getOrNull(layerIndex)?.text.orEmpty()
            .lowercase().split(Regex("\\W+")).filter { it.isNotBlank() }
        val words = spoken.lowercase().split(Regex("\\W+")).filter { it.isNotBlank() }.toMutableList()
        var matched = 0
        target.forEach { word ->
            val at = words.indexOf(word)
            if (at >= 0) { matched++; words.removeAt(at) }
        }
        val percent = if (target.isEmpty()) 0 else matched * 100 / target.size
        status = "Match: $percent% (70% required)"
        if (percent >= 70 && !speechVerified) {
            speechVerified = true
            if (layers.getOrNull(layerIndex)?.type == "statement") startPause()
            else status = "Question read. Now select your honest answer."
        }
    }

    private fun startPause() {
        timer?.cancel()
        canContinue = false
        var seconds = pauseSeconds
        timer = object : CountDownTimer(seconds * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                seconds = (millisUntilFinished / 1000L).toInt()
                pauseLabel = "Reflection pause: ${seconds}s"
            }
            override fun onFinish() {
                pauseLabel = "Pause complete."
                canContinue = true
            }
        }.start()
    }

    private fun listenToPrompt() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status = "Speech recognition unavailable. Use the text fallback."
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                verify(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
            }
            override fun onError(error: Int) { status = "Speech check unavailable. Try again or use the text fallback." }
            override fun onReadyForSpeech(params: Bundle?) { status = "Listening…" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer?.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
        )
    }

    private fun grant(minutes: Int) {
        if (targetPackage.isNotBlank() && tier in 1..2) {
            TierSessionManager.markGateCompleted(this, targetPackage, tier)
            return
        }
        val key = if (targetPackage.isBlank()) "grant_until" else "grant_until_$targetPackage"
        getSharedPreferences("sessions", 0).edit()
            .putLong(key, System.currentTimeMillis() + minutes * 60_000L).apply()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) listenToPrompt()
    }

    override fun onStop() {
        timer?.cancel()
        recognizer?.cancel()
        super.onStop()
    }

    override fun onDestroy() {
        timer?.cancel()
        recognizer?.destroy()
        super.onDestroy()
    }
}
