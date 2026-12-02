# LipiRx v0.6.7 - Interactive Pharmacist Review Flow, Live Execution Feedback & Engine Architecture Refactor

LipiRx v0.6.7 introduces a comprehensive interactive pharmacist review flow, a live agent execution ticker, resilient coroutine cancellation handling, and architectural refactorings across Koin dependency injection and engine session management.

### ✨ New
- **Interactive Pharmacist Review Workflow (`ReviewModel`)**: Added `ReviewState`, `CardReview`, and `UndoEntry` models to manage pharmacist sign-off state, item flag confirmations, duplicate generic detection, and step-by-step review undoing.
- **Enhanced Medicine Card Action Box & Badges (`MedicineItemCard`)**: Integrated review action boxes (`UnclearBox`, `DuplicateBox`), review status badges, assignment animations for typing text, rolling dose digits, and bulk "Check all clear" action in `MedicineListView`.
- **Dynamic Analysis Header & Live Ticker (`AnalysisHeader`)**: Enhanced `AnalysisHeader` with dynamic sign-off titles, `ResultPill` status indicators, and an animated live feed ticker (`LiveFeedLine`) displaying real-time agent activity and feedback.
- **Bulk Action & Undo Notifications**: Implemented bulk sign-off capabilities and snackbar notifications with single-tap undo support for pharmacist review actions.

### 🚀 Improved
- **Execution Token Tracking & Session Resilience (`PrescriptionSessionState`)**: Updated pipeline session state with token tracking and exception handling to safely process cancellations and pipeline failures.
- **On-Device OCR Cancellation & Coroutine Exception Propagation (`OnDeviceOcrEngine`)**: Replaced `runCatching` with explicit `try-catch` blocks to properly rethrow `CancellationException` during coroutine cancellations and propagate text recognition errors.
- **Koin Context Dependency Resolution**: Replaced manual `initOnDeviceEngineContext` calls with Koin `GlobalContext` resolution in `OnDeviceLlmEngine.android.kt` and streamlined application startup in `LipiRxApplication`.
- **Safety Auditor Filtering Optimization**: Refactored flagged item filtering using lazy evaluation sequences in `KoogRxSupervisorEngine`.
- **Code & String Resource Cleanups**: Consolidated localized string resources for review UI states, live execution feed messages, sign-off prompts, and cleaned up AI service string template formatting.

**Full Changelog**: https://github.com/FahimFoysal97/LipiRx/compare/v0.6.6...v0.6.7
