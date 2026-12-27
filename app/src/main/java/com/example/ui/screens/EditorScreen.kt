package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Cyclone
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ReelProject
import com.example.model.ShotSlot
import com.example.model.formatTimecode
import com.example.ui.components.StudioPill
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.StudioViolet

private enum class PreviewMode(val label: String) {
    GHOST("Ghost"),
    SPLIT("Split"),
    MINE("My Edit")
}

private enum class EditorWorkspaceMode(val label: String) {
    NODES("AI Nodes"),
    PRO_NLE("Pro NLE")
}

private data class StudioNode(
    val number: Int,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

private val STUDIO_NODES = listOf(
    StudioNode(1, "Subject", Icons.Outlined.CenterFocusStrong, StudioIndigo),
    StudioNode(2, "Motion", Icons.Outlined.DirectionsRun, StudioViolet),
    StudioNode(3, "Clip", Icons.Outlined.Landscape, StudioCyan),
    StudioNode(4, "Camera", Icons.Outlined.Videocam, StudioIndigo),
    StudioNode(5, "Grade", Icons.Outlined.Palette, StudioCyan),
    StudioNode(6, "FX Cut", Icons.Outlined.Cyclone, StudioMagenta),
    StudioNode(7, "Audio", Icons.Outlined.GraphicEq, StudioCyan)
)

@Composable
fun EditorScreen(
    project: ReelProject,
    selectedShotIndex: Int,
    playheadSec: Double,
    playing: Boolean,
    ghostOpacity: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    saveStatus: String,
    refThumbnails: Map<Int, Bitmap>,
    activeNode: Int,
    onSelectNode: (Int) -> Unit,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveNow: () -> Unit,
    onTogglePlayback: () -> Unit,
    onScrub: (Double) -> Unit,
    onSelectShot: (Int) -> Unit,
    onCycleTransition: (Int) -> Unit,
    onAddShotSlot: () -> Unit,
    onRemoveShotSlot: (Int) -> Unit,
    onGhostOpacityChanged: (Float) -> Unit,
    onAssignClip: (Int, String, String) -> Unit,
    onUpdateShot: (Int, (ShotSlot) -> ShotSlot) -> Unit,
    onUpdateGrade: (Double?, Double?, Double?, Double?, String?) -> Unit,
    onUpdateBpm: (Int) -> Unit,
    onOpenEffectsGallery: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var previewMode by remember { mutableStateOf(PreviewMode.GHOST) }
    var workspaceMode by remember { mutableStateOf(EditorWorkspaceMode.NODES) }
    var audioMuted by remember { mutableStateOf(false) }
    var fxOverlayVisible by remember { mutableStateOf(true) }
    var audioLevel by remember { mutableFloatStateOf(0.8f) }
    var fxLevel by remember { mutableFloatStateOf(0.6f) }
    var showInspector by remember { mutableStateOf(true) }
    var pendingSlotIndex by remember { mutableStateOf<Int?>(null) }

    val clipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val slotIdx = pendingSlotIndex
        if (uri != null && slotIdx != null) {
            val label = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull() ?: "Clip ${slotIdx + 1}"
            onAssignClip(slotIdx, uri.toString(), label)
        }
        pendingSlotIndex = null
    }

    val selectedShot = project.shots.getOrNull(selectedShotIndex) ?: project.shots.firstOrNull()
    val refBmp = selectedShot?.let { refThumbnails[it.index] }

    val colorMatrix = remember(
        project.brightness,
        project.contrast,
        project.saturation,
        project.temperature
    ) {
        buildGradeMatrix(
            brightness = project.brightness.toFloat(),
            contrast = project.contrast.toFloat(),
            saturation = project.saturation.toFloat(),
            temperature = project.temperature.toFloat()
        )
    }

    val launchClipPicker: (Int) -> Unit = { idx ->
        pendingSlotIndex = idx
        clipPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        )
    }

    val toggleWorkspaceMode: () -> Unit = {
        workspaceMode = if (workspaceMode == EditorWorkspaceMode.NODES) {
            EditorWorkspaceMode.PRO_NLE
        } else {
            EditorWorkspaceMode.NODES
        }
    }

    val jumpToPrevShot: () -> Unit = {
        val shots = project.shots
        val idx = shots.indexOfFirst { it.index == selectedShotIndex }.coerceAtLeast(0)
        val prev = shots.getOrNull((idx - 1).coerceAtLeast(0))
        if (prev != null) {
            onSelectShot(prev.index)
            onScrub(prev.startSec)
        }
    }

    val jumpToNextShot: () -> Unit = {
        val shots = project.shots
        val idx = shots.indexOfFirst { it.index == selectedShotIndex }.coerceAtLeast(0)
        val next = shots.getOrNull((idx + 1).coerceAtMost((shots.size - 1).coerceAtLeast(0)))
        if (next != null) {
            onSelectShot(next.index)
            onScrub(next.startSec)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(StudioIndigo.copy(alpha = 0.08f), StudioObsidian),
                    center = Offset(500f, 120f),
                    radius = 900f
                )
            )
    ) {
        val isWideStudio = maxWidth >= 660.dp
        val canConnectSideBySide = maxWidth >= 328.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Project Header with AI Nodes / Pro NLE Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = "Save state",
                            tint = if (saveStatus == "Synced") StudioCyan else StudioIndigo,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "$saveStatus • ${project.matchScore}% • ${project.resolution}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Segmented Workspace Switch (AI Nodes vs Pro NLE)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StudioSurface,
                    modifier = Modifier.border(1.dp, StudioBorder, RoundedCornerShape(999.dp))
                ) {
                    Row(modifier = Modifier.padding(2.dp)) {
                        EditorWorkspaceMode.entries.forEach { mode ->
                            val selected = workspaceMode == mode
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) Brush.horizontalGradient(listOf(StudioIndigo, StudioViolet))
                                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .clickable { workspaceMode = mode }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                    .testTag("mode_${mode.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (mode == EditorWorkspaceMode.NODES) "Nodes" else "NLE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = onSaveNow, modifier = Modifier.testTag("save_button")) {
                    Icon(Icons.Filled.Save, contentDescription = "Save", tint = StudioCyan, modifier = Modifier.size(18.dp))
                }
            }

            if (workspaceMode == EditorWorkspaceMode.NODES) {
                // ===== SCREENSHOT 1: PIXMAX AI STUDIO MODE =====
                if (isWideStudio) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeftAiSlotCard(
                            shot = selectedShot,
                            matchScore = project.matchScore.toInt(),
                            onPickClip = { selectedShot?.let { launchClipPicker(it.index) } },
                            modifier = Modifier
                                .width(190.dp)
                                .fillMaxHeight()
                        )
                        StudioMonitorFrame(
                            previewMode = previewMode,
                            shot = selectedShot,
                            refBitmap = refBmp,
                            ghostOpacity = ghostOpacity,
                            playing = playing,
                            playheadSec = playheadSec,
                            durationSec = project.durationSec,
                            colorMatrix = colorMatrix,
                            muted = audioMuted,
                            showOverlayText = fxOverlayVisible,
                            onTogglePlayback = onTogglePlayback,
                            onToggleMute = { audioMuted = !audioMuted },
                            onCycleMode = {
                                previewMode = PreviewMode.entries[(previewMode.ordinal + 1) % PreviewMode.entries.size]
                            },
                            onToggleNle = toggleWorkspaceMode,
                            onScrub = onScrub,
                            modifier = Modifier.weight(1f)
                        )
                        ConnectedNodesHeroCluster(
                            activeNode = activeNode,
                            compact = false,
                            onSelectNode = {
                                onSelectNode(it)
                                showInspector = true
                            },
                            modifier = Modifier.width(172.dp)
                        )
                    }
                } else {
                    if (canConnectSideBySide) {
                        // Faithful side-by-side Monitor + Connected 7-Node Graph even on portrait phones!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StudioMonitorFrame(
                                previewMode = previewMode,
                                shot = selectedShot,
                                refBitmap = refBmp,
                                ghostOpacity = ghostOpacity,
                                playing = playing,
                                playheadSec = playheadSec,
                                durationSec = project.durationSec,
                                colorMatrix = colorMatrix,
                                muted = audioMuted,
                                showOverlayText = fxOverlayVisible,
                                onTogglePlayback = onTogglePlayback,
                                onToggleMute = { audioMuted = !audioMuted },
                                onCycleMode = {
                                    previewMode = PreviewMode.entries[(previewMode.ordinal + 1) % PreviewMode.entries.size]
                                },
                                onToggleNle = toggleWorkspaceMode,
                                onScrub = onScrub,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                            ConnectedNodesHeroCluster(
                                activeNode = activeNode,
                                compact = true,
                                onSelectNode = {
                                    onSelectNode(it)
                                    showInspector = true
                                },
                                modifier = Modifier.width(126.dp)
                            )
                        }
                    } else {
                        StudioMonitorFrame(
                            previewMode = previewMode,
                            shot = selectedShot,
                            refBitmap = refBmp,
                            ghostOpacity = ghostOpacity,
                            playing = playing,
                            playheadSec = playheadSec,
                            durationSec = project.durationSec,
                            colorMatrix = colorMatrix,
                            muted = audioMuted,
                            showOverlayText = fxOverlayVisible,
                            onTogglePlayback = onTogglePlayback,
                            onToggleMute = { audioMuted = !audioMuted },
                            onCycleMode = {
                                previewMode = PreviewMode.entries[(previewMode.ordinal + 1) % PreviewMode.entries.size]
                            },
                            onToggleNle = toggleWorkspaceMode,
                            onScrub = onScrub
                        )
                        ConnectedNodesHeroCluster(
                            activeNode = activeNode,
                            compact = true,
                            onSelectNode = {
                                onSelectNode(it)
                                showInspector = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Compact Pixmax Left AI Prompt / Shoot Hint Card directly below monitor hero
                    LeftAiSlotCard(
                        shot = selectedShot,
                        matchScore = project.matchScore.toInt(),
                        onPickClip = { selectedShot?.let { launchClipPicker(it.index) } },
                        horizontalLayout = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                // ===== SCREENSHOT 3: LUMAFUSION PRO NLE MODE =====
                if (isWideStudio) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactMediaBinPanel(
                            project = project,
                            selectedShotIndex = selectedShotIndex,
                            refThumbnails = refThumbnails,
                            onSelectShot = onSelectShot,
                            onPickClipForShot = launchClipPicker,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StudioMonitorFrame(
                                previewMode = previewMode,
                                shot = selectedShot,
                                refBitmap = refBmp,
                                ghostOpacity = ghostOpacity,
                                playing = playing,
                                playheadSec = playheadSec,
                                durationSec = project.durationSec,
                                colorMatrix = colorMatrix,
                                muted = audioMuted,
                                showOverlayText = fxOverlayVisible,
                                onTogglePlayback = onTogglePlayback,
                                onToggleMute = { audioMuted = !audioMuted },
                                onCycleMode = {
                                    previewMode = PreviewMode.entries[(previewMode.ordinal + 1) % PreviewMode.entries.size]
                                },
                                onToggleNle = toggleWorkspaceMode,
                                onScrub = onScrub,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                            LumaTransportStrip(
                                playing = playing,
                                canUndo = canUndo,
                                canRedo = canRedo,
                                playheadSec = playheadSec,
                                durationSec = project.durationSec,
                                shots = project.shots,
                                onPrev = jumpToPrevShot,
                                onTogglePlay = onTogglePlayback,
                                onNext = jumpToNextShot,
                                onUndo = onUndo,
                                onRedo = onRedo
                            )
                        }
                    }
                } else {
                    StudioMonitorFrame(
                        previewMode = previewMode,
                        shot = selectedShot,
                        refBitmap = refBmp,
                        ghostOpacity = ghostOpacity,
                        playing = playing,
                        playheadSec = playheadSec,
                        durationSec = project.durationSec,
                        colorMatrix = colorMatrix,
                        muted = audioMuted,
                        showOverlayText = fxOverlayVisible,
                        onTogglePlayback = onTogglePlayback,
                        onToggleMute = { audioMuted = !audioMuted },
                        onCycleMode = {
                            previewMode = PreviewMode.entries[(previewMode.ordinal + 1) % PreviewMode.entries.size]
                        },
                        onToggleNle = toggleWorkspaceMode,
                        onScrub = onScrub
                    )
                    LumaTransportStrip(
                        playing = playing,
                        canUndo = canUndo,
                        canRedo = canRedo,
                        playheadSec = playheadSec,
                        durationSec = project.durationSec,
                        shots = project.shots,
                        onPrev = jumpToPrevShot,
                        onTogglePlay = onTogglePlayback,
                        onNext = jumpToNextShot,
                        onUndo = onUndo,
                        onRedo = onRedo
                    )
                    CompactMediaBinPanel(
                        project = project,
                        selectedShotIndex = selectedShotIndex,
                        refThumbnails = refThumbnails,
                        onSelectShot = onSelectShot,
                        onPickClipForShot = launchClipPicker,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                    )
                }
            }

            // Full-Width Multi-Track Filmstrip Timeline (Screenshots 1 & 3!)
            StudioFilmstripTimeline(
                project = project,
                selectedShotIndex = selectedShotIndex,
                playheadSec = playheadSec,
                playing = playing,
                refThumbnails = refThumbnails,
                mixerMode = workspaceMode == EditorWorkspaceMode.PRO_NLE,
                ghostOpacity = ghostOpacity,
                fxOverlayVisible = fxOverlayVisible,
                audioMuted = audioMuted,
                audioLevel = audioLevel,
                fxLevel = fxLevel,
                canUndo = canUndo,
                canRedo = canRedo,
                onTogglePlayback = onTogglePlayback,
                onSelectShot = onSelectShot,
                onCycleTransition = onCycleTransition,
                onAddShotSlot = onAddShotSlot,
                onSwapSelectedClip = { selectedShot?.let { launchClipPicker(it.index) } },
                onRemoveSelectedShot = {
                    if (selectedShot != null && project.shots.size > 1) {
                        onRemoveShotSlot(selectedShot.index)
                    }
                },
                onUndo = onUndo,
                onRedo = onRedo,
                onScrub = onScrub,
                onGhostOpacityChanged = onGhostOpacityChanged,
                onFxLevelChanged = { fxLevel = it },
                onAudioLevelChanged = { audioLevel = it },
                onToggleFxVisible = { fxOverlayVisible = !fxOverlayVisible },
                onToggleMute = { audioMuted = !audioMuted },
                onOpenAudioNode = {
                    onSelectNode(7)
                    showInspector = true
                }
            )

            // Active Node Inspector Panel
            if (showInspector) {
                NodeInspectorCard(
                    activeNode = activeNode,
                    project = project,
                    selectedShot = selectedShot,
                    onPickClipForShot = launchClipPicker,
                    onUpdateShot = onUpdateShot,
                    onRemoveShot = onRemoveShotSlot,
                    onUpdateGrade = onUpdateGrade,
                    onUpdateBpm = onUpdateBpm,
                    onOpenEffectsGallery = onOpenEffectsGallery,
                    onNotify = onNotify
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

/**
 * Screenshot 1 staggered 7-node glowing circular cluster WITH real Canvas right-angled connector traces!
 * Row 1: (1) (2)
 * Row 2: (3) (4)
 * Row 3: (5) (6)
 * Row 4:   (7)
 */
@Composable
private fun ConnectedNodesHeroCluster(
    activeNode: Int,
    compact: Boolean,
    onSelectNode: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = StudioIndigo.copy(alpha = 0.72f)
    val glowColor = StudioIndigo.copy(alpha = 0.25f)
    val spineWidth = if (compact) 16.dp else 24.dp
    val nodeSize = if (compact) 40.dp else 48.dp
    val ringSize = if (compact) 48.dp else 58.dp
    val rowSpacing = if (compact) 4.dp else 8.dp
    val colSpacing = if (compact) 4.dp else 10.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Real Canvas Connector Lines emerging from Monitor right edge to Nodes (1), (3), (5), (7)
        Canvas(
            modifier = Modifier
                .width(spineWidth)
                .height((ringSize * 4) + (rowSpacing * 3))
        ) {
            val midX = size.width * 0.45f
            val r1Y = size.height * 0.125f
            val r2Y = size.height * 0.375f
            val r3Y = size.height * 0.625f
            val r4Y = size.height * 0.875f
            val branchYs = listOf(r1Y, r2Y, r3Y, r4Y)

            // Main vertical glow spine
            drawLine(
                color = glowColor,
                start = Offset(midX, r1Y),
                end = Offset(midX, r4Y),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = lineColor,
                start = Offset(midX, r1Y),
                end = Offset(midX, r4Y),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Horizontal feed stub from monitor center
            val centerY = size.height * 0.42f
            drawLine(
                color = StudioCyan.copy(alpha = 0.8f),
                start = Offset(0f, centerY),
                end = Offset(midX, centerY),
                strokeWidth = 1.5.dp.toPx()
            )
            drawCircle(
                color = StudioCyan,
                radius = 2.6.dp.toPx(),
                center = Offset(2f, centerY)
            )

            // Branches to rows 1, 2, 3, and centered node 7
            branchYs.forEachIndexed { idx, y ->
                val endX = if (idx == 3) size.width else size.width
                drawLine(
                    color = glowColor,
                    start = Offset(midX, y),
                    end = Offset(endX, y),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = if (activeNode == idx * 2 + 1 || (idx == 3 && activeNode == 7)) StudioCyan else lineColor,
                    start = Offset(midX, y),
                    end = Offset(endX, y),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = StudioIndigo,
                    radius = 2.2.dp.toPx(),
                    center = Offset(midX, y)
                )
            }
        }

        // Exact Screenshot 1 Staggered Node Grid: (1)(2), (3)(4), (5)(6), (7)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(rowSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(colSpacing)) {
                GlowingNodeButton(STUDIO_NODES[0], activeNode == 1, nodeSize, ringSize, compact) { onSelectNode(1) }
                GlowingNodeButton(STUDIO_NODES[1], activeNode == 2, nodeSize, ringSize, compact) { onSelectNode(2) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(colSpacing)) {
                GlowingNodeButton(STUDIO_NODES[2], activeNode == 3, nodeSize, ringSize, compact) { onSelectNode(3) }
                GlowingNodeButton(STUDIO_NODES[3], activeNode == 4, nodeSize, ringSize, compact) { onSelectNode(4) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(colSpacing)) {
                GlowingNodeButton(STUDIO_NODES[4], activeNode == 5, nodeSize, ringSize, compact) { onSelectNode(5) }
                GlowingNodeButton(STUDIO_NODES[5], activeNode == 6, nodeSize, ringSize, compact) { onSelectNode(6) }
            }
            GlowingNodeButton(STUDIO_NODES[6], activeNode == 7, nodeSize, ringSize, compact) { onSelectNode(7) }
        }
    }
}

@Composable
private fun GlowingNodeButton(
    node: StudioNode,
    selected: Boolean,
    innerSize: androidx.compose.ui.unit.Dp,
    outerSize: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(outerSize)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("studio_node_${node.number}"),
        contentAlignment = Alignment.Center
    ) {
        // Concentric outer halo ring matching Screenshot 1
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        if (selected) node.accent.copy(alpha = 0.48f) else StudioIndigo.copy(alpha = 0.16f),
                        Color.Transparent
                    )
                )
            )
            drawCircle(
                color = if (selected) node.accent.copy(alpha = 0.55f) else StudioBorder.copy(alpha = 0.45f),
                radius = (size.minDimension / 2f) - 1.dp.toPx(),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
                .background(
                    if (selected) {
                        Brush.radialGradient(listOf(node.accent.copy(alpha = 0.42f), StudioSurface))
                    } else {
                        Brush.radialGradient(listOf(StudioSurfaceHighest, StudioSurface))
                    }
                )
                .border(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) node.accent else StudioIndigo.copy(alpha = 0.55f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = node.icon,
                contentDescription = "${node.number}. ${node.label}",
                tint = if (selected) Color.White else StudioCyan.copy(alpha = 0.9f),
                modifier = Modifier.size(if (compact) 18.dp else 21.dp)
            )
        }
        // Top-left numbered badge (1–7) matching Screenshot 1!
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 1.dp, y = 1.dp)
                .size(if (compact) 15.dp else 17.dp)
                .clip(CircleShape)
                .background(if (selected) node.accent else StudioSurfaceHighest)
                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${node.number}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 8.sp else 9.sp,
                    lineHeight = 9.sp
                ),
                color = if (selected) StudioObsidian else Color.White
            )
        }
    }
}

/**
 * Screenshot 1 Left AI Prompt / Slot Action Card
 */
@Composable
private fun LeftAiSlotCard(
    shot: ShotSlot?,
    matchScore: Int,
    onPickClip: () -> Unit,
    horizontalLayout: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(StudioIndigo.copy(alpha = 0.65f), StudioBorder, StudioViolet.copy(alpha = 0.4f))
                ),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface
    ) {
        if (horizontalLayout) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = StudioIndigo, modifier = Modifier.size(16.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(StudioSurfaceHighest)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((matchScore / 100f).coerceIn(0.18f, 1f))
                                .background(Brush.horizontalGradient(listOf(StudioIndigo, StudioCyan)))
                        )
                    }
                    Text(
                        text = "S${(shot?.index ?: 0) + 1} • ${shot?.shotType ?: "Shot"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = StudioCyan
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioObsidian.copy(alpha = 0.72f))
                            .border(1.dp, StudioBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = shot?.howToShoot ?: "Select a shot slot to see Gemini shooting instructions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioSurfaceHighest)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onPickClip),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "Pick media", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(StudioIndigo, StudioViolet)))
                            .clickable(onClick = onPickClip)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Assign clip", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = StudioIndigo, modifier = Modifier.size(18.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(StudioSurfaceHighest)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((matchScore / 100f).coerceIn(0.18f, 1f))
                                    .background(Brush.horizontalGradient(listOf(StudioIndigo, StudioCyan)))
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioObsidian.copy(alpha = 0.72f))
                            .border(1.dp, StudioBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = shot?.howToShoot ?: "Select a shot slot to see Gemini shooting instructions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioSurfaceHighest)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onPickClip),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = "Pick media", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.horizontalGradient(listOf(StudioIndigo, StudioViolet)))
                            .clickable(onClick = onPickClip),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Assign clip", tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screenshot 3 LumaFusion Dense Media Bin Grid
 */
@Composable
private fun CompactMediaBinPanel(
    project: ReelProject,
    selectedShotIndex: Int,
    refThumbnails: Map<Int, Bitmap>,
    onSelectShot: (Int) -> Unit,
    onPickClipForShot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val fallbackPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_ref_frame_city) else null
    Surface(
        modifier = modifier
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A0D18)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Media Bin • ${project.shots.size} Clips",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "${project.resolution} ${project.aspectRatio}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = StudioCyan
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 96.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(project.shots, key = { it.index }) { shot ->
                    val selected = shot.index == selectedShotIndex
                    val filled = shot.assignedClipUri.isNotBlank()
                    val refBmp = refThumbnails[shot.index]
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioSurfaceElevated)
                            .border(
                                width = if (selected) 1.5.dp else 0.8.dp,
                                color = if (selected) StudioCyan else StudioBorder.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                if (selected) onPickClipForShot(shot.index) else onSelectShot(shot.index)
                            }
                            .padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = shot.assignedLabel.ifBlank { "SHOT_${shot.index + 1}.MOV" },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                        ) {
                            when {
                                filled -> AsyncImage(
                                    model = shot.assignedClipUri,
                                    contentDescription = "Clip ${shot.index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                refBmp != null -> Image(
                                    bitmap = refBmp.asImageBitmap(),
                                    contentDescription = "Ref ${shot.index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                else -> AsyncImage(
                                    model = R.drawable.img_ref_frame_city,
                                    contentDescription = "Ref placeholder",
                                    placeholder = fallbackPainter,
                                    error = fallbackPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (filled) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(StudioGreen),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = "Assigned", tint = StudioObsidian, modifier = Modifier.size(10.dp))
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(StudioAmber),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("!", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = StudioObsidian)
                                }
                            }
                        }
                        Text(
                            text = "${"%.2f".format(shot.durationSec)}s ${project.fps}fps",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = StudioCyan,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Screenshot 3 LumaFusion Transport & Mini Overview Track Strip
 */
@Composable
private fun LumaTransportStrip(
    playing: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    playheadSec: Double,
    durationSec: Double,
    shots: List<ShotSlot>,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    val total = durationSec.coerceAtLeast(1.0)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Mini color-coded overview bar (Screenshot 3 right-panel bar!)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        ) {
            val palette = listOf(StudioViolet, StudioCyan, StudioAmber, StudioGreen, StudioIndigo)
            shots.forEachIndexed { idx, shot ->
                val sx = (shot.startSec / total).toFloat().coerceIn(0f, 1f) * size.width
                val ex = (shot.endSec / total).toFloat().coerceIn(0f, 1f) * size.width
                drawRoundRect(
                    color = palette[idx % palette.size].copy(alpha = 0.85f),
                    topLeft = Offset(sx, 0f),
                    size = Size((ex - sx - 2f).coerceAtLeast(2f), size.height),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
            val px = (playheadSec / total).toFloat().coerceIn(0f, 1f) * size.width
            drawLine(Color.White, Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx())
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTimecode(playheadSec),
                style = MaterialTheme.typography.labelSmall,
                color = StudioCyan
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrev) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous shot", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = StudioCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next shot", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Row {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) Color.White else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) Color.White else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioMonitorFrame(
    previewMode: PreviewMode,
    shot: ShotSlot?,
    refBitmap: Bitmap?,
    ghostOpacity: Float,
    playing: Boolean,
    playheadSec: Double,
    durationSec: Double,
    colorMatrix: ColorMatrix,
    muted: Boolean,
    showOverlayText: Boolean,
    onTogglePlayback: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleMode: () -> Unit,
    onToggleNle: () -> Unit,
    onScrub: (Double) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fallbackRefPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_ref_frame_city) else null
    val filter = ColorFilter.colorMatrix(colorMatrix)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.height(216.dp) else Modifier.aspectRatio(16f / 10.2f))
            .clip(RoundedCornerShape(16.dp))
            .background(StudioObsidian)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(StudioIndigo.copy(alpha = 0.9f), StudioBorder, StudioCyan.copy(alpha = 0.72f))
                ),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        when (previewMode) {
            PreviewMode.GHOST -> {
                if (shot != null && shot.assignedClipUri.isNotBlank()) {
                    AsyncImage(
                        model = shot.assignedClipUri,
                        contentDescription = "Your assigned shot media",
                        contentScale = ContentScale.Crop,
                        colorFilter = filter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ReferenceFrameContent(refBitmap, fallbackRefPainter, filter, Modifier.fillMaxSize())
                }
                if (shot != null && shot.assignedClipUri.isNotBlank()) {
                    ReferenceFrameContent(
                        refBitmap = refBitmap,
                        fallbackPainter = fallbackRefPainter,
                        colorFilter = filter,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(ghostOpacity)
                    )
                }
            }

            PreviewMode.SPLIT -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        ReferenceFrameContent(refBitmap, fallbackRefPainter, filter, Modifier.fillMaxSize())
                        StudioPill("REF", StudioCoral, Modifier.align(Alignment.TopStart).padding(6.dp))
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (shot != null && shot.assignedClipUri.isNotBlank()) {
                            AsyncImage(
                                model = shot.assignedClipUri,
                                contentDescription = "Your clip",
                                contentScale = ContentScale.Crop,
                                colorFilter = filter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(StudioSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Drop clip", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StudioPill("MINE", StudioCyan, Modifier.align(Alignment.TopEnd).padding(6.dp))
                    }
                }
            }

            PreviewMode.MINE -> {
                if (shot != null && shot.assignedClipUri.isNotBlank()) {
                    AsyncImage(
                        model = shot.assignedClipUri,
                        contentDescription = "Your clip",
                        contentScale = ContentScale.Crop,
                        colorFilter = filter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(StudioSurface), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Slot ${(shot?.index ?: 0) + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (showOverlayText && !shot?.overlayText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 14.dp)
            ) {
                Text(
                    text = shot!!.overlayText,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (shot != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudioPill("S${shot.index + 1}", StudioCyan)
                if (!compact) {
                    StudioPill(shot.cameraMotion, StudioIndigo)
                }
            }
        }

        // Embedded Bottom Transport Bar (exact Screenshot 1 styling!)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, StudioObsidian.copy(alpha = 0.94f)))
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(onClick = onTogglePlayback, modifier = Modifier.testTag("play_pause_button")) {
                Icon(
                    imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Slider(
                value = playheadSec.toFloat().coerceIn(0f, durationSec.coerceAtLeast(1.0).toFloat()),
                onValueChange = { onScrub(it.toDouble()) },
                valueRange = 0f..durationSec.coerceAtLeast(1.0).toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = StudioIndigo,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(20.dp)
            )
            if (!compact) {
                IconButton(onClick = onCycleMode, modifier = Modifier.testTag("cycle_preview_mode")) {
                    Icon(
                        imageVector = if (previewMode == PreviewMode.SPLIT) Icons.Filled.Compare else Icons.Outlined.CropFree,
                        contentDescription = "Cycle preview mode (${previewMode.label})",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onToggleMute, modifier = Modifier.testTag("monitor_mute_button")) {
                    Icon(
                        imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (muted) "Unmute preview" else "Mute preview",
                        tint = if (muted) StudioCoral else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onToggleNle, modifier = Modifier.testTag("monitor_expand_nle_button")) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = "Toggle Pro NLE workspace",
                        tint = StudioCyan,
                        modifier = Modifier.size(17.dp)
                    )
                }
            } else {
                IconButton(onClick = onCycleMode, modifier = Modifier.testTag("cycle_preview_mode")) {
                    Icon(
                        imageVector = if (previewMode == PreviewMode.SPLIT) Icons.Filled.Compare else Icons.Filled.Layers,
                        contentDescription = "Cycle preview mode (${previewMode.label})",
                        tint = StudioCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferenceFrameContent(
    refBitmap: Bitmap?,
    fallbackPainter: androidx.compose.ui.graphics.painter.Painter?,
    colorFilter: ColorFilter,
    modifier: Modifier = Modifier
) {
    if (refBitmap != null) {
        Image(
            bitmap = refBitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.content_desc_reference_frame),
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = R.drawable.img_ref_frame_city,
            contentDescription = stringResource(R.string.content_desc_reference_frame),
            placeholder = fallbackPainter,
            error = fallbackPainter,
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = modifier
        )
    }
}

private fun buildGradeMatrix(
    brightness: Float,
    contrast: Float,
    saturation: Float,
    temperature: Float
): ColorMatrix {
    val sat = ColorMatrix().apply { setToSaturation(saturation.coerceIn(0f, 2f)) }
    val c = contrast.coerceIn(0.5f, 2f)
    val b = brightness * 255f
    val rShift = temperature * 30f
    val bShift = -temperature * 30f
    val translate = (-0.5f * c + 0.5f) * 255f + b
    val adjust = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate + rShift,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate + bShift,
            0f, 0f, 0f, 1f, 0f
        )
    )
    sat.timesAssign(adjust)
    return sat
}
