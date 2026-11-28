# VPet Mobile — Stardew Valley Style Character Creator (Android Native)

Android Native **Character Creator** (**Kotlin + Jetpack Compose + MVVM**) styled as a **16-bit Cozy RPG (Stardew Valley wood & parchment UI)** using pixel-art spritesheets from the `vper` asset pack.

## Highlights
- **Pure Character Creator UX (No Technical Controls):** No animation list or FPS slider cluttering the screen — users interact purely with appearance traits (Gender, Body Type, Hairstyle, Skin Tone, Character Name, and Randomize).
- **Ambient Living Preview:**
  - Smoothly breathes in `idle` (6 FPS) and automatically triggers `blink` every 3–4 seconds.
  - Plays a 1-cycle celebratory `happy` reaction whenever the user changes appearance or presses **Ngẫu nhiên**.
  - Tap directly on the character in the Preview Window to trigger a random `happy` or `talk` reaction.
- **16-bit Wood & Parchment UI (`RoundedCornerShape(0.dp)`):**
  - Custom `StardewPanel`, `StardewWoodBox`, `StardewButton` (2dp press-down + inverted bevel), `StardewSelectorRow` (`< Value (1/3) >`), `StardewSkinSwatch` (blinking golden border + downward pixel arrow), and `StardewTextInput`.
  - Pixel fonts (`VT323` + `Press Start 2P`) and pixel-perfect `FilterQuality.None` rendering at `8x` scale on a hand-drawn 16-bit grass pedestal.
- **Memory-Safe Bitmap Pipeline:** Small `LruCache` (max 6 sheets) with automatic `Bitmap.recycle()` on eviction, `inScaled = false`, and graceful non-crashing fallback when a variant isn't exported yet.
- **Dual Asset Sources & Export:** Bundled `app/src/main/assets/vper/` + SAF external folder support, plus JSON profile export and PNG spritesheet save/share.

## Build APK
- **GitHub Actions:** Download the latest `vpet-mobile-debug-apk` artifact from the **Actions** tab.
- **Local:**
  ```bash
  ./build_apk.sh
  # Or refresh assets from a custom vper folder first:
  ./build_apk.sh /path/to/vper
  ```
