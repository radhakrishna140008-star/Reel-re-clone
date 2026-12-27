package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import coil.request.ImageRequest
import com.example.R
import com.example.model.EffectCatalog
import com.example.model.EffectCategory
import com.example.model.EffectPreset
import com.example.model.ReelProject
import com.example.ui.components.StudioPill
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EffectsScreen(
    activeProject: ReelProject?,
    selectedShotIndex: Int,
    onApplyEffect: (EffectPreset) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedCategory by remember { mutableStateOf(EffectCategory.ALL) }
    val filteredPresets = remember(selectedCategory) {
        if (selectedCategory == EffectCategory.ALL) {
            EffectCatalog.presets
        } else {
            EffectCatalog.presets.filter { it.category == selectedCategory }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Bold minimal header matching Screenshot 4
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Effects",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = if (activeProject != null) {
                        "Tap to apply live to ${activeProject.title} • Shot ${selectedShotIndex + 1}"
                    } else {
                        "Open or analyze a reel first to apply presets live"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StudioPill(text = "${filteredPresets.size} LOOKS", accent = StudioCyan)
        }

        // Minimal Horizontal Category Filter Chips (exact Screenshot 4 styling)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EffectCategory.entries.forEach { cat ->
                val selected = selectedCategory == cat
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) StudioSurface else Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = 1.dp,
                            color = if (selected) StudioIndigo else StudioBorder.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { selectedCategory = cat }
                        .testTag("effect_cat_${cat.name.lowercase()}")
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Dense Vertical 3:4 Poster Grid matching Screenshot 4
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 122.dp),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredPresets, key = { it.id }) { preset ->
                EffectPosterCard(
                    preset = preset,
                    onClick = { onApplyEffect(preset) }
                )
            }
        }
    }
}

/**
 * Reusable high-craft vertical poster card using bundled studio photography graded with per-preset
 * ColorMatrices + custom procedural Canvas FX overlays (Screenshot 4 aesthetic).
 */
@Composable
fun EffectPosterCard(
    preset: EffectPreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(14.dp))
            .background(StudioSurface)
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("effect_card_${preset.id}")
    ) {
        EffectPosterArtwork(preset = preset, modifier = Modifier.fillMaxSize())

        // Crisp bottom readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.52f to Color.Black.copy(alpha = 0.12f),
                        1.0f to Color.Black.copy(alpha = 0.9f)
                    )
                )
        )

        // Coral-Orange "Hot" pill top-right (exact Screenshot 4 badge!)
        if (preset.isHot) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = StudioCoral,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
            ) {
                Text(
                    text = "Hot",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        // Bold crisp white title bottom-left
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = preset.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EffectPosterArtwork(
    preset: EffectPreset,
    modifier: Modifier = Modifier
) {
    // Rotate between bundled studio photography drawables with varied focal crops & ColorMatrix LUTs
    val drawableRes = remember(preset.id) {
        when (preset.id.hashCode().rem(3).let { if (it < 0) it + 3 else it }) {
            0 -> R.drawable.img_ref_frame_city
            1 -> R.drawable.img_studio_hero
            else -> R.drawable.img_empty_storyboard
        }
    }
    val cropAlignment = remember(preset.id) {
        when (preset.id.length % 3) {
            0 -> Alignment.CenterStart
            1 -> Alignment.Center
            else -> Alignment.CenterEnd
        }
    }
    val cropScale = remember(preset.id) {
        when (preset.category) {
            EffectCategory.MOTION -> 1.32f
            EffectCategory.TRANSITIONS -> 1.24f
            EffectCategory.COLOR_LUTS -> 1.12f
            else -> 1.18f
        }
    }

    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    val imageRequest = remember(context, drawableRes) {
        ImageRequest.Builder(context)
            .data(drawableRes)
            .size(300, 400)
            .crossfade(false)
            .build()
    }
    val colorFilter = remember(preset.id) {
        val sat = (preset.saturation ?: 1.15).toFloat()
        val con = (preset.contrast ?: 1.12).toFloat()
        val bri = ((preset.brightness ?: 0.0).toFloat() * 160f)
        val temp = (preset.temperature ?: 0.0).toFloat()
        val m = ColorMatrix().apply { setToSaturation(sat.coerceIn(0f, 2f)) }
        val tr = (-0.5f * con + 0.5f) * 255f + bri
        m.timesAssign(
            ColorMatrix(
                floatArrayOf(
                    con, 0f, 0f, 0f, tr + temp * 42f,
                    0f, con, 0f, 0f, tr,
                    0f, 0f, con, 0f, tr - temp * 42f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ColorFilter.colorMatrix(m)
    }

    Box(modifier = modifier) {
        AsyncImage(
            model = imageRequest,
            contentDescription = preset.title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alignment = cropAlignment,
            colorFilter = colorFilter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = cropScale
                    scaleY = cropScale
                    if (preset.id == "tr_spin") rotationZ = -6f
                }
        )

        // Subtle signature color wash blending image into preset identity
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            preset.accentStart.copy(alpha = 0.34f),
                            preset.accentEnd.copy(alpha = 0.28f)
                        )
                    )
                )
        )

        // Bespoke procedural visual FX overlays per preset
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (preset.id) {
                "tr_glitch" -> {
                    // RGB chromatic split bands
                    drawRect(Color(0x88FF3366), Offset(0f, size.height * 0.24f), Size(size.width * 0.8f, 10.dp.toPx()))
                    drawRect(Color(0x8822D3EE), Offset(size.width * 0.2f, size.height * 0.44f), Size(size.width * 0.8f, 6.dp.toPx()))
                    drawRect(Color(0x66FFFFFF), Offset(size.width * 0.1f, size.height * 0.61f), Size(size.width * 0.6f, 3.dp.toPx()))
                }
                "tr_whip_pan", "mot_hyper_lapse" -> {
                    // Horizontal directional motion-blur streaks
                    for (i in 0..7) {
                        val y = size.height * (0.14f + i * 0.09f)
                        drawLine(
                            color = Color.White.copy(alpha = if (i % 2 == 0) 0.45f else 0.22f),
                            start = Offset(size.width * 0.05f, y),
                            end = Offset(size.width * (0.55f + (i % 3) * 0.14f), y),
                            strokeWidth = (2 + (i % 3)).dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                "tr_zoom_pulse", "mot_zoom_in", "mot_speed_ramp" -> {
                    // Radial speed burst lines around center focus ring
                    val cx = size.width / 2f
                    val cy = size.height * 0.44f
                    val rInner = size.minDimension * 0.2f
                    val rOuter = size.maxDimension * 0.65f
                    for (deg in 0 until 360 step 24) {
                        val rad = Math.toRadians(deg.toDouble())
                        drawLine(
                            color = Color.White.copy(alpha = 0.3f),
                            start = Offset(cx + cos(rad).toFloat() * rInner, cy + sin(rad).toFloat() * rInner),
                            end = Offset(cx + cos(rad).toFloat() * rOuter, cy + sin(rad).toFloat() * rOuter),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                    drawCircle(Color.White.copy(alpha = 0.65f), rInner, Offset(cx, cy), style = Stroke(2.dp.toPx()))
                }
                "tr_flash" -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.9f), preset.accentEnd.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.38f),
                            radius = size.minDimension * 0.65f
                        )
                    )
                }
                "tr_spin" -> {
                    val cx = size.width / 2f
                    val cy = size.height * 0.45f
                    drawArc(Color.White.copy(alpha = 0.7f), -30f, 110f, false, Offset(cx - 48f, cy - 48f), Size(96f, 96f), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(preset.accentEnd.copy(alpha = 0.85f), 140f, 120f, false, Offset(cx - 72f, cy - 72f), Size(144f, 144f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                "tr_slide" -> {
                    // Split wipe diagonal line
                    val x = size.width * 0.52f
                    drawLine(Color.White.copy(alpha = 0.85f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.5.dp.toPx())
                    drawRect(Color.Black.copy(alpha = 0.35f), Offset(x, 0f), Size(size.width - x, size.height))
                }
                "fx_vhs" -> {
                    // Retro scanlines (DPI-aware step to reduce overdraw)
                    val stepPx = 4.dp.toPx().coerceAtLeast(4f)
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color.Black.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                        y += stepPx
                    }
                }
                "fx_anamorphic" -> {
                    // Horizontal cinema lens flare
                    val cy = size.height * 0.42f
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, StudioCyan.copy(alpha = 0.9f), Color.White, StudioCyan.copy(alpha = 0.9f), Color.Transparent)),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = 6.dp.toPx()
                    )
                }
                else -> Unit
            }
        }

        // Extra crisp specimen badge for Text Anim & VHS cards
        if (preset.category == EffectCategory.TEXT_ANIM) {
            val specimen = when (preset.id) {
                "txt_pop" -> "POP!"
                "txt_type" -> "TYPE_"
                "txt_slide" -> "SLIDE →"
                else -> "GLOW"
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = specimen,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
            }
        } else if (preset.id == "fx_vhs") {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(StudioCoral))
                Text(
                    text = "REC",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}
