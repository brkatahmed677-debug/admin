package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import com.example.data.model.EnglishSkill
import com.example.data.model.ResearchStrand
import com.example.data.model.ResourceMediaType
import com.example.data.model.StudyResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

private class PdfDocumentHolder(
    val pfd: ParcelFileDescriptor,
    val renderer: PdfRenderer,
    val mutex: Mutex = Mutex()
) {
    val pageCount: Int get() = renderer.pageCount

    suspend fun renderPage(index: Int): ImageBitmap = mutex.withLock {
        withContext(Dispatchers.IO) {
            renderer.openPage(index).use { page ->
                val targetWidth = 1100
                val scale = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                val targetHeight = (page.height * scale).roundToInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                Canvas(bitmap).drawColor(AndroidColor.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap.asImageBitmap()
            }
        }
    }

    suspend fun closeSafely() = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching { renderer.close() }
            runCatching { pfd.close() }
        }
    }
}

@Composable
fun PdfReaderDialog(
    resource: StudyResource,
    onSaveProgress: (currentPage: Long, totalPages: Long) -> Unit,
    onSaveAndLogSession: (currentPage: Long, totalPages: Long, minutes: Long) -> Unit,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var holder by remember(resource.localUri) { mutableStateOf<PdfDocumentHolder?>(null) }
    var loadError by remember(resource.localUri) { mutableStateOf<String?>(null) }
    var isLoadingPage by remember { mutableStateOf(true) }
    var pageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var currentPageIndex by remember(resource.id) {
        mutableIntStateOf((resource.currentUnit - 1L).coerceAtLeast(0L).toInt())
    }
    var totalPages by remember(resource.id) {
        mutableIntStateOf(resource.totalUnits.toInt().coerceAtLeast(0))
    }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (zoomScale * zoomChange).coerceIn(1f, 3.5f)
        zoomScale = nextScale
        panOffset = if (nextScale <= 1.02f) Offset.Zero else panOffset + panChange
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    LaunchedEffect(resource.localUri) {
        isLoadingPage = true
        loadError = null
        val opened = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(resource.localUri)
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: error("تعذّر فتح ملف PDF")
                val renderer = PdfRenderer(pfd)
                PdfDocumentHolder(pfd, renderer)
            }
        }
        opened.onSuccess { doc ->
            holder = doc
            totalPages = doc.pageCount
            if (doc.pageCount == 0) {
                loadError = "ملف PDF لا يحتوي على صفحات"
                isLoadingPage = false
            } else {
                currentPageIndex = currentPageIndex.coerceIn(0, doc.pageCount - 1)
            }
        }.onFailure { err ->
            loadError = err.localizedMessage ?: "تعذّر الوصول إلى ملف PDF. يمكنك فتحه بتطبيق خارجي."
            isLoadingPage = false
        }
    }

    DisposableEffect(holder) {
        val currentHolder = holder
        onDispose {
            if (currentHolder != null) {
                runCatching { currentHolder.renderer.close() }
                runCatching { currentHolder.pfd.close() }
            }
        }
    }

    LaunchedEffect(holder, currentPageIndex) {
        val doc = holder ?: return@LaunchedEffect
        if (doc.pageCount <= 0) return@LaunchedEffect
        val safeIdx = currentPageIndex.coerceIn(0, doc.pageCount - 1)
        isLoadingPage = true
        zoomScale = 1f
        panOffset = Offset.Zero
        runCatching { doc.renderPage(safeIdx) }
            .onSuccess { bmp ->
                pageBitmap = bmp
                isLoadingPage = false
            }
            .onFailure {
                loadError = "تعذّر عرض هذه الصفحة من الملف"
                isLoadingPage = false
            }
    }

    val handleCloseAndSaveProgress: () -> Unit = {
        if (totalPages > 0) {
            onSaveProgress((currentPageIndex + 1L), totalPages.toLong())
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = handleCloseAndSaveProgress,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = handleCloseAndSaveProgress)
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Top Reader Toolbar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = EnglishSkill.READING.accentColor
                            )
                            Column {
                                Text(
                                    text = resource.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (totalPages > 0) {
                                        "صفحة ${currentPageIndex + 1} من $totalPages • ${elapsedSeconds / 60}:${"%02d".format(elapsedSeconds % 60)}"
                                    } else {
                                        "قارئ PDF المدمج"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (zoomScale > 1.05f) {
                            IconButton(onClick = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            }) {
                                Icon(Icons.Default.ZoomOutMap, contentDescription = "إعادة ضبط التكبير")
                            }
                        }

                        IconButton(onClick = onOpenExternal) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "فتح بتطبيق خارجي"
                            )
                        }

                        IconButton(
                            onClick = handleCloseAndSaveProgress,
                            modifier = Modifier.testTag("close_pdf_reader_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق القارئ")
                        }
                    }
                }

                // Page Canvas Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loadError != null -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = loadError.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(onClick = onOpenExternal) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("فتح الملف بتطبيق خارجي")
                                    }
                                }
                            }
                        }

                        pageBitmap != null -> {
                            Image(
                                bitmap = pageBitmap!!,
                                contentDescription = "صفحة ${currentPageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .transformable(state = transformState)
                                    .graphicsLayer(
                                        scaleX = zoomScale,
                                        scaleY = zoomScale,
                                        translationX = panOffset.x,
                                        translationY = panOffset.y
                                    )
                            )
                        }
                    }

                    if (isLoadingPage && loadError == null) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }

                // Bottom Controls Bar
                if (totalPages > 0 && loadError == null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (totalPages > 1) {
                                Slider(
                                    value = currentPageIndex.toFloat(),
                                    onValueChange = { currentPageIndex = it.roundToInt().coerceIn(0, totalPages - 1) },
                                    valueRange = 0f..(totalPages - 1).toFloat()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { if (currentPageIndex > 0) currentPageIndex -= 1 },
                                    enabled = currentPageIndex > 0,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                                    Text("السابقة")
                                }

                                val minsToLog = max(1L, (elapsedSeconds + 30L) / 60L)
                                Button(
                                    onClick = {
                                        onSaveAndLogSession(
                                            currentPageIndex + 1L,
                                            totalPages.toLong(),
                                            minsToLog
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EnglishSkill.READING.accentColor
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("حفظ (${minsToLog} د)")
                                }

                                OutlinedButton(
                                    onClick = { if (currentPageIndex < totalPages - 1) currentPageIndex += 1 },
                                    enabled = currentPageIndex < totalPages - 1,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("التالية")
                                    Icon(Icons.Default.ChevronLeft, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudiobookPlayerDialog(
    resource: StudyResource,
    onSaveProgress: (currentMinute: Long, totalMinutes: Long) -> Unit,
    onSaveAndLogSession: (currentMinute: Long, totalMinutes: Long, listenedMinutes: Long) -> Unit,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isPrepared by remember(resource.localUri) { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var loadError by remember(resource.localUri) { mutableStateOf<String?>(null) }
    var durationMs by remember { mutableIntStateOf((resource.totalUnits * 60_000L).toInt().coerceAtLeast(0)) }
    var positionMs by remember { mutableIntStateOf((resource.currentUnit * 60_000L).toInt().coerceAtLeast(0)) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var activeListeningSeconds by remember { mutableIntStateOf(0) }

    val mediaPlayer = remember(resource.localUri) { MediaPlayer() }

    DisposableEffect(resource.localUri) {
        loadError = null
        isPrepared = false
        runCatching {
            val uri = Uri.parse(resource.localUri)
            mediaPlayer.setDataSource(context, uri)
            mediaPlayer.setOnPreparedListener { mp ->
                val dur = mp.duration.coerceAtLeast(0)
                durationMs = dur
                val resumeMs = (resource.currentUnit * 60_000L).toInt().coerceIn(0, dur)
                if (resumeMs > 0) {
                    mp.seekTo(resumeMs)
                    positionMs = resumeMs
                }
                isPrepared = true
            }
            mediaPlayer.setOnCompletionListener {
                isPlaying = false
                positionMs = durationMs
            }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                loadError = "تعذّر تشغيل الملف الصوتي داخل التطبيق. جرّب الفتح بتطبيق خارجي."
                true
            }
            mediaPlayer.prepareAsync()
        }.onFailure { err ->
            loadError = err.localizedMessage ?: "تعذّر الوصول للملف الصوتي"
        }

        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
        }
    }

    LaunchedEffect(isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            delay(500L)
            runCatching {
                if (mediaPlayer.isPlaying) {
                    positionMs = mediaPlayer.currentPosition
                }
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(1000L)
            activeListeningSeconds += 1
        }
    }

    val applySpeed: (Float) -> Unit = { speed ->
        playbackSpeed = speed
        if (isPrepared) {
            runCatching {
                mediaPlayer.playbackParams = mediaPlayer.playbackParams.setSpeed(speed)
            }
        }
    }

    val currentMin = (positionMs / 60_000L)
    val totalMin = max(resource.totalUnits, durationMs / 60_000L)

    val handleDismiss: () -> Unit = {
        if (isPrepared) {
            onSaveProgress(currentMin, totalMin)
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = handleDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = handleDismiss)
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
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
                            imageVector = Icons.Default.Headphones,
                            contentDescription = null,
                            tint = EnglishSkill.LISTENING.accentColor
                        )
                        Text(
                            text = "مشغّل الكتب الصوتية",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row {
                        IconButton(onClick = onOpenExternal) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "فتح بتطبيق خارجي")
                        }
                        IconButton(
                            onClick = handleDismiss,
                            modifier = Modifier.testTag("close_audiobook_player_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق المشغّل")
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = EnglishSkill.LISTENING.tintColor,
                        modifier = Modifier.size(116.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = null,
                                tint = EnglishSkill.LISTENING.accentColor,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = resource.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "استمع بسرعتك المناسبة لتعزيز الفهم المسموع (Narrow Listening)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (loadError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(loadError.orEmpty(), textAlign = TextAlign.Center)
                                Button(onClick = onOpenExternal) {
                                    Text("فتح بتطبيق الصوتيات الخارجي")
                                }
                            }
                        }
                    } else if (!isPrepared) {
                        CircularProgressIndicator(color = EnglishSkill.LISTENING.accentColor)
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Slider(
                                value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1).toFloat()),
                                onValueChange = { newPos ->
                                    positionMs = newPos.roundToInt()
                                    runCatching { mediaPlayer.seekTo(positionMs) }
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1).toFloat()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelMedium)
                                Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val target = (positionMs - 15_000).coerceAtLeast(0)
                                    positionMs = target
                                    runCatching { mediaPlayer.seekTo(target) }
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.FastRewind, contentDescription = "ترجيع 15 ثانية")
                                Spacer(Modifier.width(4.dp))
                                Text("15 ث")
                            }

                            Button(
                                onClick = {
                                    runCatching {
                                        if (mediaPlayer.isPlaying) {
                                            mediaPlayer.pause()
                                            isPlaying = false
                                        } else {
                                            mediaPlayer.playbackParams = mediaPlayer.playbackParams.setSpeed(playbackSpeed)
                                            mediaPlayer.start()
                                            isPlaying = true
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EnglishSkill.LISTENING.accentColor
                                ),
                                shape = CircleShape,
                                modifier = Modifier.size(68.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    modifier = Modifier.size(34.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val target = (positionMs + 15_000).coerceAtMost(durationMs)
                                    positionMs = target
                                    runCatching { mediaPlayer.seekTo(target) }
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("15 ث")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.FastForward, contentDescription = "تقديم 15 ثانية")
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.8f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                                FilterChip(
                                    selected = playbackSpeed == speed,
                                    onClick = { applySpeed(speed) },
                                    label = { Text("${speed}x") }
                                )
                            }
                        }
                    }
                }

                val listenedMins = max(1L, (activeListeningSeconds + 30L) / 60L)
                Button(
                    onClick = {
                        onSaveAndLogSession(currentMin, totalMin, listenedMins)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EnglishSkill.LISTENING.accentColor),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text("إنهاء وحفظ موضع الاستماع (${listenedMins} دقيقة)")
                }
            }
        }
    }
}

@Composable
fun EditResourceUnitProgressDialog(
    resource: StudyResource,
    onDismiss: () -> Unit,
    onSave: (currentUnit: Long, totalUnits: Long) -> Unit
) {
    val mediaType = ResourceMediaType.fromRaw(resource.mediaType)
    var currentText by remember { mutableStateOf(resource.currentUnit.toString()) }
    var totalText by remember { mutableStateOf(if (resource.totalUnits > 0L) resource.totalUnits.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تحديث تقدّم ${mediaType.arabicLabel}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = resource.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { input -> currentText = input.filter { it.isDigit() }.take(6) },
                    label = { Text("الوحدة الحالية (${mediaType.unitLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { input -> totalText = input.filter { it.isDigit() }.take(6) },
                    label = { Text("الإجمالي (${mediaType.unitLabel} — اختياري)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cur = currentText.toLongOrNull() ?: 0L
                    val tot = totalText.toLongOrNull() ?: 0L
                    onSave(cur, tot)
                },
                modifier = Modifier.testTag("confirm_unit_progress_button")
            ) {
                Text("حفظ التقدّم")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val hours = totalSec / 3600
    val mins = (totalSec % 3600) / 60
    val secs = totalSec % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, mins, secs) else "%02d:%02d".format(mins, secs)
}
