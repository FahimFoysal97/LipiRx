package com.snehonir.lipirx.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.snehonir.lipirx.presentation.common.rememberImagePicker
import org.koin.compose.viewmodel.koinViewModel

/**
 * Screen composable displaying home prescription capture empty state and image selection launchers.
 *
 * @param viewModel Home ViewModel instance.
 * @param onOpenSettings Callback navigating to Settings screen.
 * @param onHistoryClick Callback navigating to scan history screen.
 * @param onImageCaptured Callback navigating to image preview screen upon selecting a photo.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = koinViewModel(),
    onOpenSettings: () -> Unit,
    onHistoryClick: () -> Unit,
    onImageCaptured: () -> Unit
) {
    LaunchedEffect(Unit) {
        viewModel.loadHistoryCount()
    }
    val imagePicker = rememberImagePicker { imageBytes ->
        viewModel.onImageSelected(imageBytes)
        onImageCaptured()
    }

    EmptyStateView(
        onOpenSettings = onOpenSettings,
        onTakePhoto = { imagePicker.launchCamera() },
        onChooseGallery = { imagePicker.launchGallery() },
        onHistoryClick = {
            viewModel.loadHistoryCount()
            onHistoryClick()
        }
    )
}
