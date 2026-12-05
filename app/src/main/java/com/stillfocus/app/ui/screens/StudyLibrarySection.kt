package com.stillfocus.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.stillfocus.app.R
import com.stillfocus.app.Store
import com.stillfocus.app.StoreSnapshot
import com.stillfocus.app.ui.components.AccessibleSwitchRow
import com.stillfocus.app.ui.components.BotanicalCard
import com.stillfocus.app.ui.components.SanctuaryPrimaryButton
import com.stillfocus.app.ui.components.SanctuarySectionHeader
import com.stillfocus.app.ui.components.SanctuaryStatusBadge
import com.stillfocus.app.ui.components.StudyLibraryHeroArt
import com.stillfocus.app.ui.theme.LocalFocusExtras
import com.stillfocus.core.OfflineKeylessYouTubeProvider
import com.stillfocus.core.StudyCatalog
import com.stillfocus.core.StudyCategory
import com.stillfocus.core.StudyItemMeta
import com.stillfocus.core.YouTubeIdentityConfidence
import com.stillfocus.core.YouTubeRuleKind
import com.stillfocus.core.YouTubeStudyItem
import com.stillfocus.core.classifyYouTubeItemIdentity
import com.stillfocus.core.parseYouTubeTarget
import java.time.LocalDateTime

fun LazyListScope.studyLibraryItems(
    store: Store,
    snap: StoreSnapshot,
    onOpenPlan: () -> Unit,
    onNotice: (String) -> Unit
) {
    item(key = "study_library_main") {
        StudyLibraryMainSection(
            store = store,
            snap = snap,
            onOpenPlan = onOpenPlan,
            onNotice = onNotice
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyLibraryMainSection(
    store: Store,
    snap: StoreSnapshot,
    onOpenPlan: () -> Unit,
    onNotice: (String) -> Unit
) {
    val context = LocalContext.current
    val extras = LocalFocusExtras.current

    var ytInput by remember { mutableStateOf("") }
    var ytLabelInput by remember { mutableStateOf("") }
    var libraryQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<StudyCategory?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editingNoteItem by remember { mutableStateOf<YouTubeStudyItem?>(null) }
    var labelDraft by remember { mutableStateOf("") }
    var noteDraft by remember { mutableStateOf("") }
    var subjectTagDraft by remember { mutableStateOf("General") }
    var showInterestsDialog by remember { mutableStateOf(false) }

    val now = LocalDateTime.now()
    val parentPolicy = snap.parentConfig.toKidsPolicyConfig()
    val editsLocked = snap.isStrictActive() || parentPolicy.kidsModeActive ||
        parentPolicy.schoolSchedule?.active(now) == true || parentPolicy.bedtimeSchedule?.active(now) == true ||
        snap.modes.any { it.strictMode && it.isScheduledActive(now) }

    val activeCategories = remember(snap.youtubeItems, snap.subjects) {
        StudyCatalog.availableCategories(snap.youtubeItems, snap.subjects.toSet())
    }
    val preferredCategories = remember(snap.studyPreferences) {
        snap.studyPreferences.subjects + snap.studyPreferences.examTracks
    }
    val preferredLang = remember(snap.studyPreferences.preferredLanguage) {
        val sysLang = java.util.Locale.getDefault().language.lowercase()
        if (sysLang == "hi") "hi" else snap.studyPreferences.preferredLanguage
    }
    val continueItems = remember(snap.youtubeItems, snap.studyItemMetas) {
        snap.youtubeItems
            .filter { (snap.studyItemMetas[it.id]?.lastOpenedAtMs ?: 0L) > 0L }
            .sortedByDescending { snap.studyItemMetas[it.id]?.lastOpenedAtMs ?: 0L }
            .take(5)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Rich Header + Optional Study Interests Onboarding + Local vs API Mode
        BotanicalCard(containerColor = extras.matchaSoft) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.study_library_title), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        stringResource(R.string.study_library_description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                StudyLibraryHeroArt()
            }
            if (snap.studyPreferences.learningGoal.isNotBlank() || snap.studyPreferences.schoolLevel.isNotBlank()) {
                val prefBanner = listOf(snap.studyPreferences.schoolLevel, snap.studyPreferences.learningGoal)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                Text(prefBanner, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (editsLocked) {
                Text(stringResource(R.string.study_library_locked), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SanctuaryStatusBadge(
                    text = stringResource(if (editsLocked) R.string.study_mode_strict else R.string.study_mode_standard),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                )
                OutlinedButton(
                    onClick = { showInterestsDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text(stringResource(R.string.study_interests_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Text(
                text = stringResource(R.string.yt_study_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AccessibleSwitchRow(
                label = stringResource(R.string.yt_study_home_toggle),
                checked = snap.ytBlockHome
            ) { v ->
                if (!editsLocked) store.setPrefBooleanAsync("yt_block_home", v)
            }
            AccessibleSwitchRow(
                label = stringResource(R.string.yt_study_comments_toggle),
                checked = snap.ytBlockComments
            ) { v ->
                if (!editsLocked) store.setPrefBooleanAsync("yt_block_comments", v)
            }

            if (snap.youtubeItems.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.yt_empty_allowlist_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        OutlinedButton(
                            onClick = {
                                store.addYouTubeItemAsync(YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, "@khanacademy", "Khan Academy"))
                                store.addYouTubeItemAsync(YouTubeStudyItem(0L, YouTubeRuleKind.CHANNEL, "@ncertofficial", "NCERT Official"))
                                onNotice(context.getString(R.string.yt_starter_added))
                            },
                            enabled = !editsLocked,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(stringResource(R.string.yt_add_starter_channels)) }
                    }
                }
            }

            OutlinedTextField(
                value = ytInput,
                onValueChange = { ytInput = it },
                label = { Text(stringResource(R.string.yt_study_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ytLabelInput,
                onValueChange = { if (it.length <= 80) ytLabelInput = it },
                label = { Text(stringResource(R.string.study_match_label_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            SanctuaryPrimaryButton(
                text = stringResource(R.string.yt_study_add),
                enabled = ytInput.isNotBlank() && !editsLocked,
                onClick = {
                    val parsed = parseYouTubeTarget(ytInput, ytLabelInput.trim())
                    if (parsed != null) {
                        store.addYouTubeItemAsync(parsed)
                        ytInput = ""
                        ytLabelInput = ""
                        onNotice(context.getString(R.string.block_yt_added_fmt, parsed.label))
                    } else {
                        onNotice(context.getString(R.string.block_yt_invalid))
                    }
                }
            )
        }

        // 2. Continue Learning Row (recorded locally only when user actually opens a saved item)
        if (continueItems.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SanctuarySectionHeader(title = stringResource(R.string.study_continue_title))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(continueItems, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = extras.skyTint,
                            modifier = Modifier.width(210.dp)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.label, style = MaterialTheme.typography.titleSmall, color = extras.skyInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(stringResource(R.string.study_opened_label), style = MaterialTheme.typography.labelSmall, color = extras.skyInk.copy(alpha = 0.8f))
                                OutlinedButton(
                                    onClick = {
                                        launchApprovedYouTubeLesson(context, store, snap, item, onNotice)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 40.dp)
                                ) { Text(stringResource(R.string.action_open)) }
                            }
                        }
                    }
                }
            }
        }

        // 3. Saved Study Collection (Search, Favorites, Lecture Notes & Linked Plan Tasks)
        BotanicalCard {
            SanctuarySectionHeader(
                title = stringResource(R.string.study_library_search),
                trailing = {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        leadingIcon = {
                            Icon(
                                if (favoritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.study_favorites_title)) }
                    )
                }
            )
            OutlinedTextField(
                value = libraryQuery,
                onValueChange = { libraryQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                label = { Text(stringResource(R.string.study_library_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val filtered = snap.youtubeItems.filter { item ->
                val meta = snap.studyItemMetas[item.id]
                val favOk = !favoritesOnly || meta?.favorite == true
                val qOk = libraryQuery.isBlank() ||
                    item.label.contains(libraryQuery, ignoreCase = true) ||
                    item.value.contains(libraryQuery, ignoreCase = true) ||
                    meta?.subjectTag?.contains(libraryQuery, ignoreCase = true) == true
                favOk && qOk
            }
            if (filtered.isEmpty()) {
                Text(stringResource(R.string.study_library_no_results), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                filtered.forEach { item ->
                    val meta = snap.studyItemMetas[item.id] ?: StudyItemMeta(item.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${item.kind.name} · ${item.value} · ${meta.subjectTag}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    enabled = !editsLocked,
                                    onClick = { store.updateYouTubeItemMetaAsync(item.id, favorite = !meta.favorite) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (meta.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = stringResource(R.string.study_fav_toggle),
                                        tint = if (meta.favorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (meta.note.isNotBlank()) {
                                Text(meta.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            val idConfidence = classifyYouTubeItemIdentity(item)
                            val confText = when (idConfidence) {
                                YouTubeIdentityConfidence.VERIFIED_HANDLE_OR_CHANNEL_ID -> stringResource(R.string.study_id_verified)
                                YouTubeIdentityConfidence.STRUCTURED_VIDEO_WITH_TITLE_HINT -> stringResource(R.string.study_id_title_hint)
                                YouTubeIdentityConfidence.UNVERIFIED_ID_ONLY,
                                YouTubeIdentityConfidence.UNVERIFIED_DISPLAY_NAME -> stringResource(R.string.study_id_unverified_warn)
                            }
                            Text(
                                text = confText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idConfidence == YouTubeIdentityConfidence.UNVERIFIED_ID_ONLY) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        launchApprovedYouTubeLesson(context, store, snap, item, onNotice)
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text(stringResource(R.string.action_open)) }
                                OutlinedButton(
                                    enabled = !editsLocked,
                                    onClick = {
                                        editingNoteItem = item
                                        labelDraft = item.label
                                        noteDraft = meta.note
                                        subjectTagDraft = meta.subjectTag
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.study_note_label))
                                }
                                OutlinedButton(
                                    onClick = {
                                        store.addTask(
                                            title = "${item.label} — study review",
                                            subject = meta.subjectTag,
                                            priority = 1,
                                            sourceRuleId = item.id
                                        )
                                        onNotice(context.getString(R.string.study_task_linked))
                                        onOpenPlan()
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.study_link_task_btn))
                                }
                                TextButton(enabled = !editsLocked, onClick = { store.deleteYouTubeItemAsync(item.id) }) {
                                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Local Verified Educational Catalogue with Real Active Category Filtering + Keyless API Clarity
        BotanicalCard(containerColor = extras.skyTint) {
            Text(stringResource(R.string.block_shortcuts_title), style = MaterialTheme.typography.titleMedium, color = extras.skyInk)
            Text(stringResource(R.string.study_catalog_hint), style = MaterialTheme.typography.bodySmall, color = extras.skyInk)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(stringResource(R.string.study_cat_all)) }
                    )
                }
                items(activeCategories, key = { it.name }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.localizedLabel()) }
                    )
                }
            }
            val curated = remember(selectedCategory, libraryQuery, preferredLang, preferredCategories) {
                StudyCatalog.filterCurated(selectedCategory, libraryQuery, preferredLang, preferredCategories)
            }
            curated.forEach { sc ->
                val candidate = parseYouTubeTarget(sc.handleUrl, sc.title)
                val approved = candidate != null && snap.youtubeItems.any { it.kind == candidate.kind && it.value == candidate.value }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = extras.skyInk, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sc.title, style = MaterialTheme.typography.bodyMedium, color = extras.skyInk)
                        Text("${sc.educatorOrOrg} · ${sc.verifiedNote}", style = MaterialTheme.typography.bodySmall, color = extras.skyInk.copy(alpha = 0.8f))
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(20.dp),
                        enabled = approved || (!editsLocked && candidate != null),
                        onClick = {
                            if (approved) {
                                val savedItem = candidate?.let { c ->
                                    snap.youtubeItems.firstOrNull { it.kind == c.kind && it.value == c.value }
                                }
                                if (savedItem != null) {
                                    launchApprovedYouTubeLesson(context, store, snap, savedItem, onNotice)
                                } else if (!snap.canLaunchYouTubeLesson()) {
                                    onNotice(context.getString(R.string.study_lesson_blocked_notice))
                                } else {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, sc.handleUrl.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }
                            } else if (!editsLocked && candidate != null) {
                                store.addYouTubeItemAsync(candidate)
                                onNotice(context.getString(R.string.block_yt_added_fmt, sc.title))
                            }
                        }
                    ) { Text(stringResource(if (approved) R.string.action_open else R.string.study_approve)) }
                }
            }

            if (!OfflineKeylessYouTubeProvider.isLiveApiConfigured) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.study_api_local_title), style = MaterialTheme.typography.labelLarge, color = extras.skyInk)
                        Text(stringResource(R.string.study_api_local_desc), style = MaterialTheme.typography.bodySmall, color = extras.skyInk.copy(alpha = 0.88f))
                    }
                }
            }
        }
    }

    editingNoteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { editingNoteItem = null },
            title = { Text(item.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelDraft,
                        onValueChange = { if (!editsLocked && it.length <= 80) labelDraft = it },
                        readOnly = editsLocked,
                        label = { Text(stringResource(R.string.study_match_label_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subjectTagDraft,
                        onValueChange = { if (!editsLocked && it.length <= 60) subjectTagDraft = it },
                        readOnly = editsLocked,
                        label = { Text(stringResource(R.string.focus_subject_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { if (!editsLocked && it.length <= 500) noteDraft = it },
                        readOnly = editsLocked,
                        label = { Text(stringResource(R.string.study_note_label)) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !editsLocked,
                    onClick = {
                        store.updateYouTubeItemMetaAsync(
                            id = item.id,
                            subjectTag = subjectTagDraft,
                            note = noteDraft,
                            label = labelDraft
                        )
                        onNotice(context.getString(R.string.study_note_saved))
                        editingNoteItem = null
                    }
                ) { Text(stringResource(R.string.study_note_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteItem = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showInterestsDialog) {
        var pickedSubjects by remember { mutableStateOf(snap.studyPreferences.subjects + snap.studyPreferences.examTracks) }
        var schoolLevelDraft by remember { mutableStateOf(snap.studyPreferences.schoolLevel) }
        var learningGoalDraft by remember { mutableStateOf(snap.studyPreferences.learningGoal) }
        AlertDialog(
            onDismissRequest = { showInterestsDialog = false },
            title = { Text(stringResource(R.string.study_interests_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.study_interests_sub), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = schoolLevelDraft,
                        onValueChange = { if (it.length <= 60) schoolLevelDraft = it },
                        label = { Text(stringResource(R.string.study_school_level_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = learningGoalDraft,
                        onValueChange = { if (it.length <= 120) learningGoalDraft = it },
                        label = { Text(stringResource(R.string.study_learning_goal_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeCategories.forEach { cat ->
                            val sel = cat in pickedSubjects
                            FilterChip(
                                selected = sel,
                                onClick = {
                                    pickedSubjects = if (sel) pickedSubjects - cat else pickedSubjects + cat
                                },
                                label = { Text(cat.localizedLabel()) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val examSet = pickedSubjects.filter { it in setOf(StudyCategory.CLASS_6_10, StudyCategory.CLASS_11_12, StudyCategory.JEE, StudyCategory.NEET, StudyCategory.UPSC, StudyCategory.SSC, StudyCategory.BANKING) }.toSet()
                        val subSet = pickedSubjects - examSet
                        store.saveStudyPreferencesAsync(
                            snap.studyPreferences.copy(
                                schoolLevel = schoolLevelDraft.trim(),
                                examTracks = examSet,
                                subjects = subSet,
                                learningGoal = learningGoalDraft.trim(),
                                setupDone = true
                            )
                        )
                        showInterestsDialog = false
                    }
                ) { Text(stringResource(R.string.study_interests_done)) }
            },
            dismissButton = {
                TextButton(onClick = { showInterestsDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

internal fun launchApprovedYouTubeLesson(
    context: android.content.Context,
    store: Store,
    snap: StoreSnapshot,
    item: YouTubeStudyItem,
    onNotice: (String) -> Unit
) {
    if (!snap.canLaunchYouTubeLesson()) {
        onNotice(context.getString(R.string.study_lesson_blocked_notice))
        return
    }
    store.markYouTubeItemOpenedAsync(item.id)
    openYouTubeStudyItem(context, item)
}

internal fun openYouTubeStudyItem(context: android.content.Context, item: YouTubeStudyItem) {
    val url = when (item.kind) {
        YouTubeRuleKind.VIDEO -> "https://www.youtube.com/watch?v=${item.value}"
        YouTubeRuleKind.PLAYLIST -> "https://www.youtube.com/playlist?list=${item.value}"
        YouTubeRuleKind.CHANNEL -> if (item.value.startsWith("@") || item.value.startsWith("channel/") || item.value.startsWith("c/") || item.value.startsWith("user/")) {
            "https://www.youtube.com/${item.value}"
        } else {
            "https://www.youtube.com/results?search_query=${android.net.Uri.encode(item.value)}"
        }
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
private fun StudyCategory.localizedLabel(): String = when (this) {
    StudyCategory.CLASS_6_10 -> stringResource(R.string.study_cat_class_6_10)
    StudyCategory.CLASS_11_12 -> stringResource(R.string.study_cat_class_11_12)
    StudyCategory.JEE -> stringResource(R.string.study_cat_jee)
    StudyCategory.NEET -> stringResource(R.string.study_cat_neet)
    StudyCategory.UPSC -> stringResource(R.string.study_cat_upsc)
    StudyCategory.SSC -> stringResource(R.string.study_cat_ssc)
    StudyCategory.BANKING -> stringResource(R.string.study_cat_banking)
    StudyCategory.MATHEMATICS -> stringResource(R.string.study_cat_math)
    StudyCategory.PHYSICS -> stringResource(R.string.study_cat_physics)
    StudyCategory.CHEMISTRY -> stringResource(R.string.study_cat_chem)
    StudyCategory.BIOLOGY -> stringResource(R.string.study_cat_bio)
    StudyCategory.COMPUTER_SCIENCE -> stringResource(R.string.study_cat_cs)
    StudyCategory.CODING -> stringResource(R.string.study_cat_coding)
    StudyCategory.ENGLISH -> stringResource(R.string.study_cat_english)
    StudyCategory.LANGUAGES -> stringResource(R.string.study_cat_languages)
    StudyCategory.GENERAL -> stringResource(R.string.study_cat_general)
    StudyCategory.PROFESSIONAL -> stringResource(R.string.study_cat_professional)
    StudyCategory.CUSTOM -> stringResource(R.string.study_cat_custom)
}
