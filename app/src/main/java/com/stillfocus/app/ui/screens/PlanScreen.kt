package com.stillfocus.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.ChoiceDropdownRow
import com.stillfocus.app.ui.components.SanctuaryEmptyState
import com.stillfocus.app.ui.components.SanctuaryPrimaryButton
import com.stillfocus.app.ui.components.localizedCompactMinutes
import com.stillfocus.app.ui.components.rememberAdaptiveLayoutSpec
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.TimetableBlock
import com.stillfocus.core.TimetableInputSubject
import com.stillfocus.core.TimetableReasonType
import com.stillfocus.core.generateStudyTimetable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(
    store: Store,
    snap: StoreSnapshot,
    onNotice: (String) -> Unit,
    onStartTimetableFocus: (String, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val layoutSpec = rememberAdaptiveLayoutSpec()
    val extras = LocalFocusExtras.current

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var planSection by remember { mutableIntStateOf(0) } // 0=Today, 1=Subjects & Schedules, 2=Chapters & Timetable

    var pendingAddedSubject by rememberSaveable { mutableStateOf<String?>(null) }
    var taskInput by remember { mutableStateOf("") }
    var taskSubject by rememberSaveable { mutableStateOf(snap.subjects.firstOrNull() ?: "General") }
    var taskPriority by remember { mutableIntStateOf(1) }

    var chapterTitle by remember { mutableStateOf("") }
    var chapterSubject by rememberSaveable { mutableStateOf(snap.subjects.firstOrNull() ?: "General") }
    var chapterTargetMin by remember { mutableIntStateOf(45) }
    var generatedTimetable by remember { mutableStateOf<List<TimetableBlock>>(emptyList()) }

    var subjectInput by remember { mutableStateOf("") }
    var pendingDeleteSubject by remember { mutableStateOf<String?>(null) }
    var examTitle by remember { mutableStateOf("") }
    var examSubject by rememberSaveable { mutableStateOf(snap.subjects.firstOrNull() ?: "General") }

    LaunchedEffect(snap.subjects) {
        val pending = pendingAddedSubject
        if (pending != null && snap.subjects.contains(pending)) {
            taskSubject = pending
            chapterSubject = pending
            examSubject = pending
            pendingAddedSubject = null
        } else {
            val fallback = snap.subjects.firstOrNull() ?: "General"
            if (taskSubject != pending && taskSubject !in snap.subjects) taskSubject = fallback
            if (chapterSubject != pending && chapterSubject !in snap.subjects) chapterSubject = fallback
            if (examSubject != pending && examSubject !in snap.subjects) examSubject = fallback
        }
    }
    var selectedExamDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    var startMin by remember { mutableIntStateOf(9 * 60) }
    var endMin by remember { mutableIntStateOf(11 * 60) }
    var daysMask by remember { mutableIntStateOf(31) }
    var pickStartTime by remember { mutableStateOf(false) }
    var pickEndTime by remember { mutableStateOf(false) }

    val weekDates = remember { (0L..6L).map { LocalDate.now().plusDays(it) } }
    var selectedCalDay by remember { mutableStateOf(weekDates.first()) }

    val nearestExam = remember(snap.exams) {
        val today = LocalDate.now()
        snap.exams.mapNotNull { ex ->
            val d = runCatching { LocalDate.parse(ex.examDate) }.getOrNull() ?: return@mapNotNull null
            val days = ChronoUnit.DAYS.between(today, d)
            if (days >= 0) ex to days else null
        }.minByOrNull { it.second }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Plan Header + Clean Section Tabs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.plan_sanctuary_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.plan_sanctuary_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = planSection == 0,
                        onClick = { planSection = 0 },
                        label = { Text(stringResource(R.string.plan_tab_today)) }
                    )
                    FilterChip(
                        selected = planSection == 1,
                        onClick = { planSection = 1 },
                        label = { Text(stringResource(R.string.plan_tab_manage)) }
                    )
                    FilterChip(
                        selected = planSection == 2,
                        onClick = { planSection = 2 },
                        label = { Text(stringResource(R.string.plan_tab_study_guide)) }
                    )
                }
            }
        }

        if (planSection == 0) {
        // Clean 7-Day Week Strip
        item {
            BotanicalCard(containerColor = extras.skyTint) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    weekDates.forEach { d ->
                        val bit = 1 shl (d.dayOfWeek.value - 1)
                        val hasSchedule = snap.plans.any { (it.days and bit) != 0 }
                        val hasExam = snap.exams.any { it.examDate == d.toString() }
                        val selected = d == selectedCalDay
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCalDay = d }
                                .semantics(mergeDescendants = true) {},
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = d.dayOfWeek.getDisplayName(
                                        if (layoutSpec.compactDayLabels) TextStyle.NARROW else TextStyle.SHORT,
                                        Locale.getDefault()
                                    ).let { raw -> if (!layoutSpec.compactDayLabels && raw.all { it.code < 128 }) raw.take(3) else raw },
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${d.dayOfMonth}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (hasSchedule) {
                                        Box(
                                            Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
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
            }
        }

        // Today's Timeline Tasks Journal
        item {
            val dayLabel = selectedCalDay.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
            BotanicalCard {
                Text(
                    text = "${stringResource(R.string.plan_today_label)} · $dayLabel",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val dayBit = 1 shl (selectedCalDay.dayOfWeek.value - 1)
                val dayPlans = snap.plans.filter { (it.days and dayBit) != 0 }
                dayPlans.forEach { pl ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "${formatMinute(pl.start)} – ${formatMinute(pl.end)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (snap.tasks.isEmpty()) {
                    SanctuaryEmptyState(
                        icon = Icons.Default.Check,
                        message = stringResource(R.string.plan_tasks_empty)
                    )
                } else {
                    Column {
                        snap.tasks.forEachIndexed { idx, task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Accessible 48dp touch hit area around 28dp visual dot node
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { store.taskDone(task.id, !task.done) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (task.done) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (task.done) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Box(
                                                Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val taskSubjLabel = if (task.subject == "General") stringResource(R.string.subject_general) else task.subject
                                    Text(
                                        text = taskSubjLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (task.sourceRuleId > 0L) {
                                        Spacer(Modifier.height(3.dp))
                                        val linkedItem = snap.youtubeItems.firstOrNull { it.id == task.sourceRuleId }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            com.stillfocus.app.ui.components.SanctuaryStatusBadge(
                                                text = stringResource(R.string.plan_linked_lesson_badge),
                                                containerColor = extras.skyTint,
                                                contentColor = extras.skyInk
                                            )
                                            if (linkedItem != null) {
                                                TextButton(
                                                    onClick = {
                                                        launchApprovedYouTubeLesson(context, store, snap, linkedItem, onNotice)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                                ) {
                                                    Text(stringResource(R.string.plan_open_lesson))
                                                }
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = { store.deleteTask(task.id) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < snap.tasks.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 40.dp),
                                    color = extras.hairlineBorder
                                )
                            }
                        }
                    }
                }
            }
        }

        // Honey Upcoming Exam Banner
        nearestExam?.let { (exam, daysLeft) ->
            item {
                val badge = if (daysLeft == 0L) stringResource(R.string.plan_exam_today)
                else pluralStringResource(R.plurals.plan_days_left_fmt, daysLeft.toInt(), daysLeft.toInt())
                BotanicalCard(containerColor = extras.honeyTint) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = extras.honeyInk)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.plan_upcoming_exam),
                                style = MaterialTheme.typography.labelMedium,
                                color = extras.honeyInk.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "${exam.title} · ${exam.subject}",
                                style = MaterialTheme.typography.titleMedium,
                                color = extras.honeyInk
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = badge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = extras.honeyInk
                            )
                        }
                    }
                }
            }
        }

        // Primary Add Task CTA
        item {
            SanctuaryPrimaryButton(
                text = stringResource(R.string.plan_add_task),
                leadingIcon = Icons.Default.Add,
                onClick = { showAddTaskDialog = true }
            )
        }
        } else if (planSection == 1) {
        // Subjects & Recurring Schedules Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                BotanicalCard {
                    Text(stringResource(R.string.plan_subjects), style = MaterialTheme.typography.titleLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        snap.subjects.forEach { subj ->
                            val dispSubj = if (subj == "General") stringResource(R.string.subject_general) else subj
                            InputChip(
                                selected = true,
                                onClick = { if (subj != "General") pendingDeleteSubject = subj },
                                label = { Text(dispSubj) },
                                trailingIcon = if (subj != "General") {
                                    {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = stringResource(R.string.delete),
                                            modifier = Modifier.size(18.dp)
                                        )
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
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val clean = subjectInput.trim().take(60)
                                        if (clean.isNotBlank()) {
                                            pendingAddedSubject = if (clean in snap.subjects) null else clean
                                            taskSubject = clean
                                            chapterSubject = clean
                                            examSubject = clean
                                            store.addSubject(clean)
                                            subjectInput = ""
                                        }
                                    }
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = subjectInput.isNotBlank(),
                                shape = RoundedCornerShape(20.dp),
                                onClick = {
                                    val clean = subjectInput.trim().take(60)
                                    if (clean.isNotBlank()) {
                                        pendingAddedSubject = if (clean in snap.subjects) null else clean
                                        taskSubject = clean
                                        chapterSubject = clean
                                        examSubject = clean
                                        store.addSubject(clean)
                                        subjectInput = ""
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.plan_add_subject))
                            }
                        }
                    }

                    // Exams
                    BotanicalCard {
                        Text(stringResource(R.string.plan_exams), style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = examTitle,
                            onValueChange = { examTitle = it },
                            label = { Text(stringResource(R.string.plan_exam_title)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val generalLabel = stringResource(R.string.subject_general)
                        val examSubjectOptions = snap.subjects.ifEmpty { listOf("General") }
                            .map { if (it == "General") generalLabel else it }
                        ChoiceDropdownRow(
                            label = stringResource(R.string.focus_subject_label),
                            value = if (examSubject == "General") generalLabel else examSubject,
                            options = examSubjectOptions,
                            onSelect = { chosen ->
                                examSubject = if (chosen == generalLabel) "General" else chosen
                            }
                        )
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(selectedExamDate?.toString() ?: stringResource(R.string.plan_pick_date))
                        }
                        Button(
                            enabled = examTitle.isNotBlank() && selectedExamDate != null,
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                selectedExamDate?.let { d ->
                                    store.addExam(examTitle, examSubject, d.toString())
                                    examTitle = ""
                                    selectedExamDate = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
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

                    // Recurring Schedules
                    BotanicalCard {
                        Text(stringResource(R.string.plan_schedules), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = stringResource(R.string.plan_schedules_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { pickStartTime = true }, shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Schedule, contentDescription = null)
                                Text(" ${formatMinute(startMin)}")
                            }
                            OutlinedButton(onClick = { pickEndTime = true }, shape = RoundedCornerShape(20.dp), modifier = Modifier.weight(1f)) {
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
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                if (startMin != endMin && daysMask != 0) {
                                    store.addPlan(startMin, endMin, daysMask)
                                } else {
                                    onNotice(invalidScheduleMsg)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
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
        }
        } else {
        // Chapters & Local Timetable Cards
        item {
            BotanicalCard {
                Text(stringResource(R.string.plan_chapters_title), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it },
                    label = { Text(stringResource(R.string.plan_new_chapter)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                val generalChapterLabel = stringResource(R.string.subject_general)
                val chapterSubjectOptions = snap.subjects.ifEmpty { listOf("General") }
                    .map { if (it == "General") generalChapterLabel else it }
                ChoiceDropdownRow(
                    label = stringResource(R.string.focus_subject_label),
                    value = if (chapterSubject == "General") generalChapterLabel else chapterSubject,
                    options = chapterSubjectOptions,
                    onSelect = { chosen ->
                        chapterSubject = if (chosen == generalChapterLabel) "General" else chosen
                    }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(30, 45, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = chapterTargetMin == mins,
                            onClick = { chapterTargetMin = mins },
                            label = { Text(localizedCompactMinutes(mins)) }
                        )
                    }
                }
                if (chapterTitle.isBlank()) {
                    Text(
                        text = stringResource(R.string.plan_chapter_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    enabled = chapterTitle.isNotBlank(),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        1.dp,
                        if (chapterTitle.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    ),
                    onClick = {
                        store.addChapterAsync(chapterSubject, chapterTitle, chapterTargetMin)
                        chapterTitle = ""
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.plan_add_chapter)) }

                snap.chapters.forEach { ch ->
                    val chSubjLabel = if (ch.subject == "General") stringResource(R.string.subject_general) else ch.subject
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
                            Text(
                                text = "$chSubjLabel · ${localizedCompactMinutes(ch.targetMinutes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { store.deleteChapterAsync(ch.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            }
        }

        item {
            BotanicalCard(containerColor = extras.lavenderTint.copy(alpha = 0.55f)) {
                Text(stringResource(R.string.plan_timetable_title), style = MaterialTheme.typography.titleLarge)
                OutlinedButton(
                    shape = RoundedCornerShape(24.dp),
                    onClick = {
                        val today = LocalDate.now()
                        val goal = snap.dailyGoalMin
                        val activeSubjects = (snap.subjects +
                            snap.tasks.filter { !it.done }.map { it.subject } +
                            snap.chapters.filter { !it.completed }.map { it.subject } +
                            snap.exams.map { it.subject }).distinct()
                        val inputs = activeSubjects.map { subj ->
                            val nearest = snap.exams
                                .filter { it.subject == subj }
                                .mapNotNull { runCatching { LocalDate.parse(it.examDate) }.getOrNull() }
                                .filter { !it.isBefore(today) }
                                .minOrNull()
                            val chapterMins = snap.chapters.filter { it.subject == subj && !it.completed }.sumOf { it.targetMinutes }
                            TimetableInputSubject(
                                name = subj,
                                unfinishedTasks = snap.tasks.count { it.subject == subj && !it.done },
                                unfinishedChapters = snap.chapters.count { it.subject == subj && !it.completed },
                                nearestExamDate = nearest,
                                unfinishedChapterMinutes = chapterMins
                            )
                        }
                        generatedTimetable = generateStudyTimetable(inputs, goal, today)
                        onNotice(
                            resources.getQuantityString(
                                R.plurals.plan_timetable_generated_fmt,
                                generatedTimetable.size,
                                generatedTimetable.size
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                ) { Text(stringResource(R.string.plan_timetable_btn)) }

                generatedTimetable.forEach { block ->
                    val subjLabel = if (block.subject == "General") stringResource(R.string.subject_general) else block.subject
                    val localizedReason = when (block.reasonType) {
                        TimetableReasonType.URGENT_EXAM -> stringResource(R.string.plan_reason_urgent)
                        TimetableReasonType.PENDING_CHAPTERS ->
                            pluralStringResource(R.plurals.plan_reason_chapters, block.reasonCount, block.reasonCount)
                        TimetableReasonType.PENDING_TASKS ->
                            pluralStringResource(R.plurals.plan_reason_tasks, block.reasonCount, block.reasonCount)
                        TimetableReasonType.DAILY_REVISION -> stringResource(R.string.plan_reason_daily)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(subjLabel, fontWeight = FontWeight.SemiBold)
                            Text(localizedReason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(localizedCompactMinutes(block.allocatedMinutes), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            OutlinedButton(
                                onClick = { onStartTimetableFocus(block.subject, block.allocatedMinutes) },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                            ) {
                                Text(stringResource(R.string.timetable_launch_focus))
                            }
                        }
                    }
                }
            }
        }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showAddTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text(stringResource(R.string.plan_add_task)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taskInput,
                        onValueChange = { taskInput = it },
                        label = { Text(stringResource(R.string.plan_new_task)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val generalTaskLabel = stringResource(R.string.subject_general)
                    val taskSubjectOptions = snap.subjects.ifEmpty { listOf("General") }
                        .map { if (it == "General") generalTaskLabel else it }
                    ChoiceDropdownRow(
                        label = stringResource(R.string.focus_subject_label),
                        value = if (taskSubject == "General") generalTaskLabel else taskSubject,
                        options = taskSubjectOptions,
                        onSelect = { chosen ->
                            taskSubject = if (chosen == generalTaskLabel) "General" else chosen
                        }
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
                }
            },
            confirmButton = {
                Button(
                    enabled = taskInput.isNotBlank(),
                    onClick = {
                        store.addTask(taskInput, taskSubject, taskPriority)
                        taskInput = ""
                        showAddTaskDialog = false
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            selectedExamDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickStartTime) {
        val state = rememberTimePickerState(startMin / 60, startMin % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickStartTime = false },
            title = { Text(formatMinute(startMin)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        startMin = state.hour * 60 + state.minute
                        pickStartTime = false
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickStartTime = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (pickEndTime) {
        val state = rememberTimePickerState(endMin / 60, endMin % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickEndTime = false },
            title = { Text(formatMinute(endMin)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        endMin = state.hour * 60 + state.minute
                        pickEndTime = false
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickEndTime = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    pendingDeleteSubject?.let { targetSubj ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSubject = null },
            title = { Text(stringResource(R.string.plan_delete_subject_title)) },
            text = { Text(stringResource(R.string.plan_delete_subject_body_fmt, targetSubj)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        store.deleteSubject(targetSubj)
                        pendingDeleteSubject = null
                    }
                ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSubject = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

private fun formatMinute(minuteOfDay: Int): String = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)
