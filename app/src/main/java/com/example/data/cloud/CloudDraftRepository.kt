package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.model.ClipSource
import com.example.model.EditorUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Manual-only Firestore metadata repository for Spark free tier compliance.
 * - Never auto-saves on a timer.
 * - Never attaches persistent snapshot listeners.
 * - Never uploads raw video/audio binaries or content:// URIs — metadata only.
 */
class CloudDraftRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before saving to the cloud.")
        }
        return uid
    }

    private fun sanitizeDraftId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "draft_${System.currentTimeMillis()}" }
    }

    suspend fun saveDraftToCloud(
        draftId: String,
        title: String,
        state: EditorUiState,
    ): Result<String> {
        val safeId = sanitizeDraftId(draftId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/drafts/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("drafts").document(safeId)
            docPath = docRef.path

            val safeTitle = title.trim().ifBlank { "Untitled Project" }.take(80)
            val localMediaCount = state.clips.count { it.source is ClipSource.DeviceUri } +
                (if (state.audioTrack != null) 1 else 0) +
                (if (state.voiceOverTrack != null) 1 else 0)
            val polishMap = mapOf(
                "autoDuckEnabled" to state.audioPolish.autoDuckEnabled,
                "duckLevel" to state.audioPolish.duckLevel.toDouble().coerceIn(0.10, 0.45),
                "videoDenoiseEnabled" to state.audioPolish.videoDenoiseEnabled,
                "voiceOverDenoiseEnabled" to state.audioPolish.voiceOverDenoiseEnabled,
                "voiceTexture" to state.audioPolish.voiceTexture.name,
            )
            val clipTitles = state.clips.take(30).map { it.title.take(40).ifBlank { "Clip" } }
            val overlayLabels = state.overlays.take(30).map { it.label.take(40).ifBlank { "Overlay" } }
            val safeChannelHandle = state.channelHandle.trim().take(40)

            // One read check only when manually saving so updates preserve immutable createdAt
            val exists = docRef.get().await().exists()
            if (exists) {
                val updatePayload = mapOf(
                    "title" to safeTitle,
                    "aspectRatio" to state.aspectRatio.name,
                    "durationMs" to state.totalDurationMs.coerceIn(0L, 3_600_000L),
                    "clipCount" to state.clips.size.coerceIn(0, 100),
                    "localMediaCount" to localMediaCount.coerceIn(0, 100),
                    "overlayCount" to state.overlays.size.coerceIn(0, 100),
                    "captionWordCount" to state.captions.words.size.coerceIn(0, 2000),
                    "filterPreset" to state.filterPreset.name.take(40),
                    "filterIntensity" to state.filterIntensity.toDouble().coerceIn(0.0, 1.0),
                    "originalVolume" to state.originalVolume.toDouble().coerceIn(0.0, 1.0),
                    "muteAudio" to state.isMuted,
                    "estimatedBpm" to state.estimatedBpm.coerceIn(0, 400),
                    "audioPolish" to polishMap,
                    "clipTitles" to clipTitles,
                    "overlayLabels" to overlayLabels,
                    "channelHandle" to safeChannelHandle,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "aspectRatio" to state.aspectRatio.name,
                    "durationMs" to state.totalDurationMs.coerceIn(0L, 3_600_000L),
                    "clipCount" to state.clips.size.coerceIn(0, 100),
                    "localMediaCount" to localMediaCount.coerceIn(0, 100),
                    "overlayCount" to state.overlays.size.coerceIn(0, 100),
                    "captionWordCount" to state.captions.words.size.coerceIn(0, 2000),
                    "filterPreset" to state.filterPreset.name.take(40),
                    "filterIntensity" to state.filterIntensity.toDouble().coerceIn(0.0, 1.0),
                    "originalVolume" to state.originalVolume.toDouble().coerceIn(0.0, 1.0),
                    "muteAudio" to state.isMuted,
                    "estimatedBpm" to state.estimatedBpm.coerceIn(0, 400),
                    "audioPolish" to polishMap,
                    "clipTitles" to clipTitles,
                    "overlayLabels" to overlayLabels,
                    "channelHandle" to safeChannelHandle,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(createPayload).await()
            }
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchCloudDrafts(): Result<List<CloudDraft>> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/drafts"
        return try {
            val uid = requireUserId()
            val snapshot = db.collection("users")
                .document(uid)
                .collection("drafts")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(25)
                .get()
                .await()
            val items = snapshot.toObjects(
                CloudDraft::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudDraft(draftId: String): Result<Unit> {
        val safeId = sanitizeDraftId(draftId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/drafts/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("drafts").document(safeId)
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
}
