package zed.rainxch.rikkaui.components.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalInspectionMode
import kotlin.time.TimeSource

private val glassTimeOrigin = TimeSource.Monotonic.markNow()

public actual fun platformGlassCapability(): GlassCapability = GlassCapability.Full

@Composable
public actual fun rememberGlassCapability(): GlassCapability =
    if (LocalInspectionMode.current) GlassCapability.None else platformGlassCapability()

internal actual fun currentElapsedRealtimeMs(): Long = glassTimeOrigin.elapsedNow().inWholeMilliseconds
