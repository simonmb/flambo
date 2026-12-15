package com.pranshulgg.recordmaster.core.record

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.pranshulgg.recordmaster.MainActivity
import com.pranshulgg.recordmaster.R
import com.pranshulgg.recordmaster.utils.formatMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground notification for an active recording, with Pause/Resume/Save
 * actions. The controller owns the MediaRecorder; this service only mirrors
 * its state.
 */
class RecordingService : Service() {

    companion object {
        const val CHANNEL_ID = "recordmaster_recording"
        const val NOTIF_ID = 1001
        const val ACTION_PAUSE = "com.pranshulgg.recordmaster.action.PAUSE"
        const val ACTION_RESUME = "com.pranshulgg.recordmaster.action.RESUME"
        const val ACTION_STOP = "com.pranshulgg.recordmaster.action.STOP"
        internal const val ACTION_PLAYBACK = "com.pranshulgg.recordmaster.action.PLAYBACK"
        internal const val EXTRA_PROJECTION = "projection"
        internal const val EXTRA_PACKAGE = "package"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ticker: Job? = null

    private val audioManager: AudioManager by lazy {
        getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    private val audioFocusHandler = Handler(Looper.getMainLooper())
    private var focusRequest: AudioFocusRequest? = null
    private var audioFocusHeld = false
    private var playback: PlaybackCaptureSession? = null
    private var packageWatcher: BroadcastReceiver? = null
    private var projectionCallback: MediaProjection.Callback? = null

    /**
     * Audio focus is the interruption signal — no intrusive phone-state
     * permission required. A recorder has no volume to duck, so every loss
     * means "pause the take". Focus gain deliberately does NOT auto-resume:
     * restarting the microphone after a call without an explicit tap could
     * capture a private conversation.
     */
    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                val controller = RecordingController.instance
                val current = controller?.state?.value
                if (current != null && current.isRecording && !current.isPaused) {
                    controller.pause(PauseReason.INTERRUPTION)
                    refreshNow()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> Unit
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAYBACK -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) startPlayback(intent)
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                RecordingController.instance?.pause()
                refreshNow()
                return if (playback == null) START_STICKY else START_NOT_STICKY
            }
            ACTION_RESUME -> {
                RecordingController.instance?.resume()
                refreshNow()
                return if (playback == null) START_STICKY else START_NOT_STICKY
            }
            ACTION_STOP -> {
                val controller = RecordingController.instance
                controller?.stop()
                if (controller?.saving?.value != true) stopSelf()
                else refreshNow()
                return START_NOT_STICKY
            }
        }

        val initialState = RecordingController.instance?.state?.value
            ?: RecordingController.RecorderState(isRecording = true)
        val notification = buildNotification(initialState)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID,
                    notification,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    } else {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE
                    }
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        requestAudioFocus()
        startTicker()
        return START_STICKY
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun startPlayback(intent: Intent) {
        val controller = RecordingController.instance ?: run {
            stopSelf()
            return
        }
        if (!controller.playbackStarting.value || playback != null) return
        val selected = intent.getStringExtra(EXTRA_PACKAGE)
        val source = if (intent.hasExtra(EXTRA_PACKAGE)) PlaybackSource.Single(selected.orEmpty())
            else PlaybackSource.All
        var acquired: MediaProjection? = null
        try {
            val data = checkNotNull(IntentCompat.getParcelableExtra(intent, EXTRA_PROJECTION, Intent::class.java))
            val starting = RecordingController.RecorderState(
                playbackLabel = getString(R.string.playback_starting)
            )
            startForeground(
                NOTIF_ID, buildNotification(starting), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
            val manager = getSystemService(MediaProjectionManager::class.java)
            val projection = checkNotNull(manager.getMediaProjection(Activity.RESULT_OK, data))
            acquired = projection
            val session = PlaybackCaptureSession(projection, source, PlaybackApps(this))
            playback = session
            val callback = object : MediaProjection.Callback() {
                override fun onStop() {
                    controller.interruptPlayback(session, getString(R.string.playback_projection_revoked))
                }
            }
            projection.registerCallback(callback, audioFocusHandler)
            projectionCallback = callback
            if (source is PlaybackSource.Single) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        if (intent.data?.schemeSpecificPart == source.packageName) {
                            controller.interruptPlayback(session, getString(R.string.playback_target_changed))
                        }
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_REPLACED)
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addDataScheme("package")
                }
                ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
                packageWatcher = receiver
            }
            controller.beginPlayback(session, ::stopSelf)
            startTicker()
        } catch (e: RuntimeException) {
            Log.e("RecordingService", "Could not start playback projection", e)
            if (playback == null) acquired?.stop()
            controller.rejectPlaybackStart(getString(R.string.playback_start_error))
            stopSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        packageWatcher?.let { unregisterReceiver(it) }
        playback?.let { session ->
            projectionCallback?.let { session.projection.unregisterCallback(it) }
            RecordingController.instance?.interruptPlayback(session, getString(R.string.playback_stopped))
            session.projection.stop()
        }
        abandonAudioFocus()
        ticker?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun requestAudioFocus() {
        if (audioFocusHeld) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                // A recorder can't duck — make even MAY_DUCK losses visible so
                // we pause instead of capturing another app's audio.
                .setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener(audioFocusChangeListener, audioFocusHandler)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
        }
        audioFocusHeld = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        if (!audioFocusHeld && focusRequest == null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(audioFocusChangeListener)
        }
        focusRequest = null
        audioFocusHeld = false
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.recording_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Ongoing voice recording"
        }
        manager.createNotificationChannel(channel)
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                val controller = RecordingController.instance
                val state = controller?.state?.value
                if (controller?.playbackStarting?.value == true) {
                    delay(250)
                    continue
                }
                if (controller?.saving?.value == true) {
                    notify(savingNotification())
                    delay(1000)
                    continue
                }
                if (state == null || !state.isRecording) {
                    stopSelf()
                    break
                }
                val seconds = state.elapsedMs / 1000L
                Log.d("RecordingService", "Timer tick: ${seconds}s elapsedMs=${state.elapsedMs} paused=${state.isPaused}")
                notify(buildNotification(state))
                delay(1000)
            }
        }
    }

    private fun refreshNow() {
        val controller = RecordingController.instance ?: run {
            stopSelf()
            return
        }
        notify(if (controller.saving.value) savingNotification() else buildNotification(controller.state.value))
    }

    private fun savingNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.recording_saving))
            .setSmallIcon(R.drawable.ic_stat_recording)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    private fun notify(notification: Notification) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIF_ID, notification)
    }

    private fun actionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, RecordingService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(state: RecordingController.RecorderState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val elapsed = state.elapsedMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val isPaused = state.isPaused
        val interrupted = state.pauseReason == PauseReason.INTERRUPTION
        val title = when {
            interrupted -> "Interrupted • "
            isPaused -> "Paused • "
            else -> "Recording • "
        } + formatMillis(elapsed)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(
                state.playbackLabel ?: getString(
                    if (interrupted) R.string.recording_paused_interruption
                    else R.string.recording_notification_text
                )
            )
            .setSmallIcon(R.drawable.ic_stat_recording)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pending)

        if (!state.isRecording) return builder.build()
        if (isPaused) {
            builder.addAction(
                android.R.drawable.ic_media_play,
                "Resume",
                actionIntent(ACTION_RESUME, 2)
            )
        } else {
            builder.addAction(
                android.R.drawable.ic_media_pause,
                "Pause",
                actionIntent(ACTION_PAUSE, 1)
            )
        }
        builder.addAction(
            android.R.drawable.ic_menu_save,
            "Save",
            actionIntent(ACTION_STOP, 3)
        )
        return builder.build()
    }
}
