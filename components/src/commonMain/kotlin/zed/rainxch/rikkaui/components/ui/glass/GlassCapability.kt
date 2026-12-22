package zed.rainxch.rikkaui.components.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How much of the glass material this device can actually draw.
 *
 * - [Full] — colour grade, blur, and refraction (Android 13+ AGSL, Skia Desktop/iOS SkSL).
 * - [Blur] — colour grade and blur, no refracting edge (Android 12 API 31–32).
 * - [None] — no backdrop sampling at all; falls back to an opaque themed surface with a border.
 */
public enum class GlassCapability {
    Full,
    Blur,
    None,
}

/**
 * The glass capability in force for this subtree.
 *
 * Provide this composition local explicitly to force a tier (for example, a
 * "reduce transparency" accessibility setting):
 *
 * ```
 * CompositionLocalProvider(LocalGlassCapability provides GlassCapability.None) {
 *     Settings()
 * }
 * ```
 */
public val LocalGlassCapability: ProvidableCompositionLocal<GlassCapability> =
    staticCompositionLocalOf { platformGlassCapability() }

/**
 * The best glass tier this OS / runtime supports, ignoring device and power state.
 */
public expect fun platformGlassCapability(): GlassCapability

/**
 * Resolves the glass tier for the current device, including dynamic state
 * (such as Android battery saver, low-RAM devices, or preview inspection mode).
 */
@Composable
public expect fun rememberGlassCapability(): GlassCapability

/** Monotonic elapsed time in milliseconds for [GlassLensPolicy] hold windows. */
internal expect fun currentElapsedRealtimeMs(): Long
