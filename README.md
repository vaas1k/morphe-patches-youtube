# vaas1k YouTube Patches

Personal Morphe add-on patch bundle for YouTube Android.

## ❓ About

Personal add-on patches for YouTube Android, built to be applied alongside the official [Morphe Patches](https://github.com/MorpheApp/morphe-patches) in a single patch run using Morphe Manager or Morphe CLI.

### How to use these patches

Click the button below, or manually add this repo URL to Morphe Manager: `https://github.com/vaas1k/morphe-patches-youtube`

<a href="https://morphe.software/add-source?github=vaas1k/morphe-patches-youtube">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## 🩹 Patches list

<!-- PATCHES_START -->
> **[v1.1.1](https://github.com/vaas1k/morphe-patches-youtube/releases/tag/v1.1.1)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**2 patches** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**YouTube**](PATCHES.md#youtube-comgoogleandroidyoutube) | 2 | — | [`com.google.android.youtube`](https://play.google.com/store/apps/details?id=com.google.android.youtube) |
<!-- PATCHES_END -->

## 🛡️ Antivirus Scan

<!-- AV_SCAN_START -->
_Scan report will be published automatically on release._
<!-- AV_SCAN_END -->

### 🛠️ Building locally

- Set JDK 21 and Android SDK (`JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"`, `ANDROID_HOME="$HOME/Library/Android/sdk"` on macOS).
- Run `./gradlew :patches:buildAndroid --no-daemon` (or use [`scripts/build-and-patch-dev.sh`](scripts/build-and-patch-dev.sh) to build and patch a side-by-side `YouTube Dev` APK).
- The built patches `.mpp` file is found in `patches/build/libs/patches-*.mpp`.
- Patch using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop) or Morphe Manager together with the official Morphe Patches bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📚 Documentation & Wiki

Full developer documentation lives in [`docs/wiki/`](docs/wiki) (and mirrors to the [GitHub Wiki](https://github.com/vaas1k/morphe-patches-youtube/wiki)):

- [Home](docs/wiki/Home.md) — Overview & patch index
- [Architecture and Patches](docs/wiki/Architecture-and-Patches.md) — Add-on architecture, hooks, and runtime internals
- [Development and Patching Guide](docs/wiki/Development-and-Patching-Guide.md) — macOS build, side-by-side CLI patching, DEX checks, and smali pitfalls
- [YouTube Internals and Pitfalls](docs/wiki/YouTube-Internals-and-Pitfalls.md) — `ElementProtoParser`, `ByteStore$CppProxy`, and Innertube findings
- [Android and HyperOS Testing](docs/wiki/Android-HyperOS-Testing.md) — `adb` deep links, 128 KiB logcat streaming, and verification checklist
- [Release and CI](docs/wiki/Release-and-CI.md) — Semantic release, `main`/`dev` backmerge, and Wiki sync

Helper scripts in [`scripts/`](scripts):
- [`scripts/build-and-patch-dev.sh`](scripts/build-and-patch-dev.sh) — Build `.mpp` and patch side-by-side `app.morphe.android.youtube.dev`
- [`scripts/adb-debug-watch.sh`](scripts/adb-debug-watch.sh) — Stream filtered `logcat` live while opening a test URL
- [`scripts/sync-wiki.sh`](scripts/sync-wiki.sh) — Push [`docs/wiki/`](docs/wiki) pages to `.wiki.git`

## 📜 License

vaas1k YouTube Patches are licensed under the [GNU General Public License v3.0](LICENSE)
