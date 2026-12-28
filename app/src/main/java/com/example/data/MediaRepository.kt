package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.model.AudioTrack
import com.example.model.ClipSource
import com.example.model.CollageSlot
import com.example.model.MediaKind
import com.example.model.StickerCategory
import com.example.model.VideoClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sin

data class SampleMediaItem(
    val id: String,
    val title: String,
    val resId: Int,
    val defaultDurationMs: Long,
    val tag: String,
)

data class StickerAsset(
    val id: String,
    val symbol: String,
    val caption: String,
    val accentArgb: Long,
    val category: StickerCategory,
    val isBadgeStyle: Boolean = false,
)

object StudioCatalog {
    val sampleMedia = listOf(
        SampleMediaItem(
            id = "sample_neon",
            title = "Neon Tokyo",
            resId = R.drawable.img_sample_neon_city_1798369224880,
            defaultDurationMs = 4500L,
            tag = "Night",
        ),
        SampleMediaItem(
            id = "sample_coast",
            title = "Golden Coast",
            resId = R.drawable.img_sample_golden_coast_1798369224835,
            defaultDurationMs = 4500L,
            tag = "Aerial",
        ),
        SampleMediaItem(
            id = "sample_alpine",
            title = "Alpine Peak",
            resId = R.drawable.img_sample_mountain_hike_1798369224927,
            defaultDurationMs = 4000L,
            tag = "Sunrise",
        ),
        SampleMediaItem(
            id = "sample_latte",
            title = "Cafe Pour",
            resId = R.drawable.img_sample_coffee_latte_1798369224861,
            defaultDurationMs = 3500L,
            tag = "Moody",
        ),
    )

    val stickers = listOf(
        // Emojis
        StickerAsset("em_fire", "🔥", "", 0xFFFF4D6D, StickerCategory.EMOJIS),
        StickerAsset("em_heart", "❤️", "", 0xFFFF3B5C, StickerCategory.EMOJIS),
        StickerAsset("em_laugh", "😂", "", 0xFFFFD60A, StickerCategory.EMOJIS),
        StickerAsset("em_star", "🤩", "", 0xFFFFB703, StickerCategory.EMOJIS),
        StickerAsset("em_cool", "😎", "", 0xFF00E5FF, StickerCategory.EMOJIS),
        StickerAsset("em_party", "🎉", "", 0xFF9B72FF, StickerCategory.EMOJIS),
        StickerAsset("em_100", "💯", "", 0xFFFF4D6D, StickerCategory.EMOJIS),
        StickerAsset("em_music", "🎵", "", 0xFF2CE59B, StickerCategory.EMOJIS),
        StickerAsset("em_cam", "📸", "", 0xFF38BDF8, StickerCategory.EMOJIS),
        StickerAsset("em_crown", "👑", "", 0xFFFFB703, StickerCategory.EMOJIS),

        // Reactions
        StickerAsset("rx_omg", "😮", "OMG!", 0xFFFFB703, StickerCategory.REACTIONS, isBadgeStyle = true),
        StickerAsset("rx_wow", "✨", "WOW", 0xFF00E5FF, StickerCategory.REACTIONS, isBadgeStyle = true),
        StickerAsset("rx_epic", "🔥", "EPIC", 0xFFFF4D6D, StickerCategory.REACTIONS, isBadgeStyle = true),
        StickerAsset("rx_like", "👍", "LIKE", 0xFF38BDF8, StickerCategory.REACTIONS, isBadgeStyle = true),
        StickerAsset("rx_boom", "💥", "BOOM", 0xFFFF6B35, StickerCategory.REACTIONS, isBadgeStyle = true),
        StickerAsset("rx_10", "⭐", "10/10", 0xFF2CE59B, StickerCategory.REACTIONS, isBadgeStyle = true),
        StickerAsset("rx_yay", "🙌", "YAY!", 0xFF9B72FF, StickerCategory.REACTIONS, isBadgeStyle = true),
        StickerAsset("rx_hot", "🌶️", "HOT", 0xFFFF3B30, StickerCategory.REACTIONS, isBadgeStyle = true),

        // Arrows / Callouts
        StickerAsset("ar_right", "➜", "", 0xFF00E5FF, StickerCategory.ARROWS),
        StickerAsset("ar_up_r", "↗", "", 0xFFFFB703, StickerCategory.ARROWS),
        StickerAsset("ar_down", "⬇", "", 0xFFFF4D6D, StickerCategory.ARROWS),
        StickerAsset("ar_curve", "⤴", "", 0xFF2CE59B, StickerCategory.ARROWS),
        StickerAsset("ar_heavy", "➤", "", 0xFFFFFFFF, StickerCategory.ARROWS),
        StickerAsset("ar_look", "👉", "LOOK", 0xFFFFB703, StickerCategory.ARROWS, isBadgeStyle = true),
        StickerAsset("ar_tap", "👆", "TAP", 0xFF00E5FF, StickerCategory.ARROWS, isBadgeStyle = true),
        StickerAsset("ar_here", "📍", "HERE", 0xFFFF4D6D, StickerCategory.ARROWS, isBadgeStyle = true),

        // Badges
        StickerAsset("bg_rec", "●", "REC", 0xFFFF3B30, StickerCategory.BADGES, isBadgeStyle = true),
        StickerAsset("bg_live", "●", "LIVE", 0xFFFF4D6D, StickerCategory.BADGES, isBadgeStyle = true),
        StickerAsset("bg_4k", "◆", "4K HD", 0xFF00E5FF, StickerCategory.BADGES, isBadgeStyle = true),
        StickerAsset("bg_new", "★", "NEW", 0xFFFFB703, StickerCategory.BADGES, isBadgeStyle = true),
        StickerAsset("bg_pro", "▲", "PRO", 0xFF9B72FF, StickerCategory.BADGES, isBadgeStyle = true),
        StickerAsset("bg_vlog", "🎬", "VLOG", 0xFFFFFFFF, StickerCategory.BADGES, isBadgeStyle = true),
        StickerAsset("bg_vip", "👑", "VIP", 0xFFFFB703, StickerCategory.BADGES, isBadgeStyle = true),
        StickerAsset("bg_top", "🏆", "TOP", 0xFF2CE59B, StickerCategory.BADGES, isBadgeStyle = true),

        // Sparkles / Decorations
        StickerAsset("sp_4pt", "✦", "", 0xFF00E5FF, StickerCategory.SPARKLES),
        StickerAsset("sp_star", "★", "", 0xFFFFB703, StickerCategory.SPARKLES),
        StickerAsset("sp_spark", "✨", "", 0xFFFFFFFF, StickerCategory.SPARKLES),
        StickerAsset("sp_burst", "✺", "", 0xFFFF4D6D, StickerCategory.SPARKLES),
        StickerAsset("sp_bolt", "⚡", "", 0xFFFFD60A, StickerCategory.SPARKLES),
        StickerAsset("sp_dizzy", "💫", "", 0xFF38BDF8, StickerCategory.SPARKLES),
        StickerAsset("sp_dia", "◈", "", 0xFF9B72FF, StickerCategory.SPARKLES),
        StickerAsset("sp_moon", "🌙", "", 0xFFFDE68A, StickerCategory.SPARKLES),
    )

    val collageBorderColors = listOf(
        0xFF0B0D12L,
        0xFFFFFFFFL,
        0xFF00E5FFL,
        0xFFFF4D6DL,
        0xFFFFB703L,
        0xFF9B72FFL,
        0xFF2CE59BL,
    )

    val textColors = listOf(
        0xFFFFFFFFL,
        0xFF00E5FFL,
        0xFFFFB703L,
        0xFFFF4D6DL,
        0xFF2CE59BL,
        0xFF9B72FFL,
        0xFFFF6B35L,
        0xFF0B0D12L,
    )

    val textBgColors = listOf(
        0xCC0B0D12L,
        0xE6FFFFFFL,
        0xDD00E5FFL,
        0xDDFF4D6DL,
        0xDDFFB703L,
        0xDD9B72FFL,
        0xDD2CE59BL,
    )

    val outlineColors = listOf(
        0xFF000000L,
        0xFFFFFFFFL,
        0xFF00E5FFL,
        0xFFFF4D6DL,
        0xFFFFB703L,
    )

    fun defaultClips(): List<VideoClip> = listOf(
        VideoClip(
            title = "Neon Tokyo",
            source = ClipSource.SampleDrawable(
                resId = R.drawable.img_sample_neon_city_1798369224880,
                displayName = "Neon Tokyo",
            ),
            kind = MediaKind.PHOTO,
            sourceDurationMs = 4500L,
            thumbnailResId = R.drawable.img_sample_neon_city_1798369224880,
        ),
        VideoClip(
            title = "Golden Coast",
            source = ClipSource.SampleDrawable(
                resId = R.drawable.img_sample_golden_coast_1798369224835,
                displayName = "Golden Coast",
            ),
            kind = MediaKind.PHOTO,
            sourceDurationMs = 4500L,
            thumbnailResId = R.drawable.img_sample_golden_coast_1798369224835,
        ),
    )

    fun defaultCollageSlots(): List<CollageSlot> = sampleMedia.mapIndexed { idx, item ->
        CollageSlot(
            index = idx,
            source = ClipSource.SampleDrawable(item.resId, item.title),
            kind = MediaKind.PHOTO,
            videoDurationMs = item.defaultDurationMs,
        )
    }
}

class MediaRepository(private val context: Context) {

    suspend fun importVisualMedia(uri: Uri): VideoClip = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        val isVideo = mime.startsWith("video/")
        val name = queryDisplayName(uri) ?: if (isVideo) "Video Clip" else "Photo Clip"
        val durationMs = if (isVideo) {
            extractDurationMs(uri).coerceIn(1000L, 180_000L)
        } else {
            4000L
        }
        VideoClip(
            title = name.substringBeforeLast('.').take(24).ifBlank { if (isVideo) "Clip" else "Photo" },
            source = ClipSource.DeviceUri(uri.toString(), name),
            kind = if (isVideo) MediaKind.VIDEO else MediaKind.PHOTO,
            sourceDurationMs = durationMs,
        )
    }

    suspend fun importAudioTrack(uri: Uri): AudioTrack = withContext(Dispatchers.IO) {
        val name = queryDisplayName(uri) ?: "Custom Audio"
        val durationMs = extractDurationMs(uri).coerceIn(1000L, 600_000L)
        val peaks = generateWaveformPeaks(seed = name.hashCode() xor durationMs.toInt(), count = 64)
        AudioTrack(
            title = name.substringBeforeLast('.').take(28).ifBlank { "Music Track" },
            uriString = uri.toString(),
            sourceDurationMs = durationMs,
            trimStartMs = 0L,
            trimEndMs = durationMs,
            startOnTimelineMs = 0L,
            volume = 0.85f,
            fadeIn = false,
            fadeOut = true,
            waveformPeaks = peaks,
        )
    }

    suspend fun inspectCollageSlot(uri: Uri, slotIndex: Int): CollageSlot = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val isVideo = mime.startsWith("video/")
        val name = queryDisplayName(uri) ?: if (isVideo) "Video" else "Photo"
        val durationMs = if (isVideo) extractDurationMs(uri).coerceIn(1000L, 180_000L) else 6000L
        CollageSlot(
            index = slotIndex,
            source = ClipSource.DeviceUri(uri.toString(), name),
            kind = if (isVideo) MediaKind.VIDEO else MediaKind.PHOTO,
            videoDurationMs = durationMs,
        )
    }

    private fun extractDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: 6000L
        } catch (_: Exception) {
            6000L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun generateWaveformPeaks(seed: Int, count: Int): List<Float> {
        return List(count) { i ->
            val phase = i * 0.37 + (seed % 19) * 0.21
            val envelope = 0.42f + 0.45f * abs(sin(phase)).toFloat()
            val accent = if (i % 7 == 0 || i % 11 == 0) 0.14f else 0f
            (envelope + accent).coerceIn(0.18f, 0.98f)
        }
    }
}
