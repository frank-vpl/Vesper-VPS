package io.vesper.vps.ssh

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.vesper.vps.MainActivity
import io.vesper.vps.R
import io.vesper.vps.VesperApp
import io.vesper.vps.domain.ConnectionState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect

/** Only runs for user-created sessions. It never silently restarts connections after process death. */
class SessionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observing: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.sessions), NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ssh = (application as VesperApp).ssh
        if (intent?.action == ACTION_STOP) {
            ssh.closeAll(); stopSelf(); return START_NOT_STICKY
        }
        startForeground(ID, notification())
        if (observing == null) observing = scope.launch {
            ssh.sessions.collect { sessions ->
                if (sessions.none { it.state !in setOf(ConnectionState.ERROR, ConnectionState.CLOSED) }) stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, 1, Intent(this, SessionService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.session_notification))
            .setOngoing(true).setContentIntent(open)
            .addAction(0, getString(R.string.disconnect_all), stop).build()
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
    companion object {
        const val ACTION_STOP = "io.vesper.vps.STOP_SESSIONS"
        private const val CHANNEL = "active_ssh"
        private const val ID = 3201
    }
}
