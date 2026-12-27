package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ProjectRepository
import com.example.data.ReelAnalysisRepository
import com.example.data.ReelUrlValidator
import com.example.data.VideoFrameAnalyzer
import com.example.model.AnalysisRequest
import com.example.model.AnalysisStage
import com.example.model.AnalysisUiState
import com.example.model.BlueprintJsonBuilder
import com.example.model.EffectPreset
import com.example.model.ProjectsUiState
import com.example.model.ReelProject
import com.example.model.ShotSlot
import com.example.model.UrlValidationResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface StudioRoute {
    data object Home : StudioRoute
    data object Analyzing : StudioRoute
    data object Editor : StudioRoute
    data object Effects : StudioRoute
    data object Assets : StudioRoute
}

class StudioViewModel(
    private val userId: String,
    private val projectRepository: ProjectRepository,
    private val analysisRepository: ReelAnalysisRepository = ReelAnalysisRepository()
) : ViewModel() {

    val projectsState: StateFlow<ProjectsUiState> = projectRepository.observeProjects()
        .map<List<ReelProject>, ProjectsUiState> { ProjectsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(ProjectsUiState.Error(rootError.message ?: "Unable to load your blueprints."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProjectsUiState.Loading
        )

    private val _route = MutableStateFlow<StudioRoute>(StudioRoute.Home)
    val route: StateFlow<StudioRoute> = _route.asStateFlow()

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _urlError = MutableStateFlow<String?>(null)
    val urlError: StateFlow<String?> = _urlError.asStateFlow()

    private val _creativeNote = MutableStateFlow("")
    val creativeNote: StateFlow<String> = _creativeNote.asStateFlow()

    private val _analysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private val _activeProject = MutableStateFlow<ReelProject?>(null)
    val activeProject: StateFlow<ReelProject?> = _activeProject.asStateFlow()

    private val _selectedShotIndex = MutableStateFlow(0)
    val selectedShotIndex: StateFlow<Int> = _selectedShotIndex.asStateFlow()

    private val _playheadSec = MutableStateFlow(0.0)
    val playheadSec: StateFlow<Double> = _playheadSec.asStateFlow()

    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()

    private val _ghostOpacity = MutableStateFlow(0.42f)
    val ghostOpacity: StateFlow<Float> = _ghostOpacity.asStateFlow()

    private val _saveStatus = MutableStateFlow("Saved")
    val saveStatus: StateFlow<String> = _saveStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _refThumbnails = MutableStateFlow<Map<Int, Bitmap>>(emptyMap())
    val refThumbnails: StateFlow<Map<Int, Bitmap>> = _refThumbnails.asStateFlow()

    private val undoStack = ArrayDeque<ReelProject>()
    private val redoStack = ArrayDeque<ReelProject>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var autosaveJob: Job? = null
    private var playbackJob: Job? = null
    private var analysisJob: Job? = null

    fun onSharedTextReceived(sharedText: String) {
        if (sharedText.isBlank()) return
        val result = ReelUrlValidator.validate(sharedText)
        when (result) {
            is UrlValidationResult.Valid -> {
                _urlInput.value = result.normalizedUrl
                _urlError.value = null
                _snackbarMessage.value = "Loaded shared ${result.platform.label} link"
            }
            is UrlValidationResult.Invalid -> {
                _urlInput.value = sharedText.trim()
                _urlError.value = result.reason
            }
        }
    }

    fun updateUrlInput(value: String) {
        _urlInput.value = value
        if (_urlError.value != null) _urlError.value = null
    }

    fun updateCreativeNote(value: String) {
        _creativeNote.value = value.take(240)
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun analyzeUrl() {
        val validation = ReelUrlValidator.validate(_urlInput.value)
        when (validation) {
            is UrlValidationResult.Invalid -> {
                _urlError.value = validation.reason
            }
            is UrlValidationResult.Valid -> {
                _urlError.value = null
                runAnalysis(AnalysisRequest.UrlRequest(validation.normalizedUrl, _creativeNote.value.trim()))
            }
        }
    }

    fun analyzeLocalVideo(context: Context, uri: Uri, displayTitle: String) {
        val appContext = context.applicationContext
        runAnalysis(
            AnalysisRequest.LocalVideoRequest(
                uriString = uri.toString(),
                displayTitle = displayTitle.ifBlank { "Device Video" },
                creativeNote = _creativeNote.value.trim()
            ),
            appContext = appContext
        )
    }

    fun retryAnalysis(context: Context, request: AnalysisRequest) {
        runAnalysis(request, appContext = context.applicationContext)
    }

    private fun runAnalysis(request: AnalysisRequest, appContext: Context? = null) {
        analysisJob?.cancel()
        _route.value = StudioRoute.Analyzing
        _analysisState.value = AnalysisUiState.Running(
            stage = AnalysisStage.VALIDATING,
            statusMessage = "Validating input..."
        )
        analysisJob = viewModelScope.launch {
            val result = when (request) {
                is AnalysisRequest.UrlRequest -> {
                    val validation = ReelUrlValidator.validate(request.url)
                    val platform = (validation as? UrlValidationResult.Valid)?.platform
                        ?: com.example.model.SourcePlatform.OTHER
                    analysisRepository.analyzeFromUrl(
                        userId = userId,
                        url = request.url,
                        platform = platform,
                        creativeNote = request.creativeNote
                    ) { stage, msg, preview ->
                        _analysisState.value = AnalysisUiState.Running(stage, msg, preview)
                    }
                }
                is AnalysisRequest.LocalVideoRequest -> {
                    val ctx = appContext ?: run {
                        _analysisState.value = AnalysisUiState.Error("Missing Android context.", request)
                        return@launch
                    }
                    analysisRepository.analyzeFromLocalVideo(
                        context = ctx,
                        userId = userId,
                        uriString = request.uriString,
                        displayTitle = request.displayTitle,
                        creativeNote = request.creativeNote
                    ) { stage, msg, preview ->
                        _analysisState.value = AnalysisUiState.Running(stage, msg, preview)
                    }
                }
            }

            result.fold(
                onSuccess = { blueprint ->
                    _analysisState.value = AnalysisUiState.Running(
                        AnalysisStage.BUILDING,
                        "Saving blueprint to cloud workspace..."
                    )
                    val saved = projectRepository.createProject(blueprint)
                    saved.fold(
                        onSuccess = { persisted ->
                            _urlInput.value = ""
                            _creativeNote.value = ""
                            openProject(persisted, appContext)
                            _analysisState.value = AnalysisUiState.Idle
                        },
                        onFailure = { saveErr ->
                            _analysisState.value = AnalysisUiState.Error(
                                saveErr.localizedMessage ?: "Blueprint generated, but saving failed.",
                                request
                            )
                        }
                    )
                },
                onFailure = { err ->
                    _analysisState.value = AnalysisUiState.Error(
                        err.localizedMessage ?: "Analysis failed. Please check connection and retry.",
                        request
                    )
                }
            )
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        _analysisState.value = AnalysisUiState.Idle
        _route.value = StudioRoute.Home
    }

    fun openProject(project: ReelProject, context: Context? = null) {
        pausePlayback()
        undoStack.clear()
        redoStack.clear()
        updateHistoryFlags()
        _activeProject.value = project
        _selectedShotIndex.value = 0
        _playheadSec.value = 0.0
        _saveStatus.value = "Synced"
        _refThumbnails.value = emptyMap()
        _route.value = StudioRoute.Editor

        if (context != null && project.sourceUrl.startsWith("content://")) {
            loadLocalReferenceThumbnails(context.applicationContext, project)
        }
    }

    private fun loadLocalReferenceThumbnails(context: Context, project: ReelProject) {
        val uri = runCatching { Uri.parse(project.sourceUrl) }.getOrNull() ?: return
        viewModelScope.launch {
            val map = mutableMapOf<Int, Bitmap>()
            project.shots.forEach { shot ->
                val midSec = shot.startSec + (shot.durationSec * 0.4)
                val bmp = VideoFrameAnalyzer.extractThumbnailAt(context, uri, midSec)
                if (bmp != null) {
                    map[shot.index] = bmp
                    _refThumbnails.value = map.toMap()
                }
            }
        }
    }

    fun navigateTo(target: StudioRoute) {
        if (target != StudioRoute.Editor) pausePlayback()
        if (target == StudioRoute.Editor && _activeProject.value == null) {
            val first = (projectsState.value as? ProjectsUiState.Success)?.projects?.firstOrNull()
            if (first != null) {
                openProject(first)
                return
            } else {
                _snackbarMessage.value = "Analyze a reel link or pick a clip first"
                _route.value = StudioRoute.Home
                return
            }
        }
        _route.value = target
    }

    fun navigateHome() {
        pausePlayback()
        autosaveJob?.cancel()
        _activeProject.value?.let { current ->
            if (current.id.isNotBlank()) {
                viewModelScope.launch { projectRepository.updateProject(current) }
            }
        }
        _route.value = StudioRoute.Home
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val result = projectRepository.deleteProject(projectId)
            result.onSuccess {
                _snackbarMessage.value = "Blueprint deleted"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to delete blueprint"
            }
        }
    }

    fun selectShot(index: Int) {
        val project = _activeProject.value ?: return
        val shot = project.shots.getOrNull(index) ?: return
        _selectedShotIndex.value = index
        _playheadSec.value = shot.startSec
    }

    fun scrubTo(timeSec: Double) {
        val project = _activeProject.value ?: return
        val clamped = timeSec.coerceIn(0.0, project.durationSec.coerceAtLeast(0.5))
        _playheadSec.value = clamped
        val matchingIdx = project.shots.indexOfFirst { clamped >= it.startSec && clamped <= it.endSec }
        if (matchingIdx >= 0 && matchingIdx != _selectedShotIndex.value) {
            _selectedShotIndex.value = matchingIdx
        }
    }

    fun togglePlayback() {
        if (_playing.value) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        val project = _activeProject.value ?: return
        _playing.value = true
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            val tickMs = 50L
            while (_playing.value) {
                delay(tickMs)
                val next = _playheadSec.value + (tickMs / 1000.0)
                if (next >= project.durationSec) {
                    _playheadSec.value = 0.0
                    _selectedShotIndex.value = 0
                } else {
                    scrubTo(next)
                }
            }
        }
    }

    private fun pausePlayback() {
        _playing.value = false
        playbackJob?.cancel()
        playbackJob = null
    }

    fun updateGhostOpacity(opacity: Float) {
        _ghostOpacity.value = opacity.coerceIn(0f, 1f)
    }

    fun updateProjectTitle(title: String) {
        mutateActiveProject(recordUndo = false) { it.copy(title = title.take(120)) }
    }

    fun updateGrade(
        brightness: Double? = null,
        contrast: Double? = null,
        saturation: Double? = null,
        temperature: Double? = null,
        presetName: String? = null
    ) {
        mutateActiveProject(recordUndo = false) { project ->
            project.copy(
                brightness = (brightness ?: project.brightness).coerceIn(-1.0, 1.0),
                contrast = (contrast ?: project.contrast).coerceIn(0.0, 3.0),
                saturation = (saturation ?: project.saturation).coerceIn(0.0, 3.0),
                temperature = (temperature ?: project.temperature).coerceIn(-1.0, 1.0),
                colorGradeName = (presetName ?: project.colorGradeName).take(80)
            )
        }
    }

    fun assignClipToShot(index: Int, uriString: String, label: String) {
        mutateActiveProject(recordUndo = true) { project ->
            val updatedShots = project.shots.mapIndexed { i, shot ->
                if (i == index) {
                    shot.copy(
                        assignedClipUri = uriString.take(500),
                        assignedLabel = label.take(100)
                    )
                } else shot
            }
            project.copy(shots = updatedShots)
        }
        _snackbarMessage.value = "Assigned clip to Shot ${index + 1}"
    }

    fun updateShot(index: Int, transform: (ShotSlot) -> ShotSlot) {
        mutateActiveProject(recordUndo = true) { project ->
            val updatedShots = project.shots.mapIndexed { i, shot ->
                if (i == index) transform(shot) else shot
            }
            project.copy(shots = updatedShots)
        }
    }

    fun cycleTransitionAt(index: Int) {
        val options = listOf("Hard Cut", "Crossfade", "Whip Pan", "Zoom", "Glitch", "Slide", "Spin", "Flash")
        mutateActiveProject(recordUndo = true) { project ->
            val updatedShots = project.shots.mapIndexed { i, shot ->
                if (i == index) {
                    val curIdx = options.indexOfFirst { it.equals(shot.transition, ignoreCase = true) }
                    val next = options[(curIdx + 1) % options.size]
                    shot.copy(transition = next)
                } else shot
            }
            project.copy(shots = updatedShots)
        }
        val shot = _activeProject.value?.shots?.getOrNull(index)
        if (shot != null) _snackbarMessage.value = "Cut ${index + 1} → ${shot.transition}"
    }

    fun addShotSlot() {
        mutateActiveProject(recordUndo = true) { project ->
            if (project.shots.size >= 30) return@mutateActiveProject project
            val start = project.shots.lastOrNull()?.endSec ?: 0.0
            val dur = 2.0
            val newIndex = project.shots.size
            val newShot = ShotSlot(
                index = newIndex,
                startSec = ((start * 100.0).toInt()) / 100.0,
                endSec = (((start + dur) * 100.0).toInt()) / 100.0,
                durationSec = dur,
                transition = "Whip Pan",
                cameraMotion = "Slow Zoom In",
                shotType = "Close-Up",
                subject = "Next scene highlight",
                framing = "Centered 9:16",
                howToShoot = "Match the energy of the previous beat and snap forward."
            )
            val updatedDuration = (start + dur).coerceAtMost(600.0)
            val beats = buildBeats(updatedDuration, project.bpm.toInt())
            project.copy(
                shots = project.shots + newShot,
                durationSec = updatedDuration,
                beatMarkersSec = beats
            )
        }
        _activeProject.value?.shots?.lastIndex?.let {
            _selectedShotIndex.value = it.coerceAtLeast(0)
        }
        _snackbarMessage.value = "Added new shot slot"
    }

    fun removeShotSlot(index: Int) {
        val current = _activeProject.value ?: return
        if (current.shots.size <= 1) {
            _snackbarMessage.value = "Keep at least one shot in the timeline"
            return
        }
        mutateActiveProject(recordUndo = true) { project ->
            var cursor = 0.0
            val reindexed = project.shots
                .filterIndexed { i, _ -> i != index }
                .mapIndexed { newIdx, shot ->
                    val start = ((cursor * 100.0).toInt()) / 100.0
                    val end = (((cursor + shot.durationSec) * 100.0).toInt()) / 100.0
                    cursor += shot.durationSec
                    shot.copy(index = newIdx, startSec = start, endSec = end)
                }
            val updatedDuration = cursor.coerceAtLeast(1.0)
            project.copy(
                shots = reindexed,
                durationSec = updatedDuration,
                beatMarkersSec = buildBeats(updatedDuration, project.bpm.toInt())
            )
        }
        _selectedShotIndex.value = (_selectedShotIndex.value - 1).coerceAtLeast(0)
        _snackbarMessage.value = "Removed shot slot"
    }

    fun updateBpm(bpm: Int) {
        val clamped = bpm.coerceIn(60, 200)
        mutateActiveProject(recordUndo = false) { project ->
            project.copy(
                bpm = clamped.toLong(),
                beatMarkersSec = buildBeats(project.durationSec, clamped)
            )
        }
    }

    fun applyEffectPreset(preset: EffectPreset) {
        if (_activeProject.value == null) {
            val first = (projectsState.value as? ProjectsUiState.Success)?.projects?.firstOrNull()
            if (first != null) {
                _activeProject.value = first
            } else {
                _snackbarMessage.value = "Create or open a blueprint first to apply \"${preset.title}\""
                return
            }
        }
        val shotIdx = _selectedShotIndex.value.coerceAtLeast(0)
        mutateActiveProject(recordUndo = true) { project ->
            val updatedShots = project.shots.mapIndexed { i, shot ->
                if (i == shotIdx) {
                    shot.copy(
                        transition = preset.transitionName ?: shot.transition,
                        cameraMotion = preset.cameraMotion ?: shot.cameraMotion,
                        speedFactor = preset.speedFactor ?: shot.speedFactor,
                        textAnimation = preset.textAnimation ?: shot.textAnimation
                    )
                } else shot
            }
            project.copy(
                colorGradeName = preset.lutName ?: project.colorGradeName,
                brightness = (preset.brightness ?: project.brightness).coerceIn(-1.0, 1.0),
                contrast = (preset.contrast ?: project.contrast).coerceIn(0.0, 3.0),
                saturation = (preset.saturation ?: project.saturation).coerceIn(0.0, 3.0),
                temperature = (preset.temperature ?: project.temperature).coerceIn(-1.0, 1.0),
                shots = updatedShots
            )
        }
        _snackbarMessage.value = "Applied \"${preset.title}\" to Shot ${shotIdx + 1}"
    }

    private fun buildBeats(durationSec: Double, bpm: Int): List<Double> {
        val step = (60.0 / bpm.coerceIn(60, 200)).coerceAtLeast(0.25)
        val out = mutableListOf<Double>()
        var t = 0.0
        while (t <= durationSec && out.size < 180) {
            out.add(((t * 100.0).toInt()) / 100.0)
            t += step
        }
        return out
    }

    fun updateNotes(notes: String) {
        mutateActiveProject(recordUndo = false) { it.copy(notes = notes.take(2000)) }
    }

    fun undo() {
        val current = _activeProject.value ?: return
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(current)
        _activeProject.value = previous
        updateHistoryFlags()
        scheduleAutosave(previous)
    }

    fun redo() {
        val current = _activeProject.value ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(current)
        _activeProject.value = next
        updateHistoryFlags()
        scheduleAutosave(next)
    }

    private fun mutateActiveProject(
        recordUndo: Boolean,
        transform: (ReelProject) -> ReelProject
    ) {
        val current = _activeProject.value ?: return
        if (recordUndo) {
            undoStack.addLast(current)
            if (undoStack.size > 20) undoStack.removeFirst()
            redoStack.clear()
            updateHistoryFlags()
        }
        val transformed = transform(current)
        val recomputed = transformed.copy(matchScore = transformed.computeMatchScore())
        val withJson = recomputed.copy(
            blueprintJson = BlueprintJsonBuilder.buildFormattedJson(recomputed).take(99_000)
        )
        _activeProject.value = withJson
        scheduleAutosave(withJson)
    }

    private fun updateHistoryFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun scheduleAutosave(project: ReelProject) {
        if (project.id.isBlank()) return
        _saveStatus.value = "Saving..."
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(850L)
            val result = projectRepository.updateProject(project)
            _saveStatus.value = if (result.isSuccess) "Synced" else "Save failed"
        }
    }

    fun saveNow() {
        val current = _activeProject.value ?: return
        if (current.id.isBlank()) return
        autosaveJob?.cancel()
        _saveStatus.value = "Saving..."
        viewModelScope.launch {
            val result = projectRepository.updateProject(current)
            result.fold(
                onSuccess = {
                    _saveStatus.value = "Synced"
                    _snackbarMessage.value = "Blueprint saved"
                },
                onFailure = { err ->
                    _saveStatus.value = "Save failed"
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to save"
                }
            )
        }
    }
}
