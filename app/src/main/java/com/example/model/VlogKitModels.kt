package com.example.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class VlogSfxType(
    val label: String,
    val emoji: String,
    val durationMs: Long,
) {
    CAMERA_SHUTTER("Shutter", "📸", 280L),
    WHOOSH("Whoosh", "💨", 420L),
    POP_BUBBLE("Pop", "🫧", 160L),
    SOFT_DING("Ding", "🔔", 650L),
    CINEMATIC_BOOM("Boom", "💥", 1100L),
}

data class SfxPlacement(
    val id: String = UUID.randomUUID().toString(),
    val type: VlogSfxType,
    val startMs: Long,
)

enum class PlatformExportPreset(
    val title: String,
    val badge: String,
    val subtitle: String,
    val aspectRatio: AspectRatioPreset,
    val width: Int,
    val height: Int,
) {
    YOUTUBE_VLOG(
        title = "YouTube Vlog",
        badge = "16:9 • 1080p",
        subtitle = "Landscape widescreen for YouTube uploads",
        aspectRatio = AspectRatioPreset.RATIO_16_9,
        width = 1920,
        height = 1080,
    ),
    REELS_SHORTS(
        title = "Reels / Shorts",
        badge = "9:16 • 1080p",
        subtitle = "Crisp vertical full-screen for Reels & Shorts",
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        width = 1080,
        height = 1920,
    ),
    FACEBOOK_FEED(
        title = "Facebook / Feed",
        badge = "4:5 • 1080p",
        subtitle = "Tall feed portrait for maximum thumb-stop",
        aspectRatio = AspectRatioPreset.RATIO_4_5,
        width = 1080,
        height = 1350,
    ),
}

object VlogKitDefaults {
    val chapterCards = listOf("MORNING", "LUNCH TIME", "EVENING", "UPDATE", "WRAP UP")

    fun formatDateStamp(dayNumber: Int = 1, now: Date = Date()): String {
        val dayStr = dayNumber.coerceIn(1, 999).toString().padStart(2, '0')
        val datePart = SimpleDateFormat("dd MMM", Locale.getDefault()).format(now).uppercase(Locale.getDefault())
        val timePart = SimpleDateFormat("h:mm a", Locale.getDefault()).format(now).uppercase(Locale.getDefault())
        return "DAY $dayStr • $datePart • $timePart"
    }
}
