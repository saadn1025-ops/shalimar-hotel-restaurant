package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.NewOrderAlert
import com.example.model.OrderSource

object OrderNotificationHelper {
    private const val CHANNEL_ID = "shalimar_live_orders"
    private const val CHANNEL_NAME = "Live Kitchen & QR Orders"
    private const val CHANNEL_DESC = "Real-time notifications when customers submit table or QR menu orders."

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESC
                    enableVibration(true)
                    enableLights(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Posts a real-time Android heads-up notification for Waiter/Owner when a new order arrives.
     * Falls back cleanly if POST_NOTIFICATIONS was denied (in-app live alert banner still appears).
     */
    fun showNewOrderNotification(context: Context, alert: NewOrderAlert, playChime: Boolean) {
        if (playChime) {
            playAlertChime()
        }
        if (!hasNotificationPermission(context)) return

        ensureChannel(context)
        val sourceTag = if (alert.source == OrderSource.QR_SCAN) "QR Menu" else "Direct Menu"
        val title = "New $sourceTag Order • ${alert.tableNumber}"
        val body = "${alert.orderNumber}: ${alert.itemsSummary} (RS/- ${"%,d".format(alert.totalAmount)})"

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", "waiter")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.orderId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(alert.orderId.hashCode(), notification)
        } catch (e: SecurityException) {
            Log.w("OrderNotification", "Notification permission missing: ${e.message}")
        }
    }

    fun playAlertChime() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        } catch (_: Exception) {
            // Audio device unavailable in headless/muted environments
        }
    }
}
