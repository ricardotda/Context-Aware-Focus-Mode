package tech.kissolutions.ricardo.focusmode.device

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import tech.kissolutions.ricardo.focusmode.R

import tech.kissolutions.ricardo.focusmode.domain.DistractionEvent
import tech.kissolutions.ricardo.focusmode.domain.DistractionReason
import tech.kissolutions.ricardo.focusmode.domain.NotificationDispatcher

class AndroidNotificationDispatcher(
    private val context: Context,
) : NotificationDispatcher {
    private val channelId = "focus_distractions"

    init {
        val channel = NotificationChannel(
            channelId,
            "Focus distractions",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts when noise or movement crosses a focus threshold."
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun notifyDistraction(event: DistractionEvent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val reason = when (event.reason) {
            DistractionReason.Noise -> "Noise threshold reached"
            DistractionReason.Movement -> "Movement threshold reached"
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_focus_notification)
            .setContentTitle("Focus session distraction")
            .setContentText(reason)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$reason (${event.value.format()} / ${event.threshold.format()})"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(event.id.hashCode(), notification)
    }

    private fun Float.format(): String = "%.2f".format(this)
}
