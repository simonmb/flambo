package com.pranshulgg.recordmaster.screens

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavController
import com.pranshulgg.recordmaster.R
import com.pranshulgg.recordmaster.RecordMasterApp
import com.pranshulgg.recordmaster.core.data.AudioFileStore
import com.pranshulgg.recordmaster.core.data.Bookmark
import com.pranshulgg.recordmaster.core.editor.PlaybackWaveform
import com.pranshulgg.recordmaster.core.playback.PlaybackController
import com.pranshulgg.recordmaster.ui.components.DropdownMenu
import com.pranshulgg.recordmaster.ui.components.Symbol
import com.pranshulgg.recordmaster.ui.expressive.LocalReducedMotion
import com.pranshulgg.recordmaster.ui.expressive.pressSpring
import com.pranshulgg.recordmaster.ui.expressive.standardSpring
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayRecordingScreen(
    filePath: String,
    onDone: () -> Unit,
    navController: NavController,
    playback: PlaybackController
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as RecordMasterApp }
    val file = remember(filePath) { File(filePath) }

    val recording by app.repository.observeByPath(filePath)
        .collectAsState(initial = null)

    val bookmarksFlow = remember(recording?.id) {
        recording?.id?.let { app.repository.observeBookmarks(it) }
            ?: flowOf<List<Bookmark>>(emptyList())
    }
    val bookmarks by bookmarksFlow.collectAsState(emptyList())

    val playbackState by playback.state.collectAsState()
    val playbackError by playback.error.collectAsState()
    val isCurrent = playbackState.currentPath == filePath
    val isPlaying = isCurrent && playbackState.isPlaying

    var lastPosition by remember { mutableStateOf(0) }
    val currentPos = if (isCurrent) {
        playbackState.positionMs.toInt().also { lastPosition = it }
    } else {
        lastPosition
    }

    var storedDuration by remember { mutableStateOf(0) }
    val duration = if (isCurrent && playbackState.durationMs > 0) {
        playbackState.durationMs.toInt()
    } else {
        storedDuration
    }

    val sdfDate = SimpleDateFormat("MMM dd", Locale.getDefault())
    val sdfTime = SimpleDateFormat("hh:mm a", Locale.getDefault())

    val date = sdfDate.format(Date(file.lastModified()))
    val time = sdfTime.format(Date(file.lastModified()))

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val requestedBarCount = 120
    val staticAmpsState = remember(filePath) { mutableStateOf<FloatArray?>(null) }
    var isComputing by remember(filePath) { mutableStateOf(true) }

    LaunchedEffect(filePath) {
        app.syncStorage()
    }

    LaunchedEffect(filePath) {
        isComputing = true
        try {
            val local = AudioFileStore.ensureLocalFile(app, filePath) ?: return@LaunchedEffect
            staticAmpsState.value = PlaybackWaveform.read(local, requestedBarCount)
        } catch (e: CancellationException) {
            // The screen left composition or the effect key changed. This is
            // not a waveform failure and must not surface a snackbar.
            throw e
        } catch (e: Exception) {
            staticAmpsState.value = null
            launch {
                snackbarHostState.showSnackbar("Waveform compute failed: ${e.message}")
            }
        } finally {
            isComputing = false
        }
    }

    LaunchedEffect(filePath, recording?.durationMs) {
        val fromDb = recording?.durationMs ?: 0L
        if (fromDb > 0) {
            storedDuration = fromDb.toInt()
            return@LaunchedEffect
        }
        try {
            val durationFromFile = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(file.absolutePath)
                val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                retriever.release()
                durStr?.toIntOrNull()
            }
            if (durationFromFile != null) storedDuration = durationFromFile
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(playbackError) {
        if (playbackError != null) {
            snackbarHostState.showSnackbar(playbackError!!)
            playback.clearError()
        }
    }

    Scaffold(
        topBar = { TopAppBar(
            navigationIcon = {
                IconButton(
                    onClick = {onDone()}
                ) {
                    Symbol(R.drawable.arrow_back_24px, color = MaterialTheme.colorScheme.onSurface)
                }
            },
            title = {
                Text(
                    recording?.displayTitle?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension
                )
            },
            subtitle = { Text("$date at $time") },
            actions = {
                IconButton(
                    onClick = {
                        playback.stopIfCurrent(filePath)
                        navController.navigate("edit/${Uri.encode(filePath)}")
                    }
                ) {
                    Symbol(
                        R.drawable.edit_24px,
                        desc = "Edit recording",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                DropdownMenu(
                    navController,
                    onDelete = {
                        coroutineScope.launch {
                            try {
                                playback.stopIfCurrent(filePath)
                                val rec = recording ?: app.repository.getByPath(filePath)
                                if (rec != null) {
                                    app.repository.deletePermanently(rec.id)
                                    onDone()
                                } else {
                                    val ok = file.delete()
                                    if (ok) {
                                        onDone()
                                    } else {
                                        snackbarHostState.showSnackbar("Delete failed")
                                    }
                                }
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("Delete error: ${e.message}")
                            }
                        }
                    },
                    onShare = {
                        try {
                            val uri: Uri = try {
                                FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                            } catch (_: Exception) {
                                Uri.fromFile(file)
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "audio/*"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            val chooser = Intent.createChooser(shareIntent, "Share audio")
                            context.startActivity(chooser)
                        } catch (e: Exception) {

                        }
                    },
                    file = file,
                    recording = recording,
                    playbackSpeed = playbackState.speed,
                    onSpeedSelected = { speed ->
                        playback.setSpeed(speed)
                        coroutineScope.launch { app.prefs.setPlaybackSpeed(speed) }
                    },
                    onMetadataChanged = {
                        app.syncStorage()
                    },
                    onShowMessage = { message ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                    },
                    onCleanReplaced = {
                        // The cleaned copy became the primary file and the old
                        // path is gone; this screen's nav argument is stale.
                        onDone()
                    }
                )
            }
        )
         },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            var uiProgress by remember { mutableStateOf(0f) }
            var isUserSeeking by remember { mutableStateOf(false) }


                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                WaveformBars(
                    progress = if (!isUserSeeking && duration > 0) currentPos / duration.toFloat() else uiProgress,
                    onSeek = { frac ->
                        if (duration > 0) {
                            val target = (frac * duration).toInt().coerceIn(0, duration)
                            playback.seekTo(target.toLong())
                            lastPosition = target
                        }
                        uiProgress = frac.coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    barCount = requestedBarCount,
                    staticAmps = staticAmpsState.value,
                    barWidth = 8.dp,
                    barSpacing = 5.dp
                )

                if (isComputing) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.matchParentSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            LoadingIndicator()
                        }
                    }
                }
            }

            val interactionSource = remember { MutableInteractionSource() }
            Spacer(Modifier.height(24.dp))
            Column(
                Modifier.padding(end = 5.dp, start = 5.dp)
            ) {

                val fracFromPlayer = if (duration > 0) currentPos / duration.toFloat() else 0f
                LaunchedEffect(fracFromPlayer, isUserSeeking) {
                    if (!isUserSeeking) uiProgress = fracFromPlayer.coerceIn(0f, 1f)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    var sliderWidthPx by remember { mutableIntStateOf(0) }
                    val density = LocalDensity.current

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .onSizeChanged { sliderWidthPx = it.width },
                        contentAlignment = Alignment.Center
                    ) {
                        Slider(
                            value = uiProgress.coerceIn(0f, 1f),
                            onValueChange = { new ->
                                isUserSeeking = true
                                uiProgress = new.coerceIn(0f, 1f)
                            },
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(5.dp)
                                )
                            },
                            thumb = {
                                SliderDefaults.Thumb(
                                    interactionSource,
                                    modifier = Modifier.width(5.dp).height(18.dp)
                                )
                            },
                            onValueChangeFinished = {
                                isUserSeeking = false
                                if (duration > 0) {
                                    val target = (uiProgress * duration).toInt().coerceIn(0, duration)
                                    playback.seekTo(target.toLong())
                                    lastPosition = target
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .semantics { contentDescription = "Playback position" }
                        )

                        // Markers are drawn after the slider so they win taps in
                        // their own 40dp hit area; the rest of the track still
                        // behaves as a normal slider.
                        if (duration > 0 && sliderWidthPx > 0) {
                            bookmarks.forEach { bookmark ->
                                val fraction =
                                    (bookmark.timestampMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                                val markerX = with(density) { (fraction * sliderWidthPx).toDp() }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .offset(x = markerX - 20.dp)
                                        .size(width = 40.dp, height = 48.dp)
                                        .clickable {
                                            playback.seekTo(bookmark.timestampMs)
                                            lastPosition = bookmark.timestampMs.toInt()
                                            uiProgress = fraction
                                        }
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = buildString {
                                                append("Bookmark at ${formatMs(bookmark.timestampMs.toInt())}")
                                                bookmark.note?.let { append(", $it") }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 4.dp, height = 14.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.tertiary)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            val id = recording?.id
                            when {
                                id == null -> coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Recording isn't indexed yet — try again in a moment")
                                }
                                duration <= 0 -> coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Wait for the recording to load")
                                }
                                else -> coroutineScope.launch {
                                    val position = if (isCurrent) {
                                        playbackState.positionMs
                                    } else {
                                        lastPosition.toLong()
                                    }
                                    val saved = runCatching {
                                        app.repository.addBookmark(id, position)
                                    }.getOrNull()
                                    snackbarHostState.showSnackbar(
                                        if (saved != null) "Bookmark added at ${formatMs(position.toInt())}"
                                        else "Couldn't save bookmark"
                                    )
                                }
                            }
                        },
                        modifier = Modifier.size(48.dp),
                        enabled = recording != null && duration > 0
                    ) {
                        Symbol(
                            R.drawable.bookmark_24px,
                            desc = "Add bookmark at current position",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatMs(currentPos), color = MaterialTheme.colorScheme.onSurface)
                    Text(formatMs(duration), color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))

            ExpressiveTransportRow(
                isPlaying = isPlaying,
                onRewind = { playback.skip(-5_000L) },
                onPlayPause = {
                    if (isCurrent) {
                        playback.toggle()
                    } else {
                        playback.play(filePath, file.nameWithoutExtension)
                    }
                },
                onForward = { playback.skip(10_000L) }
            )

            Spacer(modifier = Modifier.height(24.dp))

        }
    }
}

private enum class TransportAction { REWIND, PLAY_PAUSE, FORWARD }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveTransportRow(
    isPlaying: Boolean,
    onRewind: () -> Unit,
    onPlayPause: () -> Unit,
    onForward: () -> Unit,
    expansionWeight: Float = 1.30f,
    compressionWeight: Float = 0.60f
) {
    var lastClicked by remember { mutableStateOf<TransportAction?>(null) }
    var tapId by remember { mutableIntStateOf(0) }
    val reducedMotion = LocalReducedMotion.current

    // Let the push effect settle, then release it so the row springs back.
    LaunchedEffect(tapId) {
        if (tapId > 0) {
            delay(450)
            lastClicked = null
        }
    }

    fun weightFor(action: TransportAction): Float = when (lastClicked) {
        null -> 1f
        action -> expansionWeight
        else -> compressionWeight
    }

    fun press(action: TransportAction, onAction: () -> Unit) {
        if (!reducedMotion) {
            lastClicked = action
            tapId++
        }
        onAction()
    }

    val rewindWeight by animateFloatAsState(
        targetValue = weightFor(TransportAction.REWIND),
        animationSpec = pressSpring(),
        label = "rewindWeight"
    )
    val playWeight by animateFloatAsState(
        targetValue = weightFor(TransportAction.PLAY_PAUSE),
        animationSpec = pressSpring(),
        label = "playWeight"
    )
    val forwardWeight by animateFloatAsState(
        targetValue = weightFor(TransportAction.FORWARD),
        animationSpec = pressSpring(),
        label = "forwardWeight"
    )

    val playCornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 22.dp else 50.dp,
        animationSpec = standardSpring(),
        label = "playCornerRadius"
    )

    // The play/pause button shifts between containers instead of swapping.
    val playContainerColor by animateColorAsState(
        targetValue = if (isPlaying) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = standardSpring(),
        label = "playContainerColor"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TransportButton(
            modifier = Modifier
                .weight(rewindWeight)
                .height(ButtonDefaults.LargeContainerHeight),
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            onClick = {
                press(TransportAction.REWIND, onRewind)
            }
        ) {
            Symbol(
                R.drawable.replay_5_24px,
                desc = "Rewind 5 seconds",
                size = 30.dp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        TransportButton(
            modifier = Modifier
                .weight(playWeight)
                .height(ButtonDefaults.LargeContainerHeight),
            shape = RoundedCornerShape(playCornerRadius),
            containerColor = playContainerColor,
            onClick = {
                press(TransportAction.PLAY_PAUSE, onPlayPause)
            }
        ) {
            if (isPlaying) {
                Symbol(
                    R.drawable.pause_24px,
                    desc = "Pause",
                    size = 32.dp,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            } else {
                Symbol(
                    R.drawable.play_arrow_24px,
                    desc = "Play",
                    size = 32.dp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        TransportButton(
            modifier = Modifier
                .weight(forwardWeight)
                .height(ButtonDefaults.LargeContainerHeight),
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            onClick = {
                press(TransportAction.FORWARD, onForward)
            }
        ) {
            Symbol(
                R.drawable.forward_10_24px,
                desc = "Forward 10 seconds",
                size = 30.dp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TransportButton(
    modifier: Modifier,
    shape: Shape,
    containerColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun formatMs(ms: Int): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms.toLong())
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms.toLong()) - TimeUnit.MINUTES.toSeconds(minutes)
    return String.format("%02d:%02d", minutes, seconds)
}

@Composable
private fun WaveformBars(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int,
    staticAmps: FloatArray?,
    barWidth: Dp,
    barSpacing: Dp
) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    val seek by rememberUpdatedState(onSeek)
    var viewportWidth by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    val maxPeak = remember(staticAmps) { staticAmps?.maxOrNull()?.takeIf { it > 0f } ?: 1f }

    val barWidthPx = with(density) { barWidth.toPx() }
    val spacingPx = with(density) { barSpacing.toPx() }
    val slotWidth = barWidthPx + spacingPx
    val trackWidth = slotWidth * barCount
    val startPadding = viewportWidth / 2f

    LaunchedEffect(progress, trackWidth, viewportWidth, dragging) {
        if (viewportWidth > 0 && !dragging) {
            scroll.scrollTo((progress.coerceIn(0f, 1f) * trackWidth).roundToInt())
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight(0.7f)
            .padding(vertical = 8.dp, horizontal = 6.dp)
            .onSizeChanged { viewportWidth = it.width }
            .pointerInput(trackWidth, viewportWidth) {
                detectTapGestures { tap ->
                    seek(((scroll.value + tap.x - startPadding) / trackWidth).coerceIn(0f, 1f))
                }
            }
            .pointerInput(trackWidth) {
                var dragPosition = 0f
                detectDragGestures(
                    onDragStart = {
                        dragging = true
                        dragPosition = scroll.value.toFloat()
                    },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onDrag = { change, amount ->
                        change.consume()
                        dragPosition = (dragPosition - amount.x).coerceIn(0f, trackWidth)
                        val position = dragPosition.roundToInt()
                        scope.launch { scroll.scrollTo(position) }
                        seek(dragPosition / trackWidth)
                    }
                )
            }
            .horizontalScroll(scroll, enabled = false)
    ) {
        Canvas(
            modifier = Modifier
                .width(with(density) { (trackWidth + viewportWidth).toDp() })
                .fillMaxHeight()
        ) {
            val playhead = scroll.value + startPadding
            for (index in 0 until barCount) {
                val peak = (staticAmps?.getOrNull(index) ?: 0f) / maxPeak
                val height = maxOf(1.dp.toPx(), size.height * peak * 0.92f)
                val center = startPadding + (index + 0.5f) * slotWidth
                drawRoundRect(
                    color = if (center <= playhead) colors.primary else colors.outlineVariant,
                    topLeft = Offset(center - barWidthPx / 2f, (size.height - height) / 2f),
                    size = Size(barWidthPx, height),
                    cornerRadius = CornerRadius(barWidthPx / 2f)
                )
            }

            val markerWidth = 3.dp.toPx()
            drawRoundRect(
                color = colors.secondary,
                topLeft = Offset(playhead - markerWidth / 2f, 0f),
                size = Size(markerWidth, size.height),
                cornerRadius = CornerRadius(markerWidth / 2f)
            )
        }
    }
}
