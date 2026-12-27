package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class SourcePlatform(val label: String) {
    INSTAGRAM("Instagram Reel"),
    YOUTUBE_SHORTS("YouTube Shorts"),
    TIKTOK("TikTok"),
    LOCAL_VIDEO("Device Video"),
    OTHER("Public Link");

    companion object {
        fun fromRaw(raw: String?): SourcePlatform =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class ProjectStatus(val label: String) {
    DRAFT("Draft"),
    ANALYZING("Analyzing"),
    READY("Ready"),
    EXPORTED("Exported");

    companion object {
        fun fromRaw(raw: String?): ProjectStatus =
            entries.firstOrNull { it.name == raw } ?: READY
    }
}

enum class AnalysisStage(val stepIndex: Int, val label: String, val detail: String) {
    IDLE(0, "Ready", ""),
    VALIDATING(1, "Validating Source", "Checking public link & safety rules"),
    EXTRACTING(2, "Extracting Keyframes", "Detecting cuts, resolution & color palette"),
    ANALYZING(3, "Analyzing with Gemini", "Mapping camera motion, transitions & shot guides"),
    BUILDING(4, "Building Blueprint", "Generating timeline slots, beat grid & JSON")
}

@Keep
@IgnoreExtraProperties
data class ShotSlot(
    val index: Int = 0,
    val startSec: Double = 0.0,
    val endSec: Double = 2.0,
    val durationSec: Double = 2.0,
    val transition: String = "Hard Cut",
    val cameraMotion: String = "Static",
    val shotType: String = "Medium Shot",
    val subject: String = "Primary subject",
    val framing: String = "Centered 9:16",
    val howToShoot: String = "Keep horizon level and hold steady for the duration.",
    val assignedClipUri: String = "",
    val assignedLabel: String = "",
    val overlayText: String = "",
    val textAnimation: String = "Pop",
    val speedFactor: Double = 1.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "index" to index.toLong(),
        "startSec" to startSec.coerceIn(0.0, 600.0),
        "endSec" to endSec.coerceIn(0.0, 600.0),
        "durationSec" to durationSec.coerceIn(0.1, 120.0),
        "transition" to transition.take(60),
        "cameraMotion" to cameraMotion.take(60),
        "shotType" to shotType.take(60),
        "subject" to subject.take(140),
        "framing" to framing.take(140),
        "howToShoot" to howToShoot.take(360),
        "assignedClipUri" to assignedClipUri.take(500),
        "assignedLabel" to assignedLabel.take(100),
        "overlayText" to overlayText.take(140),
        "textAnimation" to textAnimation.take(40),
        "speedFactor" to speedFactor.coerceIn(0.25, 4.0)
    )

    companion object {
        fun fromMap(raw: Map<*, *>): ShotSlot = ShotSlot(
            index = (raw["index"] as? Number)?.toInt() ?: 0,
            startSec = (raw["startSec"] as? Number)?.toDouble() ?: 0.0,
            endSec = (raw["endSec"] as? Number)?.toDouble() ?: 2.0,
            durationSec = (raw["durationSec"] as? Number)?.toDouble() ?: 2.0,
            transition = (raw["transition"] as? String).orEmpty().ifBlank { "Hard Cut" },
            cameraMotion = (raw["cameraMotion"] as? String).orEmpty().ifBlank { "Static" },
            shotType = (raw["shotType"] as? String).orEmpty().ifBlank { "Medium Shot" },
            subject = (raw["subject"] as? String).orEmpty().ifBlank { "Subject" },
            framing = (raw["framing"] as? String).orEmpty().ifBlank { "Centered" },
            howToShoot = (raw["howToShoot"] as? String).orEmpty(),
            assignedClipUri = (raw["assignedClipUri"] as? String).orEmpty(),
            assignedLabel = (raw["assignedLabel"] as? String).orEmpty(),
            overlayText = (raw["overlayText"] as? String).orEmpty(),
            textAnimation = (raw["textAnimation"] as? String).orEmpty().ifBlank { "Pop" },
            speedFactor = (raw["speedFactor"] as? Number)?.toDouble() ?: 1.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ReelProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Reel Blueprint",
    val sourceUrl: String = "",
    val platform: String = SourcePlatform.OTHER.name,
    val status: String = ProjectStatus.READY.name,
    val durationSec: Double = 10.0,
    val aspectRatio: String = "9:16",
    val resolution: String = "1080x1920",
    val fps: Long = 30L,
    val bpm: Long = 120L,
    val summary: String = "",
    val colorGradeName: String = "Neutral Cinema",
    val paletteHexes: List<String> = emptyList(),
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val temperature: Double = 0.0,
    val shots: List<ShotSlot> = emptyList(),
    val beatMarkersSec: List<Double> = emptyList(),
    val blueprintJson: String = "{}",
    val notes: String = "",
    val matchScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val platformEnum: SourcePlatform
        get() = SourcePlatform.fromRaw(platform)

    val statusEnum: ProjectStatus
        get() = ProjectStatus.fromRaw(status)

    fun computeMatchScore(): Long {
        if (shots.isEmpty()) return 0L
        val assignedCount = shots.count { it.assignedClipUri.isNotBlank() }
        return ((assignedCount.toDouble() / shots.size.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
            .toLong()
    }
}

sealed interface ProjectsUiState {
    data object Loading : ProjectsUiState
    data class Success(val projects: List<ReelProject>) : ProjectsUiState
    data class Error(val message: String) : ProjectsUiState
}

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data class Running(
        val stage: AnalysisStage,
        val statusMessage: String,
        val streamedPreview: String = ""
    ) : AnalysisUiState
    data class Error(val message: String, val retrySource: AnalysisRequest) : AnalysisUiState
}

sealed interface AnalysisRequest {
    data class UrlRequest(val url: String, val creativeNote: String = "") : AnalysisRequest
    data class LocalVideoRequest(
        val uriString: String,
        val displayTitle: String,
        val creativeNote: String = ""
    ) : AnalysisRequest
}

sealed interface UrlValidationResult {
    data class Valid(val normalizedUrl: String, val platform: SourcePlatform) : UrlValidationResult
    data class Invalid(val reason: String) : UrlValidationResult
}

object BlueprintJsonBuilder {
    fun buildFormattedJson(project: ReelProject): String {
        val root = JSONObject()
        root.put("schemaVersion", "1.0")
        root.put("engine", "ReelClone Studio Phase 1")
        root.put("title", project.title)
        root.put("source", JSONObject().apply {
            put("platform", project.platform)
            put("url", project.sourceUrl)
            put("aspectRatio", project.aspectRatio)
            put("resolution", project.resolution)
            put("fps", project.fps)
            put("durationSec", round2(project.durationSec))
        })
        root.put("summary", project.summary)
        root.put("colorGrade", JSONObject().apply {
            put("preset", project.colorGradeName)
            put("palette", JSONArray(project.paletteHexes))
            put("brightness", round2(project.brightness))
            put("contrast", round2(project.contrast))
            put("saturation", round2(project.saturation))
            put("temperature", round2(project.temperature))
        })
        root.put("audio", JSONObject().apply {
            put("bpm", project.bpm)
            put("beatMarkersSec", JSONArray(project.beatMarkersSec.map { round2(it) }))
        })
        val shotsArray = JSONArray()
        project.shots.forEach { shot ->
            shotsArray.put(JSONObject().apply {
                put("index", shot.index)
                put("startSec", round2(shot.startSec))
                put("endSec", round2(shot.endSec))
                put("durationSec", round2(shot.durationSec))
                put("transition", shot.transition)
                put("cameraMotion", shot.cameraMotion)
                put("shotType", shot.shotType)
                put("subject", shot.subject)
                put("framing", shot.framing)
                put("howToShoot", shot.howToShoot)
                put("overlayText", shot.overlayText)
                put("textAnimation", shot.textAnimation)
                put("speedFactor", round2(shot.speedFactor))
                put("matchedClip", shot.assignedLabel.ifBlank { null })
            })
        }
        root.put("shots", shotsArray)
        root.put("matchScore", project.matchScore)
        return root.toString(2)
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}

fun formatTimecode(seconds: Double): String {
    val clamped = seconds.coerceAtLeast(0.0)
    val totalHundredths = (clamped * 100.0).roundToInt()
    val mins = totalHundredths / 6000
    val secs = (totalHundredths % 6000) / 100
    val hundredths = totalHundredths % 100
    return "%02d:%02d.%02d".format(mins, secs, hundredths)
}
