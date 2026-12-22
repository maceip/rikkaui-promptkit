package build.secure.rikkaui.promptkit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

public enum class ChatRole {
    User,
    Assistant,
    System,
}

public sealed interface ChatMessagePart {
    public data class Text(public val text: String) : ChatMessagePart
    public data class ToolCall(public val tool: ToolPart) : ChatMessagePart
}

@Immutable
public data class ChatMessage(
    public val id: String,
    public val role: ChatRole,
    public val parts: List<ChatMessagePart>,
    public val name: String = when (role) {
        ChatRole.User -> "You"
        ChatRole.Assistant -> "Assistant"
        ChatRole.System -> "System"
    },
    public val avatarUrl: String? = null,
) {
    public constructor(id: String, role: ChatRole, content: String) :
        this(id, role, listOf(ChatMessagePart.Text(content)))

    public val text: String
        get() = parts.filterIsInstance<ChatMessagePart.Text>().joinToString("") { it.text }
}

public data class ChatRequest(public val messages: List<ChatMessage>)

/** Provider adapters convert SSE/WebSocket/HTTP output to ordered events. No provider or secret is built in. */
public sealed interface ChatEvent {
    public data class TextDelta(public val delta: String) : ChatEvent
    public data class ToolUpdate(public val tool: ToolPart) : ChatEvent
    public data class Error(public val message: String) : ChatEvent
}

public fun interface ChatTransport {
    public fun stream(request: ChatRequest): Flow<ChatEvent>
}

/**
 * One in-flight turn per session. Cancellation, retry and error are explicit; dispose cancels the turn.
 */
@Stable
public class ChatSessionState(
    private val transport: ChatTransport,
    private val scope: CoroutineScope,
    initialMessages: List<ChatMessage> = emptyList(),
) {
    public var messages: List<ChatMessage> by mutableStateOf(initialMessages.toList())
        private set
    public var isLoading: Boolean by mutableStateOf(false)
        private set
    public var error: String? by mutableStateOf(null)
        private set
    public var wasStopped: Boolean by mutableStateOf(false)
        private set

    private var sequence = 0L
    private var generation = 0L
    private var running: Job? = null
    private var retryRequest: ChatRequest? = null
    private var replyId: String? = null
    private var retryAccepted: (() -> Unit)? = null
    private var disposed = false

    init {
        require(initialMessages.map { it.id }.distinct().size == initialMessages.size) {
            "Message IDs must be unique"
        }
    }

    private fun nextId(): String {
        var id: String
        do {
            id = "prompt-kit-${++sequence}"
        } while (messages.any { it.id == id })
        return id
    }

    /** Returns false for blank input or a busy session. [onAccepted] runs on the first event/successful empty reply. */
    public fun send(text: String, onAccepted: () -> Unit = {}): Boolean {
        if (disposed || !scope.isActive || isLoading || text.isBlank()) return false
        val userMessage = ChatMessage(nextId(), ChatRole.User, text)
        messages = messages + userMessage
        start(ChatRequest(messages), onAccepted)
        return true
    }

    public fun retry(): Boolean {
        if (disposed || !scope.isActive || isLoading) return false
        val request = retryRequest ?: return false
        messages = request.messages
        start(request, retryAccepted ?: {})
        return true
    }

    public fun stop() {
        if (!isLoading) return
        ++generation
        running?.cancel()
        running = null
        isLoading = false
        wasStopped = true
    }

    public fun replaceMessages(messages: List<ChatMessage>) {
        require(messages.map { it.id }.distinct().size == messages.size)
        stop()
        this.messages = messages.toList()
        error = null
        retryRequest = null
        retryAccepted = null
        replyId = null
        wasStopped = false
    }

    public fun dispose() {
        stop()
        disposed = true
        retryAccepted = null
    }

    private fun start(request: ChatRequest, onAccepted: () -> Unit) {
        val token = ++generation
        val assistantId = nextId()
        replyId = assistantId
        retryRequest = request
        retryAccepted = onAccepted
        messages = request.messages + ChatMessage(assistantId, ChatRole.Assistant, emptyList())
        error = null
        wasStopped = false
        isLoading = true
        val task = scope.launch(start = CoroutineStart.LAZY) {
            var accepted = false
            fun accept() {
                if (!accepted) {
                    accepted = true
                    retryAccepted = {}
                    onAccepted()
                }
            }
            try {
                transport.stream(request).collect { event ->
                    ensureActive()
                    if (token != generation) return@collect
                    when (event) {
                        is ChatEvent.Error -> throw ChatTransportException(event.message)
                        is ChatEvent.TextDelta -> {
                            updateReply(assistantId) { appendText(it, event.delta) }
                            accept()
                        }
                        is ChatEvent.ToolUpdate -> {
                            require(!event.tool.toolCallId.isNullOrBlank()) { "Tool events need a stable toolCallId" }
                            updateReply(assistantId) { updateTool(it, event.tool) }
                            accept()
                        }
                    }
                }
                if (token == generation) {
                    accept()
                    if (token == generation) {
                        retryRequest = null
                        retryAccepted = null
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (token == generation) error = failure.message ?: "The response could not be completed."
            } finally {
                if (token == generation) {
                    isLoading = false
                    running = null
                }
            }
        }
        running = task
        task.invokeOnCompletion {
            if (token == generation) {
                isLoading = false
                if (running === task) running = null
            }
        }
        task.start()
    }

    private fun updateReply(id: String, change: (List<ChatMessagePart>) -> List<ChatMessagePart>) {
        messages = messages.map { if (it.id == id) it.copy(parts = change(it.parts)) else it }
    }
}

private class ChatTransportException(message: String) : Exception(message)

public fun appendText(parts: List<ChatMessagePart>, delta: String): List<ChatMessagePart> {
    if (delta.isEmpty()) return parts
    val last = parts.lastOrNull()
    return if (last is ChatMessagePart.Text) parts.dropLast(1) + ChatMessagePart.Text(last.text + delta)
    else parts + ChatMessagePart.Text(delta)
}

public fun updateTool(parts: List<ChatMessagePart>, tool: ToolPart): List<ChatMessagePart> {
    val index = parts.indexOfFirst { it is ChatMessagePart.ToolCall && it.tool.toolCallId == tool.toolCallId }
    return if (index < 0) parts + ChatMessagePart.ToolCall(tool)
    else parts.toMutableList().apply { this[index] = ChatMessagePart.ToolCall(tool) }
}

@Composable
public fun rememberChatSessionState(
    transport: ChatTransport,
    initialMessages: List<ChatMessage> = emptyList(),
): ChatSessionState {
    val scope = rememberCoroutineScope()
    val state = remember(transport) { ChatSessionState(transport, scope, initialMessages) }
    DisposableEffect(state) { onDispose { state.dispose() } }
    return state
}
