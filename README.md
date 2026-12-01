# Flint Launcher

> A modern, standalone **Minecraft: Java Edition** launcher for Android built with Jetpack Compose and Material Design 3.

## Key Features

- **Inbuilt MobileGlues Renderer**: Pre-bundled `libmobileglues.so` and `libmobileglues_info_getter.so` across `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`, ready for Sodium and Iris Shaders out of the box.
- **Standalone Architecture**: Operates completely independently with no remote update popups or external update polling.
- **Persistent Left Navigation Rail**: Smooth floating navigation sidebar anchored across Home, Assets, Downloads, Instances, Settings, and Info.
- **Split Assets & Downloads**: Browse and install mods, shaders, resource packs, and modpacks from Modrinth & CurseForge, and manage local instance files in a dedicated Downloads dashboard.
- **Dynamic Island / Display Cutout Safety**: Automatic hardware cutout inset handling plus a customizable `0–40 dp` padding slider in Settings.
- **Bundled Java Runtimes**: Supports JRE 8, 17, 21, and 25 for legacy and modern Minecraft Java versions.

## Build Instructions (For Developers)

### Requirements

- Android Studio **Ladybug** or newer (or command-line Android SDK + NDK)
- **Minimum API level**: 26
- **Target API level**: 35
- **JDK**: 17+

### Build Steps

```bash
git clone https://github.com/XhilousXD/FlintLauncher.git
cd FlintLauncher
./gradlew :FlintLauncher:assembleDebug
```

## License

This project is licensed under the **[GNU General Public License v3.0](LICENSE)**.

### Acknowledgements

- **PojavLauncher** — Core Android JVM launching backend ([LGPL-3.0](https://github.com/PojavLauncherTeam/PojavLauncher))
- **MobileGlues** — OpenGL-on-GLES translation layer for modern shaders
- **Fold Craft Launcher (FCL)** & **HMCL** — Launcher utilities and mod/modpack ecosystem references
- **LWJGL** & **SDL3 / sdl2-compat** — Input, windowing, and audio bridges
