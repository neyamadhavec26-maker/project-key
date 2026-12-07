# buttonoo

Remap the Essential Key on Nothing phones to any action, on any press pattern.

Single, double, triple, and quadruple press, plus long press (hold) — each can launch an app, open a system shortcut, toggle the torch, change volume or brightness, cycle the ringer mode, fire the voice assistant, control media playback, capture a screenshot, or open a quick vertical App Column picker. An edge confirmation pill shows what fired.

Built natively for Android with **Kotlin**, **Jetpack Compose**, **Android DataStore**, and a privacy-first **AccessibilityService** (`KeyRemapService`).

## Features

- **5 Press Patterns**: Single, Double, Triple, Quadruple press, and Long Press (Hold) with configurable multi-press and hold timing thresholds.
- **Native Action Executor**: Launch installed apps, open system shortcuts, toggle camera torch, adjust volume/brightness, cycle ringer mode, trigger voice assistant, media controls, screenshots, and App Column quick launcher.
- **Hardware Key Simulator**: Test all 5 patterns, gesture classifier timing, App Column launcher, and edge confirmation pill directly in the app.
- **Freeing the Single Press**: Built-in guide with App Info deep-links for Nothing Essential packages, Wireless ADB steps, Shizuku detection, and reversible manual ADB commands.
- **Privacy First**: Zero network usage, zero analytics, and `KeyRemapService` never requests window content (`canRetrieveWindowContent="false"`). Configuration is persisted locally in Android DataStore.

## Building

```bash
gradle :app:assembleDebug
```

## Licence

GPL-3.0-or-later. See [LICENSE](LICENSE).
