# Tessera (`tessera-widgets`)

Modular Android home screen widget studio built with **Kotlin** and **Jetpack Compose**, inspired by Material 3 Expressive geometry, Pixel glanceability, and customizable widget stacks.

## Widget & Studio Highlights
- **Smart Stack & Core Widgets:** Universal stack container (up to 7 mixed widgets), At a Glance capsule, expressive & analog clocks, weather & AQI, retro media deck, battery/BLE hub, habit heatmap, agenda/notes, screen time, steps, focus timer, and quick toggles.
- **Design Worlds:** Material 3 Expressive, Pixel Ambient, Nothing Dot-Matrix, Minimal Editorial, Pastel Feast, Retro Deck, and Glass Bento.
- **Tessera Studio:** Live wallpaper preview, polygon shape & typography controls, stack reordering/context rules, and `.kwgt` preset inspection.

## Multi-Module Architecture
```text
tessera-widgets/
├── app/               # MainActivity, Navigation, Theme, Screens & ViewModel
├── core/
│   ├── blueprint/     # WidgetBlueprint model, evaluator, built-in presets, KWGT inspector
│   ├── data/          # Open-Meteo weather client & local data layer
│   └── renderer/      # RemoteViews layouts, vector art factory, binder budget guard
```
Includes **10 unit & instrumented test files** covering blueprint evaluation, KWGT preset parsing, Open-Meteo weather client, binder budget safety, and ViewModel/UI flows.

## Build & Test
Open the project in Android Studio (JDK 17+) or run via Gradle:
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

## Stack
Kotlin, Jetpack Compose, Material 3, Android RemoteViews, Open-Meteo API, Gradle Kotlin DSL.

## License
MIT (add `LICENSE` file in GitHub UI).
