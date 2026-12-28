package com.example.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.audio.VlogSfxSynthesizer
import com.example.model.ClipSource
import com.example.model.EditorUiState
import com.example.model.MediaKind
import com.example.model.applyDenoiseDspChain
import com.example.model.isSpeechActiveAt
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.min

/**
 * Decodes music, voice-over, and video speech tracks to PCM, applies
 * noise-reduction DSP (high-pass + soft noise gate + dynamic compressor),
 * smooth Auto Audio Ducking, Fade In/Out, and re-encodes to AAC muxed with MP4 video.
 */
object AudioExportProcessor {
    private const val TARGET_SAMPLE_RATE = 44100
    private const val AAC_BIT_RATE = 128_000
    private const val TIMEOUT_US = 10_000L

    fun mixPolishAndMux(
        context: Context,
        videoFile: File,
        state: EditorUiState,
        totalDurationMs: Long,
        outFile: File,
    ): Boolean {
        if (state.isMuted) return false
        val audioTrack = state.audioTrack
        val voTrack = state.voiceOverTrack
        val firstVideoClip = state.clips.firstOrNull {
            it.kind == MediaKind.VIDEO && it.source is ClipSource.DeviceUri
        }
        val videoSourceUri = (firstVideoClip?.source as? ClipSource.DeviceUri)?.uriString?.let { Uri.parse(it) }

        val hasMusic = audioTrack != null && audioTrack.volume > 0.01f
        val hasVo = voTrack != null && voTrack.volume > 0.01f
        val hasVideoAudio = videoSourceUri != null && state.originalVolume > 0.01f
        val hasSfx = state.sfxPlacements.isNotEmpty()
        if (!hasMusic && !hasVo && !hasVideoAudio && !hasSfx) return false

        val totalSamples = ((totalDurationMs.coerceIn(500L, 60_000L) / 1000.0) * TARGET_SAMPLE_RATE).toInt()
        if (totalSamples <= 0) return false

        val polish = state.audioPolish

        // 1. Decode active audio stems into normalized mono FloatArray buffers (-1f..1f)
        val musicPcm = if (hasMusic && audioTrack != null) {
            decodeToMonoFloat(
                context = context,
                uri = Uri.parse(audioTrack.uriString),
                startMs = audioTrack.trimStartMs,
                targetSamples = totalSamples,
            )
        } else null

        val voPcm = if (hasVo && voTrack != null) {
            decodeToMonoFloat(
                context = context,
                uri = Uri.parse(voTrack.uriString),
                startMs = 0L,
                targetSamples = totalSamples,
                offsetMs = voTrack.startOnTimelineMs,
            )
        } else null

        val videoPcm = if (hasVideoAudio && videoSourceUri != null && firstVideoClip != null) {
            decodeToMonoFloat(
                context = context,
                uri = videoSourceUri,
                startMs = firstVideoClip.trimStartMs,
                targetSamples = totalSamples,
            )
        } else null

        if (musicPcm == null && voPcm == null && videoPcm == null && !hasSfx) return false

        // 2. Apply real DSP Noise Reduction (high-pass + noise gate + dynamic compressor)
        if (voPcm != null && polish.voiceOverDenoiseEnabled) {
            applyDenoiseDspChain(
                samples = voPcm,
                sampleRate = TARGET_SAMPLE_RATE,
                highPassCutoffHz = polish.voiceTexture.highPassHz,
            )
        }
        if (videoPcm != null && polish.videoDenoiseEnabled) {
            applyDenoiseDspChain(
                samples = videoPcm,
                sampleRate = TARGET_SAMPLE_RATE,
                highPassCutoffHz = polish.voiceTexture.highPassHz,
            )
        }

        // 3. Mix stems with smooth Auto Audio Ducking and Fade In / Fade Out
        val mixed = FloatArray(totalSamples)
        val fadeSamples = (TARGET_SAMPLE_RATE * 1.2f).toInt().coerceAtLeast(1)
        val musicVol = audioTrack?.volume ?: 0f
        val voVol = voTrack?.volume ?: 0f
        val videoVol = state.originalVolume
        var smoothedDuck = 1f
        val speechStepSamples = TARGET_SAMPLE_RATE / 25 // update envelope ~25Hz

        val hasAnySpeechStem = voPcm != null || videoPcm != null
        var targetDuck = 1f

        for (i in 0 until totalSamples) {
            if (polish.autoDuckEnabled && musicPcm != null && hasAnySpeechStem && i % speechStepSamples == 0) {
                val timeMs = (i * 1000L) / TARGET_SAMPLE_RATE
                val speechEnergy = maxOf(
                    voPcm?.let { peakWindow(it, i, speechStepSamples) } ?: 0f,
                    videoPcm?.let { peakWindow(it, i, speechStepSamples) } ?: 0f,
                )
                val activeByEnvelope = speechEnergy >= 0.04f
                val activeByModel = isSpeechActiveAt(
                    playheadMs = timeMs,
                    voiceOver = voTrack,
                    hasVideoSpeechClip = firstVideoClip != null && voTrack == null,
                    totalDurationMs = totalDurationMs,
                )
                targetDuck = if (activeByEnvelope || (voPcm == null && videoPcm == null && activeByModel)) {
                    polish.duckLevel.coerceIn(0.10f, 0.45f)
                } else {
                    1f
                }
            }
            // Smooth duck transition (~100ms attack, ~250ms release)
            val coeff = if (targetDuck < smoothedDuck) 0.0022f else 0.0008f
            smoothedDuck += (targetDuck - smoothedDuck) * coeff

            var sum = 0f
            if (musicPcm != null && audioTrack != null) {
                var fade = 1f
                if (audioTrack.fadeIn && i < fadeSamples) {
                    fade *= i.toFloat() / fadeSamples.toFloat()
                }
                if (audioTrack.fadeOut && i > totalSamples - fadeSamples) {
                    fade *= (totalSamples - i).toFloat() / fadeSamples.toFloat()
                }
                sum += musicPcm[i] * musicVol * fade * smoothedDuck
            }
            if (voPcm != null) {
                sum += voPcm[i] * voVol
            }
            if (videoPcm != null) {
                sum += videoPcm[i] * videoVol
            }
            mixed[i] = sum.coerceIn(-0.98f, 0.98f)
        }

        if (hasSfx) {
            VlogSfxSynthesizer.mixSfxIntoPcm(
                target = mixed,
                placements = state.sfxPlacements,
                sampleRate = TARGET_SAMPLE_RATE,
            )
        }

        // 4. Convert to 16-bit PCM bytes & encode AAC alongside video track
        val pcmBytes = ByteArray(totalSamples * 2)
        val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in mixed) {
            val v = (s * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            bb.putShort(v)
        }

        return encodeAndMuxAac(
            videoFile = videoFile,
            pcmBytes = pcmBytes,
            sampleRate = TARGET_SAMPLE_RATE,
            outFile = outFile,
        )
    }

    private fun peakWindow(buf: FloatArray, start: Int, len: Int): Float {
        var peak = 0f
        val end = min(buf.size, start + len)
        var i = start
        while (i < end) {
            val a = abs(buf[i])
            if (a > peak) peak = a
            i += 4
        }
        return peak
    }

    private fun decodeToMonoFloat(
        context: Context,
        uri: Uri,
        startMs: Long,
        targetSamples: Int,
        offsetMs: Long = 0L,
    ): FloatArray? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            var audioIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")) {
                    audioIdx = i
                    format = f
                    break
                }
            }
            if (audioIdx < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else TARGET_SAMPLE_RATE
            val srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1

            extractor.selectTrack(audioIdx)
            if (startMs > 0L) {
                extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            decoder = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val out = FloatArray(targetSamples)
            var writePos = ((offsetMs.coerceAtLeast(0L) / 1000.0) * TARGET_SAMPLE_RATE).toInt()
            var inputDone = false
            var outputDone = false
            val info = MediaCodec.BufferInfo()
            var ratePhase = 0.0
            val rateRatio = srcRate.toDouble() / TARGET_SAMPLE_RATE.toDouble()

            while (!outputDone && writePos < targetSamples) {
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(info, TIMEOUT_US)
                if (outIdx >= 0) {
                    val outBuf = decoder.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val frameCount = shortBuf.remaining() / srcChannels
                        val mono = FloatArray(frameCount)
                        for (f in 0 until frameCount) {
                            var acc = 0f
                            for (c in 0 until srcChannels) {
                                acc += shortBuf.get().toFloat() / 32768f
                            }
                            mono[f] = acc / srcChannels
                        }
                        while (ratePhase < mono.size && writePos < targetSamples) {
                            out[writePos++] = mono[ratePhase.toInt()]
                            ratePhase += rateRatio
                        }
                        ratePhase -= mono.size.toDouble()
                        if (ratePhase < 0.0) ratePhase = 0.0
                    }
                    decoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    break
                }
            }
            if (writePos == 0) null else out
        } catch (_: Exception) {
            null
        } finally {
            try { decoder?.stop() } catch (_: Exception) {}
            try { decoder?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private fun encodeAndMuxAac(
        videoFile: File,
        pcmBytes: ByteArray,
        sampleRate: Int,
        outFile: File,
    ): Boolean {
        val videoExtractor = MediaExtractor()
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        return try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            var vTrack = -1
            for (i in 0 until videoExtractor.trackCount) {
                val m = videoExtractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                if (m.startsWith("video/")) {
                    vTrack = i
                    break
                }
            }
            if (vTrack < 0) return false
            videoExtractor.selectTrack(vTrack)
            val vFormat = videoExtractor.getTrackFormat(vTrack)

            val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, AAC_BIT_RATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outV = muxer.addTrack(vFormat)
            var outA = -1
            var muxerStarted = false

            val info = MediaCodec.BufferInfo()
            var readOffset = 0
            var inputDone = false
            var outputDone = false
            val maxChunk = 4096

            val aacChunks = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            var outputAudioFormat: MediaFormat? = null

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val remaining = pcmBytes.size - readOffset
                            if (remaining <= 0) {
                                val ptsUs = (readOffset / 2L) * 1_000_000L / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val toWrite = min(remaining, min(maxChunk, inBuf.remaining()))
                                inBuf.put(pcmBytes, readOffset, toWrite)
                                val ptsUs = (readOffset / 2L) * 1_000_000L / sampleRate
                                encoder.queueInputBuffer(inIdx, 0, toWrite, ptsUs, 0)
                                readOffset += toWrite
                            }
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(info, TIMEOUT_US)
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    outputAudioFormat = encoder.outputFormat
                } else if (outIdx >= 0) {
                    val outBuf = encoder.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        val copy = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        outBuf.get(copy)
                        val copyInfo = MediaCodec.BufferInfo().apply {
                            set(0, copy.size, info.presentationTimeUs, info.flags)
                        }
                        aacChunks.add(copy to copyInfo)
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                }
            }

            if (outputAudioFormat == null || aacChunks.isEmpty()) return false
            outA = muxer.addTrack(outputAudioFormat)
            muxer.start()
            muxerStarted = true

            // Write video track
            val vBuf = ByteBuffer.allocate(512 * 1024)
            val vInfo = MediaCodec.BufferInfo()
            while (true) {
                val sz = videoExtractor.readSampleData(vBuf, 0)
                if (sz < 0) break
                vInfo.set(0, sz, videoExtractor.sampleTime, videoExtractor.sampleFlags)
                muxer.writeSampleData(outV, vBuf, vInfo)
                videoExtractor.advance()
            }

            // Write polished AAC audio track
            for ((bytes, aInfo) in aacChunks) {
                muxer.writeSampleData(outA, ByteBuffer.wrap(bytes), aInfo)
            }

            if (muxerStarted) muxer.stop()
            muxer.release()
            muxer = null
            true
        } catch (_: Exception) {
            outFile.delete()
            false
        } finally {
            try { encoder?.stop() } catch (_: Exception) {}
            try { encoder?.release() } catch (_: Exception) {}
            try { videoExtractor.release() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }
}
