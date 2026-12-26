package com.timemaster.ai

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
import kotlinx.coroutines.launch

private val TimeMasterGoldScheme = darkColorScheme(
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

fun taskDurationMinutes(startTime: String, endTime: String): Int {
    return try {
        val start = startTime.split(":")
        val end = endTime.split(":")

        val s = start[0].toInt() * 60 + start[1].toInt()
        val e = end[0].toInt() * 60 + end[1].toInt()

        if (s !in 0 until 1440 || e !in 0 until 1440) {
            return 0
        }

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
        java.util.Locale.US,
        "%04d/%02d/%02d",
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH)
    )
}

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
    ).edit()
        .putString("tasks", array.toString())
        .apply()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                MaterialTheme(colorScheme = TimeMasterGoldScheme) {
                    TimeMasterHome()
                }
            }
        }
    }
}

@Composable
fun TimeMasterHome() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tasks by remember {
        mutableStateOf(loadTasks(context))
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

    val today = currentDate()

    val todayTasks = tasks.filter {
        it.date == today
    }

    val completed = todayTasks.count {
        it.completed
    }

    val progress = if (todayTasks.isEmpty()) {
        0f
    } else {
        completed.toFloat() / todayTasks.size
    }

    val upcomingTasks = tasks
        .filter { it.date >= today }
        .sortedWith(
            compareBy<Task> { it.date }
                .thenBy { it.startTime }
        )

    val pageTitle = when (selectedPage) {
        "dashboard" -> "داشبورد امروز"
        "tasks" -> "مدیریت برنامه‌ها"
        "progress" -> "آمار و پیشرفت"
        "shifts" -> "مدیریت شیفت‌ها"
        "settings" -> "تنظیمات"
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
                    text = "TIME MASTER",
                    modifier = Modifier.padding(20.dp),
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "مدیریت زمان و زندگی",
                    modifier = Modifier.padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 20.dp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                DrawerItem(
                    title = "🏠  داشبورد امروز",
                    selected = selectedPage == "dashboard"
                ) {
                    selectedPage = "dashboard"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    title = "📋  برنامه‌های من",
                    selected = selectedPage == "tasks"
                ) {
                    selectedPage = "tasks"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    title = "📊  آمار و پیشرفت",
                    selected = selectedPage == "progress"
                ) {
                    selectedPage = "progress"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    title = "🕒  مدیریت شیفت‌ها",
                    selected = selectedPage == "shifts"
                ) {
                    selectedPage = "shifts"
                    scope.launch { drawerState.close() }
                }

                DrawerItem(
                    title = "⚙️  تنظیمات",
                    selected = selectedPage == "settings"
                ) {
                    selectedPage = "settings"
                    scope.launch { drawerState.close() }
                }

                Spacer(Modifier.weight(1f))

                HorizontalDivider()

                Text(
                    text = "Time Master | نسخه اولیه",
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

                        TextButton(
                            onClick = {
                                scope.launch {
                                    drawerState.open()
                                }
                            }
                        ) {
                            Text(
                                "☰",
                                fontSize = 27.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = pageTitle,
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
                        tasks = tasks,
                        today = today,
                        todayTasks = todayTasks,
                        upcomingTasks = upcomingTasks,
                        progress = progress,
                        onAdd = {
                            editingTask = null
                            showEditor = true
                        },
                        onEdit = { task ->
                            editingTask = task
                            showEditor = true
                        },
                        onDelete = { task ->
                            taskToDelete = task
                        },
                        onComplete = { task, checked ->
                            val updated = tasks.map {
                                if (it.id == task.id) {
                                    it.copy(completed = checked)
                                } else it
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
                        onEdit = { task ->
                            editingTask = task
                            showEditor = true
                        },
                        onDelete = { task ->
                            taskToDelete = task
                        },
                        onComplete = { task, checked ->
                            val updated = tasks.map {
                                if (it.id == task.id) {
                                    it.copy(completed = checked)
                                } else it
                            }

                            tasks = updated
                            saveTasks(context, updated)
                        }
                    )

                    "progress" -> ProgressPage(
                        tasks = tasks,
                        todayTasks = todayTasks,
                        progress = progress
                    )

                    "shifts" -> ShiftsPage()

                    "settings" -> SettingsPage()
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
                            updatedTask.copy(
                                completed = old.completed
                            )
                        } else old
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
                TextButton(
                    onClick = {
                        val updated = tasks.filterNot {
                            it.id == deleting.id
                        }

                        tasks = updated
                        saveTasks(context, updated)
                        taskToDelete = null
                    }
                ) {
                    Text(
                        "حذف",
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
}

@Composable
fun DrawerItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                title,
                fontSize = 15.sp
            )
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

@Composable
fun DashboardPage(
    tasks: List<Task>,
    today: String,
    todayTasks: List<Task>,
    upcomingTasks: List<Task>,
    progress: Float,
    onAdd: () -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onComplete: (Task, Boolean) -> Unit
) {

    val completed = todayTasks.count {
        it.completed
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

        InfoCard("📅 امروز", today)

        Spacer(Modifier.height(16.dp))

        Text(
            "داشبورد امروز",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                "برنامه امروز",
                todayTasks.size.toString(),
                Modifier.weight(1f)
            )

            SummaryCard(
                "انجام شده",
                completed.toString(),
                Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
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

        Spacer(Modifier.height(16.dp))

        InfoCard(
            "🕒 وضعیت شیفت کاری",
            "برای مدیریت شیفت‌ها از منوی کناری وارد بخش شیفت‌ها شو."
        )

        Spacer(Modifier.height(20.dp))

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
                    onComplete = { checked ->
                        onComplete(task, checked)
                    }
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Button(
            onClick = onAdd,
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                "＋ افزودن برنامه جدید",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(25.dp))
    }
}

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
        compareBy<Task> { it.date }
            .thenBy { it.startTime }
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
                onComplete = { checked ->
                    onComplete(task, checked)
                }
            )
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("＋ افزودن برنامه")
        }

        Spacer(Modifier.height(25.dp))
    }
}

@Composable
fun ProgressPage(
    tasks: List<Task>,
    todayTasks: List<Task>,
    progress: Float
) {

    val completedAll = tasks.count {
        it.completed
    }

    val pendingAll = tasks.size - completedAll

    val totalMinutes = tasks.sumOf {
        taskDurationMinutes(it.startTime, it.endTime)
    }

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

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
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

                Text("${todayTasks.count { it.completed }} از ${todayTasks.size} برنامه انجام شده")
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

        Spacer(Modifier.height(20.dp))

        Text(
            "این آمار بر اساس برنامه‌های ثبت‌شده محاسبه می‌شود.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

@Composable
fun ShiftsPage() {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {

        Text(
            "مدیریت شیفت‌های کاری",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(18.dp))

        InfoCard(
            "☀️ شیفت D",
            "صبح: 07:00 تا 14:00"
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "🌇 شیفت E",
            "عصر: 14:00 تا 21:00"
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "🌙 شیفت N",
            "شب: 21:00 تا 07:00 روز بعد"
        )

        Spacer(Modifier.height(20.dp))

        InfoCard(
            "وضعیت فعلی",
            "هنوز برنامه ماهانه شیفت‌ها ثبت نشده است."
        )

        Spacer(Modifier.height(18.dp))

        Text(
            "ثبت و ذخیره تقویم ماهانه شیفت‌ها در مرحله بعدی توسعه انجام می‌شود.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

@Composable
fun SettingsPage() {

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

        InfoCard(
            "🎨 ظاهر برنامه",
            "نسخه فعلی از تم تیره طلایی استفاده می‌کند."
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "💾 ذخیره اطلاعات",
            "اطلاعات برنامه‌ها به‌صورت محلی روی گوشی ذخیره می‌شوند."
        )

        Spacer(Modifier.height(12.dp))

        InfoCard(
            "📱 نسخه برنامه",
            "Time Master"
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "امکانات انتخاب تم، پشتیبان‌گیری و قفل برنامه در مراحل بعدی تکمیل می‌شوند.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
    }
}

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

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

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

            Text("📅 تاریخ: ${task.date}")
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

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = task.completed,
                    onCheckedChange = onComplete
                )

                Text(
                    if (task.completed) "انجام شده" else "انجام نشده",
                    fontSize = 13.sp
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                OutlinedButton(onClick = onEdit) {
                    Text("ویرایش")
                }

                OutlinedButton(onClick = onDelete) {
                    Text(
                        "حذف",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun InfoCard(
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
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
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                value,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(6.dp))

            Text(title, fontSize = 13.sp)
        }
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

                        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
                        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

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

                        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 10
                        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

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
            TextButton(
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
            ) {
                Text(
                    if (initialTask == null) {
                        "ذخیره برنامه"
                    } else {
                        "ذخیره تغییرات"
                    }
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
