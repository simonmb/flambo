package com.pranshulgg.recordmaster

import com.pranshulgg.recordmaster.core.audio.WavAudio
import com.pranshulgg.recordmaster.core.editor.WaveformPeaks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream

/** Pure JVM checks for editor waveform peak extraction. */
class WaveformPeaksTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun peaksReflectPerBarAmplitude() {
        val frames = ShortArray(1_000) { index ->
            if (index < 500) 16_000.toShort() else 4_000.toShort()
        }
        val peaks = WaveformPeaks.fromWav(wav(frames), 2)

        assertEquals(2, peaks.size)
        assertTrue(peaks[0] > 0.4f)
        assertTrue(peaks[1] < 0.2f)
    }

    @Test
    fun keepsAnEarlyPeakWhenItsBarSpansMultipleReads() {
        val frames = ShortArray(20_000)
        frames[2] = Short.MIN_VALUE
        frames[frames.lastIndex] = 8192

        val peaks = WaveformPeaks.fromWav(wav(frames), 4)

        assertEquals(listOf(1f, 0f, 0f, 0.25f), peaks.toList())
    }

    @Test
    fun decoderTimestampsKeepPeaksOnTheCorrectSideOfABoundary() {
        val timeline = WaveformPeaks.Timeline(4_000_000L, 4)
        timeline.add(3_999_999L, 0.6f)
        timeline.add(999_999L, 0.4f)
        timeline.add(1_000_000L, 0.2f)
        timeline.add(3_100_000L, 0.1f)
        timeline.add(4_000_000L, 1f)
        timeline.add(-1L, 1f)

        assertEquals(listOf(0.4f, 0.2f, 0f, 0.6f), timeline.peaks.toList())
    }

    private fun wav(frames: ShortArray): File {
        val file = temporaryFolder.newFile("peaks.wav")
        file.writeBytes(ByteArray(44))
        FileOutputStream(file, true).use { output ->
            for (sample in frames) {
                val value = sample.toInt() and 0xFFFF
                output.write(value and 0xFF)
                output.write((value shr 8) and 0xFF)
            }
        }
        WavAudio.writeHeader(file, frames.size * 2L, 1_000, 1)
        return file
    }
}
