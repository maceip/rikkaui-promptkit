package build.secure.rikkaui.promptkit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant

/**
 * A file that entered [FileUpload] through a native picker, platform drop, or programmatic input.
 */
@Immutable
public data class PromptKitFile(
    public val path: String,
    public val name: String,
    public val size: Long,
    public val mimeType: String?,
)

/** Host-supplied or platform-default asynchronous file picker. */
public fun interface PromptKitFilePicker {
    public suspend fun pickFiles(policy: FileUploadPolicy): List<PromptKitFile>
}

/**
 * Ambient file picker used by [FileUploadTrigger] when no explicit `filePicker` parameter is passed
 * to [FileUpload]. Defaults to `null` (apps inject their platform picker, e.g. Android
 * `ActivityResultContracts.OpenDocument`, Desktop `FileDialog`, or iOS `UIDocumentPickerViewController`).
 */
public val LocalPromptKitFilePicker: ProvidableCompositionLocal<PromptKitFilePicker?> =
    staticCompositionLocalOf { null }

/** Size in bytes of the file at [path], or `0L` when it does not exist or cannot be stat'ed. */
public expect fun promptKitFileSize(path: String): Long

/** Builds a [PromptKitFile] from an absolute path produced by a picker or a drop adapter. */
public fun promptKitFileFromPath(path: String): PromptKitFile {
    val name = path.substringAfterLast('/').substringAfterLast('\\')
    return PromptKitFile(
        path = path,
        name = name,
        size = promptKitFileSize(path),
        mimeType = promptKitInferMimeType(name),
    )
}

/** Standalone best-effort MIME type inference from a filename extension. */
public fun promptKitInferMimeType(name: String): String =
    when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "svg" -> "image/svg+xml"
        "heic", "heif" -> "image/heic"
        "wav" -> "audio/wav"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "ogg" -> "audio/ogg"
        "flac" -> "audio/flac"
        "opus" -> "audio/opus"
        "mp4", "m4v" -> "video/mp4"
        "mov" -> "video/quicktime"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "avi" -> "video/x-msvideo"
        "pdf" -> "application/pdf"
        "txt" -> "text/plain"
        "md", "markdown" -> "text/markdown"
        "csv" -> "text/csv"
        "json" -> "application/json"
        "xml" -> "application/xml"
        "html", "htm" -> "text/html"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "rtf" -> "application/rtf"
        else -> "application/octet-stream"
    }

/** Picker hints and validation apply equally to picker results, external drops, and programmatic input. */
@Immutable
public data class FileUploadPolicy(
    public val multiple: Boolean = true,
    public val accept: String = "",
    public val maxFileSize: Long = Long.MAX_VALUE,
    public val maxFiles: Int = Int.MAX_VALUE,
) {
    init {
        require(maxFileSize >= 0)
        require(maxFiles > 0)
    }

    public fun accepts(name: String, mimeType: String?, size: Long): Boolean {
        if (size < 0 || size > maxFileSize) return false
        val filters = accept.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (filters.isEmpty()) return true
        return filters.any { filter ->
            when {
                filter == "*/*" -> true
                filter.startsWith('.') -> name.endsWith(filter, ignoreCase = true)
                filter.endsWith("/*") -> mimeType?.startsWith(filter.dropLast(1), ignoreCase = true) == true
                else -> mimeType.equals(filter, ignoreCase = true)
            }
        }
    }
}

@Stable
public class FileUploadState {
    public var isDragging: Boolean by mutableStateOf(false)
        internal set
    public var lastError: String? by mutableStateOf(null)
        internal set
}

@Composable
public fun rememberFileUploadState(): FileUploadState = remember { FileUploadState() }

private data class UploadContext(
    val state: FileUploadState,
    val enabled: Boolean,
    val hasPicker: Boolean,
    val launch: () -> Unit,
)

private val LocalFileUpload = staticCompositionLocalOf<UploadContext?> { null }

/**
 * File picker host plus a scoped drag-and-drop zone across Android, Desktop JVM, and iOS.
 *
 * Supply [filePicker] or provide [LocalPromptKitFilePicker] to enable click-to-attach via
 * [FileUploadTrigger]. Drag-and-drop works natively on all targets without extra configuration.
 */
@Composable
public fun FileUpload(
    onFilesAdded: (List<PromptKitFile>) -> Unit,
    modifier: Modifier = Modifier,
    state: FileUploadState = rememberFileUploadState(),
    policy: FileUploadPolicy = FileUploadPolicy(),
    disabled: Boolean = false,
    filePicker: PromptKitFilePicker? = null,
    onError: (String) -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val activePicker = filePicker ?: LocalPromptKitFilePicker.current
    val latestEnabled by rememberUpdatedState(!disabled)
    val latestPolicy by rememberUpdatedState(policy)
    val latestResult by rememberUpdatedState(onFilesAdded)
    val latestError by rememberUpdatedState(onError)
    val latestPicker by rememberUpdatedState(activePicker)

    val receive: (List<PromptKitFile>) -> List<PromptKitFile> = remember(state) {
        { files ->
            var delivered = emptyList<PromptKitFile>()
            if (latestEnabled) {
                val limit = if (latestPolicy.multiple) latestPolicy.maxFiles else 1
                val checked = runCatching {
                    files.filter { latestPolicy.accepts(it.name, it.mimeType, it.size) }
                }
                checked.fold(
                    onSuccess = { accepted ->
                        if (accepted.size != files.size || accepted.size > limit) {
                            state.lastError = "Some files did not match the allowed type, size, or count."
                            latestError(state.lastError!!)
                        } else {
                            state.lastError = null
                        }
                        if (accepted.isNotEmpty()) {
                            delivered = accepted.take(limit)
                            latestResult(delivered)
                        }
                    },
                    onFailure = {
                        state.lastError = it.message ?: "Could not read selected files."
                        latestError(state.lastError!!)
                    },
                )
            }
            delivered
        }
    }
    val scope = rememberCoroutineScope()
    val launch: () -> Unit = {
        val picker = latestPicker
        if (latestEnabled && picker != null) {
            scope.launch {
                val picked = try {
                    picker.pickFiles(latestPolicy)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    state.lastError = error.message ?: "Could not open the file picker."
                    latestError(state.lastError!!)
                    emptyList()
                }
                if (picked.isNotEmpty()) receive(picked)
            }
        }
    }
    val dropModifier = Modifier.promptFileDropTarget(!disabled, policy, { state.isDragging = it }, receive) {
        state.lastError = it
        latestError(it)
    }
    LaunchedEffect(disabled) { if (disabled) state.isDragging = false }
    CompositionLocalProvider(LocalFileUpload provides UploadContext(state, !disabled, activePicker != null, launch)) {
        Box(modifier.then(dropModifier), content = content)
    }
}

@Composable
public fun FileUploadTrigger(
    modifier: Modifier = Modifier,
    label: String = "Attach files",
    content: @Composable RowScope.() -> Unit = { PromptKitButtonText(label) },
) {
    val ctx = checkNotNull(LocalFileUpload.current) { "Place FileUploadTrigger inside FileUpload." }
    PromptKitButton(
        onClick = ctx.launch,
        modifier = modifier.semantics { contentDescription = label },
        enabled = ctx.enabled && ctx.hasPicker,
        variant = ButtonVariant.Outline,
        size = PromptButtonSize.Sm,
        content = content,
    )
}

@Composable
public fun FileUploadContent(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {
        BasicText(
            text = "Drop files here",
            style = PromptTypography.textSmMedium.copy(color = PromptKitTheme.colors.foreground),
        )
    },
) {
    val ctx = checkNotNull(LocalFileUpload.current) { "Place FileUploadContent inside FileUpload." }
    val tokens = PromptKitTheme.tokens
    val colors = tokens.colors
    val shape = RoundedCornerShape(tokens.radiusLg)
    PromptVisibility(ctx.enabled && ctx.state.isDragging, modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.9f), shape)
                .border(tokens.borderWidth, colors.primary, shape)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = "Drop files here"
                },
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

@Composable
public expect fun Modifier.promptFileDropTarget(
    enabled: Boolean,
    policy: FileUploadPolicy,
    onDragging: (Boolean) -> Unit,
    onFiles: (List<PromptKitFile>) -> List<PromptKitFile>,
    onError: (String) -> Unit,
): Modifier
