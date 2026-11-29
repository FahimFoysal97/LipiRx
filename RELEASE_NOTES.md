# LipiRx v0.6.6 - On-Device ML Kit Pre-OCR, WebP Image Compression, LiteRT Hardware Acceleration & SAF Scoped Storage

LipiRx v0.6.6 delivers major performance, vision processing, and edge AI improvements. It introduces native On-Device ML Kit Text Recognition for instant local OCR pre-passes, automatic WebP image scaling to cut network payload sizes by 70%+, LiteRT NPU/GPU hardware acceleration fallbacks, persistent Storage Access Framework (SAF) model directory access, and dynamic per-agent strategy re-assignment.

### ✨ New
- **On-Device ML Kit Pre-OCR (`OnDeviceOcrEngine`)**: Integrated Google ML Kit Text Recognition on Android to perform fast (~50ms) local handwriting extraction as a pre-pass before running local SLMs or cloud Vision APIs.
- **Image Preprocessing & WebP Scaling (`PlatformUtils`)**: Added `compressAndScalePrescriptionImage` to automatically scale high-resolution camera photos to 1024px max-edge and compress bytes into lossy WebP format, reducing upload bandwidth by 70%+ and accelerating cloud Vision responses.
- **LiteRT Hardware Acceleration Delegates (`OnDeviceLlmEngine`)**: Upgraded `OnDeviceLlmEngine` to dynamically attempt hardware backends in sequence (`NPU` $\rightarrow$ `GPU` $\rightarrow$ `CPU`), validating native engine conversation initialization to automatically fall back if an NPU driver is unsupported.
- **Persistent SAF Scoped Storage Directory Access**: Enhanced `FolderPicker` and `PlatformUtils` to acquire persistable SAF URI permissions (`takePersistableUriPermission`), query system cursors via `ContentResolver` / `DocumentFile`, and copy SAF file descriptors so local `.litertlm` model files in custom folders (such as `/storage/emulated/0/Models`) are reliably detected and loaded.
- **Dynamic Strategy Re-assignment (`ManageOnDeviceStrategyUseCase`)**: Updated strategy selection to automatically re-assign per-agent providers (e.g. switching all 4 agents to `On-Device SLM` when `ON_DEVICE_ONLY` is picked, or restoring cloud providers when `CLOUD_ONLY` is selected) and resolve actual installed `.litertlm` model paths.

### 🚀 Improved
- **Real-Time Settings UI Sync**: `SettingsViewModel` automatically reloads per-agent tool configurations and notifies Compose UI state immediately when switching AI execution strategies.
- **Expanded Model File Extensions**: `scanInstalledOnDeviceModels` supports `.litertlm`, `.tflite`, `.bin`, `.gguf`, `.task`, `.model`, and `.onnx` formats across direct folders and sub-directories.
- **Manifest Permissions**: Added `READ_EXTERNAL_STORAGE` and `MANAGE_EXTERNAL_STORAGE` declarations for Android external directory compatibility.

**Full Changelog**: https://github.com/FahimFoysal97/LipiRx/compare/v0.6.5...v0.6.6
