package zed.rainxch.rikkaui.components.ui.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.components.ui.text.Text
import zed.rainxch.rikkaui.components.ui.text.TextVariant
import zed.rainxch.rikkaui.foundation.RikkaTheme
import zed.rainxch.rikkaui.foundation.modifier.minTouchTarget

// ─── Animation ────────────────────────────────────────────

public enum class TabAnimation {
    /** Spring-based color transition (default). */
    Spring,

    /** Smooth eased tween transition. */
    Tween,

    /** Instant, no animation. */
    None,
}

// ─── TabList ───────────────────────────────────────────────

/**
 * Horizontal container for [Tab] composables, rendered as a muted pill-shaped row.
 *
 * Provides traversal group semantics so screen readers navigate tabs as a unit.
 *
 * ```
 * TabList {
 *     Tab(selected = index == 0, onClick = { index = 0 }, text = "Overview")
 *     Tab(selected = index == 1, onClick = { index = 1 }, text = "Settings")
 * }
 * ```
 *
 * @param modifier [Modifier] applied to the tab list row.
 * @param content Composable content containing [Tab] children.
 */
@Composable
public fun TabList(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    shape: Shape? = null,
    contentPadding: PaddingValues? = null,
    itemSpacing: Dp? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val resolvedShape = shape ?: RikkaTheme.shapes.md
    val resolvedBg = if (containerColor != Color.Unspecified) containerColor else RikkaTheme.colors.muted
    val resolvedPadding = contentPadding ?: PaddingValues(RikkaTheme.spacing.xs)
    val resolvedSpacing = itemSpacing ?: RikkaTheme.spacing.xs

    Row(
        modifier =
            modifier
                .semantics { isTraversalGroup = true }
                .clip(resolvedShape)
                .background(resolvedBg, resolvedShape)
                .then(
                    if (borderColor != Color.Unspecified && borderColor != Color.Transparent) {
                        Modifier.border(1.dp, borderColor, resolvedShape)
                    } else {
                        Modifier
                    },
                ).padding(resolvedPadding)
                .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(resolvedSpacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// ─── Tab ───────────────────────────────────────────────────

/**
 * Individual tab button within a [TabList], with animated selected/unselected state transitions.
 *
 * The active tab receives a subtle elevation shadow and distinct background/text colors.
 * Hover state reduces opacity for unselected tabs. Accessibility semantics include
 * Tab role and selected state.
 *
 * ```
 * Tab(
 *     selected = currentIndex == 0,
 *     onClick = { currentIndex = 0 },
 *     text = "Overview",
 *     animation = TabAnimation.Tween,
 * )
 * ```
 *
 * @param selected Whether this tab is currently active.
 * @param onClick Callback invoked when the tab is clicked.
 * @param text The label string displayed inside the tab.
 * @param modifier [Modifier] applied to the tab container.
 * @param animation [TabAnimation] controlling color and elevation transitions. Defaults to [TabAnimation.Spring].
 * @param activeColor Text color when selected. [Color.Unspecified] defaults to theme onBackground.
 * @param inactiveColor Text color when unselected. [Color.Unspecified] defaults to theme onMuted.
 * @param activeBackground Background color when selected. [Color.Unspecified] defaults to theme background.
 * @param inactiveBackground Background color when unselected. [Color.Unspecified] defaults to theme muted.
 */
@Composable
public fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    animation: TabAnimation = TabAnimation.Spring,
    activeColor: Color = Color.Unspecified,
    inactiveColor: Color = Color.Unspecified,
    activeBackground: Color = Color.Unspecified,
    inactiveBackground: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    shape: Shape? = null,
    selectedElevation: Dp = if (animation == TabAnimation.None) 0.dp else 1.dp,
    minHeight: Dp = Dp.Unspecified,
    contentPadding: PaddingValues? = null,
    textStyle: TextStyle? = null,
    maxLines: Int = 1,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val colors = RikkaTheme.colors
    val motion = RikkaTheme.motion
    val resolvedShape = shape ?: RikkaTheme.shapes.sm

    // ─── Resolve color targets ────────────────────────────
    val resolvedActiveColor =
        if (activeColor != Color.Unspecified) activeColor else colors.onBackground
    val resolvedInactiveColor =
        if (inactiveColor != Color.Unspecified) {
            inactiveColor
        } else {
            colors.onMuted
        }
    val resolvedActiveBg =
        if (activeBackground != Color.Unspecified) {
            activeBackground
        } else {
            colors.background
        }
    val resolvedInactiveBg =
        if (inactiveBackground != Color.Unspecified) {
            inactiveBackground
        } else {
            colors.muted
        }

    // ─── Resolve animation spec ───────────────────────────
    val colorAnimSpec: AnimationSpec<Color> = resolveAnimSpec(animation, motion)
    val dpAnimSpec: AnimationSpec<Dp> = resolveAnimSpec(animation, motion)

    // ─── Animated colors ──────────────────────────────────
    val safeInactiveBg =
        if (resolvedInactiveBg == Color.Transparent) {
            resolvedActiveBg.copy(alpha = 0f)
        } else {
            resolvedInactiveBg
        }
    val backgroundColor by animateColorAsState(
        targetValue =
            if (selected) resolvedActiveBg else safeInactiveBg,
        animationSpec = colorAnimSpec,
    )

    val textColor by animateColorAsState(
        targetValue =
            if (selected) resolvedActiveColor else resolvedInactiveColor,
        animationSpec = colorAnimSpec,
    )

    val shadowElevation by animateDpAsState(
        targetValue = if (selected) selectedElevation else 0.dp,
        animationSpec = dpAnimSpec,
    )

    val sizeModifier =
        if (minHeight != Dp.Unspecified) {
            Modifier.defaultMinSize(minHeight = minHeight)
        } else {
            Modifier.minTouchTarget()
        }
    val resolvedPadding =
        contentPadding ?: PaddingValues(
            horizontal = RikkaTheme.spacing.md,
            vertical = RikkaTheme.spacing.sm,
        )

    Box(
        modifier =
            modifier
                .then(sizeModifier)
                .graphicsLayer {
                    if (selectedElevation > 0.dp) {
                        this.shadowElevation = shadowElevation.toPx()
                        this.shape = resolvedShape
                        this.clip = false
                    }
                    alpha = if (isHovered && !selected) motion.hoverAlpha else 1f
                }.clip(resolvedShape)
                .background(backgroundColor, resolvedShape)
                .then(
                    if (borderColor != Color.Unspecified && borderColor != Color.Transparent) {
                        Modifier.border(1.dp, borderColor, resolvedShape)
                    } else {
                        Modifier
                    },
                ).clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ).padding(resolvedPadding)
                .semantics {
                    this.selected = selected
                    contentDescription = text
                },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            variant = TextVariant.Small,
            color = textColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = textStyle ?: RikkaTheme.typography.small,
        )
    }
}

// ─── TabContent ────────────────────────────────────────────

/**
 * Animated content area that transitions between tab panels based on [selectedIndex].
 *
 * Uses [AnimatedContent] with fade and vertical slide transitions driven by theme motion tokens.
 * Place this below a [TabList] to display the content for the currently selected tab.
 *
 * ```
 * TabContent(selectedIndex = currentIndex) {
 *     when (currentIndex) {
 *         0 -> Text("Overview panel")
 *         1 -> Text("Settings panel")
 *     }
 * }
 * ```
 *
 * @param selectedIndex Zero-based index of the currently active tab panel. Defaults to 0.
 * @param modifier [Modifier] applied to the content column.
 * @param content Composable content that should render based on the current [selectedIndex].
 */
@Composable
public fun TabContent(
    selectedIndex: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = RikkaTheme.motion

    Column(
        modifier =
            modifier
                .padding(top = RikkaTheme.spacing.md),
    ) {
        AnimatedContent(
            targetState = selectedIndex,
            transitionSpec = {
                (
                    fadeIn(tween(motion.durationDefault)) +
                        slideInVertically(tween(motion.durationDefault)) { it / 8 }
                ).togetherWith(
                    fadeOut(tween(motion.durationFast)) +
                        slideOutVertically(tween(motion.durationFast)) { -it / 8 },
                )
            },
        ) {
            content()
        }
    }
}

// ─── Internal: Animation Spec Resolution ──────────────────

@Composable
private fun <T> resolveAnimSpec(
    animation: TabAnimation,
    motion: zed.rainxch.rikkaui.foundation.RikkaMotion,
): AnimationSpec<T> =
    when (animation) {
        TabAnimation.Spring -> motion.spatialSnap()
        TabAnimation.Tween -> motion.effectsDefault()
        TabAnimation.None -> snap()
    }
