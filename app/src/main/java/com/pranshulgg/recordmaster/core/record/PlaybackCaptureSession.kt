package com.pranshulgg.recordmaster.core.record

import android.media.AudioAttributes
import android.media.AudioPlaybackCaptureConfiguration
import android.media.projection.MediaProjection
import android.os.Build
import androidx.annotation.RequiresApi

internal class PlaybackCaptureSession(
    val projection: MediaProjection,
    private val source: PlaybackSource,
    private val apps: PlaybackApps
) {
    var app: PlaybackApp? = null
        private set

    @Volatile
    var invalid = false

    // Called at the audio input boundary, after consent and foreground promotion.
    // The UID is fixed for the session, including after pause or chunk rotation.
    private var configuration: AudioPlaybackCaptureConfiguration? = null

    @RequiresApi(Build.VERSION_CODES.Q)
    fun config(): AudioPlaybackCaptureConfiguration {
        check(!invalid)
        configuration?.let { return it }
        val uid = source.targetUid { packageName ->
            apps.find(packageName)?.takeUnless { it.sharedUid }?.also { app = it }?.uid
        }
        val builder = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
        if (uid != null) builder.addMatchingUid(uid)
        return builder.build().also { configuration = it }
    }

    fun validateTarget(): Boolean = !invalid && (app?.let { selected ->
        apps.find(selected.packageName)?.let { it.uid == selected.uid && !it.sharedUid } == true
    } ?: true)
}
