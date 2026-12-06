package com.snehonir.lipirx.data.local

import com.snehonir.lipirx.data.remote.dto.ModelInfoDto

/** Returns current platform epoch timestamp in milliseconds. */
expect fun getPlatformEpochMillis(): Long

/** Formats epoch timestamp in milliseconds to localized date-time string. */
expect fun formatEpochMillisToDateTime(epochMillis: Long): String

/** Scans local storage directories for installed .litertlm on-device SLM weight files. */
expect fun scanInstalledOnDeviceModels(customDirectoryPath: String? = null): List<ModelInfoDto>

/** Scales and compresses prescription camera images to WebP format to minimize upload bandwidth. */
expect fun compressAndScalePrescriptionImage(imageBytes: ByteArray, maxDimensionPx: Int = 1024, quality: Int = 80): ByteArray
