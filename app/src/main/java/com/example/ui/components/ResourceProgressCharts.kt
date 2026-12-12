package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.EnglishSkill
import com.example.data.model.ResearchMethod
import com.example.data.model.ResourceStatus
import com.example.data.model.StudyResource
import kotlin.math.max

private enum class ResourceChartMode(val label: String) {
    BY_SKILL("حسب المهارة"),
    BY_METHOD("حسب المنهج العلمي")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveResourceStatsCard(
    resources: List<StudyResource>,
    selectedSkillFilter: EnglishSkill?,
    onSelectSkillFilter: (EnglishSkill?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    var chartMode by remember { mutableStateOf(ResourceChartMode.BY_SKILL) }
    var selectedSkillIdx by remember(selectedSkillFilter) {
        mutableIntStateOf(
            selectedSkillFilter?.let { EnglishSkill.entries.indexOf(it) } ?: 0
        )
    }
    var selectedMethod by remember { mutableStateOf<ResearchMethod?>(null) }

    val totalCount = resources.size
    val completedCount = resources.count { ResourceStatus.fromRaw(it.status) == ResourceStatus.COMPLETED }
    val inProgressCount = resources.count { ResourceStatus.fromRaw(it.status) == ResourceStatus.IN_PROGRESS }
    val savedCount = (totalCount - completedCount - inProgressCount).coerceAtLeast(0)
    val totalMinutesOnResources = resources.sumOf { it.minutesSpent }
    val completionRatio = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "resChartAnim"
    )

    val completedColor = MaterialTheme.colorScheme.secondary
    val inProgressColor = MaterialTheme.colorScheme.tertiary
    val savedColor = MaterialTheme.colorScheme.outline

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_resource_charts_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Overall Donut Ring
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp)
                    ) {
                        val trackCol = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = trackCol,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            if (totalCount > 0) {
                                val inProgSweep = (inProgressCount.toFloat() / totalCount) * 360f * animProgress
                                val compSweep = completionRatio * 360f * animProgress
                                drawArc(
                                    color = inProgressColor,
                                    startAngle = -90f + compSweep,
                                    sweepAngle = inProgSweep,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    color = completedColor,
                                    startAngle = -90f,
                                    sweepAngle = compSweep,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                        }
                        Text(
                            text = "${(completionRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PieChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "إحصائيات المصادر والتقدم",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "$completedCount مكتمل • $inProgressCount قيد الدراسة • $savedCount محفوظ ($totalMinutesOnResources د)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "طي الرسم البياني" else "عرض الرسم البياني"
                    )
                }
            }

            if (expanded) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ResourceChartMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = chartMode == mode,
                            onClick = { chartMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = ResourceChartMode.entries.size),
                            modifier = Modifier.testTag("resource_chart_mode_${mode.name.lowercase()}")
                        ) {
                            Text(mode.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                AnimatedContent(targetState = chartMode, label = "resourceChartSwitch") { mode ->
                    if (mode == ResourceChartMode.BY_SKILL) {
                        val skillStats = EnglishSkill.entries.map { skill ->
                            val list = resources.filter { EnglishSkill.fromRaw(it.skillType) == skill }
                            SkillResourceStats(
                                skill = skill,
                                total = list.size,
                                completed = list.count { ResourceStatus.fromRaw(it.status) == ResourceStatus.COMPLETED },
                                inProgress = list.count { ResourceStatus.fromRaw(it.status) == ResourceStatus.IN_PROGRESS },
                                saved = list.count { ResourceStatus.fromRaw(it.status) == ResourceStatus.SAVED },
                                minutes = list.sumOf { it.minutesSpent }
                            )
                        }
                        val maxCount = max(1, skillStats.maxOfOrNull { it.total } ?: 1)

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                val guideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .width(26.dp)
                                                .height(145.dp),
                                            verticalArrangement = Arrangement.SpaceBetween,
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text("$maxCount", style = MaterialTheme.typography.labelSmall, color = labelColor)
                                            Text("${maxCount / 2}", style = MaterialTheme.typography.labelSmall, color = labelColor)
                                            Text("0", style = MaterialTheme.typography.labelSmall, color = labelColor)
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(150.dp)
                                                .pointerInput(skillStats) {
                                                    detectTapGestures { offset ->
                                                        val slotW = size.width.toFloat() / skillStats.size
                                                        selectedSkillIdx = (offset.x / slotW).toInt().coerceIn(0, skillStats.lastIndex)
                                                    }
                                                }
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                val topPad = 8.dp.toPx()
                                                val bottomPad = 6.dp.toPx()
                                                val drawH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                                                val slotW = size.width / skillStats.size

                                                listOf(0f, 0.5f, 1f).forEach { f ->
                                                    val y = topPad + drawH * (1f - f)
                                                    drawLine(
                                                        color = gridColor,
                                                        start = Offset(0f, y),
                                                        end = Offset(size.width, y),
                                                        strokeWidth = 1.dp.toPx()
                                                    )
                                                }

                                                if (selectedSkillIdx in skillStats.indices) {
                                                    drawRect(
                                                        color = guideColor,
                                                        topLeft = Offset(slotW * selectedSkillIdx + 4.dp.toPx(), topPad),
                                                        size = Size((slotW - 8.dp.toPx()).coerceAtLeast(4f), drawH)
                                                    )
                                                }

                                                val barW = (slotW * 0.48f).coerceIn(18.dp.toPx(), 44.dp.toPx())
                                                skillStats.forEachIndexed { idx, stat ->
                                                    val leftX = slotW * idx + (slotW - barW) / 2f
                                                    var curBottom = topPad + drawH
                                                    val segments = listOf(
                                                        stat.completed to stat.skill.accentColor,
                                                        stat.inProgress to inProgressColor,
                                                        stat.saved to savedColor.copy(alpha = 0.55f)
                                                    )
                                                    segments.forEach { (count, col) ->
                                                        if (count > 0) {
                                                            val segH = ((count.toFloat() / maxCount.toFloat()) * drawH * animProgress)
                                                                .coerceAtLeast(4.dp.toPx())
                                                            val segTop = (curBottom - segH).coerceAtLeast(topPad)
                                                            drawRoundRect(
                                                                color = col,
                                                                topLeft = Offset(leftX, segTop),
                                                                size = Size(barW, (curBottom - segTop).coerceAtLeast(0f)),
                                                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                                            )
                                                            curBottom = segTop - 1.5.dp.toPx()
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 32.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        skillStats.forEachIndexed { idx, stat ->
                                            val isSel = idx == selectedSkillIdx
                                            Text(
                                                text = stat.skill.arabicLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSel) stat.skill.accentColor else labelColor,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { selectedSkillIdx = idx }
                                            )
                                        }
                                    }
                                }
                            }

                            // Legend
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LegendItem("مكتمل", completedColor)
                                LegendItem("قيد الدراسة", inProgressColor)
                                LegendItem("محفوظ", savedColor.copy(alpha = 0.65f))
                            }

                            // Interactive Selected Skill Tooltip
                            val activeStat = skillStats.getOrNull(selectedSkillIdx)
                            if (activeStat != null) {
                                Surface(
                                    color = activeStat.skill.tintColor,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("resource_chart_tooltip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${activeStat.skill.arabicLabel}: ${activeStat.total} مصادر (${activeStat.minutes} د مسجلة)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = activeStat.skill.accentColor
                                            )
                                            Text(
                                                text = "مكتمل: ${activeStat.completed} • قيد الدراسة: ${activeStat.inProgress} • محفوظ: ${activeStat.saved}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                val target = if (selectedSkillFilter == activeStat.skill) null else activeStat.skill
                                                onSelectSkillFilter(target)
                                            }
                                        ) {
                                            Text(
                                                text = if (selectedSkillFilter == activeStat.skill) "عرض الكل" else "تصفية"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Distribution by Scientific Research Method
                        val methodGroups = ResearchMethod.entries.mapNotNull { method ->
                            val list = resources.filter { ResearchMethod.fromRaw(it.researchMethod) == method }
                            if (list.isEmpty()) null else Triple(
                                method,
                                list.size,
                                list.count { ResourceStatus.fromRaw(it.status) == ResourceStatus.COMPLETED } to list.sumOf { it.minutesSpent }
                            )
                        }.sortedByDescending { it.second }

                        val maxMethodCount = max(1, methodGroups.maxOfOrNull { it.second } ?: 1)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            methodGroups.forEach { (method, total, pair) ->
                                val (comp, mins) = pair
                                val isSel = selectedMethod == method
                                Surface(
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedMethod = if (isSel) null else method }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${method.arabicLabel} (${method.studyCitation})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "$comp/$total مكتمل • ${mins}د",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (total.toFloat() / maxMethodCount.toFloat()).coerceIn(0f, 1f) },
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SkillResourceStats(
    val skill: EnglishSkill,
    val total: Int,
    val completed: Int,
    val inProgress: Int,
    val saved: Int,
    val minutes: Long
)

@Composable
private fun LegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
