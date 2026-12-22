@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package build.secure.rikkaui.promptkit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import zed.rainxch.rikkaui.components.ui.button.ButtonVariant

@Immutable
public data class PromptSuggestionCategory(
    public val name: String,
    public val suggestions: List<String>,
)

/** Selecting a category shows its suggestions; selecting a suggestion fills the editable draft. */
@Composable
public fun PromptInputWithSuggestions(
    categories: List<PromptSuggestionCategory>,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    state: PromptInputState = rememberPromptInputState(),
    isLoading: Boolean = false,
    onStop: (() -> Unit)? = null,
) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PromptSpacing.token12)) {
        PromptInput(state, onSubmit, isLoading = isLoading) {
            PromptInputTextarea()
            PromptInputActions {
                Spacer(Modifier.weight(1f))
                PromptInputSubmit(onStop = onStop)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
            verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8),
        ) {
            categories.forEach { category ->
                PromptSuggestion(
                    text = category.name,
                    onClick = {
                        selectedCategory = if (selectedCategory == category.name) null else category.name
                    },
                    variant = if (selectedCategory == category.name) ButtonVariant.Secondary else ButtonVariant.Outline,
                )
            }
        }
        categories.firstOrNull { it.name == selectedCategory }?.suggestions?.forEach { suggestion ->
            PromptSuggestion(
                text = suggestion,
                onClick = { state.value = suggestion },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
public fun PromptAutocompleteHighlight(
    suggestions: List<String>,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    state: PromptInputState = rememberPromptInputState(),
    maxSuggestions: Int = 8,
) {
    require(maxSuggestions > 0)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PromptSpacing.token8)) {
        PromptInput(state, onSubmit) {
            PromptInputTextarea()
            PromptInputActions {
                Spacer(Modifier.weight(1f))
                PromptInputSubmit()
            }
        }
        if (state.value.isNotBlank()) {
            suggestions.asSequence()
                .filter { it.contains(state.value.trim(), ignoreCase = true) }
                .take(maxSuggestions)
                .forEach { suggestion ->
                    PromptSuggestion(
                        text = suggestion,
                        onClick = { state.value = suggestion },
                        highlight = state.value,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
        }
    }
}

/** Actions without callbacks are omitted; the SDK does not claim to record audio or search on its own. */
@Composable
public fun PromptInputWithActions(
    onSubmit: (String) -> Unit,
    onFilesAdded: (List<PromptKitFile>) -> Unit,
    modifier: Modifier = Modifier,
    state: PromptInputState = rememberPromptInputState(),
    isLoading: Boolean = false,
    onStop: (() -> Unit)? = null,
    searchEnabled: Boolean = false,
    onSearchChange: ((Boolean) -> Unit)? = null,
    onVoiceInput: (() -> Unit)? = null,
    onMoreActions: (() -> Unit)? = null,
    uploadPolicy: FileUploadPolicy = FileUploadPolicy(),
    onPickFiles: PromptKitFilePicker? = null,
) {
    val upload = rememberFileUploadState()
    FileUpload(
        onFilesAdded = onFilesAdded,
        modifier = modifier,
        state = upload,
        policy = uploadPolicy,
        filePicker = onPickFiles,
    ) {
        Column {
            PromptInput(state, onSubmit, isLoading = isLoading) {
                PromptInputTextarea()
                PromptInputActions {
                    FileUploadTrigger()
                    if (onSearchChange != null) {
                        PromptInputAction("Toggle web search", { onSearchChange(!searchEnabled) }) {
                            PromptKitButtonText(if (searchEnabled) "Search on" else "Search")
                        }
                    }
                    if (onVoiceInput != null) {
                        PromptInputAction("Voice input", onVoiceInput) {
                            PromptKitButtonText("Voice")
                        }
                    }
                    if (onMoreActions != null) {
                        PromptInputAction("More actions", onMoreActions) {
                            PromptKitButtonText("More")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    PromptInputSubmit(onStop = onStop)
                }
            }
            upload.lastError?.let {
                BasicText(
                    text = it,
                    style = PromptTypography.textXsRegular.copy(color = PromptKitTheme.colors.foreground),
                )
            }
        }
        FileUploadContent(Modifier.matchParentSize())
    }
}
