package fr.turboffmpeg.android.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import fr.turboffmpeg.android.MainActivity
import fr.turboffmpeg.android.R
import fr.turboffmpeg.android.engine.CommandBuilder
import java.io.File
import java.util.concurrent.Executors

/**
 * Exécute les conversions ffmpeg dans un service au premier plan,
 * pour continuer quand l'écran est éteint ou l'application en arrière-plan.
 */
class ConversionService : Service() {

    private val executor = Executors.newSingleThreadExecutor()
    @Volatile
    private var cancelled = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            cancelled = true
            FFmpegKit.cancel()
            return START_NOT_STICKY
        }
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification(getString(R.string.notif_preparing), 0, 0))
        if (!JobBus.running) {
            JobBus.setRunning(true)
            executor.execute { runQueue() }
        }
        return START_NOT_STICKY
    }

    private fun runQueue() {
        var completed = 0
        val exports = ArrayList<Pair<String, android.net.Uri?>>()
        val fullLog = StringBuilder()
        try {
            while (!cancelled) {
                val task = synchronized(JobBus) { JobBus.queue.removeFirstOrNull() } ?: break
                val total = completed + 1 + synchronized(JobBus) { JobBus.queue.size }
                val label = task.label
                JobBus.update(JobState.Running(label, completed + 1, total, 0.0, fullLog.toString()))
                val command = CommandBuilder.toCommandString(task.args)
                fullLog.append("$ ").append(command.replace(Regex("\\s+"), " ")).append("\n")
                val duration = if (task.durationMs > 0) task.durationMs else probeDurationMs(task.args)
                task.outputFile.parentFile?.mkdirs()
                var lastUpdate = 0L
                val session = FFmpegKit.executeAsync(command, { session ->
                    val output = session.output ?: ""
                    fullLog.append(output)
                    if (cancelled || ReturnCode.isCancel(session.returnCode)) {
                        JobBus.update(JobState.Failed(label, getString(R.string.error_cancelled), fullLog.toString()))
                    } else if (ReturnCode.isSuccess(session.returnCode)) {
                        val uri = Storage.export(applicationContext, task.outputFile, task.isAudio)
                        exports += label to uri
                        completed++
                        JobBus.update(JobState.Running(label, completed, total, 1.0, fullLog.toString()))
                    } else {
                        JobBus.update(
                            JobState.Failed(
                                label,
                                explainError(output) ?: getString(R.string.error_ffmpeg),
                                fullLog.toString()
                            )
                        )
                        cancelled = true
                    }
                }, { log -> if (log?.message != null) fullLog.append(log.message) }, { stats ->
                    val now = System.currentTimeMillis()
                    if (duration > 0 && now - lastUpdate > 350) {
                        lastUpdate = now
                        val progress = (stats.time.toDouble() / duration).coerceIn(0.0, 1.0)
                        JobBus.update(
                            JobState.Running(label, completed + 1, total, progress, fullLog.toString())
                        )
                        notifyProgress(label, ((completed + progress) / total * 100).toInt())
                    }
                })
                // Attendre la fin de la session.
                while (!cancelled && session.returnCode == null) {
                    Thread.sleep(120)
                }
                if (cancelled) {
                    FFmpegKit.cancel(session.sessionId)
                    break
                }
            }
            if (!cancelled) {
                if (exports.isEmpty()) {
                    JobBus.update(JobState.Failed("", getString(R.string.error_no_output), fullLog.toString()))
                } else {
                    JobBus.update(JobState.Success(exports, fullLog.toString()))
                }
            }
        } catch (e: Exception) {
            JobBus.update(JobState.Failed("", e.message ?: e.toString(), fullLog.toString()))
        } finally {
            JobBus.setRunning(false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun probeDurationMs(args: List<String>): Long {
        val input = args.indexOf("-i").takeIf { it >= 0 && it + 1 < args.size }?.let { args[it + 1] } ?: return 0L
        return try {
            val session = FFprobeKit.getMediaInformation(input)
            val info = session?.mediaInformation
            val d = info?.duration?.toDoubleOrNull() ?: info?.duration?.toDoubleOrNull() ?: 0.0
            (d * 1000).toLong()
        } catch (e: Exception) {
            0L
        }
    }

    private fun explainError(output: String): String? {
        val o = output.lowercase()
        return when {
            o.contains("no space left") -> getString(R.string.error_space)
            o.contains("permission denied") -> getString(R.string.error_permission)
            o.contains("unknown encoder") -> getString(R.string.error_encoder)
            else -> null
        }
    }

    override fun onDestroy() {
        cancelled = true
        FFmpegKit.cancel()
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String, percent: Int, progress: Int): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancel = PendingIntent.getService(
            this, 1, Intent(this, ConversionService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.turboffmpeg)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .addAction(0, getString(R.string.action_cancel), cancel)
            .apply {
                if (percent > 0) setProgress(100, percent, false)
            }
            .build()
    }

    private fun notifyProgress(label: String, percent: Int) {
        if (percent in 0..100) {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification("$label — $percent %", percent, 100))
        }
    }

    companion object {
        const val ACTION_CANCEL = "fr.turboffmpeg.android.CANCEL"
        private const val CHANNEL_ID = "conversion"
        private const val NOTIFICATION_ID = 42

        fun start(context: Context, tasks: List<JobTask>) {
            synchronized(JobBus) {
                JobBus.queue.clear()
                JobBus.queue.addAll(tasks)
            }
            JobBus.update(JobState.Running(tasks.firstOrNull()?.label ?: "", 0, tasks.size, 0.0, ""))
            val intent = Intent(context, ConversionService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun cancel(context: Context) {
            context.startService(Intent(context, ConversionService::class.java).setAction(ACTION_CANCEL))
        }
    }
}
