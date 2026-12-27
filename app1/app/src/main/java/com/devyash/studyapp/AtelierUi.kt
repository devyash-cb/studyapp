package com.devyash.studyapp

import android.content.Intent
import android.net.Uri
import org.json.JSONObject

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import java.util.UUID
import androidx.compose.ui.viewinterop.AndroidView
import android.os.SystemClock
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.webkit.WebView
import androidx.core.graphics.drawable.toBitmap
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

internal data class AtelierPalette(
    val bg: Color, val surface: Color, val surface2: Color, val elevated: Color,
    val ink: Color, val ink2: Color, val muted: Color, val border: Color,
    val borderStrong: Color, val accent: Color, val accentLip: Color,
    val accentSoft: Color, val sage: Color, val sageSoft: Color,
    val ochre: Color, val ochreSoft: Color, val amber: Color,
    val crimson: Color, val crimsonSoft: Color, val dock: Color,
    val dockBorder: Color, val dockMuted: Color
)

private val Obsidian = AtelierPalette(
    bg = Color(0xFF0B0E14), surface = Color(0xFF161C29), surface2 = Color(0xFF1D2536),
    elevated = Color(0xFF121722), ink = Color(0xFFF1F5F9), ink2 = Color(0xFF94A3B8),
    muted = Color(0xFF64748B), border = Color(0xFF293142), borderStrong = Color(0xFF414B5D),
    accent = Color(0xFF6366F1), accentLip = Color(0xFF4547B5), accentSoft = Color(0xFF252744),
    sage = Color(0xFF10B981), sageSoft = Color(0xFF18372F), ochre = Color(0xFFF59E0B),
    ochreSoft = Color(0xFF382D1A), amber = Color(0xFFF59E0B), crimson = Color(0xFFEF4444),
    crimsonSoft = Color(0xFF3B2028), dock = Color(0xFF111622), dockBorder = Color(0xFF30394A),
    dockMuted = Color(0xFF94A3B8)
)

private val Paper = AtelierPalette(
    bg = Color(0xFFF6F3EC), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFEFEAE0),
    elevated = Color(0xFFFCFAF5), ink = Color(0xFF1C1917), ink2 = Color(0xFF57534E),
    muted = Color(0xFF78716C), border = Color(0xFFE5DED2), borderStrong = Color(0xFFC8BFAF),
    accent = Color(0xFFB45309), accentLip = Color(0xFF85400A), accentSoft = Color(0xFFF5E9D8),
    sage = Color(0xFF15803D), sageSoft = Color(0xFFE5F1E7), ochre = Color(0xFFC2410C),
    ochreSoft = Color(0xFFF7E8DC), amber = Color(0xFFC2410C), crimson = Color(0xFFB91C1C),
    crimsonSoft = Color(0xFFF6E2E2), dock = Color(0xFFFFFDF9), dockBorder = Color(0xFFE5DED2),
    dockMuted = Color(0xFF78716C)
)

private val Nordic = AtelierPalette(
    bg = Color(0xFFEDF2F7), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFE2E8F0),
    elevated = Color(0xFFF7FAFC), ink = Color(0xFF0F172A), ink2 = Color(0xFF475569),
    muted = Color(0xFF64748B), border = Color(0xFFDCE4ED), borderStrong = Color(0xFFB9C8D8),
    accent = Color(0xFF0284C7), accentLip = Color(0xFF075985), accentSoft = Color(0xFFDCEFFA),
    sage = Color(0xFF0D9488), sageSoft = Color(0xFFDDF3F0), ochre = Color(0xFFD97706),
    ochreSoft = Color(0xFFFAEBD2), amber = Color(0xFFD97706), crimson = Color(0xFFDC2626),
    crimsonSoft = Color(0xFFFCE4E4), dock = Color(0xFFFFFFFF), dockBorder = Color(0xFFDCE4ED),
    dockMuted = Color(0xFF64748B)
)

private val Matcha = AtelierPalette(
    bg = Color(0xFF0F1713), surface = Color(0xFF1A2921), surface2 = Color(0xFF22352B),
    elevated = Color(0xFF15211B), ink = Color(0xFFECFDF5), ink2 = Color(0xFF9CC4AE),
    muted = Color(0xFF6B967F), border = Color(0xFF2D4236), borderStrong = Color(0xFF456451),
    accent = Color(0xFF34D399), accentLip = Color(0xFF16845F), accentSoft = Color(0xFF1C3D31),
    sage = Color(0xFF4ADE80), sageSoft = Color(0xFF1B3B29), ochre = Color(0xFFFBBF24),
    ochreSoft = Color(0xFF3B321C), amber = Color(0xFFFBBF24), crimson = Color(0xFFF87171),
    crimsonSoft = Color(0xFF422326), dock = Color(0xFF131F19), dockBorder = Color(0xFF31483A),
    dockMuted = Color(0xFF9CC4AE)
)

private val EInk = AtelierPalette(
    bg = Color(0xFFF8F8F8), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFEDEDED),
    elevated = Color(0xFFFFFFFF), ink = Color(0xFF111111), ink2 = Color(0xFF404040),
    muted = Color(0xFF666666), border = Color(0xFFD0D0D0), borderStrong = Color(0xFF777777),
    accent = Color(0xFF111111), accentLip = Color(0xFF333333), accentSoft = Color(0xFFE8E8E8),
    sage = Color(0xFF111111), sageSoft = Color(0xFFE8E8E8), ochre = Color(0xFF262626),
    ochreSoft = Color(0xFFE8E8E8), amber = Color(0xFF262626), crimson = Color(0xFF111111),
    crimsonSoft = Color(0xFFE8E8E8), dock = Color(0xFFFFFFFF), dockBorder = Color(0xFFBBBBBB),
    dockMuted = Color(0xFF555555)
)

internal val LocalAtelier = staticCompositionLocalOf { Paper }
private val LocalAtelierRevision = staticCompositionLocalOf { 0 }

@Composable
fun VigilAtelierTheme(dark: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val savedTheme = context.getSharedPreferences("vigil_appearance", 0)
        .getString("theme", if (dark) "obsidian" else "paper").orEmpty()
    val palette = when (savedTheme) {
        "obsidian" -> Obsidian
        "nordic" -> Nordic
        "matcha" -> Matcha
        "eink" -> EInk
        else -> Paper
    }
    CompositionLocalProvider(LocalAtelier provides palette) { content() }
}

private val Editorial = FontFamily.SansSerif
private val Interface = FontFamily.SansSerif
private val Technical = FontFamily.Monospace

@Composable
private fun AText(
    value: String,
    modifier: Modifier = Modifier,
    size: Int = 13,
    color: Color = LocalAtelier.current.ink2,
    weight: FontWeight = FontWeight.Normal,
    family: FontFamily = Interface,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    tracking: Float = 0f
) {
    BasicText(
        text = value,
        modifier = modifier,
        style = TextStyle(
            color = color, fontSize = size.sp, fontWeight = weight,
            fontFamily = family, textAlign = align, letterSpacing = tracking.sp,
            lineHeight = (size * 1.42f).sp
        ),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun AtelierCard(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalAtelier.current
    Column(
        modifier = modifier.fillMaxWidth()
            .padding(bottom = 12.dp)
            .shadow(1.dp, RoundedCornerShape(if (compact) 16.dp else 22.dp))
            .background(c.surface, RoundedCornerShape(if (compact) 16.dp else 22.dp))
            .border(1.dp, c.border, RoundedCornerShape(if (compact) 16.dp else 22.dp))
            .padding(horizontal = if (compact) 13.dp else 16.dp, vertical = if (compact) 12.dp else 16.dp),
        content = content
    )
}

@Composable
private fun AtelierButton(
    title: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    accent: Boolean = false,
    compact: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val c = LocalAtelier.current
    val fill = (when { accent -> c.accent; primary -> c.ink; else -> c.surface }).copy(alpha = if (enabled) 1f else .45f)
    val lip = when { accent -> c.accentLip; primary -> Color.Black; else -> c.border }
    val text = when { accent -> Color(0xFFFFFDF9); primary -> c.bg; else -> c.ink }
    val shape = RoundedCornerShape(if (compact) 10.dp else 12.dp)
    val outerModifier = if (compact) modifier else modifier.fillMaxWidth()
    Box(
        modifier = outerModifier
            .padding(bottom = 3.dp)
            .shadow(1.dp, shape)
            .background(lip, shape)
            .clickable(enabled = enabled, onClick = onClick),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 3.dp)
                .background(fill, shape)
                .border(1.dp, lip, shape)
                .padding(horizontal = if (compact) 11.dp else 15.dp, vertical = if (compact) 8.dp else 12.dp),
            contentAlignment = Alignment.Center
        ) {
            AText(title, size = if (compact) 11 else 12, color = text, weight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
private fun AtelierStamp(title: String, tone: String = "neutral") {
    val c = LocalAtelier.current
    val bg = when (tone) { "accent" -> c.accentSoft; "sage" -> c.sageSoft; "ochre" -> c.ochreSoft; "crimson" -> c.crimsonSoft; else -> c.surface2 }
    val fg = when (tone) { "accent" -> c.accent; "sage" -> c.sage; "ochre" -> c.ochre; "crimson" -> c.crimson; else -> c.ink2 }
    Box(
        modifier = Modifier.background(bg, RoundedCornerShape(6.dp))
            .border(1.dp, fg.copy(alpha = .25f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) { AText(title.uppercase(), size = 9, color = fg, weight = FontWeight.Bold, family = Technical, tracking = .5f) }
}

@Composable
private fun SectionTitle(title: String, subtitle: String = "") {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 9.dp)) {
        AText(title.uppercase(), size = 10, color = LocalAtelier.current.muted, weight = FontWeight.Bold, family = Technical, tracking = .8f)
        if (subtitle.isNotBlank()) AText(subtitle, size = 11, color = LocalAtelier.current.muted)
    }
}

@Composable
private fun MetricCard(title: String, value: String, note: String, color: Color, modifier: Modifier = Modifier) {
    val c = LocalAtelier.current
    Column(
        modifier.padding(end = 5.dp, bottom = 7.dp)
            .background(c.surface, RoundedCornerShape(16.dp))
            .border(1.dp, c.border, RoundedCornerShape(16.dp)).padding(12.dp)
    ) {
        AText(title.uppercase(), size = 9, color = c.muted, family = Technical, weight = FontWeight.SemiBold)
        AText(value, size = 23, color = color, family = Editorial, weight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        AText(note, size = 9, color = c.muted)
    }
}

@Composable
private fun AtelierField(
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboard: KeyboardType = KeyboardType.Text
) {
    val c = LocalAtelier.current
    Row(
        modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(12.dp))
            .border(1.dp, c.border, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        BasicTextField(
            value = value, onValueChange = onValue, singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
            textStyle = TextStyle(color = c.ink, fontSize = 13.sp, fontFamily = Interface),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) AText(hint, size = 12, color = c.muted)
                    inner()
                }
            }
        )
    }
}


@Composable
internal fun AtelierTimeField(
    value: String, onValue: (String) -> Unit, hint: String,
    modifier: Modifier = Modifier, allowClear: Boolean = false, minMinute: Int? = null
) {
    val c = LocalAtelier.current
    var open by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(c.surface2, RoundedCornerShape(12.dp))
            .border(1.dp, c.border, RoundedCornerShape(12.dp))
            .clickable { open = true }.padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AText(value.ifBlank { hint }, modifier = Modifier.weight(1f), size = 12,
            color = if (value.isBlank()) c.muted else c.ink, family = Technical)
        AText("◷", size = 15, color = c.accent)
    }
    if (open) {
        val parts = value.split(":")
        val seedHour = parts.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 }
            ?: Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val seedMinute = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: 0
        AtelierTimeDialog(seedHour, seedMinute, minMinute, allowClear,
            onDismiss = { open = false },
            onConfirm = { h, m -> onValue("%02d:%02d".format(h, m)); open = false },
            onClear = { onValue(""); open = false })
    }
}

@Composable
internal fun AtelierTimeDialog(
    initialHour: Int, initialMinute: Int, minMinute: Int?, allowClear: Boolean,
    onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit, onClear: () -> Unit
) {
    val c = LocalAtelier.current
    var hour24 by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }
    var segment by remember { mutableStateOf("hour") }
    val selectedMinute = hour24 * 60 + minute
    val invalid = minMinute != null && selectedMinute < minMinute
    val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
    val am = hour24 < 12
    val lateNight = selectedMinute >= 23 * 60 || selectedMinute < 6 * 60
    val statusColor = when { invalid -> c.crimson; lateNight -> c.ochre; else -> c.sage }

    fun chooseDialPosition(position: Offset, dialSize: Float) {
        val center = dialSize / 2f
        val degrees = (Math.toDegrees(Math.atan2(
            (position.y - center).toDouble(), (position.x - center).toDouble()
        )) + 450.0) % 360.0
        val index = (degrees / 30.0).roundToInt() % 12
        if (segment == "hour") {
            val number = if (index == 0) 12 else index
            val candidateHour = if (am) number % 12 else number % 12 + 12
            if (minMinute == null || candidateHour * 60 + minute >= minMinute) {
                hour24 = candidateHour
            }
        } else {
            val candidateMinute = index * 5
            if (minMinute == null || hour24 * 60 + candidateMinute >= minMinute) {
                minute = candidateMinute
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.widthIn(max = 340.dp).fillMaxWidth(.92f)
                .shadow(22.dp, RoundedCornerShape(20.dp))
                .background(c.bg, RoundedCornerShape(20.dp))
                .border(1.dp, c.borderStrong, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            AtelierStamp("Schedule window", "accent")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AText("Choose time", Modifier.weight(1f), 18, c.ink, FontWeight.Bold)
                AText("×", size = 23, color = c.muted,
                    modifier = Modifier.clickable { onDismiss() }.padding(horizontal = 5.dp))
            }
            Spacer(Modifier.height(8.dp))

            // Compact time display: selecting an hour always retains 00 as the minute fallback.
            Row(
                Modifier.fillMaxWidth().background(c.elevated, RoundedCornerShape(13.dp))
                    .border(1.dp, c.border, RoundedCornerShape(13.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AText("HOUR", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                    Box(
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (segment == "hour") c.accentSoft else c.surface2)
                            .border(1.dp, if (segment == "hour") c.accent else c.border, RoundedCornerShape(8.dp))
                            .clickable { segment = "hour" }.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) { AText("%02d".format(hour12), size = 23, color = if (segment == "hour") c.accent else c.ink, weight = FontWeight.Bold, family = Technical) }
                }
                AText(":", size = 22, color = c.muted, modifier = Modifier.padding(horizontal = 5.dp).padding(top = 9.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AText("MIN", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                    Box(
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (segment == "minute") c.accentSoft else c.surface2)
                            .border(1.dp, if (segment == "minute") c.accent else c.border, RoundedCornerShape(8.dp))
                            .clickable { segment = "minute" }.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) { AText("%02d".format(minute), size = 23, color = if (segment == "minute") c.accent else c.ink, weight = FontWeight.Bold, family = Technical) }
                }
                Spacer(Modifier.width(9.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                    AtelierButton("AM", compact = true, accent = am, onClick = { hour24 = hour24 % 12 })
                    AtelierButton("PM", compact = true, accent = !am, onClick = { hour24 = hour24 % 12 + 12 })
                }
            }
            Spacer(Modifier.height(8.dp))
            AText(if (segment == "hour") "SELECT HOUR" else "SELECT MINUTE · 5-MINUTE STEPS",
                size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))

            val dialValues = if (segment == "hour") listOf(12,1,2,3,4,5,6,7,8,9,10,11) else (0..55 step 5).toList()
            Box(
                Modifier.size(212.dp).align(Alignment.CenterHorizontally)
                    .background(c.elevated, CircleShape)
                    .border(1.dp, c.border, CircleShape)
                    .pointerInput(segment, hour24, minute, minMinute) {
                        detectDragGestures(
                            onDragStart = { chooseDialPosition(it, size.width.toFloat()) },
                            onDrag = { change, _ ->
                                change.consume()
                                chooseDialPosition(change.position, size.width.toFloat())
                            }
                        )
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val degrees = if (segment == "hour") (hour24 % 12) * 30.0 else minute * 6.0
                    val radians = Math.toRadians(degrees - 90.0)
                    val radius = 78.dp.toPx()
                    drawLine(c.accent, center,
                        Offset(center.x + radius * Math.cos(radians).toFloat(), center.y + radius * Math.sin(radians).toFloat()),
                        strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(c.accent, 4.dp.toPx(), center)
                }
                dialValues.forEachIndexed { index, number ->
                    val radians = Math.toRadians(index * 30.0 - 90.0)
                    val x = (106 + 78 * Math.cos(radians) - 16).dp
                    val y = (106 + 78 * Math.sin(radians) - 16).dp
                    val candidate = if (segment == "hour") {
                        val h = if (am) number % 12 else number % 12 + 12
                        h * 60 + minute
                    } else hour24 * 60 + number
                    val blocked = minMinute != null && candidate < minMinute
                    val selected = if (segment == "hour") number == hour12 else number == minute
                    Box(
                        Modifier.offset(x = x, y = y).size(32.dp).clip(CircleShape)
                            .background(when { selected -> c.accent; blocked -> c.crimsonSoft; else -> c.surface2 })
                            .border(1.dp, when { selected -> c.accent; blocked -> c.crimson.copy(alpha = .8f); else -> c.borderStrong }, CircleShape)
                            .clickable(enabled = !blocked) {
                                if (segment == "hour") {
                                    hour24 = if (am) number % 12 else number % 12 + 12
                                    segment = "minute"
                                } else minute = number
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AText("%02d".format(number), size = 11,
                            color = when { selected -> c.bg; blocked -> c.crimson; else -> c.ink },
                            weight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val infoTitle = when {
                invalid -> "Invalid · time has passed"
                lateNight -> "Late night window"
                else -> "Valid time"
            }
            val infoSub = when {
                invalid -> "Select a clearly marked valid time to continue."
                minMinute != null -> "Red options are unavailable; green status means this time is valid."
                else -> "Time is saved in 24-hour format."
            }
            Row(
                Modifier.fillMaxWidth().background(statusColor.copy(alpha = .10f), RoundedCornerShape(11.dp))
                    .border(1.dp, statusColor.copy(alpha = .55f), RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    AText(infoTitle, size = 11, color = statusColor, weight = FontWeight.Bold)
                    AText(infoSub, size = 9, color = c.ink2)
                }
                AtelierStamp(if (invalid) "INVALID" else "VALID", if (invalid) "crimson" else "sage")
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (allowClear) AtelierButton("Clear", Modifier.weight(1f), compact = true, onClick = onClear)
                AtelierButton("Cancel", Modifier.weight(1f), compact = true, onClick = onDismiss)
                AtelierButton("Confirm", Modifier.weight(1f), compact = true, accent = true,
                    enabled = !invalid, onClick = { if (!invalid) onConfirm(hour24, minute) })
            }
        }
    }
}
@Composable
private fun AtelierDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalAtelier.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(.92f).heightIn(max = 650.dp)
                .shadow(18.dp, RoundedCornerShape(24.dp))
                .background(c.bg, RoundedCornerShape(24.dp))
                .border(1.dp, c.borderStrong, RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AText(title, modifier = Modifier.weight(1f), size = 22, color = c.ink, weight = FontWeight.SemiBold, family = Editorial)
                AText("×", size = 25, color = c.muted, modifier = Modifier.clickable { onDismiss() }.padding(4.dp))
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), content = content)
        }
    }
}

@Composable
fun VigilAtelierApp(
    activity: MainActivity,
    page: String,
    darkTheme: Boolean,
    revision: Int,
    onNavigate: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onSelectTheme: (String) -> Unit
) {
    val c = LocalAtelier.current
    var themeOpen by remember { mutableStateOf(false) }
    var taskDialog by remember { mutableStateOf(false) }
    var testTaskDialog by remember { mutableStateOf(false) }
    var marksTask by remember { mutableStateOf<StudyTask?>(null) }
    var editingTask by remember { mutableStateOf<StudyTask?>(null) }
    var deleteTask by remember { mutableStateOf<StudyTask?>(null) }
    var dateDialog by remember { mutableStateOf(false) }
    var siteDialog by remember { mutableStateOf(false) }
    var tierDialog by remember { mutableStateOf(false) }
    LaunchedEffect(activity) {
        var lastLogicalDate = StudyPlanningStore.today(activity)
        while (true) {
            kotlinx.coroutines.delay(30_000)
            val currentLogicalDate = StudyPlanningStore.today(activity)
            if (currentLogicalDate != lastLogicalDate) {
                StudyPlanningStore.rollover(activity)
                StudyBacklogStore.reconcileWithCompletedTasks(activity)
                lastLogicalDate = currentLogicalDate
                activity.refreshUi()
            }
        }
    }
    LaunchedEffect(page) {
        val quick = activity.getSharedPreferences("vigil_today_quick_add", 0)
        if (page == "Planner" && quick.getBoolean("open", false)) {
            taskDialog = true
            quick.edit().putBoolean("open", false).apply()
        }
    }
    LaunchedEffect(activity.pendingMarksTaskId, revision) {
        val targetId = activity.pendingMarksTaskId
        if (!targetId.isNullOrBlank()) {
            val found = PlannerStore.all(activity).firstOrNull { it.id == targetId }
            if (found != null) marksTask = found
            activity.consumePendingMarksTaskId()
        }
    }

    CompositionLocalProvider(LocalAtelierRevision provides revision) {
    Column(Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            Modifier.fillMaxWidth().background(c.elevated)
                .border(width = 0.5.dp, color = c.border)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(c.ink),
                contentAlignment = Alignment.Center
            ) { AText("V", size = 19, color = c.bg, family = Editorial, weight = FontWeight.Bold) }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                AText("VIGIL", size = 12, color = c.ink, weight = FontWeight.Bold, tracking = 1.3f)
                AText("FOCUS SYSTEM  /  STUDY", size = 8, color = c.muted, family = Technical, tracking = .6f)
            }
            Box {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(c.surface)
                        .border(1.dp, c.borderStrong, RoundedCornerShape(11.dp))
                        .clickable { themeOpen = !themeOpen },
                    contentAlignment = Alignment.Center
                ) { AText("◐", size = 20, color = c.accent, weight = FontWeight.Bold) }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(c.surface)
                    .border(1.dp, c.borderStrong, RoundedCornerShape(11.dp))
                    .clickable { onNavigate("Settings") },
                contentAlignment = Alignment.Center
            ) { AText("⚙", size = 19, color = c.ink) }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (page == "AI Studio") {
                AiCoachScreen(activity)
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 104.dp)
                ) {
                    VigilPageHero(page, activity)
                    when (page) {
                        "Dashboard" -> DashboardScreen(activity)
                        "Planner" -> PlannerScreen(
                            activity,
                            onAdd = { taskDialog = true },
                            onAddTest = { testTaskDialog = true },
                            onImport = { activity.importPlannerJson() },
                            onMarks = { marksTask = it },
                            onDelete = { deleteTask = it },
                            onEdit = { editingTask = it }
                        )
                        "Focus" -> FocusScreen(activity)
                        "Reports" -> ReportsScreen(activity)
                        "Study Setup" -> StudyPlanningPlusScreen(activity, revision)
                        "Study Intelligence" -> StudyIntelligenceScreen(activity, revision)
                        "Shield" -> ControlsScreen(
                            activity,
                            onDate = { dateDialog = true },
                            onTiers = { tierDialog = true },
                            onSite = { siteDialog = true },
                            onTheme = onToggleTheme
                        )
                        "Settings" -> SettingsScreen(activity, onDate = { dateDialog = true })
                        else -> DashboardScreen(activity)
                    }
                }
            }
        }

        BottomNavigation(page = page, onNavigate = onNavigate)
    }
    }

    FocusTimerOverlayHost(activity)
    if (themeOpen) {
        ThemePopover(
            selectedTheme = LocalContext.current.getSharedPreferences("vigil_appearance", 0)
                .getString("theme", if (darkTheme) "obsidian" else "paper").orEmpty(),
            onDismiss = { themeOpen = false },
            onSelectTheme = { selected -> themeOpen = false; onSelectTheme(selected) }
        )
    }
    if (taskDialog || testTaskDialog || editingTask != null) TaskEditorDialog(
        activity = activity,
        task = editingTask,
        initialTest = testTaskDialog && editingTask == null,
        onDismiss = { taskDialog = false; testTaskDialog = false; editingTask = null },
        onSave = {
            if (editingTask == null) activity.addTask(it) else activity.updateTask(it)
            taskDialog = false
            testTaskDialog = false
            editingTask = null
        }
    )
    marksTask?.let { task ->
        MarksDialog(
            activity = activity,
            task = task,
            onDismiss = { marksTask = null },
            onSave = { updated ->
                activity.updateTask(updated)
                marksTask = null
            }
        )
    }
    deleteTask?.let { task ->
        val revertHint = if (task.status == "completed" && task.taskType != "general")
            " Deleting this completed task will also revert its linked progress in Chapter Library." else ""
        ConfirmDialog(
            title = "Delete this task?",
            message = "This removes “${task.title}” from your local planner.$revertHint",
            confirm = "Delete",
            onDismiss = { deleteTask = null },
            onConfirm = { activity.removeTask(task.id); deleteTask = null }
        )
    }
    if (dateDialog) LockDateDialog(
        current = AppPolicy.end(activity),
        onDismiss = { dateDialog = false },
        onSave = { activity.setLockDate(it); dateDialog = false }
    )
    if (siteDialog) SiteDialog(
        onDismiss = { siteDialog = false },
        onSave = { domain, name -> activity.addBlockedSite(domain, name); siteDialog = false }
    )
    if (tierDialog) TierDialog(activity = activity, onDismiss = { tierDialog = false })
}

@Composable
private fun VigilPageHero(page: String, activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    val title = when (page) {
        "Dashboard" -> "Today"
        "Planner" -> "Study Plans & Syllabus"
        "AI Studio" -> "AI Coach"
        "Shield" -> "Shield And Focus Guard"
        "Reports" -> "Reports"
        "Settings" -> "Settings"
        "Focus" -> "Focus"
        "Study Setup" -> "Study Setup"
        "Study Intelligence" -> "Study Intelligence"
        else -> "Today"
    }
    val subtitle = when (page) {
        "Dashboard" -> "Your day, your focus, your next task."
        "Planner" -> "Plan tasks, manage chapters and move syllabus forward."
        "AI Studio" -> "Planning, analysis and coaching—with review before sending."
        "Shield" -> ""
        "Reports" -> "A clear record of focus, activity and progress."
        "Settings" -> "Personalise VIGIL and configure your study environment."
        "Focus" -> "Protect your attention, one block at a time."
        "Study Setup" -> "Your syllabus, exams and study availability."
        "Study Intelligence" -> "Review progress and make better study decisions."
        else -> ""
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        AText(
            if (page == "Dashboard") "Today · ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date())}" else title,
            size = 27, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, tracking = -.55f
        )
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            AText(subtitle, size = 11, color = c.muted)
        }
    }
}

@Composable
private fun VigilMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    val c = LocalAtelier.current
    Column(
        modifier.background(c.surface, RoundedCornerShape(11.dp))
            .border(1.dp, c.border, RoundedCornerShape(11.dp)).padding(horizontal = 9.dp, vertical = 8.dp)
    ) {
        AText(label, size = 7, color = c.muted, family = Technical, weight = FontWeight.Bold, tracking = .35f)
        Spacer(Modifier.height(3.dp))
        AText(value, size = 13, color = c.ink, family = Technical, weight = FontWeight.Bold)
    }
}

@Composable
private fun ThemePopover(selectedTheme: String, onDismiss: () -> Unit, onSelectTheme: (String) -> Unit) {
    val c = LocalAtelier.current
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clickable { onDismiss() })
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 58.dp, end = 14.dp)
                .widthIn(max = 330.dp).fillMaxWidth(.86f)
                .shadow(18.dp, RoundedCornerShape(17.dp))
                .background(c.elevated, RoundedCornerShape(17.dp))
                .border(1.dp, c.borderStrong, RoundedCornerShape(17.dp))
                .clickable { }.padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AText("APPEARANCE", modifier = Modifier.weight(1f), size = 10, color = c.muted, family = Technical, weight = FontWeight.Bold, tracking = .8f)
                AText("5 THEMES", size = 8, color = c.muted, family = Technical)
            }
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeOption("Obsidian", "obsidian", selectedTheme == "obsidian", Modifier.weight(1f)) { onSelectTheme("obsidian") }
                ThemeOption("Paper", "paper", selectedTheme == "paper", Modifier.weight(1f)) { onSelectTheme("paper") }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeOption("Nordic", "nordic", selectedTheme == "nordic", Modifier.weight(1f)) { onSelectTheme("nordic") }
                ThemeOption("Matcha", "matcha", selectedTheme == "matcha", Modifier.weight(1f)) { onSelectTheme("matcha") }
            }
            Spacer(Modifier.height(8.dp))
            ThemeOption("E-Ink", "eink", selectedTheme == "eink", Modifier.fillMaxWidth()) { onSelectTheme("eink") }
        }
    }
}

@Composable
private fun BottomNavigation(page: String, onNavigate: (String) -> Unit) {
    val c = LocalAtelier.current
    val items = listOf(
        Triple("AI Studio", "AI Coach", "✦"),
        Triple("Planner", "Plan", "▦"),
        Triple("Dashboard", "Today", "☼"),
        Triple("Shield", "Shield", "◈"),
        Triple("Reports", "Reports", "▤")
    )
    val floatPhase by rememberInfiniteTransition().animateFloat(0f,1f,infiniteRepeatable(tween(1700,easing=FastOutSlowInEasing),RepeatMode.Reverse))
    Box(Modifier.fillMaxWidth().height(84.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, 14.dp.toPx())
                lineTo(size.width * .34f, 14.dp.toPx())
                cubicTo(size.width * .405f, 14.dp.toPx(), size.width * .405f, 62.dp.toPx(), size.width * .5f, 62.dp.toPx())
                cubicTo(size.width * .595f, 62.dp.toPx(), size.width * .595f, 14.dp.toPx(), size.width * .66f, 14.dp.toPx())
                lineTo(size.width, 14.dp.toPx())
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, c.dock)
            val edge = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, 14.dp.toPx())
                lineTo(size.width * .34f, 14.dp.toPx())
                cubicTo(size.width * .405f, 14.dp.toPx(), size.width * .405f, 62.dp.toPx(), size.width * .5f, 62.dp.toPx())
                cubicTo(size.width * .595f, 62.dp.toPx(), size.width * .595f, 14.dp.toPx(), size.width * .66f, 14.dp.toPx())
                lineTo(size.width, 14.dp.toPx())
            }
            drawPath(edge, c.dockBorder, style = Stroke(width = 1.dp.toPx()))
        }
        Row(
            Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = 13.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val active = page == item.first
                if (index == 2) {
                    Box(Modifier.weight(1.15f), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.offset(y = (-17 - floatPhase * 4).dp).size(63.dp),contentAlignment=Alignment.Center) {
                            Canvas(Modifier.fillMaxSize()) {
                                val t=floatPhase
                                val dots=listOf(Offset(size.width*.12f,size.height*.27f),Offset(size.width*.83f,size.height*.22f),Offset(size.width*.18f,size.height*.78f),Offset(size.width*.82f,size.height*.72f))
                                dots.forEachIndexed { i,p ->
                                    val drift=if(i%2==0)t else 1f-t
                                    drawCircle(c.accent.copy(alpha=.22f+.48f*drift),radius=(2.2f+drift*1.8f).dp.toPx(),center=Offset(p.x+(i-1.5f)*2f,p.y+(if(i<2)-1 else 1)*drift*5f))
                                }
                            }
                            Column(Modifier.size(59.dp).shadow(13.dp,CircleShape).background(c.accentLip,CircleShape).padding(3.dp).background(c.accent,CircleShape).clickable { onNavigate(item.first) },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                                Canvas(Modifier.size(27.dp)) {
                                    val sw=2.dp.toPx()
                                    drawRoundRect(Color.White,topLeft=Offset(3.dp.toPx(),6.dp.toPx()),size=Size(21.dp.toPx(),18.dp.toPx()),
                                        cornerRadius=androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),style=Stroke(sw))
                                    drawLine(Color.White,Offset(3.dp.toPx(),11.dp.toPx()),Offset(24.dp.toPx(),11.dp.toPx()),sw)
                                    drawLine(Color.White,Offset(9.dp.toPx(),3.dp.toPx()),Offset(9.dp.toPx(),8.dp.toPx()),sw)
                                    drawLine(Color.White,Offset(18.dp.toPx(),3.dp.toPx()),Offset(18.dp.toPx(),8.dp.toPx()),sw)
                                    val center=Offset(13.5.dp.toPx(),17.dp.toPx())
                                    drawCircle(Color.White,2.2.dp.toPx(),center)
                                    listOf(0f,90f,180f,270f).forEach { angle ->
                                        val rad=Math.toRadians(angle.toDouble())
                                        val dx=kotlin.math.cos(rad).toFloat()
                                        val dy=kotlin.math.sin(rad).toFloat()
                                        val start=Offset(center.x+4.dp.toPx()*dx,center.y+4.dp.toPx()*dy)
                                        val end=Offset(center.x+6.dp.toPx()*dx,center.y+6.dp.toPx()*dy)
                                        drawLine(Color.White,start,end,1.2.dp.toPx(),cap=StrokeCap.Round)
                                    }
                                }
                                AText("TODAY",size=7,color=Color.White,family=Technical,weight=FontWeight.Bold,tracking=.4f)
                            }
                        }
                    }
                } else {
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate(item.first) }.padding(top = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AText(item.third, size = 18, color = if (active) c.accent else c.dockMuted, weight = FontWeight.SemiBold)
                        AText(item.second, size = 9, color = if (active) c.ink else c.dockMuted, weight = if (active) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubSheet(
    darkTheme: Boolean,
    selectedTheme: String,
    onClose: () -> Unit,
    onTheme: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onBrowser: () -> Unit
) {
    val c = LocalAtelier.current
    AtelierDialog("Utility hub", onClose) {
        AText("A small collection of secondary workspaces.", size = 12, color = c.muted)
        Spacer(Modifier.height(12.dp))
        HubRow("AI Studio", "Provider-backed requests with mandatory prompt review") { onNavigate("AI Studio") }
        HubRow("Study Setup", "Syllabus, exams, availability and test trends") { onNavigate("Study Setup") }
        HubRow("Study Intelligence", "Weekly report, chapter analytics, adaptive timetable and backup") { onNavigate("Study Intelligence") }
        HubRow("Settings & controls", "Profile, AI providers, theme, tiers and restrictions") { onNavigate("Settings") }
        HubRow("Study Browser", "Open the approved study web space") { onBrowser() }
        SectionTitle("APPEARANCE", "Choose one of the five prototype palettes.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeOption("Obsidian", "obsidian", selectedTheme == "obsidian", Modifier.weight(1f)) { onSelectTheme("obsidian") }
            ThemeOption("Paper", "paper", selectedTheme == "paper", Modifier.weight(1f)) { onSelectTheme("paper") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeOption("Nordic", "nordic", selectedTheme == "nordic", Modifier.weight(1f)) { onSelectTheme("nordic") }
            ThemeOption("Matcha", "matcha", selectedTheme == "matcha", Modifier.weight(1f)) { onSelectTheme("matcha") }
        }
        ThemeOption("E-Ink", "eink", selectedTheme == "eink", Modifier.fillMaxWidth()) { onSelectTheme("eink") }
        Spacer(Modifier.height(8.dp))
        AtelierButton("Close hub", primary = true, onClick = onClose)
    }
}

@Composable
private fun HubRow(title: String, detail: String, onClick: () -> Unit) {
    val c = LocalAtelier.current
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).background(c.surface, RoundedCornerShape(14.dp))
            .border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onClick() }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            AText(title, size = 14, color = c.ink, weight = FontWeight.SemiBold)
            AText(detail, size = 10, color = c.muted)
        }
        AText("›", size = 22, color = c.accent)
    }
}

@Composable
private fun ExamLockCard(activity: MainActivity) {
    val c = LocalAtelier.current
    val lock = AppPolicy.end(activity)
    val days = if (lock > 0L) ceil((lock - System.currentTimeMillis()).coerceAtLeast(0L) / 86400000.0).toInt() else null
    val target = if (lock > 0L) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(lock)) else "Not configured"
    AtelierCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AtelierStamp(if (AppPolicy.active(activity)) "Exam lock · Active" else "Exam lock · Inactive", if (AppPolicy.active(activity)) "accent" else "neutral")
            Spacer(Modifier.weight(1f))
            AText("TARGET  /  ${target.uppercase()}", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
        }
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            AText(days?.toString() ?: "—", size = 50, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, tracking = -1.5f)
            AText(if (days == null) "days left" else if (days == 1) "day left" else "days left", modifier = Modifier.padding(start = 8.dp, bottom = 7.dp), size = 16, color = c.ink2, family = Editorial)
        }
        AText(if (lock == 0L) "Set a target date to activate the exam lock." else "A steady boundary for your preparation.", size = 11, color = c.muted)
        Spacer(Modifier.height(13.dp))
        Canvas(Modifier.fillMaxWidth().height(8.dp)) {
            drawRoundRect(c.surface2, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
        }
        Spacer(Modifier.height(13.dp))
        Canvas(Modifier.fillMaxWidth().height(13.dp)) {
            val path = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
            drawLine(c.borderStrong, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx(), pathEffect = path)
        }
        Row {
            Column(Modifier.weight(1f)) {
                AText("FOCUS GUARD", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
                AText(if (AppPolicy.active(activity)) "Active" else "Standby", size = 12, color = c.sage, weight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f)) {
                AText("ACCESSIBILITY", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
                AText(if (activity.trackingEnabled()) "On · Local" else "Needs setup", size = 12, color = if (activity.trackingEnabled()) c.sage else c.crimson, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(9.dp))
        AtelierButton("Review lock date", accent = true) { activity.navigateTo("Settings") }
    }
}

@Composable
private fun TodayTimerCard(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var timer by remember { mutableStateOf(FocusTimerStore.snapshot(activity)) }
    var catalogReady by remember { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf("") }
    var interruptionOpen by remember { mutableStateOf(false) }
    var interruptionNote by remember { mutableStateOf("") }
    var pickerSubject by remember { mutableStateOf("All") }
    var pickerChapter by remember { mutableStateOf("All") }
    var pickerTopic by remember { mutableStateOf("All") }
    var pickerSearch by remember { mutableStateOf("") }
    var pickerChapterSearch by remember { mutableStateOf("") }
    var pickerTopicSearch by remember { mutableStateOf("") }
    var showChapterOptions by remember { mutableStateOf(false) }
    var showTopicOptions by remember { mutableStateOf(false) }
    var pickerRevision by remember { mutableIntStateOf(0) }
    var pomoWork by remember { mutableStateOf(timer.config.pomoWork.toString()) }
    var pomoBreak by remember { mutableStateOf(timer.config.pomoBreak.toString()) }
    var pomoCycles by remember { mutableStateOf(timer.config.pomoCycles.toString()) }
    var deepMins by remember { mutableStateOf(timer.config.deepMins.toString()) }
    var capBreaks by remember { mutableStateOf(timer.config.breakCapAllowed.toString()) }
    var capBreak by remember { mutableStateOf(timer.config.breakCapBreakMins.toString()) }
    var capTarget by remember { mutableStateOf(timer.config.breakCapTargetMins.toString()) }
    var showLedger by remember { mutableStateOf(false) }
    var extendedInfoOpen by remember { mutableStateOf(false) }
    var sessionEdit by remember { mutableStateOf<FocusSessionRecord?>(null) }
    var sessionTitle by remember { mutableStateOf("") }
    var sessionSpecification by remember { mutableStateOf("") }
    var sessionSubject by remember { mutableStateOf("General") }
    var sessionChapter by remember { mutableStateOf("General") }
    var sessionTopic by remember { mutableStateOf("General") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { JeeSyllabusCatalog.ensureSeeded(activity) }
        catalogReady = true
        timer = FocusTimerStore.snapshot(activity)
    }
    LaunchedEffect(timer.config) {
        pomoWork=timer.config.pomoWork.toString();pomoBreak=timer.config.pomoBreak.toString()
        pomoCycles=timer.config.pomoCycles.toString();deepMins=timer.config.deepMins.toString()
        capBreaks=timer.config.breakCapAllowed.toString();capBreak=timer.config.breakCapBreakMins.toString()
        capTarget=timer.config.breakCapTargetMins.toString()
    }
    LaunchedEffect(timer.active,timer.paused,timer.phase) {
        while(timer.active) {
            delay(1000L)
            timer=FocusTimerStore.snapshot(activity)
        }
    }

    val tasks=remember(timer.boundTaskId,refreshRevision) { PlannerStore.all(activity) }
    val pending=tasks.filter { it.status!="completed" }
    val bound=pending.firstOrNull { it.id==timer.boundTaskId } ?: tasks.firstOrNull { it.id==timer.boundTaskId }
    val chapters=remember(catalogReady,pickerRevision,refreshRevision) { StudyPlanningStore.chapters(activity) }
    val topics=remember(catalogReady,pickerRevision,refreshRevision) { StudyTopicStore.all(activity) }
    val chapter=chapters.firstOrNull { it.id==pickerChapter }
    val filteredTasks=pending.filter { task ->
        (pickerSubject=="All"||task.subject==pickerSubject) &&
        (pickerChapter=="All"||task.chapterId==pickerChapter||(task.chapterId.isNullOrBlank()&&task.chapter==chapter?.chapter)) &&
        (pickerTopic=="All"||task.topicId==pickerTopic) &&
        (pickerSearch.isBlank()||listOf(task.title,task.subject,task.chapter,task.notes).any{it.contains(pickerSearch,true)})
    }
    val idleSeconds=when(timer.mode) {
        "pomodoro"->timer.config.pomoWork*60L
        "deep"->timer.config.deepMins*60L
        "breakcap"->timer.config.breakCapTargetMins*60L
        "onego"->if(timer.config.oneGoStyle=="est")(bound?.plannedMinutes?:45)*60L else 0L
        else->timer.config.pomoWork*60L
    }
    val seconds=if(timer.active)FocusTimerStore.displaySeconds(timer) else idleSeconds
    val clock=(if(timer.active&&(seconds<0||timer.phase=="overtime"))"+" else "")+"%02d:%02d".format(kotlin.math.abs(seconds)/60L,kotlin.math.abs(seconds)%60L)
    val progress=when {
        timer.phase=="overtime"->1f
        timer.mode=="onego"&&timer.config.oneGoStyle=="stopwatch"->(timer.phaseElapsedSec.toFloat()/(timer.config.deepMins*60f)).coerceIn(0f,1f)
        timer.phaseTargetSec<=0L->0f
        else->(timer.phaseElapsedSec.toFloat()/timer.phaseTargetSec).coerceIn(0f,1f)
    }
    val running=timer.active&&!timer.paused
    val overTen=timer.totalStudySec>600L

    AtelierCard {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AtelierStamp(if(timer.active)"Focus session · Live" else "Focus timer",if(timer.active)"sage" else "accent")
                AText("Protect the next study block.",size=19,color=c.ink,family=Editorial,weight=FontWeight.SemiBold,
                    modifier=Modifier.padding(top=7.dp))
            }
            AText(if(timer.active)timer.mode.uppercase() else "TODAY",size=8,color=c.muted,family=Technical,weight=FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(top=10.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val boundTopicName=topics.firstOrNull{it.id==bound?.topicId}?.title.orEmpty()
                AText(if(bound==null)"General Focus · No task bound" else listOf(bound.subject,bound.chapter,boundTopicName).filter{it.isNotBlank()}.joinToString("  ›  "),
                    size=9,color=c.muted,maxLines=2)
                if(bound!=null)AText(bound.title,size=9,color=c.ink,weight=FontWeight.SemiBold,maxLines=1)
            }
            if(!timer.active) AText("CHANGE",size=8,color=c.accent,weight=FontWeight.Bold,
                modifier=Modifier.clickable{pickerOpen=true}.padding(6.dp))
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
            Canvas(Modifier.size(196.dp).clickable {
                if (!timer.active) { timer=FocusTimerStore.start(activity); activity.refreshUi() }
                else { timer=FocusTimerStore.expand(activity); activity.refreshUi() }
            }) {
                drawArc(c.surface2,-90f,360f,false,style=Stroke(9.dp.toPx(),cap=StrokeCap.Round))
                drawArc(if(timer.phase=="break")c.sage else if(timer.phase=="unexpected")c.ochre else c.accent,
                    -90f,progress*360f,false,style=Stroke(9.dp.toPx(),cap=StrokeCap.Round))
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                AText(clock,size=43,color=c.ink,family=Editorial,weight=FontWeight.SemiBold)
                AText(if(!timer.active) "TAP TO START" else FocusTimerStore.phaseLabel(timer).uppercase(),size=9,color=c.muted,family=Technical,tracking=.7f)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            TimerMiniMetric("STUDY",formatDuration(timer.totalStudySec*1000L))
            TimerMiniMetric("BREAK",formatDuration(timer.totalBreakSec*1000L))
            TimerMiniMetric("UNEXPECTED",formatDuration(timer.totalUnexpectedSec*1000L))
            TimerMiniMetric("APPS",timer.sessionAppsUsed.size.toString())
        }

        if(!timer.active) {
            SectionTitle("FOCUS MODE")
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically) {
                listOf("pomodoro" to "Pomodoro","deep" to "Deep","onego" to "One Go","breakcap" to "Break Cap").forEach { item ->
                    AtelierButton(item.second,modifier=Modifier.weight(1f),compact=true,accent=timer.mode==item.first,onClick={
                        timer=FocusTimerStore.configure(activity,mode=item.first)
                    })
                }
            }
            Spacer(Modifier.height(8.dp))
            when(timer.mode) {
                "pomodoro" -> Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Column(Modifier.weight(1f)){AText("WORK · MIN",size=8,color=c.muted,family=Technical);AtelierField(pomoWork,{pomoWork=it.filter(Char::isDigit).take(3)},"25",keyboard=KeyboardType.Number)}
                    Column(Modifier.weight(1f)){AText("BREAK · MIN",size=8,color=c.muted,family=Technical);AtelierField(pomoBreak,{pomoBreak=it.filter(Char::isDigit).take(2)},"5",keyboard=KeyboardType.Number)}
                    Column(Modifier.weight(1f)){AText("CYCLES",size=8,color=c.muted,family=Technical);AtelierField(pomoCycles,{pomoCycles=it.filter(Char::isDigit).take(2)},"4",keyboard=KeyboardType.Number)}
                }
                "deep" -> { AText("DEEP SPRINT · MIN",size=8,color=c.muted,family=Technical);AtelierField(deepMins,{deepMins=it.filter(Char::isDigit).take(3)},"50",keyboard=KeyboardType.Number) }
                "onego" -> {
                    AText("ONE GO STYLE",size=8,color=c.muted,family=Technical)
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        AtelierButton("Stopwatch",modifier=Modifier.weight(1f),compact=true,accent=timer.config.oneGoStyle=="stopwatch",onClick={timer=FocusTimerStore.configure(activity,config=timer.config.copy(oneGoStyle="stopwatch"))})
                        AtelierButton("Task estimate",modifier=Modifier.weight(1f),compact=true,accent=timer.config.oneGoStyle=="est",onClick={timer=FocusTimerStore.configure(activity,config=timer.config.copy(oneGoStyle="est"))})
                    }
                    AText("Stopwatch counts up; Task estimate counts down using the selected task's planned minutes.",size=9,color=c.muted)
                }
                "breakcap" -> Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Column(Modifier.weight(1f)){AText("MAX BREAKS",size=8,color=c.muted,family=Technical);AtelierField(capBreaks,{capBreaks=it.filter(Char::isDigit).take(1)},"2",keyboard=KeyboardType.Number)}
                    Column(Modifier.weight(1f)){AText("BREAK · MIN",size=8,color=c.muted,family=Technical);AtelierField(capBreak,{capBreak=it.filter(Char::isDigit).take(2)},"5",keyboard=KeyboardType.Number)}
                    Column(Modifier.weight(1f)){AText("STUDY TARGET",size=8,color=c.muted,family=Technical);AtelierField(capTarget,{capTarget=it.filter(Char::isDigit).take(3)},"60",keyboard=KeyboardType.Number)}
                }
            }
            AtelierButton("Save timer settings",modifier=Modifier.fillMaxWidth(),compact=true,onClick={
                val cfg=timer.config.copy(pomoWork=(pomoWork.toIntOrNull()?:25).coerceIn(5,120),
                    pomoBreak=(pomoBreak.toIntOrNull()?:5).coerceIn(1,30),pomoCycles=(pomoCycles.toIntOrNull()?:4).coerceIn(1,12),
                    deepMins=(deepMins.toIntOrNull()?:50).coerceIn(15,240),breakCapAllowed=(capBreaks.toIntOrNull()?:2).coerceIn(1,5),
                    breakCapBreakMins=(capBreak.toIntOrNull()?:5).coerceIn(1,30),breakCapTargetMins=(capTarget.toIntOrNull()?:60).coerceIn(15,240))
                timer=FocusTimerStore.configure(activity,config=cfg);activity.showNotice("Timer settings saved.")
            })
            Row(Modifier.fillMaxWidth().padding(top=8.dp).background(c.surface2,RoundedCornerShape(12.dp))
                .clickable{
                    if(!timer.extendedShieldLock&&!activity.trackingEnabled()) {
                        activity.showNotice("Enable Accessibility first so Extended Shield can block other apps.")
                        activity.openAccessibilitySettings()
                    } else {
                        FocusTimerStore.setExtendedShield(activity,!timer.extendedShieldLock)
                        timer=FocusTimerStore.snapshot(activity)
                    }
                }.padding(11.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)){AText("Extended Shield Lock",size=12,color=c.ink,weight=FontWeight.SemiBold);AText("Block non-essential apps and lock Vigil to the timer until a break.",size=10,color=c.muted)}
                Box(Modifier.size(27.dp).clip(CircleShape).background(c.surface).border(1.dp,c.borderStrong,CircleShape).clickable { extendedInfoOpen=true },contentAlignment=Alignment.Center){AText("i",size=13,color=c.accent,weight=FontWeight.Bold)}
                Spacer(Modifier.width(6.dp))
                AtelierStamp(if(timer.extendedShieldLock)"ON" else "OFF",if(timer.extendedShieldLock)"crimson" else "neutral")
            }
            AtelierButton(if(bound==null)"Choose a task to bind" else "Bound · "+bound.title,modifier=Modifier.fillMaxWidth(),compact=true,onClick={pickerOpen=true})
            AtelierButton("Start "+timer.mode.replaceFirstChar{it.uppercase()},modifier=Modifier.fillMaxWidth(),accent=true,onClick={
                timer=FocusTimerStore.start(activity)
                activity.refreshUi()
                if(!activity.trackingEnabled()) activity.showNotice("Timer started. Enable Vigil's Accessibility service to show the floating timer over other apps.")
            })
        } else {
            AText(when(timer.phase) {
                "overtime"->"The Pomodoro work target has elapsed; the stopwatch continues until you take a break."
                "break"->"Break time is tracked separately and is not counted as study."
                "unexpected"->"The study clock is paused while this interruption is measured."
                else->"Study, break and interruption time are saved as separate phases."
            },size=10,color=c.muted)
            when(timer.phase) {
                "break"->AtelierButton("Resume Study",modifier=Modifier.fillMaxWidth(),accent=true,onClick={timer=FocusTimerStore.resumeStudy(activity)})
                "unexpected"->AtelierButton("End Unexpected & Resume",modifier=Modifier.fillMaxWidth(),accent=true,onClick={interruptionOpen=true})
                else->{
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        AtelierButton(if(timer.paused)"Resume" else "Pause",modifier=Modifier.weight(1f),accent=true,onClick={timer=if(timer.paused)FocusTimerStore.resume(activity) else FocusTimerStore.pause(activity)})
                        AtelierButton("Take Break",modifier=Modifier.weight(1f),onClick={
                            val next=FocusTimerStore.takeBreak(activity)
                            if(next.breaksUsed==timer.breaksUsed)activity.showNotice("Break limit reached for this Break Cap session.")
                            timer=next
                        })
                    }
                    AtelierButton("⚡ Log Unexpected Task",modifier=Modifier.fillMaxWidth(),compact=true,onClick={timer=FocusTimerStore.startUnexpected(activity)})
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                AtelierButton(if(overTen)"Record & Stop" else "Stop Focus",modifier=Modifier.weight(1f),compact=true,onClick={confirmAction=if(overTen)"record" else "stop_short"})
                if(overTen)AtelierButton("Don't Record",modifier=Modifier.weight(1f),compact=true,onClick={confirmAction="dont_record"})
            }
            AtelierButton("★ Finish Task & Record",modifier=Modifier.fillMaxWidth(),compact=true,onClick={confirmAction="finish"})
            AtelierButton("Phase ledger · "+timer.phaseLogs.size,modifier=Modifier.fillMaxWidth(),compact=true,onClick={showLedger=!showLedger})
            if(showLedger) {
                (timer.phaseLogs + if(timer.phaseElapsedSec>0L) listOf(FocusPhaseLog(timer.phase,FocusTimerStore.phaseLabel(timer),timer.phaseElapsedSec,System.currentTimeMillis())) else emptyList()).forEach { entry -> Row(Modifier.fillMaxWidth().padding(top=5.dp),verticalAlignment=Alignment.CenterVertically) {
                    AText(entry.label,size=9,color=c.ink,modifier=Modifier.weight(1f));AText(formatDuration(entry.durationSec*1000L),size=9,color=c.muted,family=Technical)
                }}
            }
        }
        AText("Pomodoro enters overtime automatically. Break Cap enforces the configured maximum number of breaks.",size=9,color=c.muted,modifier=Modifier.padding(top=8.dp))
    }

    if(extendedInfoOpen) AtelierDialog("Extended Shield Protection",onDismiss={extendedInfoOpen=false}) {
        AText("When ON",size=14,color=c.sage,weight=FontWeight.Bold)
        AText("During a focus session, Vigil keeps you inside the study flow and blocks non-essential apps. A break or ending the session releases the extended lock. Accessibility access must remain enabled for app blocking to work.",size=11,color=c.ink2)
        Spacer(Modifier.height(10.dp))
        AText("When OFF",size=14,color=c.ochre,weight=FontWeight.Bold)
        AText("Your phone remains available normally while the timer records the session. Standard app and website rules continue to apply, but the extended study lock is not enforced.",size=11,color=c.ink2)
        Spacer(Modifier.height(10.dp))
        AText("If you want to study independently from your phone, turn Extended Shield Protection ON before starting the timer.",size=12,color=c.ink,weight=FontWeight.SemiBold)
        AtelierButton("Got it",modifier=Modifier.fillMaxWidth(),accent=true,onClick={extendedInfoOpen=false})
    }

    if(pickerOpen) AtelierDialog("Select Bound Task",onDismiss={pickerOpen=false}) {
        AText("Filter pending tasks by subject, chapter and topic. Pin important syllabus items.",size=10,color=c.muted)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            listOf("All","Physics","Chemistry","Maths","General").forEach { subj ->
                AtelierButton(subj,compact=true,accent=pickerSubject==subj,onClick={
                    pickerSubject=subj;pickerChapter="All";pickerTopic="All";showChapterOptions=false;showTopicOptions=false;pickerRevision++
                })
            }
        }
        val pinPrefs=activity.getSharedPreferences("vigil_syllabus_pins",0)
        val pinnedChapters=pinPrefs.getStringSet("chapters",emptySet()).orEmpty()
        if(pickerSubject=="All") {
            AtelierButton("Chapter filter · Select a subject first",modifier=Modifier.fillMaxWidth(),compact=true,enabled=false,onClick={})
        } else {
            val selectedChapter=chapters.firstOrNull{it.id==pickerChapter}
            AtelierButton(if(selectedChapter==null)"Choose Chapter" else "Chapter · "+selectedChapter.chapter,
                modifier=Modifier.fillMaxWidth(),compact=true,onClick={showChapterOptions=!showChapterOptions})
            if(showChapterOptions) {
                AText("CHAPTERS · SEARCH & PIN",size=8,color=c.muted,family=Technical,weight=FontWeight.Bold)
                AtelierField(pickerChapterSearch,{pickerChapterSearch=it},"Search chapters")
                chapters.filter{it.subject==pickerSubject&&(pickerChapterSearch.isBlank()||it.chapter.contains(pickerChapterSearch,true))}
                    .sortedWith(compareByDescending<SyllabusChapter>{it.id in pinnedChapters}.thenBy{it.classLevel}.thenBy{it.chapter})
                    .forEach { ch ->
                        Row(Modifier.fillMaxWidth().padding(vertical=2.dp).background(if(pickerChapter==ch.id)c.accentSoft else c.surface2,RoundedCornerShape(9.dp))
                            .clickable{pickerChapter=ch.id;pickerTopic="All";showChapterOptions=false;showTopicOptions=false;pickerRevision++}
                            .padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)){AText("Class "+(if(ch.classLevel==0)11 else ch.classLevel)+" · "+ch.subject,size=8,color=c.muted);AText(ch.chapter,size=10,color=c.ink,weight=FontWeight.SemiBold)}
                            AText(if(ch.id in pinnedChapters)"★" else "☆",size=15,color=c.accent,modifier=Modifier.clickable{
                                val next=pinnedChapters.toMutableSet().apply{if(ch.id in this)remove(ch.id)else add(ch.id)}
                                pinPrefs.edit().putStringSet("chapters",next).apply();pickerRevision++
                            }.padding(5.dp))
                        }
                    }
            }
        }
        if(pickerChapter!="All") {
            val pinnedTopics=pinPrefs.getStringSet("topics",emptySet()).orEmpty()
            val selectedTopic=topics.firstOrNull{it.id==pickerTopic}
            AtelierButton(if(selectedTopic==null)"All topics · Choose a sub-topic" else "Topic · "+selectedTopic.title,
                modifier=Modifier.fillMaxWidth(),compact=true,onClick={showTopicOptions=!showTopicOptions})
            if(showTopicOptions) {
                AText("TOPICS · SEARCH & PIN",size=8,color=c.muted,family=Technical,weight=FontWeight.Bold)
                AtelierField(pickerTopicSearch,{pickerTopicSearch=it},"Search topics")
                topics.filter{it.chapterId==pickerChapter&&(pickerTopicSearch.isBlank()||it.title.contains(pickerTopicSearch,true))}
                    .sortedWith(compareByDescending<StudyTopic>{it.id in pinnedTopics}.thenBy{it.title}).forEach { topic ->
                        Row(Modifier.fillMaxWidth().padding(vertical=2.dp).background(if(pickerTopic==topic.id)c.accentSoft else c.surface2,RoundedCornerShape(9.dp))
                            .clickable{pickerTopic=topic.id;showTopicOptions=false;pickerRevision++}.padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)){AText(topic.title,size=10,color=c.ink);if(topic.lectureDone)AText("Lecture complete",size=8,color=c.sage)}
                            AText(if(topic.id in pinnedTopics)"★" else "☆",size=14,color=c.accent,modifier=Modifier.clickable{
                                val next=pinnedTopics.toMutableSet().apply{if(topic.id in this)remove(topic.id)else add(topic.id)}
                                pinPrefs.edit().putStringSet("topics",next).apply();pickerRevision++
                            }.padding(5.dp))
                        }
                    }
            }
        }
        AtelierField(pickerSearch,{pickerSearch=it},"Search pending tasks")
        AText(filteredTasks.size.toString()+" matching pending tasks",size=9,color=c.muted)
        filteredTasks.forEach { task ->
            val topicName=topics.firstOrNull { it.id==task.topicId }?.title.orEmpty()
            AtelierCard(compact=true) {
                Row(Modifier.fillMaxWidth().clickable {
                    val activeTask=PlannerStore.all(activity).firstOrNull{it.status=="in_progress"&&it.id!=task.id}
                    if(activeTask!=null) activity.showNotice("${activeTask.title} is already started. Finish or stop it from Plan before changing the timer task.")
                    else { FocusTimerStore.bindTask(activity,task.id);timer=FocusTimerStore.snapshot(activity);pickerOpen=false;activity.refreshUi() }
                },verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AText(task.subject+" · "+task.chapter,size=8,color=c.accent,weight=FontWeight.Bold)
                        AText(task.title,size=11,color=c.ink,weight=FontWeight.SemiBold)
                        AText((if(topicName.isNotBlank())topicName+" · " else "")+task.plannedDate+" · "+task.loggedMinutes+"m / "+task.plannedMinutes+"m est",
                            size=8,color=c.muted)
                    }
                    AtelierStamp(if(task.id==timer.boundTaskId)"BOUND" else "SELECT",if(task.id==timer.boundTaskId)"sage" else "neutral")
                }
            }
        }
        if(filteredTasks.isEmpty())EmptyCard("No matching pending tasks","Create a task in Plan and link it to a chapter or topic.")
        AtelierButton("＋ Quick Add in Plan",modifier=Modifier.fillMaxWidth(),onClick={
            activity.getSharedPreferences("vigil_today_quick_add",0).edit().putString("subject",pickerSubject)
                .putString("chapterId",pickerChapter).putString("topicId",pickerTopic).putBoolean("open",true).apply()
            pickerOpen=false;activity.navigateTo("Planner")
        })
        AtelierButton("Clear task binding",modifier=Modifier.fillMaxWidth(),compact=true,onClick={
            val bound=PlannerStore.all(activity).firstOrNull{it.id==timer.boundTaskId}
            if(bound?.status=="in_progress")activity.updateTask(bound.copy(status="pending",completedAt=null))
            FocusTimerStore.bindTask(activity,null);timer=FocusTimerStore.snapshot(activity);pickerOpen=false;activity.refreshUi()
        })
    }
    if(interruptionOpen) AtelierDialog("Log unexpected task",onDismiss={interruptionOpen=false}) {
        AText("Add an optional note for the session record and AI Coach. Interruption duration is already measured.",size=10,color=c.muted)
        AtelierField(interruptionNote,{interruptionNote=it},"What interrupted the study block?")
        AtelierButton("Log & Resume Study",modifier=Modifier.fillMaxWidth(),accent=true,onClick={
            timer=FocusTimerStore.endUnexpected(activity,interruptionNote);interruptionNote="";interruptionOpen=false;activity.refreshUi()
        })
    }
    if(confirmAction.isNotBlank()) AtelierDialog(
        when(confirmAction){"finish"->"Finish task?";"record"->"Record session?";"dont_record"->"Discard session?";else->"Stop focus?"},
        onDismiss={confirmAction=""}
    ) {
        AText(when(confirmAction) {
            "finish"->"Mark the bound task complete and record all phases. Linked topic/chapter completion rules will run."
            "record"->"Record "+formatDuration(timer.totalStudySec*1000L)+" of study time and close this session."
            "dont_record"->"Discard the study minutes. The exit penalty still affects the focus score."
            else->"This session is 10 minutes or shorter and will not count as recorded study time."
        },size=11,color=c.muted)
        AtelierButton("Confirm",modifier=Modifier.fillMaxWidth(),accent=true,onClick={
            val reason=confirmAction
            val saved=FocusTimerStore.finish(activity,reason)
            if(saved!=null && saved.taskId==null && saved.studyMinutes>0 && (reason=="record"||reason=="finish")) {
                sessionEdit=saved
                sessionTitle=saved.displayName
                sessionSpecification=saved.specification
                sessionSubject=saved.subject.ifBlank{"General"}
                sessionChapter=saved.chapter.ifBlank{"General"}
                sessionTopic=saved.topic.ifBlank{"General"}
            }
            confirmAction="";timer=FocusTimerStore.snapshot(activity);activity.refreshUi()
        })
        AtelierButton("Cancel",modifier=Modifier.fillMaxWidth(),compact=true,onClick={confirmAction=""})
    }
    sessionEdit?.let { record ->
        AtelierDialog("Name your recorded session",onDismiss={sessionEdit=null}) {
            AText("This session is not bound to any task. Please link it from Recorded Sessions so your task reports stay accurate.",size=10,color=c.muted)
            Spacer(Modifier.height(8.dp))
            AtelierField(sessionTitle,{sessionTitle=it},"Recorded session name")
            Spacer(Modifier.height(7.dp))
            AtelierField(sessionSubject,{sessionSubject=it},"Subject · General by default")
            AtelierField(sessionChapter,{sessionChapter=it},"Chapter · General by default")
            AtelierField(sessionTopic,{sessionTopic=it},"Topic · General by default")
            AtelierField(sessionSpecification,{sessionSpecification=it},"What did you study? (optional)",singleLine=false)
            AtelierButton("Save session details",modifier=Modifier.fillMaxWidth(),accent=true,onClick={
                FocusTimerStore.updateSessionDetails(activity,record.id,sessionTitle,sessionSpecification,sessionSubject,sessionChapter,sessionTopic)
                sessionEdit=null;activity.refreshUi()
            })
            AtelierButton("Go to Recorded Sessions",modifier=Modifier.fillMaxWidth(),compact=true,accent=true,onClick={
                sessionEdit=null
                activity.navigateTo("Dashboard")
            })
            AtelierButton("Skip",modifier=Modifier.fillMaxWidth(),compact=true,onClick={sessionEdit=null})
        }
    }
}

@Composable
private fun FocusTimerOverlayHost(activity:MainActivity) {
    var timer by remember { mutableStateOf(FocusTimerStore.snapshot(activity)) }
    var finishAsk by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf("") }
    var interruptionOpen by remember { mutableStateOf(false) }
    var interruptionNote by remember { mutableStateOf("") }
    val c=LocalAtelier.current
    val overlayPrefs=activity.getSharedPreferences("vigil_timer_overlay",0)
    var floatingOffset by remember { mutableStateOf(Offset(
        overlayPrefs.getFloat("x",0f),overlayPrefs.getFloat("y",0f)
    )) }
    LaunchedEffect(Unit) {
        while(true) {
            delay(700L)
            val next=FocusTimerStore.snapshot(activity)
            if(!timer.overtimeNotified&&next.overtimeNotified)activity.showNotice("Pomodoro target reached. Overtime is running until you take a break.")
            if(!timer.breakEndNotified&&next.breakEndNotified)activity.showNotice("Break countdown finished. Resume study when ready.")
            if(next!=timer)timer=next
        }
    }
    val seconds=FocusTimerStore.displaySeconds(timer)
    val digits=(if(seconds<0||timer.phase=="overtime")"+" else "")+
        "%02d:%02d".format(kotlin.math.abs(seconds)/60L,kotlin.math.abs(seconds)%60L)
    val shielded=timer.active&&timer.extendedShieldLock&&timer.phase!="break"
    if(timer.active&&(shielded||timer.fullscreen)) {
        Dialog(onDismissRequest={},properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnBackPress=false,dismissOnClickOutside=false)) {
            Column(Modifier.fillMaxSize().background(Color(0xFF030407)).padding(22.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                AText(if(shielded)"VIGIL · EXTENDED SHIELD" else "VIGIL · FOCUS SESSION",
                    size=9,color=Color(0xFF8B93A7),family=Technical,weight=FontWeight.Bold,tracking=1.2f)
                Spacer(Modifier.height(24.dp))
                AText(digits,size=56,color=Color.White,family=Editorial,weight=FontWeight.SemiBold)
                AText(FocusTimerStore.phaseLabel(timer),size=10,color=Color(0xFF9CA3AF),family=Technical)
                Spacer(Modifier.height(12.dp))
                val task=PlannerStore.all(activity).firstOrNull{it.id==timer.boundTaskId}
                AText(task?.subject?:"General Focus",size=9,color=Color(0xFF8B93A7))
                AText(task?.title?:"Unbound Study Sprint",size=13,color=Color.White,weight=FontWeight.SemiBold,align=TextAlign.Center)
                AText("Study "+formatDuration(timer.totalStudySec*1000L)+" · Break "+formatDuration(timer.totalBreakSec*1000L)+
                    " · Unexpected "+formatDuration(timer.totalUnexpectedSec*1000L),size=9,color=Color(0xFF8B93A7),align=TextAlign.Center)
                Spacer(Modifier.height(22.dp))
                when(timer.phase) {
                    "break"->AtelierButton("Resume Study",modifier=Modifier.fillMaxWidth(),accent=true,onClick={
                        timer=FocusTimerStore.resumeStudy(activity);activity.refreshUi()
                    })
                    "unexpected"->AtelierButton("End Unexpected & Resume",modifier=Modifier.fillMaxWidth(),accent=true,onClick={interruptionOpen=true})
                    else->{
                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            AtelierButton(if(timer.paused)"Resume" else "Pause",modifier=Modifier.weight(1f),onClick={
                                timer=if(timer.paused)FocusTimerStore.resume(activity) else FocusTimerStore.pause(activity)
                            })
                            AtelierButton("Take Break",modifier=Modifier.weight(1f),accent=true,onClick={
                                val next=FocusTimerStore.takeBreak(activity)
                                if(next.breaksUsed==timer.breaksUsed)activity.showNotice("Break limit reached for this Break Cap session.")
                                timer=next;activity.refreshUi()
                            })
                        }
                        AtelierButton("⚡ Unexpected Task",modifier=Modifier.fillMaxWidth(),onClick={
                            timer=FocusTimerStore.startUnexpected(activity);activity.refreshUi()
                        })
                    }
                }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    AtelierButton(if(timer.totalStudySec>600)"Record Session" else "Stop Focus",
                        modifier=Modifier.weight(1f),compact=true,onClick={confirmAction=if(timer.totalStudySec>600)"record" else "stop_short"})
                    if(timer.totalStudySec>600)AtelierButton("Don't Record",modifier=Modifier.weight(1f),compact=true,onClick={confirmAction="dont_record"})
                }
                AtelierButton("★ Finish Task & Record",modifier=Modifier.fillMaxWidth(),compact=true,onClick={confirmAction="finish"})
                if(!shielded||timer.phase=="break") {
                    Spacer(Modifier.height(8.dp))
                    AtelierButton("↙ Use VIGIL",modifier=Modifier.fillMaxWidth(),onClick={
                        timer=FocusTimerStore.minimize(activity);activity.refreshUi()
                    })
                } else {
                    AText("Vigil is locked until you enter a break or finish this session.",size=9,color=Color(0xFF8B93A7),align=TextAlign.Center)
                }
            }
        }
    } else if(timer.active) {
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.BottomEnd) {
            Row(Modifier.offset { IntOffset(floatingOffset.x.roundToInt(),floatingOffset.y.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd={overlayPrefs.edit().putFloat("x",floatingOffset.x).putFloat("y",floatingOffset.y).apply()}
                    ) { change, dragAmount ->
                        change.consume()
                        floatingOffset += dragAmount
                    }
                }
                .padding(end=14.dp,bottom=106.dp).widthIn(min=210.dp,max=300.dp)
                .background(Color(0xFF101722),RoundedCornerShape(16.dp))
                .border(1.dp,Color(0xFF39445A),RoundedCornerShape(16.dp))
                .clickable{timer=FocusTimerStore.expand(activity)}.padding(11.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    AText(digits,size=20,color=Color.White,family=Technical,weight=FontWeight.Bold)
                    AText(FocusTimerStore.phaseLabel(timer),size=8,color=Color(0xFF9CA3AF),family=Technical)
                }
                AText("OPEN",size=9,color=Color(0xFFA5B4FC),weight=FontWeight.Bold,modifier=Modifier.padding(5.dp))
                AText(if(timer.paused)"▶" else "Ⅱ",size=16,color=Color.White,modifier=Modifier.clickable{
                    timer=if(timer.paused)FocusTimerStore.resume(activity) else FocusTimerStore.pause(activity)
                }.padding(7.dp))
            }
        }
    }
    if(interruptionOpen) AtelierDialog("Log unexpected task",onDismiss={interruptionOpen=false}) {
        AText("Add an optional note for AI Coach. Interruption time is already measured.",size=10,color=c.muted)
        AtelierField(interruptionNote,{interruptionNote=it},"What interrupted the study block?")
        AtelierButton("Log & Resume Study",modifier=Modifier.fillMaxWidth(),accent=true,onClick={
            timer=FocusTimerStore.endUnexpected(activity,interruptionNote);interruptionNote="";interruptionOpen=false;activity.refreshUi()
        })
    }
    if(confirmAction.isNotBlank()) AtelierDialog(
        when(confirmAction){"finish"->"Finish task?";"record"->"Record session?";"dont_record"->"Discard session?";else->"Stop focus?"},
        onDismiss={confirmAction=""}
    ) {
        AText(when(confirmAction) {
            "finish"->"Record the session and mark the bound task complete. Linked syllabus completion rules will run."
            "record"->"Record "+formatDuration(timer.totalStudySec*1000L)+" of study time."
            "dont_record"->"Discard study minutes. The exit penalty still affects your focus score."
            else->"This session is 10 minutes or shorter and will not count as recorded study time."
        },size=11,color=c.muted)
        AtelierButton("Confirm",modifier=Modifier.fillMaxWidth(),accent=true,onClick={
            FocusTimerStore.finish(activity,confirmAction);confirmAction="";timer=FocusTimerStore.snapshot(activity);activity.refreshUi()
        })
        AtelierButton("Cancel",modifier=Modifier.fillMaxWidth(),compact=true,onClick={confirmAction=""})
    }
}


@Composable
private fun TimerMiniMetric(label:String,value:String) {
    val c=LocalAtelier.current
    Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.padding(horizontal=5.dp)) {
        AText(label,size=7,color=c.muted,family=Technical,weight=FontWeight.Bold)
        AText(value,size=10,color=c.ink2,family=Technical,weight=FontWeight.SemiBold)
    }
}

@Composable
private fun TodayQueueCard(activity: MainActivity) {
    val c = LocalAtelier.current
    val revision = LocalAtelierRevision.current
    var showAll by remember { mutableStateOf(false) }
    var deleteTask by remember { mutableStateOf<StudyTask?>(null) }
    var pendingStartTask by remember { mutableStateOf<StudyTask?>(null) }
    val today = StudyPlanningStore.today(activity)
    val allToday = remember(revision) { PlannerStore.all(activity).filter { it.plannedDate == today } }
    val pending = allToday.filter { it.status != "completed" }.sortedWith(
        compareByDescending<StudyTask> { it.priority }.thenByDescending { it.createdAt }
    )
    val done = allToday.filter { it.status == "completed" }.sortedByDescending { it.completedAt ?: it.createdAt }
    var shownPending = pending
    var shownDone = done
    if (!showAll && allToday.size > 7) {
        var pCount = minOf(5, pending.size)
        var dCount = minOf(2, done.size)
        var remaining = 7 - pCount - dCount
        if (remaining > 0) { val extra = minOf(remaining, pending.size - pCount); pCount += extra; remaining -= extra }
        if (remaining > 0) dCount += minOf(remaining, done.size - dCount)
        shownPending = pending.take(pCount)
        shownDone = done.take(dCount)
    }
    SectionTitle("TODAY'S QUEUE", "${pending.size} pending · ${done.size} completed")
    if (allToday.isEmpty()) {
        EmptyCard("No tasks scheduled for today", "Add tasks in Plan. They will appear here automatically.")
        AtelierButton("＋ Quick Add Task", modifier = Modifier.fillMaxWidth(), accent = true, onClick = {
            activity.getSharedPreferences("vigil_today_quick_add", 0).edit()
                .putString("subject", "All").putString("chapterId", "All")
                .putString("topicId", "All").putBoolean("open", true).apply()
            activity.navigateTo("Planner")
        })
    } else {
        (shownPending + shownDone).forEach { task ->
            TaskCard(
                activity = activity,
                task = task,
                onStatus = {
                    val next = when (task.status) {
                        "pending" -> "in_progress"
                        "in_progress" -> "completed"
                        else -> "pending"
                    }
                    if (next == "in_progress") {
                        val activeTask = PlannerStore.all(activity).firstOrNull { it.status == "in_progress" && it.id != task.id }
                        if (activeTask != null) pendingStartTask = task
                        else {
                            FocusTimerStore.bindTask(activity, task.id)
                            activity.updateTask(task.copy(status = "in_progress", completedAt = null))
                        }
                    } else {
                        val timer = FocusTimerStore.snapshot(activity)
                        if (next == "completed" && timer.active && timer.boundTaskId == task.id) {
                            FocusTimerStore.finish(activity, "finish")
                            activity.refreshUi()
                        } else {
                            activity.updateTask(task.copy(status = next,
                                completedAt = if (next == "completed") System.currentTimeMillis() else null))
                        }
                        if (next == "pending" && timer.boundTaskId == task.id) FocusTimerStore.bindTask(activity, null)
                    }
                },
                onMarks = { activity.openMarksForTask(task.id) },
                onDelete = { deleteTask = task }
            )
        }
        if (allToday.size > 7) {
            AtelierButton(
                if (showAll) "Show Compact Top 7" else "Show All ${allToday.size} Today Tasks",
                modifier = Modifier.fillMaxWidth(), compact = true, onClick = { showAll = !showAll }
            )
        }
        AtelierButton("＋ Quick Add Task", modifier = Modifier.fillMaxWidth(), compact = true, onClick = {
            activity.getSharedPreferences("vigil_today_quick_add", 0).edit()
                .putString("subject", "All").putString("chapterId", "All")
                .putString("topicId", "All").putBoolean("open", true).apply()
            activity.navigateTo("Planner")
        })
    }
    pendingStartTask?.let { requested ->
        val current = PlannerStore.all(activity).firstOrNull { it.status == "in_progress" && it.id != requested.id }
        if (current != null) AtelierDialog("A task is already started", onDismiss = { pendingStartTask = null }) {
            AText("${current.title} is still marked in progress. Finish it or stop it before starting another task.", size = 11, color = c.ink2)
            AtelierButton("Finish it", modifier = Modifier.fillMaxWidth(), compact = true, accent = true, onClick = {
                val timer = FocusTimerStore.snapshot(activity)
                if (timer.active && timer.boundTaskId == current.id) FocusTimerStore.finish(activity, "finish")
                else activity.updateTask(current.copy(status = "completed", completedAt = System.currentTimeMillis()))
                FocusTimerStore.bindTask(activity, requested.id)
                activity.updateTask(requested.copy(status = "in_progress", completedAt = null))
                pendingStartTask = null
                activity.refreshUi()
            })
            AtelierButton("Stop that", modifier = Modifier.fillMaxWidth(), compact = true, onClick = {
                val timer = FocusTimerStore.snapshot(activity)
                if (timer.active && timer.boundTaskId == current.id) FocusTimerStore.stop(activity)
                activity.updateTask(current.copy(status = "pending", completedAt = null))
                FocusTimerStore.bindTask(activity, requested.id)
                activity.updateTask(requested.copy(status = "in_progress", completedAt = null))
                pendingStartTask = null
                activity.refreshUi()
            })
        } else AtelierDialog("Start task", onDismiss = { pendingStartTask = null }) {
            AText("No other task is currently marked in progress. Start this task now?", size = 11, color = c.muted)
            AtelierButton("Start task", modifier = Modifier.fillMaxWidth(), compact = true, accent = true, onClick = {
                FocusTimerStore.bindTask(activity, requested.id)
                activity.updateTask(requested.copy(status = "in_progress", completedAt = null))
                pendingStartTask = null
            })
        }
    }
    deleteTask?.let { task ->
        ConfirmDialog(
            if (task.status == "completed") "Delete finished task?" else "Delete pending task?",
            "Permanently remove “" + task.title + "” from today's queue.",
            "Delete",
            onDismiss = { deleteTask = null },
            onConfirm = {
                if (FocusTimerStore.snapshot(activity).boundTaskId == task.id) FocusTimerStore.bindTask(activity, null)
                activity.removeTask(task.id)
                deleteTask = null
            }
        )
    }
}

@Composable
private fun DashboardScreen(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    val tracking = activity.trackingEnabled()
    if (!tracking) {
        AtelierNotice("Accessibility service is off", "Enable SiteGuardService to record local app and website activity.", "Setup", "crimson") { activity.openAccessibilitySettings() }
        ExamLockCard(activity)
    }
    val pause = activity.getSharedPreferences("boot", 0).getBoolean("emergency_pause", false)
    if (pause) AtelierNotice("Emergency pause active", "Monitoring was paused after repeated restarts. Review Controls when ready.", "Review", "ochre") { activity.navigateTo("Settings") }

    val logicalDate = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(StudyPlanningStore.today(activity)) }.getOrNull() ?: Date()
    SectionTitle("TODAY", DateFormat.getDateInstance(DateFormat.FULL).format(logicalDate))
    val todaySessions = FocusTimerStore.todaySessions(activity)
    val recordedSessions = todaySessions.filter { it.endedReason == "record" || it.endedReason == "finish" }
    val studyMins = recordedSessions.sumOf { it.studyMinutes }
    val estimatedMins = recordedSessions.sumOf { it.estimatedMinutes }
    val efficiency = if (studyMins <= estimatedMins || estimatedMins <= 0) 100 else
        (100.0 / (1.0 + .85 * Math.pow(studyMins.toDouble() / estimatedMins - 1.0, 1.8))).toInt().coerceIn(10, 100)
    val focusWeight = todaySessions.sumOf { maxOf(it.studyMinutes, 10) }
    val focusScore = if (focusWeight == 0) 100 else
        (todaySessions.sumOf { it.focusScore * maxOf(it.studyMinutes, 10) } / focusWeight)
    Row(Modifier.fillMaxWidth()) {
        MetricCard("Efficiency", "$efficiency%", "Study vs task estimate", c.accent, Modifier.weight(1f))
        MetricCard("Total Today's Study Time", formatDuration(studyMins * 60_000L), "Recorded study time", c.sage, Modifier.weight(1f))
        MetricCard("Focus Score", focusScore.toString(), todaySessions.size.toString() + " ended sessions", c.ochre, Modifier.weight(1f))
    }
    TodayTimerCard(activity)

    TodayQueueCard(activity)
    RecordedSessionsCard(activity)

}

@Composable
private fun RecordedSessionsCard(activity:MainActivity) {
    val c=LocalAtelier.current
    val refreshRevision=LocalAtelierRevision.current
    var revision by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<FocusSessionRecord?>(null) }
    var viewing by remember { mutableStateOf<FocusSessionRecord?>(null) }
    var name by remember { mutableStateOf("") }
    var specification by remember { mutableStateOf("") }
    var boundIds by remember { mutableStateOf(setOf<String>()) }
    val today=StudyPlanningStore.today(activity)
    val tasks=remember(refreshRevision){PlannerStore.all(activity)}
    val todayTasks=tasks.filter{it.plannedDate==today}
    val sessions=remember(revision,refreshRevision) {
        FocusTimerStore.recentSessions(activity,100).filter { it.endedReason=="record"||it.endedReason=="finish" }.sortedByDescending{it.endedAt}
    }
    fun openEdit(record:FocusSessionRecord) { editing=record;name=record.displayName;specification=record.specification;boundIds=record.taskIds.toSet() }
    SectionTitle("RECORDED SESSIONS","${sessions.size} saved study sessions · newest first")
    if(sessions.isEmpty()) EmptyCard("No recorded sessions yet","Recorded focus sessions will appear here.")
    else sessions.forEach { record ->
        val linked=tasks.filter{it.id in record.taskIds || it.id==record.taskId}
        AtelierCard(compact=true) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    AText(record.displayName.ifBlank{"Recorded session"},size=14,color=c.ink,weight=FontWeight.SemiBold)
                    AText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(record.endedAt)),size=9,color=c.muted,family=Technical)
                }
                AtelierStamp(record.mode.replaceFirstChar{it.uppercase()},"sage")
            }
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically) {
                AText(formatDuration(record.rawStudySeconds*1000L),size=12,color=c.accent,weight=FontWeight.Bold)
                AText("Focus",size=9,color=c.muted)
                AText("· "+formatDuration(record.rawBreakSeconds*1000L)+" break",size=9,color=c.ink2)
            }
            AText(if(linked.isEmpty())"No bound tasks" else linked.joinToString(" · "){it.title},size=10,color=if(linked.isEmpty())c.ochre else c.ink2,maxLines=2)
            Spacer(Modifier.height(5.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                AtelierButton("View",modifier=Modifier.weight(1f),compact=true,onClick={viewing=record})
                AtelierButton("Edit",modifier=Modifier.weight(1f),compact=true,accent=true,onClick={openEdit(record)})
            }
        }
    }
    viewing?.let { record ->
        AtelierDialog("Session details",onDismiss={viewing=null}) {
            AText(record.displayName,size=16,color=c.ink,weight=FontWeight.SemiBold)
            AText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(record.endedAt)),size=9,color=c.muted)
            SectionTitle("TIME SUMMARY")
            listOf("Total focus time" to record.rawStudySeconds,"Total break time" to record.rawBreakSeconds,
                "Unexpected break time" to record.rawUnexpectedSeconds).forEach{(label,seconds)->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    AText(label,size=10,color=c.ink2);AText(formatDuration(seconds*1000L),size=10,color=c.accent,weight=FontWeight.Bold)
                }
            }
            SectionTitle("BOUND TASKS")
            val linked=tasks.filter{it.id in record.taskIds || it.id==record.taskId}
            if(linked.isEmpty())AText("No tasks are bound to this session.",size=10,color=c.muted)
            linked.forEach{task->
                AText(task.title,size=11,color=c.ink,weight=FontWeight.SemiBold)
                AText(listOf(task.subject,task.chapter,StudyTopicStore.all(activity).firstOrNull{it.id==task.topicId}?.title.orEmpty()).filter{it.isNotBlank()}.joinToString(" · "),size=9,color=c.muted)
            }
            SectionTitle("SESSION LOG")
            if(record.phases.isEmpty())AText("No phase log was saved.",size=10,color=c.muted)
            record.phases.forEach{phase->
                Column(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        AText(when(phase.kind) {
                            "started" -> "Started timer"
                            "paused" -> "Paused for "+formatDuration(phase.durationSec*1000L)
                            "break" -> "Took a break of "+formatDuration(phase.durationSec*1000L)
                            "unexpected" -> "Unexpected break · "+formatDuration(phase.durationSec*1000L)
                            else -> "Studied for "+formatDuration(phase.durationSec*1000L)
                        },size=10,color=c.ink,weight=FontWeight.SemiBold)
                        if(phase.kind=="started") AText("Session started",size=9,color=c.accent)
                    }
                    AText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(phase.endedAt)),size=8,color=c.muted)
                }
            }
            AtelierButton("Close",modifier=Modifier.fillMaxWidth(),compact=true,onClick={viewing=null})
        }
    }
    editing?.let { record ->
        AtelierDialog("Edit recorded session",onDismiss={editing=null}) {
            AtelierField(name,{name=it},"Session name")
            AtelierField(specification,{specification=it},"Session notes",singleLine=false)
            SectionTitle("BOUND TASKS","Select any of today's tasks. A link does not mark a task complete.")
            if(todayTasks.isEmpty())AText("There are no tasks dated today.",size=10,color=c.muted)
            todayTasks.forEach{task->
                Row(Modifier.fillMaxWidth().clickable{
                    boundIds=if(task.id in boundIds)boundIds-task.id else boundIds+task.id
                }.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(20.dp).border(1.dp,if(task.id in boundIds)c.accent else c.borderStrong,RoundedCornerShape(5.dp))
                        .background(if(task.id in boundIds)c.accentSoft else Color.Transparent,RoundedCornerShape(5.dp)),contentAlignment=Alignment.Center) {
                        if(task.id in boundIds)AText("✓",size=12,color=c.accent,weight=FontWeight.Bold)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        AText(task.title,size=11,color=c.ink,weight=FontWeight.SemiBold)
                        AText(listOf(task.subject,task.chapter).filter{it.isNotBlank()}.joinToString(" · "),size=9,color=c.muted)
                    }
                }
            }
            AtelierButton("Save changes",modifier=Modifier.fillMaxWidth(),compact=true,accent=true,onClick={
                val saved=FocusTimerStore.updateSessionDetails(activity,record.id,name,specification)
                val linked=FocusTimerStore.updateSessionTaskBindings(activity,record.id,boundIds.toList())
                if(saved&&linked){revision++;activity.refreshUi();editing=null}
            })
            AtelierButton("Cancel",modifier=Modifier.fillMaxWidth(),compact=true,onClick={editing=null})
        }
    }
}

@Composable
private fun AtelierNotice(title: String, body: String, action: String, tone: String, onClick: () -> Unit) {
    val c = LocalAtelier.current
    val bg = when (tone) { "crimson" -> c.crimsonSoft; "sage" -> c.sageSoft; else -> c.ochreSoft }
    val fg = when (tone) { "crimson" -> c.crimson; "sage" -> c.sage; else -> c.ochre }
    Row(
        Modifier.fillMaxWidth().padding(bottom = 11.dp).background(bg, RoundedCornerShape(16.dp))
            .border(1.dp, fg.copy(alpha = .28f), RoundedCornerShape(16.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            AText(title, size = 12, color = c.ink, weight = FontWeight.Bold)
            AText(body, size = 10, color = c.ink2)
        }
        Spacer(Modifier.width(8.dp))
        AText(action, size = 10, color = fg, weight = FontWeight.Bold, modifier = Modifier.clickable { onClick() }.padding(5.dp))
    }
}

@Composable
private fun QuickTile(title: String, detail: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAtelier.current
    Column(modifier.padding(bottom = 9.dp).background(c.surface, RoundedCornerShape(16.dp))
        .border(1.dp, c.border, RoundedCornerShape(16.dp)).clickable { onClick() }.padding(13.dp)) {
        AText(title, size = 13, color = c.ink, weight = FontWeight.SemiBold)
        AText(detail, size = 10, color = c.muted)
    }
}

@Composable
private fun EmptyCard(title: String, detail: String) {
    val c = LocalAtelier.current
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).border(1.dp, c.borderStrong, RoundedCornerShape(18.dp))
        .padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AText(title, size = 14, color = c.ink, weight = FontWeight.SemiBold, align = TextAlign.Center)
        AText(detail, size = 11, color = c.muted, align = TextAlign.Center)
    }
}

@Composable
private fun TimelineEntry(title: String, duration: String, time: String, kind: String) {
    val c = LocalAtelier.current
    Row(Modifier.fillMaxWidth().padding(bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(if (kind == "site") c.ochre else c.accent))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            AText(title, size = 12, color = c.ink, weight = FontWeight.SemiBold)
            AText(time, size = 9, color = c.muted, family = Technical)
        }
        AText(duration, size = 11, color = c.ink2, family = Technical, weight = FontWeight.SemiBold)
    }
}


@Composable
private fun PlannerScreen(activity:MainActivity,onAdd:()->Unit,onAddTest:()->Unit,onImport:()->Unit,onMarks:(StudyTask)->Unit,onDelete:(StudyTask)->Unit,onEdit:(StudyTask)->Unit) {
    val refreshRevision = LocalAtelierRevision.current
    ExamLockCard(activity)
    var tab by remember { mutableStateOf("Today’s Plan") }
    SectionTitle("PLANNER WORKSPACE","Tasks, syllabus structure and unfinished work.")
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        listOf("Today’s Plan","Chapters & Topics","Backlog & Syllabus").forEach { name ->
            AtelierButton(name,modifier=Modifier.weight(1f),compact=true,accent=tab==name,onClick={tab=name})
        }
    }
    Spacer(Modifier.height(9.dp))
    when(tab) {
        "Today’s Plan" -> PlannerTasksPanel(activity,onAdd,onAddTest,onImport,onMarks,onDelete,onEdit)
        "Chapters & Topics" -> ChapterTopicsScreen(activity,onAdd)
        else -> BacklogHub(activity)
    }
}

@Immutable
private data class KkStageOpt(
    val id: String,
    val label: String,
    val key: String,
    val dot: Color
)

@Immutable
private data class KkChapterRowState(
    val chapter: SyllabusChapter,
    val topics: List<StudyTopic>,
    val stageOpt: KkStageOpt,
    val masteredCount: Int,
    val syncedTopicIds: Set<String>
)

private data class KkTopicDraft(
    val existingId: String?,
    val title: String
)

private val KK_TOPIC_STAGES = listOf(
    KkStageOpt("Backlog", "Backlog", "backlog", Color(0xFFF87171)),
    KkStageOpt("Not started", "Not Started", "not_start", Color(0xFF64748B)),
    KkStageOpt("Lecture completed", "Lecture completed", "lecture", Color(0xFF38BDF8)),
    KkStageOpt("Notes completed", "Notes completed", "notes", Color(0xFFFBBF24)),
    KkStageOpt("Practice completed", "Practice completed", "practice", Color(0xFFF59E0B)),
    KkStageOpt("Revision done", "Revision done", "revision", Color(0xFF22C55E))
)

private val KK_CHAPTER_STAGES = listOf(
    KkStageOpt("Backlog", "Backlog", "backlog", Color(0xFFF87171)),
    KkStageOpt("Not started", "Not Started", "not_start", Color(0xFF64748B)),
    KkStageOpt("Lecture completed", "Theory completed", "theory", Color(0xFF38BDF8)),
    KkStageOpt("Notes completed", "Notes completed", "notes", Color(0xFFFBBF24)),
    KkStageOpt("Practice completed", "Practice completed", "practice", Color(0xFFF59E0B)),
    KkStageOpt("Revision completed", "Revision completed", "revision", Color(0xFF22C55E)),
    KkStageOpt("Mastery completed", "Mastery completed", "mastery", Color(0xFF10B981))
)

private val KK_MASTERY_OPT =
    KkStageOpt("Mastery completed", "Mastery completed", "mastery", Color(0xFF10B981))

private fun AtelierPalette.isDarkSurface(): Boolean =
    (bg.red * 0.299f + bg.green * 0.587f + bg.blue * 0.114f) < 0.5f

private fun kkStageOptForTopic(stage: String): KkStageOpt =
    if (stage == "Mastery completed") KK_MASTERY_OPT
    else KK_TOPIC_STAGES.firstOrNull { it.id == stage } ?: KK_TOPIC_STAGES[1]

private fun kkStageOptForChapter(stage: String): KkStageOpt =
    KK_CHAPTER_STAGES.firstOrNull { it.id == stage } ?: KK_CHAPTER_STAGES[1]

private fun kkLetter(index: Int): String =
    if (index < 26) ('A' + index).toString() else (index + 1).toString()

@Composable
private fun KkBadge(opt: KkStageOpt) {
    val c = LocalAtelier.current
    val dark = c.isDarkSurface()
    val (bg, border, fg) = when (opt.key) {
        "backlog" -> if (dark) Triple(Color(0x24EF4444), Color(0x4DEF4444), Color(0xFFFCA5A5))
                     else Triple(Color(0x1EEF4444), Color(0x47EF4444), Color(0xFFB91C1C))
        "lecture", "theory" -> if (dark) Triple(Color(0x1F38BDF8), Color(0x4038BDF8), Color(0xFF7DD3FC))
                               else Triple(Color(0x1A0284C7), Color(0x3D0284C7), Color(0xFF0369A1))
        "notes", "practice" -> if (dark) Triple(Color(0x1FF59E0B), Color(0x40F59E0B), Color(0xFFFCD34D))
                               else Triple(Color(0x1FF59E0B), Color(0x47F59E0B), Color(0xFFB45309))
        "revision", "mastery" -> if (dark) Triple(Color(0x2422C55E), Color(0x4D22C55E), Color(0xFF86EFAC))
                                 else Triple(Color(0x1F22C55E), Color(0x4722C55E), Color(0xFF15803D))
        else -> if (dark) Triple(Color.White.copy(alpha = 0.05f), c.border, c.ink2)
                else Triple(c.surface2, c.border, c.ink2)
    }
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(99.dp))
            .border(1.dp, border, RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        BasicText(
            text = opt.label.uppercase(Locale.ROOT),
            style = TextStyle(
                color = fg,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = Interface,
                letterSpacing = 0.35.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun KkStageDropdown(
    options: List<KkStageOpt>,
    active: KkStageOpt,
    onSelect: (String) -> Unit
) {
    val c = LocalAtelier.current
    val dark = c.isDarkSurface()
    val density = LocalDensity.current
    val gapPx = remember(density) { with(density) { 2.dp.roundToPx() } }
    var expanded by remember { mutableStateOf(false) }
    var buttonHeightPx by remember { mutableIntStateOf(0) }
    val btnBg = if (dark) c.elevated else c.surface2
    val menuBg = if (dark) Color(0xFF1B1F30) else c.elevated

    Box {
        Row(
            modifier = Modifier
                .widthIn(min = 128.dp, max = 160.dp)
                .onGloballyPositioned { buttonHeightPx = it.size.height }
                .clip(RoundedCornerShape(6.dp))
                .background(btnBg)
                .border(1.dp, if (expanded) c.accent else c.borderStrong, RoundedCornerShape(6.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(active.dot)
                )
                Spacer(Modifier.width(5.dp))
                BasicText(
                    text = active.label,
                    style = TextStyle(
                        color = c.ink,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = Interface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(5.dp))
            BasicText(
                text = "▼",
                style = TextStyle(color = c.ink2, fontSize = 8.sp)
            )
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, buttonHeightPx + gapPx),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                Column(
                    modifier = Modifier
                        .width(166.dp)
                        .shadow(12.dp, RoundedCornerShape(8.dp))
                        .background(menuBg, RoundedCornerShape(8.dp))
                        .border(1.dp, c.borderStrong, RoundedCornerShape(8.dp))
                        .padding(3.dp)
                ) {
                    options.forEach { opt ->
                        val isOn = opt.id == active.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isOn) c.accentSoft else Color.Transparent)
                                .clickable {
                                    expanded = false
                                    onSelect(opt.id)
                                }
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(opt.dot)
                            )
                            Spacer(Modifier.width(6.dp))
                            BasicText(
                                text = opt.label,
                                style = TextStyle(
                                    color = if (isOn) c.ink else c.ink2,
                                    fontSize = 11.sp,
                                    fontWeight = if (isOn) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = Interface
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KkInlineSelect(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalAtelier.current
    val dark = c.isDarkSurface()
    val density = LocalDensity.current
    val gapPx = remember(density) { with(density) { 2.dp.roundToPx() } }
    var expanded by remember { mutableStateOf(false) }
    var anchorH by remember { mutableIntStateOf(0) }
    val fieldBg = if (dark) c.elevated else c.surface2
    val menuBg = if (dark) Color(0xFF1B1F30) else c.elevated

    Column(modifier) {
        BasicText(
            label.uppercase(Locale.ROOT),
            style = TextStyle(
                color = c.ink2,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = Interface
            ),
            modifier = Modifier.padding(bottom = 3.dp)
        )
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { anchorH = it.size.height }
                    .clip(RoundedCornerShape(7.dp))
                    .background(fieldBg)
                    .border(1.dp, if (expanded) c.accent else c.borderStrong, RoundedCornerShape(7.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BasicText(
                    value,
                    style = TextStyle(color = c.ink, fontSize = 12.sp, fontFamily = Interface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                BasicText("▼", style = TextStyle(color = c.ink2, fontSize = 8.sp))
            }
            if (expanded) {
                Popup(
                    alignment = Alignment.TopStart,
                    offset = IntOffset(0, anchorH + gapPx),
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    Column(
                        Modifier
                            .width(170.dp)
                            .shadow(12.dp, RoundedCornerShape(8.dp))
                            .background(menuBg, RoundedCornerShape(8.dp))
                            .border(1.dp, c.borderStrong, RoundedCornerShape(8.dp))
                            .padding(3.dp)
                    ) {
                        options.forEach { opt ->
                            val on = opt == value
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (on) c.accentSoft else Color.Transparent)
                                    .clickable { expanded = false; onSelect(opt) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                BasicText(
                                    opt,
                                    style = TextStyle(
                                        color = if (on) c.ink else c.ink2,
                                        fontSize = 12.sp,
                                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                        fontFamily = Interface
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KkChapterModal(
    title: String,
    isNew: Boolean,
    initialSubject: String,
    initialName: String,
    initialClass: Int,
    initialWeight: String,
    initialTopics: List<KkTopicDraft>,
    error: String,
    onDismiss: () -> Unit,
    onCreateTask: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onSave: (subject: String, name: String, classLevel: Int, weightRaw: String, topics: List<KkTopicDraft>) -> Unit
) {
    val c = LocalAtelier.current
    val dark = c.isDarkSurface()
    val fieldBg = if (dark) c.elevated else c.surface2
    var name by remember { mutableStateOf(initialName) }
    var subject by remember { mutableStateOf(initialSubject) }
    var classLevel by remember { mutableIntStateOf(if (initialClass in 11..12) initialClass else 11) }
    var weight by remember { mutableStateOf(initialWeight) }
    var drafts by remember { mutableStateOf(initialTopics) }
    val subjects = remember(initialSubject) {
        (listOf("Physics", "Chemistry", "Maths", "General") +
            if (initialSubject.isNotBlank() && initialSubject !in listOf("Physics", "Chemistry", "Maths", "General"))
                listOf(initialSubject) else emptyList())
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .heightIn(max = 640.dp)
                .shadow(20.dp, RoundedCornerShape(14.dp))
                .background(if (dark) Color(0xFF141724) else c.surface, RoundedCornerShape(14.dp))
                .border(1.dp, c.borderStrong, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BasicText(
                    title,
                    style = TextStyle(color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = Interface)
                )
                BasicText(
                    "×",
                    style = TextStyle(color = c.ink2, fontSize = 20.sp),
                    modifier = Modifier.clickable { onDismiss() }.padding(horizontal = 4.dp)
                )
            }

            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                BasicText(
                    "CHAPTER NAME",
                    style = TextStyle(color = c.ink2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = Interface),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(color = c.ink, fontSize = 12.sp, fontFamily = Interface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(fieldBg, RoundedCornerShape(7.dp))
                        .border(1.dp, c.borderStrong, RoundedCornerShape(7.dp))
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                    decorationBox = { inner ->
                        Box {
                            if (name.isEmpty()) BasicText("e.g. Rotational Motion", style = TextStyle(color = c.muted, fontSize = 12.sp))
                            inner()
                        }
                    }
                )

                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    KkInlineSelect("Bound Subject", subject, subjects, { subject = it }, Modifier.weight(1f))
                    KkInlineSelect(
                        "Class",
                        "Class $classLevel",
                        listOf("Class 11", "Class 12"),
                        { classLevel = if (it == "Class 12") 12 else 11 },
                        Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(9.dp))
                BasicText(
                    "WEIGHTAGE % (OPTIONAL)",
                    style = TextStyle(color = c.ink2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = Interface),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
                BasicTextField(
                    value = weight,
                    onValueChange = { weight = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(color = c.ink, fontSize = 12.sp, fontFamily = Interface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(fieldBg, RoundedCornerShape(7.dp))
                        .border(1.dp, c.borderStrong, RoundedCornerShape(7.dp))
                        .padding(horizontal = 9.dp, vertical = 8.dp),
                    decorationBox = { inner ->
                        Box {
                            if (weight.isEmpty()) BasicText("Optional (0–100)", style = TextStyle(color = c.muted, fontSize = 12.sp))
                            inner()
                        }
                    }
                )

                Spacer(Modifier.height(10.dp))
                BasicText(
                    "TOPICS",
                    style = TextStyle(color = c.ink2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = Interface),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    drafts.forEachIndexed { idx, item ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            BasicText(
                                "${kkLetter(idx)}.",
                                style = TextStyle(color = c.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                modifier = Modifier.width(18.dp)
                            )
                            BasicTextField(
                                value = item.title,
                                onValueChange = { v ->
                                    drafts = drafts.toMutableList().also { it[idx] = item.copy(title = v) }
                                },
                                singleLine = true,
                                textStyle = TextStyle(color = c.ink, fontSize = 12.sp, fontFamily = Interface),
                                modifier = Modifier
                                    .weight(1f)
                                    .background(fieldBg, RoundedCornerShape(7.dp))
                                    .border(1.dp, c.borderStrong, RoundedCornerShape(7.dp))
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                decorationBox = { inner ->
                                    Box {
                                        if (item.title.isEmpty()) BasicText("Topic ${idx + 1}", style = TextStyle(color = c.muted, fontSize = 12.sp))
                                        inner()
                                    }
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x26EF4444))
                                    .border(1.dp, Color(0x4DEF4444), RoundedCornerShape(6.dp))
                                    .clickable {
                                        drafts = drafts.toMutableList().also { it.removeAt(idx) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("✕", style = TextStyle(color = if (dark) Color(0xFFFCA5A5) else Color(0xFFB91C1C), fontSize = 11.sp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(c.accentSoft)
                        .drawBehind {
                            drawRoundRect(
                                color = c.accent.copy(alpha = 0.45f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
                                )
                            )
                        }
                        .clickable { drafts = drafts + KkTopicDraft(null, "") }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "+ Add new topic",
                        style = TextStyle(
                            color = if (dark) Color(0xFFA5B4FC) else c.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = Interface
                        )
                    )
                }

                if (!isNew && onCreateTask != null) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(fieldBg)
                            .border(1.dp, c.border, RoundedCornerShape(7.dp))
                            .clickable { onCreateTask() }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            "+ Create task for this chapter",
                            style = TextStyle(color = c.ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = Interface)
                        )
                    }
                }

                if (error.isNotBlank()) {
                    Spacer(Modifier.height(7.dp))
                    BasicText(error, style = TextStyle(color = c.crimson, fontSize = 10.sp, fontFamily = Interface))
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!isNew && onDelete != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x26EF4444))
                            .border(1.dp, Color(0x4DEF4444), RoundedCornerShape(6.dp))
                            .clickable { onDelete() }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        BasicText(
                            "Delete chapter",
                            style = TextStyle(
                                color = if (dark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = Interface
                            )
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(c.accent)
                        .clickable { onSave(subject, name, classLevel, weight, drafts) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    BasicText(
                        "Save changes",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = Interface
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun KkChapterSearchBox(
    value: String,
    onValueChange: (String) -> Unit
) {
    val c = LocalAtelier.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = c.ink, fontSize = 12.sp, fontFamily = Interface),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 7.dp, bottom = 8.dp)
            .onFocusChanged { focused = it.isFocused }
            .background(c.surface, RoundedCornerShape(9.dp))
            .border(1.dp, if (focused) c.accent else c.border, RoundedCornerShape(9.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    BasicText(
                        "Search chapters or subjects",
                        style = TextStyle(color = c.muted, fontSize = 12.sp, fontFamily = Interface)
                    )
                }
                inner()
            }
        }
    )
}

@Composable
private fun KkChapterCard(
    index: Int,
    row: KkChapterRowState,
    isOpen: Boolean,
    dark: Boolean,
    onToggle: (String) -> Unit,
    onEdit: (SyllabusChapter, Int) -> Unit,
    onTopicStageChange: (String, String) -> Unit,
    onChapterStageChange: (String, String) -> Unit
) {
    val c = LocalAtelier.current
    val item = row.chapter
    val chTopics = row.topics
    val chStageOpt = row.stageOpt
    val mastered = row.masteredCount
    val openBg = if (dark) Color(0xFF141724) else c.elevated
    val cardBg = if (isOpen) openBg else c.surface
    val cardBorder = if (isOpen) c.accent.copy(alpha = 0.45f) else c.border

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(11.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(item.id) }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (dark) Color.White.copy(alpha = 0.05f) else c.surface2),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        (index + 1).toString(),
                        style = TextStyle(color = c.ink2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        "${item.subject.uppercase(Locale.ROOT)} · CLASS ${if (item.classLevel == 0) "—" else item.classLevel}",
                        style = TextStyle(
                            color = if (dark) Color(0xFF818CF8) else c.accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.45.sp
                        ),
                        maxLines = 1
                    )
                    BasicText(
                        item.chapter,
                        style = TextStyle(
                            color = c.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = Interface
                        ),
                        maxLines = if (isOpen) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isOpen) {
                        BasicText(
                            "${chTopics.size} topics · $mastered mastered",
                            style = TextStyle(color = c.muted, fontSize = 10.sp, fontFamily = Interface),
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            if (isOpen) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(c.accentSoft)
                        .border(1.dp, c.accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .clickable { onEdit(item, index + 1) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText(
                        "Edit",
                        style = TextStyle(
                            color = if (dark) Color(0xFFA5B4FC) else c.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KkBadge(chStageOpt)
                    BasicText("›", style = TextStyle(color = c.muted, fontSize = 16.sp))
                }
            }
        }

        if (isOpen) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 6.dp, bottom = 8.dp)
            ) {
                if (chTopics.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val sw = 1.5.dp.toPx()
                                drawLine(
                                    color = c.accent.copy(alpha = 0.35f),
                                    start = Offset(sw / 2f, 0f),
                                    end = Offset(sw / 2f, size.height),
                                    strokeWidth = sw
                                )
                            }
                            .padding(start = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        chTopics.forEachIndexed { tIdx, tp ->
                            val tpOpt = kkStageOptForTopic(StudyTopicStore.stage(tp))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(modifier = Modifier.weight(1f)) {
                                    BasicText(
                                        "${kkLetter(tIdx)}.",
                                        style = TextStyle(
                                            color = c.muted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    BasicText(
                                        tp.title,
                                        style = TextStyle(
                                            color = c.ink,
                                            fontSize = 12.sp,
                                            fontFamily = Interface,
                                            lineHeight = 16.sp
                                        ),
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (tp.id in row.syncedTopicIds) {
                                        Spacer(Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(c.accentSoft, RoundedCornerShape(4.dp))
                                                .border(1.dp, c.accent.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            BasicText(
                                                "TASK",
                                                style = TextStyle(
                                                    color = if (dark) Color(0xFFA5B4FC) else c.accent,
                                                    fontSize = 7.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = Technical
                                                )
                                            )
                                        }
                                    }
                                }
                                KkStageDropdown(
                                    options = KK_TOPIC_STAGES,
                                    active = tpOpt,
                                    onSelect = { stageId -> onTopicStageChange(tp.id, stageId) }
                                )
                            }
                        }
                    }
                } else {
                    BasicText(
                        "No topics yet. Tap Edit to add topics.",
                        style = TextStyle(color = c.muted, fontSize = 11.sp, fontFamily = Interface),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 5.dp)
                        .height(1.dp)
                ) {
                    drawLine(
                        color = c.borderStrong.copy(alpha = 0.65f),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BasicText(
                        "Complete chapter stage",
                        style = TextStyle(
                            color = c.ink2,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = Interface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    KkStageDropdown(
                        options = KK_CHAPTER_STAGES,
                        active = chStageOpt,
                        onSelect = { stageId -> onChapterStageChange(item.id, stageId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterTopicsScreen(activity: MainActivity, onAdd: () -> Unit) {
    val c = LocalAtelier.current
    val dark = c.isDarkSurface()
    var selected by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    var seedReady by remember { mutableStateOf(false) }
    var subjectFilter by remember { mutableStateOf("All") }
    var classFilter by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var aiJsonOpen by remember { mutableStateOf(false) }
    var aiJson by remember { mutableStateOf("") }
    var aiPreviewCount by remember { mutableIntStateOf(-1) }
    var aiPreviewSummary by remember { mutableStateOf("") }
    var modalOpen by remember { mutableStateOf(false) }
    var modalTarget by remember { mutableStateOf<SyllabusChapter?>(null) }
    var modalIndex by remember { mutableIntStateOf(0) }
    var modalError by remember { mutableStateOf("") }
    var deleteChapter by remember { mutableStateOf<SyllabusChapter?>(null) }

    fun createTaskFor(ch: SyllabusChapter, tp: String = "All") {
        activity.getSharedPreferences("vigil_today_quick_add", 0).edit()
            .putString("subject", ch.subject)
            .putString("chapterId", ch.id)
            .putString("topicId", tp)
            .apply()
        onAdd()
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            JeeSyllabusCatalog.ensureSeeded(activity)
            // Warm in-memory caches off the main thread so first composition is instant
            StudyPlanningStore.chapters(activity)
            StudyTopicStore.all(activity)
        }
        seedReady = true
    }

    val refreshRevision = LocalAtelierRevision.current
    val chapters = remember(revision, refreshRevision, seedReady) {
        if (seedReady) StudyPlanningStore.chapters(activity) else emptyList()
    }
    val topics = remember(revision, refreshRevision, seedReady) {
        if (seedReady) StudyTopicStore.all(activity) else emptyList()
    }
    val syncedTopics = remember(revision, refreshRevision, seedReady) {
        if (seedReady) StudyTopicStore.syncedTopicIds(activity) else emptySet()
    }
    val topicsByChapter = remember(topics) { topics.groupBy { it.chapterId } }
    val q = search.trim()
    val visibleRows = remember(chapters, topicsByChapter, syncedTopics, subjectFilter, classFilter, q) {
        chapters.filter { ch ->
            (subjectFilter == "All" || ch.subject == subjectFilter) &&
                (classFilter == "All" || ch.classLevel.toString() == classFilter) &&
                (q.isBlank() ||
                    ch.chapter.contains(q, true) ||
                    ch.subject.contains(q, true) ||
                    topicsByChapter[ch.id].orEmpty().any { it.title.contains(q, true) })
        }
            .sortedWith(compareBy<SyllabusChapter> { it.subject }.thenBy { it.classLevel }.thenBy { it.chapter })
            .map { ch ->
                val chTopics = topicsByChapter[ch.id].orEmpty()
                val stageOpt = kkStageOptForChapter(StudyTopicStore.chapterStage(chTopics))
                val mastered = chTopics.count { tp ->
                    val st = StudyTopicStore.stage(tp)
                    st == "Revision done" || st == "Mastery completed"
                }
                KkChapterRowState(ch, chTopics, stageOpt, mastered, syncedTopics)
            }
    }

    val onToggleChapter = remember {
        { id: String -> selected = if (selected == id) "" else id }
    }
    val onEditChapter = remember {
        { ch: SyllabusChapter, idx: Int ->
            modalTarget = ch
            modalIndex = idx
            modalError = ""
            modalOpen = true
        }
    }
    val onTopicStageChange: (String, String) -> Unit = remember(activity) {
        { topicId: String, stageId: String ->
            StudyTopicStore.setStage(activity, topicId, stageId)
            revision += 1
        }
    }
    val onChapterStageChange: (String, String) -> Unit = remember(activity) {
        { chapterId: String, stageId: String ->
            StudyTopicStore.setChapterStage(activity, chapterId, stageId)
            revision += 1
        }
    }

    SectionTitle("SYLLABUS", "Full Class 11–12 JEE chapter and topic catalog. Progress is stored locally.")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(9.dp))
                .clickable { error = ""; aiJsonOpen = true }
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText("AI progress JSON", style = TextStyle(color = c.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = Interface))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(9.dp))
                .clickable {
                    modalTarget = null
                    modalIndex = 0
                    modalError = ""
                    modalOpen = true
                }
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText("+ Add custom chapter", style = TextStyle(color = c.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = Interface))
        }
    }

    SectionTitle(
        "CHAPTER LIBRARY",
        if (seedReady) "${chapters.size} chapters · ${topics.size} topics" else "Loading the syllabus catalog…"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        listOf("All", "Physics", "Chemistry", "Maths", "General").forEach { value ->
            val on = subjectFilter == value
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (on) c.accent else c.surface)
                    .border(1.dp, if (on) c.accent else c.border, RoundedCornerShape(7.dp))
                    .clickable { subjectFilter = value; selected = "" }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                BasicText(
                    value,
                    style = TextStyle(
                        color = if (on) Color.White else c.ink2,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = Interface
                    )
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(9.dp))
            .border(1.dp, c.border, RoundedCornerShape(9.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        listOf("All" to "Both Classes", "11" to "Class 11", "12" to "Class 12").forEach { (value, label) ->
            val on = classFilter == value
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (on) c.accent else Color.Transparent)
                    .clickable { classFilter = value; selected = "" }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    label,
                    style = TextStyle(
                        color = if (on) Color.White else c.ink2,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = Interface
                    )
                )
            }
        }
    }

    KkChapterSearchBox(value = search, onValueChange = { search = it })

    if (!seedReady) {
        val transition = rememberInfiniteTransition(label = "chapter-loading")
        val rotation by transition.animateFloat(
            0f, 360f,
            infiniteRepeatable(tween(900, easing = LinearEasing)),
            label = "chapter-spinner"
        )
        Row(
            Modifier.fillMaxWidth().padding(28.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(Modifier.size(22.dp).rotate(rotation)) {
                drawArc(c.accent, 0f, 275f, false, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }
            Spacer(Modifier.width(10.dp))
            AText("Loading chapters…", size = 11, color = c.muted)
        }
    } else if (visibleRows.isEmpty()) {
        EmptyCard("No matching chapters", "Change the filters or add a custom chapter.")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            visibleRows.forEachIndexed { index, row ->
                key(row.chapter.id) {
                    KkChapterCard(
                        index = index,
                        row = row,
                        isOpen = selected == row.chapter.id,
                        dark = dark,
                        onToggle = onToggleChapter,
                        onEdit = onEditChapter,
                        onTopicStageChange = onTopicStageChange,
                        onChapterStageChange = onChapterStageChange
                    )
                }
            }
        }
    }

    if (aiJsonOpen) {
        AtelierDialog("Apply AI syllabus update", onDismiss = { aiJsonOpen = false; error = "" }) {
            AText("Paste structured progress JSON from AI Coach. Matching chapters and topics are updated; missing ones are added.", size = 10, color = c.muted)
            AtelierField(aiJson, { aiJson = it; aiPreviewCount = -1; aiPreviewSummary = "" }, "Syllabus progress JSON", singleLine = false)
            AText("Schema: vigil.syllabus-progress.v1 · Values: not_started, done, backlog.", size = 9, color = c.muted)
            if (aiPreviewCount >= 0) {
                AText("Validated preview: $aiPreviewCount chapter/topic updates. Nothing has changed yet.", size = 10, color = c.sage)
                AText(aiPreviewSummary, size = 9, color = c.ink)
            }
            if (error.isNotBlank()) AText(error, size = 9, color = c.crimson)
            AtelierButton(
                if (aiPreviewCount >= 0) "Apply approved update" else "Preview and validate",
                modifier = Modifier.fillMaxWidth(),
                compact = true,
                accent = true,
                onClick = {
                    if (aiPreviewCount < 0) runCatching {
                        val count = StudyTopicStore.previewCoachProgressJson(aiJson)
                        val root = JSONObject(aiJson)
                        val chArr = root.optJSONArray("chapters") ?: org.json.JSONArray()
                        val tpArr = root.optJSONArray("topics") ?: org.json.JSONArray()
                        val lines = mutableListOf<String>()
                        for (i in 0 until chArr.length()) {
                            val row = chArr.getJSONObject(i)
                            lines.add("Chapter · ${row.optString("subject")} · ${row.optString("chapter")} → ${row.optString("status")}")
                        }
                        for (i in 0 until tpArr.length()) {
                            val row = tpArr.getJSONObject(i)
                            val progress = row.optJSONObject("progress") ?: JSONObject()
                            lines.add("Topic · ${row.optString("subject")} · ${row.optString("chapter")} / ${row.optString("topic")} · $progress")
                        }
                        count to lines.take(30).joinToString("\n")
                    }.onSuccess { aiPreviewCount = it.first; aiPreviewSummary = it.second; error = "" }
                        .onFailure { error = it.message ?: "Invalid syllabus JSON." }
                    else runCatching { StudyTopicStore.applyCoachProgressJson(activity, aiJson) }
                        .onSuccess { count ->
                            aiJson = ""; aiPreviewCount = -1; aiPreviewSummary = ""; error = ""
                            aiJsonOpen = false; revision++
                            activity.showNotice("$count syllabus entries updated.")
                        }.onFailure { error = it.message ?: "Could not apply syllabus JSON." }
                }
            )
        }
    }

    if (modalOpen) {
        val target = modalTarget
        val initTopics = if (target == null) listOf(KkTopicDraft(null, ""))
                         else topicsByChapter[target.id].orEmpty().map { KkTopicDraft(it.id, it.title) }
        key(target?.id ?: "new_chapter_modal") {
            KkChapterModal(
                title = if (target == null) "Add Chapter" else "Edit Chapter $modalIndex",
                isNew = target == null,
                initialSubject = target?.subject ?: if (subjectFilter in listOf("Physics", "Chemistry", "Maths", "General")) subjectFilter else "Physics",
                initialName = target?.chapter.orEmpty(),
                initialClass = target?.classLevel ?: if (classFilter == "12") 12 else 11,
                initialWeight = target?.weightage?.toString().orEmpty(),
                initialTopics = initTopics,
                error = modalError,
                onDismiss = { modalOpen = false; modalError = "" },
                onCreateTask = if (target != null) ({ modalOpen = false; createTaskFor(target) }) else null,
                onDelete = if (target != null) ({ modalOpen = false; deleteChapter = target }) else null,
                onSave = { subj, rawName, cls, weightRaw, drafts ->
                    val cleanSubj = subj.trim()
                    val cleanName = rawName.trim()
                    val parsedWeight = if (weightRaw.isBlank()) null else weightRaw.toDoubleOrNull()
                    val cleanTopics = drafts.map { it.copy(title = it.title.trim()) }.filter { it.title.isNotBlank() }
                    val hasDupTopic = cleanTopics.map { it.title.lowercase(Locale.ROOT) }.let { it.size != it.toSet().size }
                    when {
                        cleanName.isBlank() || cleanSubj.isBlank() -> modalError = "Enter a chapter name and subject."
                        weightRaw.isNotBlank() && (parsedWeight == null || parsedWeight !in 0.0..100.0) ->
                            modalError = "Weightage must be between 0 and 100."
                        hasDupTopic -> modalError = "Duplicate topic names in the same chapter."
                        target == null && chapters.any { it.subject.equals(cleanSubj, true) && it.chapter.equals(cleanName, true) } ->
                            modalError = "A chapter with this name already exists in $cleanSubj."
                        else -> runCatching {
                            if (target == null) {
                                StudyPlanningStore.saveChapter(activity, cleanSubj, cleanName, parsedWeight, cls)
                                val created = StudyPlanningStore.chapters(activity)
                                    .first { it.subject.equals(cleanSubj, true) && it.chapter.equals(cleanName, true) }
                                if (cleanTopics.isNotEmpty()) {
                                    val existingAll = StudyTopicStore.all(activity)
                                    val added = cleanTopics.map {
                                        StudyTopic(
                                            id = UUID.randomUUID().toString(),
                                            chapterId = created.id,
                                            subject = created.subject,
                                            chapter = created.chapter,
                                            title = it.title.take(120),
                                            status = "Not started",
                                            note = "",
                                            lectureDone = false
                                        )
                                    }
                                    StudyTopicStore.replaceAll(activity, existingAll + added)
                                }
                                selected = created.id
                            } else {
                                StudyPlanningStore.updateChapter(activity, target.id, cleanSubj, cleanName, parsedWeight, cls)
                                val allTopics = StudyTopicStore.all(activity)
                                val others = allTopics.filterNot { it.chapterId == target.id }
                                val existingById = allTopics.filter { it.chapterId == target.id }.associateBy { it.id }
                                val updatedList = cleanTopics.map { draft ->
                                    val old = draft.existingId?.let { existingById[it] }
                                    if (old != null) {
                                        old.copy(subject = cleanSubj, chapter = cleanName, title = draft.title.take(120))
                                    } else {
                                        StudyTopic(
                                            id = UUID.randomUUID().toString(),
                                            chapterId = target.id,
                                            subject = cleanSubj,
                                            chapter = cleanName,
                                            title = draft.title.take(120),
                                            status = "Not started",
                                            note = "",
                                            lectureDone = false
                                        )
                                    }
                                }
                                StudyTopicStore.replaceAll(activity, others + updatedList)
                                val allMastered = updatedList.isNotEmpty() && updatedList.all {
                                    it.masteryStatus == "done" || it.status == "Mastered"
                                }
                                val currentStatus = StudyPlanningStore.chapters(activity)
                                    .firstOrNull { it.id == target.id }?.status
                                if (allMastered) StudyPlanningStore.setChapterStatus(activity, target.id, "Mastered")
                                else if (currentStatus == "Mastered") StudyPlanningStore.setChapterStatus(activity, target.id, "Learning")
                            }
                        }.onSuccess {
                            modalOpen = false
                            modalError = ""
                            revision++
                        }.onFailure {
                            modalError = it.message ?: "Could not save chapter."
                        }
                    }
                }
            )
        }
    }

    deleteChapter?.let { item ->
        ConfirmDialog(
            "Delete chapter?",
            "Remove ${item.chapter} and all its topics from ${item.subject}. Existing tasks keep their saved chapter text.",
            "Delete",
            onDismiss = { deleteChapter = null },
            onConfirm = {
                StudyTopicStore.removeChapter(activity, item.id)
                StudyPlanningStore.removeChapter(activity, item.id)
                if (selected == item.id) selected = ""
                deleteChapter = null
                revision++
            }
        )
    }

    Spacer(Modifier.height(8.dp))
}


@Composable
private fun PlannerTasksPanel(
    activity: MainActivity,
    onAdd: () -> Unit,
    onAddTest: () -> Unit,
    onImport: () -> Unit,
    onMarks: (StudyTask) -> Unit,
    onDelete: (StudyTask) -> Unit,
    onEdit: (StudyTask) -> Unit
) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    val tasks = PlannerStore.all(activity)
    val today = StudyPlanningStore.today(activity)
    var exportChoice by remember { mutableStateOf(false) }
    var horizon by remember { mutableStateOf("Today") }
    var pendingStartTask by remember { mutableStateOf<StudyTask?>(null) }
    val visibleTasks = when (horizon) {
        "Past" -> tasks.filter { it.plannedDate.isNotBlank() && it.plannedDate < today }
        "Future" -> tasks.filter { it.plannedDate.isNotBlank() && it.plannedDate > today }
        else -> tasks.filter { it.plannedDate.isBlank() || it.plannedDate == today }
    }
    val pending = tasks.count { it.status != "completed" }
    val completed = tasks.count { it.status == "completed" }
    val total = tasks.size.coerceAtLeast(1)
    val completedFraction = completed.toFloat() / total
    val remainingMinutes = tasks.filter { it.status != "completed" }.sumOf { it.plannedMinutes }

    AtelierCard {
        AtelierStamp("Your study plan", "accent")
        AText("Make progress visible.", size = 24, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        AText("A local backlog for lectures, notes, practice, revision and tests.", size = 11, color = c.muted)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            MetricCard("Pending", pending.toString(), "To work on", c.ochre, Modifier.weight(1f))
            MetricCard("Completed", completed.toString(), "Marked by you", c.sage, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(c.surface2)) {
            if (completed > 0) Box(Modifier.weight(completedFraction.coerceAtLeast(.01f)).fillMaxHeight().background(c.sage))
            if (pending > 0) Box(Modifier.weight((1f - completedFraction).coerceAtLeast(.01f)).fillMaxHeight().background(c.ochre))
        }
        Spacer(Modifier.height(6.dp))
        AText("$remainingMinutes planned minutes remaining", size = 10, color = c.muted, family = Technical)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AtelierButton("＋  Create a task", modifier = Modifier.weight(1f), accent = true, onClick = onAdd)
            AtelierButton("＋  Test task", modifier = Modifier.weight(1f), compact = true, onClick = onAddTest)
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth()) {
            AtelierButton("Import JSON", modifier = Modifier.weight(1f), onClick = onImport)
            Spacer(Modifier.width(8.dp))
            AtelierButton("Copy / export", modifier = Modifier.weight(1f), onClick = { exportChoice = true })
        }
    }

    SectionTitle("TASK HORIZON", "Past work is preserved; move unfinished items forward instead of deleting history.")
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("Past", "Today", "Future").forEach { tab ->
            AtelierButton(tab, modifier = Modifier.weight(1f), compact = true,
                accent = horizon == tab, onClick = { horizon = tab })
        }
    }
    SectionTitle(when (horizon) { "Past" -> "PAST TASKS"; "Future" -> "UPCOMING TASKS"; else -> "TODAY'S TASKS" },
        "${visibleTasks.size} tasks in this date range")
    if (visibleTasks.isEmpty()) {
        EmptyCard("Your planner is ready", "Start with one concrete task. Organise it by subject, chapter and activity.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AtelierButton("Add task", modifier = Modifier.weight(1f), accent = true, onClick = onAdd)
            AtelierButton("Create test", modifier = Modifier.weight(1f), compact = true, onClick = onAddTest)
        }
    } else {
        val labels = mapOf(
            "lecture" to "Lectures", "notes" to "Notes", "question_practice" to "Question practice",
            "short_notes" to "Short notes", "revision" to "Revision", "test" to "Tests",
            "analysis" to "Test analysis", "assignment" to "Assignments", "other" to "Other"
        )
        visibleTasks.groupBy { it.category }.forEach { (category, grouped) ->
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AText(
                    (labels[category] ?: category.replace('_', ' ')).uppercase(Locale.ROOT),
                    size = 10, color = c.muted, weight = FontWeight.Bold, family = Technical, tracking = .8f
                )
                Box(
                    Modifier
                        .background(c.surface, RoundedCornerShape(99.dp))
                        .border(1.dp, c.border, RoundedCornerShape(99.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    AText("${grouped.size} task${if (grouped.size == 1) "" else "s"}", size = 9, color = c.muted, weight = FontWeight.SemiBold)
                }
            }
            grouped.forEach { task ->
                TaskCard(
                    activity = activity,
                    task = task,
                    onStatus = {
                        when (horizon) {
                            "Past" -> activity.showNotice("Past task history is read-only.")
                            "Future" -> activity.showNotice("Move this task to Today first to start or mark it done.")
                            else -> {
                                val next = when (task.status) { "pending" -> "in_progress"; "in_progress" -> "completed"; else -> "pending" }
                                if (next == "in_progress") {
                                    val activeTask = PlannerStore.all(activity).firstOrNull { it.status == "in_progress" && it.id != task.id }
                                    if (activeTask != null) pendingStartTask = task
                                    else {
                                        FocusTimerStore.bindTask(activity, task.id)
                                        activity.updateTask(task.copy(status = "in_progress", completedAt = null))
                                    }
                                } else {
                                    if (next == "completed" && FocusTimerStore.snapshot(activity).let { it.active && it.boundTaskId == task.id }) {
                                        FocusTimerStore.finish(activity, "finish")
                                        activity.refreshUi()
                                    } else {
                                        activity.updateTask(task.copy(
                                            status = next,
                                            completedAt = if (next == "completed") System.currentTimeMillis() else null
                                        ))
                                    }
                                    if (next == "pending" && FocusTimerStore.snapshot(activity).boundTaskId == task.id) {
                                        FocusTimerStore.bindTask(activity, null)
                                    }
                                }
                            }
                        }
                    },
                    onMarks = { if (horizon == "Past") activity.showNotice("Past tasks are read-only.") else onMarks(task) },
                    onDelete = { if (horizon == "Past") activity.showNotice("Past tasks cannot be deleted.") else onDelete(task) },
                    onEdit = { if (horizon == "Past") activity.showNotice("Past tasks cannot be edited.") else onEdit(task) },
                    showEdit = horizon != "Past",
                    readOnly = horizon == "Past",
                    horizon = horizon,
                    onMoveToToday = if (horizon == "Future" && task.status != "completed") ({
                        activity.updateTask(task.copy(plannedDate = today))
                        activity.showNotice("Task moved to Today.")
                    }) else null
                )
            }
        }
    }
    BacklogHub(activity)

    pendingStartTask?.let { requested ->
        val current=PlannerStore.all(activity).firstOrNull{it.status=="in_progress"&&it.id!=requested.id}
        if(current!=null) AtelierDialog("A task is already started",onDismiss={pendingStartTask=null}) {
            AText("${current.title} is still marked in progress. Finish it or stop it before starting another task.",size=11,color=c.ink2)
            AtelierButton("Finish it",modifier=Modifier.fillMaxWidth(),compact=true,accent=true,onClick={
                val timer=FocusTimerStore.snapshot(activity)
                if(timer.active&&timer.boundTaskId==current.id)FocusTimerStore.finish(activity,"finish")
                else activity.updateTask(current.copy(status="completed",completedAt=System.currentTimeMillis()))
                FocusTimerStore.bindTask(activity,null)
                FocusTimerStore.bindTask(activity,requested.id)
                activity.updateTask(requested.copy(status="in_progress",completedAt=null))
                pendingStartTask=null
            })
            AtelierButton("Stop that",modifier=Modifier.fillMaxWidth(),compact=true,onClick={
                val timer=FocusTimerStore.snapshot(activity)
                if(timer.active&&timer.boundTaskId==current.id)FocusTimerStore.stop(activity)
                activity.updateTask(current.copy(status="pending",completedAt=null))
                FocusTimerStore.bindTask(activity,requested.id)
                activity.updateTask(requested.copy(status="in_progress",completedAt=null))
                pendingStartTask=null
            })
        } else AtelierDialog("Start task",onDismiss={pendingStartTask=null}) {
            AText("No other task is currently marked in progress. Start this task now?",size=11,color=c.muted)
            AtelierButton("Start task",modifier=Modifier.fillMaxWidth(),compact=true,accent=true,onClick={
                FocusTimerStore.bindTask(activity,requested.id)
                activity.updateTask(requested.copy(status="in_progress",completedAt=null))
                pendingStartTask=null
            })
        }
    }
    if (exportChoice) AtelierDialog("Planner data", onDismiss = { exportChoice = false }) {
        AText("Choose what to do with your planner backup.", size = 11, color = c.muted)
        Spacer(Modifier.height(8.dp))
        AtelierButton("Copy JSON", modifier = Modifier.fillMaxWidth(), compact = true, onClick = {
            activity.copyText("Vigil planner JSON", PlannerStore.exportJson(activity))
            exportChoice = false
        })
        AtelierButton("Export / share JSON", modifier = Modifier.fillMaxWidth(), compact = true, onClick = {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "Vigil planner backup")
                putExtra(Intent.EXTRA_TEXT, PlannerStore.exportJson(activity))
            }
            activity.startActivity(Intent.createChooser(send, "Export planner backup"))
            exportChoice = false
        })
    }

    SectionTitle("PLANNER DATA")
    AtelierCard(compact = true) {
        AText("Version 1 JSON contract", size = 14, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Imports are validated before they are added. Completion and test marks remain user-controlled.", size = 11, color = c.muted)
        Spacer(Modifier.height(8.dp))
        AText("{ version: 1, tasks: [ title, category, plannedDate, plannedMinutes, priority, status ] }", size = 10, color = c.ink2, family = Technical)
    }
}


@Composable
private fun CoachingScheduleCard(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var days by remember { mutableStateOf(StudyScheduleSettings.coachingDays(activity).sorted().joinToString(",")) }
    var start by remember { mutableStateOf(RestSlot.format(StudyScheduleSettings.coachingStart(activity))) }
    var end by remember { mutableStateOf(RestSlot.format(StudyScheduleSettings.coachingEnd(activity))) }
    var error by remember { mutableStateOf("") }
    fun minute(value: String): Int? {
        val parts = value.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
    }
    AtelierCard {
        AtelierStamp("Coaching timetable", "ochre")
        AText("Set your coaching hours", size = 20, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Days use 1–7 (Monday–Sunday), separated by commas. When Coaching → Plan is ON in Planner, these sessions appear as fixed blocks in the adaptive timetable and study tasks will not overlap them.", size = 10, color = c.muted)
        Spacer(Modifier.height(10.dp))
        AtelierField(days, { days = it.filter { ch -> ch.isDigit() || ch == ',' }.take(20) }, "Days e.g. 1,3,5", Modifier.fillMaxWidth())
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AtelierTimeField(start, { start = it }, "Start HH:mm", Modifier.weight(1f))
            AtelierTimeField(end, { end = it }, "End HH:mm", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        AtelierButton("Save coaching hours", accent = true, onClick = {
            val selectedDays = days.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
            val a = minute(start); val b = minute(end)
            if (selectedDays.isEmpty() || selectedDays.any { it !in 1..7 }) error = "Enter coaching days from 1 to 7."
            else if (a == null || b == null || a >= b) error = "Enter a valid HH:mm start and later end time."
            else runCatching { StudyScheduleSettings.setCoachingSchedule(activity, selectedDays, a, b) }
                .onSuccess { error = ""; activity.refreshUi(); activity.showNotice("Coaching hours saved.") }
                .onFailure { error = it.message ?: "Could not save coaching hours." }
        })
        if (StudyScheduleSettings.hasCoachingSchedule(activity)) {
            AText("Saved · ${StudyScheduleSettings.coachingDays(activity).sorted().joinToString(", ")} · ${RestSlot.format(StudyScheduleSettings.coachingStart(activity))}–${RestSlot.format(StudyScheduleSettings.coachingEnd(activity))}", size = 10, color = c.sage, family = Technical)
        } else {
            AText("No coaching hours saved yet.", size = 10, color = c.muted)
        }
        if (error.isNotBlank()) AText(error, size = 10, color = c.crimson)
    }
}

@Composable
private fun ScheduleProtectionCard(activity: MainActivity) {
    val c = LocalAtelier.current
    var sleepStart by remember { mutableStateOf(RestSlot.format(StudyScheduleSettings.sleepStart(activity))) }
    var sleepEnd by remember { mutableStateOf(RestSlot.format(StudyScheduleSettings.sleepEnd(activity))) }
    var restStart by remember { mutableStateOf("13:00") }
    var restEnd by remember { mutableStateOf("13:30") }
    var coachingPlan by remember { mutableStateOf(StudyScheduleSettings.coachingPlanEnabled(activity)) }
    var error by remember { mutableStateOf("") }
    val rests = StudyScheduleSettings.restSlots(activity)
    fun minute(value: String): Int? {
        val p = value.trim().split(":")
        if (p.size != 2) return null
        val h = p[0].toIntOrNull() ?: return null
        val m = p[1].toIntOrNull() ?: return null
        return if (h in 0..23 && m in 0..59) h * 60 + m else null
    }
    AtelierCard {
        AtelierStamp("Protected time", "ochre")
        AText("Sleep & recovery", size = 21, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("AI planning avoids these windows. Sleep may cross midnight; rest slots are separate intervals.", size = 11, color = c.muted)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AtelierTimeField(sleepStart, { sleepStart = it }, "Sleep starts", Modifier.weight(1f))
            AtelierTimeField(sleepEnd, { sleepEnd = it }, "Sleep ends", Modifier.weight(1f))
        }
        AtelierButton("Save sleep window", accent = true, onClick = {
            val a = minute(sleepStart); val b = minute(sleepEnd)
            if (a == null || b == null || a == b) error = "Use two different HH:mm times."
            else runCatching { StudyScheduleSettings.setSleep(activity, a, b) }
                .onSuccess { error = ""; activity.refreshUi() }
                .onFailure { error = it.message ?: "Could not save." }
        })
        Spacer(Modifier.height(8.dp))
        AText("REST SLOTS · ${rests.size}/12", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
        rests.forEach { slot ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                AText(slot.label(), modifier = Modifier.weight(1f), size = 12, color = c.ink, family = Technical)
                AtelierButton("Remove", compact = true, onClick = { StudyScheduleSettings.removeRestSlot(activity, slot.id); activity.refreshUi() })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AtelierTimeField(restStart, { restStart = it }, "Rest start", Modifier.weight(1f))
            AtelierTimeField(restEnd, { restEnd = it }, "Rest end", Modifier.weight(1f))
        }
        AtelierButton("＋ Add rest slot", onClick = {
            val a = minute(restStart); val b = minute(restEnd)
            if (a == null || b == null) error = "Use HH:mm for both times."
            else runCatching { StudyScheduleSettings.addRestSlot(activity, a, b) }
                .onSuccess { error = ""; activity.refreshUi() }
                .onFailure { error = it.message ?: "Could not add slot." }
        })
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AText("Coaching → Plan", size = 13, color = c.ink, weight = FontWeight.SemiBold)
                AText("Include your saved coaching sessions as fixed blocks in adaptive timetable drafts.", size = 10, color = c.muted)
            }
            AtelierButton(if (coachingPlan) "ON" else "OFF", compact = true, onClick = {
                coachingPlan = !coachingPlan
                StudyScheduleSettings.setCoachingPlanEnabled(activity, coachingPlan)
                activity.refreshUi()
            })
        }
        if (error.isNotBlank()) AText(error, size = 10, color = c.crimson)
        AText("This setting applies to coaching only; other AI modules still respect sleep and rest.", size = 9, color = c.muted)
    }
}

@Immutable
private data class TaskBadgeSpec(
    val bg: Color,
    val border: Color,
    val fg: Color,
    val text: String,
    val showDot: Boolean
)

@Immutable
private data class TaskPrimaryActionSpec(
    val bg: Color,
    val border: Color,
    val fg: Color,
    val text: String
)

@Composable
private fun TaskCard(
    activity: MainActivity,
    task: StudyTask,
    onStatus: () -> Unit,
    onMarks: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit = {},
    showEdit: Boolean = false,
    readOnly: Boolean = false,
    horizon: String = "Today",
    onMoveToToday: (() -> Unit)? = null
) {
    val c = LocalAtelier.current
    val dark = c.isDarkSurface()
    val today = StudyPlanningStore.today(activity)
    val isFuture = horizon == "Future" || (horizon != "Past" && task.plannedDate.isNotBlank() && task.plannedDate > today)
    val isDone = task.status == "completed"
    val isLive = task.status == "in_progress"
    val yellowDot = if (dark) Color(0xFFFACC15) else Color(0xFFEAB308)
    val yellowBg = if (dark) Color(0x28FACC15) else Color(0x22EAB308)
    val rev = LocalAtelierRevision.current
    val topicName = remember(task.topicId, rev) {
        if (task.topicId.isNullOrBlank()) "" else StudyTopicStore.all(activity).firstOrNull { it.id == task.topicId }?.title.orEmpty()
    }
    var boundEditor by remember(task.id) { mutableStateOf(false) }
    var selectedSessions by remember(task.id) { mutableStateOf(setOf<String>()) }
    val linkedSessions = remember(task.id, rev) { FocusTimerStore.sessionsForTask(activity, task.id) }
    val allSessions = remember(boundEditor, rev) {
        if (boundEditor) FocusTimerStore.recentSessions(activity, 100).filter { it.endedReason == "record" || it.endedReason == "finish" }
        else emptyList()
    }

    val railColor = when {
        isDone -> c.sage
        isLive -> yellowDot
        task.priority == 3 -> c.crimson
        task.priority == 2 -> c.ochre
        else -> c.muted
    }
    val cardBg = if (isLive) (if (dark) Color(0xFF141724) else c.elevated) else c.surface
    val cardBorder = when {
        isLive -> yellowDot.copy(alpha = 0.55f)
        isDone -> c.sage.copy(alpha = 0.35f)
        else -> c.border
    }

    val typeLabel = when (task.taskType.ifBlank { task.category }) {
        "lecture" -> "Lecture"
        "notes", "short_notes" -> "Notes"
        "practice", "question_practice" -> "Practice"
        "revision" -> "Revision"
        "chapter_mastery" -> "Mastery"
        "test", "analysis" -> "Test"
        else -> "General"
    }
    val crumbRest = listOf(task.chapter.takeIf { !it.equals("General", true) }, topicName)
        .filterNotNull().filter { it.isNotBlank() }.joinToString(" › ")
    val nowMs = System.currentTimeMillis()
    val resultDue = (task.category == "test" || task.taskType == "test") &&
        task.testResultAt != null && nowMs >= task.testResultAt && task.testScore == null

    val badgeSpec = when {
        isLive -> TaskBadgeSpec(yellowBg, yellowDot.copy(alpha = 0.45f), yellowDot, "IN PROGRESS", true)
        isDone -> TaskBadgeSpec(c.sageSoft, c.sage.copy(alpha = 0.35f), c.sage, "DONE", true)
        task.priority == 3 -> TaskBadgeSpec(c.crimsonSoft, c.crimson.copy(alpha = 0.35f), c.crimson, "HIGH", false)
        task.priority == 2 -> TaskBadgeSpec(c.ochreSoft, c.ochre.copy(alpha = 0.35f), c.ochre, "MED", false)
        else -> TaskBadgeSpec(c.surface2, c.border, c.ink2, "LOW", false)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
            .drawBehind {
                drawRect(
                    color = railColor,
                    topLeft = Offset.Zero,
                    size = Size(3.dp.toPx(), size.height)
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 13.dp, end = 10.dp, top = 9.dp, bottom = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> c.sage
                                isLive -> yellowBg
                                else -> Color.Transparent
                            }
                        )
                        .border(
                            width = 1.8.dp,
                            color = when {
                                isDone -> c.sage
                                isLive -> yellowDot
                                isFuture || readOnly -> c.border
                                else -> c.borderStrong
                            },
                            shape = CircleShape
                        )
                        .clickable(enabled = !readOnly) { onStatus() },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isDone -> BasicText("✓", style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        isLive -> Box(Modifier.size(8.dp).clip(CircleShape).background(yellowDot))
                    }
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = (task.subject.ifBlank { "General" }).uppercase(Locale.ROOT) +
                            if (crumbRest.isNotBlank()) " · $crumbRest" else "",
                        style = TextStyle(
                            color = if (dark) Color(0xFF818CF8) else c.accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.35.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(1.dp))
                    BasicText(
                        text = task.title,
                        style = TextStyle(
                            color = if (isDone) c.muted else c.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = Interface,
                            lineHeight = 17.sp,
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        )
                    )
                }
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .background(badgeSpec.bg, RoundedCornerShape(99.dp))
                        .border(1.dp, badgeSpec.border, RoundedCornerShape(99.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (badgeSpec.showDot) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(badgeSpec.fg))
                        Spacer(Modifier.width(4.dp))
                    }
                    BasicText(
                        text = badgeSpec.text,
                        style = TextStyle(
                            color = badgeSpec.fg,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = Technical,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val timeStr = (task.plannedStartMinute?.let { RestSlot.format(it) + " · " } ?: "") + "${task.plannedMinutes}m"
                Box(
                    Modifier
                        .background(c.surface2, RoundedCornerShape(6.dp))
                        .border(1.dp, c.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    BasicText("⏱ $timeStr", style = TextStyle(color = c.ink2, fontSize = 10.sp, fontFamily = Technical, fontWeight = FontWeight.SemiBold))
                }
                Box(
                    Modifier
                        .background(c.surface2, RoundedCornerShape(6.dp))
                        .border(1.dp, c.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    BasicText(typeLabel, style = TextStyle(color = c.ink2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold))
                }
                if (horizon != "Today" && task.plannedDate.isNotBlank()) {
                    Box(
                        Modifier
                            .background(c.surface2, RoundedCornerShape(6.dp))
                            .border(1.dp, c.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        BasicText(task.plannedDate, style = TextStyle(color = c.muted, fontSize = 10.sp, fontFamily = Technical))
                    }
                }
                if (task.plannedDate == today) {
                    val sessSec = linkedSessions.sumOf { it.rawStudySeconds }
                    val hasSess = linkedSessions.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (hasSess) c.accentSoft else Color.Transparent)
                            .border(1.dp, if (hasSess) c.accent.copy(alpha = 0.4f) else c.borderStrong, RoundedCornerShape(6.dp))
                            .clickable(enabled = !readOnly) {
                                selectedSessions = linkedSessions.map { it.id }.toSet()
                                boundEditor = true
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        BasicText(
                            text = if (hasSess) "⚡ ${linkedSessions.size} session${if (linkedSessions.size > 1) "s" else ""} · ${formatDuration(sessSec * 1000L)}" else "+ Link session",
                            style = TextStyle(
                                color = if (hasSess) (if (dark) Color(0xFFA5B4FC) else c.accent) else c.muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
                if (resultDue) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(c.ochreSoft)
                            .border(1.dp, c.ochre.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .clickable(enabled = !readOnly) { onMarks() }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        BasicText("🔔 Result out · Enter marks", style = TextStyle(color = c.ochre, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                    }
                } else if (task.testResultAt != null && (task.category == "test" || task.taskType == "test")) {
                    val rFmt = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(task.testResultAt))
                    Box(
                        Modifier
                            .background(c.surface2, RoundedCornerShape(6.dp))
                            .border(1.dp, c.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        BasicText("🔔 Result $rFmt", style = TextStyle(color = c.muted, fontSize = 10.sp, fontFamily = Technical))
                    }
                }
                if (readOnly) {
                    Box(
                        Modifier
                            .border(1.dp, c.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        BasicText("READ-ONLY", style = TextStyle(color = c.muted, fontSize = 9.sp, fontFamily = Technical, fontWeight = FontWeight.Bold))
                    }
                }
            }

            if ((task.category == "test" || task.taskType == "test") && task.testScore != null && task.testMaximum != null) {
                val pct = if (task.testMaximum > 0) task.testScore / task.testMaximum * 100.0 else 0.0
                val hasQ = task.correctAnswers != null && task.incorrectAnswers != null && task.skippedQuestions != null
                val attempted = if (hasQ) task.correctAnswers!! + task.incorrectAnswers!! else 0
                val acc = if (hasQ && attempted > 0) task.correctAnswers!! * 100.0 / attempted else 0.0
                val totalQ = if (hasQ) task.correctAnswers!! + task.incorrectAnswers!! + task.skippedQuestions!! else 0
                val pace = if (hasQ && task.testDurationMinutes != null && totalQ > 0)
                    "${(task.testDurationMinutes * 60.0 / totalQ).roundToInt()}s/q" else "—"
                Spacer(Modifier.height(7.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 30.dp)
                        .background(c.surface2, RoundedCornerShape(8.dp))
                        .border(1.dp, c.border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(Modifier.weight(1f)) {
                            BasicText("SCORE", style = TextStyle(color = c.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = Technical))
                            BasicText("${task.testScore}/${task.testMaximum}", style = TextStyle(color = c.sage, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = Technical))
                            BasicText("${"%.1f".format(Locale.getDefault(), pct)}%", style = TextStyle(color = c.muted, fontSize = 9.sp))
                        }
                        Column(Modifier.weight(1f)) {
                            BasicText("ACCURACY", style = TextStyle(color = c.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = Technical))
                            BasicText(if (hasQ) "${"%.1f".format(Locale.getDefault(), acc)}%" else "—", style = TextStyle(color = c.ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = Technical))
                            BasicText(if (hasQ) "${task.correctAnswers}✓ ${task.incorrectAnswers}✕ ${task.skippedQuestions}–" else "No counts", style = TextStyle(color = c.muted, fontSize = 9.sp))
                        }
                        Column(Modifier.weight(1f)) {
                            BasicText("PACE", style = TextStyle(color = c.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = Technical))
                            BasicText(pace, style = TextStyle(color = c.ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = Technical))
                            BasicText(task.testDurationMinutes?.let { "${it}m" } ?: "Dur —", style = TextStyle(color = c.muted, fontSize = 9.sp))
                        }
                    }
                    if (task.subjectResults.isNotEmpty()) {
                        Spacer(Modifier.height(5.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                        Spacer(Modifier.height(4.dp))
                        task.subjectResults.forEach { sr ->
                            val sPct = if (sr.maximum > 0) sr.score / sr.maximum * 100.0 else 0.0
                            val qSummary = if (sr.correct != null && sr.incorrect != null && sr.skipped != null)
                                " · ${sr.correct}✓ ${sr.incorrect}✕ ${sr.skipped}–" else ""
                            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                BasicText(sr.subject, style = TextStyle(color = c.ink2, fontSize = 9.sp, fontWeight = FontWeight.SemiBold))
                                BasicText(
                                    "${sr.score}/${sr.maximum} (${"%.0f".format(Locale.getDefault(), sPct)}%)$qSummary",
                                    style = TextStyle(color = c.sage, fontSize = 9.sp, fontFamily = Technical, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                    if (task.testNotes.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        BasicText(task.testNotes, style = TextStyle(color = c.ink2, fontSize = 9.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (task.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 30.dp)
                        .drawBehind {
                            drawLine(c.borderStrong, Offset(0f, 0f), Offset(0f, size.height), 1.5.dp.toPx())
                        }
                        .padding(start = 7.dp)
                ) {
                    BasicText(task.notes, style = TextStyle(color = c.ink2, fontSize = 11.sp, lineHeight = 15.sp))
                }
            }
        }

        if (!readOnly) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (dark) Color.White.copy(alpha = 0.015f) else c.elevated.copy(alpha = 0.55f))
                    .padding(start = 13.dp, end = 10.dp, top = 6.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isFuture) {
                        if (onMoveToToday != null && !isDone) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(c.accentSoft)
                                    .border(1.dp, c.accent.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                                    .clickable { onMoveToToday() }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                BasicText(
                                    "→ Move to Today",
                                    style = TextStyle(color = if (dark) Color(0xFFA5B4FC) else c.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        } else {
                            BasicText("Move to Today to start", style = TextStyle(color = c.muted, fontSize = 10.sp))
                        }
                    } else {
                        val primarySpec = when {
                            isLive -> TaskPrimaryActionSpec(c.sageSoft, c.sage.copy(alpha = 0.4f), c.sage, "✓ Mark done")
                            isDone -> TaskPrimaryActionSpec(Color.Transparent, c.borderStrong, c.ink2, "↺ Reopen")
                            else -> TaskPrimaryActionSpec(c.accentSoft, c.accent.copy(alpha = 0.4f), if (dark) Color(0xFFA5B4FC) else c.accent, "Start")
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(primarySpec.bg)
                                .border(1.dp, primarySpec.border, RoundedCornerShape(7.dp))
                                .clickable { onStatus() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            BasicText(primarySpec.text, style = TextStyle(color = primarySpec.fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (task.category == "test" || task.taskType == "test") {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(c.ochreSoft)
                                .border(1.dp, c.ochre.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                                .clickable { onMarks() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            BasicText("Marks", style = TextStyle(color = c.ochre, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                        }
                    }
                    if (showEdit) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .border(1.dp, c.borderStrong, RoundedCornerShape(7.dp))
                                .clickable { onEdit() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            BasicText("Edit", style = TextStyle(color = c.ink2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(c.crimsonSoft)
                            .border(1.dp, c.crimson.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                            .clickable { onDelete() }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        BasicText("×", style = TextStyle(color = c.crimson, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    if (boundEditor) AtelierDialog("Bound sessions", onDismiss = { boundEditor = false }) {
        AText("Link or unlink recorded sessions. Linking a session does not complete this task.", size = 10, color = c.muted)
        if (allSessions.isEmpty()) AText("No recorded sessions yet.", size = 10, color = c.muted, modifier = Modifier.padding(vertical = 8.dp))
        allSessions.forEach { session ->
            Row(
                Modifier.fillMaxWidth().clickable {
                    selectedSessions = if (session.id in selectedSessions) selectedSessions - session.id else selectedSessions + session.id
                }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(20.dp)
                        .border(1.dp, if (session.id in selectedSessions) c.accent else c.borderStrong, RoundedCornerShape(5.dp))
                        .background(if (session.id in selectedSessions) c.accentSoft else Color.Transparent, RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (session.id in selectedSessions) AText("✓", size = 12, color = c.accent, weight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    AText(session.displayName, size = 10, color = c.ink, weight = FontWeight.SemiBold)
                    AText(
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(session.endedAt)) +
                            " · " + formatDuration(session.rawStudySeconds * 1000L),
                        size = 8, color = c.muted
                    )
                }
            }
        }
        AtelierButton("Save links", modifier = Modifier.fillMaxWidth(), compact = true, accent = true, onClick = {
            allSessions.forEach { session ->
                val ids = (session.taskIds.toSet() + if (session.id in selectedSessions) setOf(task.id) else emptySet()) -
                    if (session.id in selectedSessions) emptySet() else setOf(task.id)
                FocusTimerStore.updateSessionTaskBindings(activity, session.id, ids.toList())
            }
            boundEditor = false
            activity.refreshUi()
        })
    }
}

@Composable
private fun FocusScreen(activity:MainActivity) {
    TodayTimerCard(activity)
    CoachingScheduleCard(activity)
    AtelierCard {
        AText("App & website restrictions",size=16,color=LocalAtelier.current.ink,family=Editorial,weight=FontWeight.SemiBold)
        AText("Tier gates and the restricted study browser are managed through Accessibility.",size=11,color=LocalAtelier.current.muted)
        Spacer(Modifier.height(9.dp))
        AtelierButton("Open study browser",accent=true,onClick={activity.openBrowser()})
        AtelierButton("Manage installed app tiers",onClick={activity.navigateTo("Settings")})
        AtelierButton("Accessibility settings",onClick={activity.openAccessibilitySettings()})
    }
}


@Composable
private fun ReportsScreen(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var tab by remember { mutableStateOf("Overview") }
    val tasks = PlannerStore.all(activity)
    val tests = tasks.filter { it.testScore != null && it.testMaximum != null && it.testMaximum!! > 0.0 }
    val allSessions = FocusTimerStore.recentSessions(activity, 500)
    val todaySessions = allSessions.filter { it.date == StudyPlanningStore.today(activity) }
    val todayStudySeconds = todaySessions.sumOf { it.rawStudySeconds }
    val weekStartDate = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
        .let { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(it.time) }
    val weekEndDate = StudyPlanningStore.today(activity)
    val weekSessions = allSessions.filter { it.date in weekStartDate..weekEndDate }
    val chapters = StudyPlanningStore.chapters(activity)
    val topics = StudyTopicStore.all(activity)
    val backlogs = StudyBacklogStore.all(activity)
    val weekly = StudyIntelligenceEngine.weeklyReport(activity)
    val metrics = StudyIntelligenceEngine.chapterMetrics(activity)
    val reports = AiReportHistory.recent(activity, 50)
    val appTotals = UsageTracker.topAppsToday(activity, 20)
    val browserBreakdown = UsageTracker.browserBreakdownToday(activity)
    val recent = UsageTracker.recentToday(activity, 30)
    val events = StudyEventLedger.recent(activity, 500)
    val mastered = topics.count { it.status.equals("Mastered", true) }
    val syllabusPercent = if (topics.isEmpty()) 0 else (mastered * 100 / topics.size)
    val averageTest = if (tests.isEmpty()) null else
        tests.sumOf { it.testScore!! } / tests.sumOf { it.testMaximum!! }.coerceAtLeast(1.0) * 100.0
    val averageFocusScore = todaySessions.map { it.focusScore }.takeIf { it.isNotEmpty() }?.average()
    val averageEfficiency = todaySessions.map { it.efficiency }.takeIf { it.isNotEmpty() }?.average()
    val activeStudyDays = weekSessions.filter { it.rawStudySeconds > 0 }.map { it.date }.distinct().size

    SectionTitle("REPORTS & VISUAL ANALYTICS", "A local record of study progress, tests, plans and device activity.")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Overview" to "Overview", "Study" to "Performance", "AI Reports" to "AI Reports",
            "Tests" to "Test Analytics", "Syllabus" to "Study & Plans", "Activity" to "Usage & Logs").forEach { (label, name) ->
            AtelierButton(label, modifier = Modifier, compact = true, accent = tab == name, onClick = { tab = name })
        }
    }
    Spacer(Modifier.height(8.dp))
    AtelierCard(compact = true) {
        AText("EXPORT REPORTS", size = 9, color = c.accent, family = Technical, weight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AtelierButton("Visual PDF", modifier = Modifier.weight(1f), compact = true, onClick = { activity.exportVisualReportPdf() })
            AtelierButton("Reports JSON", modifier = Modifier.weight(1f), compact = true, onClick = { activity.exportVisualReportJson() })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AtelierButton("Complete profile", modifier = Modifier.weight(1f), compact = true, onClick = { activity.exportCompleteProfile() })
            AtelierButton("Tasks JSON", modifier = Modifier.weight(1f), compact = true, onClick = { activity.exportTasksJson() })
        }
    }
    Spacer(Modifier.height(10.dp))

    when (tab) {
        "Performance" -> {
            var period by remember { mutableStateOf("Daily") }
            var offset by remember { mutableIntStateOf(0) }
            val anchor=Calendar.getInstance().apply { time=SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).parse(StudyPlanningStore.today(activity))?:time }
            when(period) { "Daily"->anchor.add(Calendar.DAY_OF_YEAR,offset); "Weekly"->anchor.add(Calendar.DAY_OF_YEAR,offset*7); else->anchor.add(Calendar.MONTH,offset) }
            val startCal=(anchor.clone() as Calendar).apply {
                when(period) {
                    "Weekly"->{add(Calendar.DAY_OF_YEAR,-((get(Calendar.DAY_OF_WEEK)+5)%7));set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
                    "Monthly"->{set(Calendar.DAY_OF_MONTH,1);set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
                    else->{set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}
                }
            }
            val endCal=(startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR,if(period=="Daily")1 else if(period=="Weekly")7 else 0);if(period=="Monthly")add(Calendar.MONTH,1) }
            val dateFormat=SimpleDateFormat("yyyy-MM-dd",Locale.ROOT)
            val startDate=dateFormat.format(startCal.time)
            val endDate=dateFormat.format(endCal.time)
            val sessionRows=FocusTimerStore.recentSessions(activity,500).filter{it.date>=startDate&&it.date<endDate}
            val taskRows=tasks.filter{it.plannedDate>=startDate&&it.plannedDate<endDate}
            val focusSec=sessionRows.sumOf{it.rawStudySeconds}
            val breakSec=sessionRows.sumOf{it.rawBreakSeconds}
            val unexpectedSec=sessionRows.sumOf{it.rawUnexpectedSeconds}
            val done=taskRows.count{it.status=="completed"}
            val completion=if(taskRows.isEmpty())0 else done*100/taskRows.size
            SectionTitle("PERFORMANCE HISTORY","Compare your daily, weekly and monthly work, including earlier periods.")
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf("Daily","Weekly","Monthly").forEach{p->
                    AtelierButton(p,modifier=Modifier.weight(1f),compact=true,accent=period==p,onClick={period=p;offset=0})
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                AtelierButton("← Previous",compact=true,onClick={offset--})
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    AText(if(period=="Daily")startDate else "$startDate – ${dateFormat.format(Date(endCal.timeInMillis-86400000L))}",size=10,color=c.ink,weight=FontWeight.SemiBold)
                    AText(if(offset==0)"Current period" else if(offset<0)"Past period" else "Future period",size=8,color=c.muted)
                }
                AtelierButton("Next →",compact=true,enabled=offset<0,onClick={offset++})
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                MetricCard("Focus time",formatDuration(focusSec*1000L),"${sessionRows.size} sessions",c.accent,Modifier.weight(1f))
                MetricCard("Tasks done","$done / ${taskRows.size}","$completion% completion",c.sage,Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                MetricCard("Break time",formatDuration(breakSec*1000L),"Recorded breaks",c.ochre,Modifier.weight(1f))
                MetricCard("Unexpected",formatDuration(unexpectedSec*1000L),"Unexpected pauses",c.crimson,Modifier.weight(1f))
            }
            SectionTitle("TASK HISTORY")
            if(taskRows.isEmpty())EmptyCard("No tasks in this period","Tasks from this date range will appear here.")
            taskRows.sortedByDescending{it.createdAt}.forEach{task->
                AtelierCard(compact=true) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { AText(task.title,size=11,color=c.ink,weight=FontWeight.SemiBold);AText(task.plannedDate+" · "+task.subject+" · "+task.chapter,size=9,color=c.muted) }
                        AtelierStamp(if(task.status=="completed")"Completed" else if(task.status=="in_progress")"Started" else "Pending",if(task.status=="completed")"sage" else "neutral")
                    }
                }
            }
            SectionTitle("DAILY STUDY TIMELINE", "Study, planned breaks and unexpected pauses from recorded sessions.")
            val allPhaseRows = sessionRows.flatMap { it.phases }
            // Raw session counters are authoritative. Phase logs are for the timeline only:
            // overtime is still study, while pause markers are not study or break time.
            val phaseRows = allPhaseRows.filter { it.kind !in setOf("started", "paused") && it.durationSec > 0L }
            val studyPhaseSeconds = sessionRows.sumOf { it.rawStudySeconds }
            val breakPhaseSeconds = sessionRows.sumOf { it.rawBreakSeconds }
            val unexpectedPhaseSeconds = sessionRows.sumOf { it.rawUnexpectedSeconds }
            val plannedBreakSeconds = sessionRows.sumOf { it.plannedBreakMinutes.toLong() * 60L }
            val breakCount = phaseRows.count { it.kind == "break" }
            val unexpectedCount = phaseRows.count { it.kind == "unexpected" }
            val phaseKinds = listOf(
                Triple("Focused study", studyPhaseSeconds, c.sage),
                Triple("Actual breaks", breakPhaseSeconds, c.ochre),
                Triple("Unexpected interruptions", unexpectedPhaseSeconds, c.crimson)
            )
            val phaseTotal = phaseKinds.sumOf { it.second }.coerceAtLeast(1L)
            AtelierCard(compact = true) {
                phaseKinds.forEach { (label, seconds, color) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        AText(label, size = 9, color = c.ink2, modifier = Modifier.weight(1f))
                        AText(formatDuration(seconds * 1000L), size = 9, color = color, family = Technical, weight = FontWeight.SemiBold)
                    }
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                        Box(Modifier.fillMaxWidth((seconds.toFloat() / phaseTotal).coerceIn(0f,1f)).fillMaxHeight()
                            .background(color, RoundedCornerShape(8.dp)))
                    }
                }
                Spacer(Modifier.height(7.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AText("Planned break allowance", size = 8, color = c.muted)
                    AText(formatDuration(plannedBreakSeconds * 1000L), size = 8, color = c.ink2, family = Technical)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AText("Recorded break phases", size = 8, color = c.muted)
                    AText(if (allPhaseRows.isEmpty()) "Unavailable" else breakCount.toString(), size = 8, color = c.ink2, family = Technical)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AText("Unexpected interruption events", size = 8, color = c.muted)
                    AText(if (allPhaseRows.isEmpty()) "Unavailable" else unexpectedCount.toString(), size = 8, color = c.ink2, family = Technical)
                }
                if (allPhaseRows.isEmpty()) AText("Older sessions may not contain detailed phase logs. Their saved study, break and unexpected durations are still included above.", size = 8, color = c.muted)
                else AText("Duration totals use saved timer counters, including overtime. Event counts use available phase logs.", size = 8, color = c.muted)
            }
            SectionTitle("FOCUS & EFFICIENCY DISTRIBUTION", "Session estimates are descriptive signals, not objective measures of attention.")
            val qualityRows = listOf(
                Triple("Focus score · 0–49", sessionRows.count { it.focusScore in 0..49 }, c.ochre),
                Triple("Focus score · 50–79", sessionRows.count { it.focusScore in 50..79 }, c.accent),
                Triple("Focus score · 80–100", sessionRows.count { it.focusScore in 80..100 }, c.sage)
            )
            val efficiencyRows = listOf(
                Triple("Efficiency · 0–49%", sessionRows.count { it.efficiency in 0..49 }, c.ochre),
                Triple("Efficiency · 50–79%", sessionRows.count { it.efficiency in 50..79 }, c.accent),
                Triple("Efficiency · 80–100%", sessionRows.count { it.efficiency in 80..100 }, c.sage)
            )
            AtelierCard(compact = true) {
                AText("FOCUS SCORE", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                qualityRows.forEach { (label, count, color) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        AText(label, size = 9, color = c.ink2, modifier = Modifier.weight(1f))
                        AText("$count", size = 9, color = color, family = Technical)
                    }
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                        Box(Modifier.fillMaxWidth((count.toFloat() / sessionRows.size.coerceAtLeast(1)).coerceIn(0f,1f)).fillMaxHeight()
                            .background(color, RoundedCornerShape(8.dp)))
                    }
                }
                Spacer(Modifier.height(8.dp))
                AText("EFFICIENCY ESTIMATE", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                efficiencyRows.forEach { (label, count, color) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        AText(label, size = 9, color = c.ink2, modifier = Modifier.weight(1f))
                        AText("$count", size = 9, color = color, family = Technical)
                    }
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                        Box(Modifier.fillMaxWidth((count.toFloat() / sessionRows.size.coerceAtLeast(1)).coerceIn(0f,1f)).fillMaxHeight()
                            .background(color, RoundedCornerShape(8.dp)))
                    }
                }
                if (sessionRows.isEmpty()) AText("No recorded sessions in this period.", size = 8, color = c.muted)
            }
            SectionTitle("TIME-OF-DAY STUDY TIMELINE", "Reconstructed from saved phase end times and durations.")
            val phaseTimeline = sessionRows.flatMap { session ->
                session.phases.filter { it.durationSec > 0L && it.kind !in setOf("started", "paused") }.map { phase ->
                    Triple(phase.endedAt - phase.durationSec * 1000L, phase, session)
                }
            }.sortedBy { it.first }
            val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            if (phaseTimeline.isEmpty()) EmptyCard("No phase timeline available", "New timer sessions will populate this timeline. Older records without phase logs remain visible in session history.")
            else phaseTimeline.takeLast(40).forEach { (startAt, phase, session) ->
                val phaseColor = when (phase.kind) { "break" -> c.ochre; "unexpected" -> c.crimson; else -> c.sage }
                AtelierCard(compact = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            AText(phase.label, size = 10, color = c.ink, weight = FontWeight.SemiBold)
                            AText("${clockFormat.format(Date(startAt))} – ${clockFormat.format(Date(phase.endedAt))} · ${session.displayName}", size = 8, color = c.muted)
                        }
                        AText(formatDuration(phase.durationSec * 1000L), size = 9, color = phaseColor, family = Technical)
                    }
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                        Box(Modifier.fillMaxWidth((phase.durationSec.toFloat() / session.rawStudySeconds.coerceAtLeast(phase.durationSec).toFloat()).coerceIn(0f,1f)).fillMaxHeight()
                            .background(phaseColor, RoundedCornerShape(8.dp)))
                    }
                }
            }
            SectionTitle("RECORDED SESSIONS")
            if(sessionRows.isEmpty())EmptyCard("No sessions in this period","Recorded sessions from this date range will appear here.")
            sessionRows.sortedByDescending{it.endedAt}.forEach{session->
                AtelierCard(compact=true) {
                    AText(session.displayName,size=11,color=c.ink,weight=FontWeight.SemiBold)
                    AText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(Date(session.endedAt))+" · "+formatDuration(session.rawStudySeconds*1000L),size=9,color=c.muted)
                }
            }
        }
        "Overview" -> {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricCard("Focused study", formatDuration(todayStudySeconds * 1000L), "Timer-recorded today", c.accent, Modifier.weight(1f))
                MetricCard("Focus score", averageFocusScore?.let { String.format(Locale.getDefault(), "%.0f / 100", it) } ?: "--",
                    if (todaySessions.isEmpty()) "No recorded sessions" else "Average of " + todaySessions.size + " sessions", c.sage, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricCard("Efficiency", averageEfficiency?.let { String.format(Locale.getDefault(), "%.0f%%", it) } ?: "--",
                    "Session efficiency estimate", c.ochre, Modifier.weight(1f))
                MetricCard("Active days", "$activeStudyDays / 7", "Days with timer-recorded study", c.accent, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth()) {
                MetricCard("Avg Test Score", averageTest?.let { String.format(Locale.getDefault(), "%.1f%%", it) } ?: "--", "${tests.size} analyzed tests", c.sage, Modifier.weight(1f))
                MetricCard("Syllabus Done", "$syllabusPercent%", "$mastered / ${topics.size} topics mastered", c.ochre, Modifier.weight(1f))
            }
            SectionTitle("7-DAY FOCUS TREND", "Tap into the Study tab for detailed session history.")
            val dailySeconds = (0..6).map { offset ->
                val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6 + offset) }
                val key = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(day.time)
                val label = SimpleDateFormat("EE", Locale.getDefault()).format(day.time)
                label to weekSessions.filter { it.date == key }.sumOf { it.rawStudySeconds }
            }
            val maxDaily = dailySeconds.maxOfOrNull { it.second }?.coerceAtLeast(1L) ?: 1L
            AtelierCard(compact = true) {
                dailySeconds.forEach { (day, seconds) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        AText(day, size = 9, color = c.muted, modifier = Modifier.width(30.dp))
                        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                            Box(Modifier.fillMaxWidth((seconds.toFloat() / maxDaily.toFloat()).coerceIn(0f, 1f))
                                .fillMaxHeight().background(c.accent, RoundedCornerShape(8.dp)))
                        }
                        AText(formatDuration(seconds * 1000L), size = 8, color = c.ink2,
                            modifier = Modifier.width(55.dp).padding(start = 5.dp))
                    }
                }
            }
            SectionTitle("STUDY DISTRIBUTION BY SUBJECT", "Based on timer-recorded sessions, not planned task duration.")
            val subjectSeconds = weekSessions.groupBy { it.subject.ifBlank { "Unassigned" } }
                .mapValues { (_, rows) -> rows.sumOf { it.rawStudySeconds } }
            if (subjectSeconds.isEmpty()) EmptyCard("No recorded study sessions", "Timer-linked subject time will appear here.")
            else {
                val maxMinutes = subjectSeconds.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                subjectSeconds.toList().sortedByDescending { it.second }.forEach { (subject, seconds) ->
                    AtelierCard(compact = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AText(subject, size = 12, color = c.ink, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            AText(formatDuration(seconds * 1000L), size = 11, color = c.accent, family = Technical)
                        }
                        Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                            Box(Modifier.fillMaxWidth((seconds.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)).fillMaxHeight()
                                .background(c.accent, RoundedCornerShape(8.dp)))
                        }
                    }
                }
            }
            SectionTitle("7-DAY STUDY & PLAN EXECUTION")
            AtelierCard {
                AText("${weekly.completed} / ${weekly.planned} planned tasks completed", size = 15, color = c.ink, weight = FontWeight.SemiBold)
                AText(String.format(Locale.getDefault(), "%.1f%% completion · %d overdue · %d rollovers",
                    weekly.completionPercent, weekly.overdue, weekly.rollovers), size = 10, color = c.muted)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                    Box(Modifier.fillMaxWidth((weekly.completionPercent / 100.0).toFloat().coerceIn(0f, 1f)).fillMaxHeight()
                        .background(c.sage, RoundedCornerShape(8.dp)))
                }
            }
            val consistencyDays = ReportAnalyticsEngine.days(allSessions, StudyPlanningStore.today(activity), 28)
            val streak = ReportAnalyticsEngine.currentStreak(consistencyDays.takeLast(7))
            val longestStreak = ReportAnalyticsEngine.longestStreak(consistencyDays)
            val records = ReportAnalyticsEngine.personalRecords(allSessions)
            SectionTitle("STUDY CONSISTENCY · LAST 28 DAYS", "Each tile represents one completed app study day.")
            AtelierCard(compact = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { AText("CURRENT STREAK", size = 8, color = c.muted, family = Technical); AText("$streak days", size = 17, color = c.accent, weight = FontWeight.Bold) }
                    Column(horizontalAlignment = Alignment.End) { AText("BEST · 28 DAYS", size = 8, color = c.muted, family = Technical); AText("$longestStreak days", size = 17, color = c.sage, weight = FontWeight.Bold) }
                }
                Spacer(Modifier.height(9.dp))
                consistencyDays.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        week.forEach { day ->
                            val intensity = when {
                                day.studySeconds <= 0L -> 0
                                day.studySeconds < 1800L -> 1
                                day.studySeconds < 7200L -> 2
                                day.studySeconds < 14400L -> 3
                                else -> 4
                            }
                            val tile = when (intensity) { 0 -> c.surface2; 1 -> c.sage.copy(alpha=.25f); 2 -> c.sage.copy(alpha=.45f); 3 -> c.sage.copy(alpha=.7f); else -> c.sage }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(5.dp)).background(tile)
                                    .border(1.dp, c.border.copy(alpha=.5f), RoundedCornerShape(5.dp)))
                                AText(day.label.take(1), size = 7, color = c.muted)
                            }
                        }
                        repeat(7-week.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                AText("Darker tiles represent more timer-recorded study. Empty tiles mean no recorded study, not necessarily no studying.", size = 8, color = c.muted)
            }
            val todayCal = Calendar.getInstance()
            val previousEndCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
            val previousStartCal = (previousEndCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }
            val df = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
            val previousRange = ReportAnalyticsEngine.range(allSessions, df.format(previousStartCal.time), df.format(todayCal.time))
            val currentRange = ReportAnalyticsEngine.range(allSessions, weekStartDate, df.format(todayCal.time) + "z")
            val studyDelta = currentRange.studySeconds - previousRange.studySeconds
            SectionTitle("WEEK-OVER-WEEK COMPARISON", "Timer-recorded time · current seven days versus previous seven days.")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricCard("This week", formatDuration(currentRange.studySeconds * 1000L), "${currentRange.activeDays} active days", c.accent, Modifier.weight(1f))
                MetricCard("Previous week", formatDuration(previousRange.studySeconds * 1000L), "${previousRange.activeDays} active days", c.ink2, Modifier.weight(1f))
            }
            AtelierCard(compact = true) {
                AText(if (studyDelta >= 0) "↑ ${formatDuration(studyDelta * 1000L)} more study" else "↓ ${formatDuration(-studyDelta * 1000L)} less study",
                    size = 13, color = if (studyDelta >= 0) c.sage else c.ochre, weight = FontWeight.SemiBold)
                AText("Change in recorded study time. A comparison is not a judgement of learning quality.", size = 9, color = c.muted)
            }
            SectionTitle("PERSONAL RECORDS", "Based only on saved focus sessions.")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricCard("Longest session", records.first?.let { formatDuration(it.rawStudySeconds * 1000L) } ?: "--",
                    records.first?.displayName ?: "No sessions yet", c.sage, Modifier.weight(1f))
                MetricCard("Highest focus score", records.second?.let { "${it.focusScore}/100" } ?: "--",
                    records.second?.displayName ?: "No sessions yet", c.accent, Modifier.weight(1f))
            }
            SectionTitle("RECENT AI COACH INSIGHT", "A saved AI response, not an automatically calculated score.")
            if (reports.isEmpty()) EmptyCard("No AI reports yet", "Reviewed AI outputs will appear in this section.")
            else {
                val latest = reports.first()
                AtelierCard {
                    AText(latest.title, size = 14, color = c.ink, weight = FontWeight.SemiBold)
                    AText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(latest.createdAt)),
                        size = 9, color = c.muted)
                    AText(latest.body.take(700), size = 10, color = c.ink2)
                }
            }
        }
        "AI Reports" -> {
            SectionTitle("ALL AI REPORTS & COACHING", "Daily, planning, weekly and analysis outputs saved on this device.")
            if (reports.isEmpty()) EmptyCard("No saved AI reports", "Generate and review a report in AI Coach first.")
            else reports.forEach { report ->
                AtelierCard(compact = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            AText(report.title, size = 13, color = c.ink, weight = FontWeight.SemiBold)
                            AText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(report.createdAt)),
                                size = 9, color = c.muted)
                        }
                        AText("Copy", size = 10, color = c.accent, weight = FontWeight.Bold,
                            modifier = Modifier.clickable { activity.copyText(report.title, report.body) }.padding(7.dp))
                    }
                    AText(report.body.take(1000) + if (report.body.length > 1000) "…" else "", size = 10, color = c.ink2)
                }
            }
        }
        "Test Analytics" -> {
            SectionTitle("TEST SCORE & SUBJECT BREAKDOWN")
            val orderedTests = tests.sortedBy { it.testResultAt ?: it.createdAt }
            val testAverage = if (tests.isEmpty()) 0.0 else tests.sumOf { it.testScore!! } /
                tests.sumOf { it.testMaximum!! }.coerceAtLeast(1.0) * 100.0
            val bestTest = tests.maxByOrNull { it.testScore!! / it.testMaximum!! }
            val weakestTest = tests.minByOrNull { it.testScore!! / it.testMaximum!! }
            val subjectTestRows = tests.flatMap { test -> test.subjectResults }
                .groupBy { it.subject }.mapValues { (_, rows) ->
                    val maximum = rows.sumOf { it.maximum }.coerceAtLeast(1.0)
                    rows.sumOf { it.score } / maximum * 100.0 to rows.size
                }.toList().sortedByDescending { it.second.first }
            if (tests.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCard("Weighted average", String.format(Locale.getDefault(), "%.1f%%", testAverage),
                        "${tests.size} recorded tests", c.accent, Modifier.weight(1f))
                    MetricCard("Best result", bestTest?.let { String.format(Locale.getDefault(), "%.1f%%", it.testScore!! / it.testMaximum!! * 100.0) } ?: "--",
                        bestTest?.title ?: "No result", c.sage, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCard("Lowest result", weakestTest?.let { String.format(Locale.getDefault(), "%.1f%%", it.testScore!! / it.testMaximum!! * 100.0) } ?: "--",
                        weakestTest?.title ?: "No result", c.ochre, Modifier.weight(1f))
                    val questionCountTests = tests.filter { it.correctAnswers != null && it.incorrectAnswers != null && it.skippedQuestions != null }
                    val totalQuestions = questionCountTests.sumOf { it.correctAnswers!! + it.incorrectAnswers!! + it.skippedQuestions!! }
                    val totalCorrect = questionCountTests.sumOf { it.correctAnswers!! }
                    MetricCard("Question accuracy", if (totalQuestions == 0) "--" else String.format(Locale.getDefault(), "%.1f%%", totalCorrect * 100.0 / totalQuestions),
                        if (totalQuestions == 0) "Complete question counts not entered" else "$totalCorrect / $totalQuestions · ${questionCountTests.size} complete tests", c.sage, Modifier.weight(1f))
                }
                val completeQuestionTests = tests.filter { it.correctAnswers != null && it.incorrectAnswers != null && it.skippedQuestions != null }
                val attemptedQuestions = completeQuestionTests.sumOf { it.correctAnswers!! + it.incorrectAnswers!! }
                val correctQuestions = completeQuestionTests.sumOf { it.correctAnswers!! }
                val skippedQuestions = completeQuestionTests.sumOf { it.skippedQuestions!! }
                val timedTests = tests.mapNotNull { it.testDurationMinutes }.filter { it > 0 }
                val scoreChange = orderedTests.takeLast(2).let { pair ->
                    if (pair.size < 2) null else
                        (pair.last().testScore!! / pair.last().testMaximum!! * 100.0) -
                        (pair.first().testScore!! / pair.first().testMaximum!! * 100.0)
                }
                val rankedTests = tests.filter { it.testRank != null || it.testPercentile != null }
                val latestRanked = rankedTests.maxByOrNull { it.testResultAt ?: it.createdAt }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCard("Latest rank", latestRanked?.testRank?.toString() ?: "--",
                        latestRanked?.title ?: "No rank entered", c.accent, Modifier.weight(1f))
                    MetricCard("Latest percentile", latestRanked?.testPercentile?.let { String.format(Locale.getDefault(), "%.2f", it) + "%" } ?: "--",
                        latestRanked?.title ?: "No percentile entered", c.sage, Modifier.weight(1f))
                }
                SectionTitle("TEST DIAGNOSTICS", "Question-level statistics use only tests with complete entered counts.")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCard("Attempt accuracy", if (attemptedQuestions == 0) "--" else String.format(Locale.getDefault(), "%.1f%%", correctQuestions * 100.0 / attemptedQuestions),
                        "$correctQuestions / $attemptedQuestions attempted", c.sage, Modifier.weight(1f))
                    MetricCard("Skipped", if (completeQuestionTests.isEmpty()) "--" else skippedQuestions.toString(),
                        "${completeQuestionTests.size} tests with full counts", c.ochre, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCard("Avg test duration", if (timedTests.isEmpty()) "--" else "${timedTests.average().toInt()} min",
                        "${timedTests.size} timed tests", c.accent, Modifier.weight(1f))
                    MetricCard("Latest score change", scoreChange?.let { (if (it >= 0) "+" else "") + String.format(Locale.getDefault(), "%.1f pp", it) } ?: "--",
                        "Versus previous recorded test", if ((scoreChange ?: 0.0) >= 0) c.sage else c.ochre, Modifier.weight(1f))
                }
                SectionTitle("SCORE TREND", "Chronological results. This is a score percentage, not a rank.")
                val recentTrend = orderedTests.takeLast(12)
                val trendMax = recentTrend.maxOfOrNull { it.testScore!! / it.testMaximum!! * 100.0 }?.coerceAtLeast(1.0) ?: 1.0
                AtelierCard(compact = true) {
                    recentTrend.forEachIndexed { index, test ->
                        val pct = test.testScore!! / test.testMaximum!! * 100.0
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AText((index + 1).toString().padStart(2, '0'), size = 8, color = c.muted, modifier = Modifier.width(24.dp))
                                AText(test.title.take(28), size = 9, color = c.ink2, modifier = Modifier.weight(1f))
                                AText(String.format(Locale.getDefault(), "%.1f%%", pct), size = 9, color = c.accent, family = Technical)
                            }
                            Box(Modifier.fillMaxWidth().padding(start = 24.dp, top = 3.dp).height(6.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                                Box(Modifier.fillMaxWidth((pct / trendMax).toFloat().coerceIn(0f, 1f)).fillMaxHeight()
                                    .background(c.accent, RoundedCornerShape(8.dp)))
                            }
                        }
                    }
                }
                SectionTitle("SUBJECT-WISE PERFORMANCE", "Weighted by total marks across recorded subject breakdowns.")
                if (subjectTestRows.isEmpty()) EmptyCard("No subject breakdowns", "Enter subject-wise marks manually or import a supported Quizrr report.")
                else subjectTestRows.forEach { (subject, result) ->
                    AtelierCard(compact = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AText(subject, size = 11, color = c.ink, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            AText(String.format(Locale.getDefault(), "%.1f%%", result.first), size = 10, color = c.accent, family = Technical)
                        }
                        AText("${result.second} subject-result entries", size = 8, color = c.muted)
                    }
                }
            }
            if (tests.isEmpty()) EmptyCard("No analyzed tests yet", "Add a Test task and save its marks to populate this page.")
            else tests.sortedByDescending { it.createdAt }.forEach { task ->
                val pct = (task.testScore!! / task.testMaximum!! * 100.0).coerceIn(0.0, 100.0)
                AtelierCard(compact = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            AText(task.title, size = 12, color = c.ink, weight = FontWeight.SemiBold)
                            val scopeLabel = when (task.testScope) {
                        "full_syllabus" -> "Full syllabus · ${task.testClassSelection}"
                        "multi_chapter" -> "Multi-chapter"
                        "topic_wise" -> "Topic-wise"
                        else -> "Full chapter"
                    }
                    AText("${task.testPlatform} · ${scopeLabel} · ${task.testChapterIds.size} chapters", size = 9, color = c.muted)
                        }
                        AText(String.format(Locale.getDefault(), "%.1f%%", pct), size = 13, color = c.accent, family = Technical, weight = FontWeight.Bold)
                    }
                    if (task.testRank != null || task.testPercentile != null || task.testTotalQuestions != null) {
                        AText(buildString {
                            task.testRank?.let { append("Rank #$it  ·  ") }
                            task.testPercentile?.let { append(String.format(Locale.getDefault(), "%.2f%% percentile", it)) }
                            task.testTotalQuestions?.let { append("  ·  $it questions") }
                        }, size = 9, color = c.accent)
                    }
                    AText(buildString {
                        append("${task.testScore} / ${task.testMaximum} marks")
                        if (task.correctAnswers != null && task.incorrectAnswers != null && task.skippedQuestions != null)
                            append(" · ${task.correctAnswers} correct · ${task.incorrectAnswers} incorrect · ${task.skippedQuestions} skipped")
                        if (task.testDurationMinutes != null) append(" · ${task.testDurationMinutes} min")
                    }, size = 9, color = c.muted)
                    if (task.testResultAt != null) AText("Result: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(task.testResultAt)), size = 8, color = c.muted)
                    if (task.testNotes.isNotBlank()) AText(task.testNotes, size = 9, color = c.ink2)
                    if (task.subjectResults.isNotEmpty()) {
                        Spacer(Modifier.height(5.dp))
                        task.subjectResults.forEach { subjectResult ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                AText(subjectResult.subject, size = 9, color = c.ink2)
                                AText("${subjectResult.score} / ${subjectResult.maximum}", size = 9, color = c.accent, family = Technical)
                            }
                        }
                    }
                    val extractedBreakdown = runCatching { JSONObject(task.testBreakdownJson) }.getOrDefault(JSONObject())
                    val chapterBreakdown = extractedBreakdown.optJSONArray("chapters") ?: org.json.JSONArray()
                    val topicBreakdown = extractedBreakdown.optJSONArray("topics") ?: org.json.JSONArray()
                    if (chapterBreakdown.length() > 0 || topicBreakdown.length() > 0) {
                        Spacer(Modifier.height(5.dp))
                        AText("EXTRACTED CHAPTER / TOPIC PERFORMANCE", size = 8, color = c.accent, family = Technical, weight = FontWeight.Bold)
                        for (index in 0 until minOf(chapterBreakdown.length(), 5)) {
                            val row = chapterBreakdown.optJSONObject(index) ?: continue
                            AText(row.optString("subject") + " · " + row.optString("chapter") +
                                (if (!row.isNull("score") && !row.isNull("maximum")) " · ${row.optString("score")}/${row.optString("maximum")}" else ""),
                                size = 8, color = c.ink2)
                        }
                        for (index in 0 until minOf(topicBreakdown.length(), 5)) {
                            val row = topicBreakdown.optJSONObject(index) ?: continue
                            AText(row.optString("chapter") + " / " + row.optString("topic") +
                                (if (!row.isNull("correct")) " · ${row.optString("correct")} correct" else ""),
                                size = 8, color = c.muted)
                        }
                    }
                }
            }
            SectionTitle("SCHEDULED & DUE TESTS")
            val scheduledTests = tasks.filter { it.category == "test" && it.testScore == null }
                .sortedBy { it.plannedDate }
            if (scheduledTests.isEmpty()) EmptyCard("No scheduled tests", "Add a Test task in Plan to track upcoming assessments.")
            else scheduledTests.forEach { task ->
                AtelierCard(compact = true) {
                    AText(task.title, size = 12, color = c.ink, weight = FontWeight.SemiBold)
                    AText("${task.subject} · ${task.plannedDate.ifBlank { "No date set" }} · ${task.plannedMinutes} min", size = 9, color = c.muted)
                }
            }
            SectionTitle("WEAK CHAPTERS & TOPICS")
            val weak = metrics.filter { it.testCount > 0 }.sortedBy { it.averagePercent }.take(8)
            if (weak.isEmpty()) EmptyCard("Not enough chapter test data", "Chapter-level accuracy appears after analyzed tests are recorded.")
            else weak.forEach { metric ->
                AtelierCard(compact = true) {
                    AText("${metric.subject} · ${metric.chapter}", size = 12, color = c.ink, weight = FontWeight.SemiBold)
                    AText(String.format(Locale.getDefault(), "%.1f%% average · %d tests · %d correct / %d incorrect / %d skipped",
                        metric.averagePercent, metric.testCount, metric.correct, metric.incorrect, metric.skipped), size = 9, color = c.muted)
                }
            }
            SectionTitle("STRONG CHAPTERS & TOPICS")
            val strong = metrics.filter { it.testCount > 0 }.sortedByDescending { it.averagePercent }.take(8)
            strong.forEach { metric ->
                AtelierCard(compact = true) {
                    AText("${metric.subject} · ${metric.chapter}", size = 12, color = c.ink, weight = FontWeight.SemiBold)
                    AText(String.format(Locale.getDefault(), "%.1f%% average · %d tests", metric.averagePercent, metric.testCount), size = 9, color = c.muted)
                }
            }
        }
        "Study & Plans" -> {
            SectionTitle("CLASS 11–12 SYLLABUS MASTERY")
            AtelierCard {
                AText("$syllabusPercent% mastered", size = 24, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
                AText("${topics.size} topics across ${chapters.size} chapters · ${mastered} mastered", size = 10, color = c.muted)
                Box(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                    Box(Modifier.fillMaxWidth(syllabusPercent / 100f).fillMaxHeight().background(c.sage, RoundedCornerShape(8.dp)))
                }
            }
            SectionTitle("SYLLABUS MASTERY BY SUBJECT")
            topics.groupBy { it.subject.ifBlank { "General" } }.forEach { (subject, subjectTopics) ->
                val subjectMastered = subjectTopics.count { it.status.equals("Mastered", true) }
                AtelierCard(compact = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AText(subject, size = 11, color = c.ink, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        AText("$subjectMastered / ${subjectTopics.size}", size = 10, color = c.accent, family = Technical)
                    }
                    Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                        Box(Modifier.fillMaxWidth(subjectMastered.toFloat() / subjectTopics.size.coerceAtLeast(1)).fillMaxHeight()
                            .background(c.sage, RoundedCornerShape(8.dp)))
                    }
                }
            }
            SectionTitle("CHAPTER-LEVEL MASTERY", "Topic status is grouped by subject and chapter.")
            topics.groupBy { it.subject.ifBlank { "General" } to it.chapter.ifBlank { "Unassigned chapter" } }
                .toList().sortedBy { (_, rows) -> rows.count { it.status.equals("Mastered", true) } * 100 / rows.size.coerceAtLeast(1) }
                .take(30).forEach { (key, rows) ->
                    val done = rows.count { it.status.equals("Mastered", true) }
                    val pct = done * 100 / rows.size.coerceAtLeast(1)
                    AtelierCard(compact = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                AText(key.second, size = 10, color = c.ink, weight = FontWeight.SemiBold)
                                AText(key.first + " · ${rows.size} topics", size = 8, color = c.muted)
                            }
                            AText("$pct%", size = 10, color = c.accent, family = Technical)
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                            Box(Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().background(c.sage, RoundedCornerShape(8.dp)))
                        }
                    }
                }
            SectionTitle("TOPIC STATUS DISTRIBUTION")
            val topicStatuses = listOf("Not started", "Learning", "Revision", "Mastered")
            topicStatuses.forEach { status ->
                val count = topics.count { it.status.equals(status, true) }
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    AText(status, size = 10, color = c.ink2, modifier = Modifier.weight(1f))
                    AText("$count / ${topics.size}", size = 9, color = c.accent, family = Technical)
                }
            }
            val syllabusChanges = events.filter { it.type == "syllabus_topic_status_changed" && it.occurredAt >= System.currentTimeMillis() - 30L * 86400000L }
            val newlyMastered = syllabusChanges.count { runCatching { JSONObject(it.payload).optString("to") == "Mastered" }.getOrDefault(false) }
            val latestSyllabusChanges = syllabusChanges.take(8)
            SectionTitle("MASTERY MOMENTUM · LAST 30 DAYS", "Tracks status changes from the moment this history feature is available; older topic edits cannot be reconstructed.")
            AtelierCard(compact = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { AText("STATUS CHANGES", size = 8, color = c.muted, family = Technical); AText("${syllabusChanges.size}", size = 18, color = c.accent, weight = FontWeight.Bold) }
                    Column(horizontalAlignment = Alignment.End) { AText("MOVED TO MASTERED", size = 8, color = c.muted, family = Technical); AText("$newlyMastered", size = 18, color = c.sage, weight = FontWeight.Bold) }
                }
                latestSyllabusChanges.forEach { event ->
                    val payload = runCatching { JSONObject(event.payload) }.getOrDefault(JSONObject())
                    AText("${payload.optString("topic", "Topic")} · ${payload.optString("from")} → ${payload.optString("to")}", size = 9, color = c.ink2)
                    AText(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(event.occurredAt)), size = 8, color = c.muted)
                }
                if (syllabusChanges.isEmpty()) AText("No topic status changes recorded yet. Future changes will build this history.", size = 8, color = c.muted)
            }
            SectionTitle("BACKLOG BREAKDOWN · SIX CATEGORIES")
            StudyBacklogStore.types.forEach { (type, label) ->
                val count = backlogs.count { it.type == type && !it.done }
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    AText(label, size = 11, color = c.ink2, modifier = Modifier.weight(1f))
                    AText(count.toString(), size = 11, color = c.accent, family = Technical, weight = FontWeight.Bold)
                }
            }
            val completedBacklog = backlogs.count { it.done }
            AtelierCard(compact = true) {
                AText("Backlog completion", size = 11, color = c.ink, weight = FontWeight.SemiBold)
                AText("$completedBacklog completed · ${backlogs.size - completedBacklog} open · ${backlogs.size} total",
                    size = 9, color = c.muted)
                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                    Box(Modifier.fillMaxWidth(if (backlogs.isEmpty()) 0f else completedBacklog.toFloat() / backlogs.size)
                        .fillMaxHeight().background(c.sage, RoundedCornerShape(8.dp)))
                }
            }
            SectionTitle("PLANNED VS TIMER-RECORDED EXECUTION", "Only sessions explicitly linked to a task count as actual time; unlinked focus sessions are not guessed.")
            val planComparisonTasks = tasks.filter { it.plannedDate in weekStartDate..weekEndDate }
            val comparisonSessions = allSessions.filter { it.date in weekStartDate..weekEndDate }
            val linkedActualSeconds = planComparisonTasks.associate { task ->
                task.id to comparisonSessions.filter { task.id in it.taskIds || task.id == it.taskId }.sumOf { it.rawStudySeconds }
            }
            val plannedTotalMinutes = planComparisonTasks.sumOf { it.plannedMinutes.coerceAtLeast(0) }
            val actualTotalSeconds = linkedActualSeconds.values.sum()
            AtelierCard(compact = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { AText("PLANNED", size = 8, color = c.muted, family = Technical); AText("${plannedTotalMinutes} min", size = 16, color = c.ink, weight = FontWeight.Bold) }
                    Column(horizontalAlignment = Alignment.End) { AText("LINKED TIMER", size = 8, color = c.muted, family = Technical); AText(formatDuration(actualTotalSeconds * 1000L), size = 16, color = c.sage, weight = FontWeight.Bold) }
                }
                planComparisonTasks.take(20).forEach { task ->
                    val actual = linkedActualSeconds[task.id] ?: 0L
                    val ratio = if (task.plannedMinutes <= 0) 0f else (actual.toFloat() / (task.plannedMinutes * 60f)).coerceIn(0f,1f)
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            AText(task.title.take(36), size = 9, color = c.ink2)
                            AText("${formatDuration(actual * 1000L)} / ${task.plannedMinutes} min planned · ${if (task.status == "completed") "completed" else task.status}", size = 8, color = c.muted)
                        }
                        AText(if (actual == 0L) "NO LINK" else "${(ratio * 100).toInt()}%", size = 8, color = if (actual == 0L) c.muted else c.accent, family = Technical)
                    }
                    Box(Modifier.fillMaxWidth().padding(top = 3.dp).height(5.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                        Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().background(c.sage, RoundedCornerShape(8.dp)))
                    }
                }
                if (planComparisonTasks.isEmpty()) AText("No planned tasks in this period.", size = 8, color = c.muted)
            }
            SectionTitle("PLAN EXECUTION & MANUAL MOVES")
            AtelierCard {
                AText("${weekly.completed} completed · ${weekly.planned - weekly.completed} remaining", size = 14, color = c.ink, weight = FontWeight.SemiBold)
                AText("${weekly.overdue} overdue · ${weekly.rollovers} rollovers", size = 10, color = c.muted)
                tasks.take(12).forEach { task ->
                    AText("${task.title} · ${task.status} · ${task.plannedDate}", size = 9, color = c.ink2)
                }
            }
        }
        else -> {
            SectionTitle("APP & WEBSITE USAGE", "Browser totals include browser home-page and website time; site rows are a breakdown, not extra time.")
            if (appTotals.isEmpty()) EmptyCard("No app sessions recorded today", "Enable Accessibility to begin collecting local usage.")
            else appTotals.forEach { item ->
                AtelierCard(compact = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            AText(item.label, size = 12, color = c.ink, weight = FontWeight.SemiBold)
                            AText("${item.launches} sessions · combined app usage", size = 9, color = c.muted)
                        }
                        AText(formatDuration(item.durationMs), size = 11, color = c.accent, family = Technical, weight = FontWeight.Bold)
                    }
                    browserBreakdown[item.label].orEmpty().forEach { site ->
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            AText("↳ ${site.label}", modifier = Modifier.weight(1f), size = 10, color = c.muted)
                            AText(formatDuration(site.durationMs), size = 10, color = c.ink2, family = Technical)
                        }
                    }
                }
            }
            val historyStart = System.currentTimeMillis() - 30L * 86400000L
            val historicalUsage = UsageTracker.recentHistory(activity, historyStart, 3000)
            val dailyUsage = historicalUsage.groupBy { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(it.startedAt)) }
                .toList().sortedByDescending { it.first }.take(30).reversed()
            SectionTitle("30-DAY APP & WEBSITE TREND", "Separate app and website totals. Website rows are nested browser activity and must not be added to app totals.")
            if (dailyUsage.isEmpty()) EmptyCard("No historical usage yet", "New app and website sessions will build this trend.")
            else {
                val maxUsage = dailyUsage.maxOfOrNull { day -> day.second.filter { it.kind == "app" }.sumOf { it.durationMs } }?.coerceAtLeast(1L) ?: 1L
                dailyUsage.forEach { (date, rows) ->
                    val appMs = rows.filter { it.kind == "app" }.sumOf { it.durationMs }
                    val siteMs = rows.filter { it.kind == "site" }.sumOf { it.durationMs }
                    AtelierCard(compact = true) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            AText(date, size = 9, color = c.ink, weight = FontWeight.SemiBold)
                            AText("Apps ${formatDuration(appMs)} · Sites ${formatDuration(siteMs)}", size = 8, color = c.muted)
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                            Box(Modifier.fillMaxWidth((appMs.toFloat() / maxUsage).coerceIn(0f,1f)).fillMaxHeight().background(c.accent, RoundedCornerShape(8.dp)))
                        }
                    }
                }
            }
            SectionTitle("SESSION & PHASE LEDGER")
            if (recent.isEmpty()) EmptyCard("No sessions yet", "Completed app and website sessions will appear here.")
            else recent.forEach { item ->
                TimelineEntry(item.title, formatDuration(item.durationMs),
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(item.startedAt)), item.kind)
            }
            SectionTitle("LOCAL EVENT AUDIT", "Recent planner, timer and usage mutations recorded on this device.")
            if (events.isEmpty()) EmptyCard("No audit events yet", "Local planner and usage events will appear here.")
            else events.take(30).forEach { event ->
                AtelierCard(compact = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            AText(event.type.replace('_', ' '), size = 11, color = c.ink, weight = FontWeight.SemiBold)
                            AText(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(event.occurredAt)),
                                size = 8, color = c.muted)
                        }
                    }
                    AText(event.payload.take(220), size = 8, color = c.muted, family = Technical)
                }
            }
        }
    }
}

@Composable
private fun AiStudioScreen(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var aiResult by remember { mutableStateOf("") }
    var aiStatus by remember { mutableStateOf("") }
    var aiTitle by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    var pendingPrompt by remember { mutableStateOf("") }
    var pendingWorkload by remember { mutableStateOf<AiWorkload?>(null) }
    var pendingTitle by remember { mutableStateOf("") }
    fun generateWithProvider(title: String, workload: AiWorkload, prompt: String) {
        if (aiBusy) return
        pendingTitle = title
        pendingWorkload = workload
        pendingPrompt = prompt
    }
    fun sendReviewedPrompt() {
        val title = pendingTitle
        val workload = pendingWorkload ?: return
        val prompt = pendingPrompt
        pendingPrompt = ""
        pendingWorkload = null
        aiBusy = true
        aiTitle = title
        aiStatus = "Sending the reviewed prompt to your configured provider…"
        aiResult = ""
        Thread {
            val result = runCatching { AiRequestExecutor.generate(activity, workload, prompt) }
            activity.runOnUiThread {
                aiBusy = false
                result.onSuccess {
                    aiResult = it
                    AiReportHistory.save(activity, title, it)
                    if (it.trim().startsWith("{") && it.contains("tasks")) {
                        runCatching { AiOutputValidator.parseTaskDraft(it, activity, title.contains("Planner") || title.contains("Weekly Coach"), title.contains("Weekly Coach")) }
                            .onSuccess { draft -> AiDraftApproval.save(activity, draft); aiStatus = "Validated draft ready. Nothing imported; review and approve below." }
                            .onFailure { aiStatus = "Rejected by local validation: ${it.message}" }
                    } else aiStatus = "Generated successfully. Review before use; no planner changes were made."
                    activity.refreshUi()
                }.onFailure { aiStatus = it.message ?: "The provider request failed." }
            }
        }.start()
    }
    var assistantRequest by remember { mutableStateOf("") }
    AtelierCard {
        AtelierStamp("VIGIL AI SUITE", "accent")
        AText("Six focused tools. One approval gate.", size = 22, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Each request receives relevant local context. Suggested tasks stay drafts until you approve them.", size = 11, color = c.muted)
        Spacer(Modifier.height(8.dp))
        AtelierField(assistantRequest, { assistantRequest = it }, "Ask the Study Assistant", singleLine = false)
        Spacer(Modifier.height(7.dp))
        val features = listOf(
            AiSuiteFeature.PLANNER to "AI Study Planner",
            AiSuiteFeature.PERFORMANCE to "AI Performance Analyst",
            AiSuiteFeature.NOTIFICATIONS to "Smart Focus Notifications",
            AiSuiteFeature.ASSISTANT to "AI Study Assistant",
            AiSuiteFeature.TEST_ANALYST to "AI Test Analyst",
            AiSuiteFeature.WEEKLY_COACH to "AI Weekly Coach"
        )
        features.forEach { (feature, title) ->
            AtelierButton("Generate · $title", primary = feature == AiSuiteFeature.PLANNER, onClick = {
                val workload = when (feature) {
                    AiSuiteFeature.NOTIFICATIONS -> AiWorkload.NOTIFICATION
                    AiSuiteFeature.PERFORMANCE -> AiWorkload.COMPLEX_REASONING
                    AiSuiteFeature.WEEKLY_COACH -> AiWorkload.WEEKLY_COACH
                    AiSuiteFeature.TEST_ANALYST -> AiWorkload.COMPLEX_REASONING
                    AiSuiteFeature.ASSISTANT -> AiWorkload.SHORT_TASK
                    AiSuiteFeature.PLANNER -> AiWorkload.PLANNING
                }
                generateWithProvider(title, workload, AiFeaturePrompts.prompt(activity, feature, assistantRequest))
            })
            Spacer(Modifier.height(5.dp))
        }
        AtelierButton("Generate · Deep Study Assistant (High)", onClick = {
            generateWithProvider("Deep Study Assistant", AiWorkload.COMPLEX_REASONING,
                AiFeaturePrompts.prompt(activity, AiSuiteFeature.ASSISTANT, assistantRequest))
        })
        val draftTasks = AiDraftApproval.pending(activity)
        if (draftTasks.isNotEmpty()) {
            AText("DRAFT · ${draftTasks.size} proposed tasks", size = 14, color = c.ochre, weight = FontWeight.Bold)
            AText("Approval adds these new tasks only. Existing planner records are not edited or marked complete.", size = 10, color = c.muted)
            draftTasks.take(8).forEach { task ->
                AText("• ${task.plannedDate.ifBlank { "Unscheduled" }} · ${task.title} · ${task.plannedMinutes}m", size = 10, color = c.ink2)
            }
            if (draftTasks.size > 8) AText("+ ${draftTasks.size - 8} more", size = 10, color = c.muted)
            AtelierButton("Approve & import", accent = true, onClick = {
                runCatching { AiDraftApproval.approve(activity) }
                    .onSuccess { activity.refreshUi(); activity.showNotice("Approved and imported $it tasks.") }
                    .onFailure { activity.showNotice(it.message ?: "Draft could not be imported.") }
            })
            AtelierButton("Discard draft", onClick = { AiDraftApproval.discard(activity); activity.refreshUi() })
        }
    }
    AtelierNotice("Manual + explicit AI", "Nothing is sent automatically. Generate actions send the displayed planner and/or qualifying usage summary to your configured provider; copy actions stay on the clipboard.", "Privacy", "ochre") {
        activity.showNotice("Only a Generate action sends the selected prompt to the configured provider. No background upload is active.")
    }
    AtelierCard {
        AText("Planner context prompt", size = 17, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Creates a structured prompt from your current backlog. It does not include app-usage history.", size = 11, color = c.muted)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("title", "subject", "category", "plannedDate", "plannedMinutes", "status").forEach { AtelierStamp(it) }
        }
        Spacer(Modifier.height(10.dp))
        PaperSlip("Suggest a realistic study plan using my backlog and return version 1 planner JSON:\n" +
            PlannerStore.all(activity).take(5).joinToString("\n") { "• ${it.title} | ${it.subject} | ${it.category} | ${it.plannedDate} | ${it.plannedMinutes}m | ${it.status}" })
        Spacer(Modifier.height(10.dp))
        AtelierButton("Copy planner prompt", primary = true, onClick = {
            activity.copyText("Vigil planner prompt", AiIntegrationShell.plannerPrompt(PlannerStore.all(activity)))
        })
    }
    AtelierCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AText("Daily usage prompt", modifier = Modifier.weight(1f), size = 17, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
            AtelierStamp("≥ 3 min only")
        }
        AText("A local preview of qualifying sessions. Review it before copying.", size = 11, color = c.muted)
        Spacer(Modifier.height(9.dp))
        PaperSlip(UsageTracker.aiReadySummaryToday(activity))
        Spacer(Modifier.height(10.dp))
        AtelierButton("Copy usage prompt", primary = true, onClick = {
            activity.copyText("Vigil usage prompt", AiIntegrationShell.localUsagePrompt(UsageTracker.aiReadySummaryToday(activity)))
        })
    }
    val coachTasks = PlannerStore.all(activity)
    val weeklyUsage = UsageTracker.aiReadySummaryWeek(activity)
    AtelierCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AText("AI Weekly Coach", modifier = Modifier.weight(1f), size = 17, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
            AtelierStamp("HIGH · DEEP REVIEW")
        }
        AText("Reviews the last seven days, app-switching patterns, planned versus recorded activity and next week's realistic improvements.", size = 11, color = c.muted)
        Spacer(Modifier.height(8.dp))
        PaperSlip(AiIntegrationShell.weeklyCoachPrompt(coachTasks, weeklyUsage, ReportAnalyticsEngine.coachSummary(FocusTimerStore.recentSessions(activity, 500), coachTasks, StudyPlanningStore.today(activity))))
        Spacer(Modifier.height(9.dp))
        AtelierButton("Copy weekly coach brief", onClick = {
            activity.copyText("Vigil weekly coach brief", AiIntegrationShell.weeklyCoachPrompt(coachTasks, weeklyUsage, ReportAnalyticsEngine.coachSummary(FocusTimerStore.recentSessions(activity, 500), coachTasks, StudyPlanningStore.today(activity))))
        })
        Spacer(Modifier.height(7.dp))
        AtelierButton(if (aiBusy) "Generating…" else "Generate weekly review · High", primary = true, onClick = {
            generateWithProvider("AI Weekly Coach", AiWorkload.WEEKLY_COACH,
                AiIntegrationShell.weeklyCoachPrompt(coachTasks, weeklyUsage, ReportAnalyticsEngine.coachSummary(FocusTimerStore.recentSessions(activity, 500), coachTasks, StudyPlanningStore.today(activity))))
        })
    }
    AtelierCard {
        AText("Revision priorities + follow-up practice", size = 17, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Ranks revision needs from entered test marks and planner records, then creates a realistic follow-up practice sequence.", size = 11, color = c.muted)
        Spacer(Modifier.height(8.dp))
        AtelierStamp("HIGH · DEEP REASONING")
        Spacer(Modifier.height(8.dp))
        AText("REVISION PRIORITIES · PROMPT PREVIEW", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
        PaperSlip(AiIntegrationShell.revisionPrioritiesPrompt(coachTasks))
        Spacer(Modifier.height(8.dp))
        AText("FOLLOW-UP PRACTICE · PROMPT PREVIEW", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
        PaperSlip(AiIntegrationShell.followUpPracticePrompt(coachTasks))
        Spacer(Modifier.height(8.dp))
        AtelierButton("Copy revision-priority brief", onClick = {
            activity.copyText("Vigil revision priorities", AiIntegrationShell.revisionPrioritiesPrompt(coachTasks))
        })
        Spacer(Modifier.height(7.dp))
        AtelierButton("Generate revision priorities · High", primary = true, onClick = {
            generateWithProvider("Revision priorities", AiWorkload.REVISION_PRIORITIES,
                AiIntegrationShell.revisionPrioritiesPrompt(coachTasks))
        })
        Spacer(Modifier.height(7.dp))
        AtelierButton("Copy follow-up practice plan", onClick = {
            activity.copyText("Vigil follow-up practice plan", AiIntegrationShell.followUpPracticePrompt(coachTasks))
        })
        Spacer(Modifier.height(7.dp))
        AtelierButton("Generate follow-up practice · High", onClick = {
            generateWithProvider("Follow-up practice", AiWorkload.FOLLOW_UP_PRACTICE,
                AiIntegrationShell.followUpPracticePrompt(coachTasks))
        })
    }
    if (aiStatus.isNotBlank()) {
        AtelierCard {
            AText("AI RESULT · $aiTitle", size = 14, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            AText(aiStatus, size = 10, color = if (aiResult.isBlank()) c.ochre else c.sage)
            if (aiResult.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                PaperSlip(aiResult)
                Spacer(Modifier.height(8.dp))
                AtelierButton("Copy generated result", primary = true, onClick = {
                    activity.copyText("Vigil · $aiTitle", aiResult)
                })
            }
        }
    }
    if (pendingPrompt.isNotBlank()) AtelierDialog("Review data before sending", onDismiss = { pendingPrompt = ""; pendingWorkload = null }) {
        AText("This is the exact prompt and local context that will be sent to the configured provider. Check it before continuing.", size = 11, color = c.muted)
        Spacer(Modifier.height(8.dp))
        PaperSlip(pendingPrompt)
        Spacer(Modifier.height(10.dp))
        AtelierButton("Send reviewed prompt", primary = true, accent = true, onClick = { sendReviewedPrompt() })
        Spacer(Modifier.height(6.dp))
        AtelierButton("Cancel", onClick = { pendingPrompt = ""; pendingWorkload = null })
    }
    AtelierCard(compact = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AText("Planner JSON schema", modifier = Modifier.weight(1f), size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
            AtelierStamp("v1")
        }
        PaperSlip("{ \"version\": 1, \"tasks\": [\n  { \"title\": \"1–120 chars\",\n    \"category\": \"lecture|notes|question_practice|short_notes|revision|test|analysis|assignment|other\",\n    \"plannedDate\": \"YYYY-MM-DD\",\n    \"plannedMinutes\": 1..1440, \"priority\": 1..3,\n    \"status\": \"pending|in_progress|completed\" }\n]}")
    }
    AtelierCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AText("Provider requests", modifier = Modifier.weight(1f), size = 14, color = c.ink, family = Technical, weight = FontWeight.SemiBold)
            AtelierStamp("User approved")
        }
        AText("Every network request requires review of the exact prompt and an explicit send action. API keys are never included in prompt context.", size = 11, color = c.muted)
    }
}

@Composable
private fun PaperSlip(value: String) {
    val c = LocalAtelier.current
    Box(Modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(12.dp))
        .border(1.dp, c.border, RoundedCornerShape(12.dp)).padding(12.dp)) {
        AText(value, size = 9, color = c.ink2, family = Technical)
    }
}

@Composable
private fun ControlsScreen(
    activity: MainActivity,
    onDate: () -> Unit,
    onTiers: () -> Unit,
    onSite: () -> Unit,
    onTheme: () -> Unit
) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    val essentialPackages = setOf(
        "com.android.phone", "com.google.android.dialer", "com.android.server.telecom",
        "com.android.messaging", "com.google.android.apps.messaging", "com.android.camera2",
        "com.android.camera", "com.google.android.GoogleCamera", "com.android.deskclock",
        "com.google.android.deskclock", "com.android.contacts", "com.google.android.contacts",
        "com.android.settings", "com.google.android.calculator", "com.devyash.studyapp"
    )
    var apps by remember { mutableStateOf<List<AppPolicy.Entry>>(emptyList()) }
    var appsLoading by remember { mutableStateOf(true) }
    var spinnerRotation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(refreshRevision) {
        appsLoading = true
        apps = withContext(Dispatchers.IO) {
            activity.visibleTierApps().filterNot { it.pkg in essentialPackages }
        }
        appsLoading = false
    }
    LaunchedEffect(appsLoading) {
        while (appsLoading) {
            spinnerRotation = (spinnerRotation + 24f) % 360f
            delay(45L)
        }
    }
    SectionTitle("APP TIERS", "Installed non-essential apps, grouped by their access level.")
    AtelierCard(compact = true) {
        AText("Manage app access", size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Move apps between Free and Tiers 1–3. YouTube remains fixed in Tier 3.", size = 10, color = c.muted)
        Spacer(Modifier.height(9.dp))
        AtelierButton("Manage app tiers", modifier = Modifier.fillMaxWidth(), primary = true, onClick = onTiers)
    }
    val tierNames = listOf("FREE", "TIER 1", "TIER 2", "TIER 3")
    val tierNotes = listOf(
        "Available without a friction gate.",
        "Short reflection gate before a temporary pass.",
        "Extended multi-step gate before a temporary pass.",
        "Blocked until the configured lock date."
    )
    if (appsLoading) {
        AtelierCard {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(34.dp)) {
                    drawArc(c.surface2, 0f, 360f, false, style = Stroke(3.dp.toPx()))
                    drawArc(c.accent, spinnerRotation, 105f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                Spacer(Modifier.height(10.dp))
                AText("Loading installed apps…", size = 10, color = c.muted)
            }
        }
    } else {
        for (tier in 0..3) {
            val tierApps = apps.filter { it.tier == tier }
            AtelierCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AText(tierNames[tier], modifier = Modifier.weight(1f), size = 10, color = c.accent, family = Technical, weight = FontWeight.Bold, tracking = .7f)
                    AtelierStamp("\${tierApps.size} apps")
                }
                AText(tierNotes[tier], size = 10, color = c.muted)
                if (tierApps.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    AText("No apps in this tier.", size = 10, color = c.muted)
                } else {
                    Spacer(Modifier.height(9.dp))
                    tierApps.chunked(4).forEach { group ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            group.forEach { app ->
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                                        .background(c.surface2).padding(vertical = 9.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    VigilAppIcon(app.pkg, app.label)
                                    Spacer(Modifier.height(5.dp))
                                    AText(app.label, size = 8, color = c.ink2, maxLines = 2, align = TextAlign.Center)
                                    if (app.pkg == "com.google.android.youtube") {
                                        AText("LOCKED", size = 7, color = c.crimson, family = Technical, weight = FontWeight.Bold)
                                    }
                                }
                            }
                            repeat(4 - group.size) { Spacer(Modifier.weight(1f)) }
                        }
                        Spacer(Modifier.height(7.dp))
                    }
                }
            }
        }
    }

    SectionTitle("WEBSITE BLOCKER", "Built-in distraction domains stay blocked; custom domains can be managed below.")
    AtelierCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AText("Protected domains", modifier = Modifier.weight(1f), size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
            AtelierStamp("\${SitePolicy.builtInBlocked.size + SitePolicy.customEntries(activity).size} blocked", "ochre")
        }
        SitePolicy.builtInBlocked.forEach { domain ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                AText(domain, modifier = Modifier.weight(1f), size = 10, color = c.ink2)
                AText("FIXED", size = 7, color = c.crimson, family = Technical, weight = FontWeight.Bold)
            }
        }
        if (SitePolicy.customEntries(activity).isNotEmpty()) {
            Spacer(Modifier.height(7.dp))
            AText("YOUR BLOCKED SITES", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
            SitePolicy.customEntries(activity).forEach { (domain, display) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AText(domain, size = 10, color = c.ink)
                        if (display.isNotBlank()) AText(display, size = 8, color = c.muted)
                    }
                    AText("Remove", size = 9, color = c.accent, weight = FontWeight.Bold,
                        modifier = Modifier.clickable { activity.removeBlockedSite(domain) }.padding(6.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        AtelierButton("＋  Add blocked website", primary = true, onClick = onSite)
    }

    Spacer(Modifier.height(4.dp))
    AtelierCard {
        AText("Educational video browser", size = 16, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Open the study browser with the educational-video restrictions enabled.", size = 10, color = c.muted)
        Spacer(Modifier.height(10.dp))
        AtelierButton("Open YT Browser · Educational Videos Only", modifier = Modifier.fillMaxWidth(), primary = true, onClick = {
            activity.openBrowser()
        })
    }
}

@Composable
private fun VigilAppIcon(packageName: String, label: String) {
    val c = LocalAtelier.current
    val context = LocalContext.current
    var icon by remember(packageName) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(packageName) { icon = withContext(Dispatchers.IO) { AppIconCache.load(context, packageName) } }
    if (icon != null) {
        Image(bitmap = icon!!.asImageBitmap(), contentDescription = "\${label} app icon", modifier = Modifier.size(31.dp))
    } else {
        Box(Modifier.size(31.dp).clip(RoundedCornerShape(9.dp)).background(c.surface), contentAlignment = Alignment.Center) {
            AText(label.take(1).uppercase(), size = 12, color = c.accent, weight = FontWeight.Bold)
        }
    }
}

@Composable
fun SettingsScreen(activity: MainActivity, onDate: () -> Unit) {
    val c = LocalAtelier.current
    var profileName by remember(activity.settingsRevision) { mutableStateOf(VigilSettingsStore.profileName(activity)) }
    var gateLayers by remember(activity.settingsRevision) { mutableStateOf(VigilSettingsStore.frictionLayers(activity).toString()) }
    var gatePause by remember(activity.settingsRevision) { mutableStateOf(VigilSettingsStore.frictionPauseSeconds(activity).toString()) }
    var concludeTime by remember(activity.settingsRevision) { mutableStateOf(RestSlot.format(VigilSettingsStore.dayConcludeMinute(activity))) }
    var section by remember { mutableStateOf("General") }
    var uninstallConfirmOpen by remember { mutableStateOf(false) }
    var uninstallPhrase by remember { mutableStateOf("") }
    SectionTitle("VIGIL CONTROLS", "A cleaner control centre. Choose a section to manage only the settings you need.")
    AtelierCard(compact = true) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("General", "Schedule", "Notifications", "AI & Content", "Backup").forEach { item ->
                AtelierButton(item, compact = true, accent = section == item, onClick = { section = item })
            }
        }
        AText(when(section) {
            "General" -> "Profile, exam lock and focus-gate behaviour"
            "Schedule" -> "Protected time, coaching and your daily boundary"
            "Notifications" -> "Permission and reminder controls"
            "AI & Content" -> "Provider accounts and YouTube filtering rules"
            else -> "Import, export and restore local data"
        }, size = 10, color = c.muted)
    }
    when(section) {
        "General" -> {     SectionTitle("PROFILE")
    AtelierCard {
        AText("What should VIGIL call you?", size = 17, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        AtelierField(profileName, { profileName = it }, "Enter your name")
        Spacer(Modifier.height(9.dp))
        AtelierButton("Save name", primary = true, onClick = {
            VigilSettingsStore.setProfileName(activity, profileName)
            activity.showNotice("Profile name saved.")
        })
    }

    SectionTitle("FOCUS LOCK")
    AtelierCard {
        val lockEnd = AppPolicy.end(activity)
        AText("Exam lock date", size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText(if (lockEnd == 0L) "No end date configured." else "Currently set to \${DateFormat.getDateInstance(DateFormat.LONG).format(Date(lockEnd))}.", size = 10, color = c.muted)
        Spacer(Modifier.height(8.dp))
        AtelierButton("Set / extend lock date", primary = true, onClick = onDate)
    }

    SectionTitle("FRICTION GATE DEFAULTS", "These values configure the layered pause before a temporary pass.")
    AtelierCard {
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Column(Modifier.weight(1f)) {
                AText("LAYERS · 1–30", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                AtelierField(gateLayers, { gateLayers = it.filter(Char::isDigit).take(2) }, "3", keyboard = KeyboardType.Number)
            }
            Column(Modifier.weight(1f)) {
                AText("SECONDS BETWEEN · 1–60", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                AtelierField(gatePause, { gatePause = it.filter(Char::isDigit).take(2) }, "10", keyboard = KeyboardType.Number)
            }
        }
        Spacer(Modifier.height(9.dp))
        AtelierButton("Save gate defaults", primary = true, onClick = {
            val layers = gateLayers.toIntOrNull()
            val seconds = gatePause.toIntOrNull()
            if (layers == null || seconds == null || layers !in 1..30 || seconds !in 1..60) {
                activity.showNotice("Layers must be 1–30 and the pause must be 1–60 seconds.")
            } else {
                VigilSettingsStore.setFrictionGate(activity, layers, seconds)
                activity.refreshUi()
                activity.showNotice("Friction gate defaults saved.")
            }
        })
    }

    SectionTitle("DELIBERATE UNINSTALL", "A deliberate confirmation for the in-app uninstall route. Android's own Settings and app-management controls remain available.")
    AtelierCard {
        AText("Uninstall Vigil", size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("If you choose to remove Vigil, you can do so through Android's normal uninstall confirmation. This extra phrase is only an in-app pause; it cannot and will not restrict Android Settings.", size = 10, color = c.muted)
        Spacer(Modifier.height(8.dp))
        AtelierButton("Continue to uninstall", modifier = Modifier.fillMaxWidth(), onClick = {
            uninstallPhrase = ""
            uninstallConfirmOpen = true
        })
    }
    }
        "Schedule" -> {     SectionTitle("DAILY TIME WINDOWS", "The planner and AI must respect these protected periods.")
    ScheduleProtectionCard(activity)
    CoachingScheduleCard(activity)

    SectionTitle("DAY CONCLUDE", "Set the daily boundary used by end-of-day review and planning.")
    AtelierCard {
        AText("Day Conclude Time", size = 16, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("For a 00:00–06:00 boundary, the previous logical day ends at this time on the following calendar date. Example: Dec 3 ends on Dec 4 at 02:00.", size = 10, color = c.muted)
        Spacer(Modifier.height(7.dp))
        AtelierTimeField(concludeTime, { concludeTime = it }, "22:30")
        Spacer(Modifier.height(8.dp))
        AtelierButton("Save conclude time", primary = true, onClick = {
            val parts = concludeTime.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()
            val minute = parts.getOrNull(1)?.toIntOrNull()
            if (hour == null || minute == null || hour !in 0..23 || minute !in 0..59) {
                activity.showNotice("Enter a valid 24-hour time, such as 22:30.")
            } else {
                VigilSettingsStore.setDayConcludeMinute(activity, hour * 60 + minute)
                VigilAiAutomation.scheduleAll(activity)
                StudyPlanningStore.rollover(activity)
                StudyBacklogStore.reconcileWithCompletedTasks(activity)
                activity.refreshUi()
                activity.showNotice("Day conclude time saved.")
            }
        })
    } }
        "Notifications" -> {     SectionTitle("NOTIFICATIONS")
    AtelierCard {
        val enabled = if (android.os.Build.VERSION.SDK_INT >= 33) {
            activity.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } else true
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AText("Study and focus notifications", size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
                AText(if (enabled) "Permission granted on this device." else "Permission is not enabled yet.", size = 10, color = c.muted)
            }
            AtelierStamp(if (enabled) "ON" else "OFF", if (enabled) "sage" else "ochre")
        }
        Spacer(Modifier.height(8.dp))
        if (!enabled) AtelierButton("Enable notifications", primary = true, onClick = { activity.requestNotificationPermission() })
        else AtelierButton("Review notification settings", onClick = {
            activity.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, activity.packageName))
        })
    } }
        "AI & Content" -> {     SectionTitle("AI PROVIDERS", "Two workload tiers, with up to ten provider accounts per tier.")
    ProviderSettingsCard(activity, 1, "HIGH-CAPABILITY AI", "Complex planning, test analysis and deep performance reviews.", "", "High-tier provider key")
    ProviderSettingsCard(activity, 2, "LOW-COST AI", "Short study questions, summaries and routine reports.", "", "Low-tier provider key")

    AiKnowledgeSettingsCard(activity)
    YouTubeRulesSettings(activity)
        }
        "Backup" -> {     SectionTitle("BACKUP & RESTORE")
    AtelierCard {
        AText("Settings JSON", size = 16, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Export or restore your profile, provider metadata, app tiers, timer settings and theme. API keys are excluded from exports.", size = 10, color = c.muted)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AtelierButton("Import JSON", modifier = Modifier.weight(1f), onClick = { activity.importSettingsJson() })
            AtelierButton("Copy export", modifier = Modifier.weight(1f), primary = true, onClick = {
                activity.copyText("Vigil settings JSON", VigilSettingsStore.exportJson(activity))
            })
        }
        Spacer(Modifier.height(8.dp))
        AtelierButton("Import planner / backlog JSON", modifier = Modifier.fillMaxWidth(), onClick = { activity.importPlannerJson() })
        Spacer(Modifier.height(10.dp))
        SectionTitle("COMPLETE PROFILE & USER DATA")
        AText("Includes settings, planner, syllabus, backlog, recorded focus sessions and report data. API keys are never exported.", size = 10, color = c.muted)
        AtelierButton("Export complete profile JSON", modifier = Modifier.fillMaxWidth(), primary = true,
            onClick = { activity.exportCompleteProfile() })
        AtelierButton("Import complete profile JSON", modifier = Modifier.fillMaxWidth(),
            onClick = { activity.importCompleteProfile() })
        Spacer(Modifier.height(8.dp))
        SectionTitle("REPORTS & TASKS")
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AtelierButton("Visual report PDF", modifier = Modifier.weight(1f), onClick = { activity.exportVisualReportPdf() })
            AtelierButton("Reports JSON", modifier = Modifier.weight(1f), onClick = { activity.exportVisualReportJson() })
        }
        AtelierButton("Export tasks JSON", modifier = Modifier.fillMaxWidth(), onClick = { activity.exportTasksJson() })
        AtelierButton("Import study backup JSON", modifier = Modifier.fillMaxWidth(), onClick = { activity.importStudyBackup() })
    } }
    }
    if (uninstallConfirmOpen) AtelierDialog("Confirm uninstall", onDismiss = {
        uninstallConfirmOpen = false
        uninstallPhrase = ""
    }) {
        AText("This will open Android's system uninstall confirmation. Your local Vigil data may be removed with the app unless you have exported a backup.", size = 11, color = c.muted)
        Spacer(Modifier.height(9.dp))
        AText("Type exactly: UNINSTALL VIGIL", size = 9, color = c.accent, family = Technical, weight = FontWeight.Bold)
        AtelierField(uninstallPhrase, { uninstallPhrase = it.take(80) }, "UNINSTALL VIGIL")
        Spacer(Modifier.height(9.dp))
        AtelierButton("Open Android uninstall", modifier = Modifier.fillMaxWidth(), accent = true,
            enabled = uninstallPhrase.trim() == "UNINSTALL VIGIL", onClick = {
                uninstallConfirmOpen = false
                activity.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:"+activity.packageName)))
            })
        Spacer(Modifier.height(6.dp))
        AtelierButton("Cancel", modifier = Modifier.fillMaxWidth(), onClick = {
            uninstallConfirmOpen = false
            uninstallPhrase = ""
        })
    }
}
@Composable
private fun YouTubeRulesSettings(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var allowedChannels by remember(activity.settingsRevision) {
        mutableStateOf((YouTubeContentPolicy.defaultAllowedChannels() + YouTubeContentPolicy.customAllowedChannels(activity)).distinct().joinToString(", "))
    }
    var blockedChannels by remember(activity.settingsRevision) {
        mutableStateOf((YouTubeContentPolicy.defaultBlockedChannels() + YouTubeContentPolicy.customBlockedChannels(activity)).distinct().joinToString(", "))
    }
    SectionTitle("YOUTUBE CONTENT FILTER", "Channel rules apply to feeds and search results. Tier 3 remains the backup restriction.")
    AtelierCard {
        AText("Education channel allowlist", size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Seeded PW ecosystem channels are allowed. Add channel names separated by commas.", size = 10, color = c.muted)
        AtelierField(allowedChannels, { allowedChannels = it }, "Physics Wallah, JEE Wallah, NEET Wallah…", singleLine = false)
        Spacer(Modifier.height(9.dp))
        AText("Gaming / entertainment disallowlist", size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("A blocked channel wins over an allow entry.", size = 10, color = c.muted)
        AtelierField(blockedChannels, { blockedChannels = it }, "Channel names separated by commas…", singleLine = false)
        Spacer(Modifier.height(9.dp))
        AtelierButton("Save YouTube channel rules", primary = true, onClick = {
            YouTubeContentPolicy.setCustomAllowedChannels(activity, allowedChannels.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet())
            YouTubeContentPolicy.setCustomBlockedChannels(activity, blockedChannels.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet())
            activity.refreshUi()
            activity.showNotice("YouTube channel rules saved.")
        })
    }
}

@Composable
private fun TaskEditorDialog(activity: MainActivity, task: StudyTask? = null, initialTest: Boolean = false, onDismiss: () -> Unit, onSave: (StudyTask) -> Unit) {
    val c = LocalAtelier.current
    var title by remember { mutableStateOf(task?.title ?: "") }
    var subject by remember { mutableStateOf(task?.subject ?: if (initialTest) "General" else activity.getSharedPreferences("vigil_today_quick_add", 0).getString("subject", "").orEmpty().takeIf { it != "All" } ?: "") }
    var chapter by remember { mutableStateOf(task?.chapter ?: "") }
    var selectedChapterId by remember { mutableStateOf(if (task != null) task.chapterId.orEmpty() else activity.getSharedPreferences("vigil_today_quick_add", 0).getString("chapterId", "All").orEmpty().takeIf { it != "All" } ?: "") }
    var selectedTopicId by remember { mutableStateOf(if (task != null) task.topicId.orEmpty() else activity.getSharedPreferences("vigil_today_quick_add", 0).getString("topicId", "All").orEmpty().takeIf { it != "All" } ?: "") }
    var taskType by remember { mutableStateOf(task?.taskType?.ifBlank { "practice" } ?: if (initialTest) "test" else "practice") }
    var testPlatform by remember { mutableStateOf(task?.testPlatform ?: "Manual") }
    var testScope by remember { mutableStateOf(task?.testScope ?: "full_chapter") }
    var testClassSelection by remember { mutableStateOf(task?.testClassSelection ?: "11th") }
    var selectedTestChapterIds by remember { mutableStateOf(task?.testChapterIds?.toSet() ?: emptySet()) }
    var selectedTestTopicIds by remember { mutableStateOf(task?.testTopicIds?.toSet() ?: emptySet()) }
    var testChapterPickerOpen by remember { mutableStateOf(false) }
    var testTopicPickerOpen by remember { mutableStateOf(false) }
    var taskTypeOpen by remember { mutableStateOf(false) }
    var priorityOpen by remember { mutableStateOf(false) }
    var calendarOpen by remember { mutableStateOf(false) }
    var resultCalOpen by remember { mutableStateOf(false) }
    var syllabusRevision by remember { mutableIntStateOf(0) }
    var chapterPickerOpen by remember { mutableStateOf(false) }
    var topicPickerOpen by remember { mutableStateOf(false) }
    var chapterSearch by remember { mutableStateOf("") }
    var topicSearch by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { JeeSyllabusCatalog.ensureSeeded(activity) }; syllabusRevision += 1 }
    val syllabusChapters = remember(syllabusRevision, subject) { StudyPlanningStore.chapters(activity).filter { subject.isBlank() || it.subject == subject } }
    val chosenChapter = syllabusChapters.firstOrNull { it.id == selectedChapterId }
    val syllabusTopics = remember(syllabusRevision, selectedChapterId) { StudyTopicStore.all(activity).filter { it.chapterId == selectedChapterId } }
    val chosenTopic = syllabusTopics.firstOrNull { it.id == selectedTopicId }
    var category by remember { mutableStateOf(task?.category ?: if (initialTest) "test" else "question_practice") }
    var date by remember { mutableStateOf(task?.plannedDate ?: StudyPlanningStore.today(activity)) }
    var startTime by remember { mutableStateOf(task?.plannedStartMinute?.let { RestSlot.format(it) } ?: "") }
    var minutes by remember { mutableStateOf((task?.plannedMinutes ?: 45).toString()) }
    var priority by remember { mutableStateOf((task?.priority ?: 2).toString()) }
    var notes by remember { mutableStateOf(task?.notes ?: "") }
    var resultDate by remember {
        mutableStateOf(
            task?.testResultAt?.let { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(it)) }
                ?: task?.plannedDate
                ?: StudyPlanningStore.today(activity)
        )
    }
    var resultTime by remember {
        mutableStateOf(
            task?.testResultAt?.let { SimpleDateFormat("HH:mm", Locale.ROOT).format(Date(it)) } ?: ""
        )
    }
    var error by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        activity.getSharedPreferences("vigil_today_quick_add", 0).edit()
            .remove("subject").remove("chapterId").remove("topicId").apply()
    }
    fun parseHm(raw: String): Int? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return if (h in 0..23 && m in 0..59) h * 60 + m else null
    }
    AtelierDialog(if (task == null) "New study task" else "Edit study task", onDismiss) {
        AText("A task should be specific enough to begin.", size = 11, color = c.muted)
        Spacer(Modifier.height(10.dp))
        AtelierField(title, { title = it; error = "" }, "Task title")
        Spacer(Modifier.height(7.dp))
        if (taskType == "test" || category == "test") {
            AText("SUBJECT", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
            AtelierButton("General · Test task", modifier = Modifier.fillMaxWidth(), compact = true, accent = true, onClick = { subject = "General" })
        } else {
            AText("SUBJECT", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Physics", "Chemistry", "Maths", "General").forEach { value ->
                    AtelierButton(value, compact = true, accent = subject == value, onClick = { subject = value; selectedChapterId = ""; selectedTopicId = ""; chapter = "General" })
                }
            }
            AtelierField(subject, { subject = it; selectedChapterId = ""; selectedTopicId = ""; chapter = "General" }, "Custom subject (optional)")
    
        }
        if (taskType != "test" && category != "test") {
            AText("CHAPTER", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
            if (syllabusChapters.isEmpty()) AText("Choose a subject to load its chapters.", size = 9, color = c.muted)
            AtelierButton(chosenChapter?.chapter ?: "Choose chapter", modifier = Modifier.fillMaxWidth(), compact = true, onClick = { chapterPickerOpen = true })
            if (chapterPickerOpen) AtelierDialog("Choose chapter", onDismiss = { chapterPickerOpen = false }) {
                AtelierField(chapterSearch, { chapterSearch = it }, "Search chapters")
                AtelierButton("General / no syllabus chapter", modifier = Modifier.fillMaxWidth(), compact = true, accent = selectedChapterId.isBlank(), onClick = {
                    selectedChapterId = ""; selectedTopicId = ""; chapter = "General"; chapterPickerOpen = false
                })
                syllabusChapters.filter { chapterSearch.isBlank() || it.chapter.contains(chapterSearch, true) }.forEach { item ->
                    AtelierButton(item.chapter, modifier = Modifier.fillMaxWidth(), compact = true, accent = selectedChapterId == item.id, onClick = {
                        selectedChapterId = item.id; chapter = item.chapter; selectedTopicId = ""; chapterPickerOpen = false; chapterSearch = ""
                    })
                }
            }
            if (chosenChapter != null) {
                AText("TOPIC / SUB-TOPIC", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
                AtelierButton(syllabusTopics.firstOrNull { it.id == selectedTopicId }?.title ?: "Choose topic", modifier = Modifier.fillMaxWidth(), compact = true, onClick = { topicPickerOpen = true })
                if (topicPickerOpen) AtelierDialog("Choose topic", onDismiss = { topicPickerOpen = false }) {
                    AtelierField(topicSearch, { topicSearch = it }, "Search topics")
                    AtelierButton("General / entire chapter", modifier = Modifier.fillMaxWidth(), compact = true, accent = selectedTopicId.isBlank(), onClick = {
                        selectedTopicId = ""; topicPickerOpen = false
                    })
                    syllabusTopics.filter { topicSearch.isBlank() || it.title.contains(topicSearch, true) }.forEach { item ->
                        AtelierButton(item.title, modifier = Modifier.fillMaxWidth(), compact = true, accent = selectedTopicId == item.id, onClick = { selectedTopicId = item.id; topicPickerOpen = false; topicSearch = "" })
                    }
                }
            }
            if (chapter.isNotBlank() && chosenChapter == null) AtelierField(chapter, { chapter = it }, "Custom chapter / topic")
    
        }
        Spacer(Modifier.height(10.dp))
        AText("TASK TYPE · CHAPTER LIBRARY SYNC RULE", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
        val taskTypeLabels = linkedMapOf(
            "lecture" to "Lecture / Theory",
            "notes" to "Notes / Short Notes",
            "practice" to "Practice / DPP / PYQs",
            "revision" to "Revision",
            "chapter_mastery" to "Full Chapter Mastery",
            "test" to "Test / Paper Analysis",
            "general" to "General / Routine"
        )
        AtelierButton(taskTypeLabels[taskType] ?: "Choose task type", modifier = Modifier.fillMaxWidth(), compact = true, onClick = { taskTypeOpen = true })
        if (taskTypeOpen) AtelierDialog("Choose task type", onDismiss = { taskTypeOpen = false }) {
            taskTypeLabels.keys.forEach { value ->
                AtelierButton(taskTypeLabels[value] ?: value, modifier = Modifier.fillMaxWidth(), compact = true, accent = taskType == value, onClick = {
                    taskType = value
                    if (value == "test") subject = "General"
                    category = when (value) {
                        "lecture" -> "lecture"
                        "notes" -> "notes"
                        "practice" -> "question_practice"
                        "revision" -> "revision"
                        "test" -> "test"
                        else -> "other"
                    }
                    taskTypeOpen = false
                })
            }
        }
        AText(
            when (taskType) {
                "lecture" -> "Completing marks Lecture completed in Chapter Library. Editing/deleting reverts it."
                "notes" -> "Completing marks Notes completed in Chapter Library. Editing/deleting reverts it."
                "practice" -> "Completing marks Practice completed in Chapter Library. Editing/deleting reverts it."
                "revision" -> "Completing marks Revision done in Chapter Library. Editing/deleting reverts it."
                "chapter_mastery" -> "Completing marks the chapter & all its topics Mastery completed."
                "test" -> "Unlocks Result Time notification, Marks & subject-wise analytics."
                else -> "Standalone task; no Chapter Library stage changes."
            },
            size = 9, color = c.muted
        )
        Spacer(Modifier.height(9.dp))
        AtelierButton("Planned date · $date", modifier = Modifier.fillMaxWidth(), compact = true, onClick = { calendarOpen = true })
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            AtelierField(minutes, { minutes = it.filter(Char::isDigit).take(4) }, "Minutes", Modifier.weight(1f), keyboard = KeyboardType.Number)
            AtelierTimeField(startTime, { startTime = it }, "Start HH:mm (opt)", Modifier.weight(1f), allowClear = true, minMinute = if (task == null && date == StudyPlanningStore.today(activity)) Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY)*60+it.get(Calendar.MINUTE)+1 } else null)
        }
        Spacer(Modifier.height(7.dp))
        AtelierButton("Priority · " + when (priority) { "3" -> "High"; "2" -> "Medium"; else -> "Low" }, modifier = Modifier.fillMaxWidth(), compact = true, onClick = { priorityOpen = true })

        if (taskType == "test" || category == "test") {
            Spacer(Modifier.height(9.dp))
            AText("TEST COVERAGE", size = 9, color = c.ochre, family = Technical, weight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("full_syllabus" to "Full Syllabus", "full_chapter" to "Full Chapter",
                    "multi_chapter" to "Multi Chapter", "topic_wise" to "Topic-wise").forEach { (key, label) ->
                    AtelierButton(label, compact = true, accent = testScope == key, onClick = {
                        testScope = key
                        selectedTestChapterIds = when (key) {
                            "full_syllabus" -> StudyPlanningStore.chapters(activity).filter { ch ->
                                when (testClassSelection) {
                                    "11th" -> ch.classLevel == 11
                                    "12th" -> ch.classLevel == 12
                                    else -> ch.classLevel == 11 || ch.classLevel == 12
                                }
                            }.map { it.id }.toSet()
                            else -> emptySet()
                        }
                        selectedTestTopicIds = emptySet()
                    })
                }
            }
            if (testScope == "full_syllabus") {
                AText("CLASS COVERAGE", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("11th", "12th", "11th + 12th").forEach { level ->
                        AtelierButton(level, modifier = Modifier.weight(1f), compact = true, accent = testClassSelection == level, onClick = {
                            testClassSelection = level
                            selectedTestChapterIds = StudyPlanningStore.chapters(activity).filter { ch ->
                                when (level) { "11th" -> ch.classLevel == 11; "12th" -> ch.classLevel == 12; else -> ch.classLevel in 11..12 }
                            }.map { it.id }.toSet()
                        })
                    }
                }
                AText("All chapters from the selected class level(s) are included automatically.", size = 8, color = c.muted)
            } else {
                val selectedChapters = StudyPlanningStore.chapters(activity).filter { it.id in selectedTestChapterIds }
                AtelierButton(
                    if (selectedChapters.isEmpty()) "Select chapter(s)" else "${selectedChapters.size} chapter(s) selected",
                    modifier = Modifier.fillMaxWidth(), compact = true, onClick = { testChapterPickerOpen = true }
                )
                if (selectedChapters.isNotEmpty()) {
                    selectedChapters.forEach { ch -> AText("• ${ch.subject} / ${ch.chapter}", size = 9, color = c.ink2) }
                }
                if (testScope != "full_syllabus") {
                    AtelierButton(
                        if (selectedTestTopicIds.isEmpty()) "Select topics across chapters" else "${selectedTestTopicIds.size} topic(s) selected",
                        modifier = Modifier.fillMaxWidth(), compact = true, onClick = { testTopicPickerOpen = true }
                    )
                    val selectedTopics = StudyTopicStore.all(activity).filter { it.id in selectedTestTopicIds }
                    selectedTopics.forEach { t -> AText("• ${t.chapter} / ${t.title}", size = 9, color = c.ink2) }
                }
            }
            if (testChapterPickerOpen) AtelierDialog("Select chapters", onDismiss = { testChapterPickerOpen = false }) {
                val eligible = StudyPlanningStore.chapters(activity).filter { ch ->
                    ch.classLevel == 0 || ch.classLevel in 11..12
                }.groupBy { it.subject }
                eligible.forEach { (subjectName, rows) ->
                    SectionTitle(subjectName)
                    rows.forEach { ch ->
                        val checked = ch.id in selectedTestChapterIds
                        AtelierButton((if (checked) "✓ " else "＋ ") + ch.chapter + if (ch.classLevel in 11..12) " · ${ch.classLevel}th" else "",
                            modifier = Modifier.fillMaxWidth(), compact = true, accent = checked, onClick = {
                                val nextSelection = if (testScope == "full_chapter") setOf(ch.id)
                                    else if (checked) selectedTestChapterIds - ch.id else selectedTestChapterIds + ch.id
                                selectedTestChapterIds = nextSelection
                                selectedTestTopicIds = selectedTestTopicIds.intersect(StudyTopicStore.all(activity)
                                    .filter { it.chapterId in nextSelection }.map { it.id }.toSet())
                            })
                    }
                }
                AtelierButton("Done · ${selectedTestChapterIds.size} selected", modifier = Modifier.fillMaxWidth(), accent = true,
                    onClick = { testChapterPickerOpen = false })
            }
            if (testTopicPickerOpen) AtelierDialog("Select topics", onDismiss = { testTopicPickerOpen = false }) {
                val availableTopics = StudyTopicStore.all(activity).filter { it.chapterId in selectedTestChapterIds }
                availableTopics.groupBy { it.chapter }.forEach { (chapterName, rows) ->
                    SectionTitle(chapterName)
                    rows.forEach { topic ->
                        val checked = topic.id in selectedTestTopicIds
                        AtelierButton((if (checked) "✓ " else "＋ ") + topic.title, modifier = Modifier.fillMaxWidth(),
                            compact = true, accent = checked, onClick = {
                                selectedTestTopicIds = if (checked) selectedTestTopicIds - topic.id else selectedTestTopicIds + topic.id
                            })
                    }
                }
                AtelierButton("Done · ${selectedTestTopicIds.size} selected", modifier = Modifier.fillMaxWidth(), accent = true,
                    onClick = { testTopicPickerOpen = false })
            }
            if (testScope == "topic_wise" && selectedTestTopicIds.isEmpty()) {
                AText("Select at least one topic. Multiple chapters and topics are supported.", size = 8, color = c.ochre)
            }
            Spacer(Modifier.height(9.dp))
            AText("TEST PLATFORM", size = 9, color = c.ochre, family = Technical, weight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Quizrr", "MathonGo", "PW", "Manual", "Other").forEach { platform ->
                    AtelierButton(platform, compact = true, accent = testPlatform == platform,
                        onClick = { testPlatform = platform })
                }
            }
            if (testPlatform == "Quizrr") {
                AText("Quizrr PDF analysis uses your configured high-tier Gemini-compatible provider. Extracted values are reviewed before they are saved.", size = 9, color = c.muted)
                if (task != null) AtelierButton("Analyse Quizrr result PDF", modifier = Modifier.fillMaxWidth(), compact = true,
                    onClick = { activity.pickTestResultPdf(task.id) })
                else AText("Save this test task first, then reopen it to attach the result PDF.", size = 9, color = c.ochre)
            } else {
                AText("Enter marks, question counts and subject-wise results manually when recording the test.", size = 9, color = c.muted)
            }
            if (task != null && activity.pendingTestPdfTaskId == task.id && activity.testPdfAnalysisStatus != null) {
                AtelierDialog("Review Quizrr PDF analysis", onDismiss = { activity.discardTestPdfAnalysis() }) {
                    AText(activity.testPdfAnalysisStatus ?: "", size = 10, color = c.muted)
                    val raw = activity.pendingTestPdfAnalysis
                    if (raw != null) {
                        val parsed = runCatching { JSONObject(raw) }.getOrNull()
                        if (parsed == null || parsed.optString("error").isNotBlank()) {
                            AText(parsed?.optString("error") ?: "The model did not return valid JSON.", size = 10, color = c.crimson)
                        } else {
                            AText("TOTAL MARKS", size = 8, color = c.muted, family = Technical, weight = FontWeight.Bold)
                            AText(parsed.optString("score", "Unknown") + " / " + parsed.optString("maximum", "Unknown"), size = 19, color = c.ink, weight = FontWeight.Bold)
                            AText("Correct: " + parsed.optString("correct", "Unknown") + " · Incorrect: " + parsed.optString("incorrect", "Unknown") + " · Skipped: " + parsed.optString("skipped", "Unknown"), size = 9, color = c.ink2)
                            val rows = parsed.optJSONArray("subjects") ?: org.json.JSONArray()
                            SectionTitle("SUBJECT BREAKDOWN", rows.length().toString() + " extracted rows")
                            for (index in 0 until rows.length()) {
                                val row = rows.optJSONObject(index) ?: continue
                                AText(row.optString("subject") + " · " + row.optString("score") + " / " + row.optString("maximum"), size = 10, color = c.ink2)
                            }
                            AText("Rank: " + parsed.optString("rank", "Not provided") + " · Percentile: " + parsed.optString("percentile", "Not provided") + "% · Questions: " + parsed.optString("totalQuestions", "Not provided"), size = 9, color = c.ink2)
                            val chapterRows = parsed.optJSONArray("chapters") ?: org.json.JSONArray()
                            val topicRows = parsed.optJSONArray("topics") ?: org.json.JSONArray()
                            AText("Chapter breakdowns: ${chapterRows.length()} · Topic breakdowns: ${topicRows.length()}", size = 8, color = c.muted)
                            AText(parsed.optString("analysisNotes"), size = 9, color = c.muted)
                            AText("Check the PDF against these values before applying them. Missing values remain unknown.", size = 9, color = c.ochre)
                            AtelierButton("Confirm & save results", modifier = Modifier.fillMaxWidth(), accent = true, onClick = {
                                runCatching { activity.applyTestPdfAnalysis(task.id, raw) }
                                    .onFailure { activity.showNotice(it.message ?: "Could not save analysis.") }
                            })
                        }
                    } else if (activity.pendingTestPdfBytes != null) {
                        AText("Selected file: " + (activity.pendingTestPdfName ?: "PDF"), size = 10, color = c.ink, weight = FontWeight.SemiBold)
                        AText("The PDF will be sent to your configured Gemini API provider. Free-tier Google requests may be used to improve Google products and may be reviewed by people. Redact your name, email and other personal details before sending.", size = 9, color = c.ochre)
                        AtelierButton("Send PDF to Gemini", modifier = Modifier.fillMaxWidth(), primary = true,
                            enabled = activity.pendingTestPdfBytes != null,
                            onClick = { activity.analyzePendingTestPdf() })
                    }
                    AtelierButton("Discard analysis", modifier = Modifier.fillMaxWidth(), onClick = { activity.discardTestPdfAnalysis() })
                }
            }
            AText("TEST RESULT TIME · NOTIFICATION", size = 9, color = c.ochre, family = Technical, weight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                AtelierButton("Result · $resultDate", modifier = Modifier.weight(1.2f), compact = true, onClick = { resultCalOpen = true })
                AtelierTimeField(resultTime, { resultTime = it }, "HH:mm (24h)", Modifier.weight(1f), allowClear = true, minMinute = if (task == null && resultDate == StudyPlanningStore.today(activity)) Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY)*60+it.get(Calendar.MINUTE)+1 } else null)
            }
            AText("When this time passes, Vigil sends a notification to record marks, accuracy & subject-wise scores.", size = 9, color = c.muted)
        }

        if (priorityOpen) AtelierDialog("Choose priority", onDismiss = { priorityOpen = false }) {
            listOf("3" to "High", "2" to "Medium", "1" to "Low").forEach { item ->
                AtelierButton(item.second, modifier = Modifier.fillMaxWidth(), compact = true, accent = priority == item.first, onClick = { priority = item.first; priorityOpen = false })
            }
        }
        if (calendarOpen) VigilCalendarDialog(date, StudyPlanningStore.today(activity), null, onDismiss = { calendarOpen = false }, onSelect = {
            date = it
            if (resultDate < it) resultDate = it
            calendarOpen = false
        }, logicalToday = StudyPlanningStore.today(activity))
        if (resultCalOpen) VigilCalendarDialog(resultDate, date, null, onDismiss = { resultCalOpen = false }, onSelect = { resultDate = it; resultCalOpen = false }, logicalToday = StudyPlanningStore.today(activity))
        Spacer(Modifier.height(7.dp))
        AtelierField(notes, { notes = it }, "Notes (optional)", singleLine = false)
        if (error.isNotBlank()) AText(error, size = 10, color = c.crimson, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(12.dp))
        AtelierButton(if (task == null) "Save task" else "Save changes", accent = true, onClick = {
            val mins = minutes.toIntOrNull()
            val prio = priority.toIntOrNull()
            val startMin = if (startTime.isBlank()) null else parseHm(startTime)
            val validDate = date.isBlank() || runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(date)
            }.getOrNull() != null
            val isTest = taskType == "test" || category == "test"
            val logicalToday = StudyPlanningStore.today(activity)
            val nowCalendar = Calendar.getInstance()
            val nowMinute = nowCalendar.get(Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(Calendar.MINUTE)
            val parsedResultMin = if (!isTest || resultTime.isBlank()) null else parseHm(resultTime)
            val parsedResultAt: Long? = if (isTest && parsedResultMin != null) {
                runCatching {
                    val d = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(resultDate) ?: return@runCatching null
                    Calendar.getInstance().apply {
                        time = d
                        set(Calendar.HOUR_OF_DAY, parsedResultMin / 60)
                        set(Calendar.MINUTE, parsedResultMin % 60)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }.getOrNull()
            } else null

            when {
                title.isBlank() -> error = "Enter a task title."
                mins == null || mins !in 1..1440 -> error = "Minutes must be between 1 and 1440."
                prio == null || prio !in 1..3 -> error = "Priority must be 1, 2 or 3."
                startTime.isNotBlank() && startMin == null -> error = "Start time must use 24h HH:mm format (e.g. 16:30)."
                !validDate -> error = "Use YYYY-MM-DD for the planned date."
                date < logicalToday -> error = "Tasks cannot be scheduled in the past."
                task == null && date == logicalToday && startMin != null && startMin <= nowMinute -> error = "Choose a start time later than the current time."
                isTest && (testScope !in listOf("full_syllabus", "full_chapter", "multi_chapter", "topic_wise")) -> error = "Choose a valid test coverage type."
                isTest && testScope != "full_syllabus" && selectedTestChapterIds.isEmpty() -> error = "Select at least one chapter for this test."
                isTest && testScope == "full_chapter" && selectedTestChapterIds.size != 1 -> error = "Full Chapter tests must contain exactly one chapter."
                isTest && testScope == "topic_wise" && selectedTestTopicIds.isEmpty() -> error = "Select at least one topic for a topic-wise test."
                isTest && testScope == "full_syllabus" && selectedTestChapterIds.isEmpty() -> error = "No syllabus chapters found for the selected class level(s). Check your Chapter Library."
                isTest && resultTime.isNotBlank() && parsedResultAt == null -> error = "Result time must use 24h HH:mm format (e.g. 20:00)."
                task == null && isTest && parsedResultAt != null && resultDate == logicalToday && parsedResultAt <= System.currentTimeMillis() -> error = "Choose a result time later than the current time."
                else -> {
                    if (parsedResultAt != null) activity.requestNotificationPermission()
                    onSave(
                        if (task == null) {
                            PlannerStore.newTask(
                                title = title,
                                subject = subject,
                                chapter = chosenChapter?.chapter ?: chapter,
                                category = category,
                                date = date,
                                minutes = mins,
                                priority = prio,
                                notes = notes,
                                chapterId = chosenChapter?.id,
                                topicId = chosenTopic?.id,
                                taskType = taskType,
                                plannedStartMinute = startMin,
                                testResultAt = parsedResultAt
                            ).copy(
                                subject = if (isTest) "General" else subject.trim().take(60),
                                testPlatform = if (isTest) testPlatform else "Manual",
                                testScope = if (isTest) testScope else "full_chapter",
                                testClassSelection = if (isTest && testScope == "full_syllabus") testClassSelection else "",
                                testChapterIds = if (isTest) selectedTestChapterIds.toList() else emptyList(),
                                testTopicIds = if (isTest) selectedTestTopicIds.toList() else emptyList()
                            )
                        } else {
                            task.copy(
                                title = title.trim().take(120),
                                subject = if (isTest) "General" else subject.trim().take(60),
                                chapter = chosenChapter?.chapter ?: chapter,
                                category = category,
                                plannedDate = date,
                                plannedMinutes = mins,
                                priority = prio,
                                notes = notes.trim().take(1000),
                                plannedStartMinute = startMin,
                                chapterId = chosenChapter?.id,
                                topicId = chosenTopic?.id,
                                taskType = taskType,
                                testResultAt = if (isTest) parsedResultAt else null,
                                testPlatform = if (isTest) testPlatform else "Manual",
                                testScope = if (isTest) testScope else "full_chapter",
                                testClassSelection = if (isTest && testScope == "full_syllabus") testClassSelection else "",
                                testChapterIds = if (isTest) selectedTestChapterIds.toList() else emptyList(),
                                testTopicIds = if (isTest) selectedTestTopicIds.toList() else emptyList()
                            )
                        }
                    )
                }
            }
        })
        Spacer(Modifier.height(6.dp))
        AtelierButton("Cancel", onClick = onDismiss)
    }
}

@Composable
private fun VigilCalendarDialog(
    selectedDate: String,
    firstAllowedDate: String?,
    lastAllowedDate: String?,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    logicalToday: String? = null
) {
    val c=LocalAtelier.current
    val parsed=runCatching{SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).apply{isLenient=false}.parse(selectedDate)}.getOrNull()
    val seed=Calendar.getInstance().apply{time=parsed?:Date()}
    var shownYear by remember{mutableIntStateOf(seed.get(Calendar.YEAR))}
    var shownMonth by remember{mutableIntStateOf(seed.get(Calendar.MONTH))}
    var pickerOpen by remember{mutableStateOf(false)}
    var yearBase by remember{mutableIntStateOf((seed.get(Calendar.YEAR)-1).coerceAtLeast(2000))}
    val month=Calendar.getInstance().apply{
        set(Calendar.YEAR,shownYear);set(Calendar.MONTH,shownMonth);set(Calendar.DAY_OF_MONTH,1)
        set(Calendar.HOUR_OF_DAY,12);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)
    }
    val firstWeekday=month.get(Calendar.DAY_OF_WEEK)-Calendar.SUNDAY
    val dayCount=month.getActualMaximum(Calendar.DAY_OF_MONTH)
    val weeks=((firstWeekday+dayCount+6)/7).coerceIn(4,6)
    val today=logicalToday ?: SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(Date())
    val monthNames=(0..11).map{m->SimpleDateFormat("MMM",Locale.getDefault()).format(Calendar.getInstance().apply{set(Calendar.MONTH,m);set(Calendar.DAY_OF_MONTH,1)}.time)}
    fun syncYearRange() {
        if(shownYear<yearBase)yearBase=shownYear
        if(shownYear>yearBase+7)yearBase=shownYear-7
        yearBase=yearBase.coerceIn(2000,2100)
    }
    fun moveMonth(delta:Int) {
        val next=Calendar.getInstance().apply{
            set(Calendar.YEAR,shownYear);set(Calendar.MONTH,shownMonth);set(Calendar.DAY_OF_MONTH,1);add(Calendar.MONTH,delta)
        }
        shownYear=next.get(Calendar.YEAR);shownMonth=next.get(Calendar.MONTH);syncYearRange()
    }
    fun dateKey(day:Int):String {
        val date=Calendar.getInstance().apply{
            set(Calendar.YEAR,shownYear);set(Calendar.MONTH,shownMonth);set(Calendar.DAY_OF_MONTH,day)
        }
        return SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(date.time)
    }
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(
            Modifier.widthIn(max=360.dp).fillMaxWidth(.90f).wrapContentHeight()
                .shadow(22.dp,RoundedCornerShape(20.dp))
                .background(c.surface,RoundedCornerShape(20.dp))
                .border(1.dp,c.borderStrong,RoundedCornerShape(20.dp))
                .padding(15.dp)
        ) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                AText("Choose date",Modifier.weight(1f),size=18,color=c.ink,weight=FontWeight.Bold,family=Editorial)
                Box(Modifier.size(30.dp).clip(CircleShape).background(c.surface2)
                    .border(1.dp,c.border,RoundedCornerShape(50)).clickable{onDismiss()},contentAlignment=Alignment.Center) {
                    AText("×",size=15,color=c.muted)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(c.surface2)
                    .border(1.dp,c.border,RoundedCornerShape(9.dp)).clickable{if(pickerOpen){shownYear=(shownYear-1).coerceAtLeast(2000);syncYearRange()}else moveMonth(-1)},contentAlignment=Alignment.Center) {
                    AText("‹",size=20,color=c.ink)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(c.surface2)
                    .border(1.dp,if(pickerOpen)c.accent else c.border,RoundedCornerShape(9.dp))
                    .clickable{pickerOpen=!pickerOpen;if(pickerOpen)syncYearRange()}
                    .padding(vertical=8.dp),contentAlignment=Alignment.Center) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        AText(SimpleDateFormat("MMMM",Locale.getDefault()).format(month.time)+" "+shownYear,
                            size=13,color=c.ink,weight=FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        AText(if(pickerOpen)"▴" else "▾",size=9,color=c.accent)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(c.surface2)
                    .border(1.dp,c.border,RoundedCornerShape(9.dp)).clickable{if(pickerOpen){shownYear=(shownYear+1).coerceAtMost(2100);syncYearRange()}else moveMonth(1)},contentAlignment=Alignment.Center) {
                    AText("›",size=20,color=c.ink)
                }
            }
            Spacer(Modifier.height(10.dp))
            if(pickerOpen) {
                AText("YEAR",size=9,color=c.muted,weight=FontWeight.Bold,family=Technical,tracking=.7f)
                Spacer(Modifier.height(5.dp))
                (0..1).forEach { rowIndex ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        (0..3).forEach { col ->
                            val year=yearBase+rowIndex*4+col
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(if(year==shownYear)c.accent else c.surface2)
                                .border(1.dp,if(year==shownYear)c.accent else c.border,RoundedCornerShape(8.dp))
                                .clickable{shownYear=year}.padding(vertical=8.dp),contentAlignment=Alignment.Center) {
                                AText(year.toString(),size=11,color=if(year==shownYear)Color.White else c.ink,weight=FontWeight.SemiBold)
                            }
                        }
                    }
                    if(rowIndex==0)Spacer(Modifier.height(5.dp))
                }
                Spacer(Modifier.height(10.dp))
                AText("MONTH",size=9,color=c.muted,weight=FontWeight.Bold,family=Technical,tracking=.7f)
                Spacer(Modifier.height(5.dp))
                (0..2).forEach { rowIndex ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        (0..3).forEach { col ->
                            val m=rowIndex*4+col
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(if(m==shownMonth)c.accent else c.surface2)
                                .border(1.dp,if(m==shownMonth)c.accent else c.border,RoundedCornerShape(8.dp))
                                .clickable{shownMonth=m;pickerOpen=false}.padding(vertical=8.dp),contentAlignment=Alignment.Center) {
                                AText(monthNames[m],size=11,color=if(m==shownMonth)Color.White else c.ink,weight=FontWeight.SemiBold)
                            }
                        }
                    }
                    if(rowIndex<2)Spacer(Modifier.height(5.dp))
                }
            } else {
                Row(Modifier.fillMaxWidth()) {
                    listOf("S","M","T","W","T","F","S").forEach { day ->
                        Box(Modifier.weight(1f).height(22.dp),contentAlignment=Alignment.Center) {
                            AText(day,size=9,color=c.muted,weight=FontWeight.Bold)
                        }
                    }
                }
                repeat(weeks) { week ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { col ->
                            val day=week*7+col+1-firstWeekday
                            if(day in 1..dayCount) {
                                val key=dateKey(day)
                                val allowed=(firstAllowedDate==null||key>=firstAllowedDate)&&(lastAllowedDate==null||key<=lastAllowedDate)
                                val chosen=selectedDate==key
                                val isToday=key==today
                                Box(Modifier.weight(1f).padding(2.dp).size(36.dp).clip(CircleShape)
                                    .background(if(chosen)c.accent else Color.Transparent)
                                    .border(if(chosen)0.dp else if(isToday)1.3.dp else .7.dp,
                                        if(chosen)c.accent else if(isToday)c.accent else c.border.copy(alpha=.65f),CircleShape)
                                    .clickable(enabled=allowed){onSelect(key)},contentAlignment=Alignment.Center) {
                                    AText(day.toString(),size=12,
                                        color=when{chosen->Color.White;!allowed->c.muted.copy(alpha=.35f);isToday->c.accent;else->c.ink},
                                        weight=if(chosen||isToday)FontWeight.Bold else FontWeight.Medium)
                                }
                            } else Spacer(Modifier.weight(1f).height(36.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.border.copy(alpha=.65f)))
            Spacer(Modifier.height(9.dp))
            AtelierButton("Cancel",modifier=Modifier.fillMaxWidth(),compact=true,onClick=onDismiss)
        }
    }
}

private data class SubjectScoreDraft(
    val subject: String,
    val score: String,
    val maximum: String,
    val correct: String,
    val incorrect: String,
    val skipped: String,
    val duration: String
)

@Composable
private fun MarksDialog(
    activity: MainActivity,
    task: StudyTask,
    onDismiss: () -> Unit,
    onSave: (StudyTask) -> Unit
) {
    val c = LocalAtelier.current
    var score by remember(task.id) { mutableStateOf(task.testScore?.toString() ?: "") }
    var maximum by remember(task.id) { mutableStateOf(task.testMaximum?.toString() ?: "") }
    var correct by remember(task.id) { mutableStateOf(task.correctAnswers?.toString() ?: "") }
    var incorrect by remember(task.id) { mutableStateOf(task.incorrectAnswers?.toString() ?: "") }
    var skipped by remember(task.id) { mutableStateOf(task.skippedQuestions?.toString() ?: "") }
    var duration by remember(task.id) { mutableStateOf(task.testDurationMinutes?.toString() ?: "") }
    var rank by remember(task.id) { mutableStateOf(task.testRank?.toString() ?: "") }
    var percentile by remember(task.id) { mutableStateOf(task.testPercentile?.toString() ?: "") }
    var totalQuestions by remember(task.id) { mutableStateOf(task.testTotalQuestions?.toString() ?: "") }
    var testNotes by remember(task.id) { mutableStateOf(task.testNotes) }
    var subjects by remember(task.id) {
        mutableStateOf(
            task.subjectResults.map {
                SubjectScoreDraft(
                    subject = it.subject,
                    score = it.score.toString(),
                    maximum = it.maximum.toString(),
                    correct = it.correct?.toString() ?: "",
                    incorrect = it.incorrect?.toString() ?: "",
                    skipped = it.skipped?.toString() ?: "",
                    duration = it.durationMinutes?.toString() ?: ""
                )
            }
        )
    }
    var jsonOpen by remember(task.id) { mutableStateOf(false) }
    var rawJson by remember(task.id) { mutableStateOf("") }
    var error by remember(task.id) { mutableStateOf("") }

    fun addSubjectRow(name: String) {
        subjects = subjects + SubjectScoreDraft(name, "", "100", "", "", "", "")
    }

    AtelierDialog("Record test result", onDismiss) {
        AText(task.title, size = 12, color = c.muted)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AtelierField(score, { score = it }, "Total marks", Modifier.weight(1f), keyboard = KeyboardType.Decimal)
            AtelierField(maximum, { maximum = it }, "Max marks", Modifier.weight(1f), keyboard = KeyboardType.Decimal)
        }
        Spacer(Modifier.height(9.dp))
        AText("TOTAL QUESTION BREAKDOWN · OPTIONAL", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AtelierField(correct, { correct = it.filter(Char::isDigit).take(4) }, "Correct", Modifier.weight(1f), keyboard = KeyboardType.Number)
            AtelierField(incorrect, { incorrect = it.filter(Char::isDigit).take(4) }, "Incorrect", Modifier.weight(1f), keyboard = KeyboardType.Number)
            AtelierField(skipped, { skipped = it.filter(Char::isDigit).take(4) }, "Skipped", Modifier.weight(1f), keyboard = KeyboardType.Number)
        }
        Spacer(Modifier.height(6.dp))
        AtelierField(duration, { duration = it.filter(Char::isDigit).take(4) }, "Total duration in minutes (optional)", keyboard = KeyboardType.Number)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AtelierField(rank, { rank = it.filter(Char::isDigit).take(9) }, "Rank (optional)", Modifier.weight(1f), keyboard = KeyboardType.Number)
            AtelierField(percentile, { percentile = it.filter { ch -> ch.isDigit() || ch == '.' }.take(7) }, "Percentile %", Modifier.weight(1f), keyboard = KeyboardType.Decimal)
        }
        AtelierField(totalQuestions, { totalQuestions = it.filter(Char::isDigit).take(5) }, "Total questions (optional)", keyboard = KeyboardType.Number)
        Spacer(Modifier.height(6.dp))
        AtelierField(testNotes, { testNotes = it }, "Analysis / mistake notes (optional)", singleLine = false)

        Spacer(Modifier.height(10.dp))
        AText("SUBJECT-WISE BREAKDOWN · OPTIONAL", size = 9, color = c.accent, family = Technical, weight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Physics", "Chemistry", "Maths", "Custom").forEach { preset ->
                AtelierButton("+ $preset", compact = true, onClick = { addSubjectRow(if (preset == "Custom") "" else preset) })
            }
        }
        if (subjects.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            subjects.forEachIndexed { idx, row ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 7.dp)
                        .background(c.surface2, RoundedCornerShape(10.dp))
                        .border(1.dp, c.border, RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AtelierField(row.subject, { v -> subjects = subjects.toMutableList().also { it[idx] = row.copy(subject = v) } }, "Subject", Modifier.weight(1f))
                        AText("×", size = 18, color = c.crimson, modifier = Modifier.clickable {
                            subjects = subjects.toMutableList().also { it.removeAt(idx) }
                        }.padding(4.dp))
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        AtelierField(row.score, { v -> subjects = subjects.toMutableList().also { it[idx] = row.copy(score = v) } }, "Marks", Modifier.weight(1f), keyboard = KeyboardType.Decimal)
                        AtelierField(row.maximum, { v -> subjects = subjects.toMutableList().also { it[idx] = row.copy(maximum = v) } }, "Max", Modifier.weight(1f), keyboard = KeyboardType.Decimal)
                        AtelierField(row.duration, { v -> subjects = subjects.toMutableList().also { it[idx] = row.copy(duration = v.filter(Char::isDigit).take(4)) } }, "Min", Modifier.weight(0.8f), keyboard = KeyboardType.Number)
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        AtelierField(row.correct, { v -> subjects = subjects.toMutableList().also { it[idx] = row.copy(correct = v.filter(Char::isDigit).take(4)) } }, "✓ Cor", Modifier.weight(1f), keyboard = KeyboardType.Number)
                        AtelierField(row.incorrect, { v -> subjects = subjects.toMutableList().also { it[idx] = row.copy(incorrect = v.filter(Char::isDigit).take(4)) } }, "✕ Inc", Modifier.weight(1f), keyboard = KeyboardType.Number)
                        AtelierField(row.skipped, { v -> subjects = subjects.toMutableList().also { it[idx] = row.copy(skipped = v.filter(Char::isDigit).take(4)) } }, "– Skp", Modifier.weight(1f), keyboard = KeyboardType.Number)
                    }
                }
            }
            AtelierButton("Sum subjects → totals", modifier = Modifier.fillMaxWidth(), compact = true, onClick = {
                val parsedScores = subjects.mapNotNull { it.score.toDoubleOrNull() }
                val parsedMaxes = subjects.mapNotNull { it.maximum.toDoubleOrNull() }
                if (parsedScores.size == subjects.size && parsedMaxes.size == subjects.size) {
                    score = parsedScores.sum().toString()
                    maximum = parsedMaxes.sum().toString()
                }
                val cs = subjects.mapNotNull { it.correct.toIntOrNull() }
                val ins = subjects.mapNotNull { it.incorrect.toIntOrNull() }
                val sks = subjects.mapNotNull { it.skipped.toIntOrNull() }
                if (cs.size == subjects.size && ins.size == subjects.size && sks.size == subjects.size) {
                    correct = cs.sum().toString()
                    incorrect = ins.sum().toString()
                    skipped = sks.sum().toString()
                }
                val ds = subjects.mapNotNull { it.duration.toIntOrNull() }
                if (ds.size == subjects.size) duration = ds.sum().toString()
            })
        }

        Spacer(Modifier.height(8.dp))
        AtelierButton(if (jsonOpen) "Hide JSON schema / import" else "JSON schema (${PlannerStore.TEST_RESULT_SCHEMA})", modifier = Modifier.fillMaxWidth(), compact = true, onClick = { jsonOpen = !jsonOpen })
        if (jsonOpen) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AtelierButton("Copy schema", modifier = Modifier.weight(1f), compact = true, onClick = {
                    activity.copyText("Vigil test result schema", PlannerStore.testResultSchemaDoc())
                })
                AtelierButton("Copy this JSON", modifier = Modifier.weight(1f), compact = true, onClick = {
                    activity.copyText("Vigil test result JSON", PlannerStore.exportTestResultJson(task))
                })
            }
            Spacer(Modifier.height(6.dp))
            AtelierField(rawJson, { rawJson = it; error = "" }, "Paste vigil.test-result.v1 JSON here", singleLine = false)
            Spacer(Modifier.height(5.dp))
            AtelierButton("Apply test JSON", modifier = Modifier.fillMaxWidth(), compact = true, accent = true, onClick = {
                runCatching { PlannerStore.applyTestResultJson(activity, rawJson, task.id) }
                    .onSuccess { count ->
                        activity.refreshUi()
                        activity.showNotice("Updated $count test result(s) from JSON.")
                        onDismiss()
                    }
                    .onFailure { error = it.message ?: "Invalid test result JSON." }
            })
        }

        if (error.isNotBlank()) AText(error, size = 10, color = c.crimson, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(12.dp))
        AtelierButton("Save marks", accent = true, onClick = {
            val parsedRank = if (rank.isBlank()) null else rank.toIntOrNull()
            val parsedPercentile = if (percentile.isBlank()) null else percentile.toDoubleOrNull()
            val parsedTotalQuestions = if (totalQuestions.isBlank()) null else totalQuestions.toIntOrNull()
            val builtSubjects = ArrayList<SubjectTestResult>()
            var subjErr = ""
            subjects.forEachIndexed { idx, row ->
                if (subjErr.isBlank()) {
                    val sName = row.subject.trim()
                    val sGot = row.score.toDoubleOrNull()
                    val sMax = row.maximum.toDoubleOrNull()
                    val sCounts = listOf(row.correct, row.incorrect, row.skipped)
                    val sSupplied = sCounts.any { it.isNotBlank() }
                    val sParsed = sCounts.map { if (it.isBlank()) null else it.toIntOrNull() }
                    val sDur = if (row.duration.isBlank()) null else row.duration.toIntOrNull()
                    when {
                        sName.isBlank() -> subjErr = "Subject row ${idx + 1}: enter a subject name."
                        sGot == null || sMax == null || sMax <= 0 || sGot < 0 || sGot > sMax ->
                            subjErr = "$sName: enter valid marks (0 to max)."
                        sSupplied && sParsed.any { it == null || it < 0 } ->
                            subjErr = "$sName: enter correct, incorrect and skipped together."
                        row.duration.isNotBlank() && (sDur == null || sDur !in 1..1440) ->
                            subjErr = "$sName: duration must be 1–1440 min."
                        else -> builtSubjects += SubjectTestResult(sName, sGot, sMax, sParsed[0], sParsed[1], sParsed[2], sDur)
                    }
                }
            }
            if (subjErr.isNotBlank()) {
                error = subjErr
            } else {
                val got = score.toDoubleOrNull() ?: if (builtSubjects.isNotEmpty() && score.isBlank() && maximum.isBlank()) builtSubjects.sumOf { it.score } else null
                val total = maximum.toDoubleOrNull() ?: if (builtSubjects.isNotEmpty() && score.isBlank() && maximum.isBlank()) builtSubjects.sumOf { it.maximum } else null
                val counts = listOf(correct, incorrect, skipped)
                val supplied = counts.any { it.isNotBlank() }
                val parsedCounts = counts.map { if (it.isBlank()) null else it.toIntOrNull() }
                val finalCor = if (!supplied && builtSubjects.isNotEmpty() && builtSubjects.all { it.correct != null && it.incorrect != null && it.skipped != null })
                    builtSubjects.sumOf { it.correct!! } else parsedCounts[0]
                val finalInc = if (!supplied && builtSubjects.isNotEmpty() && builtSubjects.all { it.correct != null && it.incorrect != null && it.skipped != null })
                    builtSubjects.sumOf { it.incorrect!! } else parsedCounts[1]
                val finalSkp = if (!supplied && builtSubjects.isNotEmpty() && builtSubjects.all { it.correct != null && it.incorrect != null && it.skipped != null })
                    builtSubjects.sumOf { it.skipped!! } else parsedCounts[2]
                val mins = if (duration.isBlank()) {
                    if (builtSubjects.isNotEmpty() && builtSubjects.all { it.durationMinutes != null }) builtSubjects.sumOf { it.durationMinutes!! } else null
                } else duration.toIntOrNull()

                when {
                    got == null || total == null || total <= 0 || got < 0 || got > total ->
                        error = "Enter valid marks; obtained marks cannot exceed the maximum."
                    supplied && parsedCounts.any { it == null || it < 0 } ->
                        error = "Enter valid non-negative correct, incorrect and skipped counts together."
                    duration.isNotBlank() && (mins == null || mins !in 1..1440) ->
                        error = "Duration must be between 1 and 1440 minutes."
                    rank.isNotBlank() && (parsedRank == null || parsedRank <= 0) ->
                        error = "Rank must be a positive whole number."
                    percentile.isNotBlank() && (parsedPercentile == null || parsedPercentile !in 0.0..100.0) ->
                        error = "Percentile must be between 0 and 100."
                    totalQuestions.isNotBlank() && (parsedTotalQuestions == null || parsedTotalQuestions <= 0) ->
                        error = "Total questions must be a positive whole number."
                    else -> onSave(
                        task.copy(
                            testScore = got,
                            testMaximum = total,
                            correctAnswers = finalCor,
                            incorrectAnswers = finalInc,
                            skippedQuestions = finalSkp,
                            testDurationMinutes = mins,
                            subjectResults = builtSubjects,
                            testNotes = testNotes.trim().take(1000),
                            testRank = parsedRank,
                            testPercentile = parsedPercentile,
                            testTotalQuestions = parsedTotalQuestions
                        )
                    )
                }
            }
        })
    }
}

@Composable
private fun ConfirmDialog(title: String, message: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    AtelierDialog(title, onDismiss) {
        AText(message, size = 12, color = c.muted)
        Spacer(Modifier.height(14.dp))
        AtelierButton(confirm, accent = true, onClick = onConfirm)
        Spacer(Modifier.height(7.dp))
        AtelierButton("Cancel", onClick = onDismiss)
    }
}

@Composable
private fun LockDateDialog(current: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    val minimum = remember { minimumLockDate(current) }
    var value by remember {
        mutableStateOf(if (current > 0) SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(current)) else SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(minimum)))
    }
    var error by remember { mutableStateOf("") }
    var calendarOpen by remember { mutableStateOf(false) }
    val earliestAllowed = SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(Date(maxOf(minimum,current)))
    AtelierDialog("Set / extend lock date", onDismiss) {
        AText("Choose a date. The existing lock can only be extended, never shortened.", size = 11, color = c.muted)
        Spacer(Modifier.height(10.dp))
        AtelierButton("Choose date · "+value,modifier=Modifier.fillMaxWidth(),onClick={calendarOpen=true})
        if(calendarOpen) VigilCalendarDialog(value,earliestAllowed,null,onDismiss={calendarOpen=false},onSelect={value=it;error="";calendarOpen=false})
        if (error.isNotBlank()) AText(error, size = 10, color = c.crimson, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(12.dp))
        AtelierButton("Save lock date", accent = true, onClick = {
            val parsed = runCatching {
                SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false }.parse(value)?.time
            }.getOrNull()
            if (parsed == null) error = "Enter a valid date in YYYY-MM-DD format."
            else {
                val dayEnd = Calendar.getInstance().apply {
                    timeInMillis = parsed
                    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                }.timeInMillis
                if (dayEnd < minimum || (current > 0 && dayEnd < current)) error = "The lock date can only be extended."
                else onSave(dayEnd)
            }
        })
    }
}

private fun minimumLockDate(current: Long): Long {
    val now = Calendar.getInstance()
    val min = Calendar.getInstance().apply {
        set(Calendar.MONTH, Calendar.JANUARY)
        set(Calendar.DAY_OF_MONTH, 22)
        if (now.get(Calendar.MONTH) > Calendar.JANUARY ||
            (now.get(Calendar.MONTH) == Calendar.JANUARY && now.get(Calendar.DAY_OF_MONTH) > 22)
        ) add(Calendar.YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    return maxOf(min.timeInMillis, current)
}

@Composable
private fun SiteDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var domain by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AtelierDialog("Add blocked website", onDismiss) {
        AText("Built-in blocked sites and approved study sites cannot be changed here.", size = 11, color = c.muted)
        Spacer(Modifier.height(10.dp))
        AtelierField(domain, { domain = it; error = "" }, "example.com")
        Spacer(Modifier.height(7.dp))
        AtelierField(name, { name = it }, "Display name (optional)")
        if (error.isNotBlank()) AText(error, size = 10, color = c.crimson)
        Spacer(Modifier.height(12.dp))
        AtelierButton("Add website", accent = true, onClick = {
            val clean = domain.trim().lowercase(Locale.ROOT).removePrefix("https://").removePrefix("http://").removePrefix("www.").substringBefore('/')
            if (clean.isBlank() || !clean.contains('.')) error = "Enter a valid domain such as example.com."
            else onSave(clean, name.trim())
        })
    }
}

@Composable
private fun TierDialog(activity: MainActivity, onDismiss: () -> Unit) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<AppPolicy.Entry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var rotation by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        loading = true
        apps = withContext(Dispatchers.IO) { activity.installedApps() }
        loading = false
    }
    LaunchedEffect(loading) {
        while (loading) {
            rotation = (rotation + 24f) % 360f
            delay(45L)
        }
    }

    AtelierDialog("Manage App Tiers", onDismiss) {
        AText("Choose a tier for each installed launchable app.", size = 11, color = c.muted)
        Spacer(Modifier.height(9.dp))
        AtelierField(query, { query = it }, "Search installed apps")
        Spacer(Modifier.height(8.dp))
        if (loading) {
            Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(34.dp)) {
                    drawArc(c.surface2, 0f, 360f, false, style = Stroke(3.dp.toPx()))
                    drawArc(c.accent, rotation, 105f, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
                Spacer(Modifier.height(12.dp))
                AText("Loading installed apps…", size = 11, color = c.muted)
            }
        } else {
            val filtered = apps.filter { it.label.contains(query, true) || it.pkg.contains(query, true) }
            if (filtered.isEmpty()) EmptyCard("No matching apps", "Try a different app name or package.")
            filtered.forEach { entry ->
                Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                    AText(entry.label, size = 12, color = c.ink, weight = FontWeight.SemiBold)
                    AText(entry.pkg, size = 8, color = c.muted, family = Technical, maxLines = 1)
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Free", "T1", "T2", "T3").forEachIndexed { tier, label ->
                            val selected = entry.tier == tier
                            Box(Modifier.weight(1f).background(if (selected) c.accentSoft else c.surface2, RoundedCornerShape(8.dp))
                                .border(1.dp, if (selected) c.accent else c.border, RoundedCornerShape(8.dp))
                                .clickable {
                                    activity.setAppTier(entry.copy(tier = tier))
                                    apps = apps.map { if (it.pkg == entry.pkg) it.copy(tier = tier) else it }
                                }.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                AText(label, size = 9, color = if (selected) c.accent else c.ink2, weight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        AtelierButton("Done", primary = true, onClick = onDismiss)
    }
}


@Composable
fun StudyBrowserScreen(
    web: WebView,
    initialUrl: String,
    isLoading: Boolean,
    onAddressChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalAtelier.current
    var currentAddress by remember { mutableStateOf(initialUrl) }
    LaunchedEffect(initialUrl) { currentAddress = initialUrl }
    LaunchedEffect(currentAddress) { onAddressChange(currentAddress) }
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxWidth().background(c.elevated).padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AText("‹", size = 27, color = c.accent,
                    modifier = Modifier.clickable { onBack() }.padding(end = 12.dp))
                Column(Modifier.weight(1f)) {
                    AText("STUDY SPACE", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold, tracking = 1f)
                    AText("YouTube", size = 24, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
                }
                AtelierButton("↻", modifier = Modifier.width(42.dp), compact = true, onClick = onRefresh)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(12.dp))
                    .border(1.dp, c.border, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AText("●", size = 9, color = c.sage)
                Spacer(Modifier.width(8.dp))
                AText(currentAddress.ifBlank { "https://www.youtube.com" }, modifier = Modifier.weight(1f),
                    size = 10, color = c.ink2, family = Technical, maxLines = 1)
                AText("LOCKED", size = 8, color = c.sage, weight = FontWeight.Bold, family = Technical)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(factory = { web }, modifier = Modifier.fillMaxSize())
            if (isLoading) {
                Box(
                    Modifier.fillMaxSize().background(c.bg.copy(alpha = .88f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val spin = rememberInfiniteTransition(label = "youtube-loading")
                        val angle by spin.animateFloat(
                            initialValue = 0f, targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing)),
                            label = "youtube-loading-angle"
                        )
                        Canvas(Modifier.size(30.dp)) {
                            drawArc(
                                color = c.accent, startAngle = angle, sweepAngle = 270f,
                                useCenter = false,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        AText("Loading YouTube…", size = 11, color = c.muted, weight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
fun BlockedSiteScreen(domain: String, onBrowser: () -> Unit, onClose: () -> Unit) {
    val c = LocalAtelier.current
    Column(
        Modifier.fillMaxSize().background(c.bg).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size(74.dp).background(c.accentSoft, CircleShape).border(1.dp, c.accent.copy(alpha = .3f), CircleShape), contentAlignment = Alignment.Center) {
            AText("×", size = 42, color = c.accent, family = Editorial)
        }
        Spacer(Modifier.height(22.dp))
        AtelierStamp("Vigil restriction", "accent")
        AText("This site is blocked.", size = 29, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, align = TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
        AText(if (domain.isBlank()) "This destination is on your distraction blocklist." else "$domain is on your distraction blocklist.", size = 12, color = c.muted, align = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(24.dp))
        AtelierCard {
            AText("Return to your study space", size = 15, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
            AText("The restriction is part of the focus rules configured on this device.", size = 11, color = c.muted)
            Spacer(Modifier.height(12.dp))
            AtelierButton("Open Vigil browser", accent = true, onClick = onBrowser)
            Spacer(Modifier.height(7.dp))
            AtelierButton("Close", onClick = onClose)
        }
    }
}

data class GateUiOption(val label: String, val penalty: Int)
data class GateUiLayer(val type: String, val text: String, val options: List<GateUiOption>)

@Composable
fun GateScreen(
    tier: Int,
    targetDate: Long,
    targetText: String,
    daysRemaining: Int?,
    layer: GateUiLayer?,
    layerIndex: Int,
    layerCount: Int,
    pauseSeconds: Int,
    pauseLabel: String,
    status: String,
    typed: String,
    speechVerified: Boolean,
    canContinue: Boolean,
    onChoice: (Int) -> Unit,
    onTypedChange: (String) -> Unit,
    onVerify: () -> Unit,
    onListen: () -> Unit,
    onNext: () -> Unit,
    onReturn: () -> Unit
) {
    val c = LocalAtelier.current
    Column(Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).background(c.ink, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                AText("V", size = 18, color = c.bg, family = Editorial, weight = FontWeight.Bold)
            }
            Spacer(Modifier.width(9.dp))
            AText("VIGIL  /  FOCUS GATE", size = 10, color = c.muted, family = Technical, weight = FontWeight.Bold, tracking = 1f)
        }
        Spacer(Modifier.height(25.dp))
        when (tier) {
            1 -> {
                AtelierStamp("Tier 1 · Quick pause", "ochre")
                AText("Name your purpose.", size = 31, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                AText("Choose the reason you are opening this app. Access lasts up to 10 minutes.", size = 12, color = c.muted)
                Spacer(Modifier.height(18.dp))
                listOf(
                    "I need to complete one specific task." to "A clear task, then back to study.",
                    "I am checking something necessary." to "A short, intentional visit.",
                    "I am bored or avoiding my planned work." to "Pause and return to the next planned task."
                ).forEachIndexed { index, item ->
                    AtelierCard(modifier = Modifier.clickable { onChoice(index) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(30.dp).background(c.surface2, CircleShape), contentAlignment = Alignment.Center) {
                                AText((index + 1).toString(), size = 12, color = c.accent, family = Technical, weight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                AText(item.first, size = 13, color = c.ink, weight = FontWeight.SemiBold)
                                AText(item.second, size = 10, color = c.muted)
                            }
                            AText("›", size = 21, color = c.accent)
                        }
                    }
                }
                AtelierButton("Return to study", onClick = onReturn)
            }
            3 -> {
                AtelierStamp("Tier 3 · Locked", "crimson")
                AText("Not yet.", size = 40, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
                AText("This app remains blocked until your selected lock date.", size = 12, color = c.muted)
                Spacer(Modifier.height(24.dp))
                AtelierCard {
                    AText("LOCK DATE", size = 9, color = c.muted, family = Technical, weight = FontWeight.Bold)
                    AText(targetText, size = 23, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
                    AText(daysRemaining?.let { "$it days remaining" } ?: "No lock date configured", size = 11, color = c.accent)
                }
                AtelierButton("Return to home", accent = true, onClick = onReturn)
            }
            else -> {
                AtelierStamp("Tier 2 · 30-layer focus check", "ochre")
                AText("A moment of intention.", size = 29, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                AText("Read the statement or question aloud. A 70% word match is required before the reflection pause.", size = 11, color = c.muted)
                Spacer(Modifier.height(18.dp))
                AtelierCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AText("LAYER ${layerIndex + 1} / $layerCount", modifier = Modifier.weight(1f), size = 10, color = c.accent, family = Technical, weight = FontWeight.Bold)
                        AText("PAUSE ${pauseSeconds}s", size = 9, color = c.muted, family = Technical)
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(layerCount.coerceAtMost(30)) { i ->
                            Box(Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(2.dp)).background(if (i <= layerIndex) c.accent else c.surface2))
                        }
                    }
                    AText(layer?.text.orEmpty(), size = 19, color = c.ink, family = Editorial, weight = FontWeight.Medium, modifier = Modifier.padding(vertical = 22.dp))
                    AtelierButton("Read aloud", accent = true, onClick = onListen)
                    Spacer(Modifier.height(7.dp))
                    AtelierField(typed, onTypedChange, "Speech fallback · type the displayed text", singleLine = false)
                    Spacer(Modifier.height(7.dp))
                    AtelierButton("Check typed text", onClick = onVerify)
                    Spacer(Modifier.height(9.dp))
                    AText(status, size = 11, color = if (speechVerified) c.sage else c.muted)
                    if (layer?.type == "question" && layer.options.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        AText("Choose the answer closest to the truth:", size = 11, color = c.ink2, weight = FontWeight.SemiBold)
                        layer.options.forEach { option ->
                            Spacer(Modifier.height(6.dp))
                            AtelierButton(option.label, modifier = Modifier.fillMaxWidth(), compact = true, onClick = { onChoice(option.penalty) })
                        }
                    }
                    if (pauseLabel.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        AtelierStamp(pauseLabel, if (canContinue) "sage" else "ochre")
                    }
                    Spacer(Modifier.height(12.dp))
                    AtelierButton("Next layer", accent = true, enabled = canContinue, onClick = onNext)
                    if (!canContinue) AText("Complete the voice/text check and reflection pause to continue.", size = 9, color = c.muted, modifier = Modifier.padding(top = 6.dp))
                }
                AtelierButton("Return to study", onClick = onReturn)
            }
        }
    }
}


@Composable
fun CooldownScreen(targetPackage: String, tier: Int, onReturn: () -> Unit) {
    val c = LocalAtelier.current
    val context = LocalContext.current
    var remaining by remember(targetPackage) {
        mutableLongStateOf(TierSessionManager.remainingMs(
            context, targetPackage, tier, SystemClock.elapsedRealtime()
        ))
    }
    LaunchedEffect(targetPackage) {
        while (true) {
            remaining = TierSessionManager.remainingMs(
                context, targetPackage, tier, SystemClock.elapsedRealtime()
            )
            delay(1000L)
        }
    }
    Column(
        Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(22.dp),
        verticalArrangement = Arrangement.Center
    ) {
        AtelierCard {
            AtelierStamp("Required recovery break", "ochre")
            AText("Let your attention recover.", size = 25, color = c.ink,
                family = Editorial, weight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp))
            AText(
                "This app's allowance is replenishing while it stays closed. Every second away restores four seconds of access. You can return as soon as some time is available.",
                size = 12, color = c.muted, modifier = Modifier.padding(top = 8.dp)
            )
            Spacer(Modifier.height(16.dp))
            AText("AVAILABLE ACCESS", size = 9, color = c.muted,
                family = Technical, weight = FontWeight.Bold)
            AText(formatDuration(remaining), size = 34, color = c.accent,
                family = Editorial, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            AtelierButton("Return to app", accent = true, enabled = remaining > 0L) {
                onReturn()
            }
            AText("Selected allowance: ${TierSessionManager.durationMinutes(context, tier)} minutes · 25% recovery ratio",
                size = 9, color = c.muted, modifier = Modifier.padding(top = 8.dp))
        }
    }
}


@Composable
private fun AiKnowledgeSettingsCard(activity: MainActivity) {
    val c = LocalAtelier.current
    AtelierCard(compact = true) {
        SectionTitle("BUNDLED AI KNOWLEDGE", "Reference documents are included in the installed app.")
        AText("LOCAL MARKDOWN LIBRARY · OFFLINE ACCESS", size = 8, color = c.muted, family = Technical)
        AText("Tier 1 instructions are attached to every AI request. Tier 2 reference files are loaded from app assets only when the model requests them.", size = 10, color = c.muted)
        Spacer(Modifier.height(6.dp))
        AText("No Hugging Face account, repository URL, download, cache or external knowledge connection is required. Knowledge documents contain app-wide schemas, syllabus references and architecture rules—not personal study records.", size = 9, color = c.muted)
        Spacer(Modifier.height(6.dp))
        AText("Four automation-specific Markdown prompts are bundled separately for Daily, Next-Day Plan, Weekly and Monthly runs.", size = 9, color = c.muted)
    }
}
@Composable
private fun ProviderSettingsCard(
    activity: MainActivity,
    type: Int,
    heading: String,
    detail: String,
    keyUrl: String,
    keyHint: String
) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var accounts by remember(type, activity.settingsRevision) {
        mutableStateOf(VigilSettingsStore.providerAccounts(activity, type).ifEmpty {
            listOf(
                ProviderAccount(
                    name = if (type == 1) "Google AI Studio · High tier" else "Groq · Low tier",
                    endpoint = VigilSettingsStore.defaultEndpoint(type),
                    model = if (type == 1) "gemini-4-hydrogen" else "openai/gpt-oss-120b"
                )
            )
        })
    }
    AtelierCard(compact = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AText(heading, size = 10, color = c.accent, family = Technical, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (keyUrl.isNotBlank()) AText("KEY GUIDE", size = 8, color = c.accent, weight = FontWeight.Bold,
                modifier = Modifier.clickable { activity.openExternal(keyUrl) }.padding(5.dp))
        }
        AText(detail, size = 10, color = c.muted, modifier = Modifier.padding(bottom = 8.dp))
        AText(
            if (type == 1) "Suggested default: Gemini 4 Hydrogen for deep analysis and PDF extraction."
            else "Suggested default: Groq GPT-OSS 120B for chat. Check your provider's current free quota and terms.",
            size = 9, color = c.ochre
        )
        AText("UP TO 10 INDEPENDENT PROVIDERS · EACH HAS ITS OWN MODEL + KEY", size = 8, color = c.muted, family = Technical)
        accounts.forEachIndexed { index, account ->
            Spacer(Modifier.height(10.dp))
            AtelierCard(compact = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AText("PROVIDER ${index + 1}", size = 9, color = c.accent, family = Technical, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (accounts.size > 1) {
                        AText("REMOVE", size = 8, color = c.muted, modifier = Modifier.clickable {
                            accounts = accounts.toMutableList().also { it.removeAt(index) }
                        }.padding(5.dp))
                    }
                }
                val providerChoices = listOf(
                    "Google AI Studio" to ("https://generativelanguage.googleapis.com/v1beta" to listOf("gemini-helium", "gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.6-flash", "gemma-4")),
                    "OpenRouter" to ("https://openrouter.ai/api/v1" to listOf("deepseek/deepseek-v4.1-flash:free", "nvidia/nemotron-3-ultra:free", "nvidia/nemotron-3.5-super-vl:free")),
                    "NVIDIA NIM" to ("https://integrate.api.nvidia.com/v1" to listOf("deepseek-ai/deepseek-v4", "moonshotai/kimi-k3.1-pro", "nvidia/nemotron-3-ultra")),
                    "Groq" to ("https://api.groq.com/openai/v1" to listOf("qwen/qwen3.8-27b", "openai/gpt-oss-120b", "openai/gpt-oss-20b")),
                    "SambaNova" to ("https://api.sambanova.ai/v1" to listOf("deepseek-v3.12", "google/gemma-4-31b", "meta-llama/llama-3.3-70b-instruct")),
                    "Cloudflare Workers AI" to ("https://api.cloudflare.com/client/v4/accounts/YOUR_ACCOUNT_ID/ai/v1" to listOf("@cf/meta/llama-4-scout-17b-16e-instruct", "@cf/qwen/qwen3-30b-a3b-fp8", "@cf/google/gemma-4-31b-it")),
                    "Cohere" to ("https://api.cohere.com" to listOf("command-a-plus", "north-mini-code")),
                    "Custom OpenAI-compatible" to ("https://provider.example/v1" to listOf(account.model.ifBlank { "Enter model ID manually" }))
                )
                val selectedProvider = providerChoices.firstOrNull { it.second.first == account.endpoint }
                    ?.first ?: "Custom OpenAI-compatible"
                val providerQuotaNote = when (selectedProvider) {
                    "Google AI Studio" -> "Gemini Helium · AA Index v5.1 55 xhigh / 50 high · BenchLM 85.0; Gemini 4 Hydrogen · AA Index 51 xhigh / 47 high · BenchLM 78.8; Gemini 3.8/3.6 Flash, Gemma 4 · BenchLM 67.8. Project-based limits · no card."
                    "OpenRouter" -> "DeepSeek V4.1 Flash · AA Index 40 max / 38 · BenchLM 78.8; Nemotron 3 Ultra / 3.5 Super VL. Shared 20 RPM / 50 RPD (up to 1,000 RPD after $10 credit) · no card."
                    "NVIDIA NIM" -> "DeepSeek V4, Kimi K3.1 Pro · AA Index 43 · BenchLM 70.1, Nemotron. Trial credits: about 40 RPM across 82 models · phone verification."
                    "Groq" -> "Qwen 3.8 27B · BenchLM 53.5; GPT-OSS 120B/20B · BenchLM 37.4. 30 RPM, 1,000 RPD, 8K TPM, 200K TPD · no card."
                    "SambaNova" -> "DeepSeek V3.12, Gemma 4 31B, Llama 3.3 70B. 20 RPD per model · 1M context · no card."
                    "Cloudflare Workers AI" -> "Llama 4 Scout, Qwen, Gemma. 10,000 Neurons/day (about 100–500 requests) · account ID required · no card."
                    "Cohere" -> "Command A+ / North Mini Code · AA 6/3. Trial key: about 1,000 calls/month · no card."
                    else -> "Provider limits change; verify the current console."
                }
                AText(providerQuotaNote, size = 8, color = c.ochre)
                AText("1 · Choose provider", size = 9, color = c.muted, family = Technical)
                ProviderChoiceField(selectedProvider, providerChoices.map { it.first }) { selected ->
                    val choice = providerChoices.first { it.first == selected }
                    val nextModel = choice.second.second.firstOrNull().orEmpty()
                    accounts = accounts.toMutableList().also {
                        it[index] = account.copy(name = selected, endpoint = choice.second.first, model = nextModel)
                    }
                }
                Spacer(Modifier.height(6.dp))
                AText("2 · Choose an offered free-tier model", size = 9, color = c.muted, family = Technical)
                val modelChoices = providerChoices.first { it.first == selectedProvider }.second.second
                ProviderChoiceField(account.model.ifBlank { "Select model" }, modelChoices + "Custom model ID") { selected ->
                    accounts = accounts.toMutableList().also {
                        it[index] = account.copy(model = if (selected == "Custom model ID") "" else selected)
                    }
                }
                if (account.model.isBlank() || account.model !in modelChoices) {
                    Spacer(Modifier.height(5.dp))
                    AtelierField(account.model, { value -> accounts = accounts.toMutableList().also { it[index] = account.copy(model = value) } }, "Enter custom model ID")
                }
                Spacer(Modifier.height(6.dp))
                AText("3 · Enter API key", size = 9, color = c.muted, family = Technical)
                AtelierSecretField(account.apiKey, { value -> accounts = accounts.toMutableList().also { it[index] = account.copy(apiKey = value) } }, "Paste this provider's API key")
                if (selectedProvider != "Custom OpenAI-compatible") {
                    AText("Free-tier availability and quotas can change; confirm the model is enabled for your key.", size = 9, color = c.ochre)
                }
                Spacer(Modifier.height(5.dp))
                AText("API endpoint · advanced", size = 8, color = c.muted, family = Technical)
                AtelierField(account.endpoint, { value -> accounts = accounts.toMutableList().also { it[index] = account.copy(endpoint = value) } }, "HTTPS API endpoint")
            }
        }
        Spacer(Modifier.height(9.dp))
        AtelierButton("Add another provider (${accounts.size}/10)", enabled = accounts.size < 10, onClick = {
            if (accounts.size < 10) accounts = accounts + ProviderAccount(endpoint = "https://")
        })
        Spacer(Modifier.height(7.dp))
        AtelierButton("Save ${if (type == 1) "High" else "Low"} providers", accent = true, onClick = {
            val saved = accounts.take(10)
            val invalid = saved.indexOfFirst { it.apiKey.isNotBlank() && (it.endpoint.isBlank() || it.model.isBlank()) }
            if (invalid >= 0) {
                activity.showNotice("Complete the endpoint and model ID for Provider ${invalid + 1}.")
            } else {
                VigilSettingsStore.setProviderAccounts(activity, type, saved)
                activity.refreshUi()
                val active = saved.count { it.apiKey.isNotBlank() && it.model.isNotBlank() && it.endpoint.isNotBlank() }
                activity.showNotice("Saved $active configured provider(s) for ${if (type == 1) "High" else "Low"} tier. API keys are encrypted on this device.")
            }
        })
    }
}

@Composable
private fun ProviderChoiceField(value: String, options: List<String>, onSelected: (String) -> Unit) {
    val c = LocalAtelier.current
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                .background(c.surface2).border(1.dp, c.border, RoundedCornerShape(11.dp))
                .clickable { expanded = true }.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AText(value, Modifier.weight(1f), size = 12, color = c.ink)
            AText("▾", size = 14, color = c.accent)
        }
        if (expanded) Popup(
            alignment = Alignment.TopStart,
            onDismissRequest = { expanded = false },
            properties = PopupProperties(focusable = true)
        ) {
            Column(
                Modifier.widthIn(min = 220.dp, max = 320.dp).heightIn(max = 300.dp)
                    .background(c.elevated, RoundedCornerShape(12.dp))
                    .border(1.dp, c.borderStrong, RoundedCornerShape(12.dp))
                    .verticalScroll(rememberScrollState()).padding(5.dp)
            ) {
                options.forEach { option ->
                    AText(option, Modifier.fillMaxWidth().clickable {
                        onSelected(option); expanded = false
                    }.padding(horizontal = 10.dp, vertical = 11.dp), size = 12, color = c.ink)
                }
            }
        }
    }
}

@Composable
private fun AtelierSecretField(value: String, onValue: (String) -> Unit, hint: String, singleLine: Boolean = true) {
    val c = LocalAtelier.current
    Row(
        Modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(12.dp))
            .border(1.dp, c.border, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = singleLine,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            textStyle = TextStyle(color = c.ink, fontSize = 12.sp, fontFamily = Technical),
            modifier = Modifier.fillMaxWidth().then(if (singleLine) Modifier else Modifier.heightIn(min = 58.dp, max = 132.dp)),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) AText(hint, size = 11, color = c.muted)
                    inner()
                }
            }
        )
    }
}



@Composable
private fun BacklogHub(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var addOpen by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var chapter by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("practice") }
    var error by remember { mutableStateOf("") }
    val items = StudyBacklogStore.all(activity)
    val openCount = items.count { !it.done }
    SectionTitle("SIX-TYPE BACKLOG", "${openCount + StudyTopicStore.all(activity).sumOf { it.backlogParts.size }} open · ${items.count { it.done }} completed")
    AtelierCard(compact = true) {
        AText("Capture unfinished academic work", size = 16, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
        AText("Keep deferred tasks, missed lectures, notes, practice, test doubts and chapter-level gaps separate.", size = 10, color = c.muted)
        Spacer(Modifier.height(7.dp))
        AText("${items.size} items tracked · Saved locally on this device", size = 9, color = c.muted)
        Spacer(Modifier.height(9.dp))
        AtelierButton("＋ Capture unfinished task", modifier = Modifier.fillMaxWidth(), accent = true, onClick = { addOpen = true })
    }
    StudyBacklogStore.types.forEach { (key, label) ->
        val group = items.filter { it.type == key }
        if (group.isNotEmpty()) {
            SectionTitle(label.uppercase(), "${group.count { !it.done }} open · ${group.count { it.done }} done")
            group.forEach { item ->
                AtelierCard(compact = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            AText(item.title, size = 12, color = if (item.done) c.muted else c.ink, weight = FontWeight.SemiBold)
                            val contextLine = listOf(item.subject, item.chapter).filter { it.isNotBlank() }.joinToString(" · ")
                            if (contextLine.isNotBlank()) AText(contextLine, size = 9, color = c.muted)
                            if (item.note.isNotBlank()) AText(item.note, size = 9, color = c.muted, maxLines = 2)
                        }
                        AText(if (item.done) "Reopen" else "Done", size = 10, color = c.sage, weight = FontWeight.Bold,
                            modifier = Modifier.clickable { StudyBacklogStore.setDone(activity, item.id, !item.done); activity.refreshUi() }.padding(6.dp))
                        AText("×", size = 17, color = c.crimson, modifier = Modifier.clickable {
                            StudyBacklogStore.remove(activity, item.id); activity.refreshUi()
                        }.padding(6.dp))
                    }
                }
            }
        }
    }
    val syllabusBacklogs=StudyTopicStore.all(activity).flatMap { topic ->
        topic.backlogParts.map { part ->
            val partLabel=when(part) {
                "stage" -> "Chapter Library · Backlog"
                "chapter_test" -> "Chapter test"
                else -> part.replaceFirstChar{it.uppercase()}
            }
            Triple(topic,part,partLabel)
        }
    }
    if(syllabusBacklogs.isNotEmpty()) {
        SectionTitle("SYLLABUS BACKLOG","${syllabusBacklogs.size} unfinished topic milestones")
        syllabusBacklogs.forEach { (topic,part,label) ->
            AtelierCard(compact=true) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AText(topic.title,size=11,color=c.ink,weight=FontWeight.SemiBold)
                        AText(topic.subject+" · "+topic.chapter+" · "+label,size=9,color=c.muted)
                    }
                    AText("Done",size=10,color=c.sage,weight=FontWeight.Bold,modifier=Modifier.clickable{
                        StudyTopicStore.setProgress(activity,topic.id,part,"done");activity.refreshUi()
                    }.padding(7.dp))
                    AText("Clear",size=9,color=c.muted,modifier=Modifier.clickable{
                        StudyTopicStore.setProgress(activity,topic.id,part,"not_started");activity.refreshUi()
                    }.padding(7.dp))
                }
            }
        }
    }
    if (items.isEmpty() && syllabusBacklogs.isEmpty()) EmptyCard("No backlog items yet", "Add an item when work is deferred or a chapter needs recovery.")

    if (addOpen) AtelierDialog("Add backlog item", onDismiss = { addOpen = false }) {
        AText("Choose the category", size = 11, color = c.muted)
        StudyBacklogStore.types.forEach { (key, label) ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    .background(if (type == key) c.accentSoft else c.surface, RoundedCornerShape(10.dp))
                    .border(1.dp, if (type == key) c.accent else c.border, RoundedCornerShape(10.dp))
                    .clickable { type = key }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AText(label, modifier = Modifier.weight(1f), size = 11, color = if (type == key) c.accent else c.ink)
                if (type == key) AtelierStamp("Selected", "accent")
            }
        }
        Spacer(Modifier.height(7.dp))
        AtelierField(title, { title = it }, "Task / gap title")
        Spacer(Modifier.height(7.dp))
        AtelierField(subject, { subject = it }, "Subject (optional)")
        Spacer(Modifier.height(7.dp))
        AtelierField(chapter, { chapter = it }, "Chapter (optional)")
        Spacer(Modifier.height(7.dp))
        AtelierField(note, { note = it }, "Notes (optional)", singleLine = false)
        if (error.isNotBlank()) AText(error, size = 10, color = c.crimson)
        Spacer(Modifier.height(10.dp))
        AtelierButton("Save backlog item", accent = true, onClick = {
            runCatching { StudyBacklogStore.add(activity, title, type, subject, chapter, note) }
                .onSuccess {
                    title = ""; subject = ""; chapter = ""; note = ""; error = ""
                    addOpen = false; activity.refreshUi()
                }
                .onFailure { error = it.message ?: "Could not save this item." }
        })
    }
}



@Composable
private fun ThemeOption(name: String, key: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAtelier.current
    val swatches = when (key) {
        "obsidian" -> listOf(Color(0xFF0B0E14), Color(0xFF161C29), Color(0xFF6366F1), Color(0xFF22D3EE))
        "paper" -> listOf(Color(0xFFF6F3EC), Color(0xFFFFFFFF), Color(0xFFB45309), Color(0xFF0F766E))
        "nordic" -> listOf(Color(0xFFEDF2F7), Color(0xFFFFFFFF), Color(0xFF0284C7), Color(0xFF6366F1))
        "matcha" -> listOf(Color(0xFF0F1713), Color(0xFF1A2921), Color(0xFF34D399), Color(0xFFA3E635))
        else -> listOf(Color(0xFFF8F8F8), Color(0xFFFFFFFF), Color(0xFF111111), Color(0xFF666666))
    }
    Column(
        modifier.padding(bottom = 7.dp).clip(RoundedCornerShape(13.dp))
            .background(c.surface).border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.border, RoundedCornerShape(13.dp))
            .clickable { onClick() }.padding(9.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(23.dp).clip(RoundedCornerShape(7.dp))) {
            Box(Modifier.weight(1f).fillMaxHeight().background(swatches[0]))
            Box(Modifier.weight(1f).fillMaxHeight().background(swatches[1]))
            Box(Modifier.weight(1f).fillMaxHeight().background(swatches[2]))
            Box(Modifier.weight(1f).fillMaxHeight().background(swatches[3]))
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AText(name, size = 11, color = c.ink, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (selected) AtelierStamp("Active", "accent")
        }
    }
}

@Composable
private fun AiCoachScreen(activity: MainActivity) {
    val c = LocalAtelier.current
    val refreshRevision = LocalAtelierRevision.current
    var topTab by remember { mutableStateOf("AI Coach") }
    var request by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("Coach conversation") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var conversationId by remember { mutableStateOf(AiChatStore.activeConversationId(activity)) }
    var showPastChats by remember { mutableStateOf(false) }
    var showModelUsage by remember { mutableStateOf(false) }
    var showNotebooks by remember { mutableStateOf(false) }
    var showTasks by remember { mutableStateOf(false) }
    var rawMessage by remember { mutableStateOf<String?>(null) }
    var showSendOptions by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedName by remember { mutableStateOf("") }
    var attachedMime by remember { mutableStateOf("") }
    var attachLocalRecord by remember { mutableStateOf(false) }
    var attachTodayUsage by remember { mutableStateOf(false) }
    var includeStudyContext by remember { mutableStateOf(true) }
    var preSendPdfGuard by remember { mutableStateOf(true) }
    var reviewPromptBeforeSend by remember { mutableStateOf(false) }
    var attachedNotebooks by remember { mutableStateOf(setOf("general_chat")) }
    var tierOverride by remember { mutableStateOf("auto") }
    var guardedPrompt by remember { mutableStateOf("") }
    var reviewPromptText by remember { mutableStateOf("") }
    var reviewRequestText by remember { mutableStateOf("") }
    var reviewFeature by remember { mutableStateOf(AiSuiteFeature.ASSISTANT) }
    var reviewWorkload by remember { mutableStateOf(AiWorkload.SHORT_TASK) }
    var editingNotebook by remember { mutableStateOf<String?>(null) }
    var notebookDraft by remember { mutableStateOf("") }
    var existingPlanReminder by remember { mutableStateOf(false) }
    var existingPlanRequest by remember { mutableStateOf("") }
    var existingPlanFeature by remember { mutableStateOf(AiSuiteFeature.PLANNER) }
    var existingPlanWorkload by remember { mutableStateOf(AiWorkload.PLANNING) }
    var existingPlanTasks by remember { mutableStateOf<List<StudyTask>>(emptyList()) }

    // Read each local source once per UI revision; derive the page's views from these snapshots.
    val allChatMessages = remember(refreshRevision) { AiChatStore.recent(activity, 200) }
    val messages = remember(conversationId, allChatMessages) {
        allChatMessages.filter { it.conversationId == conversationId }.takeLast(200)
    }
    val conversations = remember(refreshRevision, showPastChats) {
        AiChatStore.conversations(activity)
    }
    val activeConversation = conversations.firstOrNull { it.id == conversationId }
    val allTasks = remember(refreshRevision) { PlannerStore.all(activity) }
    val tasks = remember(allTasks) { allTasks.filter { it.status != "completed" } }
    val todayTasks = remember(allTasks, refreshRevision) {
        val today = StudyPlanningStore.today(activity)
        allTasks.filter { it.plannedDate == today }
    }
    val drafts = remember(refreshRevision) { AiDraftApproval.pending(activity) }
    var selectedDraftIds by remember(drafts) { mutableStateOf(drafts.map { it.id }.toSet()) }
    val structureDrafts = remember(refreshRevision) { AiStudyStructureDraftStore.pendingSummary(activity) }
    val automationMessages = remember(allChatMessages) { allChatMessages.filter { it.source.startsWith("Automation") } }
    val lowAccounts = remember(refreshRevision) { VigilSettingsStore.providerAccounts(activity, 2).filter { it.apiKey.isNotBlank() } }
    val highAccounts = remember(refreshRevision) { VigilSettingsStore.providerAccounts(activity, 1).filter { it.apiKey.isNotBlank() } }
    val requestEvents = remember(refreshRevision) { StudyEventLedger.recent(activity, 500).filter { it.type == "ai_request_started" } }
    val usageRecords = remember(refreshRevision) { AiUsageStore.records(activity) }
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val requestsToday = requestEvents.count { it.occurredAt >= todayStart }
    val chatScroll = rememberScrollState()
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { activity.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            attachedUri = uri
            attachedName = uri.lastPathSegment?.substringAfterLast('/')?.take(90) ?: "Selected attachment"
            attachedMime = activity.contentResolver.getType(uri).orEmpty()
            showAttachMenu = false
        }
    }

    LaunchedEffect(messages.size, conversationId, topTab, busy) {
        if (topTab == "AI Coach") chatScroll.animateScrollTo(chatScroll.maxValue)
    }
    LaunchedEffect(conversationId) {
        var observedPending = false
        while (true) {
            val pending = AiChatBackgroundJobs.isPending(activity, conversationId)
            if (pending) { observedPending = true; busy = true }
            else if (observedPending) {
                busy = false
                status = "Request finished. The response or formatted error is saved in this conversation."
                activity.refreshUi()
                observedPending = false
            }
            kotlinx.coroutines.delay(900L)
        }
    }

    fun dispatchChat(
        exactUserRequest: String,
        feature: AiSuiteFeature,
        selectedWorkload: AiWorkload,
        skipPromptReview: Boolean = false
    ) {
        val targetConversation = conversationId
        val selectedNotebooks = attachedNotebooks.toList()
        var basePrompt = AiFeaturePrompts.prompt(activity, feature, exactUserRequest, includeStudyContext, selectedNotebooks)
        if (attachLocalRecord && !includeStudyContext) {
            basePrompt += "\n\nUSER-ATTACHED LOCAL STUDY RECORD:\n" +
                AiContextBuilder.build(activity, feature).toString(2).take(18000)
        }
        if (attachTodayUsage) {
            val dailyEvidence = AiContextBuilder.buildAutomation(
                activity, "daily", StudyPlanningStore.today(activity)
            )
            val usageOnly = JSONObject()
                .put("date", StudyPlanningStore.today(activity))
                .put("appUsageTotals", dailyEvidence.optJSONArray("appUsageTotals") ?: org.json.JSONArray())
                .put("websiteUsageTotals", dailyEvidence.optJSONArray("websiteUsageTotals") ?: org.json.JSONArray())
                .put("usageSessions", dailyEvidence.optJSONArray("usageSessions") ?: org.json.JSONArray())
                .put("usagePolicy", dailyEvidence.optString("usagePolicy"))
            basePrompt += "\n\nUSER-ATTACHED APP & WEBSITE USAGE FOR TODAY (same fields and aggregation as the daily report):\n" +
                usageOnly.toString(2)
        }
        val outgoingUsage = attachTodayUsage
        val outgoingUri = attachedUri
        val outgoingMime = attachedMime
        val outgoingName = attachedName
        val outgoingRecord = attachLocalRecord
        val outgoingTier = when (tierOverride) { "high" -> 1; "low" -> 2; else -> null }
        val recentContext = messages.takeLast(12).joinToString("\n") { item ->
            (if (item.role == "user") "USER: " else "COACH: ") + item.body.take(1800)
        }
        val exactPrompt = if (recentContext.isBlank()) basePrompt else
            basePrompt + "\n\nRECENT COACH CONVERSATION (continuity context):\n" + recentContext
        if (reviewPromptBeforeSend && !skipPromptReview) {
            reviewRequestText = exactUserRequest
            reviewFeature = feature
            reviewWorkload = selectedWorkload
            reviewPromptText = exactPrompt
            return
        }

        val displayedRequest = if (outgoingName.isNotBlank()) exactUserRequest + "\n\n[Attachment: " + outgoingName + "]"
            else if (outgoingUsage) exactUserRequest + "\n\n[Attached: Today's app and website usage]"
            else if (outgoingRecord) exactUserRequest + "\n\n[Attached: Local study record]" else exactUserRequest
        AiChatStore.add(activity, "user", displayedRequest, "Coach", targetConversation)
        request = ""
        attachedUri = null
        attachedName = ""
        attachedMime = ""
        attachLocalRecord = false
        attachTodayUsage = false
        status = ""
        busy = true
        title = "Coach conversation"
        activity.refreshUi()

        try {
            AiChatBackgroundJobs.enqueue(
                context = activity,
                conversationId = targetConversation,
                prompt = exactPrompt,
                workload = selectedWorkload,
                tierOverride = outgoingTier,
                attachmentUri = outgoingUri?.toString(),
                mimeType = outgoingMime
            )
            status = "Queued on this device. It will continue if you leave AI Coach or press Home."
        } catch (error: Exception) {
            busy = false
            val details = (error.message ?: error.javaClass.simpleName).replace("\n", " ").take(700)
            val pretty = "## Request could not be queued\n\n**What happened**\n`$details`\n\nNo AI request was sent and no study data was changed."
            AiChatStore.add(activity, "assistant", pretty, "Coach · Error", targetConversation)
            status = "The request could not be queued. See the formatted error in this chat."
        }
        activity.refreshUi()
    }

    fun handleSend(rawInput: String, bypassGuard: Boolean = false) {
        val exactUserRequest = rawInput.trim().ifBlank {
            when {
                attachedMime.equals("application/pdf", true) -> "Analyse the attached PDF and identify its key findings."
                attachedMime.startsWith("image/", true) -> "Inspect the attached question image and help me solve it."
                attachLocalRecord -> "Review my attached local study record and suggest priorities."
                else -> ""
            }
        }
        if (busy || (exactUserRequest.isBlank() && attachedUri == null && !attachLocalRecord)) return
        val testAnalysisIntent = Regex(
            """\b(analy[sz]e|review|check|evaluate|breakdown|diagnose|analysis)\b.{0,70}\b(test|mock|qft|paper|exam|score|result|marks)\b|\b(test|mock|qft|paper|result|marks)\b.{0,70}\b(analy[sz]e|analysis|review|report|mistakes|weak)\b""",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(exactUserRequest)
        if (!bypassGuard && preSendPdfGuard && testAnalysisIntent && attachedUri == null) {
            guardedPrompt = exactUserRequest
            request = ""
            return
        }
        val feature = when {
            exactUserRequest.contains("test", true) -> AiSuiteFeature.TEST_ANALYST
            exactUserRequest.contains("plan", true) -> AiSuiteFeature.PLANNER
            exactUserRequest.contains("chapter", true) || exactUserRequest.contains("weak", true) -> AiSuiteFeature.PERFORMANCE
            else -> AiSuiteFeature.ASSISTANT
        }
        val kind = when (feature) {
            AiSuiteFeature.PLANNER -> AiWorkload.PLANNING
            AiSuiteFeature.TEST_ANALYST, AiSuiteFeature.PERFORMANCE -> AiWorkload.COMPLEX_REASONING
            else -> AiWorkload.SHORT_TASK
        }
        val isPlanMyDay = exactUserRequest.contains("plan my day", true) ||
            exactUserRequest.contains("plan today", true) ||
            exactUserRequest.contains("today's plan", true) ||
            exactUserRequest.contains("todays plan", true)
        val today = StudyPlanningStore.today(activity)
        val todayPlan = PlannerStore.all(activity).filter { it.plannedDate == today }
        if (isPlanMyDay && todayPlan.isNotEmpty() && !bypassGuard) {
            existingPlanRequest = exactUserRequest
            existingPlanFeature = feature
            existingPlanWorkload = kind
            existingPlanTasks = todayPlan
            existingPlanReminder = true
        } else {
            dispatchChat(exactUserRequest, feature, kind)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(c.bg)
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Overview", "AI Coach", "Automations").forEach { tab ->
                    AtelierButton(
                        title = tab,
                        modifier = Modifier.weight(1f),
                        compact = true,
                        accent = topTab == tab,
                        onClick = { topTab = tab }
                    )
                }
            }

            when (topTab) {
                "Overview" -> {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp)
                    ) {
                        AtelierCard(compact = true) {
                            AtelierStamp("VIGIL ACADEMIC INTELLIGENCE", "accent")
                            Spacer(Modifier.height(6.dp))
                            AText("Your study, understood.", size = 20, color = c.ink, family = Editorial, weight = FontWeight.SemiBold)
                            AText("Your Coach uses your saved planner, syllabus, test records and focus summaries to guide study decisions. Proposed planner changes always wait for your approval.", size = 10, color = c.muted)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                AtelierButton("Send & context", Modifier.weight(1f), compact = true, onClick = { showSendOptions = true })
                                AtelierButton("AI notebooks", Modifier.weight(1f), compact = true, primary = true, accent = true, onClick = { showNotebooks = true })
                            }
                            Spacer(Modifier.height(6.dp))
                            AtelierButton("Model usage", Modifier.fillMaxWidth(), compact = true, onClick = { showModelUsage = true })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MetricCard("Open tasks", tasks.size.toString(), "Planner backlog", c.accent, Modifier.weight(1f))
                            MetricCard("Approvals", drafts.size.toString(), "Awaiting review", c.ochre, Modifier.weight(1f))
                            MetricCard("Findings", automationMessages.size.toString(), "Automation inbox", c.sage, Modifier.weight(1f))
                        }
                        AtelierCard(compact = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AText("Provider readiness", size = 13, color = c.ink, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                AtelierStamp(
                                    if (highAccounts.isNotEmpty() || lowAccounts.isNotEmpty()) "CONNECTED" else "NOT SET",
                                    if (highAccounts.isNotEmpty() || lowAccounts.isNotEmpty()) "sage" else "ochre"
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricCard("Low tier", lowAccounts.size.toString(), "Models", c.sage, Modifier.weight(1f))
                                MetricCard("High tier", highAccounts.size.toString(), "Models", c.accent, Modifier.weight(1f))
                                MetricCard("Today", requestsToday.toString(), "Calls", c.ochre, Modifier.weight(1f))
                            }
                            AText("API keys and models are managed in Settings. Local request counts are shown when provider token metadata is unavailable.", size = 9, color = c.muted)
                        }
                        SectionTitle("LATEST COACH FINDINGS", "Automation responses also appear as conversations in AI Coach.")
                        if (automationMessages.isEmpty()) {
                            EmptyCard("No findings yet", "Daily, weekly and monthly automation results will appear here after a successful run.")
                        } else {
                            automationMessages.takeLast(3).reversed().forEach { item ->
                                AtelierCard(compact = true) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AText(item.source.uppercase(), size = 9, color = c.sage, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        AText(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.createdAt)), size = 8, color = c.muted)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    AText(item.body.take(320), size = 10, color = c.ink2, maxLines = 5)
                                    Spacer(Modifier.height(6.dp))
                                    AtelierButton("Open conversation", compact = true, onClick = {
                                        conversationId = item.conversationId
                                        AiChatStore.selectConversation(activity, item.conversationId)
                                        topTab = "AI Coach"
                                    })
                                }
                            }
                        }
                        if (drafts.isNotEmpty()) {
                            AtelierCard(compact = true) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AText(drafts.size.toString() + " planner draft(s) need approval.", size = 10, color = c.ochre, modifier = Modifier.weight(1f))
                                    AtelierButton("Review", compact = true, accent = true, onClick = { topTab = "AI Coach" })
                                }
                            }
                        }
                    }
                }

                "AI Coach" -> {
                    Column(Modifier.weight(1f).fillMaxWidth()) {
                        // Top of the chat body: left hamburger menu + thread title + New chat
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(c.bg)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.borderStrong, RoundedCornerShape(10.dp))
                                    .clickable { showPastChats = true },
                                contentAlignment = Alignment.Center
                            ) {
                                AText("☰", size = 16, color = c.ink, weight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f)) {
                                AText(
                                    activeConversation?.title?.ifBlank { "Vigil Study Coach" } ?: "Vigil Study Coach",
                                    size = 13,
                                    color = c.ink,
                                    weight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                AText(
                                    if (messages.isEmpty()) "Local study context ready"
                                    else "${messages.size} message${if (messages.size == 1) "" else "s"} · Local context",
                                    size = 9,
                                    color = c.muted,
                                    maxLines = 1
                                )
                            }
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.borderStrong, RoundedCornerShape(10.dp))
                                    .clickable {
                                        conversationId = AiChatStore.startConversation(activity)
                                        request = ""
                                        status = ""
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AText("＋ New", size = 10, color = c.accent, weight = FontWeight.SemiBold)
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))

                        // Scrollable conversation body
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(chatScroll)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = if (messages.isEmpty() && !busy) Arrangement.Center else Arrangement.spacedBy(12.dp)
                        ) {
                            if (messages.isEmpty() && !busy) {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(c.accentSoft)
                                            .border(1.dp, c.accent.copy(alpha = 0.35f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AText("✦", size = 20, color = c.accent, weight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    AText("How can I help you study?", size = 18, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, align = TextAlign.Center)
                                    Spacer(Modifier.height(4.dp))
                                    AText("Ask about your plan, weak chapters, test results, or revision priorities.", size = 11, color = c.muted, align = TextAlign.Center)
                                    Spacer(Modifier.height(14.dp))
                                    Row(
                                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        listOf("Review weak chapters", "Plan my day", "Analyse latest test").forEach { chip ->
                                            Box(
                                                Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .background(c.surface)
                                                    .border(1.dp, c.borderStrong, RoundedCornerShape(99.dp))
                                                    .clickable { request = chip }
                                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                            ) {
                                                AText(chip, size = 11, color = c.ink2, weight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }
                            } else {
                                messages.forEach { message ->
                                    val isUser = message.role == "user"
                                    val timeText = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.createdAt))
                                    if (isUser) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                            Column(
                                                Modifier
                                                    .widthIn(max = 290.dp)
                                                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                                                    .background(c.accentSoft)
                                                    .border(1.dp, c.accent.copy(alpha = 0.35f), RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                            ) {
                                                AText(message.body, size = 12, color = c.ink)
                                                Spacer(Modifier.height(2.dp))
                                                AText(timeText, size = 8, color = c.muted, align = TextAlign.End, modifier = Modifier.fillMaxWidth())
                                            }
                                        }
                                    } else {
                                        val isAuto = message.source.startsWith("Automation")
                                        Column(
                                            Modifier.fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(c.surface)
                                                .border(1.dp, if (isAuto) c.sage.copy(alpha = 0.35f) else c.border, RoundedCornerShape(14.dp))
                                                .padding(11.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(
                                                    Modifier
                                                        .size(20.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isAuto) c.sageSoft else c.accentSoft),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    AText("✦", size = 10, color = if (isAuto) c.sage else c.accent, weight = FontWeight.Bold)
                                                }
                                                AText(
                                                    if (isAuto) message.source else "Vigil Coach",
                                                    size = 10,
                                                    color = if (isAuto) c.sage else c.ink,
                                                    weight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                AText(timeText, size = 8, color = c.muted)
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            AiCoachRichContent(message.body)
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(
                                                    Modifier
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(c.surface2)
                                                        .border(1.dp, c.border, RoundedCornerShape(7.dp))
                                                        .clickable { activity.copyText("Vigil AI Coach", message.body) }
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    AText("Copy", size = 9, color = c.ink2, weight = FontWeight.Medium)
                                                }
                                                Box(
                                                    Modifier
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(c.surface2)
                                                        .border(1.dp, c.border, RoundedCornerShape(7.dp))
                                                        .clickable { rawMessage = message.body }
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    AText("Raw", size = 9, color = c.ink2, weight = FontWeight.Medium)
                                                }
                                                if (message.body.contains("plan", true) || message.body.contains("task", true) || isAuto) {
                                                    Box(
                                                        Modifier
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(c.surface2)
                                                            .border(1.dp, c.border, RoundedCornerShape(7.dp))
                                                            .clickable { showTasks = true }
                                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        AText("Planned tasks", size = 9, color = c.accent, weight = FontWeight.Medium)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (busy) {
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        Modifier.size(20.dp).clip(CircleShape).background(c.accentSoft),
                                        contentAlignment = Alignment.Center
                                    ) { AText("✦", size = 10, color = c.accent, weight = FontWeight.Bold) }
                                    AText("Thinking…", size = 11, color = c.muted, weight = FontWeight.Medium)
                                }
                            }

                            if (guardedPrompt.isNotBlank()) {
                                AtelierCard(compact = true) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AText("!  ATTACHMENT CHECK", size = 9, color = c.ochre, weight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        AText("×", size = 18, color = c.muted, modifier = Modifier.clickable { guardedPrompt = "" })
                                    }
                                    AText("Please check if your request needs a PDF or another attachment before sending.", size = 11, color = c.ink)
                                    AText("Request: " + guardedPrompt.take(150), size = 9, color = c.muted)
                                    Spacer(Modifier.height(7.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        AtelierButton("+ Attach PDF", Modifier.weight(1f), compact = true, accent = true, onClick = {
                                            documentPicker.launch(arrayOf("application/pdf"))
                                        })
                                        AtelierButton("I know what I'm doing", Modifier.weight(1f), compact = true, onClick = {
                                            val pending = guardedPrompt; guardedPrompt = ""; handleSend(pending, true)
                                        })
                                    }
                                    if (attachedUri != null) {
                                        Spacer(Modifier.height(5.dp))
                                        AtelierButton("Send with attachment", Modifier.fillMaxWidth(), compact = true, accent = true, onClick = {
                                            val pending = guardedPrompt; guardedPrompt = ""; handleSend(pending, true)
                                        })
                                    }
                                }
                            }
                            if (drafts.isNotEmpty()) {
                                AtelierCard(compact = true) {
                                    SectionTitle("PLANNER APPROVAL", drafts.size.toString() + " proposed tasks")
                                    AText("Select only the tasks you want to add. Unselected tasks will not enter your planner.", size = 9, color = c.muted)
                                    drafts.forEach { draft ->
                                        val selected = draft.id in selectedDraftIds
                                        Row(
                                            Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                                                .background(if (selected) c.accentSoft else c.surface2)
                                                .border(1.dp, if (selected) c.accent.copy(alpha = 0.45f) else c.border, RoundedCornerShape(9.dp))
                                                .clickable {
                                                    selectedDraftIds = if (selected) selectedDraftIds - draft.id else selectedDraftIds + draft.id
                                                }.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(Modifier.size(20.dp).clip(RoundedCornerShape(5.dp))
                                                .background(if (selected) c.accent else c.surface)
                                                .border(1.dp, if (selected) c.accent else c.borderStrong, RoundedCornerShape(5.dp)),
                                                contentAlignment = Alignment.Center) {
                                                if (selected) AText("✓", size = 12, color = Color.White, weight = FontWeight.Bold)
                                            }
                                            Column(Modifier.weight(1f)) {
                                                AText(draft.title, size = 10, color = c.ink, weight = FontWeight.SemiBold)
                                                AText(listOf(draft.subject, draft.chapter).filter { it.isNotBlank() }.joinToString(" · ")
                                                    .ifBlank { "General" }, size = 8, color = c.muted)
                                                AText(draft.plannedDate.ifBlank { "Unscheduled" } + " · " + draft.plannedMinutes + " min · Priority " + draft.priority,
                                                    size = 8, color = c.muted)
                                                if (draft.notes.isNotBlank()) AText(draft.notes, size = 8, color = c.ink2, maxLines = 2)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(7.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        AtelierButton("Reject all", Modifier.weight(1f), compact = true, onClick = {
                                            AiDraftApproval.discard(activity); selectedDraftIds = emptySet(); activity.refreshUi()
                                        })
                                        AtelierButton("Approve selected · ${selectedDraftIds.size}", Modifier.weight(1f), compact = true,
                                            accent = true, enabled = selectedDraftIds.isNotEmpty(), onClick = {
                                                runCatching { AiDraftApproval.approveSelected(activity, selectedDraftIds) }
                                                    .onSuccess { activity.showNotice("Added " + it + " selected tasks."); selectedDraftIds = emptySet(); activity.refreshUi() }
                                                    .onFailure { activity.showNotice(it.message ?: "Approval failed.") }
                                            })
                                    }
                                }
                            }
                        }

                        if (structureDrafts.isNotEmpty()) {
                            AtelierCard(compact = true) {
                                SectionTitle("SYLLABUS & BACKLOG APPROVAL", "${structureDrafts.size} proposed changes")
                                AText("Review these local chapter, topic and backlog changes. Nothing is applied until you approve.", size = 9, color = c.muted)
                                structureDrafts.take(18).forEach { item ->
                                    AText("• $item", size = 9, color = c.ink2)
                                }
                                if (structureDrafts.size > 18) AText("+ ${structureDrafts.size - 18} more changes", size = 9, color = c.muted)
                                Spacer(Modifier.height(7.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    AtelierButton("Approve & apply", Modifier.weight(1f), compact = true, accent = true, onClick = {
                                        runCatching { AiStudyStructureDraftStore.apply(activity) }
                                            .onSuccess { status = "Applied $it syllabus, topic and backlog changes."; activity.refreshUi() }
                                            .onFailure { status = "Study update failed: ${it.message ?: "unknown error"}"; activity.refreshUi() }
                                    })
                                    AtelierButton("Reject", Modifier.weight(1f), compact = true, onClick = {
                                        AiStudyStructureDraftStore.reject(activity)
                                        status = "The proposed study-structure changes were rejected. Your saved data is unchanged."
                                        activity.refreshUi()
                                    })
                                }
                            }
                        }

                        if (status.isNotBlank()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.ochreSoft)
                                    .border(1.dp, c.ochre.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AText(status, size = 10, color = c.ink2, modifier = Modifier.weight(1f), maxLines = 2)
                                AText("×", size = 15, color = c.muted, modifier = Modifier.clickable { status = "" }.padding(start = 8.dp))
                            }
                        }

                        if (attachedName.isNotBlank() || attachLocalRecord) {
                            Row(Modifier.fillMaxWidth().background(c.elevated).padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                AText((if (attachedName.isNotBlank()) "📎 " + attachedName else "▦ Local study record"),
                                    size = 9, color = c.ink2, modifier = Modifier.weight(1f), maxLines = 1)
                                AText("×", size = 16, color = c.muted, modifier = Modifier.clickable {
                                    attachedUri = null; attachedName = ""; attachedMime = ""; attachLocalRecord = false
                                }.padding(horizontal = 6.dp))
                            }
                        }
                        // Fixed bottom composer bar (clears the floating center TODAY dock orb)
                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(c.elevated)
                                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 26.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(Modifier.size(38.dp).clip(CircleShape)
                                .background(if (showAttachMenu) c.accentSoft else c.surface)
                                .border(1.dp, c.borderStrong, CircleShape)
                                .clickable { showAttachMenu = true },
                                contentAlignment = Alignment.Center
                            ) { AText("+", size = 21, color = c.accent, weight = FontWeight.Medium) }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(c.surface)
                                    .border(1.dp, c.borderStrong, RoundedCornerShape(20.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                BasicTextField(
                                    value = request,
                                    onValueChange = { request = it },
                                    singleLine = false,
                                    maxLines = 5,
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
                                    textStyle = TextStyle(color = c.ink, fontSize = 13.sp, fontFamily = Interface, lineHeight = 18.sp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp, max = 108.dp),
                                    decorationBox = { inner ->
                                        Box {
                                            if (request.isEmpty()) AText("Ask AI Coach…", size = 13, color = c.muted)
                                            inner()
                                        }
                                    }
                                )
                            }
                            val canSend = !busy && request.isNotBlank()
                            Box(
                                Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (canSend) c.accent else c.surface2)
                                    .border(1.dp, if (canSend) c.accent else c.border, RoundedCornerShape(20.dp))
                                    .pointerInput(canSend) {
                                        detectTapGestures(
                                            onTap = { if (canSend || attachedUri != null || attachLocalRecord) handleSend(request) },
                                            onLongPress = { if (!busy) showSendOptions = true }
                                        )
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AText(
                                    if (busy) "…" else "Send now",
                                    size = 11,
                                    color = if (canSend) Color.White else c.muted,
                                    weight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 40.dp)
                    ) {
                        AiAutomationPanel(activity, onOpenCoach = { id ->
                            conversationId = id
                            AiChatStore.selectConversation(activity, id)
                            topTab = "AI Coach"
                        })
                    }
                }
            }
        }

        // Slide-over left drawer for past conversations
        if (showPastChats) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { showPastChats = false }
                )
                Column(
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .fillMaxWidth(0.82f)
                        .widthIn(max = 320.dp)
                        .background(c.elevated)
                        .border(1.dp, c.borderStrong)
                        .clickable { }
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AText("Past conversations", size = 16, color = c.ink, family = Editorial, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        AText("×", size = 22, color = c.muted, modifier = Modifier.clickable { showPastChats = false }.padding(4.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    AtelierButton("＋ New chat", Modifier.fillMaxWidth(), compact = true, accent = true, onClick = {
                        conversationId = AiChatStore.startConversation(activity)
                        request = ""
                        status = ""
                        showPastChats = false
                    })
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (conversations.isEmpty()) {
                            EmptyCard("No past chats yet", "Your conversations will appear here.")
                        } else {
                            conversations.forEach { item ->
                                val selected = item.id == conversationId
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selected) c.accentSoft else c.surface)
                                        .border(1.dp, if (selected) c.accent.copy(alpha = 0.45f) else c.border, RoundedCornerShape(11.dp))
                                        .clickable {
                                            conversationId = item.id
                                            AiChatStore.selectConversation(activity, item.id)
                                            showPastChats = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        AText(item.title, size = 11, color = c.ink, weight = FontWeight.SemiBold, maxLines = 2)
                                        Spacer(Modifier.height(2.dp))
                                        AText(
                                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.updatedAt)) +
                                                " · " + item.messageCount + " msgs",
                                            size = 8,
                                            color = c.muted,
                                            maxLines = 1
                                        )
                                    }
                                    AText(
                                        "×",
                                        size = 16,
                                        color = c.muted,
                                        modifier = Modifier
                                            .clickable {
                                                AiChatStore.clearConversation(activity, item.id)
                                                if (conversationId == item.id) {
                                                    conversationId = AiChatStore.activeConversationId(activity)
                                                }
                                                activity.refreshUi()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

        if (showAttachMenu) AtelierDialog("Attach to AI Coach", onDismiss = { showAttachMenu = false }) {
            AText("Files are read only when you send the request; they are not saved in chat history.", size = 10, color = c.muted)
            Spacer(Modifier.height(8.dp))
            AtelierButton("📄  Attach PDF", Modifier.fillMaxWidth(), accent = true, onClick = {
                documentPicker.launch(arrayOf("application/pdf"))
            })
            Spacer(Modifier.height(6.dp))
            AtelierButton("🖼  Attach image / doubt photo", Modifier.fillMaxWidth(), onClick = {
                documentPicker.launch(arrayOf("image/*"))
            })
            Spacer(Modifier.height(6.dp))
            AtelierButton(if (attachLocalRecord) "✓ Local study record attached" else "▦  Attach local study record",
                Modifier.fillMaxWidth(), onClick = { attachLocalRecord = !attachLocalRecord; showAttachMenu = false })
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(if (attachTodayUsage) c.accentSoft else c.surface)
                    .border(1.dp, if (attachTodayUsage) c.accent.copy(alpha = .45f) else c.border, RoundedCornerShape(10.dp))
                    .clickable { attachTodayUsage = !attachTodayUsage }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AText(if (attachTodayUsage) "☑" else "□", size = 15, color = c.accent)
                Column(Modifier.weight(1f).padding(start = 9.dp)) {
                    AText("Attach today's app usage", size = 10, color = c.ink)
                    AText("App totals, website breakdown and sessions — same data as daily reports.", size = 8, color = c.muted)
                }
            }
            if (attachedName.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                AText("Selected: " + attachedName, size = 9, color = c.sage)
            }
        }

        if (showSendOptions) AtelierDialog("Send & Context Options", onDismiss = { showSendOptions = false }) {
            AText("Choose which local notebooks accompany this request.", size = 10, color = c.muted)
            val notebookLabels = listOf("general_chat" to "General chat", "daily" to "Daily analysis",
                "next_day_plan" to "Next-day planning", "weekly" to "Weekly coach", "monthly" to "Monthly strategy")
            notebookLabels.forEach { (id, label) ->
                val selected = id in attachedNotebooks
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(if (selected) c.accentSoft else c.surface)
                    .border(1.dp, if (selected) c.accent.copy(alpha = .45f) else c.border, RoundedCornerShape(10.dp))
                    .clickable { attachedNotebooks = if (selected) attachedNotebooks - id else attachedNotebooks + id }
                    .padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AText(if (selected) "☑" else "□", size = 15, color = c.accent)
                    AText(label, size = 10, color = c.ink, modifier = Modifier.weight(1f))
                    AtelierButton("View", compact = true, onClick = {
                        notebookDraft = VigilAiAutomation.notes(activity, id)
                        showSendOptions = false
                        editingNotebook = id
                    })
                }
                Spacer(Modifier.height(5.dp))
            }
            SectionTitle("MODEL TIER")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("auto" to "Auto", "low" to "Low", "high" to "High").forEach { (id, label) ->
                    AtelierButton(label, Modifier.weight(1f), compact = true, accent = tierOverride == id,
                        onClick = { tierOverride = id })
                }
            }
            Spacer(Modifier.height(7.dp))
            val toggles = listOf(
                "Include local study context" to includeStudyContext,
                "Warn before test analysis without a file" to preSendPdfGuard,
                "Review assembled prompt before sending" to reviewPromptBeforeSend
            )
            toggles.forEachIndexed { index, pair ->
                Row(Modifier.fillMaxWidth().clickable {
                    when (index) {
                        0 -> includeStudyContext = !includeStudyContext
                        1 -> preSendPdfGuard = !preSendPdfGuard
                        else -> reviewPromptBeforeSend = !reviewPromptBeforeSend
                    }
                }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    AText(pair.first, size = 10, color = c.ink, modifier = Modifier.weight(1f))
                    AtelierStamp(if (pair.second) "ON" else "OFF", if (pair.second) "sage" else "neutral")
                }
            }
            AText("PDF/image analysis uses the configured High-tier Gemini provider.", size = 9, color = c.muted)
            Spacer(Modifier.height(8.dp))
            AtelierButton("Send now", Modifier.fillMaxWidth(), primary = true, accent = true,
                enabled = !busy && (request.isNotBlank() || attachedUri != null || attachLocalRecord),
                onClick = { showSendOptions = false; handleSend(request) })
        }

        if (reviewPromptText.isNotBlank()) AtelierDialog("Review AI request", onDismiss = { reviewPromptText = "" }) {
            AText("Nothing is sent until you confirm. Review the assembled request and local context below.", size = 9, color = c.muted)
            Spacer(Modifier.height(6.dp))
            Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())
                .background(c.surface2, RoundedCornerShape(10.dp)).padding(10.dp)) {
                AText(reviewPromptText.take(14000), size = 9, color = c.ink2)
            }
            Spacer(Modifier.height(8.dp))
            AtelierButton("Confirm & send", Modifier.fillMaxWidth(), primary = true, accent = true, onClick = {
                val pending = reviewRequestText
                val feature = reviewFeature
                val workload = reviewWorkload
                reviewPromptText = ""
                dispatchChat(pending, feature, workload, true)
            })
            Spacer(Modifier.height(5.dp))
            AtelierButton("Cancel", Modifier.fillMaxWidth(), onClick = { reviewPromptText = "" })
        }

    if (showModelUsage) AtelierDialog("Model usage", onDismiss = { showModelUsage = false }) {
        AText("Token totals are captured when a provider returns usage metadata. Providers do not expose a consistent total quota/allowance through this app's current API connections.", size = 9, color = c.muted)
        SectionTitle("HIGH-CAPABILITY MODELS", highAccounts.size.toString() + " configured")
        if (highAccounts.isEmpty()) EmptyCard("No High-tier model", "Add a High-tier provider account in Settings.")
        highAccounts.forEach { account ->
            val modelUsage = usageRecords.filter { it.model == account.model && it.occurredAt >= todayStart }
            val knownTokens = modelUsage.mapNotNull { it.totalTokens }.sum()
            AtelierCard(compact = true) {
                AText(account.name.ifBlank { account.model }, size = 11, color = c.ink, weight = FontWeight.SemiBold)
                AText(account.model, size = 9, color = c.muted)
                AText(if (modelUsage.any { it.totalTokens != null }) knownTokens.toString() + " tokens captured today" else "Token usage not returned by provider", size = 8, color = c.accent)
                AText(modelUsage.size.toString() + " recorded calls · Allowance provider-managed", size = 8, color = c.muted)
            }
        }
        SectionTitle("LOW-COST MODELS", lowAccounts.size.toString() + " configured")
        if (lowAccounts.isEmpty()) EmptyCard("No Low-tier model", "Add a Low-tier provider account in Settings.")
        lowAccounts.forEach { account ->
            val modelUsage = usageRecords.filter { it.model == account.model && it.occurredAt >= todayStart }
            val knownTokens = modelUsage.mapNotNull { it.totalTokens }.sum()
            AtelierCard(compact = true) {
                AText(account.name.ifBlank { account.model }, size = 11, color = c.ink, weight = FontWeight.SemiBold)
                AText(account.model, size = 9, color = c.muted)
                AText(if (modelUsage.any { it.totalTokens != null }) knownTokens.toString() + " tokens captured today" else "Token usage not returned by provider", size = 8, color = c.accent)
                AText(modelUsage.size.toString() + " recorded calls · Allowance provider-managed", size = 8, color = c.muted)
            }
        }
        MetricCard("Requests today", requestsToday.toString(), "Started provider calls", c.accent, Modifier.fillMaxWidth())
    }

    if (showNotebooks) AtelierDialog("AI notebooks", onDismiss = { showNotebooks = false }) {
        AText("Each automation keeps its own compact notes. General chat has a separate, larger notebook.", size = 9, color = c.muted)
        val notebookLabels = listOf(
            "daily" to "Daily analysis",
            "next_day_plan" to "Next-day planning",
            "weekly" to "Weekly coach",
            "monthly" to "Monthly strategy",
            "general_chat" to "General chat"
        )
        notebookLabels.forEach { (id, label) ->
            val used = VigilAiAutomation.notes(activity, id).length
            val limit = VigilAiAutomation.notebookLimit(id)
            AtelierCard(compact = true) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        AText(label, size = 11, color = c.ink, weight = FontWeight.SemiBold)
                        AText(used.toString() + " / " + limit + " characters", size = 8, color = c.muted)
                    }
                    AtelierButton("Open", compact = true, onClick = {
                        notebookDraft = VigilAiAutomation.notes(activity, id)
                        showNotebooks = false
                        editingNotebook = id
                    })
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2)) {
                    Box(Modifier.fillMaxWidth((used.toFloat() / limit).coerceIn(0f, 1f)).height(5.dp)
                        .clip(RoundedCornerShape(8.dp)).background(c.accent))
                }
            }
        }
    }

    editingNotebook?.let { id ->
        val label = when (id) {
            "daily" -> "Daily analysis"
            "next_day_plan" -> "Next-day planning"
            "weekly" -> "Weekly coach"
            "monthly" -> "Monthly strategy"
            else -> "General chat"
        }
        AtelierDialog(label + " notebook", onDismiss = { editingNotebook = null }) {
            AText(notebookDraft.length.toString() + " / " + VigilAiAutomation.notebookLimit(id) + " characters · Stored on this device", size = 8, color = c.muted)
            Spacer(Modifier.height(6.dp))
            AtelierField(notebookDraft, { notebookDraft = it.take(VigilAiAutomation.notebookLimit(id)) }, "Persistent AI notes…", singleLine = false)
            Spacer(Modifier.height(8.dp))
            AtelierButton("Save notes", Modifier.fillMaxWidth(), primary = true, accent = true, onClick = {
                VigilAiAutomation.saveNotes(activity, id, notebookDraft)
                editingNotebook = null
                activity.showNotice("Notebook saved locally.")
                activity.refreshUi()
            })
            Spacer(Modifier.height(6.dp))
            AtelierButton("Close", Modifier.fillMaxWidth(), onClick = { editingNotebook = null })
        }
    }

    rawMessage?.let { raw ->
        AtelierDialog("Raw Markdown", onDismiss = { rawMessage = null }) {
            AText("Original AI response · Markdown source", size = 9, color = c.muted)
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier.fillMaxWidth().heightIn(max = 430.dp)
                    .clip(RoundedCornerShape(9.dp)).background(c.bg)
                    .border(1.dp, c.border, RoundedCornerShape(9.dp))
                    .verticalScroll(rememberScrollState()).padding(10.dp)
            ) {
                BasicText(raw, style = TextStyle(
                    color = c.ink2, fontSize = 10.sp, fontFamily = Technical, lineHeight = 14.sp
                ))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                AtelierButton("Copy raw", Modifier.weight(1f), compact = true, accent = true,
                    onClick = { activity.copyText("Vigil AI Coach · Raw Markdown", raw) })
                AtelierButton("Close", Modifier.weight(1f), compact = true,
                    onClick = { rawMessage = null })
            }
        }
    }

    if (showTasks) AtelierDialog("Planned tasks", onDismiss = { showTasks = false }) {
        if (todayTasks.isEmpty()) EmptyCard("No tasks scheduled today", "Your current planner has no tasks for today.")
        else todayTasks.forEach { task ->
            AtelierCard(compact = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AText(task.title, size = 10, color = c.ink, weight = FontWeight.SemiBold)
                        AText(listOf(task.subject, task.chapter).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { task.category }, size = 8, color = c.muted)
                    }
                    AtelierStamp(task.status.replace('_', ' '), if (task.status == "completed") "sage" else "neutral")
                }
                AText((task.plannedStartMinute?.let { "%02d:%02d".format(it / 60, it % 60) + " · " } ?: "") + task.plannedMinutes + " min", size = 8, color = c.muted)
            }
        }
        AtelierButton("Open planner", Modifier.fillMaxWidth(), primary = true, onClick = {
            showTasks = false
            activity.navigateTo("Planner")
        })
    }

    if (existingPlanReminder) AtelierDialog("Today's plan already exists", onDismiss = { existingPlanReminder = false }) {
        AText("You already have " + existingPlanTasks.size + " task(s) scheduled for today. Review the current plan before asking the Coach to make changes.", size = 10, color = c.muted)
        Spacer(Modifier.height(6.dp))
        existingPlanTasks.forEach { task ->
            AtelierCard(compact = true) {
                AText(task.title, size = 10, color = c.ink, weight = FontWeight.SemiBold)
                AText((task.plannedStartMinute?.let { "%02d:%02d · ".format(it / 60, it % 60) } ?: "") + task.plannedMinutes + " min · " + task.status, size = 8, color = c.muted)
            }
        }
        AText("Vigil will send your original message as written so the Coach can interpret your additions, removals or adjustments.", size = 9, color = c.ink2)
        Spacer(Modifier.height(8.dp))
        AtelierButton("Review changes", Modifier.fillMaxWidth(), onClick = {
            existingPlanReminder = false
            activity.navigateTo("Planner")
        })
        Spacer(Modifier.height(6.dp))
        AtelierButton("Send anyway", Modifier.fillMaxWidth(), primary = true, accent = true, onClick = {
            existingPlanReminder = false
            dispatchChat(existingPlanRequest, existingPlanFeature, existingPlanWorkload)
        })
        Spacer(Modifier.height(6.dp))
        AtelierButton("Cancel", Modifier.fillMaxWidth(), onClick = { existingPlanReminder = false })
    }
}

private val AI_MD_INLINE_TOKEN = Regex("""(\*\*.+?\*\*|~~.+?~~|==.+?==|\*[^*]+\*|`[^`]+`|\[[^]]+\]\(https?://[^)]+\))""")
private val AI_MD_TABLE_SEPARATOR = Regex("""[|\s:-]+""")
private val AI_MD_LIST_PREFIX = Regex("""^[-*•]\s+|^\[[ xX]\]\s+""")

private fun aiInlineMarkdown(value: String, palette: AtelierPalette): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        val token = AI_MD_INLINE_TOKEN
        var cursor = 0
        token.findAll(value).forEach { match ->
            append(value.substring(cursor, match.range.first))
            val part = match.value
            when {
                part.startsWith("**") -> { pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = palette.ink)); append(part.removePrefix("**").removeSuffix("**")); pop() }
                part.startsWith("~~") -> { pushStyle(androidx.compose.ui.text.SpanStyle(textDecoration = TextDecoration.LineThrough, color = palette.muted)); append(part.removePrefix("~~").removeSuffix("~~")); pop() }
                part.startsWith("==") -> { pushStyle(androidx.compose.ui.text.SpanStyle(background = palette.accentSoft, color = palette.ink, fontWeight = FontWeight.SemiBold)); append(part.removePrefix("==").removeSuffix("==")); pop() }
                part.startsWith("`") -> { pushStyle(androidx.compose.ui.text.SpanStyle(fontFamily = Technical, color = palette.accent, background = palette.surface2)); append(part.removeSurrounding("`")); pop() }
                part.startsWith("*") -> { pushStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)); append(part.removePrefix("*").removeSuffix("*")); pop() }
                else -> {
                    val label = part.substringAfter("[").substringBefore("]")
                    val url = part.substringAfter("](").removeSuffix(")")
                    pushStringAnnotation(tag = "URL", annotation = url)
                    pushStyle(androidx.compose.ui.text.SpanStyle(color = palette.accent, textDecoration = TextDecoration.Underline))
                    append(label)
                    pop()
                    pop()
                }
            }
            cursor = match.range.last + 1
        }
        append(value.substring(cursor))
    }

@Composable
private fun AiMarkdownText(
    value: String,
    palette: AtelierPalette,
    modifier: Modifier = Modifier,
    style: TextStyle
) {
    val annotated = remember(value, palette) { aiInlineMarkdown(value, palette) }
    val context = LocalContext.current
    var layoutResult by remember(annotated) { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    BasicText(
        text = annotated,
        modifier = modifier.pointerInput(annotated) {
            detectTapGestures { position ->
                val offset = layoutResult?.getOffsetForPosition(position) ?: return@detectTapGestures
                val link = annotated.getStringAnnotations("URL", offset, offset + 1).firstOrNull()
                    ?: return@detectTapGestures
                runCatching {
                    val uri = Uri.parse(link.item)
                    if (uri.scheme == "https") context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
            }
        },
        style = style,
        onTextLayout = { layoutResult = it }
    )
}

@Composable
private fun AiMarkdownImage(url: String, alt: String) {
    val c = LocalAtelier.current
    var bitmap by remember(url) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var failed by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                require(url.startsWith("https://", true)) { "Only HTTPS image links are allowed." }
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                    instanceFollowRedirects = true
                }
                try {
                    connection.connect()
                    require(connection.url.protocol.equals("https", true)) { "Image redirect must remain HTTPS." }
                    require(connection.contentType?.startsWith("image/", true) == true) { "The link did not return an image." }
                    val bytes = connection.inputStream.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 5 * 1024 * 1024) { "Image exceeds the 5 MB display limit." }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val sample = maxOf(1, maxOf(
                        (bounds.outWidth + 1199) / 1200,
                        (bounds.outHeight + 1199) / 1200
                    ))
                    BitmapFactory.decodeByteArray(
                        bytes, 0, bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )?.asImageBitmap()
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }
        bitmap = loaded
        failed = loaded == null
    }
    when {
        bitmap != null -> Image(
            bitmap = bitmap!!,
            contentDescription = alt.ifBlank { "AI response image" },
            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp).clip(RoundedCornerShape(8.dp))
        )
        failed -> AText(alt.ifBlank { "Image unavailable" }, size = 9, color = c.muted)
        else -> AText("Loading image…", size = 9, color = c.muted)
    }
}

@Composable
private fun AiCoachRichContent(body: String) {
    val c = LocalAtelier.current
    val lines = body.replace("\r\n", "\n").lines()
    var index = 0
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        while (index < lines.size) {
            val line = lines[index].trim()
            when {
                line.isBlank() -> index++
                line.startsWith("![") -> {
                    val image = Regex("""^!\[([^]]*)]\((https://[^)]+)\)$""").matchEntire(line)
                    if (image != null) AiMarkdownImage(image.groupValues[2], image.groupValues[1])
                    else BasicText(line, style = TextStyle(color = c.ink2, fontSize = 11.sp))
                    index++
                }
                line.startsWith("```") -> {
                    val language = line.removePrefix("```").ifBlank { "text" }
                    index++
                    val code = mutableListOf<String>()
                    while (index < lines.size && !lines[index].trim().startsWith("```")) { code.add(lines[index]); index++ }
                    if (index < lines.size) index++
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(c.bg)
                        .border(1.dp, c.border, RoundedCornerShape(9.dp)).padding(9.dp)) {
                        AText(language, size = 8, color = c.muted, family = Technical)
                        Spacer(Modifier.height(4.dp))
                        BasicText(code.joinToString("\n"), style = TextStyle(color = c.ink, fontSize = 10.sp, fontFamily = Technical, lineHeight = 14.sp))
                    }
                }
                line.startsWith("#") -> {
                    val level = line.takeWhile { it == '#' }.length
                    AiMarkdownText(line.drop(level).trim(), c, style = TextStyle(
                        color = c.ink, fontSize = (if (level == 1) 16 else if (level == 2) 14 else 12).sp,
                        fontWeight = FontWeight.Bold, lineHeight = 19.sp
                    ))
                    index++
                }
                line == "---" || line == "***" || line == "___" -> { Box(Modifier.fillMaxWidth().height(1.dp).background(c.border)); index++ }
                line.startsWith(">") -> {
                    val quote = mutableListOf<String>()
                    while (index < lines.size && lines[index].trim().startsWith(">")) { quote.add(lines[index].trim().removePrefix(">").trim()); index++ }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(c.surface2).padding(horizontal = 9.dp, vertical = 7.dp)) {
                        AiMarkdownText(quote.joinToString(" "), c, style = TextStyle(color = c.ink2, fontSize = 10.sp, lineHeight = 14.sp))
                    }
                }
                line.startsWith("|") && index + 1 < lines.size && AI_MD_TABLE_SEPARATOR.matches(lines[index + 1].trim()) -> {
                    fun cells(row: String) = row.trim().trim('|').split("|").map { it.trim() }
                    val header = cells(line)
                    index += 2
                    val rows = mutableListOf<List<String>>()
                    while (index < lines.size && lines[index].trim().startsWith("|")) { rows.add(cells(lines[index])); index++ }
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(1.dp, c.border, RoundedCornerShape(8.dp))) {
                        (listOf(header) + rows).forEachIndexed { rowIndex, row ->
                            Row(Modifier.fillMaxWidth().background(if (rowIndex == 0) c.surface2 else c.surface).padding(horizontal = 7.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { cell -> Box(Modifier.weight(1f)) {
                                    AiMarkdownText(cell, c, style = TextStyle(color = if (rowIndex == 0) c.ink else c.ink2,
                                        fontSize = 9.sp, fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal))
                                } }
                            }
                            if (rowIndex < rows.size) Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                        }
                    }
                }
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") || line.startsWith("[ ] ") || line.startsWith("[x] ", true) -> {
                    val text = line.replaceFirst(AI_MD_LIST_PREFIX, "")
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        AText(if (line.startsWith("[x]", true)) "✓" else "•", size = 11, color = c.accent, weight = FontWeight.Bold)
                        AiMarkdownText(text, c, modifier = Modifier.weight(1f), style = TextStyle(color = c.ink2, fontSize = 11.sp, lineHeight = 15.sp))
                    }
                    index++
                }
                line.matches(Regex("""^\d+[.)]\s+.*""")) -> {
                    AiMarkdownText(line, c, style = TextStyle(color = c.ink2, fontSize = 11.sp, lineHeight = 15.sp)); index++
                }
                else -> {
                    val paragraph = mutableListOf<String>()
                    while (index < lines.size) {
                        val next = lines[index].trim()
                        if (next.isBlank() || next.startsWith("#") || next.startsWith("```") || next.startsWith(">") ||
                            next.startsWith("|") || next.startsWith("- ") || next.startsWith("* ") || next.startsWith("• ") ||
                            next.matches(Regex("""^\d+[.)]\s+.*""")) || (next == "---" || next == "***" || next == "___")) break
                        paragraph.add(next); index++
                    }
                    if (paragraph.isEmpty()) index++ else AiMarkdownText(paragraph.joinToString(" "), c,
                        style = TextStyle(color = c.ink2, fontSize = 11.sp, lineHeight = 15.sp))
                }
            }
        }
    }
}
@Composable
private fun AiAutomationPanel(activity: MainActivity, onOpenCoach: (String) -> Unit) {
    val c = LocalAtelier.current
    var pendingTitle by remember { mutableStateOf("") }
    var pendingPrompt by remember { mutableStateOf("") }
    var pendingWorkload by remember { mutableStateOf(AiWorkload.WEEKLY_COACH) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("all") }
    var configureId by remember { mutableStateOf<String?>(null) }
    var configDraft by remember { mutableStateOf("") }
    var pendingNotebook by remember { mutableStateOf("general_chat") }
    var selectedRun by remember { mutableStateOf<JSONObject?>(null) }
    var scheduledPromptPreview by remember { mutableStateOf<String?>(null) }
    val queue = VigilAiAutomation.queue(activity)
    val history = VigilAiAutomation.history(activity, null, 60)
    val events = StudyEventLedger.recent(activity, 500)
    val queued = queue.count { it.optString("status") == "queued" }
    val running = queue.count { it.optString("status") == "running" }
    val failed = queue.count { it.optString("status") == "failed" }
    val highAccounts = VigilSettingsStore.providerAccounts(activity, 1)
    val lowAccounts = VigilSettingsStore.providerAccounts(activity, 2)
    val boundary = VigilSettingsStore.dayConcludeMinute(activity)
    val boundaryText = "%02d:%02d".format(boundary / 60, boundary % 60)

    SectionTitle("AUTOMATION CONTROL CENTRE", "Scheduled intelligence, manual runs, queue health and provider usage.")
    AtelierCard(compact = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                AText("Logical day boundary", size = 13, color = c.ink, weight = FontWeight.SemiBold)
                AText("Daily, weekly and monthly windows follow Settings.", size = 9, color = c.muted)
            }
            AtelierStamp(boundaryText, "accent")
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricCard("Queued", queued.toString(), "Waiting", c.ochre, Modifier.weight(1f))
            MetricCard("Running", running.toString(), "Active", c.accent, Modifier.weight(1f))
            MetricCard("Failed", failed.toString(), "Retry", c.crimson, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricCard("Archived", history.size.toString(), "Saved runs", c.sage, Modifier.weight(1f))
            MetricCard("Messages", AiChatStore.recent(activity, 200).count { it.source.startsWith("Automation") }.toString(), "Coach findings", c.sage, Modifier.weight(1f))
        }
    }

    SectionTitle("AUTOMATIONS", "Four scheduled workflows. Configure the guidance used by each run.")
    listOf(
        Triple("Daily analysis", "daily", "Daily boundary · " + boundaryText),
        Triple("Next-day planning", "next_day_plan", "Prepared daily · " + boundaryText),
        Triple("Weekly coach", "weekly", "Logical Sunday · " + boundaryText),
        Triple("Monthly strategy", "monthly", "Logical month-end · " + boundaryText)
    ).forEach { item ->
        AtelierCard(compact = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    AText(item.first, size = 12, color = c.ink, weight = FontWeight.SemiBold)
                    AText(item.third, size = 9, color = c.muted)
                    AText(if (VigilAiAutomation.automationConfig(activity, item.second).isBlank()) "Default instructions" else "Custom instructions saved", size = 8, color = c.sage)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AtelierStamp("HIGH TIER", "accent")
                    AtelierButton("Configure", compact = true, onClick = {
                        configureId = item.second
                        configDraft = VigilAiAutomation.automationConfig(activity, item.second)
                    })
                }
            }
        }
    }

    SectionTitle("RUN AN ANALYSIS NOW", "Manual requests are reviewed before sending.")
    val options = listOf(
        Triple("Daily performance", AiSuiteFeature.PERFORMANCE, AiWorkload.WEEKLY_COACH),
        Triple("Weekly coaching", AiSuiteFeature.WEEKLY_COACH, AiWorkload.WEEKLY_COACH),
        Triple("Monthly strategy", AiSuiteFeature.PERFORMANCE, AiWorkload.WEEKLY_COACH),
        Triple("Next-day planning", AiSuiteFeature.PLANNER, AiWorkload.PLANNING),
        Triple("Test weakness scan", AiSuiteFeature.TEST_ANALYST, AiWorkload.COMPLEX_REASONING)
    )
    options.forEach { option ->
        AtelierCard(compact = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    AText(option.first, size = 12, color = c.ink, weight = FontWeight.SemiBold)
                    AText("High capability · " + option.second.name.replace('_', ' ').lowercase(), size = 9, color = c.muted)
                }
                AtelierButton("Prepare", compact = true, onClick = {
                    pendingTitle = option.first
                    pendingWorkload = option.third
                    pendingNotebook = when (option.first) {
                        "Daily performance" -> "daily"
                        "Weekly coaching" -> "weekly"
                        "Monthly strategy" -> "monthly"
                        "Next-day planning" -> "next_day_plan"
                        else -> "general_chat"
                    }
                    val instruction = when (option.first) {
                        "Daily performance" -> "Review today's timer study, tasks, breaks, unexpected interruptions and subject allocation. Separate evidence from recommendations."
                        "Weekly coaching" -> "Review the last seven logical days, compare with the previous week, and recommend evidence-based adjustments."
                        "Monthly strategy" -> "Review monthly trends, test movement, syllabus and backlog progress, and exam proximity. Propose next-month priorities."
                        "Next-day planning" -> "Create a flexible next-day plan using rolled-over tasks, backlog, syllabus, exams, sleep, rest, coaching windows and the coaching planning toggle. Draft only."
                        else -> "Analyse saved test records and chapter/topic evidence. Identify weaknesses without inferring missing marks or counts."
                    }
                    pendingPrompt = AiFeaturePrompts.prompt(activity, option.second, instruction) + "\n\nRUN TYPE: " + option.first
                })
            }
        }
    }

    SectionTitle("REQUEST QUEUE", queue.size.toString() + " retained jobs")
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        AtelierButton("Retry queued / failed", Modifier.weight(1f), compact = true, accent = true, enabled = queued + failed > 0, onClick = {
            VigilAiAutomation.processQueue(activity)
            status = "Queue processing requested. Refresh to inspect updated statuses."
        })
        AtelierButton("Refresh", Modifier.weight(1f), compact = true, onClick = { activity.refreshUi() })
    }
    Spacer(Modifier.height(6.dp))
    if (queue.isEmpty()) EmptyCard("Queue is empty", "Scheduled requests appear here when their logical boundary is reached.")
    else queue.takeLast(30).reversed().forEach { job ->
        AtelierCard(compact = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    AText(job.optString("period").replace('_', ' ').uppercase(), size = 9, color = c.accent, weight = FontWeight.Bold)
                    AText(job.optString("periodKey") + " · " + job.optInt("attempts") + " attempts", size = 9, color = c.muted)
                }
                AtelierStamp(job.optString("status").uppercase(), when (job.optString("status")) {
                    "completed" -> "sage"; "failed" -> "crimson"; else -> "ochre"
                })
            }
            if (job.optString("error").isNotBlank()) AText(job.optString("error"), size = 9, color = c.crimson)
            if (job.optString("status") in listOf("queued", "failed")) {
                Spacer(Modifier.height(5.dp))
                AtelierButton("Stop automatic retries", Modifier.fillMaxWidth(), compact = true, onClick = {
                    val stopped = VigilAiAutomation.cancelAutomaticRetry(activity, job.optString("id"))
                    status = if (stopped) "Automatic retries stopped for this job." else "This job is no longer eligible for cancellation."
                    activity.refreshUi()
                })
            }
        }
    }

    SectionTitle("PROVIDER & API USAGE", "Local request counts; token usage is not currently measured.")
    AtelierCard(compact = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricCard("High", highAccounts.count { it.apiKey.isNotBlank() }.toString(), "Accounts", c.accent, Modifier.weight(1f))
            MetricCard("Low", lowAccounts.count { it.apiKey.isNotBlank() }.toString(), "Accounts", c.sage, Modifier.weight(1f))
            MetricCard("Today", events.count { it.type == "ai_request_started" && it.occurredAt >= Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis }.toString(), "Calls", c.ochre, Modifier.weight(1f))
        }
        AText("High: " + highAccounts.filter { it.apiKey.isNotBlank() }.joinToString { it.name.ifBlank { it.model } }.ifBlank { "Not configured" }, size = 9, color = c.muted)
        AText("Low: " + lowAccounts.filter { it.apiKey.isNotBlank() }.joinToString { it.name.ifBlank { it.model } }.ifBlank { "Not configured" }, size = 9, color = c.muted)
        events.filter { it.type.startsWith("ai_request_") }.take(12).forEach { event ->
            val payload = runCatching { JSONObject(event.payload) }.getOrDefault(JSONObject())
            Row(verticalAlignment = Alignment.CenterVertically) {
                AText(event.type.removePrefix("ai_request_").uppercase(), size = 8,
                    color = if (event.type.endsWith("failed")) c.crimson else c.sage, modifier = Modifier.weight(1f))
                AText(payload.optString("workload") + " · " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(event.occurredAt)), size = 8, color = c.muted)
            }
        }
    }

    SectionTitle("AUTOMATION HISTORY", history.size.toString() + " archived runs")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("all", "daily", "weekly", "monthly", "next_day_plan").forEach { key ->
            AtelierButton(if (key == "all") "All" else key.replace('_', ' ').replaceFirstChar { it.uppercase() },
                compact = true, accent = period == key, onClick = { period = key })
        }
    }
    Spacer(Modifier.height(6.dp))
    val filtered = history.filter { period == "all" || it.optString("period") == period }
    if (filtered.isEmpty()) EmptyCard("No matching runs", "Completed and failed runs remain in the local archive.")
    else filtered.take(30).forEach { item ->
        AtelierCard(compact = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    AText(item.optString("period").replace('_', ' ').uppercase() + " · " + item.optString("periodKey"), size = 9, color = c.accent, weight = FontWeight.Bold)
                    AText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.optLong("createdAt"))), size = 8, color = c.muted)
                }
                AtelierStamp(item.optString("status").uppercase(), if (item.optString("status") == "completed") "sage" else "crimson")
            }
            Spacer(Modifier.height(4.dp))
            AText(if (item.optString("status") == "completed") item.optString("body").take(260) else item.optString("error"), size = 9, color = c.ink2, maxLines = 4)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AtelierButton("Run details", compact = true, onClick = { selectedRun = item })
                if (item.optString("status") == "completed") AtelierButton("Open in Coach", compact = true, accent = true, onClick = {
                    onOpenCoach("automation:" + item.optString("id"))
                })
            }
        }
    }

    selectedRun?.let { item ->
        AtelierDialog("Automation run details", onDismiss = { selectedRun = null }) {
            AText(item.optString("period").replace('_', ' ').uppercase() + " · " + item.optString("periodKey"), size = 10, color = c.accent, weight = FontWeight.Bold)
            AText("Status: " + item.optString("status"), size = 9, color = c.ink2)
            AText("Created: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.optLong("createdAt"))), size = 9, color = c.muted)
            AText("Model tier: " + item.optString("tier", "High"), size = 9, color = c.muted)
            AText("Attempts: " + item.optInt("attempts", item.optInt("attemptsInCycle", 0)), size = 9, color = c.muted)
            if (item.optLong("retryAt", 0L) > 0L) AText("Next retry: " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.optLong("retryAt"))), size = 9, color = c.ochre)
            if (item.optString("error").isNotBlank()) {
                SectionTitle("TECHNICAL ERROR")
                PaperSlip(item.optString("error"))
            } else {
                SectionTitle("RESULT")
                PaperSlip(item.optString("body"))
            }
            Spacer(Modifier.height(8.dp))
            if (item.optString("status") == "completed") AtelierButton("Open result in AI Coach", Modifier.fillMaxWidth(), primary = true, accent = true, onClick = {
                onOpenCoach("automation:" + item.optString("id"))
                selectedRun = null
            })
            Spacer(Modifier.height(6.dp))
            AtelierButton("Close", Modifier.fillMaxWidth(), onClick = { selectedRun = null })
        }
    }

    configureId?.let { id ->
        val label = when (id) {
            "daily" -> "Daily analysis"
            "next_day_plan" -> "Next-day planning"
            "weekly" -> "Weekly coach"
            else -> "Monthly strategy"
        }
        AtelierDialog("Configure " + label, onDismiss = { configureId = null }) {
            AText("Add instructions that will be included in this automation's reviewed prompt. Scheduling still follows the logical day boundary configured in Settings.", size = 9, color = c.muted)
            Spacer(Modifier.height(6.dp))
            AtelierField(configDraft, { configDraft = it.take(2000) }, "Additional instructions…", singleLine = false)
            Spacer(Modifier.height(6.dp))
            AtelierButton("View actual scheduled prompt", Modifier.fillMaxWidth(), compact = true, onClick = {
                scheduledPromptPreview = runCatching {
                    VigilAiAutomation.scheduledPromptPreview(activity, id)
                }.getOrElse { "Could not build the scheduled prompt: ${it.message ?: it.javaClass.simpleName}" }
            })
            Spacer(Modifier.height(8.dp))
            AtelierButton("Save configuration", Modifier.fillMaxWidth(), primary = true, accent = true, onClick = {
                VigilAiAutomation.saveAutomationConfig(activity, id, configDraft)
                configureId = null
                activity.showNotice("Automation instructions saved.")
                activity.refreshUi()
            })
            Spacer(Modifier.height(6.dp))
            AtelierButton("Reset to defaults", Modifier.fillMaxWidth(), onClick = {
                configDraft = ""
                VigilAiAutomation.saveAutomationConfig(activity, id, "")
                configureId = null
                activity.showNotice("Default instructions restored.")
                activity.refreshUi()
            })
        }
    }

    scheduledPromptPreview?.let { exactPrompt ->
        AtelierDialog("Actual scheduled prompt", onDismiss = { scheduledPromptPreview = null }) {
            AText("This is the full prompt Vigil will assemble for the next run, including the current period data, notebook, previous report and saved additional instructions. Data may change before execution.", size = 9, color = c.muted)
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier.fillMaxWidth().heightIn(max = 470.dp)
                    .clip(RoundedCornerShape(9.dp)).background(c.bg)
                    .border(1.dp, c.border, RoundedCornerShape(9.dp))
                    .verticalScroll(rememberScrollState()).padding(10.dp)
            ) {
                BasicText(exactPrompt, style = TextStyle(color = c.ink2, fontSize = 9.sp, fontFamily = Technical, lineHeight = 13.sp))
            }
            Spacer(Modifier.height(8.dp))
            AtelierButton("Copy full prompt", Modifier.fillMaxWidth(), compact = true, accent = true, onClick = {
                activity.copyText("Vigil scheduled automation prompt", exactPrompt)
            })
            Spacer(Modifier.height(5.dp))
            AtelierButton("Close", Modifier.fillMaxWidth(), compact = true, onClick = { scheduledPromptPreview = null })
        }
    }

    if (status.isNotBlank()) AtelierNotice("Automation status", status, "Queue", "accent") {}
    if (pendingPrompt.isNotBlank()) AtelierDialog("Review automation request", onDismiss = { pendingPrompt = ""; pendingTitle = "" }) {
        AText("This exact request and local study context are sent to the High-tier model only after confirmation.", size = 10, color = c.muted)
        Spacer(Modifier.height(6.dp))
        PaperSlip(pendingPrompt.take(7000))
        Spacer(Modifier.height(8.dp))
        AtelierButton(if (busy) "Running…" else "Confirm & run", Modifier.fillMaxWidth(), primary = true, accent = true, enabled = !busy, onClick = {
            val exact = pendingPrompt
            val runTitle = pendingTitle
            val runWorkload = pendingWorkload
            busy = true
            pendingPrompt = ""
            Thread {
                val result = runCatching { AiRequestExecutor.generate(activity, runWorkload, exact) }
                activity.runOnUiThread {
                    busy = false
                    result.onSuccess { raw ->
                        val body = runCatching { VigilAiAutomation.applyNoteUpdate(activity, raw, pendingNotebook) }.getOrDefault(raw)
                        val autoConversation = "automation:manual:" + System.currentTimeMillis()
                        AiChatStore.add(activity, "assistant", body, "Automation · " + runTitle, autoConversation)
                        AiReportHistory.save(activity, "Automation · " + runTitle, body)
                        status = "Completed. Findings were saved to the AI Coach inbox."
                        StudyEventLedger.record(activity, "ai_automation_completed", JSONObject().put("title", runTitle))
                        activity.refreshUi()
                    }.onFailure { status = it.message ?: "Automation failed." }
                }
            }.start()
        })
        Spacer(Modifier.height(6.dp))
        AtelierButton("Cancel", Modifier.fillMaxWidth(), onClick = { pendingPrompt = ""; pendingTitle = "" })
    }
}
