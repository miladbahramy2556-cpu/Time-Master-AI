package com.timemaster.ai

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import android.icu.util.ULocale
import android.icu.util.IslamicCalendar
import android.icu.util.Calendar as IcuCalendar
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --------------------------------------------------
// THEME SYSTEM
// --------------------------------------------------

private const val THEME_GOLD = 0
private const val THEME_BLUE = 1
private const val THEME_LIGHT = 2
private const val THEME_TEAL = 3

private val LocalMotionEnabled = compositionLocalOf { true }
private val LocalCalendarType = compositionLocalOf { "PERSIAN" }

private fun getThemeScheme(id: Int): ColorScheme {
    return when (id) {
        THEME_BLUE -> darkColorScheme(
            primary = Color(0xFF55B9FF),
            onPrimary = Color(0xFF071B2D),
            secondary = Color(0xFF82D4FF),
            background = Color(0xFF0D1928),
            onBackground = Color(0xFFF2F6FC),
            surface = Color(0xFF14263A),
            onSurface = Color(0xFFF2F6FC),
            surfaceVariant = Color(0xFF20364D),
            onSurfaceVariant = Color(0xFFB7C9DB),
            error = Color(0xFFFF5252)
        )

        THEME_LIGHT -> lightColorScheme(
            primary = Color(0xFF2463C7),
            onPrimary = Color.White,
            secondary = Color(0xFF3986E8),
            background = Color(0xFFF1F6FF),
            onBackground = Color(0xFF172B4D),
            surface = Color.White,
            onSurface = Color(0xFF172B4D),
            surfaceVariant = Color(0xFFE1EAF8),
            onSurfaceVariant = Color(0xFF52647D),
            error = Color(0xFFBA1A1A)
        )

        THEME_TEAL -> darkColorScheme(
            primary = Color(0xFF52D6AD),
            onPrimary = Color(0xFF06251D),
            secondary = Color(0xFF8AEBD0),
            background = Color(0xFF102C27),
            onBackground = Color(0xFFF0FFF9),
            surface = Color(0xFF193A33),
            onSurface = Color(0xFFF0FFF9),
            surfaceVariant = Color(0xFF285148),
            onSurfaceVariant = Color(0xFFB5D9CE),
            error = Color(0xFFFF6B6B)
        )

        else -> darkColorScheme(
            primary = Color(0xFFD4AF37),
            onPrimary = Color(0xFF111111),
            secondary = Color(0xFFFFD700),
            background = Color(0xFF101010),
            onBackground = Color(0xFFF5F5F5),
            surface = Color(0xFF1C1C1C),
            onSurface = Color(0xFFF5F5F5),
            surfaceVariant = Color(0xFF292929),
            onSurfaceVariant = Color(0xFFBDBDBD),
            error = Color(0xFFFF5252)
        )
    }
}

private fun saveAppearance(
    context: Context,
    themeId: Int,
    animations: Boolean
) {
    context.getSharedPreferences(
        "TimeMasterAppearance",
        Context.MODE_PRIVATE
    ).edit()
        .putInt("theme_id", themeId)
        .putBoolean("animations", animations)
        .apply()
}

// --------------------------------------------------
// BUTTON SYSTEM
// --------------------------------------------------

private enum class MasterButtonStyle {
    PRIMARY, SECONDARY, DANGER
}

@Composable
private fun MasterButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: MasterButtonStyle = MasterButtonStyle.PRIMARY,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val motionEnabled = LocalMotionEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (motionEnabled && pressed) 0.96f else 1f,
        animationSpec = tween(if (motionEnabled) 120 else 0),
        label = "buttonScale"
    )

    val shape = RoundedCornerShape(16.dp)

    val gradient = when (style) {
        MasterButtonStyle.PRIMARY ->
            Brush.horizontalGradient(listOf(colors.primary, colors.secondary))

        MasterButtonStyle.SECONDARY ->
            Brush.horizontalGradient(listOf(colors.surfaceVariant, colors.surface))

        MasterButtonStyle.DANGER ->
            Brush.horizontalGradient(
                listOf(colors.error, colors.error.copy(alpha = 0.75f))
            )
    }

    val textColor = when (style) {
        MasterButtonStyle.PRIMARY -> colors.onPrimary
        MasterButtonStyle.SECONDARY -> colors.onSurface
        MasterButtonStyle.DANGER -> Color.White
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (enabled && !pressed) 5.dp else 1.dp, shape)
            .clip(shape)
            .background(gradient, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = textColor.copy(alpha = if (enabled) 1f else 0.5f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// --------------------------------------------------
// DATA MODEL
// --------------------------------------------------

data class Task(
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val priority: String,
    val description: String,
    val id: String = UUID.randomUUID().toString(),
    val completed: Boolean = false
)

// --------------------------------------------------
// DATE AND TIME
// --------------------------------------------------

fun taskDurationMinutes(startTime: String, endTime: String): Int {
    return try {
        val start = startTime.split(":")
        val end = endTime.split(":")

        val s = start[0].toInt() * 60 + start[1].toInt()
        val e = end[0].toInt() * 60 + end[1].toInt()

        if (s !in 0 until 1440 || e !in 0 until 1440) return 0

        (e - s + 1440) % 1440
    } catch (_: Exception) {
        0
    }
}

fun formatTaskDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60

    return when {
        h > 0 && m > 0 -> "$h ساعت و $m دقیقه"
        h > 0 -> "$h ساعت"
        else -> "$m دقیقه"
    }
}

fun currentDate(): String {
    val c = Calendar.getInstance()

    return String.format(
        Locale.US,
        "%04d/%02d/%02d",
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH)
    )
}

private fun dateKey(calendar: Calendar): String {
    return String.format(
        Locale.US,
        "%04d/%02d/%02d",
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH)
    )
}

private fun previousDateKey(): String {
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, -1)
    }.let { dateKey(it) }
}

private fun toPersianDigits(value: String): String {
    val digits = "۰۱۲۳۴۵۶۷۸۹"

    return value.map {
        if (it in '0'..'9') digits[it - '0'] else it
    }.joinToString("")
}

private fun jalaliDate(calendar: Calendar): String {
    val gy = calendar.get(Calendar.YEAR)
    val gm = calendar.get(Calendar.MONTH) + 1
    val gd = calendar.get(Calendar.DAY_OF_MONTH)

    val gDays = intArrayOf(
        0, 31, 59, 90, 120, 151,
        181, 212, 243, 273, 304, 334
    )

    var gy2 = gy
    if (gm > 2) gy2++

    var days = 355666 +
        365 * gy +
        (gy2 + 3) / 4 -
        (gy2 + 99) / 100 +
        (gy2 + 399) / 400 +
        gd + gDays[gm - 1]

    var jy = -1595 + 33 * (days / 12053)
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461

    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }

    val jm: Int
    val jd: Int

    if (days < 186) {
        jm = 1 + days / 31
        jd = 1 + days % 31
    } else {
        jm = 7 + (days - 186) / 30
        jd = 1 + (days - 186) % 30
    }

    return String.format(Locale.US, "%04d/%02d/%02d", jy, jm, jd)
}


private const val CALENDAR_GREGORIAN = "GREGORIAN"
private const val CALENDAR_PERSIAN = "PERSIAN"
private const val CALENDAR_UMM_AL_QURA = "UMM_AL_QURA"

private fun createDisplayCalendar(type: String, timeInMillis: Long): IcuCalendar {
    val locale = ULocale("fa_IR")
    val calendar: IcuCalendar = when (type) {
        CALENDAR_GREGORIAN -> IcuCalendar.getInstance(ULocale("en_US@calendar=gregorian"))
        CALENDAR_UMM_AL_QURA -> IslamicCalendar(locale).apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        }
        else -> IcuCalendar.getInstance(ULocale("fa_IR@calendar=persian"))
    }
    calendar.timeInMillis = timeInMillis
    return calendar
}

private fun formatDateForDisplay(dateKey: String, type: String): String {
    return try {
        val parts = dateKey.split("/")
        if (parts.size != 3) return toPersianDigits(dateKey)
        val gregorian = Calendar.getInstance().apply {
            set(
                parts[0].toInt(),
                parts[1].toInt() - 1,
                parts[2].toInt(),
                12, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }
        val display = createDisplayCalendar(type, gregorian.timeInMillis)
        val value = String.format(
            Locale.US,
            "%04d/%02d/%02d",
            display.get(IcuCalendar.YEAR),
            display.get(IcuCalendar.MONTH) + 1,
            display.get(IcuCalendar.DAY_OF_MONTH)
        )
        toPersianDigits(value)
    } catch (_: Exception) {
        toPersianDigits(dateKey)
    }
}

private fun displayCalendarDateToGregorianKey(
    year: Int,
    month: Int,
    day: Int,
    type: String
): String? {
    return try {
        val locale = ULocale("fa_IR")
        val calendar: IcuCalendar = when (type) {
            CALENDAR_GREGORIAN -> IcuCalendar.getInstance(ULocale("en_US@calendar=gregorian"))
            CALENDAR_UMM_AL_QURA -> IslamicCalendar(locale).apply {
                calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            }
            else -> IcuCalendar.getInstance(ULocale("fa_IR@calendar=persian"))
        }
        calendar.clear()
        calendar.set(year, month - 1, day, 12, 0, 0)
        calendar.set(IcuCalendar.MILLISECOND, 0)
        if (
            calendar.get(IcuCalendar.YEAR) != year ||
            calendar.get(IcuCalendar.MONTH) != month - 1 ||
            calendar.get(IcuCalendar.DAY_OF_MONTH) != day
        ) return null
        val gregorian = Calendar.getInstance().apply {
            timeInMillis = calendar.timeInMillis
        }
        dateKey(gregorian)
    } catch (_: Exception) {
        null
    }
}

private fun displayCalendarMonthKey(dateKey: String, type: String): String {
    return try {
        val parts = dateKey.split("/")
        val gregorian = Calendar.getInstance().apply {
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 12, 0, 0)
        }
        val display = createDisplayCalendar(type, gregorian.timeInMillis)
        String.format(
            Locale.US,
            "%04d/%02d",
            display.get(IcuCalendar.YEAR),
            display.get(IcuCalendar.MONTH) + 1
        )
    } catch (_: Exception) {
        ""
    }
}

private fun calendarTypeName(type: String): String = when (type) {
    CALENDAR_GREGORIAN -> "میلادی"
    CALENDAR_UMM_AL_QURA -> "قمری (ام‌القری)"
    else -> "شمسی"
}

// --------------------------------------------------
// SHIFT SYSTEM
// --------------------------------------------------

private fun shiftName(code: String): String = when (code) {
    "D" -> "شیفت صبح"
    "E" -> "شیفت عصر"
    "N" -> "شیفت شب"
    "OFF" -> "استراحت"
    else -> "بدون شیفت"
}

private fun shiftHours(code: String): String = when (code) {
    "D" -> "07:00 تا 14:00"
    "E" -> "14:00 تا 21:00"
    "N" -> "21:00 تا 07:30 روز بعد"
    "OFF" -> "روز استراحت"
    else -> ""
}

private fun shiftDurationMinutes(code: String): Int = when (code) {
    "D", "E" -> 7 * 60
    "N" -> 10 * 60 + 30
    else -> 0
}

private data class ShiftStatus(
    val code: String,
    val title: String,
    val hours: String,
    val message: String,
    val active: Boolean,
    val remainingMinutes: Int,
    val isPreviousNight: Boolean = false
)

private fun getShiftStatus(
    shifts: Map<String, String>,
    now: Calendar
): ShiftStatus {
    val today = dateKey(now)

    val yesterday = Calendar.getInstance().apply {
        timeInMillis = now.timeInMillis
        add(Calendar.DAY_OF_MONTH, -1)
    }.let { dateKey(it) }

    val minute = now.get(Calendar.HOUR_OF_DAY) * 60 +
        now.get(Calendar.MINUTE)

    val todayCode = shifts[today]
    val yesterdayCode = shifts[yesterday]

    // شیفت شب روز قبل تا ساعت 07:30 ادامه دارد.
    if (yesterdayCode == "N" && minute < 450) {
        return ShiftStatus(
            "N",
            "🌙 شیفت شب",
            shiftHours("N"),
            "در حال انجام شیفت شب روز قبل هستی.",
            true,
            450 - minute,
            true
        )
    }

    val activeCode = when {
        todayCode == "D" && minute in 420 until 840 -> "D"
        todayCode == "E" && minute in 840 until 1260 -> "E"
        todayCode == "N" && minute >= 1260 -> "N"
        else -> null
    }

    if (activeCode != null) {
        val end = when (activeCode) {
            "D" -> 840
            "E" -> 1260
            else -> 1890
        }

        val remaining = end - minute

        return ShiftStatus(
            activeCode,
            "در حال انجام ${shiftName(activeCode)}",
            shiftHours(activeCode),
            "زمان باقی‌مانده تا پایان: ${formatTaskDuration(remaining)}",
            true,
            remaining
        )
    }

    if (todayCode == "OFF") {
        return ShiftStatus(
            "OFF",
            "🏖️ روز استراحت",
            shiftHours("OFF"),
            "امروز روز استراحت توست. برای کارهای شخصی زمان آزاد داری.",
            false,
            0
        )
    }

    val next = when {
        todayCode == "D" && minute < 420 -> "D"
        todayCode == "E" && minute < 840 -> "E"
        todayCode == "N" && minute < 1260 -> "N"
        else -> null
    }

    if (next != null) {
        val start = when (next) {
            "D" -> 420
            "E" -> 840
            else -> 1260
        }

        return ShiftStatus(
            next,
            "⏳ ${shiftName(next)} در پیش است",
            shiftHours(next),
            "زمان باقی‌مانده تا شروع: ${formatTaskDuration(start - minute)}",
            false,
            start - minute
        )
    }

    return ShiftStatus(
        "",
        "شیفتی برای امروز ثبت نشده",
        "",
        "برای مشاهده وضعیت دقیق، شیفت امروز را در تقویم ثبت کن.",
        false,
        0
    )
}

// بازه کاری شیفت برای بررسی تداخل برنامه‌ها
private fun taskOverlapsShift(
    task: Task,
    shifts: Map<String, String>
): Boolean {
    val taskDateParts = task.date.split("/")
    if (taskDateParts.size != 3) return false
    val taskDate = Calendar.getInstance().apply {
        set(
            taskDateParts[0].toIntOrNull() ?: return false,
            (taskDateParts[1].toIntOrNull() ?: return false) - 1,
            taskDateParts[2].toIntOrNull() ?: return false,
            0, 0, 0
        )
        set(Calendar.MILLISECOND, 0)
    }
    val thisDateKey = dateKey(taskDate)
    val previousDateKey = (taskDate.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, -1)
    }.let { dateKey(it) }

    val startParts = task.startTime.split(":")
    val taskStart = (startParts.getOrNull(0)?.toIntOrNull() ?: return false) * 60 +
        (startParts.getOrNull(1)?.toIntOrNull() ?: return false)
    val duration = taskDurationMinutes(task.startTime, task.endTime)
    if (duration <= 0) return false
    val taskEnd = taskStart + duration

    val shiftRanges = mutableListOf<Pair<Int, Int>>()
    when (shifts[thisDateKey]) {
        "D" -> shiftRanges += 420 to 840
        "E" -> shiftRanges += 840 to 1260
        "N" -> shiftRanges += 1260 to 1890
    }
    if (shifts[previousDateKey] == "N") {
        shiftRanges += 0 to 450
    }

    return shiftRanges.any { (shiftStart, shiftEnd) ->
        listOf(-1440, 0, 1440).any { offset ->
            val start = taskStart + offset
            val end = taskEnd + offset
            start < shiftEnd && end > shiftStart
        }
    }
}

// --------------------------------------------------
// DIGITAL CLOCK
// --------------------------------------------------

@Composable
fun DigitalClockCard() {
    val calendarType = LocalCalendarType.current
    var now by remember { mutableStateOf(Calendar.getInstance()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(1000L)
        }
    }

    val time = String.format(
        Locale.US,
        "%02d:%02d:%02d",
        now.get(Calendar.HOUR_OF_DAY),
        now.get(Calendar.MINUTE),
        now.get(Calendar.SECOND)
    )

    val weekdays = listOf(
        "", "یکشنبه", "دوشنبه", "سه‌شنبه",
        "چهارشنبه", "پنجشنبه", "جمعه", "شنبه"
    )

    val colors = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            colors.primary.copy(alpha = 0.16f),
                            colors.surface,
                            colors.secondary.copy(alpha = 0.10f)
                        )
                    )
                )
                .padding(vertical = 24.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "TIME MASTER",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = colors.primary
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    toPersianDigits(time),
                    fontSize = 43.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.primary,
                    maxLines = 1
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    weekdays[now.get(Calendar.DAY_OF_WEEK)],
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    formatDateForDisplay(dateKey(now), calendarType),
                    fontSize = 15.sp,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

// --------------------------------------------------
// TASK STORAGE
// --------------------------------------------------

fun loadTasks(context: Context): List<Task> {
    val prefs = context.getSharedPreferences(
        "TimeMasterData",
        Context.MODE_PRIVATE
    )

    val json = prefs.getString("tasks", "[]") ?: "[]"
    val result = mutableListOf<Task>()

    try {
        val array = JSONArray(json)

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)

            result.add(
                Task(
                    title = item.getString("title"),
                    date = item.getString("date"),
                    startTime = item.getString("startTime"),
                    endTime = item.getString("endTime"),
                    priority = item.getString("priority"),
                    description = item.optString("description", ""),
                    id = item.optString("id").ifBlank {
                        UUID.randomUUID().toString()
                    },
                    completed = item.optBoolean("completed", false)
                )
            )
        }
    } catch (_: Exception) {
        return emptyList()
    }

    return result
}

fun saveTasks(context: Context, tasks: List<Task>) {
    val array = JSONArray()

    tasks.forEach { task ->
        val item = JSONObject()

        item.put("id", task.id)
        item.put("title", task.title)
        item.put("date", task.date)
        item.put("startTime", task.startTime)
        item.put("endTime", task.endTime)
        item.put("priority", task.priority)
        item.put("description", task.description)
        item.put("completed", task.completed)

        array.put(item)
    }

    context.getSharedPreferences(
        "TimeMasterData",
        Context.MODE_PRIVATE
    )
        .edit()
        .putString("tasks", array.toString())
        .apply()
}

// --------------------------------------------------
// SHIFT STORAGE
// --------------------------------------------------

fun loadShifts(context: Context): Map<String, String> {
    val prefs = context.getSharedPreferences(
        "TimeMasterData",
        Context.MODE_PRIVATE
    )

    val json = prefs.getString("shifts", "{}") ?: "{}"
    val result = mutableMapOf<String, String>()

    try {
        val obj = JSONObject(json)
        val keys = obj.keys()

        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.optString(key)

            if (value in listOf("D", "E", "N", "OFF")) {
                result[key] = value
            }
        }
    } catch (_: Exception) {
        return emptyMap()
    }

    return result
}

fun saveShifts(context: Context, shifts: Map<String, String>) {
    val json = JSONObject()

    shifts.forEach { (date, code) ->
        json.put(date, code)
    }

    context.getSharedPreferences(
        "TimeMasterData",
        Context.MODE_PRIVATE
    )
        .edit()
        .putString("shifts", json.toString())
        .apply()
}

// --------------------------------------------------
// MAIN ACTIVITY
// --------------------------------------------------

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                TimeMasterApp()
            }
        }
    }
}

@Composable
fun TimeMasterApp() {
    val context = LocalContext.current

    val appearancePrefs = remember {
        context.getSharedPreferences(
            "TimeMasterAppearance",
            Context.MODE_PRIVATE
        )
    }

    var themeId by remember {
        mutableIntStateOf(
            appearancePrefs.getInt("theme_id", THEME_GOLD).coerceIn(0, 3)
        )
    }

    var animations by remember {
        mutableStateOf(
            appearancePrefs.getBoolean("animations", true)
        )
    }

    var calendarType by remember {
        mutableStateOf(
            appearancePrefs.getString("calendar_type", CALENDAR_PERSIAN)
                ?: CALENDAR_PERSIAN
        )
    }

    MaterialTheme(colorScheme = getThemeScheme(themeId)) {
        CompositionLocalProvider(
            LocalMotionEnabled provides animations,
            LocalCalendarType provides calendarType
        ) {
            TimeMasterHome(
                themeId = themeId,
                animations = animations,
                calendarType = calendarType,
                onCalendarChange = {
                    calendarType = it
                    appearancePrefs.edit().putString("calendar_type", it).apply()
                },
                onThemeChange = {
                    themeId = it
                    saveAppearance(context, themeId, animations)
                },
                onAnimationChange = {
                    animations = it
                    saveAppearance(context, themeId, animations)
                }
            )
        }
    }
}

// --------------------------------------------------
// HOME AND NAVIGATION
// --------------------------------------------------

@Composable
fun TimeMasterHome(
    themeId: Int,
    animations: Boolean,
    calendarType: String,
    onCalendarChange: (String) -> Unit,
    onThemeChange: (Int) -> Unit,
    onAnimationChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tasks by remember {
        mutableStateOf(loadTasks(context))
    }

    var shifts by remember {
        mutableStateOf(loadShifts(context))
    }

    var selectedPage by remember {
        mutableStateOf("dashboard")
    }

    var showEditor by remember {
        mutableStateOf(false)
    }

    var editingTask by remember {
        mutableStateOf<Task?>(null)
    }

    var taskToDelete by remember {
        mutableStateOf<Task?>(null)
    }

    val drawerState = rememberDrawerState(
        initialValue = DrawerValue.Closed
    )

    // --------------------------------------------------
    // BACK BUTTON MANAGEMENT
    // --------------------------------------------------

    var lastBackPressed by remember {
        mutableLongStateOf(0L)
    }

    BackHandler(
        enabled = !showEditor && taskToDelete == null
    ) {
        when {
            drawerState.isOpen -> {
                scope.launch {
                    drawerState.close()
                }
            }

            selectedPage != "dashboard" -> {
                selectedPage = "dashboard"
                lastBackPressed = 0L
            }

            else -> {
                val currentTime = System.currentTimeMillis()

                if (currentTime - lastBackPressed < 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressed = currentTime

                    Toast.makeText(
                        context,
                        "برای خروج، دوباره دکمه بازگشت را بزنید",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val today = currentDate()
    val todayTasks = tasks.filter { it.date == today }

    val completed = todayTasks.count { it.completed }

    val progress = if (todayTasks.isEmpty()) {
        0f
    } else {
        completed.toFloat() / todayTasks.size
    }

    val upcomingTasks = tasks
        .filter { it.date >= today }
        .sortedWith(
            compareBy<Task> { it.date }.thenBy { it.startTime }
        )

    val pageTitle = when (selectedPage) {
        "dashboard" -> "داشبورد امروز"
        "tasks" -> "مدیریت برنامه‌ها"
        "progress" -> "آمار و پیشرفت"
        "shifts" -> "مدیریت شیفت‌ها"
        "settings" -> "تنظیمات"
        "appearance" -> "ظاهر برنامه"
        else -> "Time Master"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(300.dp)
            ) {
                Spacer(Modifier.height(24.dp))

                Text(
                    "TIME MASTER",
                    modifier = Modifier.padding(20.dp),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    "مدیریت زمان و زندگی",
                    modifier = Modifier.padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 20.dp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                DrawerItem(
                    "🏠  داشبورد امروز",
                    selectedPage == "dashboard"
                ) {
                    selectedPage = "dashboard"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    "📋  برنامه‌های من",
                    selectedPage == "tasks"
                ) {
                    selectedPage = "tasks"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    "📊  آمار و پیشرفت",
                    selectedPage == "progress"
                ) {
                    selectedPage = "progress"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    "🕒  مدیریت شیفت‌ها",
                    selectedPage == "shifts"
                ) {
                    selectedPage = "shifts"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    "⚙️  تنظیمات",
                    selectedPage == "settings"
                ) {
                    selectedPage = "settings"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    "🎨  ظاهر برنامه",
                    selectedPage == "appearance"
                ) {
                    selectedPage = "appearance"
                    scope.launch { drawerState.close() }
                }

                Spacer(Modifier.weight(1f))
                HorizontalDivider()

                Text(
                    "Time Master | نسخه ارتقایافته",
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MasterButton(
                            text = "☰",
                            onClick = {
                                scope.launch { drawerState.open() }
                            },
                            modifier = Modifier.width(54.dp),
                            style = MasterButtonStyle.SECONDARY
                        )

                        Spacer(Modifier.width(12.dp))

                        Text(
                            pageTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        ) { padding ->

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (selectedPage) {

                    "dashboard" -> DashboardPage(
                        today = today,
                        todayTasks = todayTasks,
                        upcomingTasks = upcomingTasks,
                        progress = progress,
                        shifts = shifts,
                        onAdd = {
                            editingTask = null
                            showEditor = true
                        },
                        onEdit = {
                            editingTask = it
                            showEditor = true
                        },
                        onDelete = {
                            taskToDelete = it
                        },
                        onComplete = { task, checked ->
                            val updated = tasks.map {
                                if (it.id == task.id) {
                                    it.copy(completed = checked)
                                } else {
                                    it
                                }
                            }

                            tasks = updated
                            saveTasks(context, updated)
                        }
                    )

                    "tasks" -> TasksPage(
                        tasks = tasks,
                        onAdd = {
                            editingTask = null
                            showEditor = true
                        },
                        onEdit = {
                            editingTask = it
                            showEditor = true
                        },
                        onDelete = {
                            taskToDelete = it
                        },
                        onComplete = { task, checked ->
                            val updated = tasks.map {
                                if (it.id == task.id) {
                                    it.copy(completed = checked)
                                } else {
                                    it
                                }
                            }

                            tasks = updated
                            saveTasks(context, updated)
                        }
                    )

                    "progress" -> ProgressPage(
                        tasks = tasks,
                        todayTasks = todayTasks,
                        progress = progress,
                        shifts = shifts
                    )

                    "shifts" -> ShiftsPage(
                        shifts = shifts,
                        onShiftsChange = { updated ->
                            shifts = updated
                            saveShifts(context, updated)
                        }
                    )

                    "settings" -> SettingsPage(
                        onAppearanceClick = { selectedPage = "appearance" },
                        calendarType = calendarType,
                        onCalendarChange = onCalendarChange
                    )

                    "appearance" -> AppearancePage(
                        themeId = themeId,
                        animations = animations,
                        onThemeChange = onThemeChange,
                        onAnimationChange = onAnimationChange
                    )
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorDialog(
            initialTask = editingTask,
            onDismiss = {
                showEditor = false
                editingTask = null
            },
            onSave = { updatedTask ->

                val updated = if (editingTask == null) {
                    tasks + updatedTask
                } else {
                    tasks.map { old ->
                        if (old.id == updatedTask.id) {
                            updatedTask.copy(completed = old.completed)
                        } else {
                            old
                        }
                    }
                }

                tasks = updated
                saveTasks(context, updated)

                showEditor = false
                editingTask = null
            }
        )
    }

    val deleting = taskToDelete

    if (deleting != null) {
        AlertDialog(
            onDismissRequest = {
                taskToDelete = null
            },
            title = {
                Text("حذف برنامه")
            },
            text = {
                Text("آیا برنامه «${deleting.title}» حذف شود؟")
            },
            confirmButton = {
                MasterButton(
                    text = "حذف",
                    style = MasterButtonStyle.DANGER,
                    onClick = {
                        val updated = tasks.filterNot {
                            it.id == deleting.id
                        }

                        tasks = updated
                        saveTasks(context, updated)
                        taskToDelete = null
                    }
                )
            },
            dismissButton = {
                MasterButton(
                    text = "انصراف",
                    style = MasterButtonStyle.SECONDARY,
                    onClick = {
                        taskToDelete = null
                    }
                )
            }
        )
    }
}

// --------------------------------------------------
// DRAWER
// --------------------------------------------------

@Composable
fun DrawerItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(title, fontSize = 15.sp)
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(
            horizontal = 12.dp,
            vertical = 4.dp
        ),
        shape = RoundedCornerShape(14.dp)
    )
}

// --------------------------------------------------
// APPEARANCE SETTINGS
// --------------------------------------------------

@Composable
fun AppearancePage(
    themeId: Int,
    animations: Boolean,
    onThemeChange: (Int) -> Unit,
    onAnimationChange: (Boolean) -> Unit
) {
    val themeNames = listOf(
        "مشکی و طلایی",
        "آبی مدرن",
        "آبی روشن",
        "سبز فیروزه‌ای"
    )

    val themeDescriptions = listOf(
        "تم اصلی و پیش‌فرض Time Master",
        "تم تیره با رنگ آبی",
        "تم روشن و ساده",
        "تم تیره با رنگ سبز فیروزه‌ای"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text(
            "شخصی‌سازی ظاهر",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "تم مورد علاقه خودت را انتخاب کن.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "تم‌های آماده",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        themeNames.forEachIndexed { index, name ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable {
                        onThemeChange(index)
                    },
                shape = RoundedCornerShape(16.dp),
                border = if (themeId == index) {
                    BorderStroke(
                        2.dp,
                        MaterialTheme.colorScheme.primary
                    )
                } else {
                    null
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )

                        Spacer(Modifier.height(5.dp))

                        Text(
                            themeDescriptions[index],
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                    RadioButton(
                        selected = themeId == index,
                        onClick = {
                            onThemeChange(index)
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))

        Text(
            "تنظیمات انیمیشن",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "انیمیشن‌های ظریف",
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        "فعال یا غیرفعال کردن جلوه‌های حرکتی برنامه",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }

                Switch(
                    checked = animations,
                    onCheckedChange = onAnimationChange
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        InfoCard(
            "ذخیره تنظیمات",
            "انتخاب تم و وضعیت انیمیشن به‌صورت خودکار روی گوشی ذخیره می‌شود."
        )
    }
}

// --------------------------------------------------
// SHIFT STATUS CARD
// --------------------------------------------------

@Composable
private fun ShiftStatusCard(status: ShiftStatus) {
    val colors = MaterialTheme.colorScheme

    val background = when (status.code) {
        "D" -> Color(0xFFB88B24)
        "E" -> Color(0xFF3678C8)
        "N" -> Color(0xFF7852B5)
        "OFF" -> Color(0xFF398B69)
        else -> colors.surfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.surface
        ),
        border = BorderStroke(
            1.dp,
            colors.primary.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            background.copy(alpha = 0.18f),
                            colors.surface
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Text(
                "🕒 وضعیت شیفت کاری",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Text(
                status.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.primary
            )

            if (status.hours.isNotBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(status.hours, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(8.dp))

            Text(
                status.message,
                color = colors.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
    }
}

// --------------------------------------------------
// DASHBOARD
// --------------------------------------------------

@Composable
fun DashboardPage(
    today: String,
    todayTasks: List<Task>,
    upcomingTasks: List<Task>,
    progress: Float,
    shifts: Map<String, String>,
    onAdd: () -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onComplete: (Task, Boolean) -> Unit
) {
    var now by remember {
        mutableStateOf(Calendar.getInstance())
    }

    LaunchedEffect(Unit) {
        while (true) {
            now = Calendar.getInstance()
            delay(60_000L)
        }
    }

    val shiftStatus = getShiftStatus(shifts, now)

    val completed = todayTasks.count { it.completed }
    val pending = todayTasks.count { !it.completed }

    val conflictingTasks = todayTasks.filter {
        !it.completed && taskOverlapsShift(it, shifts)
    }

    val freeTasks = todayTasks.filter {
        !it.completed && !taskOverlapsShift(it, shifts)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text(
            "سلام! خوش آمدی 👋",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Time Master",
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(18.dp))

        DigitalClockCard()

        Spacer(Modifier.height(16.dp))

        InfoCard(
            "📅 امروز",
            formatDateForDisplay(today, LocalCalendarType.current)
        )

        Spacer(Modifier.height(14.dp))

        ShiftStatusCard(shiftStatus)

        Spacer(Modifier.height(18.dp))

        Text(
            "خلاصه امروز",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryCard(
                "برنامه‌ها",
                todayTasks.size.toString(),
                Modifier.weight(1f)
            )

            SummaryCard(
                "انجام شده",
                completed.toString(),
                Modifier.weight(1f)
            )

            SummaryCard(
                "باقی‌مانده",
                pending.toString(),
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "پیشرفت امروز",
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Text("${(progress * 100).toInt()} درصد تکمیل شده")
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "برنامه‌های مناسب زمان آزاد",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        if (shiftStatus.active && conflictingTasks.isNotEmpty()) {
            InfoCard(
                "⚠️ برنامه‌های هم‌زمان با شیفت",
                "${conflictingTasks.size} برنامه با ساعت کاری تو هم‌پوشانی دارند. در صورت نیاز زمان آن‌ها را تغییر بده."
            )

            Spacer(Modifier.height(10.dp))
        }

        if (freeTasks.isEmpty()) {
            InfoCard(
                "📭 برنامه آزاد باقی‌مانده‌ای نیست",
                if (todayTasks.isEmpty()) {
                    "برای امروز هنوز برنامه‌ای ثبت نکرده‌ای."
                } else {
                    "برنامه‌های باقی‌مانده با ساعت شیفت تداخل دارند یا همه انجام شده‌اند."
                }
            )
        } else {
            freeTasks.forEach { task ->
                TaskCard(
                    task = task,
                    onEdit = { onEdit(task) },
                    onDelete = { onDelete(task) },
                    onComplete = {
                        onComplete(task, it)
                    }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "برنامه‌های پیش رو",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        if (upcomingTasks.isEmpty()) {
            InfoCard(
                "📭 برنامه‌ای وجود ندارد",
                "اولین برنامه خودت را اضافه کن."
            )
        } else {
            upcomingTasks.take(5).forEach { task ->
                TaskCard(
                    task = task,
                    onEdit = { onEdit(task) },
                    onDelete = { onDelete(task) },
                    onComplete = {
                        onComplete(task, it)
                    }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        MasterButton(
            text = "＋ افزودن برنامه جدید",
            onClick = onAdd,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        )

        Spacer(Modifier.height(25.dp))
    }
}

// --------------------------------------------------
// TASKS PAGE
// --------------------------------------------------

@Composable
fun TasksPage(
    tasks: List<Task>,
    onAdd: () -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onComplete: (Task, Boolean) -> Unit
) {
    var filter by remember {
        mutableStateOf("همه")
    }

    val filtered = when (filter) {
        "انجام نشده" -> tasks.filter { !it.completed }
        "انجام شده" -> tasks.filter { it.completed }
        else -> tasks
    }.sortedWith(
        compareBy<Task> { it.date }.thenBy { it.startTime }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text(
            "تمام برنامه‌های ثبت‌شده",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("همه", "انجام نشده", "انجام شده").forEach {
                FilterChip(
                    selected = filter == it,
                    onClick = { filter = it },
                    label = { Text(it) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Text("تعداد کل: ${tasks.size}")

        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            InfoCard(
                "برنامه‌ای پیدا نشد",
                "برای شروع یک برنامه جدید اضافه کن."
            )
        }

        filtered.forEach { task ->
            TaskCard(
                task = task,
                onEdit = { onEdit(task) },
                onDelete = { onDelete(task) },
                onComplete = {
                    onComplete(task, it)
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        MasterButton(
            text = "＋ افزودن برنامه",
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(25.dp))
    }
}

// --------------------------------------------------
// PROGRESS PAGE
// --------------------------------------------------

@Composable
fun ProgressPage(
    tasks: List<Task>,
    todayTasks: List<Task>,
    progress: Float,
    shifts: Map<String, String>
) {
    val completedAll = tasks.count { it.completed }
    val pendingAll = tasks.size - completedAll

    val totalMinutes = tasks.sumOf {
        taskDurationMinutes(it.startTime, it.endTime)
    }

    val today = currentDate()
    val calendarType = LocalCalendarType.current
    val monthPrefix = displayCalendarMonthKey(today, calendarType)

    val monthShifts = shifts.filterKeys {
        displayCalendarMonthKey(it, calendarType) == monthPrefix
    }

    val dCount = monthShifts.values.count { it == "D" }
    val eCount = monthShifts.values.count { it == "E" }
    val nCount = monthShifts.values.count { it == "N" }
    val offCount = monthShifts.values.count { it == "OFF" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text(
            "گزارش عملکرد",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(18.dp))

        InfoCard(
            "🎯 پیشرفت امروز",
            "${(progress * 100).toInt()} درصد"
        )

        Spacer(Modifier.height(14.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "درصد پیشرفت امروز",
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "${todayTasks.count { it.completed }} از ${todayTasks.size} برنامه انجام شده"
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        SummaryCard(
            "کل برنامه‌ها",
            tasks.size.toString(),
            Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        SummaryCard(
            "برنامه‌های انجام شده",
            completedAll.toString(),
            Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        SummaryCard(
            "برنامه‌های باقی‌مانده",
            pendingAll.toString(),
            Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "⌛ مجموع مدت برنامه‌ها",
            formatTaskDuration(totalMinutes)
        )

        Spacer(Modifier.height(22.dp))

        Text(
            "گزارش شیفت‌های ماه جاری",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard(
                "صبح D",
                dCount.toString(),
                Modifier.weight(1f)
            )

            SummaryCard(
                "عصر E",
                eCount.toString(),
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard(
                "شب N",
                nCount.toString(),
                Modifier.weight(1f)
            )

            SummaryCard(
                "استراحت",
                offCount.toString(),
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "این آمار بر اساس برنامه‌ها و شیفت‌های ثبت‌شده محاسبه می‌شود.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

// --------------------------------------------------
// MONTHLY SHIFT MANAGER
// --------------------------------------------------

@Composable
fun ShiftsPage(
    shifts: Map<String, String>,
    onShiftsChange: (Map<String, String>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val today = currentDate()
    val calendarType = LocalCalendarType.current

    var calendarMonthMillis by remember(calendarType) {
        mutableLongStateOf(
            createDisplayCalendar(calendarType, System.currentTimeMillis()).apply {
                set(IcuCalendar.DAY_OF_MONTH, 1)
            }.timeInMillis
        )
    }

    var selectedDate by remember { mutableStateOf(today) }
    var showDialog by remember { mutableStateOf(false) }
    var dialogCode by remember { mutableStateOf("OFF") }

    val monthCalendar = createDisplayCalendar(calendarType, calendarMonthMillis).apply {
        set(IcuCalendar.DAY_OF_MONTH, 1)
    }
    val year = monthCalendar.get(IcuCalendar.YEAR)
    val month = monthCalendar.get(IcuCalendar.MONTH)
    val daysInMonth = monthCalendar.getActualMaximum(IcuCalendar.DAY_OF_MONTH)
    val firstDayOffset = Calendar.getInstance().apply {
        timeInMillis = monthCalendar.timeInMillis
    }.get(Calendar.DAY_OF_WEEK) - 1

    val calendarDays = buildList<Int?> {
        repeat(firstDayOffset) { add(null) }
        for (day in 1..daysInMonth) add(day)
    }

    val weekDays = listOf(
        "یکشنبه", "دوشنبه", "سه‌شنبه",
        "چهارشنبه", "پنجشنبه", "جمعه", "شنبه"
    )

    val monthName = String.format(Locale.US, "%04d/%02d", year, month + 1)
    val monthShifts = shifts.filterKeys {
        displayCalendarMonthKey(it, calendarType) == monthName
    }

    val dCount = monthShifts.values.count { it == "D" }
    val eCount = monthShifts.values.count { it == "E" }
    val nCount = monthShifts.values.count { it == "N" }
    val offCount = monthShifts.values.count { it == "OFF" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Text(
            "مدیریت شیفت‌های کاری",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            "برای ثبت شیفت، روز موردنظر را انتخاب کن.",
            color = colors.onSurfaceVariant,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MasterButton(
                    text = "ماه قبل",
                    style = MasterButtonStyle.SECONDARY,
                    onClick = {
                        calendarMonthMillis = createDisplayCalendar(
                            calendarType, calendarMonthMillis
                        ).apply {
                            add(IcuCalendar.MONTH, -1)
                            set(IcuCalendar.DAY_OF_MONTH, 1)
                        }.timeInMillis
                    }
                )

                Text(
                    toPersianDigits(monthName),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary
                )

                MasterButton(
                    text = "ماه بعد",
                    style = MasterButtonStyle.SECONDARY,
                    onClick = {
                        calendarMonthMillis = createDisplayCalendar(
                            calendarType, calendarMonthMillis
                        ).apply {
                            add(IcuCalendar.MONTH, 1)
                            set(IcuCalendar.DAY_OF_MONTH, 1)
                        }.timeInMillis
                    }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Text(
            "ساعت شیفت‌ها",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        InfoCard("☀️ شیفت D", "صبح: 07:00 تا 14:00")
        Spacer(Modifier.height(8.dp))

        InfoCard("🌇 شیفت E", "عصر: 14:00 تا 21:00")
        Spacer(Modifier.height(8.dp))

        InfoCard("🌙 شیفت N", "شب: 21:00 تا 07:30 روز بعد")
        Spacer(Modifier.height(8.dp))

        InfoCard("🏖️ استراحت", "بدون شیفت کاری")

        Spacer(Modifier.height(20.dp))

        Text(
            "تقویم ماهانه",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth()) {
            weekDays.forEach { day ->
                Box(
                    Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        day.take(2),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        calendarDays.chunked(7).forEach { week ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { day ->

                    if (day == null) {
                        Spacer(
                            Modifier
                                .weight(1f)
                                .aspectRatio(0.85f)
                        )
                    } else {

                        val date = displayCalendarDateToGregorianKey(
                            year, month + 1, day, calendarType
                        ) ?: today

                        val code = shifts[date]
                        val isToday = date == today

                        val backgroundColor = when (code) {
                            "D" -> Color(0xFFB88B24)
                            "E" -> Color(0xFF3678C8)
                            "N" -> Color(0xFF7852B5)
                            "OFF" -> Color(0xFF398B69)
                            else -> colors.surfaceVariant
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.85f)
                                .clickable {
                                    selectedDate = date
                                    dialogCode = code ?: "OFF"
                                    showDialog = true
                                },
                            shape = RoundedCornerShape(10.dp),
                            border = if (isToday) {
                                BorderStroke(2.dp, colors.primary)
                            } else {
                                null
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (code != null) {
                                    backgroundColor
                                } else {
                                    colors.surfaceVariant
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    toPersianDigits(day.toString()),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (code != null) {
                                        Color.White
                                    } else {
                                        colors.onSurface
                                    }
                                )

                                if (code != null) {
                                    Text(
                                        code,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                } else {
                                    Text(
                                        "＋",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                repeat(7 - week.size) {
                    Spacer(
                        Modifier
                            .weight(1f)
                            .aspectRatio(0.85f)
                    )
                }
            }

            Spacer(Modifier.height(5.dp))
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "گزارش شیفت‌های این ماه",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard(
                "صبح D",
                dCount.toString(),
                Modifier.weight(1f)
            )

            SummaryCard(
                "عصر E",
                eCount.toString(),
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryCard(
                "شب N",
                nCount.toString(),
                Modifier.weight(1f)
            )

            SummaryCard(
                "استراحت",
                offCount.toString(),
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(18.dp))

        val todayCode = shifts[today]

        InfoCard(
            "وضعیت امروز",
            if (todayCode == null) {
                "برای امروز هنوز شیفتی ثبت نشده است."
            } else {
                "${shiftName(todayCode)} | ${shiftHours(todayCode)}"
            }
        )

        Spacer(Modifier.height(25.dp))
    }

    if (showDialog) {

        val shiftOptions = listOf(
            "D" to "☀️ شیفت صبح",
            "E" to "🌇 شیفت عصر",
            "N" to "🌙 شیفت شب",
            "OFF" to "🏖️ روز استراحت"
        )

        AlertDialog(
            onDismissRequest = {
                showDialog = false
            },
            title = {
                Text(
                    "ثبت شیفت روز ${toPersianDigits(selectedDate)}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    shiftOptions.forEach { option ->

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dialogCode = option.first
                                }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = dialogCode == option.first,
                                onClick = {
                                    dialogCode = option.first
                                }
                            )

                            Spacer(Modifier.width(8.dp))

                            Column {
                                Text(
                                    option.second,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    shiftHours(option.first),
                                    fontSize = 12.sp,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                MasterButton(
                    text = "ذخیره شیفت",
                    onClick = {
                        val updated = shifts.toMutableMap()
                        updated[selectedDate] = dialogCode

                        onShiftsChange(updated)
                        showDialog = false
                    }
                )
            },
            dismissButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MasterButton(
                        text = "حذف",
                        style = MasterButtonStyle.DANGER,
                        onClick = {
                            val updated = shifts.toMutableMap()
                            updated.remove(selectedDate)

                            onShiftsChange(updated)
                            showDialog = false
                        }
                    )

                    MasterButton(
                        text = "انصراف",
                        style = MasterButtonStyle.SECONDARY,
                        onClick = {
                            showDialog = false
                        }
                    )
                }
            }
        )
    }
}

// --------------------------------------------------
// SETTINGS PAGE
// --------------------------------------------------

@Composable
fun SettingsPage(
    onAppearanceClick: () -> Unit,
    calendarType: String,
    onCalendarChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text(
            "تنظیمات برنامه",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(18.dp))

        Text(
            "📅 تقویم برنامه",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "تقویم انتخابی در نمایش تاریخ‌ها استفاده می‌شود؛ تاریخ‌های ذخیره‌شده برای حفظ اطلاعات قبلی میلادی باقی می‌مانند.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
        listOf(
            CALENDAR_GREGORIAN to "میلادی",
            CALENDAR_PERSIAN to "شمسی",
            CALENDAR_UMM_AL_QURA to "قمری (ام‌القری)"
        ).forEach { option ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clickable { onCalendarChange(option.first) },
                shape = RoundedCornerShape(14.dp),
                border = if (calendarType == option.first) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                } else null
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = calendarType == option.first,
                        onClick = { onCalendarChange(option.first) }
                    )
                    Text(option.second, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onAppearanceClick()
                },
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "🎨 ظاهر برنامه",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Spacer(Modifier.height(6.dp))

                    Text("انتخاب تم و تنظیم انیمیشن‌ها")
                }

                Text(
                    "‹",
                    fontSize = 28.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "💾 ذخیره اطلاعات",
            "اطلاعات برنامه‌ها و شیفت‌ها به‌صورت محلی روی گوشی ذخیره می‌شوند."
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "📱 نسخه برنامه",
            "Time Master"
        )
    }
}

// --------------------------------------------------
// TASK CARD
// --------------------------------------------------

@Composable
fun TaskCard(
    task: Task,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onComplete: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp)) {

            Text(
                task.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = if (task.completed) {
                    TextDecoration.LineThrough
                } else {
                    TextDecoration.None
                }
            )

            Spacer(Modifier.height(8.dp))

            Text("📅 تاریخ: ${formatDateForDisplay(task.date, LocalCalendarType.current)}")
            Text("⏰ ${task.startTime} تا ${task.endTime}")

            Text(
                "⌛ مدت: ${
                    formatTaskDuration(
                        taskDurationMinutes(
                            task.startTime,
                            task.endTime
                        )
                    )
                }"
            )

            Text("⭐ اولویت: ${task.priority}")

            if (task.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("توضیحات: ${task.description}")
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = task.completed,
                    onCheckedChange = onComplete
                )

                Text(
                    if (task.completed) {
                        "انجام شده"
                    } else {
                        "انجام نشده"
                    },
                    fontSize = 13.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MasterButton(
                    text = "ویرایش",
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    style = MasterButtonStyle.SECONDARY
                )

                MasterButton(
                    text = "حذف",
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    style = MasterButtonStyle.DANGER
                )
            }
        }
    }
}

// --------------------------------------------------
// INFORMATION CARD
// --------------------------------------------------

@Composable
fun InfoCard(
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// --------------------------------------------------
// SUMMARY CARD
// --------------------------------------------------

@Composable
fun SummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                value,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(6.dp))

            Text(
                title,
                fontSize = 13.sp
            )
        }
    }
}


@Composable
private fun CalendarDateInputDialog(
    initialDate: String,
    calendarType: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val parts = remember(initialDate, calendarType) {
        val split = initialDate.split("/")
        val gregorian = Calendar.getInstance().apply {
            if (split.size == 3) {
                set(
                    split[0].toIntOrNull() ?: get(Calendar.YEAR),
                    (split[1].toIntOrNull() ?: 1) - 1,
                    split[2].toIntOrNull() ?: 1,
                    12, 0, 0
                )
            }
        }
        val display = createDisplayCalendar(calendarType, gregorian.timeInMillis)
        Triple(
            display.get(IcuCalendar.YEAR).toString(),
            (display.get(IcuCalendar.MONTH) + 1).toString(),
            display.get(IcuCalendar.DAY_OF_MONTH).toString()
        )
    }
    var year by remember { mutableStateOf(parts.first) }
    var month by remember { mutableStateOf(parts.second) }
    var day by remember { mutableStateOf(parts.third) }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب تاریخ ${calendarTypeName(calendarType)}") },
        text = {
            Column {
                Text(
                    "سال، ماه و روز را وارد کن.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it.filter { ch -> ch.isDigit() }.take(4); invalid = false },
                        label = { Text("سال") },
                        modifier = Modifier.weight(1.2f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = month,
                        onValueChange = { month = it.filter { ch -> ch.isDigit() }.take(2); invalid = false },
                        label = { Text("ماه") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = day,
                        onValueChange = { day = it.filter { ch -> ch.isDigit() }.take(2); invalid = false },
                        label = { Text("روز") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                if (invalid) {
                    Text(
                        "تاریخ واردشده معتبر نیست.",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            MasterButton(
                text = "تأیید تاریخ",
                onClick = {
                    val result = displayCalendarDateToGregorianKey(
                        year.toIntOrNull() ?: 0,
                        month.toIntOrNull() ?: 0,
                        day.toIntOrNull() ?: 0,
                        calendarType
                    )
                    if (result == null) invalid = true else onSelect(result)
                }
            )
        },
        dismissButton = {
            MasterButton(
                text = "انصراف",
                onClick = onDismiss,
                style = MasterButtonStyle.SECONDARY
            )
        }
    )
}

// --------------------------------------------------
// TASK EDITOR
// --------------------------------------------------

@Composable
fun TaskEditorDialog(
    initialTask: Task?,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit
) {
    val context = LocalContext.current
    val calendarType = LocalCalendarType.current
    var showCalendarInput by remember { mutableStateOf(false) }

    var title by remember(initialTask?.id) {
        mutableStateOf(initialTask?.title ?: "")
    }

    var description by remember(initialTask?.id) {
        mutableStateOf(initialTask?.description ?: "")
    }

    val calendar = remember {
        Calendar.getInstance()
    }

    var date by remember(initialTask?.id) {
        mutableStateOf(initialTask?.date ?: currentDate())
    }

    var startTime by remember(initialTask?.id) {
        mutableStateOf(initialTask?.startTime ?: "09:00")
    }

    var endTime by remember(initialTask?.id) {
        mutableStateOf(initialTask?.endTime ?: "10:00")
    }

    var priority by remember(initialTask?.id) {
        mutableStateOf(initialTask?.priority ?: "متوسط")
    }

    var showError by remember {
        mutableStateOf(false)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialTask == null) {
                    "افزودن برنامه جدید"
                } else {
                    "ویرایش برنامه"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        showError = false
                    },
                    label = {
                        Text("عنوان برنامه")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                MasterButton(
                    text = "📅 انتخاب تاریخ: ${toPersianDigits(date)}",
                    onClick = {
                        showCalendarInput = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = MasterButtonStyle.SECONDARY
                )

                Spacer(Modifier.height(8.dp))

                MasterButton(
                    text = "🕘 ساعت شروع: $startTime",
                    onClick = {
                        val parts = startTime.split(":")

                        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
                        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                startTime = String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    h,
                                    m
                                )
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = MasterButtonStyle.SECONDARY
                )

                Spacer(Modifier.height(8.dp))

                MasterButton(
                    text = "🕙 ساعت پایان: $endTime",
                    onClick = {
                        val parts = endTime.split(":")

                        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 10
                        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                endTime = String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    h,
                                    m
                                )
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = MasterButtonStyle.SECONDARY
                )

                Spacer(Modifier.height(8.dp))

                val duration = taskDurationMinutes(
                    startTime,
                    endTime
                )

                if (duration > 0) {
                    Text(
                        "مدت فعالیت: ${formatTaskDuration(duration)}",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    "اولویت برنامه:",
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("کم", "متوسط", "زیاد").forEach { level ->
                        FilterChip(
                            selected = priority == level,
                            onClick = {
                                priority = level
                            },
                            label = {
                                Text(level)
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                    },
                    label = {
                        Text("توضیحات (اختیاری)")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                if (showError) {
                    Spacer(Modifier.height(8.dp))

                    Text(
                        "عنوان را وارد کن و ساعت شروع و پایان نباید یکسان باشند.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            MasterButton(
                text = if (initialTask == null) {
                    "ذخیره برنامه"
                } else {
                    "ذخیره تغییرات"
                },
                onClick = {
                    val duration = taskDurationMinutes(
                        startTime,
                        endTime
                    )

                    if (title.isNotBlank() && duration > 0) {
                        onSave(
                            Task(
                                title = title.trim(),
                                date = date,
                                startTime = startTime,
                                endTime = endTime,
                                priority = priority,
                                description = description.trim(),
                                id = initialTask?.id
                                    ?: UUID.randomUUID().toString(),
                                completed = initialTask?.completed ?: false
                            )
                        )
                    } else {
                        showError = true
                    }
                }
            )
        },
        dismissButton = {
            MasterButton(
                text = "انصراف",
                onClick = onDismiss,
                style = MasterButtonStyle.SECONDARY
            )
        }

    if (showCalendarInput) {
        CalendarDateInputDialog(
            initialDate = date,
            calendarType = calendarType,
            onDismiss = { showCalendarInput = false },
            onSelect = {
                date = it
                showCalendarInput = false
            }
        )
    }
    )
}
