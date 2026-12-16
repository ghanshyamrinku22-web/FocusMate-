package com.focusmate.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.focusmate.app.FocusMateApplication
import com.focusmate.app.MainActivity
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class FocusSessionService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25).coerceIn(1, 180)
                val enableBlocker = intent.getBooleanExtra(EXTRA_ENABLE_BLOCKER, true)
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE)
                startNewSession(minutes, enableBlocker, taskTitle)
            }
            ACTION_PAUSE -> pauseSession()
            ACTION_RESUME -> resumeSession()
            ACTION_COMPLETE_EARLY -> finishAndRecordSession(completedEarly = true)
            ACTION_STOP -> stopAndResetSession()
        }
        return START_NOT_STICKY
    }

    private fun startNewSession(minutes: Int, enableBlocker: Boolean, taskTitle: String?) {
        FocusSessionStateHolder.updateState {
            it.copy(
                isRunning = true,
                isPaused = false,
                isAppLockEnabled = enableBlocker,
                plannedMinutes = minutes,
                remainingSeconds = minutes * 60,
                startedAtMillis = System.currentTimeMillis(),
                linkedTaskTitle = taskTitle,
                blockedAttemptCount = 0
            )
        }
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(minutes * 60, isPaused = false),
            foregroundType
        )
        launchCountdownLoop()
    }

    private fun pauseSession() {
        timerJob?.cancel()
        FocusSessionStateHolder.updateState { it.copy(isPaused = true) }
        updateNotification()
    }

    private fun resumeSession() {
        val current = FocusSessionStateHolder.state.value
        if (!current.isRunning || !current.isPaused) return
        FocusSessionStateHolder.updateState { it.copy(isPaused = false) }
        updateNotification()
        launchCountdownLoop()
    }

    private fun launchCountdownLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (true) {
                delay(1000L)
                val current = FocusSessionStateHolder.state.value
                if (!current.isRunning || current.isPaused) break

                val nextSeconds = (current.remainingSeconds - 1).coerceAtLeast(0)
                FocusSessionStateHolder.updateState { it.copy(remainingSeconds = nextSeconds) }
                updateNotification()

                if (nextSeconds == 0) {
                    finishAndRecordSession(completedEarly = false)
                    break
                }
            }
        }
    }

    private fun finishAndRecordSession(completedEarly: Boolean) {
        timerJob?.cancel()
        val snapshot = FocusSessionStateHolder.state.value
        val elapsedSeconds = (snapshot.plannedMinutes * 60 - snapshot.remainingSeconds).coerceAtLeast(0)
        val recordedMinutes = if (completedEarly) {
            (elapsedSeconds / 60).coerceAtLeast(1)
        } else {
            snapshot.plannedMinutes
        }

        val app = application as FocusMateApplication
        serviceScope.launch(Dispatchers.IO) {
            app.repository.recordFocusSession(
                plannedMinutes = snapshot.plannedMinutes,
                actualMinutes = recordedMinutes,
                startedAtMillis = snapshot.startedAtMillis,
                linkedTaskTitle = snapshot.linkedTaskTitle,
                blockedAppsCount = if (snapshot.isAppLockEnabled) snapshot.blockedPackages.size else 0
            )
        }

        stopAndResetSession()
    }

    private fun stopAndResetSession() {
        timerJob?.cancel()
        FocusSessionStateHolder.updateState {
            it.copy(
                isRunning = false,
                isPaused = false,
                remainingSeconds = it.plannedMinutes * 60
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification() {
        val state = FocusSessionStateHolder.state.value
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(state.remainingSeconds, state.isPaused))
    }

    private fun buildNotification(remainingSeconds: Int, isPaused: Boolean): Notification {
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (isPaused) "FocusMate Paused" else "FocusMate Focus Active")
            .setContentText("Remaining time: $formatted")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows remaining study session countdown"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "focusmate_focus_timer"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.focusmate.app.action.START"
        const val ACTION_PAUSE = "com.focusmate.app.action.PAUSE"
        const val ACTION_RESUME = "com.focusmate.app.action.RESUME"
        const val ACTION_COMPLETE_EARLY = "com.focusmate.app.action.COMPLETE_EARLY"
        const val ACTION_STOP = "com.focusmate.app.action.STOP"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_ENABLE_BLOCKER = "extra_enable_blocker"
        const val EXTRA_TASK_TITLE = "extra_task_title"
    }
}
