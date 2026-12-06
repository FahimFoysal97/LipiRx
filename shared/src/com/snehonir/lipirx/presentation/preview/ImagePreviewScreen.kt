package com.snehonir.lipirx.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.snehonir.lipirx.presentation.common.rememberImagePicker
import org.koin.compose.viewmodel.koinViewModel

/**
 * Screen composable displaying prescription image preview, strategy selection, and analysis pipeline launch controls.
 *
 * @param viewModel ViewModel instance managing image preview state.
 * @param onOpenSettings Callback opening Settings screen.
 * @param onZoom Callback opening zoom dialog.
 * @param onStartAnalysis Callback launching prescription scan pipeline.
 * @param onClear Callback clearing active image preview.
 */
@Composable
fun ImagePreviewScreen(
    viewModel: ImagePreviewViewModel = koinViewModel(),
    onOpenSettings: () -> Unit,
    onZoom: () -> Unit,
    onStartAnalysis: () -> Unit,
    onClear: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshAgentConfigs()
    }

    val imagePicker = rememberImagePicker { imageBytes ->
        viewModel.onImageSelected(imageBytes)
    }

    val bytes = uiState.imageByteArray
    if (bytes != null) {
        ImagePreviewAndProcessView(
            imageByteArray = bytes,
            errorMessage = uiState.errorMessage,
            isRetryableError = uiState.isRetryableError,
            agentConfigs = uiState.agentConfigs,
            onOpenSettings = onOpenSettings,
            onZoom = onZoom,
            onAnalyze = {
                viewModel.processSelectedImage { started ->
                    if (started) {
                        onStartAnalysis()
                    }
                }
            },
            onRetake = { imagePicker.launchCamera() },
            onChange = { imagePicker.launchGallery() },
            onClear = {
                viewModel.clearSelectedImage()
                onClear()
            }
        )
    }
}
