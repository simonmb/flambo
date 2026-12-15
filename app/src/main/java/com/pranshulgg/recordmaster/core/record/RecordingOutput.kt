package com.pranshulgg.recordmaster.core.record

import com.pranshulgg.recordmaster.core.audio.WavAudio
import java.io.File

internal data class RecordingOutput(val file: File, val recoveredAsWav: Boolean = false) {
    companion object {
        fun encode(
            pcm: File,
            target: File,
            recoverAsWav: Boolean,
            encoder: (File, File) -> Boolean
        ): RecordingOutput? {
            if (runCatching { encoder(pcm, target) }.getOrDefault(false) && target.length() > 0) {
                return RecordingOutput(target)
            }
            runCatching { target.delete() }
            if (recoverAsWav && (WavAudio.inspect(pcm)?.dataBytes ?: 0L) > 0L) {
                return RecordingOutput(pcm, recoveredAsWav = true)
            }
            return null
        }
    }
}
