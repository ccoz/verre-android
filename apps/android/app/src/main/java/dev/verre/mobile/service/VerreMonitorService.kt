package dev.verre.mobile.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dev.verre.mobile.MainActivity
import dev.verre.mobile.R
import dev.verre.mobile.VerreApp
import dev.verre.mobile.data.VerreSessionManager
import java.util.Locale

/**
 * Lightweight foreground service that keeps the Rust WebSocket connected in background when
 * enabled (or while a remote agent task is actively running under Smart Saver), with a silent
 * low-priority notification and one-tap disconnect action.
 */
class VerreMonitorService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_MONITOR) {
            runCatching {
                (application as? VerreApp)?.sessionManager?.pauseFromNotification()
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val hostName = intent?.getStringExtra(EXTRA_HOST_NAME).orEmpty()
        val activeRuns = intent?.getIntExtra(EXTRA_ACTIVE_RUNS, 0) ?: 0
        val isZh = intent?.getBooleanExtra(EXTRA_IS_ZH, isDefaultZh()) ?: isDefaultZh()

        val notification = buildNotification(this, hostName, activeRuns, isZh)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            // Android 12+ may deny FGS start from background; degrade gracefully without crashing.
            stopSelf()
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    companion object {
        private const val NOTIFICATION_ID = 1042
        private const val ACTION_STOP_MONITOR = "dev.verre.mobile.action.STOP_MONITOR"
        private const val EXTRA_HOST_NAME = "extra_host_name"
        private const val EXTRA_ACTIVE_RUNS = "extra_active_runs"
        private const val EXTRA_IS_ZH = "extra_is_zh"

        private fun isDefaultZh(): Boolean =
            Locale.getDefault().language.startsWith("zh", ignoreCase = true)

        private fun buildNotification(
            context: Context,
            hostName: String,
            activeRuns: Int,
            isZh: Boolean,
        ) = run {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val stopIntent = Intent(context, VerreMonitorService::class.java).apply {
                action = ACTION_STOP_MONITOR
            }
            val stopPending = PendingIntent.getService(
                context,
                1,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val title = if (isZh) {
                if (hostName.isNotBlank()) "Verre 已连接 · $hostName" else "Verre 后台连接中"
            } else {
                if (hostName.isNotBlank()) "Verre connected · $hostName" else "Verre background active"
            }
            val body = if (isZh) {
                if (activeRuns > 0) "正在监听 $activeRuns 个运行中/待处理会话"
                else "等待审批请求与任务完成通知"
            } else {
                if (activeRuns > 0) "Monitoring $activeRuns active conversation(s)"
                else "Listening for approvals and completed runs"
            }
            val stopLabel = if (isZh) "暂停后台连接" else "Pause background"

            NotificationCompat.Builder(context, VerreSessionManager.CHANNEL_MONITOR)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setContentIntent(openPending)
                .addAction(0, stopLabel, stopPending)
                .build()
        }

        fun start(context: Context, hostName: String = "", activeRuns: Int = 0, isZh: Boolean = isDefaultZh()) {
            val intent = Intent(context, VerreMonitorService::class.java).apply {
                putExtra(EXTRA_HOST_NAME, hostName)
                putExtra(EXTRA_ACTIVE_RUNS, activeRuns)
                putExtra(EXTRA_IS_ZH, isZh)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun updateIfRunning(context: Context, hostName: String, activeRuns: Int, isZh: Boolean) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification(context, hostName, activeRuns, isZh))
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, VerreMonitorService::class.java)) }
        }
    }
}
