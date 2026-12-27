package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class ExtractedVideoData(
    val durationSec: Double,
    val width: Int,
    val height: Int,
    val aspectRatio: String,
    val fps: Int,
    val cutTimestampsSec: List<Double>,
    val sampledKeyframes: List<Bitmap>,
    val paletteHexes: List<String>,
    val estimatedBrightness: Double,
    val estimatedContrast: Double,
    val estimatedSaturation: Double,
    val estimatedTemperature: Double
)

object VideoFrameAnalyzer {

    suspend fun analyzeLocalVideo(context: Context, uri: Uri): ExtractedVideoData =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationMs = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 8000L
                val durationSec = (durationMs / 1000.0).coerceIn(1.0, 600.0)

                val rawWidth = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 1080
                val rawHeight = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 1920
                val rotation = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0

                val width = if (rotation == 90 || rotation == 270) rawHeight else rawWidth
                val height = if (rotation == 90 || rotation == 270) rawWidth else rawHeight
                val aspectRatio = computeAspectRatio(width, height)

                val frameCount = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)
                    ?.toIntOrNull()
                val captureFps = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
                    ?.toFloatOrNull()
                val fps = when {
                    captureFps != null && captureFps in 1f..240f -> captureFps.roundToInt()
                    frameCount != null && durationSec > 0.5 -> (frameCount / durationSec).roundToInt().coerceIn(12, 120)
                    else -> 30
                }

                // Sample up to 16 frames across the clip for frame-difference scene cut detection
                val sampleCount = (durationSec * 1.6).roundToInt().coerceIn(6, 16)
                val stepUs = ((durationMs * 1000L) / sampleCount).coerceAtLeast(100_000L)
                val sampledFrames = mutableListOf<Pair<Double, Bitmap>>()

                for (i in 0 until sampleCount) {
                    val timeUs = (i * stepUs).coerceAtMost((durationMs - 100L).coerceAtLeast(0L) * 1000L)
                    val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (frame != null) {
                        val scaled = scaleDownBitmap(frame, maxEdge = 384)
                        if (scaled !== frame) frame.recycle()
                        sampledFrames.add((timeUs / 1_000_000.0) to scaled)
                    }
                }

                val cutTimestamps = detectSceneCuts(sampledFrames, durationSec)
                val colorMetrics = estimateColorMetrics(sampledFrames.map { it.second })

                // Keep up to 4 keyframes for Gemini multimodal analysis (stays well under payload limits)
                val keyframeSelection = selectRepresentativeFrames(sampledFrames.map { it.second }, maxFrames = 4)

                ExtractedVideoData(
                    durationSec = durationSec,
                    width = width,
                    height = height,
                    aspectRatio = aspectRatio,
                    fps = fps,
                    cutTimestampsSec = cutTimestamps,
                    sampledKeyframes = keyframeSelection,
                    paletteHexes = colorMetrics.paletteHexes,
                    estimatedBrightness = colorMetrics.brightness,
                    estimatedContrast = colorMetrics.contrast,
                    estimatedSaturation = colorMetrics.saturation,
                    estimatedTemperature = colorMetrics.temperature
                )
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    suspend fun extractThumbnailAt(context: Context, uri: Uri, timeSec: Double): Bitmap? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val timeUs = (timeSec.coerceAtLeast(0.0) * 1_000_000.0).toLong()
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@withContext null
                val scaled = scaleDownBitmap(frame, maxEdge = 512)
                if (scaled !== frame) frame.recycle()
                scaled
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    private fun detectSceneCuts(frames: List<Pair<Double, Bitmap>>, durationSec: Double): List<Double> {
        if (frames.size < 3) return listOf(0.0, durationSec)
        val cuts = mutableListOf(0.0)
        val diffs = mutableListOf<Pair<Double, Double>>()

        for (i in 1 until frames.size) {
            val diff = computeMeanPixelDiff(frames[i - 1].second, frames[i].second)
            diffs.add(frames[i].first to diff)
        }

        val avgDiff = diffs.map { it.second }.average().coerceAtLeast(1.0)
        val threshold = max(28.0, avgDiff * 1.42)

        for ((timeSec, diff) in diffs) {
            val lastCut = cuts.last()
            if (diff >= threshold && (timeSec - lastCut) >= 0.8 && (durationSec - timeSec) >= 0.6) {
                cuts.add((timeSec * 100.0).roundToInt() / 100.0)
            }
        }

        // Guarantee at least 3 usable segments if clip is >= 4s and very steady
        if (cuts.size < 3 && durationSec >= 4.0) {
            val evenCount = if (durationSec >= 9.0) 4 else 3
            val segment = durationSec / evenCount
            cuts.clear()
            for (i in 0 until evenCount) {
                cuts.add(((i * segment) * 100.0).roundToInt() / 100.0)
            }
        }
        cuts.add((durationSec * 100.0).roundToInt() / 100.0)
        return cuts.distinct().sorted()
    }

    private fun computeMeanPixelDiff(a: Bitmap, b: Bitmap): Double {
        val sampleW = 16
        val sampleH = 16
        var total = 0.0
        val count = sampleW * sampleH
        for (y in 0 until sampleH) {
            val ay = (y * a.height) / sampleH
            val by = (y * b.height) / sampleH
            for (x in 0 until sampleW) {
                val ax = (x * a.width) / sampleW
                val bx = (x * b.width) / sampleW
                val pa = a.getPixel(ax.coerceIn(0, a.width - 1), ay.coerceIn(0, a.height - 1))
                val pb = b.getPixel(bx.coerceIn(0, b.width - 1), by.coerceIn(0, b.height - 1))
                total += abs(Color.red(pa) - Color.red(pb)) +
                    abs(Color.green(pa) - Color.green(pb)) +
                    abs(Color.blue(pa) - Color.blue(pb))
            }
        }
        return total / (count * 3.0)
    }

    private data class ColorMetrics(
        val paletteHexes: List<String>,
        val brightness: Double,
        val contrast: Double,
        val saturation: Double,
        val temperature: Double
    )

    private fun estimateColorMetrics(frames: List<Bitmap>): ColorMetrics {
        if (frames.isEmpty()) {
            return ColorMetrics(
                paletteHexes = listOf("#0E1117", "#22E3C9", "#FFAA33", "#FF4F79"),
                brightness = 0.0,
                contrast = 1.05,
                saturation = 1.1,
                temperature = 0.0
            )
        }

        val buckets = mutableMapOf<Int, Int>()
        var sumLum = 0.0
        var sumLumSq = 0.0
        var sumSat = 0.0
        var sumWarm = 0.0
        var pixelCount = 0
        val hsv = FloatArray(3)

        frames.forEach { bmp ->
            val stepX = max(1, bmp.width / 12)
            val stepY = max(1, bmp.height / 12)
            var y = 0
            while (y < bmp.height) {
                var x = 0
                while (x < bmp.width) {
                    val p = bmp.getPixel(x, y)
                    val r = Color.red(p)
                    val g = Color.green(p)
                    val b = Color.blue(p)

                    val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
                    sumLum += lum
                    sumLumSq += lum * lum
                    Color.RGBToHSV(r, g, b, hsv)
                    sumSat += hsv[1]
                    sumWarm += (r - b) / 255.0
                    pixelCount++

                    // Quantize into 32-step buckets to extract dominant colors
                    val qr = (r / 32) * 32 + 16
                    val qg = (g / 32) * 32 + 16
                    val qb = (b / 32) * 32 + 16
                    val key = Color.rgb(qr.coerceAtMost(255), qg.coerceAtMost(255), qb.coerceAtMost(255))
                    buckets[key] = (buckets[key] ?: 0) + 1
                    x += stepX
                }
                y += stepY
            }
        }

        val n = max(1, pixelCount)
        val meanLum = sumLum / n
        val variance = (sumLumSq / n - meanLum * meanLum).coerceAtLeast(0.0)
        val stdDev = kotlin.math.sqrt(variance)

        val topHexes = buckets.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { "#%06X".format(0xFFFFFF and it.key) }

        return ColorMetrics(
            paletteHexes = topHexes,
            brightness = ((meanLum - 0.5) * 0.6).coerceIn(-0.4, 0.4),
            contrast = (0.75 + stdDev * 1.4).coerceIn(0.7, 1.8),
            saturation = (0.75 + (sumSat / n) * 0.9).coerceIn(0.6, 1.8),
            temperature = ((sumWarm / n) * 0.9).coerceIn(-0.6, 0.6)
        )
    }

    private fun selectRepresentativeFrames(frames: List<Bitmap>, maxFrames: Int): List<Bitmap> {
        if (frames.size <= maxFrames) return frames
        val result = mutableListOf<Bitmap>()
        val step = (frames.size - 1).toDouble() / (maxFrames - 1).coerceAtLeast(1)
        for (i in 0 until maxFrames) {
            val idx = (i * step).roundToInt().coerceIn(0, frames.lastIndex)
            result.add(frames[idx])
        }
        return result
    }

    private fun scaleDownBitmap(source: Bitmap, maxEdge: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = max(w, h)
        if (longest <= maxEdge) return source
        val scale = maxEdge.toFloat() / longest.toFloat()
        val newW = max(1, (w * scale).roundToInt())
        val newH = max(1, (h * scale).roundToInt())
        return Bitmap.createScaledBitmap(source, newW, newH, true)
    }

    private fun computeAspectRatio(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return "9:16"
        val ratio = width.toDouble() / height.toDouble()
        return when {
            ratio in 0.52..0.62 -> "9:16"
            ratio in 0.7..0.85 -> "4:5"
            ratio in 0.95..1.05 -> "1:1"
            ratio in 1.25..1.45 -> "4:3"
            ratio in 1.65..1.9 -> "16:9"
            else -> if (height > width) "9:16" else "16:9"
        }
    }
}
