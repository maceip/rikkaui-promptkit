package zed.rainxch.rikkaui.components.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalInspectionMode

public actual fun platformGlassCapability(): GlassCapability = GlassCapability.Full

@Composable
public actual fun rememberGlassCapability(): GlassCapability =
    if (LocalInspectionMode.current) GlassCapability.None else platformGlassCapability()

internal actual fun currentElapsedRealtimeMs(): Long = System.nanoTime() / 1_000_000L
