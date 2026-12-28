package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudAudioPolish(
    val autoDuckEnabled: Boolean = false,
    val duckLevel: Double = 0.22,
    val videoDenoiseEnabled: Boolean = false,
    val voiceOverDenoiseEnabled: Boolean = false,
    val voiceTexture: String = "NATURAL",
)

@Keep
@IgnoreExtraProperties
data class CloudDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Project",
    val aspectRatio: String = "RATIO_9_16",
    val durationMs: Long = 0L,
    val clipCount: Int = 0,
    val localMediaCount: Int = 0,
    val overlayCount: Int = 0,
    val captionWordCount: Int = 0,
    val filterPreset: String = "NONE",
    val filterIntensity: Double = 1.0,
    val originalVolume: Double = 0.85,
    val muteAudio: Boolean = false,
    val estimatedBpm: Int = 0,
    val audioPolish: CloudAudioPolish = CloudAudioPolish(),
    val clipTitles: List<String> = emptyList(),
    val overlayLabels: List<String> = emptyList(),
    val channelHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
