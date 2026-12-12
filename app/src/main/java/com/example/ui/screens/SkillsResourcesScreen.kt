package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.CefrLevel
import com.example.data.model.EnglishSkill
import com.example.data.model.ResearchMethod
import com.example.data.model.ResourceMediaType
import com.example.data.model.ResourceStatus
import com.example.data.model.StudyResource
import com.example.ui.components.InteractiveResourceStatsCard
import com.example.ui.viewmodel.SkillProgressSummary
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillsResourcesScreen(
    selectedSkill: EnglishSkill?,
    onSelectSkill: (EnglishSkill?) -> Unit,
    skillSummaries: List<SkillProgressSummary>,
    resourcesState: UiState<List<StudyResource>>,
    onUpdateStatus: (StudyResource, ResourceStatus) -> Unit,
    onUpdateProgress: (StudyResource, Long, Long?) -> Unit,
    onEditUnitProgress: (StudyResource) -> Unit,
    onOpenPdfReader: (StudyResource) -> Unit,
    onOpenAudiobookPlayer: (StudyResource) -> Unit,
    onShowMessage: (String) -> Unit,
    onDeleteResource: (StudyResource) -> Unit,
    onOpenAddResource: (EnglishSkill) -> Unit,
    onLogSessionForResource: (StudyResource) -> Unit,
    onStartTimerForResource: (StudyResource) -> Unit,
    onEditSkillTarget: (EnglishSkill, Long) -> Unit
) {
    val context = LocalContext.current
    var selectedCefr by remember { mutableStateOf<CefrLevel?>(null) }
    var selectedMediaType by remember { mutableStateOf<ResourceMediaType?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onOpenAddResource(selectedSkill ?: EnglishSkill.READING) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_resource_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة مصدر تعليمي")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "المهارات الأربع والمصادر العلمية",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "مصادر مختارة ومصنّفة حسب القراءة، الاستماع، التحدث، والكتابة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4 Skills Horizontal Filter Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedSkill == null,
                        onClick = { onSelectSkill(null) },
                        label = { Text("جميع المهارات") },
                        modifier = Modifier.testTag("filter_skill_all")
                    )
                    EnglishSkill.entries.forEach { skill ->
                        FilterChip(
                            selected = selectedSkill == skill,
                            onClick = { onSelectSkill(skill) },
                            leadingIcon = {
                                Icon(
                                    imageVector = skillIcon(skill),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(skill.arabicLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = skill.tintColor,
                                selectedLabelColor = skill.accentColor,
                                selectedLeadingIconColor = skill.accentColor
                            ),
                            modifier = Modifier.testTag("filter_skill_${skill.docId}")
                        )
                    }
                }
            }

            // Interactive Resource Progress & Method Distribution Charts
            if (resourcesState is UiState.Success) {
                item {
                    InteractiveResourceStatsCard(
                        resources = resourcesState.data,
                        selectedSkillFilter = selectedSkill,
                        onSelectSkillFilter = onSelectSkill
                    )
                }
            }

            // Per-Skill Detailed Progress Banner when a specific skill is selected
            if (selectedSkill != null) {
                val summary = skillSummaries.firstOrNull { it.skill == selectedSkill }
                if (summary != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = selectedSkill.tintColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = skillIcon(selectedSkill),
                                            contentDescription = null,
                                            tint = selectedSkill.accentColor
                                        )
                                        Text(
                                            text = "تقدّم مهارة ${selectedSkill.arabicLabel}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = selectedSkill.accentColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = { onEditSkillTarget(selectedSkill, summary.weeklyTargetMinutes) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "تعديل الهدف الأسبوعي",
                                            tint = selectedSkill.accentColor
                                        )
                                    }
                                }

                                Text(
                                    text = selectedSkill.researchBasis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                LinearProgressIndicator(
                                    progress = { summary.minuteProgressRatio },
                                    color = selectedSkill.accentColor,
                                    trackColor = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${summary.loggedMinutes} / ${summary.weeklyTargetMinutes} دقيقة أسبوعياً",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = selectedSkill.accentColor
                                    )
                                    Text(
                                        text = "${summary.completedResources} مكتمل • ${summary.inProgressResources} قيد الدراسة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CEFR Level & Media Type Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedMediaType == null,
                            onClick = { selectedMediaType = null },
                            label = { Text("كل الأنواع") }
                        )
                        ResourceMediaType.entries.forEach { mType ->
                            FilterChip(
                                selected = selectedMediaType == mType,
                                onClick = {
                                    selectedMediaType = if (selectedMediaType == mType) null else mType
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = mediaTypeIcon(mType),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mType.shortLabel) },
                                modifier = Modifier.testTag("filter_media_${mType.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCefr == null,
                            onClick = { selectedCefr = null },
                            label = { Text("كل المستويات") }
                        )
                        CefrLevel.entries.forEach { level ->
                            FilterChip(
                                selected = selectedCefr == level,
                                onClick = { selectedCefr = if (selectedCefr == level) null else level },
                                label = { Text(level.code) }
                            )
                        }
                    }
                }
            }

            when (resourcesState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = resourcesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val filtered = resourcesState.data.filter { res ->
                        val skillMatch = selectedSkill == null || EnglishSkill.fromRaw(res.skillType) == selectedSkill
                        val cefrMatch = selectedCefr == null || res.cefrLevel == selectedCefr?.code
                        val mediaMatch = selectedMediaType == null || ResourceMediaType.fromRaw(res.mediaType) == selectedMediaType
                        skillMatch && cefrMatch && mediaMatch
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("لا توجد مصادر مطابقة للتصفية الحالية", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "اضغط على زر + لإضافة كتبك وملفات PDF أو الكتب الصوتية والكوميكس.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { resource ->
                            val mediaType = ResourceMediaType.fromRaw(resource.mediaType)
                            ResourceCard(
                                resource = resource,
                                onOpenResource = {
                                    val hasLocal = resource.localUri.isNotBlank()
                                    val mime = if (hasLocal) {
                                        runCatching {
                                            context.contentResolver.getType(Uri.parse(resource.localUri))
                                        }.getOrNull().orEmpty().lowercase()
                                    } else ""
                                    when {
                                        hasLocal && (mediaType == ResourceMediaType.PDF_BOOK || mime.contains("pdf")) -> {
                                            onOpenPdfReader(resource)
                                        }
                                        hasLocal && (mediaType == ResourceMediaType.AUDIOBOOK || mime.startsWith("audio/")) -> {
                                            onOpenAudiobookPlayer(resource)
                                        }
                                        hasLocal -> {
                                            runCatching {
                                                val uri = Uri.parse(resource.localUri)
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, context.contentResolver.getType(uri) ?: "*/*")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            }.onFailure {
                                                onShowMessage("لا يوجد تطبيق مثبت لفتح هذا النوع من الملفات؛ يمكنك فتحه من مدير الملفات وتحديث تقدّمك هنا.")
                                            }
                                        }
                                        resource.url.isNotBlank() -> {
                                            runCatching {
                                                val url = resource.url
                                                val cleanUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
                                            }.onFailure {
                                                onShowMessage("تعذّر فتح الرابط")
                                            }
                                        }
                                    }
                                },
                                onChangeStatus = { newStatus -> onUpdateStatus(resource, newStatus) },
                                onStepUnit = { delta ->
                                    val next = (resource.currentUnit + delta).coerceAtLeast(0L)
                                    val clamped = if (resource.totalUnits > 0L) next.coerceAtMost(resource.totalUnits) else next
                                    onUpdateProgress(resource, clamped, null)
                                },
                                onEditUnitProgress = { onEditUnitProgress(resource) },
                                onLogSession = { onLogSessionForResource(resource) },
                                onStartTimer = { onStartTimerForResource(resource) },
                                onDelete = { onDeleteResource(resource) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResourceCard(
    resource: StudyResource,
    onOpenResource: () -> Unit,
    onChangeStatus: (ResourceStatus) -> Unit,
    onStepUnit: (Long) -> Unit,
    onEditUnitProgress: () -> Unit,
    onLogSession: () -> Unit,
    onStartTimer: () -> Unit,
    onDelete: () -> Unit
) {
    val skill = EnglishSkill.fromRaw(resource.skillType)
    val method = ResearchMethod.fromRaw(resource.researchMethod)
    val status = ResourceStatus.fromRaw(resource.status)
    val mediaType = ResourceMediaType.fromRaw(resource.mediaType)
    val showUnitTracker = mediaType != ResourceMediaType.WEB_LINK || resource.totalUnits > 0L || resource.currentUnit > 0L

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(color = skill.tintColor, shape = RoundedCornerShape(50)) {
                            Text(
                                text = skill.arabicLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = skill.accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (mediaType != ResourceMediaType.WEB_LINK || resource.localUri.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = mediaTypeIcon(mediaType),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = mediaType.arabicLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (resource.localUri.isNotBlank()) {
                                        Icon(
                                            imageVector = Icons.Default.AttachFile,
                                            contentDescription = "ملف مرفق",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${method.arabicLabel} • ${method.studyCitation}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = resource.cefrLevel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = resource.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (!resource.curatedFlag) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف المصدر",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (resource.notes.isNotBlank()) {
                Text(
                    text = resource.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Book / PDF / Audiobook / Comic Unit Progress Bar
            if (showUnitTracker) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val progressLabel = if (resource.totalUnits > 0L) {
                                "${resource.currentUnit} / ${resource.totalUnits} ${mediaType.unitLabel}"
                            } else {
                                "الوحدة الحالية: ${resource.currentUnit} ${mediaType.unitLabel}"
                            }
                            Text(
                                text = progressLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = skill.accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onStepUnit(-1L) },
                                    enabled = resource.currentUnit > 0L,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "إنقاص وحدة",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onStepUnit(1L) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "إضافة وحدة",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onEditUnitProgress,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "تعديل التقدم",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (resource.totalUnits > 0L) {
                            val ratio = (resource.currentUnit.toFloat() / resource.totalUnits.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { ratio },
                                color = skill.accentColor,
                                trackColor = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }

            // Progress status chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                ResourceStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { onChangeStatus(option) },
                        leadingIcon = if (option == ResourceStatus.COMPLETED && status == option) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(option.arabicLabel) }
                    )
                }

                if (resource.minutesSpent > 0L) {
                    AssistChip(
                        onClick = {},
                        label = { Text("${resource.minutesSpent} د مسجلة") }
                    )
                }
            }

            // Action row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (resource.localUri.isNotBlank() || resource.url.isNotBlank()) {
                    val openLabel = when {
                        resource.localUri.isNotBlank() && mediaType == ResourceMediaType.PDF_BOOK -> "قراءة"
                        resource.localUri.isNotBlank() && mediaType == ResourceMediaType.AUDIOBOOK -> "استماع"
                        else -> "فتح"
                    }
                    OutlinedButton(
                        onClick = onOpenResource,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (resource.localUri.isNotBlank()) mediaTypeIcon(mediaType) else Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(openLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedButton(
                    onClick = onStartTimer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مؤقت")
                }

                Button(
                    onClick = onLogSession,
                    colors = ButtonDefaults.buttonColors(containerColor = skill.accentColor),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ وقت")
                }
            }
        }
    }
}

private fun mediaTypeIcon(type: ResourceMediaType): ImageVector = when (type) {
    ResourceMediaType.WEB_LINK -> Icons.Default.Link
    ResourceMediaType.PDF_BOOK -> Icons.Default.PictureAsPdf
    ResourceMediaType.AUDIOBOOK -> Icons.Default.Headphones
    ResourceMediaType.COMIC -> Icons.Default.AutoStories
    ResourceMediaType.EBOOK -> Icons.AutoMirrored.Filled.MenuBook
}
