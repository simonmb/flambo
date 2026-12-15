package com.pranshulgg.recordmaster.core.editor

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import com.pranshulgg.recordmaster.core.audio.WavAudio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs

/** Builds the playback envelope from the file across its entire timeline. */
internal object PlaybackWaveform {
    private const val WAIT_US = 10_000L
    private const val MAX_STALLS = 200

    suspend fun read(file: File, bars: Int): FloatArray = withContext(Dispatchers.IO) {
        if (WavAudio.inspect(file) != null) return@withContext WaveformPeaks.fromWav(file, bars)

        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: error("No audio track")
            val format = extractor.getTrackFormat(track)
            val timeline = WaveformPeaks.Timeline(durationUs(file, format), bars)
            extractor.selectTrack(track)
            val startUs = extractor.sampleTime.coerceAtLeast(0)
            val decoder = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
            try {
                decoder.configure(format, null, null, 0)
                decoder.start()
                var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                check(rate > 0 && channels > 0)
                var floats = false
                val info = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                var stalls = 0
                while (!outputDone && stalls < MAX_STALLS) {
                    ensureActive()
                    var progressed = false
                    if (!inputDone) {
                        val index = decoder.dequeueInputBuffer(0)
                        if (index >= 0) {
                            val input = checkNotNull(decoder.getInputBuffer(index)).apply { clear() }
                            val size = extractor.readSampleData(input, 0)
                            if (size >= 0) {
                                decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            } else {
                                decoder.queueInputBuffer(index, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            }
                            progressed = true
                        }
                    }

                    val index = decoder.dequeueOutputBuffer(info, if (progressed) 0 else WAIT_US)
                    when {
                        index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val output = decoder.outputFormat
                            rate = output.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            channels = output.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            val encoding = if (output.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                output.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            } else AudioFormat.ENCODING_PCM_16BIT
                            check(encoding == AudioFormat.ENCODING_PCM_16BIT ||
                                encoding == AudioFormat.ENCODING_PCM_FLOAT)
                            floats = encoding == AudioFormat.ENCODING_PCM_FLOAT
                            check(rate > 0 && channels > 0)
                            progressed = true
                        }
                        index >= 0 -> {
                            if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                                val pcm = checkNotNull(decoder.getOutputBuffer(index))
                                pcm.position(info.offset)
                                pcm.limit(info.offset + info.size)
                                pcm.order(ByteOrder.nativeOrder())
                                val frameSize = (if (floats) Float.SIZE_BYTES else Short.SIZE_BYTES) * channels
                                val frames = info.size / frameSize
                                for (frame in 0 until frames) {
                                    var peak = 0f
                                    repeat(channels) {
                                        val sample = if (floats) pcm.float else pcm.short / 32_768f
                                        if (sample.isFinite()) peak = maxOf(peak, abs(sample))
                                    }
                                    val timeUs = info.presentationTimeUs - startUs + frame * 1_000_000L / rate
                                    timeline.add(timeUs, peak)
                                }
                            }
                            outputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            decoder.releaseOutputBuffer(index, false)
                            progressed = true
                        }
                    }
                    stalls = if (progressed) 0 else stalls + 1
                }
                check(outputDone) { "Audio decoder stalled" }
                timeline.peaks
            } finally {
                runCatching { decoder.stop() }
                decoder.release()
            }
        } finally {
            extractor.release()
        }
    }

    private fun durationUs(file: File, format: MediaFormat): Long {
        if (format.containsKey(MediaFormat.KEY_DURATION)) {
            val duration = format.getLong(MediaFormat.KEY_DURATION)
            if (duration > 0) return duration
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: error("Audio duration unavailable")
            durationMs * 1_000L
        } finally {
            retriever.release()
        }
    }
}
