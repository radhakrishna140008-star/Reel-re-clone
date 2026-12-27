package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BlueprintJsonBuilder
import com.example.model.ReelProject
import com.example.model.ShotSlot
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProjectRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your ReelClone blueprints.")

    fun observeProjects(): Flow<List<ReelProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("projects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> doc.toReelProjectSafe() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createProject(project: ReelProject): Result<ReelProject> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users")
                .document(uid)
                .collection("projects")
                .document()
            docPath = docRef.path

            val matchScore = project.computeMatchScore()
            val normalized = project.copy(
                userId = uid,
                title = project.title.trim().ifBlank { "Untitled Reel Blueprint" }.take(120),
                matchScore = matchScore
            )
            val blueprintJson = BlueprintJsonBuilder.buildFormattedJson(normalized).take(99_000)

            val payload = mapOf(
                "userId" to uid,
                "title" to normalized.title,
                "sourceUrl" to normalized.sourceUrl.take(500),
                "platform" to normalized.platform,
                "status" to normalized.status,
                "durationSec" to normalized.durationSec.coerceIn(0.0, 600.0),
                "aspectRatio" to normalized.aspectRatio.take(16).ifBlank { "9:16" },
                "resolution" to normalized.resolution.take(24).ifBlank { "1080x1920" },
                "fps" to normalized.fps.coerceIn(1L, 240L),
                "bpm" to normalized.bpm.coerceIn(0L, 300L),
                "summary" to normalized.summary.take(1000),
                "colorGradeName" to normalized.colorGradeName.take(80),
                "paletteHexes" to normalized.paletteHexes.take(8),
                "brightness" to normalized.brightness.coerceIn(-1.0, 1.0),
                "contrast" to normalized.contrast.coerceIn(0.0, 3.0),
                "saturation" to normalized.saturation.coerceIn(0.0, 3.0),
                "temperature" to normalized.temperature.coerceIn(-1.0, 1.0),
                "shots" to normalized.shots.take(60).map { it.toMap() },
                "beatMarkersSec" to normalized.beatMarkersSec.take(200),
                "blueprintJson" to blueprintJson,
                "notes" to normalized.notes.take(2000),
                "matchScore" to matchScore.coerceIn(0L, 100L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(normalized.copy(id = docRef.id, blueprintJson = blueprintJson))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProject(project: ReelProject): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/${project.id}"
        return try {
            val uid = requireUserId()
            require(project.id.isNotBlank()) { "Project ID cannot be blank for update." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("projects")
                .document(project.id)
            docPath = docRef.path

            val matchScore = project.computeMatchScore()
            val updatedProject = project.copy(
                title = project.title.trim().ifBlank { "Untitled Reel Blueprint" }.take(120),
                matchScore = matchScore
            )
            val blueprintJson = BlueprintJsonBuilder.buildFormattedJson(updatedProject).take(99_000)

            val updates = mapOf(
                "title" to updatedProject.title,
                "status" to updatedProject.status,
                "durationSec" to updatedProject.durationSec.coerceIn(0.0, 600.0),
                "aspectRatio" to updatedProject.aspectRatio.take(16).ifBlank { "9:16" },
                "resolution" to updatedProject.resolution.take(24).ifBlank { "1080x1920" },
                "fps" to updatedProject.fps.coerceIn(1L, 240L),
                "bpm" to updatedProject.bpm.coerceIn(0L, 300L),
                "summary" to updatedProject.summary.take(1000),
                "colorGradeName" to updatedProject.colorGradeName.take(80),
                "paletteHexes" to updatedProject.paletteHexes.take(8),
                "brightness" to updatedProject.brightness.coerceIn(-1.0, 1.0),
                "contrast" to updatedProject.contrast.coerceIn(0.0, 3.0),
                "saturation" to updatedProject.saturation.coerceIn(0.0, 3.0),
                "temperature" to updatedProject.temperature.coerceIn(-1.0, 1.0),
                "shots" to updatedProject.shots.take(60).map { it.toMap() },
                "beatMarkersSec" to updatedProject.beatMarkersSec.take(200),
                "blueprintJson" to blueprintJson,
                "notes" to updatedProject.notes.take(2000),
                "matchScore" to matchScore.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank for delete." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("projects")
                .document(projectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toReelProjectSafe(): ReelProject? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val rawShots = data["shots"] as? List<*> ?: emptyList<Any>()
        val shots = rawShots.mapNotNull { item ->
            (item as? Map<*, *>)?.let { ShotSlot.fromMap(it) }
        }
        val rawPalette = data["paletteHexes"] as? List<*> ?: emptyList<Any>()
        val palette = rawPalette.mapNotNull { it as? String }
        val rawBeats = data["beatMarkersSec"] as? List<*> ?: emptyList<Any>()
        val beats = rawBeats.mapNotNull { (it as? Number)?.toDouble() }

        return ReelProject(
            id = id,
            userId = (data["userId"] as? String).orEmpty(),
            title = (data["title"] as? String).orEmpty().ifBlank { "Untitled Reel Blueprint" },
            sourceUrl = (data["sourceUrl"] as? String).orEmpty(),
            platform = (data["platform"] as? String).orEmpty().ifBlank { "OTHER" },
            status = (data["status"] as? String).orEmpty().ifBlank { "READY" },
            durationSec = (data["durationSec"] as? Number)?.toDouble() ?: 10.0,
            aspectRatio = (data["aspectRatio"] as? String).orEmpty().ifBlank { "9:16" },
            resolution = (data["resolution"] as? String).orEmpty().ifBlank { "1080x1920" },
            fps = (data["fps"] as? Number)?.toLong() ?: 30L,
            bpm = (data["bpm"] as? Number)?.toLong() ?: 120L,
            summary = (data["summary"] as? String).orEmpty(),
            colorGradeName = (data["colorGradeName"] as? String).orEmpty().ifBlank { "Neutral Cinema" },
            paletteHexes = palette,
            brightness = (data["brightness"] as? Number)?.toDouble() ?: 0.0,
            contrast = (data["contrast"] as? Number)?.toDouble() ?: 1.0,
            saturation = (data["saturation"] as? Number)?.toDouble() ?: 1.0,
            temperature = (data["temperature"] as? Number)?.toDouble() ?: 0.0,
            shots = shots,
            beatMarkersSec = beats,
            blueprintJson = (data["blueprintJson"] as? String).orEmpty().ifBlank { "{}" },
            notes = (data["notes"] as? String).orEmpty(),
            matchScore = (data["matchScore"] as? Number)?.toLong() ?: 0L,
            createdAt = data["createdAt"] as? com.google.firebase.Timestamp,
            updatedAt = data["updatedAt"] as? com.google.firebase.Timestamp
        )
    }
}
