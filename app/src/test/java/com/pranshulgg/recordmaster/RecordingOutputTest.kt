package com.pranshulgg.recordmaster

import com.pranshulgg.recordmaster.core.audio.WavAudio
import com.pranshulgg.recordmaster.core.record.RecordingOutput
import java.io.RandomAccessFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RecordingOutputTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun keepsTheRequestedFormatWhenEncodingSucceeds() {
        val source = wav()
        val target = folder.newFile("recording.m4a")
        val output = RecordingOutput.encode(source, target, recoverAsWav = true) { _, file ->
            file.writeBytes(byteArrayOf(1))
            true
        }

        assertEquals(RecordingOutput(target), output)
        assertTrue(source.exists())
    }

    @Test
    fun retainsCapturedSamplesWhenPlaybackEncodingFails() {
        val source = wav()
        val target = folder.newFile("recording.m4a")
        val output = RecordingOutput.encode(source, target, recoverAsWav = true) { _, file ->
            file.writeBytes(byteArrayOf(1))
            error("Codec failed")
        }

        assertEquals(RecordingOutput(source, recoveredAsWav = true), output)
        assertEquals(3200L, WavAudio.inspect(source)?.dataBytes)
        assertFalse(target.exists())
    }

    @Test
    fun doesNotPublishAnEmptyRecordingOrSilentlyChangeAMicrophoneFormat() {
        val source = wav()
        val target = folder.newFile("recording.m4a")
        assertNull(RecordingOutput.encode(source, target, recoverAsWav = false) { _, _ -> false })

        val empty = folder.newFile("empty.wav")
        WavAudio.writeHeader(empty, 0, 16_000, 1)
        assertNull(RecordingOutput.encode(empty, target, recoverAsWav = true) { _, _ -> true })
        assertFalse(target.exists())
    }

    private fun wav() = folder.newFile("source.wav").apply {
        RandomAccessFile(this, "rw").use { it.setLength(44 + 3200L) }
        WavAudio.writeHeader(this, 3200, 16_000, 1)
    }
}
