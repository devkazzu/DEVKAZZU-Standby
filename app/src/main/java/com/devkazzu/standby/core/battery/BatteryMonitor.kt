package com.devkazzu.standby.core.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

 data class BatterySnapshot(
    val percent: Int = 0,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val plugged: Boolean = false,
    val technology: String = "",
    val temperatureCelsius: Float? = null,
) {
    val statusLabel: String
        get() = when {
            isFull -> "Fully charged"
            isCharging -> "Charging"
            else -> "On battery"
        }
}

@Composable
fun rememberBatterySnapshot(): BatterySnapshot {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var snapshot by remember(context) { mutableStateOf(readBatterySnapshot(context)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                snapshot = intent?.toBatterySnapshot() ?: readBatterySnapshot(context ?: return)
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Activity may be finishing while the system is broadcasting battery state.
            }
        }
    }
    return snapshot
}

private fun readBatterySnapshot(context: Context): BatterySnapshot {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    return intent?.toBatterySnapshot() ?: BatterySnapshot()
}

private fun Intent.toBatterySnapshot(): BatterySnapshot {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val status = getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
    val tempTenths = getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
    val pluggedValue = getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    return BatterySnapshot(
        percent = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else 0,
        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING,
        isFull = status == BatteryManager.BATTERY_STATUS_FULL,
        plugged = pluggedValue != 0,
        technology = getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty(),
        temperatureCelsius = if (tempTenths >= 0) tempTenths / 10f else null,
    )
}
