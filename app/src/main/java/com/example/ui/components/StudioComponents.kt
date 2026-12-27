package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.StudioViolet
import com.example.viewmodel.StudioRoute

@Composable
fun StudioTopNavBar(
    currentRoute: StudioRoute,
    userEmail: String?,
    onNavigate: (StudioRoute) -> Unit,
    onQuickSparkle: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioObsidian
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand Mark (left)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onNavigate(StudioRoute.Home) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "ReelClone",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // 5 Centered Studio Icon Tabs matching Screenshot 1
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopNavIconTab(
                        icon = Icons.Outlined.Home,
                        label = "Home",
                        selected = currentRoute == StudioRoute.Home,
                        tag = "nav_home",
                        onClick = { onNavigate(StudioRoute.Home) }
                    )
                    TopNavIconTab(
                        icon = Icons.Outlined.SmartDisplay,
                        label = "Studio",
                        selected = currentRoute == StudioRoute.Editor,
                        tag = "nav_editor",
                        onClick = { onNavigate(StudioRoute.Editor) }
                    )
                    TopNavIconTab(
                        icon = Icons.Outlined.AutoFixHigh,
                        label = "Effects",
                        selected = currentRoute == StudioRoute.Effects,
                        tag = "nav_effects",
                        onClick = { onNavigate(StudioRoute.Effects) }
                    )
                    TopNavIconTab(
                        icon = Icons.Outlined.Folder,
                        label = "Assets",
                        selected = currentRoute == StudioRoute.Assets,
                        tag = "nav_assets",
                        onClick = { onNavigate(StudioRoute.Assets) }
                    )
                    TopNavIconTab(
                        icon = Icons.Outlined.AutoAwesome,
                        label = "AI Tools",
                        selected = false,
                        tag = "nav_ai_quick",
                        onClick = onQuickSparkle
                    )
                }

                // Right Sparkle Pill + Avatar Dropdown (Screenshot 1!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(StudioIndigo.copy(alpha = 0.45f), StudioSurface)
                                )
                            )
                            .border(1.dp, StudioIndigo.copy(alpha = 0.65f), CircleShape)
                            .clickable(onClick = onQuickSparkle)
                            .testTag("top_sparkle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "New AI Reel Blueprint",
                            tint = StudioCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { menuExpanded = true }
                                .padding(horizontal = 3.dp, vertical = 4.dp)
                                .testTag("account_menu_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(StudioIndigo.copy(alpha = 0.65f), StudioViolet.copy(alpha = 0.65f))
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userEmail?.firstOrNull()?.uppercase() ?: "R",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Account menu",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(StudioSurface)
                        ) {
                            if (!userEmail.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = userEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = { menuExpanded = false }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Sign out", color = Color.White) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Sign out",
                                        tint = StudioCyan
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSignOut()
                                },
                                modifier = Modifier.testTag("sign_out_button")
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(StudioBorder.copy(alpha = 0.55f))
            )
        }
    }
}

@Composable
private fun TopNavIconTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(38.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(StudioIndigo, StudioCyan)))
        )
    }
}

/**
 * Persistent Left Vertical Studio Icon Rail (exact Screenshot 1 & 4 chrome!).
 */
@Composable
fun StudioLeftToolRail(
    currentRoute: StudioRoute,
    activeEditorNode: Int,
    onOpenHome: () -> Unit,
    onSelectEditorNode: (Int) -> Unit,
    onOpenEffects: () -> Unit,
    onOpenAssets: () -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(48.dp)
            .fillMaxHeight(),
        color = StudioObsidian
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Tool Stack matching Screenshot 1
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RailIconButton(
                        icon = Icons.Outlined.AutoAwesome,
                        contentDescription = "AI Studio Home",
                        selected = currentRoute == StudioRoute.Home,
                        tag = "rail_ai_home",
                        onClick = onOpenHome
                    )
                    RailIconButton(
                        icon = Icons.Outlined.MovieCreation,
                        contentDescription = "Shots & Clips",
                        selected = currentRoute == StudioRoute.Editor && activeEditorNode == 3,
                        tag = "rail_clips",
                        onClick = { onSelectEditorNode(3) }
                    )
                    RailIconButton(
                        icon = Icons.Outlined.Layers,
                        contentDescription = "Subject & Ghost Layers",
                        selected = currentRoute == StudioRoute.Editor && activeEditorNode == 1,
                        tag = "rail_layers",
                        onClick = { onSelectEditorNode(1) }
                    )
                    RailIconButton(
                        icon = Icons.Outlined.TextFields,
                        contentDescription = "Text Overlays",
                        selected = currentRoute == StudioRoute.Editor && activeEditorNode == 4,
                        tag = "rail_text",
                        onClick = { onSelectEditorNode(4) }
                    )
                    RailIconButton(
                        icon = Icons.Outlined.MusicNote,
                        contentDescription = "Audio & BPM",
                        selected = currentRoute == StudioRoute.Editor && activeEditorNode == 7,
                        tag = "rail_audio",
                        onClick = { onSelectEditorNode(7) }
                    )
                    RailIconButton(
                        icon = Icons.Outlined.Palette,
                        contentDescription = "Color Grade LUTs",
                        selected = currentRoute == StudioRoute.Editor && activeEditorNode == 5,
                        tag = "rail_grade",
                        onClick = { onSelectEditorNode(5) }
                    )
                    RailIconButton(
                        icon = Icons.Outlined.AutoFixHigh,
                        contentDescription = "Effects Gallery",
                        selected = currentRoute == StudioRoute.Effects,
                        tag = "rail_effects",
                        onClick = onOpenEffects
                    )
                }

                // Bottom Pinned Utility Icons matching Screenshot 1
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RailIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Media Bin & Blueprint Settings",
                        selected = currentRoute == StudioRoute.Assets,
                        tag = "rail_settings_assets",
                        onClick = onOpenAssets
                    )
                    RailIconButton(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = "Studio Guide & Rights Notice",
                        selected = false,
                        tag = "rail_help",
                        onClick = onOpenHelp
                    )
                }
            }

            // Crisp slim vertical divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(StudioBorder.copy(alpha = 0.55f))
            )
        }
    }
}

@Composable
private fun RailIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) {
                    Brush.linearGradient(
                        listOf(StudioIndigo.copy(alpha = 0.42f), StudioViolet.copy(alpha = 0.28f))
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .then(
                if (selected) {
                    Modifier.border(1.dp, StudioIndigo.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun StudioPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun MatchScoreRing(
    score: Int,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(0, 100)
    val trackColor = StudioSurfaceHighest
    val progressColor = if (clamped >= 80) StudioCyan else StudioIndigo
    Box(
        modifier = modifier.size(40.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val strokeWidth = 3.2.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = (clamped / 100f) * 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$clamped%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ColorPaletteStrip(
    hexes: List<String>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        hexes.take(6).forEach { hex ->
            val color = parseHexSafe(hex)
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
        }
    }
}

@Composable
fun LegalRightsBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = StudioSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StudioBorder.copy(alpha = 0.7f), MaterialTheme.shapes.medium)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = "Rights notice",
                tint = StudioCyan,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = stringResource(R.string.legal_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun parseHexSafe(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex.trim()))
    } catch (_: Exception) {
        StudioIndigo
    }
}

@Composable
fun WaveformBarStrip(
    barCount: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    heightDp: Int = 24,
    secondaryAccent: Color? = null
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
    ) {
        val step = size.width / barCount.coerceAtLeast(1)
        val barWidth = (step * 0.56f).coerceAtLeast(1.4f)
        for (i in 0 until barCount) {
            val env = 0.28 + 0.72 * kotlin.math.abs(kotlin.math.sin(i * 0.21))
            val spike = kotlin.math.abs(kotlin.math.cos(i * 0.87)) * 0.75 + 0.25
            val h = (env * spike).toFloat().coerceIn(0.12f, 0.96f) * size.height
            val top = (size.height - h) / 2f
            val color = if (secondaryAccent != null && i % 8 == 0) {
                secondaryAccent.copy(alpha = 0.9f)
            } else {
                accent.copy(alpha = if (i % 5 == 0) 0.96f else 0.58f)
            }
            drawRect(
                color = color,
                topLeft = Offset(i * step, top),
                size = Size(barWidth, h)
            )
        }
    }
}
