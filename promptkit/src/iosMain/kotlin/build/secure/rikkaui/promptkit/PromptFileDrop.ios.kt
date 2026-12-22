@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package build.secure.rikkaui.promptkit

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.*
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSFileType
import platform.Foundation.NSFileTypeRegular
import platform.Foundation.NSItemProvider
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID

public actual fun promptKitFileSize(path: String): Long {
    val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, null) ?: return 0L
    val size = attributes[NSFileSize] as? NSNumber ?: return 0L
    return size.longLongValue
}

private fun promptKitFileOf(url: NSURL): PromptKitFile? {
    val path = url.path ?: return null
    val name = url.lastPathComponent ?: path.substringAfterLast('/')
    return PromptKitFile(
        path = path,
        name = name,
        size = promptKitFileSize(path),
        mimeType = promptKitInferMimeType(name),
    )
}

private data class DropCopy(val file: PromptKitFile, val folder: String) {
    fun discard() {
        NSFileManager.defaultManager.removeItemAtPath(folder, null)
    }
}

private suspend fun copyDroppedFile(provider: NSItemProvider, policy: FileUploadPolicy): DropCopy? {
    val type = provider.registeredTypeIdentifiers.firstOrNull() as? String ?: return null
    return suspendCancellableCoroutine { continuation ->
        val progress = provider.loadFileRepresentationForTypeIdentifier(type) { url, _ ->
            var result: DropCopy? = null
            var folder: String? = null
            try {
                if (url != null && continuation.isActive) {
                    val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(url.path.orEmpty(), null)
                    val source = promptKitFileOf(url)
                    if (attrs?.get(NSFileType) == NSFileTypeRegular && source != null &&
                        policy.accepts(source.name, source.mimeType, source.size)
                    ) {
                        folder = NSTemporaryDirectory() + "prompt-kit-" + NSUUID().UUIDString + "/"
                        if (NSFileManager.defaultManager.createDirectoryAtPath(folder, true, null, null)) {
                            val destination = NSURL.fileURLWithPath(folder + (url.lastPathComponent ?: "attachment"))
                            if (NSFileManager.defaultManager.copyItemAtURL(url, destination, null)) {
                                val file = promptKitFileOf(destination)
                                if (file != null && policy.accepts(file.name, file.mimeType, file.size)) {
                                    result = DropCopy(file, folder)
                                    folder = null
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Invalid provider data is reported as a rejected member of the batch.
            } finally {
                folder?.let { NSFileManager.defaultManager.removeItemAtPath(it, null) }
            }
            if (continuation.isActive) {
                continuation.resume(result) { _, cancelledCopy, _ -> cancelledCopy?.discard() }
            } else {
                result?.discard()
            }
        }
        continuation.invokeOnCancellation { progress.cancel() }
    }
}

@Composable
public actual fun Modifier.promptFileDropTarget(
    enabled: Boolean,
    policy: FileUploadPolicy,
    onDragging: (Boolean) -> Unit,
    onFiles: (List<PromptKitFile>) -> List<PromptKitFile>,
    onError: (String) -> Unit,
): Modifier {
    val latestEnabled by rememberUpdatedState(enabled)
    val latestPolicy by rememberUpdatedState(policy)
    val dragging by rememberUpdatedState(onDragging)
    val receive by rememberUpdatedState(onFiles)
    val failure by rememberUpdatedState(onError)
    val scope = rememberCoroutineScope()
    val target = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) {
                if (latestEnabled) dragging(true)
            }

            override fun onExited(event: DragAndDropEvent) {
                dragging(false)
            }

            override fun onEnded(event: DragAndDropEvent) {
                dragging(false)
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                dragging(false)
                if (!latestEnabled) return false
                val providers = event.items.map { it.itemProvider }
                val selectedPolicy = latestPolicy
                val limit = if (selectedPolicy.multiple) selectedPolicy.maxFiles else 1
                scope.launch {
                    val owned = mutableListOf<DropCopy>()
                    var delivered = emptyList<PromptKitFile>()
                    try {
                        for (provider in providers) {
                            if (owned.size >= limit) break
                            ensureActive()
                            copyDroppedFile(provider, selectedPolicy)?.let { owned += it }
                        }
                        if (latestEnabled) {
                            if (owned.isNotEmpty()) delivered = receive(owned.map { it.file })
                            if (owned.size != providers.size) {
                                failure("Some dropped files could not be read or exceeded the allowed type, size, or count.")
                            }
                        }
                    } finally {
                        owned.filter { it.file !in delivered }.forEach { it.discard() }
                    }
                }
                return providers.isNotEmpty()
            }
        }
    }
    return dragAndDropTarget(shouldStartDragAndDrop = { latestEnabled && it.items.isNotEmpty() }, target = target)
}
