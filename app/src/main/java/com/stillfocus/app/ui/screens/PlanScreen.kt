package com.stillfocus.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.core.TimetableBlock
import com.stillfocus.core.TimetableInputSubject
import com.stillfocus.core.generateStudyTimetable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(
    store: Store,
    snap: StoreSnapshot,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    var taskInput by remember { mutableStateOf("") }
    var taskSubject by remember(snap.subjects) { mutableStateOf(snap.subjects.firstOrNull() ?: "General") }
    var taskPriority by remember { mutableIntStateOf(1) }

    var chapterTitle by remember { mutableStateOf("") }
    var chapterSubject by remember(snap.subjects) { mutableStateOf(snap.subjects.firstOrNull() ?: "General") }
    var generatedTimetable by remember { mutableStateOf<List<TimetableBlock>>(emptyList()) }

    var subjectInput by remember { mutableStateOf("") }

    var examTitle by remember { mutableStateOf("") }
    var examSubject by remember(snap.subjects) { mutableStateOf(snap.subjects.firstOrNull() ?: "General") }
    var selectedExamDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    var startMin by remember { mutableIntStateOf(9 * 60) }
    var endMin by remember { mutableIntStateOf(11 * 60) }
    var daysMask by remember { mutableIntStateOf(31) }
    var pickStartTime by remember { mutableStateOf(false) }
    var pickEndTime by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.space_plan), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.plan_headline), style = MaterialTheme.typography.headlineLarge)
        }

        // 7-Day Study & Schedule Calendar Strip
        item {
            val weekDates = remember { (0L..6L).map { LocalDate.now().plusDays(it) } }
            var selectedCalDay by remember { mutableStateOf(weekDates.first()) }
            BotanicalCard {
                Text(stringResource(R.string.plan_week_title), style = MaterialTheme.typography.titleLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    weekDates.forEach { d ->
                        val bit = 1 shl (d.dayOfWeek.value - 1)
                        val hasSchedule = snap.plans.any { (it.days and bit) != 0 }
                        val hasExam = snap.exams.any { it.examDate == d.toString() }
                        val selected = d == selectedCalDay
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCalDay = d }
                                .semantics(mergeDescendants = true) {},
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "${d.dayOfMonth}",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (hasSchedule) {
                                        Box(
                                            Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    if (hasExam) {
                                        Box(
                                            Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.tertiary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                val dayBit = 1 shl (selectedCalDay.dayOfWeek.value - 1)
                val dayPlans = snap.plans.filter { (it.days and dayBit) != 0 }
                val dayExams = snap.exams.filter { it.examDate == selectedCalDay.toString() }
                if (dayPlans.isEmpty() && dayExams.isEmpty()) {
                    Text(
                        text = stringResource(R.string.plan_week_no_items),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    dayExams.forEach { ex ->
                        Text("• ${ex.title} (${ex.subject})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.tertiary)
                    }
                    dayPlans.forEach { pl ->
                        Text("• ${formatMinute(pl.start)} – ${formatMinute(pl.end)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Tasks
        item {
            BotanicalCard {
                Text(stringResource(R.string.plan_tasks), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = taskInput,
                    onValueChange = { taskInput = it },
                    label = { Text(stringResource(R.string.plan_new_task)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ChoiceDropdownRow(
                    label = stringResource(R.string.focus_subject_label),
                    value = taskSubject,
                    options = snap.subjects.ifEmpty { listOf("General") },
                    onSelect = { taskSubject = it }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to stringResource(R.string.priority_low),
                        1 to stringResource(R.string.priority_normal),
                        2 to stringResource(R.string.priority_high)
                    ).forEach { (p, label) ->
                        FilterChip(
                            selected = taskPriority == p,
                            onClick = { taskPriority = p },
                            label = { Text(label) }
                        )
                    }
                }
                Button(
                    enabled = taskInput.isNotBlank(),
                    onClick = {
                        store.addTask(taskInput, taskSubject, taskPriority)
                        taskInput = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.plan_add_task))
                }
                if (snap.tasks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.plan_tasks_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    snap.tasks.forEach { task ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = task.done,
                                onCheckedChange = { store.taskDone(task.id, it) }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                )
                                Text(
                                    text = task.subject,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { store.deleteTask(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                            }
                        }
                    }
                }
            }
        }

        // Chapters & Auto Timetable
        item {
            BotanicalCard {
                Text(stringResource(R.string.plan_chapters_title), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it },
                    label = { Text(stringResource(R.string.plan_new_chapter)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ChoiceDropdownRow(
                    label = stringResource(R.string.focus_subject_label),
                    value = chapterSubject,
                    options = snap.subjects.ifEmpty { listOf("General") },
                    onSelect = { chapterSubject = it }
                )
                Button(
                    enabled = chapterTitle.isNotBlank(),
                    onClick = {
                        store.addChapterAsync(chapterSubject, chapterTitle)
                        chapterTitle = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.plan_add_chapter)) }

                snap.chapters.forEach { ch ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = ch.completed,
                            onCheckedChange = { store.toggleChapterAsync(ch.id, it) }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (ch.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                            )
                            Text(ch.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { store.deleteChapterAsync(ch.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            }
        }

        item {
            BotanicalCard {
                Text(stringResource(R.string.plan_timetable_title), style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = {
                        val today = LocalDate.now()
                        val goal = snap.dailyGoalMin
                        val inputs = snap.subjects.map { subj ->
                            val nearestExam = snap.exams
                                .filter { it.subject == subj }
                                .mapNotNull { runCatching { LocalDate.parse(it.examDate) }.getOrNull() }
                                .filter { !it.isBefore(today) }
                                .minOrNull()
                            TimetableInputSubject(
                                name = subj,
                                unfinishedTasks = snap.tasks.count { it.subject == subj && !it.done },
                                unfinishedChapters = snap.chapters.count { it.subject == subj && !it.completed },
                                nearestExamDate = nearestExam
                            )
                        }
                        generatedTimetable = generateStudyTimetable(inputs, goal, today)
                        onNotice(context.getString(R.string.plan_timetable_generated_fmt, generatedTimetable.size))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.plan_timetable_btn)) }

                generatedTimetable.forEach { block ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(block.subject, fontWeight = FontWeight.SemiBold)
                            Text(block.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${block.allocatedMinutes}m", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Subjects
        item {
            BotanicalCard {
                Text(stringResource(R.string.plan_subjects), style = MaterialTheme.typography.titleLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    snap.subjects.forEach { subj ->
                        InputChip(
                            selected = true,
                            onClick = {},
                            label = { Text(subj) },
                            trailingIcon = if (subj != "General") {
                                {
                                    IconButton(
                                        onClick = { store.deleteSubject(subj) },
                                        modifier = Modifier.height(20.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.delete))
                                    }
                                }
                            } else null
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = subjectInput,
                        onValueChange = { subjectInput = it },
                        label = { Text(stringResource(R.string.plan_new_subject)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = subjectInput.isNotBlank(),
                        onClick = {
                            store.addSubject(subjectInput)
                            subjectInput = ""
                        }
                    ) {
                        Text(stringResource(R.string.plan_add_subject))
                    }
                }
            }
        }

        // Exams with DatePicker
        item {
            BotanicalCard {
                Text(stringResource(R.string.plan_exams), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = examTitle,
                    onValueChange = { examTitle = it },
                    label = { Text(stringResource(R.string.plan_exam_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ChoiceDropdownRow(
                    label = stringResource(R.string.focus_subject_label),
                    value = examSubject,
                    options = snap.subjects.ifEmpty { listOf("General") },
                    onSelect = { examSubject = it }
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.height(0.dp))
                    Text("  " + (selectedExamDate?.toString() ?: stringResource(R.string.plan_pick_date)))
                }
                Button(
                    enabled = examTitle.isNotBlank() && selectedExamDate != null,
                    onClick = {
                        selectedExamDate?.let { d ->
                            store.addExam(examTitle, examSubject, d.toString())
                            examTitle = ""
                            selectedExamDate = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.plan_add_exam))
                }
                snap.exams.forEach { exam ->
                    val daysLeft = runCatching {
                        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(exam.examDate))
                    }.getOrNull()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(exam.title, fontWeight = FontWeight.SemiBold)
                            val badge = when {
                                daysLeft == null -> exam.examDate
                                daysLeft > 0 -> pluralStringResource(R.plurals.plan_days_left_fmt, daysLeft.toInt(), daysLeft.toInt())
                                daysLeft == 0L -> stringResource(R.string.plan_exam_today)
                                else -> stringResource(R.string.plan_exam_passed)
                            }
                            Text(
                                text = "${exam.subject} · ${exam.examDate} · $badge",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { store.deleteExam(exam.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            }
        }

        // Recurring Schedules with TimePicker
        item {
            BotanicalCard {
                Text(stringResource(R.string.plan_schedules), style = MaterialTheme.typography.titleLarge)
                Text(
                    text = stringResource(R.string.plan_schedules_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { pickStartTime = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Schedule, contentDescription = null)
                        Text(" ${formatMinute(startMin)}")
                    }
                    OutlinedButton(onClick = { pickEndTime = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Schedule, contentDescription = null)
                        Text(" ${formatMinute(endMin)}")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DayOfWeek.entries.forEachIndexed { idx, dow ->
                        val shortName = dow.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                        FilterChip(
                            selected = (daysMask and (1 shl idx)) != 0,
                            onClick = { daysMask = daysMask xor (1 shl idx) },
                            label = { Text(shortName) }
                        )
                    }
                }
                val invalidScheduleMsg = stringResource(R.string.notice_invalid_schedule)
                Button(
                    enabled = startMin != endMin && daysMask != 0,
                    onClick = {
                        if (startMin != endMin && daysMask != 0) {
                            store.addPlan(startMin, endMin, daysMask)
                        } else {
                            onNotice(invalidScheduleMsg)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.plan_add_schedule))
                }
                if (snap.plans.isEmpty()) {
                    Text(
                        text = stringResource(R.string.plan_no_schedules),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    snap.plans.forEach { plan ->
                        val dayNames = DayOfWeek.entries
                            .filterIndexed { i, _ -> (plan.days and (1 shl i)) != 0 }
                            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${formatMinute(plan.start)} – ${formatMinute(plan.end)}", fontWeight = FontWeight.SemiBold)
                                Text(dayNames, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { store.deletePlan(plan.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            selectedExamDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickStartTime || pickEndTime) {
        val initial = if (pickStartTime) startMin else endMin
        val timeState = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickStartTime = false; pickEndTime = false },
            title = {
                Text(
                    if (pickStartTime) stringResource(R.string.plan_start_time)
                    else stringResource(R.string.plan_end_time)
                )
            },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val chosen = timeState.hour * 60 + timeState.minute
                        if (pickStartTime) startMin = chosen else endMin = chosen
                        pickStartTime = false
                        pickEndTime = false
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickStartTime = false; pickEndTime = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private fun formatMinute(totalMin: Int): String = "%02d:%02d".format(totalMin / 60, totalMin % 60)
