# VPet Mobile — Android Pixel Art Character Customizer

Android Native application (**Kotlin + Jetpack Compose + Material 3 + MVVM**) for customizing pixel-art characters and previewing horizontal PNG spritesheet animations from the `vper` asset pack.

## Features
- **Pixel-Perfect Preview (`FilterQuality.None`):** Nearest-neighbor rendering (6x–8x magnification, anti-aliasing disabled) over a toggleable checkerboard or dark studio background.
- **Character Customization:**
  - Body Type (`chibi`, `standard`, `tall`)
  - Gender (`female`, `male`)
  - Hair Style (`short`, `medium`, `long`)
  - Skin Tone (`light`, `tan`, `dark` with visual color swatches)
- **Live Sprite Animation Engine:** Coroutine-driven playback (`2–16 FPS` slider, Play/Pause, automatic `frameCount = width / height` slicing) with a small `LruCache` (max 6 sheets) that recycles evicted `Bitmap` frames automatically.
- **Dual Asset Sources:**
  - Bundled `app/src/main/assets/vper/` (30 spritesheets already included from `vper/animations/spritesheets/`).
  - External folder picker via **Storage Access Framework (SAF)** — supports both nested `animations/spritesheets/{skin_tone}/` and flat `vper/` layouts.
- **Safe Missing-Asset Handling:** Displays a non-crashing placeholder overlay if a variant has not been exported yet, plus green availability indicators on animation chips.
- **Export & Share:** Save character configuration as `.json`, save the active `.png` spritesheet, or share it via Android Share Sheet (`FileProvider`).

## Naming Convention (`vper`)
```text
{body_type}_{gender}_{hair_style}_{skin_tone}_{anim_name}.png
```
Example: `standard_female_long_light_idle.png` (`128×32` = 4 frames of `32×32`).

## Updating `vper` Assets & Building APK

1. Copy your latest `vper` spritesheets into `app/src/main/assets/vper/`:
   ```bash
   mkdir -p app/src/main/assets/vper/animations/spritesheets
   cp -r /path/to/vper/animations/spritesheets/* app/src/main/assets/vper/animations/spritesheets/
   ```
   *(Or open any external `vper` folder directly inside the app using the folder icon in the top bar!)*

2. Open `/home/minwell0309/vpet-mobile` in **Android Studio** (or build via Gradle with Android SDK 35 + JDK 17+):
   ```bash
   ./gradlew assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`.
