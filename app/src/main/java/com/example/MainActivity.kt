package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.ProjectRepository
import com.example.firebase.configureAppCheck
import com.example.model.ProjectsUiState
import com.example.ui.components.StudioLeftToolRail
import com.example.ui.components.StudioTopNavBar
import com.example.ui.screens.AnalysisProgressScreen
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.EffectsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.ReelCloneTheme
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.StudioRoute
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {

    private val sharedTextFlow = MutableStateFlow<String?>(null)
    private val sharedTextStateFlow = sharedTextFlow.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        extractSharedText(intent)

        setContent {
            ReelCloneTheme {
                val sharedText by sharedTextStateFlow.collectAsStateWithLifecycle()
                ReelCloneAppRoot(
                    sharedText = sharedText,
                    onSharedTextConsumed = { sharedTextFlow.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)
    }

    private fun extractSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                sharedTextFlow.value = shared
            }
        }
    }
}

@Composable
private fun ReelCloneAppRoot(
    sharedText: String?,
    onSharedTextConsumed: () -> Unit
) {
    val context = LocalContext.current
    val firebaseReady = remember(context) {
        com.example.firebase.isFirebaseReady(context)
    }

    if (!firebaseReady) {
        AuthScreen(
            onAuthSuccess = {},
            firebaseReady = false
        )
        return
    }

    var currentUser by remember {
        mutableStateOf(
            try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
        )
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        try {
            Firebase.auth.addAuthStateListener(listener)
        } catch (_: Exception) {
            // Firebase unavailable; stay on AuthScreen instead of crashing on launch.
        }
        onDispose {
            try {
                Firebase.auth.removeAuthStateListener(listener)
            } catch (_: Exception) {
            }
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = try {
                    Firebase.auth.currentUser
                } catch (_: Exception) {
                    null
                }
            },
            firebaseReady = true
        )
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(
                userId = user.uid,
                userEmail = user.email,
                sharedText = sharedText,
                onSharedTextConsumed = onSharedTextConsumed
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    userId: String,
    userEmail: String?,
    sharedText: String?,
    onSharedTextConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudioViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                StudioViewModel(
                    userId = userId,
                    projectRepository = ProjectRepository(context.applicationContext)
                )
            }
        }
    )

    val route by viewModel.route.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
    val urlError by viewModel.urlError.collectAsStateWithLifecycle()
    val creativeNote by viewModel.creativeNote.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val selectedShotIndex by viewModel.selectedShotIndex.collectAsStateWithLifecycle()
    val playheadSec by viewModel.playheadSec.collectAsStateWithLifecycle()
    val playing by viewModel.playing.collectAsStateWithLifecycle()
    val ghostOpacity by viewModel.ghostOpacity.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val refThumbnails by viewModel.refThumbnails.collectAsStateWithLifecycle()

    var activeEditorNode by remember { mutableIntStateOf(1) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            viewModel.onSharedTextReceived(sharedText)
            onSharedTextConsumed()
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val openEditorAtNode: (Int) -> Unit = { nodeNumber ->
        activeEditorNode = nodeNumber
        val current = activeProject
        if (current != null) {
            viewModel.navigateTo(StudioRoute.Editor)
        } else {
            val firstProject = (projectsState as? ProjectsUiState.Success)?.projects?.firstOrNull()
            if (firstProject != null) {
                viewModel.openProject(firstProject, context)
            } else {
                viewModel.navigateTo(StudioRoute.Home)
                viewModel.showMessage("Analyze a video link or pick a clip first to open the studio.")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = StudioObsidian
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Unified Studio Top Navigation Chrome across Home, Editor, Effects & Assets
            if (route != StudioRoute.Analyzing) {
                StudioTopNavBar(
                    currentRoute = route,
                    userEmail = userEmail,
                    onNavigate = { target ->
                        if (target == StudioRoute.Editor && activeProject == null) {
                            openEditorAtNode(activeEditorNode)
                        } else {
                            viewModel.navigateTo(target)
                        }
                    },
                    onQuickSparkle = { viewModel.navigateTo(StudioRoute.Home) },
                    onSignOut = {
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
            ) {
                // Persistent Left Vertical Tool Rail (matching Screenshots 1 & 4!)
                if (route != StudioRoute.Analyzing) {
                    StudioLeftToolRail(
                        currentRoute = route,
                        activeEditorNode = activeEditorNode,
                        onOpenHome = { viewModel.navigateTo(StudioRoute.Home) },
                        onSelectEditorNode = openEditorAtNode,
                        onOpenEffects = { viewModel.navigateTo(StudioRoute.Effects) },
                        onOpenAssets = { viewModel.navigateTo(StudioRoute.Assets) },
                        onOpenHelp = { showHelpDialog = true }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (route) {
                        StudioRoute.Home -> {
                            HomeScreen(
                                urlInput = urlInput,
                                urlError = urlError,
                                creativeNote = creativeNote,
                                projectsState = projectsState,
                                onUrlChanged = viewModel::updateUrlInput,
                                onCreativeNoteChanged = viewModel::updateCreativeNote,
                                onAnalyzeUrl = viewModel::analyzeUrl,
                                onPickVideoAnalyzed = { uri, title ->
                                    viewModel.analyzeLocalVideo(context, uri, title)
                                },
                                onOpenProject = { project -> viewModel.openProject(project, context) },
                                onOpenEditor = { openEditorAtNode(1) },
                                onOpenEffects = { viewModel.navigateTo(StudioRoute.Effects) },
                                onOpenAssets = { viewModel.navigateTo(StudioRoute.Assets) },
                                onDeleteProject = viewModel::deleteProject
                            )
                        }

                        StudioRoute.Analyzing -> {
                            AnalysisProgressScreen(
                                state = analysisState,
                                onRetry = { req -> viewModel.retryAnalysis(context, req) },
                                onCancel = viewModel::cancelAnalysis
                            )
                        }

                        StudioRoute.Editor -> {
                            val project = activeProject
                            if (project != null) {
                                EditorScreen(
                                    project = project,
                                    selectedShotIndex = selectedShotIndex,
                                    playheadSec = playheadSec,
                                    playing = playing,
                                    ghostOpacity = ghostOpacity,
                                    canUndo = canUndo,
                                    canRedo = canRedo,
                                    saveStatus = saveStatus,
                                    refThumbnails = refThumbnails,
                                    activeNode = activeEditorNode,
                                    onSelectNode = { activeEditorNode = it },
                                    onBack = viewModel::navigateHome,
                                    onUndo = viewModel::undo,
                                    onRedo = viewModel::redo,
                                    onSaveNow = viewModel::saveNow,
                                    onTogglePlayback = viewModel::togglePlayback,
                                    onScrub = viewModel::scrubTo,
                                    onSelectShot = viewModel::selectShot,
                                    onCycleTransition = viewModel::cycleTransitionAt,
                                    onAddShotSlot = viewModel::addShotSlot,
                                    onRemoveShotSlot = viewModel::removeShotSlot,
                                    onGhostOpacityChanged = viewModel::updateGhostOpacity,
                                    onAssignClip = viewModel::assignClipToShot,
                                    onUpdateShot = viewModel::updateShot,
                                    onUpdateGrade = viewModel::updateGrade,
                                    onUpdateBpm = viewModel::updateBpm,
                                    onOpenEffectsGallery = { viewModel.navigateTo(StudioRoute.Effects) },
                                    onNotify = viewModel::showMessage
                                )
                            } else {
                                LaunchedEffect(Unit) { viewModel.navigateHome() }
                            }
                        }

                        StudioRoute.Effects -> {
                            EffectsScreen(
                                activeProject = activeProject,
                                selectedShotIndex = selectedShotIndex,
                                onApplyEffect = { preset ->
                                    viewModel.applyEffectPreset(preset)
                                    if (activeProject != null) {
                                        viewModel.navigateTo(StudioRoute.Editor)
                                    }
                                },
                                onBack = viewModel::navigateHome
                            )
                        }

                        StudioRoute.Assets -> {
                            AssetsScreen(
                                projectsState = projectsState,
                                onOpenProject = { project -> viewModel.openProject(project, context) },
                                onDeleteProject = viewModel::deleteProject,
                                onBack = viewModel::navigateHome
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = StudioSurface,
            title = {
                Text(
                    text = "ReelClone Studio Guide",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = "Paste a public Reel/Short URL or pick a local clip to generate a structured Reel Blueprint with shot hints, transitions, color grades, and BPM beat markers.\n\n" +
                        stringResource(R.string.legal_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Got it", color = StudioCyan)
                }
            }
        )
    }
}
