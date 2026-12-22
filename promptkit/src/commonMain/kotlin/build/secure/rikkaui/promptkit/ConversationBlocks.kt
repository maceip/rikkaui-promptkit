@file:Suppress("DEPRECATION")

package build.secure.rikkaui.promptkit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant

/** One message, including ordered text/tool parts, optional avatar and working copy/feedback actions. */
@Composable
public fun MessageComponent(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    showAvatar: Boolean = false,
    showActions: Boolean = false,
    onFeedback: ((ChatMessage, Boolean) -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    val colors = PromptKitTheme.colors
    var copied by remember(message.id, message.text) { mutableStateOf(false) }
    var feedback by remember(message.id) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (message.role == ChatRole.User) Arrangement.End else Arrangement.Start,
    ) {
        Message(Modifier.widthIn(max = 720.dp).semantics { isTraversalGroup = true }) {
            if (showAvatar) {
                MessageAvatar(message.avatarUrl, message.name, fallback = message.name.take(2))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
                horizontalAlignment = if (message.role == ChatRole.User) Alignment.End else Alignment.Start,
            ) {
                BasicText(
                    text = message.name,
                    style = PromptTypography.textXsMedium.copy(color = colors.mutedForeground),
                )
                message.parts.forEach { part ->
                    when (part) {
                        is ChatMessagePart.Text -> MessageContent(part.text, markdown = message.role != ChatRole.User)
                        is ChatMessagePart.ToolCall -> Tool(part.tool)
                    }
                }
                if (showActions && message.role == ChatRole.Assistant) {
                    MessageActions {
                        MessageAction(
                            tooltip = if (copied) "Copied" else "Copy response",
                            onClick = {
                                clipboard.setText(AnnotatedString(message.text))
                                copied = true
                            },
                        ) {
                            PromptKitButtonText(if (copied) "Copied" else "Copy")
                        }
                        if (onFeedback != null) {
                            MessageAction(
                                tooltip = "Helpful response",
                                onClick = {
                                    feedback = true
                                    onFeedback(message, true)
                                },
                                modifier = Modifier.semantics { selected = feedback == true },
                            ) {
                                PromptKitButtonText("Helpful")
                            }
                            MessageAction(
                                tooltip = "Unhelpful response",
                                onClick = {
                                    feedback = false
                                    onFeedback(message, false)
                                },
                                modifier = Modifier.semantics { selected = feedback == false },
                            ) {
                                PromptKitButtonText("Unhelpful")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationView(
    messages: List<ChatMessage>,
    modifier: Modifier,
    avatars: Boolean,
    actions: Boolean,
    scrollButton: Boolean,
    onFeedback: ((ChatMessage, Boolean) -> Unit)? = null,
) {
    ChatContainerRoot(modifier) {
        ChatContainerContent(Modifier.padding(PromptSpacing.token16)) {
            messages.forEach { message ->
                key(message.id) {
                    MessageComponent(
                        message = message,
                        showAvatar = avatars,
                        showActions = actions,
                        onFeedback = onFeedback,
                    )
                }
            }
            ChatContainerScrollAnchor()
        }
        if (scrollButton) {
            ScrollButton(Modifier.align(Alignment.BottomCenter).padding(PromptSpacing.token8))
        }
    }
}

@Composable
public fun ConversationWithActions(
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier,
    onFeedback: ((ChatMessage, Boolean) -> Unit)? = null,
): Unit = ConversationView(messages, modifier, avatars = false, actions = true, scrollButton = false, onFeedback)

@Composable
public fun ConversationWithAvatars(
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier,
): Unit = ConversationView(messages, modifier, avatars = true, actions = false, scrollButton = false)

@Composable
public fun ConversationWithScrollBottom(
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier,
): Unit = ConversationView(messages, modifier, avatars = false, actions = false, scrollButton = true)

@Composable
public fun FullConversation(
    messages: List<ChatMessage>,
    modifier: Modifier = Modifier,
    onFeedback: ((ChatMessage, Boolean) -> Unit)? = null,
): Unit = ConversationView(messages, modifier, avatars = true, actions = true, scrollButton = true, onFeedback)

/** Complete send/stream/stop/retry composition. The caller supplies a transport through [state]. */
@Composable
public fun ConversationPromptInput(
    state: ChatSessionState,
    modifier: Modifier = Modifier,
    draft: PromptInputState = rememberPromptInputState(),
    placeholder: String = "Ask anything\u2026",
    onFeedback: ((ChatMessage, Boolean) -> Unit)? = null,
    composerActions: @Composable RowScope.() -> Unit = {},
) {
    val colors = PromptKitTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PromptSpacing.token12)) {
        FullConversation(state.messages, Modifier.weight(1f).fillMaxWidth(), onFeedback)
        if (state.isLoading) {
            BasicText(
                text = "Responding\u2026",
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = PromptTypography.textSmRegular.copy(color = colors.mutedForeground),
            )
        }
        state.error?.let { error ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8)) {
                BasicText(
                    text = error,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Assertive },
                    style = PromptTypography.textSmRegular.copy(color = colors.foreground),
                )
                PromptKitButton(
                    onClick = { state.retry() },
                    size = PromptButtonSize.Sm,
                    variant = ButtonVariant.Outline,
                ) {
                    PromptKitButtonText("Retry")
                }
            }
        }
        PromptInput(
            state = draft,
            isLoading = state.isLoading,
            onSubmit = { submitted ->
                state.send(submitted) { if (draft.value == submitted) draft.clear() }
            },
        ) {
            PromptInputTextarea(placeholder = placeholder)
            PromptInputActions {
                composerActions()
                Spacer(Modifier.weight(1f))
                PromptInputSubmit(onStop = { state.stop() })
            }
        }
    }
}

/** Provider-neutral version of prompt-kit's chatbot primitive. */
@Composable
public fun Chatbot(
    state: ChatSessionState,
    modifier: Modifier = Modifier,
    draft: PromptInputState = rememberPromptInputState(),
): Unit = ConversationPromptInput(state, modifier, draft)

/** Tool events supplied by the backend are retained in message order and updated by toolCallId. */
@Composable
public fun ToolCallingChatbot(
    state: ChatSessionState,
    modifier: Modifier = Modifier,
    draft: PromptInputState = rememberPromptInputState(),
): Unit = ConversationPromptInput(state, modifier, draft)

@Immutable
public data class ChatHistoryEntry(
    public val id: String,
    public val title: String,
    public val group: String = "Recent",
    public val preview: String = "",
)

@Composable
public fun SidebarChatHistory(
    entries: List<ChatHistoryEntry>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onNewConversation: () -> Unit,
    modifier: Modifier = Modifier,
    onRename: ((String, String) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null,
) {
    val colors = PromptKitTheme.colors
    var renameEntry by remember { mutableStateOf<ChatHistoryEntry?>(null) }
    val renameDraft = rememberPromptInputState()
    Column(
        modifier = modifier
            .background(colors.muted)
            .padding(PromptSpacing.token12)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(PromptSpacing.token12),
    ) {
        PromptKitButton(
            onClick = onNewConversation,
            modifier = Modifier.fillMaxWidth(),
            variant = ButtonVariant.Outline,
        ) {
            PromptKitButtonText("New conversation")
        }
        entries.groupBy { it.group }.forEach { (group, conversations) ->
            BasicText(
                text = group,
                modifier = Modifier.semantics { heading() },
                style = PromptTypography.textXsMedium.copy(color = colors.mutedForeground),
            )
            conversations.forEach { entry ->
                key(entry.id) {
                    Column {
                        PromptKitButton(
                            onClick = { onSelect(entry.id) },
                            modifier = Modifier.fillMaxWidth().semantics { selected = selectedId == entry.id },
                            variant = if (selectedId == entry.id) ButtonVariant.Secondary else ButtonVariant.Ghost,
                        ) {
                            PromptKitButtonText(entry.title)
                        }
                        if (entry.preview.isNotEmpty()) {
                            BasicText(
                                text = entry.preview,
                                maxLines = 2,
                                style = PromptTypography.textXsRegular.copy(color = colors.mutedForeground),
                            )
                        }
                        Row {
                            if (onRename != null) {
                                PromptKitButton(
                                    onClick = {
                                        renameDraft.value = entry.title
                                        renameEntry = entry
                                    },
                                    size = PromptButtonSize.Xs,
                                    variant = ButtonVariant.Ghost,
                                    modifier = Modifier.semantics { contentDescription = "Rename ${entry.title}" },
                                ) {
                                    PromptKitButtonText("Rename")
                                }
                            }
                            if (onDelete != null) {
                                PromptKitButton(
                                    onClick = { onDelete(entry.id) },
                                    size = PromptButtonSize.Xs,
                                    variant = ButtonVariant.Ghost,
                                    modifier = Modifier.semantics { contentDescription = "Delete ${entry.title}" },
                                ) {
                                    PromptKitButtonText("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    PromptKitDialog(open = renameEntry != null, onOpenChange = { if (!it) renameEntry = null }) {
        PromptKitDialogTitle("Rename conversation")
        PromptInput(
            state = renameDraft,
            onSubmit = { value ->
                renameEntry?.let { onRename?.invoke(it.id, value.trim()) }
                renameEntry = null
            },
        ) {
            PromptInputTextarea(label = "Conversation title", minLines = 1, maxLines = 1)
            PromptInputSubmit()
        }
    }
}

/** Responsive full application block. History is a modal on narrow windows and a sidebar on wide ones. */
@Composable
public fun FullChatApp(
    state: ChatSessionState,
    history: List<ChatHistoryEntry>,
    selectedId: String?,
    onSelectConversation: (String) -> Unit,
    onNewConversation: () -> Unit,
    modifier: Modifier = Modifier,
    onRenameConversation: ((String, String) -> Unit)? = null,
    onDeleteConversation: ((String) -> Unit)? = null,
) {
    var historyOpen by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        val wide = maxWidth >= 760.dp
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token16)) {
            if (wide) {
                SidebarChatHistory(
                    entries = history,
                    selectedId = selectedId,
                    onSelect = onSelectConversation,
                    onNewConversation = onNewConversation,
                    modifier = Modifier.width(260.dp).fillMaxHeight(),
                    onRename = onRenameConversation,
                    onDelete = onDeleteConversation,
                )
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                if (!wide) {
                    PromptKitButton(onClick = { historyOpen = true }, variant = ButtonVariant.Outline) {
                        PromptKitButtonText("Conversation history")
                    }
                }
                key(selectedId) {
                    ConversationPromptInput(state, Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
        PromptKitDialog(open = !wide && historyOpen, onOpenChange = { historyOpen = it }) {
            PromptKitDialogTitle("Conversation history")
            SidebarChatHistory(
                entries = history,
                selectedId = selectedId,
                onSelect = {
                    onSelectConversation(it)
                    historyOpen = false
                },
                onNewConversation = {
                    onNewConversation()
                    historyOpen = false
                },
                modifier = Modifier.heightIn(max = 520.dp),
                onRename = onRenameConversation,
                onDelete = onDeleteConversation,
            )
        }
    }
}
