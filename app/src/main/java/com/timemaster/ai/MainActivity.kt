
package com.timemaster.ai

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

private val TimeMasterGoldScheme = darkColorScheme(
    primary = Color(0xFFD4AF37),
    onPrimary = Color(0xFF111111),
    secondary = Color(0xFFFFD700),
    onSecondary = Color(0xFF111111),
    background = Color(0xFF101010),
    onBackground = Color(0xFFF5F5F5),
    surface = Color(0xFF1C1C1C),
    onSurface = Color(0xFFF5F5F5),
    surfaceVariant = Color(0xFF292929),
    onSurfaceVariant = Color(0xFFBDBDBD),
    error = Color(0xFFFF5252)
)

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

// محاسبه مدت فعالیت با پشتیبانی از عبور نیمه‌شب
fun taskDurationMinutes(startTime: String, endTime: String): Int {
    return try {
        val start = startTime.split(":")
        val end = endTime.split(":")

        val startMinutes =
            start[0].toInt() * 60 + start[1].toInt()

        val endMinutes =
            end[0].toInt() * 60 + end[1].toInt()

        if (
            startMinutes !in 0 until 1440 ||
            endMinutes !in 0 until 1440
        ) {
            return 0
        }

        (endMinutes - startMinutes + 1440) % 1440
    } catch (_: Exception) {
        0
    }
}

// نمایش مدت فعالیت
fun formatTaskDuration(minutes: Int): String {
    val hours = minutes / 60
    val remainingMinutes = minutes % 60

    return when {
        hours > 0 && remainingMinutes > 0 ->
            "$hours ساعت و $remainingMinutes دقیقه"

        hours > 0 ->
            "$hours ساعت"

        else ->
            "$remainingMinutes دقیقه"
    }
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                MaterialTheme(
                    colorScheme = TimeMasterGoldScheme
                ) {
                    TimeMasterHome()
                }
            }
        }
    }
}

// بارگذاری برنامه‌ها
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
                    id = item.optString("id")
                        .takeIf { it.isNotBlank() }
                        ?: UUID.randomUUID().toString(),

                    // سازگاری با اطلاعات نسخه‌های قبلی
                    completed = item.optBoolean("completed", false)
                )
            )
        }

    } catch (_: Exception) {
        return emptyList()
    }

    return result
}

// ذخیره برنامه‌ها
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
    ).edit()
        .putString("tasks", array.toString())
        .apply()
}

// تاریخ امروز
fun currentDate(): String {

    val c = Calendar.getInstance()

    return String.format(
        java.util.Locale.US,
        "%04d/%02d/%02d",
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH)
    )
}

@Composable
fun TimeMasterHome() {

    val context = LocalContext.current

    var tasks by remember {
        mutableStateOf(loadTasks(context))
    }

    var showEditorDialog by remember {
        mutableStateOf(false)
    }

    var editingTask by remember {
        mutableStateOf<Task?>(null)
    }

    var taskToDelete by remember {
        mutableStateOf<Task?>(null)
    }

    var showShiftDialog by remember {
        mutableStateOf(false)
    }

    val today = remember {
        currentDate()
    }

    val todayTasks = tasks.filter {
        it.date == today
    }

    val todayCompleted = todayTasks.count {
        it.completed
    }

    val upcomingTasks = tasks
        .filter { it.date >= today }
        .sortedWith(
            compareBy<Task> { it.date }
                .thenBy { it.startTime }
        )

    val primary = MaterialTheme.colorScheme.primary
    val background = MaterialTheme.colorScheme.background
    val surface = MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = background
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {

            // Header

            Text(
                text = "سلام! خوش آمدی 👋",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Time Master",
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = primary
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = "برنامه‌ریزی هوشمند، زندگی منظم‌تر",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            // Date card

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = primary
                )
            ) {

                Column(
                    modifier = Modifier.padding(20.dp)
                ) {

                    Text(
                        text = "امروز",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 15.sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = today,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "برای امروزت برنامه داشته باش!",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Dashboard

            Text(
                text = "داشبورد امروز",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = surface
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {

                        Text("📅", fontSize = 25.sp)

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "${todayTasks.size}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )

                        Text(
                            text = "برنامه امروز",
                            fontSize = 13.sp
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = surface
                    )
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {

                        Text("✅", fontSize = 25.sp)

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "$todayCompleted",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )

                        Text(
                            text = "انجام شده امروز",
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Progress card

            val progress = if (todayTasks.isEmpty()) {
                0f
            } else {
                todayCompleted.toFloat() / todayTasks.size
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier.padding(18.dp)
                ) {

                    Text(
                        text = "پیشرفت امروز",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "${(progress * 100).toInt()} درصد تکمیل شده",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Shift card

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier.padding(18.dp)
                ) {

                    Text(
                        text = "🕒 وضعیت شیفت کاری",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "هنوز شیفتی ثبت نشده است.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            showShiftDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("مدیریت شیفت‌ها")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Upcoming tasks

            Text(
                text = "برنامه‌های پیش رو",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(14.dp))

            if (upcomingTasks.isEmpty()) {

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp)
                    ) {

                        Text(
                            text = "📭",
                            fontSize = 32.sp
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "هنوز برنامه‌ای ثبت نکرده‌ای.",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "اولین برنامه‌ات را اضافه کن.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

            } else {

                upcomingTasks.take(5).forEach { task ->

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {

                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {

                            Text(
                                text = task.title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (task.completed)
                                    TextDecoration.LineThrough
                                else
                                    TextDecoration.None,
                                color = if (task.completed)
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                else
                                    MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(Modifier.height(8.dp))

                            Text("📅 تاریخ: ${task.date}")

                            Text(
                                "⏰ ${task.startTime} تا ${task.endTime}"
                            )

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

                            Spacer(Modifier.height(10.dp))

                            Row(
                                verticalAlignment =
                                    androidx.compose.ui.Alignment.CenterVertically
                            ) {

                                Checkbox(
                                    checked = task.completed,
                                    onCheckedChange = { checked ->

                                        val updated = tasks.map { oldTask ->
                                            if (oldTask.id == task.id) {
                                                oldTask.copy(
                                                    completed = checked
                                                )
                                            } else {
                                                oldTask
                                            }
                                        }

                                        tasks = updated
                                        saveTasks(context, updated)
                                    }
                                )

                                Text(
                                    text = if (task.completed)
                                        "انجام شده"
                                    else
                                        "علامت‌گذاری به‌عنوان انجام شده",
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                horizontalArrangement =
                                    Arrangement.spacedBy(8.dp)
                            ) {

                                OutlinedButton(
                                    onClick = {
                                        editingTask = task
                                        showEditorDialog = true
                                    }
                                ) {
                                    Text("ویرایش")
                                }

                                OutlinedButton(
                                    onClick = {
                                        taskToDelete = task
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor =
                                            MaterialTheme.colorScheme.error
                                    )
                                ) {
                                    Text("حذف")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Add task button

            Button(
                onClick = {
                    editingTask = null
                    showEditorDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(18.dp)
            ) {

                Text(
                    text = "＋ افزودن برنامه جدید",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(30.dp))
        }
    }

    // Add and edit dialog

    if (showEditorDialog) {

        TaskEditorDialog(
            initialTask = editingTask,

            onDismiss = {
                showEditorDialog = false
                editingTask = null
            },

            onSave = { updatedTask ->

                val updated = if (editingTask == null) {

                    tasks + updatedTask

                } else {

                    tasks.map { oldTask ->

                        if (oldTask.id == updatedTask.id) {
                            updatedTask.copy(
                                completed = oldTask.completed
                            )
                        } else {
                            oldTask
                        }
                    }
                }

                tasks = updated
                saveTasks(context, updated)

                showEditorDialog = false
                editingTask = null
            }
        )
    }

    // Delete confirmation

    val deletingTask = taskToDelete

    if (deletingTask != null) {

        AlertDialog(
            onDismissRequest = {
                taskToDelete = null
            },

            title = {
                Text("حذف برنامه")
            },

            text = {
                Text(
                    "آیا مطمئنی می‌خواهی برنامه «${deletingTask.title}» را حذف کنی؟"
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        val updated = tasks.filterNot {
                            it.id == deletingTask.id
                        }

                        tasks = updated
                        saveTasks(context, updated)
                        taskToDelete = null
                    }
                ) {

                    Text(
                        "بله، حذف شود",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        taskToDelete = null
                    }
                ) {
                    Text("انصراف")
                }
            }
        )
    }

    // Temporary shift dialog

    if (showShiftDialog) {

        AlertDialog(
            onDismissRequest = {
                showShiftDialog = false
            },

            title = {
                Text("مدیریت شیفت‌ها")
            },

            text = {
                Text(
                    "مدیریت شیفت‌های D، E و N در مرحله بعدی پیاده‌سازی می‌شود."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        showShiftDialog = false
                    }
                ) {
                    Text("متوجه شدم")
                }
            }
        )
    }
}

@Composable
fun TaskEditorDialog(
    initialTask: Task?,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit
) {

    val context = LocalContext.current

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
                if (initialTask == null)
                    "افزودن برنامه جدید"
                else
                    "ویرایش برنامه",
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

                OutlinedButton(
                    onClick = {

                        DatePickerDialog(
                            context,
                            { _, year, month, day ->

                                date = String.format(
                                    java.util.Locale.US,
                                    "%04d/%02d/%02d",
                                    year,
                                    month + 1,
                                    day
                                )
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("انتخاب تاریخ: $date")
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {

                        val parts = startTime.split(":")

                        val hour =
                            parts.getOrNull(0)?.toIntOrNull() ?: 9

                        val minute =
                            parts.getOrNull(1)?.toIntOrNull() ?: 0

                        TimePickerDialog(
                            context,
                            { _, h, m ->

                                startTime = String.format(
                                    java.util.Locale.US,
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ساعت شروع: $startTime")
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {

                        val parts = endTime.split(":")

                        val hour =
                            parts.getOrNull(0)?.toIntOrNull() ?: 10

                        val minute =
                            parts.getOrNull(1)?.toIntOrNull() ?: 0

                        TimePickerDialog(
                            context,
                            { _, h, m ->

                                endTime = String.format(
                                    java.util.Locale.US,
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ساعت پایان: $endTime")
                }

                Spacer(Modifier.height(8.dp))

                // Preview duration

                val duration = taskDurationMinutes(
                    startTime,
                    endTime
                )

                if (duration > 0) {

                    Text(
                        text = "مدت فعالیت: ${formatTaskDuration(duration)}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    "اولویت برنامه:",
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(4.dp)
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

            TextButton(
                onClick = {

                    val validDuration = taskDurationMinutes(
                        startTime,
                        endTime
                    )

                    if (
                        title.isNotBlank() &&
                        validDuration > 0
                    ) {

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
            ) {

                Text(
                    if (initialTask == null)
                        "ذخیره برنامه"
                    else
                        "ذخیره تغییرات"
                )
            }
        },

        dismissButton = {

            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
