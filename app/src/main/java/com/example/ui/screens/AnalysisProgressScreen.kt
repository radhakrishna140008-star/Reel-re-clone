package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AnalysisRequest
import com.example.model.AnalysisStage
import com.example.model.AnalysisUiState
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface

@Composable
fun AnalysisProgressScreen(
    state: AnalysisUiState,
    onRetry: (AnalysisRequest) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onCancel() }

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulseAlpha"
    )

    val stages = listOf(
        AnalysisStage.VALIDATING,
        AnalysisStage.EXTRACTING,
        AnalysisStage.ANALYZING,
        AnalysisStage.BUILDING
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            when (state) {
                is AnalysisUiState.Error -> {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = "Error", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp))
                            Text("Analysis Interrupted", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).testTag("analysis_back_button")) { Text("Back") }
                        Button(
                            onClick = { onRetry(state.retrySource) },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo),
                            modifier = Modifier.weight(1f).testTag("analysis_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Retry")
                        }
                    }
                }

                is AnalysisUiState.Running -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Building Reel Blueprint", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(state.statusMessage, style = MaterialTheme.typography.bodyMedium, color = StudioCyan, modifier = Modifier.alpha(pulseAlpha))
                    }
                    LinearProgressIndicator(
                        progress = { (state.stage.stepIndex / 4f).coerceIn(0.1f, 1f) },
                        color = StudioIndigo,
                        trackColor = StudioSurface,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = StudioSurface,
                        modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, MaterialTheme.shapes.large)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            stages.forEach { stage ->
                                val completed = stage.stepIndex < state.stage.stepIndex
                                val active = stage.stepIndex == state.stage.stepIndex
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(
                                            when {
                                                completed -> StudioCyan
                                                active -> StudioIndigo.copy(alpha = 0.25f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            }
                                        ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            completed -> Icon(Icons.Filled.Check, contentDescription = "Done", tint = StudioObsidian, modifier = Modifier.size(16.dp))
                                            active -> CircularProgressIndicator(color = StudioIndigo, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                            else -> Text("${stage.stepIndex}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stage.label, style = MaterialTheme.typography.titleSmall, color = if (active || completed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(stage.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    if (state.streamedPreview.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = StudioObsidian,
                            modifier = Modifier.fillMaxWidth().border(1.dp, StudioBorder, MaterialTheme.shapes.medium)
                        ) {
                            Text(state.streamedPreview, style = MaterialTheme.typography.labelSmall, color = StudioCyan, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(12.dp))
                        }
                    }
                    OutlinedButton(onClick = onCancel, modifier = Modifier.align(Alignment.CenterHorizontally).testTag("cancel_analysis_button")) {
                        Text("Cancel")
                    }
                }

                AnalysisUiState.Idle -> {
                    CircularProgressIndicator(color = StudioIndigo, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}
