package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class ChartPeriod(val arabicLabel: String) {
    WEEKLY("أسبوعي (7 أيام)"),
    MONTHLY("شهري (4 أسابيع)")
}

data class ChartBucket(
    val label: String,
    val subtitle: String,
    val readingMinutes: Long = 0L,
    val listeningMinutes: Long = 0L,
    val speakingMinutes: Long = 0L,
    val writingMinutes: Long = 0L
) {
    val totalMinutes: Long
        get() = readingMinutes + listeningMinutes + speakingMinutes + writingMinutes

    fun minutesFor(skill: EnglishSkill?): Long = when (skill) {
        null -> totalMinutes
        EnglishSkill.READING -> readingMinutes
        EnglishSkill.LISTENING -> listeningMinutes
        EnglishSkill.SPEAKING -> speakingMinutes
        EnglishSkill.WRITING -> writingMinutes
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveSkillStatsCard(
    weeklyBuckets: List<ChartBucket>,
    monthlyBuckets: List<ChartBucket>,
    dailyGoalMinutes: Long,
    onLogSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPeriod by remember { mutableStateOf(ChartPeriod.WEEKLY) }
    var selectedSkill by remember { mutableStateOf<EnglishSkill?>(null) }

    val buckets = if (selectedPeriod == ChartPeriod.WEEKLY) weeklyBuckets else monthlyBuckets
    var selectedIndex by remember(selectedPeriod) {
        mutableIntStateOf((buckets.size - 1).coerceAtLeast(0))
    }

    LaunchedEffect(buckets.size) {
        if (selectedIndex >= buckets.size) {
            selectedIndex = (buckets.size - 1).coerceAtLeast(0)
        }
    }

    val totalInPeriod = buckets.sumOf { it.minutesFor(selectedSkill) }
    val avgPerBucket = if (buckets.isEmpty()) 0 else (totalInPeriod.toFloat() / buckets.size).roundToInt()
    val peakBucket = buckets.maxByOrNull { it.minutesFor(selectedSkill) }

    val benchmarkMinutes = when {
        selectedPeriod == ChartPeriod.WEEKLY && selectedSkill == null -> dailyGoalMinutes
        selectedPeriod == ChartPeriod.WEEKLY && selectedSkill != null -> (dailyGoalMinutes / 4L).coerceAtLeast(10L)
        selectedPeriod == ChartPeriod.MONTHLY && selectedSkill == null -> dailyGoalMinutes * 7L
        else -> ((dailyGoalMinutes * 7L) / 4L).coerceAtLeast(30L)
    }

    val rawMax = maxOf(
        buckets.maxOfOrNull { it.minutesFor(selectedSkill) } ?: 0L,
        benchmarkMinutes
    ).coerceAtLeast(20L)
    val chartMax = (ceil(rawMax / 10.0) * 10).toLong().coerceAtLeast(20L)

    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "chartReveal"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_skill_charts_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "إحصائيات التقدم التفاعلية",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "المس أو اسحب على الرسم لاستعراض التفاصيل",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Weekly vs Monthly Segmented Switcher
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ChartPeriod.entries.forEachIndexed { index, period ->
                    SegmentedButton(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = ChartPeriod.entries.size),
                        modifier = Modifier.testTag("chart_period_${period.name.lowercase()}")
                    ) {
                        Text(
                            text = period.arabicLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Skill Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedSkill == null,
                    onClick = { selectedSkill = null },
                    label = { Text("الكل (تراكمي)") },
                    modifier = Modifier.testTag("chart_skill_all")
                )
                EnglishSkill.entries.forEach { skill ->
                    FilterChip(
                        selected = selectedSkill == skill,
                        onClick = { selectedSkill = if (selectedSkill == skill) null else skill },
                        label = { Text(skill.arabicLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = skill.tintColor,
                            selectedLabelColor = skill.accentColor
                        ),
                        modifier = Modifier.testTag("chart_skill_${skill.docId}")
                    )
                }
            }

            // KPI Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatMiniPill(
                    title = if (selectedPeriod == ChartPeriod.WEEKLY) "مجموع الأسبوع" else "مجموع الشهر",
                    value = "$totalInPeriod د",
                    accent = selectedSkill?.accentColor ?: MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatMiniPill(
                    title = if (selectedPeriod == ChartPeriod.WEEKLY) "المتوسط اليومي" else "المتوسط الأسبوعي",
                    value = "$avgPerBucket د",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                StatMiniPill(
                    title = "أعلى ذروة",
                    value = "${peakBucket?.minutesFor(selectedSkill) ?: 0} د",
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Interactive Canvas Chart (forced LTR horizontally so time flows left->right matching labels)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    val guideColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    val targetLineColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f)
                    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Y-axis scale labels
                        Column(
                            modifier = Modifier
                                .width(36.dp)
                                .height(190.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("${chartMax}m", style = MaterialTheme.typography.labelSmall, color = labelColor)
                            Text("${chartMax / 2}m", style = MaterialTheme.typography.labelSmall, color = labelColor)
                            Text("0m", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(196.dp)
                                .pointerInput(buckets, selectedSkill) {
                                    detectTapGestures { offset ->
                                        if (buckets.isNotEmpty()) {
                                            val slotW = size.width.toFloat() / buckets.size
                                            val idx = (offset.x / slotW).toInt().coerceIn(0, buckets.lastIndex)
                                            selectedIndex = idx
                                        }
                                    }
                                }
                                .pointerInput(buckets, selectedSkill) {
                                    detectHorizontalDragGestures { change, _ ->
                                        change.consume()
                                        if (buckets.isNotEmpty()) {
                                            val slotW = size.width.toFloat() / buckets.size
                                            val idx = (change.position.x / slotW).toInt().coerceIn(0, buckets.lastIndex)
                                            selectedIndex = idx
                                        }
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val topPad = 10.dp.toPx()
                                val bottomPad = 8.dp.toPx()
                                val drawH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                                // Horizontal gridlines
                                listOf(0f, 0.5f, 1f).forEach { fraction ->
                                    val y = topPad + drawH * (1f - fraction)
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }

                                // Target benchmark dashed line
                                val targetRatio = (benchmarkMinutes.toFloat() / chartMax.toFloat()).coerceIn(0f, 1f)
                                val targetY = topPad + drawH * (1f - targetRatio)
                                drawLine(
                                    color = targetLineColor,
                                    start = Offset(0f, targetY),
                                    end = Offset(size.width, targetY),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                )

                                if (buckets.isEmpty()) return@Canvas

                                val slotW = size.width / buckets.size

                                // Selected column highlight
                                if (selectedIndex in buckets.indices) {
                                    val selCenterX = slotW * selectedIndex + slotW / 2f
                                    drawRect(
                                        color = guideColor.copy(alpha = 0.14f),
                                        topLeft = Offset(slotW * selectedIndex + 2.dp.toPx(), topPad),
                                        size = Size((slotW - 4.dp.toPx()).coerceAtLeast(4f), drawH)
                                    )
                                    drawLine(
                                        color = guideColor,
                                        start = Offset(selCenterX, topPad),
                                        end = Offset(selCenterX, topPad + drawH),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                }

                                val singleSkill = selectedSkill
                                if (singleSkill == null) {
                                    // Stacked 4-skill bars
                                    val barW = (slotW * 0.54f).coerceIn(14.dp.toPx(), 42.dp.toPx())
                                    buckets.forEachIndexed { idx, bucket ->
                                        val leftX = slotW * idx + (slotW - barW) / 2f
                                        var currentTopY = topPad + drawH
                                        val segments = listOf(
                                            bucket.readingMinutes to EnglishSkill.READING.accentColor,
                                            bucket.listeningMinutes to EnglishSkill.LISTENING.accentColor,
                                            bucket.speakingMinutes to EnglishSkill.SPEAKING.accentColor,
                                            bucket.writingMinutes to EnglishSkill.WRITING.accentColor
                                        )
                                        segments.forEach { (mins, color) ->
                                            if (mins > 0L) {
                                                val segH = ((mins.toFloat() / chartMax.toFloat()) * drawH * animProgress)
                                                    .coerceAtLeast(3.dp.toPx())
                                                val segTop = (currentTopY - segH).coerceAtLeast(topPad)
                                                drawRoundRect(
                                                    color = color.copy(alpha = if (idx == selectedIndex) 1f else 0.86f),
                                                    topLeft = Offset(leftX, segTop),
                                                    size = Size(barW, (currentTopY - segTop).coerceAtLeast(0f)),
                                                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                                )
                                                currentTopY = segTop - 1.5.dp.toPx()
                                            }
                                        }
                                        if (bucket.totalMinutes == 0L) {
                                            drawRoundRect(
                                                color = gridColor,
                                                topLeft = Offset(leftX, topPad + drawH - 3.dp.toPx()),
                                                size = Size(barW, 3.dp.toPx()),
                                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                            )
                                        }
                                    }
                                } else {
                                    // Smooth Line + Gradient Area chart for selected single skill
                                    val accent = singleSkill.accentColor
                                    val points = buckets.mapIndexed { idx, bucket ->
                                        val x = slotW * idx + slotW / 2f
                                        val ratio = (bucket.minutesFor(singleSkill).toFloat() / chartMax.toFloat()).coerceIn(0f, 1f)
                                        val y = topPad + drawH * (1f - ratio * animProgress)
                                        Offset(x, y)
                                    }

                                    if (points.size >= 2) {
                                        val linePath = Path().apply {
                                            moveTo(points.first().x, points.first().y)
                                            for (i in 0 until points.lastIndex) {
                                                val p0 = points[i]
                                                val p1 = points[i + 1]
                                                val cx = (p0.x + p1.x) / 2f
                                                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                            }
                                        }
                                        val areaPath = Path().apply {
                                            addPath(linePath)
                                            lineTo(points.last().x, topPad + drawH)
                                            lineTo(points.first().x, topPad + drawH)
                                            close()
                                        }
                                        drawPath(
                                            path = areaPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.02f)),
                                                startY = topPad,
                                                endY = topPad + drawH
                                            )
                                        )
                                        drawPath(
                                            path = linePath,
                                            color = accent,
                                            style = Stroke(
                                                width = 3.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }

                                    points.forEachIndexed { idx, pt ->
                                        val isSel = idx == selectedIndex
                                        if (isSel) {
                                            drawCircle(
                                                color = accent.copy(alpha = 0.22f),
                                                radius = 10.dp.toPx(),
                                                center = pt
                                            )
                                        }
                                        drawCircle(
                                            color = Color.White,
                                            radius = if (isSel) 5.5.dp.toPx() else 4.dp.toPx(),
                                            center = pt
                                        )
                                        drawCircle(
                                            color = accent,
                                            radius = if (isSel) 4.dp.toPx() else 2.8.dp.toPx(),
                                            center = pt
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // X-axis bucket labels aligned directly beneath the canvas
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 42.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        buckets.forEachIndexed { idx, bucket ->
                            val isSelected = idx == selectedIndex
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else labelColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedIndex = idx }
                            )
                        }
                    }
                }
            }

            // Interactive Selected Bucket Tooltip Card
            val activeBucket = buckets.getOrNull(selectedIndex)
            AnimatedVisibility(visible = activeBucket != null) {
                if (activeBucket != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chart_tooltip_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${activeBucket.label} (${activeBucket.subtitle})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "الإجمالي: ${activeBucket.minutesFor(selectedSkill)} دقيقة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = selectedSkill?.accentColor ?: MaterialTheme.colorScheme.primary
                                )
                            }

                            if (selectedSkill == null) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SkillBreakdownBadge(EnglishSkill.READING, activeBucket.readingMinutes)
                                    SkillBreakdownBadge(EnglishSkill.LISTENING, activeBucket.listeningMinutes)
                                    SkillBreakdownBadge(EnglishSkill.SPEAKING, activeBucket.speakingMinutes)
                                    SkillBreakdownBadge(EnglishSkill.WRITING, activeBucket.writingMinutes)
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Legend + Benchmark note
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    EnglishSkill.entries.forEach { skill ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedSkill = if (selectedSkill == skill) null else skill
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(skill.accentColor, CircleShape)
                            )
                            Text(
                                text = skill.arabicLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedSkill == skill) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedSkill == skill) skill.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "الخط المتقطع: الهدف (${benchmarkMinutes}د)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (totalInPeriod == 0L) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سجّل جلساتك ليظهر نمو مهاراتك الأسبوعي والشهري هنا.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onLogSession) {
                            Text("+ سجّل الآن")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun SkillBreakdownBadge(skill: EnglishSkill, minutes: Long) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(skill.accentColor, CircleShape)
        )
        Text(
            text = "${skill.arabicLabel}: ${minutes}د",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
