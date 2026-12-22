package zed.rainxch.rikkaui.components.ui.glass

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

public actual fun platformGlassCapability(): GlassCapability =
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> GlassCapability.Full
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> GlassCapability.Blur
        else -> GlassCapability.None
    }

@Composable
public actual fun rememberGlassCapability(): GlassCapability {
    if (LocalInspectionMode.current) return GlassCapability.None

    val context = LocalContext.current
    val platform = remember { platformGlassCapability() }

    val lowRam =
        remember(context) {
            context.getSystemService(ActivityManager::class.java)?.isLowRamDevice ?: false
        }
    if (platform == GlassCapability.None || lowRam) return GlassCapability.None

    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var powerSaving by remember(powerManager) { mutableStateOf(powerManager?.isPowerSaveMode == true) }

    DisposableEffect(context, powerManager) {
        if (powerManager == null) return@DisposableEffect onDispose {}

        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context?,
                    intent: Intent?,
                ) {
                    powerSaving = powerManager.isPowerSaveMode
                }
            }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        powerSaving = powerManager.isPowerSaveMode

        onDispose { context.unregisterReceiver(receiver) }
    }

    return if (powerSaving) GlassCapability.None else platform
}

internal actual fun currentElapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
