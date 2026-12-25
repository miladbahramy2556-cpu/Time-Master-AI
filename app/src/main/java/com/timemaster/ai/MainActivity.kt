package com.timemaster.ai

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Task(
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val priority: String,
    val description: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                MaterialTheme {
                    TimeMasterHome()
                }
            }
        }
    }
}

fun loadTasks(context: Context): List<Task> {
    val prefs = context.getSharedPreferences(
        "TimeMasterData", Context.MODE_PRIVATE
    )

    val json = prefs.getString("tasks", "[]") ?: "[]"
    val result = mutableListOf<Task>()

    try {
        val array = JSONArray(json)

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)

            result.add(
                Task(
                    item.getString("title"),
                    item.getString("date"),
                    item.getString("startTime"),
                    item.getString("endTime"),
                    item.getString("priority"),
                    item.getString("description")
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

        item.put("title", task.title)
        item.put("date", task.date)
        item.put("startTime", task.startTime)
        item.put("endTime", task.endTime)
        item.put("priority", task.priority)
        item.put("description", task.description)

        array.put(item)
    }

    context.getSharedPreferences(
        "TimeMasterData", Context.MODE_PRIVATE
    ).edit()
        .putString("tasks", array.toString())
        .apply()
}

@Composable
fun TimeMasterHome() {

    val context = LocalContext.current

    var tasks by remember {
        mutableStateOf(loadTasks(context))
    }

    var showAddDialog by remember {
        mutableStateOf(false)
    }

    var showShiftDialog by remember {
        mutableStateOf(false)
    }

    val today = remember {
        val c = Calendar.getInstance()
        String.format(
            "%04d/%02d/%02d",
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )
    }

    val todayTasks = tasks.filter { it.date == today }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {

            Text(
                "سلام! خوش آمدی 👋",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                "Time Master",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(28.dp))

            Text(
                "داشبورد امروز",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {

                    Text(
                        "وضعیت برنامه امروز",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        if (todayTasks.isEmpty())
                            "هنوز برنامه‌ای ثبت نکرده‌ای."
                        else
                            "تعداد برنامه‌های امروز: ${todayTasks.size}"
                    )

                    Spacer(Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { 0f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        "وضعیت شیفت کاری",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text("هنوز شیفتی ثبت نشده است.")
                }
            }

            Spacer(Modifier.height(16.dp))

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {

                    Text(
                        "برنامه‌های پیش رو",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    if (tasks.isEmpty()) {
                        Text("هنوز برنامه‌ای ثبت نشده است.")
                    } else {
                        tasks.sortedWith(
                            compareBy<Task> { it.date }
                                .thenBy { it.startTime }
                        ).forEach { task ->

                            HorizontalDivider()

                            Spacer(Modifier.height(10.dp))

                            Text(
                                task.title,
                                fontWeight = FontWeight.Bold
                            )

                            Text("تاریخ: ${task.date}")

                            Text(
                                "ساعت: ${task.startTime} تا ${task.endTime}"
                            )

                            Text("اولویت: ${task.priority}")

                            if (task.description.isNotBlank()) {
                                Text("توضیحات: ${task.description}")
                            }

                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    showAddDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp)
            ) {
                Text(
                    "افزودن برنامه جدید",
                    fontSize = 16.sp
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    showShiftDialog = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("مدیریت شیفت‌های کاری")
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = {
                showAddDialog = false
            },
            onSave = { task ->
                val updated = tasks + task
                tasks = updated
                saveTasks(context, updated)
                showAddDialog = false
            }
        )
    }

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
                    "مدیریت شیفت‌های D، E و N در مرحله بعدی ساخته می‌شود."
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
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit
) {

    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    val calendar = remember {
        Calendar.getInstance()
    }

    var date by remember {
        mutableStateOf(
            String.format(
                "%04d/%02d/%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH)
            )
        )
    }

    var startTime by remember {
        mutableStateOf("09:00")
    }

    var endTime by remember {
        mutableStateOf("10:00")
    }

    var priority by remember {
        mutableStateOf("متوسط")
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text(
                "افزودن برنامه جدید",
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
                    onValueChange = { title = it },
                    label = { Text("عنوان برنامه") },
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
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                startTime = String.format(
                                    "%02d:%02d",
                                    hour,
                                    minute
                                )
                            },
                            9,
                            0,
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
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                endTime = String.format(
                                    "%02d:%02d",
                                    hour,
                                    minute
                                )
                            },
                            10,
                            0,
                            true
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ساعت پایان: $endTime")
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
                    onValueChange = { description = it },
                    label = { Text("توضیحات (اختیاری)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            }
        },

        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && endTime > startTime) {
                        onSave(
                            Task(
                                title.trim(),
                                date,
                                startTime,
                                endTime,
                                priority,
                                description.trim()
                            )
                        )
                    }
                }
            ) {
                Text("ذخیره برنامه")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
