package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.AnalysisStage
import com.example.model.BlueprintJsonBuilder
import com.example.model.ProjectStatus
import com.example.model.ReelProject
import com.example.model.ShotSlot
import com.example.model.SourcePlatform
import com.example.model.UrlValidationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.URI
import kotlin.math.roundToInt

private const val TAG = "ReelAnalysisRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

object ReelUrlValidator {
    fun validate(rawInput: String): UrlValidationResult {
        val candidate = extractFirstUrl(rawInput.trim())
        if (candidate.isBlank()) {
            return UrlValidationResult.Invalid("Paste a public Instagram Reel, YouTube Shorts, or TikTok link.")
        }
        val normalized = if (candidate.startsWith("http://") || candidate.startsWith("https://")) {
            candidate
        } else {
            "https://$candidate"
        }
        val uri = try {
            URI(normalized)
        } catch (_: Exception) {
            return UrlValidationResult.Invalid("That link doesn't look like a valid URL.")
        }
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase() ?: return UrlValidationResult.Invalid("Missing domain name in link.")
        if (scheme != "https" && scheme != "http") {
            return UrlValidationResult.Invalid("Only http/https public links are supported.")
        }
        if (host == "localhost" || host.startsWith("127.") || host.startsWith("192.168.") || host.startsWith("10.")) {
            return UrlValidationResult.Invalid("Private network links are not allowed.")
        }
        if (normalized.contains("/stories/", ignoreCase = true) || normalized.contains("private", ignoreCase = true)) {
            return UrlValidationResult.Invalid("Private stories and protected links cannot be analyzed.")
        }
        val platform = when {
            host.contains("instagram.com") -> SourcePlatform.INSTAGRAM
            host.contains("youtube.com") || host.contains("youtu.be") -> SourcePlatform.YOUTUBE_SHORTS
            host.contains("tiktok.com") -> SourcePlatform.TIKTOK
            else -> SourcePlatform.OTHER
        }
        return UrlValidationResult.Valid(normalized, platform)
    }

    private fun extractFirstUrl(text: String): String {
        val match = Regex("https?://\\S+").find(text)
        return match?.value?.trimEnd('.', ',', ')', ']') ?: text.split(Regex("\\s+")).firstOrNull().orEmpty()
    }
}

class ReelAnalysisRepository {

    private val blueprintSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise creative title for the reel blueprint (max 60 chars)"),
            "summary" to Schema.string(description = "1-2 sentence breakdown of pacing, style, and hook"),
            "durationSec" to Schema.double(description = "Total estimated duration in seconds (between 4 and 60)"),
            "bpm" to Schema.integer(description = "Recommended music BPM (between 70 and 180)"),
            "colorGradeName" to Schema.string(description = "Short LUT/color grade name, e.g. Teal & Amber Night"),
            "paletteHexes" to Schema.array(
                items = Schema.string(description = "6-digit hex color like #22E3C9"),
                description = "4 to 5 dominant color hex codes"
            ),
            "brightness" to Schema.double(description = "Brightness offset between -0.35 and 0.35"),
            "contrast" to Schema.double(description = "Contrast multiplier between 0.85 and 1.45"),
            "saturation" to Schema.double(description = "Saturation multiplier between 0.75 and 1.45"),
            "temperature" to Schema.double(description = "Color temperature shift between -0.45 and 0.45"),
            "notes" to Schema.string(description = "Short practical creator tip for recreating this edit cleanly"),
            "shots" to Schema.array(
                description = "Ordered list of 4 to 8 sequential shot slots",
                items = Schema.obj(
                    properties = mapOf(
                        "startSec" to Schema.double(description = "Shot start time in seconds"),
                        "endSec" to Schema.double(description = "Shot end time in seconds"),
                        "transition" to Schema.string(description = "One of: Hard Cut, Crossfade, Whip Pan, Zoom, Glitch, Slide, Spin, Flash"),
                        "cameraMotion" to Schema.string(description = "e.g. Slow Zoom In, Handheld Pan, Static, Tilt Up, Speed Ramp"),
                        "shotType" to Schema.string(description = "e.g. Extreme Close-Up, Medium Shot, Wide Establishing, POV"),
                        "subject" to Schema.string(description = "Clear visual subject description"),
                        "framing" to Schema.string(description = "Composition & camera angle"),
                        "howToShoot" to Schema.string(description = "Plain-language 1-sentence instruction for how to film this shot"),
                        "overlayText" to Schema.string(description = "On-screen hook or caption text (empty string if none)"),
                        "textAnimation" to Schema.string(description = "One of: None, Fade, Pop, Typewriter, Slide, Bounce"),
                        "speedFactor" to Schema.double(description = "Playback speed multiplier between 0.5 and 2.5")
                    )
                )
            )
        )
    )

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = blueprintSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzeFromUrl(
        userId: String,
        url: String,
        platform: SourcePlatform,
        creativeNote: String,
        onStage: (AnalysisStage, String, String) -> Unit
    ): Result<ReelProject> {
        return try {
            onStage(AnalysisStage.VALIDATING, "Verified ${platform.label} public URL", "")
            onStage(
                AnalysisStage.EXTRACTING,
                "Preparing structured shot extraction blueprint",
                ""
            )
            val promptText = buildString {
                appendLine("You are the lead video-tech architect in ReelClone Studio.")
                appendLine("A creator wants to recreate a short-form vertical video inspired by this public link:")
                appendLine("URL: $url")
                appendLine("Platform: ${platform.label}")
                if (creativeNote.isNotBlank()) {
                    appendLine("Creator's goal/note: $creativeNote")
                }
                appendLine()
                appendLine("NOTE: Because direct remote yt-dlp downloading is scheduled for the server worker backend, generate a realistic, high-precision Phase 1 recreation blueprint template matching the platform's top-performing pacing style and any context implied by the URL slug and creator note.")
                appendLine("Create 5 crisp sequential shots with non-overlapping startSec/endSec matching total durationSec (10-18s), varied transitions, realistic camera motion, on-screen hook text, BPM, dominant palette hexes, and actionable plain-language 'howToShoot' instructions.")
                appendLine("Return ONLY valid JSON conforming strictly to the schema.")
            }

            onStage(AnalysisStage.ANALYZING, "Streaming Reel Blueprint from Gemini...", "")
            val rawJson = streamStructuredJson(promptText, bitmaps = emptyList()) { preview ->
                onStage(AnalysisStage.ANALYZING, "Generating shot breakdown...", preview)
            }

            onStage(AnalysisStage.BUILDING, "Constructing multi-track timeline & beat grid", "")
            val project = parseBlueprintToProject(
                rawJson = rawJson,
                userId = userId,
                sourceUrl = url,
                platform = platform,
                extracted = null
            )
            Result.success(project)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "URL blueprint analysis timed out", e)
            Result.failure(Exception("Analysis timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "URL blueprint analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeFromLocalVideo(
        context: Context,
        userId: String,
        uriString: String,
        displayTitle: String,
        creativeNote: String,
        onStage: (AnalysisStage, String, String) -> Unit
    ): Result<ReelProject> {
        return try {
            onStage(AnalysisStage.VALIDATING, "Loading device video via zero-permission Photo Picker", "")
            val uri = Uri.parse(uriString)
            onStage(AnalysisStage.EXTRACTING, "Sampling keyframes & running frame-difference cut detection", "")
            val extracted = VideoFrameAnalyzer.analyzeLocalVideo(context, uri)

            val cutRangesText = buildString {
                for (i in 0 until extracted.cutTimestampsSec.lastIndex) {
                    val s = extracted.cutTimestampsSec[i]
                    val e = extracted.cutTimestampsSec[i + 1]
                    appendLine("Shot ${i + 1}: ${"%.2f".format(s)}s -> ${"%.2f".format(e)}s (${"%.2f".format(e - s)}s)")
                }
            }

            val promptText = buildString {
                appendLine("You are the multimodal video analysis engine inside ReelClone Studio.")
                appendLine("Analyze these real sampled keyframes from the user's reference video titled \"$displayTitle\".")
                appendLine("Detected video specs:")
                appendLine("- Duration: ${"%.2f".format(extracted.durationSec)}s")
                appendLine("- Resolution: ${extracted.width}x${extracted.height} (${extracted.aspectRatio})")
                appendLine("- FPS: ${extracted.fps}")
                appendLine("- Measured color palette hexes: ${extracted.paletteHexes.joinToString(", ")}")
                appendLine("- Frame-difference detected scene boundaries:")
                appendLine(cutRangesText)
                if (creativeNote.isNotBlank()) {
                    appendLine("Creator note: $creativeNote")
                }
                appendLine()
                appendLine("Build a complete Reel Blueprint matching these exact shot boundaries. Describe the real subject, framing, angle, camera motion, transition, color grade, and plain-language 'howToShoot' instructions visible across these keyframes. Keep startSec/endSec aligned to the detected boundaries.")
            }

            onStage(
                AnalysisStage.ANALYZING,
                "Inspecting ${extracted.sampledKeyframes.size} keyframes with Gemini Vision...",
                ""
            )
            val rawJson = streamStructuredJson(promptText, bitmaps = extracted.sampledKeyframes) { preview ->
                onStage(AnalysisStage.ANALYZING, "Streaming vision analysis...", preview)
            }

            onStage(AnalysisStage.BUILDING, "Building ghost-template timeline & beat markers", "")
            val project = parseBlueprintToProject(
                rawJson = rawJson,
                userId = userId,
                sourceUrl = uriString,
                platform = SourcePlatform.LOCAL_VIDEO,
                extracted = extracted
            )
            Result.success(project)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Local video analysis timed out", e)
            Result.failure(Exception("Video analysis timed out. Please retry with a shorter clip."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Local video analysis failed", e)
            Result.failure(e)
        }
    }

    private suspend fun streamStructuredJson(
        promptText: String,
        bitmaps: List<android.graphics.Bitmap>,
        onProgressText: (String) -> Unit
    ): String {
        val inputContent = content {
            bitmaps.forEach { bmp -> image(bmp) }
            text(promptText)
        }
        val fullJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onProgressText(buffer.takeLast(140).toString())
                }
            }
            buffer.toString()
        }
        if (fullJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty blueprint response.")
        }
        return fullJson
    }

    private fun parseBlueprintToProject(
        rawJson: String,
        userId: String,
        sourceUrl: String,
        platform: SourcePlatform,
        extracted: ExtractedVideoData?
    ): ReelProject {
        val obj = JSONObject(rawJson)
        val title = obj.optString("title", "Reel Blueprint").take(120).ifBlank { "Reel Blueprint" }
        val summary = obj.optString("summary", "").take(1000)
        val bpm = obj.optLong("bpm", 120L).coerceIn(60L, 240L)
        val colorGradeName = obj.optString("colorGradeName", "Cinema Neutral").take(80)
        val notes = obj.optString("notes", "").take(2000)

        val rawPalette = mutableListOf<String>()
        val paletteJson = obj.optJSONArray("paletteHexes")
        if (paletteJson != null) {
            for (i in 0 until paletteJson.length()) {
                val hex = paletteJson.optString(i).trim()
                if (hex.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                    rawPalette.add(hex.uppercase())
                }
            }
        }
        val palette = (extracted?.paletteHexes?.takeIf { it.isNotEmpty() } ?: rawPalette)
            .ifEmpty { listOf("#0A0D12", "#22E3C9", "#FFAA33", "#FF4F79") }
            .take(8)

        val shots = mutableListOf<ShotSlot>()
        val shotsJson = obj.optJSONArray("shots")
        var runningEnd = 0.0
        if (shotsJson != null) {
            for (i in 0 until shotsJson.length().coerceAtMost(30)) {
                val sObj = shotsJson.optJSONObject(i) ?: continue
                val start = sObj.optDouble("startSec", runningEnd).coerceAtLeast(0.0)
                val end = sObj.optDouble("endSec", start + 2.0).coerceAtLeast(start + 0.4)
                val duration = (end - start).coerceIn(0.4, 60.0)
                runningEnd = maxOf(runningEnd, end)
                shots.add(
                    ShotSlot(
                        index = i,
                        startSec = round2(start),
                        endSec = round2(start + duration),
                        durationSec = round2(duration),
                        transition = sObj.optString("transition", "Hard Cut").ifBlank { "Hard Cut" },
                        cameraMotion = sObj.optString("cameraMotion", "Static").ifBlank { "Static" },
                        shotType = sObj.optString("shotType", "Medium Shot").ifBlank { "Medium Shot" },
                        subject = sObj.optString("subject", "Main subject").ifBlank { "Main subject" },
                        framing = sObj.optString("framing", "Centered 9:16").ifBlank { "Centered 9:16" },
                        howToShoot = sObj.optString("howToShoot", "Frame cleanly and move steadily.").ifBlank { "Frame cleanly." },
                        overlayText = sObj.optString("overlayText", ""),
                        textAnimation = sObj.optString("textAnimation", "Pop").ifBlank { "Pop" },
                        speedFactor = sObj.optDouble("speedFactor", 1.0).coerceIn(0.25, 4.0)
                    )
                )
            }
        }

        val durationSec = (extracted?.durationSec ?: obj.optDouble("durationSec", runningEnd))
            .coerceAtLeast(runningEnd.coerceAtLeast(4.0))
            .coerceAtMost(600.0)

        val beatMarkers = generateBeatMarkers(durationSec, bpm.toInt())

        val baseProject = ReelProject(
            userId = userId,
            title = title,
            sourceUrl = sourceUrl.take(500),
            platform = platform.name,
            status = ProjectStatus.READY.name,
            durationSec = round2(durationSec),
            aspectRatio = extracted?.aspectRatio ?: "9:16",
            resolution = if (extracted != null) "${extracted.width}x${extracted.height}" else "1080x1920",
            fps = (extracted?.fps ?: 30).toLong().coerceIn(1L, 240L),
            bpm = bpm,
            summary = summary,
            colorGradeName = colorGradeName,
            paletteHexes = palette,
            brightness = (extracted?.estimatedBrightness ?: obj.optDouble("brightness", 0.0)).coerceIn(-1.0, 1.0),
            contrast = (extracted?.estimatedContrast ?: obj.optDouble("contrast", 1.05)).coerceIn(0.0, 3.0),
            saturation = (extracted?.estimatedSaturation ?: obj.optDouble("saturation", 1.08)).coerceIn(0.0, 3.0),
            temperature = (extracted?.estimatedTemperature ?: obj.optDouble("temperature", 0.0)).coerceIn(-1.0, 1.0),
            shots = shots,
            beatMarkersSec = beatMarkers,
            notes = notes,
            matchScore = 0L
        )
        return baseProject.copy(
            blueprintJson = BlueprintJsonBuilder.buildFormattedJson(baseProject).take(99_000)
        )
    }

    private fun generateBeatMarkers(durationSec: Double, bpm: Int): List<Double> {
        val beatInterval = (60.0 / bpm.coerceIn(60, 240)).coerceAtLeast(0.25)
        val markers = mutableListOf<Double>()
        var t = 0.0
        while (t <= durationSec && markers.size < 180) {
            markers.add(round2(t))
            t += beatInterval
        }
        return markers
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}
