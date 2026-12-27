package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ReelProject
import com.example.model.ShotSlot
import com.example.model.formatTimecode
import com.example.ui.components.ColorPaletteStrip
import com.example.ui.components.StudioPill
import com.example.ui.components.WaveformBarStrip
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.StudioViolet
import kotlin.math.roundToInt

/**
 * Filmstrip Multi-Track Timeline faithfully combining Screenshot 1 (Pixmax) & Screenshot 3 (LumaFusion):
 * - Left icon rail OR expandable per-track mixer sliders (+0 / -10 / mute / visibility)
 * - Timecode ruler ticks with numeric labels (00.00, 02.00, 04.00...)
 * - Thumbnail shot blocks separated by tappable bowtie (><) transition buttons
 * - TRUE dashed-border '+' Add Shot Slot card drawn on Canvas
 * - Purple FX/text overlay lane with glowing magenta diamond beat keyframe markers
 * - Color-coded Pro NLE clip bars & green/cyan mirrored audio waveform lane
 * - Glowing vertical indigo playhead with rounded cap & bottom dot piercing all tracks
 * - Slim bottom NLE action toolbar
 */
@Composable
fun StudioFilmstripTimeline(
    project: ReelProject,
    selectedShotIndex: Int,
    playheadSec: Double,
    playing: Boolean,
    refThumbnails: Map<Int, Bitmap>,
    mixerMode: Boolean,
    ghostOpacity: Float,
    fxOverlayVisible: Boolean,
    audioMuted: Boolean,
    audioLevel: Float,
    fxLevel: Float,
    canUndo: Boolean,
    canRedo: Boolean,
    onTogglePlayback: () -> Unit,
    onSelectShot: (Int) -> Unit,
    onCycleTransition: (Int) -> Unit,
    onAddShotSlot: () -> Unit,
    onSwapSelectedClip: () -> Unit,
    onRemoveSelectedShot: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onScrub: (Double) -> Unit,
    onGhostOpacityChanged: (Float) -> Unit,
    onFxLevelChanged: (Float) -> Unit,
    onAudioLevelChanged: (Float) -> Unit,
    onToggleFxVisible: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenAudioNode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalDuration = project.durationSec.coerceAtLeast(1.0)
    val thumbWidth = 92.dp
    val bowtieWidth = 24.dp
    val scrollState = rememberScrollState()
    val fallbackPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_ref_frame_city) else null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A0E1D)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                if (mixerMode) {
                    // Screenshot 3: LumaFusion Left Per-Track Volume/Opacity Mixer Column!
                    Column(
                        modifier = Modifier
                            .width(106.dp)
                            .padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MIXER",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = StudioAmber
                            )
                            Text(
                                text = formatTimecode(playheadSec),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = StudioCyan
                            )
                        }
                        MixerTrackRow(
                            label = "GHOST",
                            level = ghostOpacity,
                            dbText = "${(ghostOpacity * 100).roundToInt()}%",
                            active = true,
                            accent = StudioCoral,
                            icon = Icons.Outlined.Movie,
                            onIconClick = { onGhostOpacityChanged(if (ghostOpacity > 0.1f) 0f else 0.55f) },
                            onValueChange = onGhostOpacityChanged
                        )
                        MixerTrackRow(
                            label = "TEXT",
                            level = fxLevel,
                            dbText = if (fxOverlayVisible) "+0" else "OFF",
                            active = fxOverlayVisible,
                            accent = StudioMagenta,
                            icon = if (fxOverlayVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            onIconClick = onToggleFxVisible,
                            onValueChange = onFxLevelChanged
                        )
                        MixerTrackRow(
                            label = "AUDIO",
                            level = if (audioMuted) 0f else audioLevel,
                            dbText = if (audioMuted) "M" else "${((audioLevel - 0.8f) * 24).roundToInt()}",
                            active = !audioMuted,
                            accent = StudioGreen,
                            icon = if (audioMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            onIconClick = onToggleMute,
                            onValueChange = onAudioLevelChanged
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(140.dp)
                            .background(StudioBorder.copy(alpha = 0.65f))
                    )
                } else {
                    // Screenshot 1: Slim Left Track Header Rail (Play, Film, Diamond FX, Music)
                    Column(
                        modifier = Modifier
                            .width(40.dp)
                            .padding(start = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(StudioIndigo, StudioViolet)))
                                .clickable(onClick = onTogglePlayback)
                                .testTag("timeline_play_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Movie,
                            contentDescription = "Video track",
                            tint = StudioCyan,
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 10.dp)
                                .size(17.dp)
                        )
                        Icon(
                            imageVector = Icons.Outlined.Diamond,
                            contentDescription = "FX & beat track",
                            tint = StudioMagenta,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(onClick = onToggleFxVisible)
                        )
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = "Audio track",
                            tint = StudioCyan,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(16.dp)
                                .clickable(onClick = onOpenAudioNode)
                        )
                    }
                }

                // Right Scrollable Multi-Track Canvas
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val contentWidth = ((thumbWidth * project.shots.size) +
                        (bowtieWidth * project.shots.size) + 82.dp).coerceAtLeast(310.dp)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState)
                    ) {
                        Column(
                            modifier = Modifier.width(contentWidth),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Timecode Ruler Ticks + Labels (Screenshots 1 & 3!)
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val steps = 4
                                    for (s in 0..steps) {
                                        Text(
                                            text = formatTimecode((totalDuration * s) / steps),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (s == 0) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                ) {
                                    val ticks = 36
                                    val step = size.width / ticks
                                    for (i in 0..ticks) {
                                        val major = i % 6 == 0
                                        drawLine(
                                            color = if (major) StudioIndigo.copy(alpha = 0.85f) else StudioBorder,
                                            start = Offset(i * step, if (major) 0f else 3f),
                                            end = Offset(i * step, size.height),
                                            strokeWidth = if (major) 1.8f else 1f
                                        )
                                    }
                                }
                            }

                            // Filmstrip Shot Thumbnails + Bowtie Transition Icons (><) + Dashed '+' Slot
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(54.dp)
                            ) {
                                project.shots.forEachIndexed { idx, shot ->
                                    val isSelected = shot.index == selectedShotIndex
                                    val filled = shot.assignedClipUri.isNotBlank()
                                    val refBmp = refThumbnails[shot.index]
                                    val trackTint = listOf(StudioViolet, StudioCyan, StudioAmber, StudioIndigo)[idx % 4]

                                    Box(
                                        modifier = Modifier
                                            .width(thumbWidth)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = when {
                                                    isSelected -> Color.White
                                                    mixerMode -> trackTint
                                                    filled -> StudioCyan
                                                    else -> StudioBorder
                                                },
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable { onSelectShot(shot.index) }
                                            .testTag("filmstrip_shot_${shot.index}")
                                    ) {
                                        when {
                                            filled -> AsyncImage(
                                                model = shot.assignedClipUri,
                                                contentDescription = "Shot ${idx + 1} clip",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            refBmp != null -> Image(
                                                bitmap = refBmp.asImageBitmap(),
                                                contentDescription = "Shot ${idx + 1} ref",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            else -> AsyncImage(
                                                model = R.drawable.img_ref_frame_city,
                                                contentDescription = "Shot ${idx + 1} placeholder",
                                                placeholder = fallbackPainter,
                                                error = fallbackPainter,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            if (mixerMode) trackTint.copy(alpha = 0.28f) else Color.Transparent,
                                                            Color.Black.copy(alpha = 0.8f)
                                                        )
                                                    )
                                                )
                                        )
                                        if (mixerMode) {
                                            // LumaFusion speed pill left side
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(3.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(trackTint.copy(alpha = 0.9f))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "${"%.1f".format(shot.speedFactor)}x",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                    color = StudioObsidian
                                                )
                                            }
                                        }
                                        if (filled) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .size(13.dp)
                                                    .clip(CircleShape)
                                                    .background(StudioGreen),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Matched",
                                                    tint = StudioObsidian,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "S${idx + 1} • ${"%.1f".format(shot.durationSec)}s",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(horizontal = 5.dp, vertical = 3.dp)
                                        )
                                    }

                                    // Bowtie Transition Connector (><)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .width(bowtieWidth)
                                            .height(48.dp)
                                            .clickable { onCycleTransition(shot.index) }
                                            .testTag("transition_bowtie_${shot.index}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(StudioSurfaceHighest)
                                                .border(1.dp, StudioIndigo.copy(alpha = 0.6f), RoundedCornerShape(5.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BowtieIcon(
                                                tint = if (shot.transition.equals("Hard Cut", true)) Color.White else StudioMagenta
                                            )
                                        }
                                    }
                                }

                                // TRUE Dashed '+' Add Shot Slot Card (exact Screenshot 1!)
                                Box(
                                    modifier = Modifier
                                        .width(68.dp)
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(StudioSurfaceHighest.copy(alpha = 0.35f))
                                        .clickable(onClick = onAddShotSlot)
                                        .testTag("add_shot_slot_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawRoundRect(
                                            color = StudioIndigo.copy(alpha = 0.72f),
                                            style = Stroke(
                                                width = 1.4.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                            ),
                                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add shot slot",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Violet Keyframe / Beat Lane with Glowing Diamond Markers (Screenshot 1!)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                StudioViolet.copy(alpha = 0.25f),
                                                StudioIndigo.copy(alpha = 0.3f),
                                                StudioViolet.copy(alpha = 0.2f)
                                            )
                                        )
                                    )
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val beats = project.beatMarkersSec.take(24)
                                    beats.forEachIndexed { idx, beat ->
                                        if (idx % 2 == 0) {
                                            val frac = (beat / totalDuration).toFloat().coerceIn(0.02f, 0.98f)
                                            val cx = size.width * frac
                                            val cy = size.height / 2f
                                            val r = 4.dp.toPx()
                                            val path = Path().apply {
                                                moveTo(cx, cy - r)
                                                lineTo(cx + r, cy)
                                                lineTo(cx, cy + r)
                                                lineTo(cx - r, cy)
                                                close()
                                            }
                                            drawPath(path, color = StudioMagenta)
                                        }
                                    }
                                }
                            }

                            // Cyan-Teal / Green Audio Waveform Lane (Screenshots 1 & 3!)
                            val waveAccent = if (mixerMode) StudioGreen else StudioCyan
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(waveAccent.copy(alpha = if (audioMuted) 0.04f else 0.14f))
                                    .border(0.6.dp, waveAccent.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                WaveformBarStrip(
                                    barCount = 68,
                                    accent = if (audioMuted) MaterialTheme.colorScheme.outline else waveAccent,
                                    secondaryAccent = if (mixerMode) StudioAmber else StudioIndigo,
                                    heightDp = 22
                                )
                            }
                        }

                        // Glowing Vertical Playhead Line spanning all tracks (Screenshot 1!)
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val frac = (playheadSec / totalDuration).toFloat().coerceIn(0f, 1f)
                            val x = size.width * frac
                            drawLine(
                                color = StudioIndigo.copy(alpha = 0.4f),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawRoundRect(
                                color = StudioIndigo,
                                topLeft = Offset(x - 4.dp.toPx(), 0f),
                                size = androidx.compose.ui.geometry.Size(8.dp.toPx(), 10.dp.toPx()),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                            drawCircle(
                                color = StudioIndigo,
                                radius = 4.dp.toPx(),
                                center = Offset(x, size.height - 4.dp.toPx())
                            )
                        }
                    }

                    // Precision Scrub Slider synced with playhead
                    Slider(
                        value = playheadSec.toFloat().coerceIn(0f, totalDuration.toFloat()),
                        onValueChange = { onScrub(it.toDouble()) },
                        valueRange = 0f..totalDuration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = StudioCyan,
                            activeTrackColor = StudioIndigo,
                            inactiveTrackColor = StudioSurfaceHighest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .testTag("timeline_scrub_slider")
                    )
                }
            }

            // Slim Bottom NLE Action Toolbar (Screenshot 3!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(StudioBorder.copy(alpha = 0.55f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onAddShotSlot) {
                        Icon(Icons.Filled.Add, contentDescription = "Add slot", tint = StudioCyan, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onSwapSelectedClip) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Swap clip", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onCycleTransition(selectedShotIndex) }) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = "Cycle transition", tint = StudioMagenta, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRemoveSelectedShot, enabled = project.shots.size > 1) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Delete selected shot",
                            tint = if (project.shots.size > 1) StudioCoral else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "${project.bpm} BPM • ${project.shots.size} CLIPS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("undo_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) Color.White else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("redo_button")) {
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
}

@Composable
private fun MixerTrackRow(
    label: String,
    level: Float,
    dbText: String,
    active: Boolean,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onIconClick: () -> Unit,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(22.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (active) accent.copy(alpha = 0.2f) else StudioSurfaceHighest)
                .clickable(onClick = onIconClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$label toggle",
                tint = if (active) accent else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(13.dp)
            )
        }
        Slider(
            value = level.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = StudioSurfaceHighest
            ),
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
        )
        Text(
            text = dbText,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = if (active) Color.White else MaterialTheme.colorScheme.outline,
            maxLines = 1
        )
    }
}

@Composable
private fun BowtieIcon(tint: Color) {
    Canvas(modifier = Modifier.size(11.dp)) {
        val path = Path().apply {
            moveTo(1f, 2f)
            lineTo(size.width / 2f, size.height / 2f)
            lineTo(1f, size.height - 2f)
            close()
            moveTo(size.width - 1f, 2f)
            lineTo(size.width / 2f, size.height / 2f)
            lineTo(size.width - 1f, size.height - 2f)
            close()
        }
        drawPath(path, color = tint, style = Stroke(width = 1.6f))
    }
}

/**
 * Dynamic Node Inspector Card linked to the 7 numbered circular nodes.
 */
@Composable
fun NodeInspectorCard(
    activeNode: Int,
    project: ReelProject,
    selectedShot: ShotSlot?,
    onPickClipForShot: (Int) -> Unit,
    onUpdateShot: (Int, (ShotSlot) -> ShotSlot) -> Unit,
    onRemoveShot: (Int) -> Unit,
    onUpdateGrade: (Double?, Double?, Double?, Double?, String?) -> Unit,
    onUpdateBpm: (Int) -> Unit,
    onOpenEffectsGallery: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (activeNode) {
                1, 4 -> {
                    if (selectedShot != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StudioPill("NODE $activeNode • SHOT ${selectedShot.index + 1}", StudioIndigo)
                                StudioPill(selectedShot.shotType, StudioCyan)
                            }
                            if (project.shots.size > 1) {
                                IconButton(
                                    onClick = { onRemoveShot(selectedShot.index) },
                                    modifier = Modifier.testTag("remove_shot_button")
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove shot",
                                        tint = StudioAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Videocam, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(15.dp))
                            Text("How to shoot this", style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                        }
                        Text(selectedShot.howToShoot, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        Text(
                            text = "Subject: ${selectedShot.subject}  •  Framing: ${selectedShot.framing}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = selectedShot.overlayText,
                            onValueChange = { t -> onUpdateShot(selectedShot.index) { it.copy(overlayText = t.take(140)) } },
                            singleLine = true,
                            label = { Text("On-screen text (${selectedShot.textAnimation})") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shot_overlay_text_input")
                        )
                    }
                }

                2 -> {
                    if (selectedShot != null) {
                        StudioPill("NODE 2 • CAMERA MOTION & SPEED", StudioViolet)
                        Text("Motion: ${selectedShot.cameraMotion}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${"%.2f".format(selectedShot.speedFactor)}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioCyan,
                                modifier = Modifier.width(50.dp)
                            )
                            Slider(
                                value = selectedShot.speedFactor.toFloat().coerceIn(0.5f, 2.5f),
                                onValueChange = { v ->
                                    val rounded = (v * 20f).roundToInt() / 20.0
                                    onUpdateShot(selectedShot.index) { it.copy(speedFactor = rounded) }
                                },
                                valueRange = 0.5f..2.5f,
                                colors = SliderDefaults.colors(thumbColor = StudioViolet, activeTrackColor = StudioIndigo),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(onClick = onOpenEffectsGallery, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Browse Motion & Ramp Presets")
                        }
                    }
                }

                3 -> {
                    if (selectedShot != null) {
                        StudioPill("NODE 3 • REPLACE FOOTAGE", StudioCyan)
                        Text(
                            text = "Slot ${selectedShot.index + 1} (${"%.1f".format(selectedShot.durationSec)}s) • ${selectedShot.assignedLabel.ifBlank { "Empty" }}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Button(
                            onClick = { onPickClipForShot(selectedShot.index) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("swap_clip_button")
                        ) {
                            Icon(
                                imageVector = if (selectedShot.assignedClipUri.isNotBlank()) Icons.Filled.CheckCircle else Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Pick media",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (selectedShot.assignedClipUri.isNotBlank()) "Replace Clip / Photo" else "Drop Clip / Photo into Slot")
                        }
                    }
                }

                5 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioPill("NODE 5 • ${project.colorGradeName.uppercase()}", StudioCyan)
                        ColorPaletteStrip(hexes = project.paletteHexes)
                    }
                    CompactGradeSlider("Bright", project.brightness.toFloat(), -0.5f..0.5f) {
                        onUpdateGrade(it.toDouble(), null, null, null, null)
                    }
                    CompactGradeSlider("Contrast", project.contrast.toFloat(), 0.5f..1.8f) {
                        onUpdateGrade(null, it.toDouble(), null, null, null)
                    }
                    CompactGradeSlider("Sat", project.saturation.toFloat(), 0.0f..2.0f) {
                        onUpdateGrade(null, null, it.toDouble(), null, null)
                    }
                    CompactGradeSlider("Temp", project.temperature.toFloat(), -0.6f..0.6f) {
                        onUpdateGrade(null, null, null, it.toDouble(), null)
                    }
                }

                6 -> {
                    if (selectedShot != null) {
                        StudioPill("NODE 6 • TRANSITION & FX", StudioMagenta)
                        val options = listOf("Hard Cut", "Crossfade", "Whip Pan", "Zoom", "Glitch", "Slide", "Spin", "Flash")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            options.forEach { tr ->
                                val active = selectedShot.transition.equals(tr, true)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) StudioMagenta else StudioSurfaceHighest,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onUpdateShot(selectedShot.index) { it.copy(transition = tr) } }
                                ) {
                                    Text(
                                        text = tr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) StudioObsidian else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = onOpenEffectsGallery, modifier = Modifier.fillMaxWidth()) {
                            Text("Open Full Effects Gallery (24 Presets)")
                        }
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioPill("NODE 7 • AUDIO & BLUEPRINT JSON", StudioGreen)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = StudioGreen, modifier = Modifier.size(16.dp))
                            Text("${project.bpm} BPM", style = MaterialTheme.typography.labelMedium, color = StudioGreen)
                        }
                    }
                    Slider(
                        value = project.bpm.toFloat().coerceIn(60f, 200f),
                        onValueChange = { onUpdateBpm(it.roundToInt()) },
                        valueRange = 60f..200f,
                        colors = SliderDefaults.colors(thumbColor = StudioGreen, activeTrackColor = StudioCyan)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Reel Blueprint JSON", project.blueprintJson))
                                onNotify("Blueprint JSON copied")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("copy_json_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy JSON", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy JSON")
                        }
                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "${project.title} Blueprint")
                                    putExtra(Intent.EXTRA_TEXT, project.blueprintJson)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Blueprint JSON"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("share_json_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share JSON", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactGradeSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(56.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioIndigo),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
        )
        Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.width(36.dp))
    }
}
