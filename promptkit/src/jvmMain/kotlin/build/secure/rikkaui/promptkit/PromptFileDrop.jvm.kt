@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package build.secure.rikkaui.promptkit

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import java.awt.datatransfer.DataFlavor
import java.io.File

public actual fun promptKitFileSize(path: String): Long = File(path).length()

@Composable
public actual fun Modifier.promptFileDropTarget(
    enabled: Boolean,
    policy: FileUploadPolicy,
    onDragging: (Boolean) -> Unit,
    onFiles: (List<PromptKitFile>) -> List<PromptKitFile>,
    onError: (String) -> Unit,
): Modifier {
    val latestEnabled by rememberUpdatedState(enabled)
    val dragging by rememberUpdatedState(onDragging)
    val receive by rememberUpdatedState(onFiles)
    val failure by rememberUpdatedState(onError)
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
                val transferable = event.awtTransferable
                if (!transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) return false
                val files = try {
                    (transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<*>)
                        .orEmpty()
                        .filterIsInstance<File>()
                        .filter { it.isFile }
                        .map { promptKitFileFromPath(it.absolutePath) }
                } catch (error: Exception) {
                    failure(error.message ?: "Could not read dropped files.")
                    return false
                }
                if (files.isEmpty()) return false
                receive(files)
                return true
            }
        }
    }
    return dragAndDropTarget(
        shouldStartDragAndDrop = {
            latestEnabled && it.awtTransferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)
        },
        target = target,
    )
}
