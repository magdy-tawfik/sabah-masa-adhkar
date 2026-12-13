# Work log

## 1.0.0

- New independent Kotlin / Compose Android app; existing adhkar apps unchanged.
- Claude Opus reviewed the local-date key and counter/worker architecture. Room uses an insert-ignore plus an atomic update inside a transaction for compatibility with the SQLite version on Android 8. Gemini drafted the regression matrix.
- The owner asked for virtue text only; citations remain in the repository, not the APK UI.
- Split Quran verses from invocations on screen, with an Arabic-specific Quran typeface and no justification. CI uses a narrow viewport to catch wrapping regressions.
- Signed distribution builds are stored as CI artifacts for validation first; GitHub release publication is separate.

## v2 batch 1 (development branch)

- Added three distinct haptic patterns tied to confirmed Room writes: one light tap, a double pulse every tenth repetition, and a three-pulse completion pattern. Physical pocket / screen-off input is not claimed; the controls operate while the app is visible and touch input is enabled.
- Persist the last active group for a cold return. Room still owns the exact count and derives the current dhikr after a call, Activity recreation or process restart. Explicit return home clears the remembered group.
- Retain the worker’s per-day `unfinished` check before notification, and also remove an already-shown notification as soon as the current set finishes.

## Opus visual identity

- Added «سكينة الزيتون» ivory/olive design, Quran-safe type, leaf-only progress, number-only counter, oil pulse, quiet completion, and history dots without streaks. Optional system wallpaper colors default off.
- Kept the approved virtue interaction. No Sonnet elements and no streak, grace rule, badges, points or comparison.
