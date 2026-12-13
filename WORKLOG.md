# Work log

## 1.0.0

- New independent Kotlin / Compose Android app; existing adhkar apps unchanged.
- Claude Opus reviewed the local-date key and counter/worker architecture. Room uses an insert-ignore plus an atomic update inside a transaction for compatibility with the SQLite version on Android 8. Gemini drafted the regression matrix.
- The owner asked for virtue text only; citations remain in the repository, not the APK UI.
- Split Quran verses from invocations on screen, with an Arabic-specific Quran typeface and no justification. CI uses a narrow viewport to catch wrapping regressions.
- Signed distribution builds are stored as CI artifacts for validation first; GitHub release publication is separate.
