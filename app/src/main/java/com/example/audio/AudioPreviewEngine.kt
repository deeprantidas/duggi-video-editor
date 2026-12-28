package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import com.example.model.AudioPolishSettings
import com.example.model.AudioTrack
import com.example.model.VoiceOverTrack
import com.example.model.VoiceTexturePreset
import kotlin.math.min

/**
 * Plays back custom Music and Voice Over tracks synchronized to the editor playhead,
 * applying trim bounds, Fade In/Out, smooth real-time Auto Audio Ducking during speech,
 * and live Android Equalizer Denoise / Voice Texture shaping.
 */
class AudioPreviewEngine(private val context: Context) {
    private var musicPlayer: MediaPlayer? = null
    private var musicUriString: String? = null
    private var musicPrepared: Boolean = false

    private var voicePlayer: MediaPlayer? = null
    private var voiceUriString: String? = null
    private var voicePrepared: Boolean = false
    private var voiceEq: Equalizer? = null

    private var smoothedDuckGain: Float = 1f

    fun sync(
        track: AudioTrack?,
        voiceOver: VoiceOverTrack? = null,
        polish: AudioPolishSettings = AudioPolishSettings(),
        isSpeechActive: Boolean = false,
        playheadMs: Long,
        isPlaying: Boolean,
        isMuted: Boolean,
    ): Boolean {
        // Compute smooth Auto Ducking gain multiplier
        val targetDuck = if (polish.autoDuckEnabled && isSpeechActive) {
            polish.duckLevel.coerceIn(0.10f, 0.50f)
        } else {
            1f
        }
        val lerpRate = if (targetDuck < smoothedDuckGain) 0.28f else 0.14f
        smoothedDuckGain += (targetDuck - smoothedDuckGain) * lerpRate
        if (kotlin.math.abs(targetDuck - smoothedDuckGain) < 0.01f) {
            smoothedDuckGain = targetDuck
        }
        val duckingNow = polish.autoDuckEnabled && isSpeechActive

        syncMusic(track, playheadMs, isPlaying, isMuted, smoothedDuckGain)
        syncVoiceOver(voiceOver, polish, playheadMs, isPlaying, isMuted)
        return duckingNow
    }

    private fun syncMusic(
        track: AudioTrack?,
        playheadMs: Long,
        isPlaying: Boolean,
        isMuted: Boolean,
        duckGain: Float,
    ) {
        if (track == null) {
            releaseMusic()
            return
        }
        if (musicUriString != track.uriString) {
            prepareMusic(track.uriString)
        }
        val player = musicPlayer ?: return
        if (!musicPrepared) return

        val trackStart = track.startOnTimelineMs
        val trackEnd = trackStart + track.durationMs
        val inRange = playheadMs in trackStart until trackEnd

        if (!inRange || !isPlaying) {
            if (player.isPlaying) {
                try { player.pause() } catch (_: Exception) {}
            }
            if (inRange) {
                val targetPos = (track.trimStartMs + (playheadMs - trackStart))
                    .coerceIn(0L, track.sourceDurationMs).toInt()
                if (kotlin.math.abs(player.currentPosition - targetPos) > 200) {
                    try { player.seekTo(targetPos) } catch (_: Exception) {}
                }
            }
            return
        }

        val targetPos = (track.trimStartMs + (playheadMs - trackStart))
            .coerceIn(0L, track.sourceDurationMs).toInt()
        if (!player.isPlaying || kotlin.math.abs(player.currentPosition - targetPos) > 350) {
            try { player.seekTo(targetPos) } catch (_: Exception) {}
        }

        val effVol = (computeEffectiveVolume(track, playheadMs, isMuted) * duckGain).coerceIn(0f, 1f)
        try {
            player.setVolume(effVol, effVol)
            if (!player.isPlaying) player.start()
        } catch (_: Exception) {}
    }

    private fun syncVoiceOver(
        voiceOver: VoiceOverTrack?,
        polish: AudioPolishSettings,
        playheadMs: Long,
        isPlaying: Boolean,
        isMuted: Boolean,
    ) {
        if (voiceOver == null) {
            releaseVoice()
            return
        }
        if (voiceUriString != voiceOver.uriString) {
            prepareVoice(voiceOver.uriString)
        }
        val player = voicePlayer ?: return
        if (!voicePrepared) return

        applyVoiceFx(polish.voiceOverDenoiseEnabled, polish.voiceTexture)

        val voStart = voiceOver.startOnTimelineMs
        val voEnd = voStart + voiceOver.sourceDurationMs
        val inRange = playheadMs in voStart until voEnd

        if (!inRange || !isPlaying) {
            if (player.isPlaying) {
                try { player.pause() } catch (_: Exception) {}
            }
            return
        }

        val targetPos = (playheadMs - voStart).coerceIn(0L, voiceOver.sourceDurationMs).toInt()
        if (!player.isPlaying || kotlin.math.abs(player.currentPosition - targetPos) > 350) {
            try { player.seekTo(targetPos) } catch (_: Exception) {}
        }
        val vol = if (isMuted) 0f else voiceOver.volume.coerceIn(0f, 1f)
        try {
            player.setVolume(vol, vol)
            if (!player.isPlaying) player.start()
        } catch (_: Exception) {}
    }

    private fun applyVoiceFx(denoise: Boolean, texture: VoiceTexturePreset) {
        val eq = voiceEq ?: return
        try {
            val active = denoise || texture != VoiceTexturePreset.NATURAL
            eq.enabled = active
            if (!active) return
            val bands = eq.numberOfBands
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500
            for (b in 0 until bands) {
                val freqHz = eq.getCenterFreq(b.toShort()) / 1000f
                val targetMb = when {
                    denoise && freqHz < 130f -> minMb // Cut low rumble & fan hum
                    freqHz in 180f..400f -> (texture.warmthGainDb * 100f).toInt()
                    freqHz in 1800f..5000f -> (texture.presenceGainDb * 100f).toInt()
                    denoise && freqHz > 8000f -> -450 // Soften high-frequency hiss
                    else -> 0
                }.coerceIn(minMb, maxMb)
                eq.setBandLevel(b.toShort(), targetMb.toShort())
            }
        } catch (_: Exception) {
        }
    }

    private fun computeEffectiveVolume(
        track: AudioTrack,
        playheadMs: Long,
        isMuted: Boolean,
    ): Float {
        if (isMuted || track.volume <= 0f) return 0f
        val localMs = (playheadMs - track.startOnTimelineMs).coerceAtLeast(0L)
        val remainingMs = (track.durationMs - localMs).coerceAtLeast(0L)
        val fadeWindowMs = min(1500L, track.durationMs / 3L).coerceAtLeast(250L)

        var factor = 1f
        if (track.fadeIn && localMs < fadeWindowMs) {
            factor *= (localMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
        }
        if (track.fadeOut && remainingMs < fadeWindowMs) {
            factor *= (remainingMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
        }
        return (track.volume * factor).coerceIn(0f, 1f)
    }

    private fun prepareMusic(uriString: String) {
        releaseMusic()
        musicUriString = uriString
        musicPrepared = false
        try {
            musicPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(context, Uri.parse(uriString))
                setOnPreparedListener { musicPrepared = true }
                setOnErrorListener { _, _, _ -> musicPrepared = false; true }
                prepareAsync()
            }
        } catch (_: Exception) {
            musicUriString = null
            musicPrepared = false
        }
    }

    private fun prepareVoice(uriString: String) {
        releaseVoice()
        voiceUriString = uriString
        voicePrepared = false
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                setDataSource(context, Uri.parse(uriString))
                setOnPreparedListener {
                    voicePrepared = true
                    try {
                        voiceEq = Equalizer(0, it.audioSessionId)
                    } catch (_: Exception) {
                        voiceEq = null
                    }
                }
                setOnErrorListener { _, _, _ -> voicePrepared = false; true }
                prepareAsync()
            }
            voicePlayer = mp
        } catch (_: Exception) {
            voiceUriString = null
            voicePrepared = false
        }
    }

    private fun releaseMusic() {
        try { musicPlayer?.stop() } catch (_: Exception) {}
        try { musicPlayer?.release() } catch (_: Exception) {}
        musicPlayer = null
        musicUriString = null
        musicPrepared = false
    }

    private fun releaseVoice() {
        try { voiceEq?.release() } catch (_: Exception) {}
        voiceEq = null
        try { voicePlayer?.stop() } catch (_: Exception) {}
        try { voicePlayer?.release() } catch (_: Exception) {}
        voicePlayer = null
        voiceUriString = null
        voicePrepared = false
    }

    fun release() {
        releaseMusic()
        releaseVoice()
    }
}
