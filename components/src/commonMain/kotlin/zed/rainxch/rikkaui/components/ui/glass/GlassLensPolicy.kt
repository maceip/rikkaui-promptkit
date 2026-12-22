package zed.rainxch.rikkaui.components.ui.glass

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay

/**
 * How long a promoted lens stays [GlassCapability.Full] after the last request.
 */
public const val GlassLensHoldMs: Long = 700L

/**
 * Smart Full-tier lens budget: idle on [GlassCapability.Blur], promote to Full
 * on interaction, then demote after [holdMs].
 */
@Stable
public class GlassLensPolicy internal constructor(
    private val ceiling: GlassCapability,
    private val holdMs: Long,
) {
    /** Elapsed-realtime deadline while Full is requested; 0 when idle on Blur. */
    internal var lensUntilElapsedMs by mutableLongStateOf(0L)
        private set

    /** Capability to publish through [LocalGlassCapability] / [GlassContainer]. */
    public val effective: GlassCapability
        get() {
            if (ceiling != GlassCapability.Full) return ceiling
            return if (currentElapsedRealtimeMs() < lensUntilElapsedMs) {
                GlassCapability.Full
            } else {
                GlassCapability.Blur
            }
        }

    /**
     * Request Full-tier lenses until [holdMs] after now.
     */
    public fun promote() {
        if (ceiling != GlassCapability.Full) return
        lensUntilElapsedMs = currentElapsedRealtimeMs() + holdMs
    }

    /** Clears the promotion window once its deadline has passed. */
    internal fun clearIfExpired() {
        if (currentElapsedRealtimeMs() >= lensUntilElapsedMs) {
            lensUntilElapsedMs = 0L
        }
    }
}

/**
 * Remembers a [GlassLensPolicy] bound to the device ceiling from
 * [rememberGlassCapability].
 */
@Composable
public fun rememberGlassLensPolicy(
    ceiling: GlassCapability = rememberGlassCapability(),
    holdMs: Long = GlassLensHoldMs,
): GlassLensPolicy {
    val policy = remember(ceiling, holdMs) { GlassLensPolicy(ceiling, holdMs) }
    val until = policy.lensUntilElapsedMs
    LaunchedEffect(until, ceiling, holdMs) {
        if (ceiling != GlassCapability.Full || until == 0L) return@LaunchedEffect
        val remaining = until - currentElapsedRealtimeMs()
        if (remaining > 0L) delay(remaining)
        if (policy.lensUntilElapsedMs == until) {
            policy.clearIfExpired()
        }
    }
    return policy
}

/**
 * Promotes [LocalGlassLensPolicy] for as long as [interactionSource] is pressed,
 * and again on release so the afterglow outlives the finger.
 */
@Composable
public fun GlassLensPressPromoter(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
) {
    val policy = LocalGlassLensPolicy.current ?: return
    val pressed by interactionSource.collectIsPressedAsState()
    var sawPress by remember { mutableStateOf(false) }
    LaunchedEffect(pressed, enabled) {
        if (!enabled) {
            sawPress = false
            return@LaunchedEffect
        }
        if (pressed) {
            sawPress = true
            while (true) {
                policy.promote()
                delay(GlassLensHoldMs / 2)
            }
        } else if (sawPress) {
            policy.promote()
            sawPress = false
        }
    }
}

/**
 * The active lens policy for this subtree, if any.
 */
public val LocalGlassLensPolicy: ProvidableCompositionLocal<GlassLensPolicy?> =
    staticCompositionLocalOf { null }
