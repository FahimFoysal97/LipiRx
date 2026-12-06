package com.snehonir.lipirx.presentation.common

import androidx.compose.runtime.Composable

/** Interface contract for launching camera capture or gallery image selection. */
interface ImagePickerState {
    /** Launches native camera capture. */
    fun launchCamera()

    /** Launches native photo gallery picker. */
    fun launchGallery()
}

/** Remembers platform-specific camera and gallery image picker. */
@Composable
expect fun rememberImagePicker(
    onImagePicked: (ByteArray) -> Unit
): ImagePickerState
