package com.skyatelier.launcher.data

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SystemStatus(
    val timeText: String,
    val headerDateText: String,
    val fullDateText: String,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val nextAlarmText: String?
)

/**
 * Event-driven status feed for the Classic Mac Menu Bar and collapsible Desk Card.
 * Uses Android broadcast receivers instead of polling loops to keep battery usage near zero.
 */
class SystemStatusMonitor(private val context: Context) {

    fun observeStatus(): Flow<SystemStatus> = callbackFlow {
        fun snapshot(batteryIntent: Intent? = null): SystemStatus {
            val now = Date()
            val is24h = DateFormat.is24HourFormat(context)
            val timePattern = if (is24h) "HH:mm" else "h:mm"
            val timeText = SimpleDateFormat(timePattern, Locale.getDefault()).format(now)
            val headerDateText = SimpleDateFormat("EEE · MMM d", Locale.getDefault())
                .format(now)
                .uppercase(Locale.getDefault())
            val fullDateText = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now)

            val bIntent = batteryIntent ?: context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val level = bIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = bIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = bIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            val alarmManager = context.getSystemService(AlarmManager::class.java)
            val nextAlarm = runCatching { alarmManager?.nextAlarmClock?.triggerTime }.getOrNull()
            val nextAlarmText = nextAlarm?.let { triggerMs ->
                val fmt = if (is24h) "EEE HH:mm" else "EEE h:mm a"
                SimpleDateFormat(fmt, Locale.getDefault()).format(Date(triggerMs))
            }

            return SystemStatus(
                timeText = timeText,
                headerDateText = headerDateText,
                fullDateText = fullDateText,
                batteryPercent = pct.coerceIn(0, 100),
                isCharging = charging,
                nextAlarmText = nextAlarmText
            )
        }

        trySend(snapshot())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val batteryIntent = if (intent.action == Intent.ACTION_BATTERY_CHANGED) intent else null
                trySend(snapshot(batteryIntent))
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        }
        context.registerReceiver(receiver, filter)

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
}
