package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CefrLevel
import com.example.data.model.EnglishSkill
import com.example.data.model.ResearchMethod
import com.example.data.model.ResearchStrand
import com.example.data.model.ResourceMediaType
import com.example.ui.viewmodel.TimerState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogSessionDialog(
    initialSkill: EnglishSkill,
    initialResourceId: String? = null,
    initialResourceTitle: String = "",
    onDismiss: () -> Unit,
    onSave: (EnglishSkill, ResearchStrand, Long, String?, String, String) -> Unit
) {
    var selectedSkill by remember { mutableStateOf(initialSkill) }
    var selectedStrand by remember {
        mutableStateOf(
            when (initialSkill) {
                EnglishSkill.READING, EnglishSkill.LISTENING -> ResearchStrand.MEANING_INPUT
                EnglishSkill.SPEAKING, EnglishSkill.WRITING -> ResearchStrand.MEANING_OUTPUT
            }
        )
    }
    var minutesFloat by remember { mutableFloatStateOf(20f) }
    var takeaway by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تسجيل جلسة دراسة",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (initialResourceTitle.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "المصدر: $initialResourceTitle",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Text("المهارة:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EnglishSkill.entries.forEach { skill ->
                        FilterChip(
                            selected = selectedSkill == skill,
                            onClick = { selectedSkill = skill },
                            label = { Text(skill.arabicLabel) }
                        )
                    }
                }

                Text("الركن العلمي (Paul Nation):", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ResearchStrand.entries.forEach { strand ->
                        FilterChip(
                            selected = selectedStrand == strand,
                            onClick = { selectedStrand = strand },
                            label = { Text(strand.arabicTitle) }
                        )
                    }
                }

                Text(
                    text = "المدة: ${minutesFloat.roundToInt()} دقيقة",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = minutesFloat,
                    onValueChange = { minutesFloat = it },
                    valueRange = 5f..120f,
                    steps = 22
                )

                OutlinedTextField(
                    value = takeaway,
                    onValueChange = { if (it.length <= 400) takeaway = it },
                    label = { Text("أهم ما تعلّمته اليوم (اختياري)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedSkill,
                        selectedStrand,
                        minutesFloat.roundToInt().toLong(),
                        initialResourceId,
                        initialResourceTitle,
                        takeaway
                    )
                },
                modifier = Modifier.testTag("confirm_log_session_button")
            ) {
                Text("حفظ الجلسة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddResourceDialog(
    defaultSkill: EnglishSkill,
    onDismiss: () -> Unit,
    onAdd: (
        title: String,
        url: String,
        skill: EnglishSkill,
        method: ResearchMethod,
        cefrLevel: CefrLevel,
        notes: String,
        mediaType: ResourceMediaType,
        localUri: String,
        totalUnits: Long
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var skill by remember { mutableStateOf(defaultSkill) }
    var method by remember { mutableStateOf(ResearchMethod.COMPREHENSIBLE_INPUT) }
    var cefr by remember { mutableStateOf(CefrLevel.B1_B2) }
    var notes by remember { mutableStateOf("") }
    var mediaType by remember {
        mutableStateOf(
            if (defaultSkill == EnglishSkill.LISTENING) ResourceMediaType.AUDIOBOOK else ResourceMediaType.WEB_LINK
        )
    }
    var localUri by remember { mutableStateOf("") }
    var attachedFileName by remember { mutableStateOf("") }
    var totalUnitsText by remember { mutableStateOf("") }

    val applySuggestedDefaultsForMedia: (ResourceMediaType) -> Unit = { chosen ->
        mediaType = chosen
        when (chosen) {
            ResourceMediaType.PDF_BOOK, ResourceMediaType.EBOOK -> {
                skill = EnglishSkill.READING
                method = ResearchMethod.EXTENSIVE_READING
            }
            ResourceMediaType.COMIC -> {
                skill = EnglishSkill.READING
                method = ResearchMethod.COMPREHENSIBLE_INPUT
            }
            ResourceMediaType.AUDIOBOOK -> {
                skill = EnglishSkill.LISTENING
                method = ResearchMethod.NARROW_LISTENING
            }
            ResourceMediaType.WEB_LINK -> Unit
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            localUri = uri.toString()
            val displayName = resolveDocumentDisplayName(context, uri)
            attachedFileName = displayName.ifBlank { "ملف مرفق من الجهاز" }
            if (title.isBlank() && displayName.isNotBlank()) {
                title = displayName.substringBeforeLast('.').take(120)
            }
            val lower = displayName.lowercase()
            val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
            when {
                lower.endsWith(".pdf") || mime.contains("pdf") ->
                    applySuggestedDefaultsForMedia(ResourceMediaType.PDF_BOOK)
                lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".m4b") ||
                    lower.endsWith(".wav") || lower.endsWith(".ogg") || lower.endsWith(".aac") ||
                    mime.startsWith("audio/") ->
                    applySuggestedDefaultsForMedia(ResourceMediaType.AUDIOBOOK)
                lower.endsWith(".cbz") || lower.endsWith(".cbr") || lower.endsWith(".cb7") ||
                    mime.contains("comicbook") ->
                    applySuggestedDefaultsForMedia(ResourceMediaType.COMIC)
                lower.endsWith(".epub") || lower.endsWith(".mobi") ->
                    applySuggestedDefaultsForMedia(ResourceMediaType.EBOOK)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة كتاب أو مصدر تعليمي", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("نوع المصدر:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ResourceMediaType.entries.forEach { item ->
                        FilterChip(
                            selected = mediaType == item,
                            onClick = { applySuggestedDefaultsForMedia(item) },
                            label = { Text(item.arabicLabel) },
                            modifier = Modifier.testTag("media_type_${item.name.lowercase()}")
                        )
                    }
                }

                if (mediaType == ResourceMediaType.COMIC) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "الكوميكس والقصص المصورة توفّر سياقاً بصرياً يعزّز المُدخل المفهوم (i+1) والحوارات اليومية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (mediaType != ResourceMediaType.WEB_LINK) {
                    OutlinedButton(
                        onClick = {
                            val mimeFilters = when (mediaType) {
                                ResourceMediaType.PDF_BOOK -> arrayOf("application/pdf", "*/*")
                                ResourceMediaType.AUDIOBOOK -> arrayOf("audio/*", "*/*")
                                ResourceMediaType.COMIC -> arrayOf(
                                    "application/pdf",
                                    "application/vnd.comicbook+zip",
                                    "application/x-cbz",
                                    "application/x-cbr",
                                    "*/*"
                                )
                                ResourceMediaType.EBOOK -> arrayOf("application/epub+zip", "application/pdf", "*/*")
                                ResourceMediaType.WEB_LINK -> arrayOf("*/*")
                            }
                            documentPickerLauncher.launch(mimeFilters)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_local_file_button")
                    ) {
                        Icon(
                            imageVector = if (localUri.isNotBlank()) Icons.Default.CheckCircle else Icons.Default.AttachFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (localUri.isNotBlank()) "تغيير الملف: $attachedFileName"
                            else "اختيار ملف من الجهاز (PDF / صوتي / كوميكس)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("عنوان الكتاب أو المصدر") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resource_title_input")
                )

                if (mediaType != ResourceMediaType.WEB_LINK) {
                    OutlinedTextField(
                        value = totalUnitsText,
                        onValueChange = { input -> totalUnitsText = input.filter { it.isDigit() }.take(6) },
                        label = { Text("إجمالي (${mediaType.unitLabel} — اختياري)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = url,
                    onValueChange = { if (it.length <= 500) url = it },
                    label = { Text("رابط إلكتروني URL (اختياري)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("المهارة المستهدفة:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EnglishSkill.entries.forEach { item ->
                        FilterChip(
                            selected = skill == item,
                            onClick = { skill = item },
                            label = { Text(item.arabicLabel) }
                        )
                    }
                }

                Text("المستوى (CEFR):", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CefrLevel.entries.forEach { level ->
                        FilterChip(
                            selected = cefr == level,
                            onClick = { cefr = level },
                            label = { Text(level.code) }
                        )
                    }
                }

                Text("الأسلوب البحثي:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ResearchMethod.entries.take(6).forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.arabicLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 600) notes = it },
                    label = { Text("ملاحظات الدراسة") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val total = totalUnitsText.toLongOrNull() ?: 0L
                    onAdd(title, url, skill, method, cefr, notes, mediaType, localUri, total)
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_resource_button")
            ) {
                Text("إضافة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

private fun resolveDocumentDisplayName(context: android.content.Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx).orEmpty() else ""
                } else ""
            }.orEmpty()
    }.getOrDefault("")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddFlashcardDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, EnglishSkill) -> Unit
) {
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var skill by remember { mutableStateOf(EnglishSkill.READING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بطاقة مراجعة جديدة", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = front,
                        onValueChange = { if (it.length <= 160) front = it },
                        label = { Text("English Phrase / Word") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flashcard_front_input")
                    )
                }

                OutlinedTextField(
                    value = back,
                    onValueChange = { if (it.length <= 240) back = it },
                    label = { Text("المعنى بالعربية") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_back_input")
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = example,
                        onValueChange = { if (it.length <= 300) example = it },
                        label = { Text("Context Sentence (Optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("تصنيف المهارة:", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EnglishSkill.entries.forEach { item ->
                        FilterChip(
                            selected = skill == item,
                            onClick = { skill = item },
                            label = { Text(item.arabicLabel) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(front, back, example, skill) },
                enabled = front.trim().isNotEmpty() && back.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_add_flashcard_button")
            ) {
                Text("حفظ البطاقة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun EditSkillTargetDialog(
    skill: EnglishSkill,
    currentWeeklyTarget: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var target by remember { mutableFloatStateOf(currentWeeklyTarget.toFloat().coerceIn(30f, 600f)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الهدف الأسبوعي لمهارة ${skill.arabicLabel}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = skill.researchBasis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${target.roundToInt()} دقيقة أسبوعياً",
                    style = MaterialTheme.typography.headlineSmall,
                    color = skill.accentColor
                )
                Slider(
                    value = target,
                    onValueChange = { target = it },
                    valueRange = 30f..600f,
                    steps = 18
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(target.roundToInt().toLong()) }) {
                Text("تحديث الهدف")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileDialog(
    currentName: String,
    currentLevel: CefrLevel,
    currentDailyGoal: Long,
    onDismiss: () -> Unit,
    onSave: (String, CefrLevel, Long) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var level by remember { mutableStateOf(currentLevel) }
    var dailyGoal by remember { mutableIntStateOf(currentDailyGoal.toInt().coerceIn(15, 180)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تخصيص الخطة الدراسية") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("الاسم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("المستوى المستهدف (CEFR):", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CefrLevel.entries.forEach { item ->
                        FilterChip(
                            selected = level == item,
                            onClick = { level = item },
                            label = { Text(item.code) }
                        )
                    }
                }
                Text("الهدف اليومي: $dailyGoal دقيقة", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = dailyGoal.toFloat(),
                    onValueChange = { dailyGoal = it.roundToInt() },
                    valueRange = 15f..180f,
                    steps = 10
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, level, dailyGoal.toLong()) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun FocusTimerDialog(
    state: TimerState,
    onToggleRun: () -> Unit,
    onAdvancePhase: () -> Unit,
    onSaveAndFinish: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var takeaway by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.isFluency432) "تقنية الطلاقة 4 / 3 / 2" else "مؤقت التركيز — ${state.skill.arabicLabel}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق المؤقت"
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isFluency432) {
                        val phaseLabels = listOf(
                            "الجولة 1: تحدّث عن موضوعك في 4 دقائق",
                            "الجولة 2: أعد نفس الفكرة في 3 دقائق",
                            "الجولة 3: لخّصها بطلاقة في دقيقتين!"
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = phaseLabels[state.fluencyPhaseIndex],
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    textAlign = TextAlign.Center
                                )
                                LinearProgressIndicator(
                                    progress = { (state.fluencyPhaseIndex + 1) / 3f },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else if (state.resourceTitle.isNotBlank()) {
                        Text(
                            text = state.resourceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    val shownSeconds = if (state.isFluency432) state.fluencyPhaseRemainingSeconds else state.elapsedSeconds
                    val mins = shownSeconds / 60
                    val secs = shownSeconds % 60
                    Surface(
                        color = state.skill.tintColor,
                        shape = RoundedCornerShape(32.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                            color = state.skill.accentColor,
                            modifier = Modifier.padding(horizontal = 44.dp, vertical = 28.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onToggleRun,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(if (state.isRunning) "إيقاف مؤقت" else "ابدأ")
                        }

                        if (state.isFluency432 && state.fluencyPhaseIndex < 2) {
                            OutlinedButton(
                                onClick = onAdvancePhase,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(52.dp)
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = null)
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("الجولة التالية")
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = takeaway,
                        onValueChange = { if (it.length <= 400) takeaway = it },
                        label = { Text("ملاحظة أو جملة جديدة التقطتها") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveAndFinish(takeaway) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text("إنهاء وحفظ الجلسة (${maxOf(1, (state.elapsedSeconds + 30) / 60)} دقيقة)")
                    }
                }
            }
        }
    }
}
