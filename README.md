<div align="center">

# Lychee Client Mobile (Android)

[![Client Website](https://img.shields.io/badge/Website-client.lycheemc.fun-E11D48?style=flat-square)](https://client.lycheemc.fun)
[![APK Releases](https://img.shields.io/badge/Releases-Latest%20APK-171A23?style=flat-square)](https://github.com/Viraj0071/lychee-client-mobile/releases/latest)
[![License](https://img.shields.io/badge/License-LGPLv3-171A23?style=flat-square)](./LICENSE)
[![LycheeMC](https://img.shields.io/badge/Server-play.lycheemc.fun-10B981?style=flat-square)](https://www.lycheemc.fun)

</div>

**Lychee Client Mobile** is the Android edition of **Lychee Client**, enabling **Minecraft: Java Edition** gameplay on Android devices with customizable on-screen touch controls, Fabric/Forge/NeoForge mod support, offline and Microsoft authentication, and **LycheeMC (`play.lycheemc.fun`)** pinned in your Multiplayer server list.

Built on [MojoLauncher](https://github.com/MojoLauncher/MojoLauncher) and [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher) under the **GNU Lesser General Public License v3.0 (LGPLv3)**.

---

## Features
- **Touch Controls & Custom Control Editor:** Built-in Pojav/Mojo-style virtual buttons, mouse pointer mode, and full layout customization (`Custom controls`).
- **Minecraft Java Edition on Android:** Launch modern and classic releases with GL4ES, LTW (OpenGL ES 3), and Zink renderers.
- **LycheeMC Integrated:** Pins `play.lycheemc.fun` to your server list automatically and links directly to the Lychee Client website and Discord (`https://discord.gg/tW4gKD4Brv`).
- **Mod & Modpack Support:** Supports Fabric, Forge, NeoForge, OptiFine, and Modrinth mod/modpack installs.

## Building APKs (GitHub Actions)
Pushing this repository to GitHub (or triggering the **Build Lychee Client Mobile APK** workflow manually in the **Actions** tab) automatically compiles and publishes:
- `Lychee-Client-Mobile.apk` (with bundled Java runtime — recommended)
- `Lychee-Client-Mobile-NoRuntime.apk` (smaller APK; downloads runtime when needed)

To build locally with Android SDK + NDK `29.0.14206865` installed and submodules initialized:
```bash
git submodule update --init --recursive
./gradlew :app_mojo:assembleFullRelease
```

## License & Credits
- Licensed under [GNU LGPLv3](./LICENSE) (same as upstream [MojoLauncher](https://github.com/MojoLauncher/MojoLauncher) and [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher)).
- All third-party component notices and licenses are preserved in `app_mojo/src/main/assets/licenses/` and upstream repositories.
