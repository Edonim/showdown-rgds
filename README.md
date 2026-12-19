# Showdown!

Native Android Pokémon Showdown client for the AYN Thor dual-screen handheld.

<p align="center"><img width="49%" src="media/showdown-battle-live-both-sides.png?v=1afa7a1239302d36" alt="Live Gen 9 battle with both Pokémon visible, paired with its matching move-selection screen"> <img width="49%" src="media/showdown-battle-party-live-both-sides.png?v=486dcecbe60d0d8b" alt="The same live battle with both Pokémon visible, paired with its matching six-Pokémon party screen"></p>

## Hardware target

- Upper display: 1920 × 1080 pixels, 152.4 mm diagonal, 120 Hz.
- Lower display: 1240 × 1080 pixels, 99.6 mm diagonal, 60 Hz.
- Closed enclosure: 150 × 94 × 25.6 mm, approximately 380 g.

The active panel areas are approximately 132.83 × 74.72 mm on top and 75.11 × 65.42 mm on the bottom, derived from the listed diagonals and native pixel aspect ratios.

## Build

```sh
./scripts/setup-android.sh
./scripts/create-ayn-thor-avd.sh
AEMU_SOURCE_ROOT=/path/to/aemu ./scripts/build-ayn-thor-emulator-overlay.sh
./scripts/run-ayn-thor-avd.sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Support the project

If this client is useful to you, [sponsor the project on GitHub](https://github.com/sponsors/castdrian) or [support it on Ko-fi](https://ko-fi.com/castdrian).

## Audio credits

The optional announcer clips come from [pbrchase](https://github.com/chfoo/pbrchase), using the English Pokémon Battle Revolution voice-track archive referenced by that project.

## Anbernic RG DS (2 x 640 x 480)

The controller deck is shown on whichever screen does not host the battle scene. If that screen is the
default display (which Android will not accept as a Presentation target), the deck runs in a small
companion activity launched on it. Text floors shrink on compact panels. Untested on hardware, so please
report what you see.

## Classic 2D sprites and the offline pack

The sprite style entry of the in-game menu now cycles between the HD-first 3D sprites and **Classic 2D**
(animated Gen 5 style sprites, Gen 1 to 9). Classic 2D asks one source only, so it loads much faster.

To make it fully offline, build the pack on a computer with `python3 tools/build_sprite_pack.py --out <folder>`
and copy the resulting `ShowdownSprites` folder to the root of the internal storage or of the SD card (or into the
app's own `Android/data/dev.adrian.showdown/files/` folder, which needs no permission). Reading a folder outside the
app needs the "All files access" permission, which the app asks for once. Sprites missing from the pack, or no pack
at all, fall back to the online source.
