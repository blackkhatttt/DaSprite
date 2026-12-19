# DaSprite

DaSprite is an Android-first pixel art editor.

## Current prototype (0.1.0)

- 32×32 transparent pixel canvas
- Pencil, eraser and flood-fill tools
- Color palette
- Optional pixel grid
- Undo and clear
- PNG export to Pictures/DaSprite

## Build with GitHub Actions

1. Open the **Actions** tab.
2. Select **Build DaSprite APK**.
3. Press **Run workflow** (or push a commit to main).
4. Open the completed run and download the **DaSprite-debug** artifact.
5. Extract the ZIP and install the APK on an Android device.

## Local build requirements

- JDK 17
- Android SDK 35
- Gradle 8.9

Run:

```bash
gradle assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap

- Configurable canvas sizes
- Zoom and pan
- Layers
- Animation timeline and onion skin
- Sprite sheet export
- Native `.dsprite` project format
