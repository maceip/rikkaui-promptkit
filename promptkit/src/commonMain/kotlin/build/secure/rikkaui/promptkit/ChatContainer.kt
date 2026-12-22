package build.secure.rikkaui.promptkit

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant

/** Tracks intent separately from scroll extent so appending tokens does not steal the reader's position. */
@Stable
public class ChatContainerState internal constructor(
    public val scrollState: ScrollState,
    followInitially: Boolean = true,
) {
    public var followsBottom: Boolean by mutableStateOf(followInitially)
        private set

    public val isAtBottom: Boolean
        get() = scrollState.value >= scrollState.maxValue - 2

    public fun stopFollowing() {
        followsBottom = false
    }

    internal fun reachedBottom() {
        followsBottom = true
    }

    public suspend fun scrollToBottom(animated: Boolean = true) {
        followsBottom = true
        if (animated) scrollState.animateScrollTo(scrollState.maxValue)
        else scrollState.scrollTo(scrollState.maxValue)
    }
}

@Composable
public fun rememberChatContainerState(followInitially: Boolean = true): ChatContainerState {
    val scroll = rememberScrollState()
    return remember(scroll, followInitially) { ChatContainerState(scroll, followInitially) }
}

private val LocalChatContainer = staticCompositionLocalOf<ChatContainerState?> { null }

@Composable
private fun currentChatContainer(): ChatContainerState =
    checkNotNull(LocalChatContainer.current) { "Place this component inside ChatContainerRoot." }

/** A bounded chat viewport. Give the root a height or weight; content owns its vertical scroll. */
@Composable
public fun ChatContainerRoot(
    modifier: Modifier = Modifier,
    state: ChatContainerState = rememberChatContainerState(),
    label: String = "Conversation",
    content: @Composable BoxScope.() -> Unit,
) {
    LaunchedEffect(state) {
        snapshotFlow { state.scrollState.maxValue }.distinctUntilChanged().collect {
            if (state.followsBottom) state.scrollToBottom(animated = false)
        }
    }
    LaunchedEffect(state) {
        var previous = state.scrollState.value
        snapshotFlow { state.scrollState.value }.distinctUntilChanged().collect {
            if (it < previous && state.scrollState.isScrollInProgress && !state.isAtBottom) state.stopFollowing()
            previous = it
            if (it > 0 && state.isAtBottom) state.reachedBottom()
        }
    }
    val nestedScroll = remember(state) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0) state.stopFollowing()
                return Offset.Zero
            }
        }
    }
    CompositionLocalProvider(LocalChatContainer provides state) {
        Box(
            modifier
                .nestedScroll(nestedScroll)
                .semantics {
                    contentDescription = label
                    isTraversalGroup = true
                },
            content = content,
        )
    }
}

@Composable
public fun ChatContainerContent(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = currentChatContainer()
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(state.scrollState),
        verticalArrangement = Arrangement.spacedBy(PromptSpacing.token16),
        content = content,
    )
}

@Composable
public fun ChatContainerScrollAnchor(modifier: Modifier = Modifier) {
    Spacer(modifier.fillMaxWidth().height(PromptSpacing.token4).clearAndSetSemantics {})
}

@Composable
public fun ScrollButton(
    modifier: Modifier = Modifier,
    label: String = "Scroll to latest message",
) {
    val state = currentChatContainer()
    val scope = rememberCoroutineScope()
    val motion = LocalPromptKitMotionEnabled.current
    PromptVisibility(visible = !state.isAtBottom, modifier = modifier) {
        PromptKitButton(
            onClick = { scope.launch { state.scrollToBottom(animated = motion) } },
            variant = ButtonVariant.Outline,
            size = PromptButtonSize.Sm,
            modifier = Modifier.semantics { contentDescription = label },
        ) {
            PromptKitButtonText("\u2193")
        }
    }
}
