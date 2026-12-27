package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.EffectCatalog
import com.example.model.ProjectsUiState
import com.example.model.ReelProject
import com.example.model.formatTimecode
import com.example.ui.components.ColorPaletteStrip
import com.example.ui.components.LegalRightsBanner
import com.example.ui.components.MatchScoreRing
import com.example.ui.components.StudioPill
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioMagenta
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHighest
import com.example.ui.theme.StudioViolet

@Composable
fun HomeScreen(
    urlInput: String,
    urlError: String?,
    creativeNote: String,
    projectsState: ProjectsUiState,
    onUrlChanged: (String) -> Unit,
    onCreativeNoteChanged: (String) -> Unit,
    onAnalyzeUrl: () -> Unit,
    onPickVideoAnalyzed: (Uri, String) -> Unit,
    onOpenProject: (ReelProject) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenAssets: () -> Unit,
    onDeleteProject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val label = queryDisplayName(context, uri) ?: "Reference Video"
            onPickVideoAnalyzed(uri, label)
        }
    }

    val heroPreviewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_studio_hero) else null
    val emptyPreviewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_storyboard) else null
    val heroRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_studio_hero)
            .size(720, 360)
            .crossfade(false)
            .build()
    }
    val emptyRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_empty_storyboard)
            .size(640, 360)
            .crossfade(false)
            .build()
    }
    val hotEffects = remember { EffectCatalog.presets.filter { it.isHot }.take(6) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(StudioViolet.copy(alpha = 0.12f), StudioObsidian),
                    center = Offset(700f, 100f),
                    radius = 1000f
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Neon Indigo-Violet Studio Hero + Pixmax AI Intake Card (Screenshots 1 & 2)
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(StudioIndigo.copy(alpha = 0.85f), StudioBorder, StudioMagenta.copy(alpha = 0.55f))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 7.2f)
                                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        ) {
                            AsyncImage(
                                model = heroRequest,
                                contentDescription = stringResource(R.string.content_desc_hero_banner),
                                placeholder = heroPreviewPainter,
                                error = heroPreviewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, StudioSurface.copy(alpha = 0.96f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioPill("AI SCENE ENGINE", StudioIndigo)
                                    StudioPill("GEMINI VISION", StudioCyan)
                                }
                                Text(
                                    text = stringResource(R.string.home_headline),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Signature Sparkle Progress Bar (Screenshot 1)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = StudioIndigo, modifier = Modifier.size(16.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Brush.horizontalGradient(listOf(StudioIndigo, StudioMagenta, StudioCyan)))
                                )
                            }

                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = onUrlChanged,
                                singleLine = true,
                                isError = urlError != null,
                                label = { Text(stringResource(R.string.url_input_hint)) },
                                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = "Reel URL", tint = StudioCyan) },
                                supportingText = urlError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioIndigo,
                                    unfocusedBorderColor = StudioBorder,
                                    focusedContainerColor = StudioObsidian,
                                    unfocusedContainerColor = StudioObsidian
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("url_input_field")
                            )

                            OutlinedTextField(
                                value = creativeNote,
                                onValueChange = onCreativeNoteChanged,
                                singleLine = true,
                                label = { Text("Style goal (e.g., moody neon product reveal)") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StudioViolet,
                                    unfocusedBorderColor = StudioBorder.copy(alpha = 0.6f),
                                    focusedContainerColor = StudioObsidian,
                                    unfocusedContainerColor = StudioObsidian
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("creative_note_input")
                            )

                            // Bottom Action Dock: Square Media Picker + Glowing Indigo/Violet ✨ → Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(StudioSurfaceHighest)
                                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            videoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        }
                                        .padding(horizontal = 14.dp)
                                        .testTag("pick_video_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.VideoLibrary, contentDescription = "Pick clip", tint = StudioCyan, modifier = Modifier.size(18.dp))
                                        Text("Clip", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.horizontalGradient(listOf(StudioIndigo, StudioViolet)))
                                        .clickable(onClick = onAnalyzeUrl)
                                        .testTag("analyze_url_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Analyze", tint = Color.White, modifier = Modifier.size(17.dp))
                                        Text(stringResource(R.string.analyze_url_button), style = MaterialTheme.typography.labelLarge, color = Color.White)
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Screenshot 2 Neon Multi-Panel Workspace Quick-Launch Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkspaceQuickTile(
                        title = "AI Editor",
                        subtitle = "7-node graph",
                        icon = Icons.Outlined.SmartDisplay,
                        accent = StudioIndigo,
                        onClick = onOpenEditor,
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceQuickTile(
                        title = "Effects",
                        subtitle = "24 looks",
                        icon = Icons.Outlined.AutoFixHigh,
                        accent = StudioMagenta,
                        onClick = onOpenEffects,
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceQuickTile(
                        title = "Media Bin",
                        subtitle = "Blueprints",
                        icon = Icons.Outlined.Folder,
                        accent = StudioCyan,
                        onClick = onOpenAssets,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Trending Effects Poster Carousel (reuses rich Screenshot 4 poster art!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = StudioMagenta, modifier = Modifier.size(17.dp))
                            Text("Trending Effects", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                        Text(
                            text = "See all →",
                            style = MaterialTheme.typography.labelLarge,
                            color = StudioCyan,
                            modifier = Modifier
                                .clickable(onClick = onOpenEffects)
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("home_see_all_effects")
                        )
                    }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(hotEffects, key = { it.id }) { preset ->
                            EffectPosterCard(
                                preset = preset,
                                onClick = onOpenEffects,
                                modifier = Modifier.width(114.dp)
                            )
                        }
                    }
                }
            }

            item { LegalRightsBanner() }

            item {
                Text(
                    text = stringResource(R.string.recent_projects_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            when (projectsState) {
                is ProjectsUiState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = StudioIndigo)
                        }
                    }
                }
                is ProjectsUiState.Error -> {
                    item {
                        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                            Text(projectsState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
                is ProjectsUiState.Success -> {
                    if (projectsState.projects.isEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = StudioSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, StudioBorder, MaterialTheme.shapes.large)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AsyncImage(
                                        model = emptyRequest,
                                        contentDescription = stringResource(R.string.content_desc_empty_storyboard),
                                        placeholder = emptyPreviewPainter,
                                        error = emptyPreviewPainter,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(MaterialTheme.shapes.medium)
                                    )
                                    Text(stringResource(R.string.empty_projects_title), style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(stringResource(R.string.empty_projects_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        items(projectsState.projects, key = { it.id }) { project ->
                            HomeProjectCard(project, onOpen = { onOpenProject(project) }, onDelete = { onDeleteProject(project.id) })
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun WorkspaceQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun HomeProjectCard(
    project: ReelProject,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .testTag("project_card_${project.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(StudioIndigo.copy(alpha = 0.28f), StudioCyan.copy(alpha = 0.22f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.MovieCreation, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudioPill(project.platformEnum.label, if (project.platform == "LOCAL_VIDEO") StudioCyan else StudioIndigo)
                    Text("${project.shots.size} shots • ${formatTimecode(project.durationSec)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(project.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ColorPaletteStrip(project.paletteHexes.take(4))
                    Text("${project.bpm} BPM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            MatchScoreRing(project.matchScore.toInt())
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_project_${project.id}")) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete blueprint", tint = StudioCoral.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    } catch (_: Exception) {
        null
    }
}
