> [!IMPORTANT]
> Этот репозиторий **переехал и заархивирован**. Все патчи (YouTube add-on, VK Видео, VK Видео Android TV и VK Zen) теперь собираются в едином монорепозитории **[vaas1k/morphe-patches](https://github.com/vaas1k/morphe-patches)**.
>
> Новый URL источника для Morphe Manager:
> ```text
> https://raw.githubusercontent.com/vaas1k/morphe-patches/main/patches-bundle.json
> ```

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
[![Jotti AV: 14/14 clean](https://img.shields.io/badge/Jotti%20AV-14%2F14%20clean-brightgreen?style=flat-square)](https://virusscan.jotti.org/en-US/filescanjob/3ftiho5gly)

| File | Release | Result | Scan date | SHA-256 | Report |
|---|---|---|---|---|---|
| `patches-1.1.1.mpp` | `v1.1.1` | Clean (`0/14` threats) | December 25, 2026 at 12:51:54 PM GMT+1 | `2821435c1a7c3036a1876967ff1b7c1181401e5b0c07f30b32c5c1c5cac83cfc` | [Open Jotti report ↗](https://virusscan.jotti.org/en-US/filescanjob/3ftiho5gly) |

<details>
<summary>Detailed scan results (14 antivirus engines)</summary>

| Engine | Signatures | Verdict |
|---|---|---|
| Avast | Dec 25, 2026 | Clean |
| BitDefender | Dec 25, 2026 | Clean |
| ClamAV | Dec 24, 2026 | Clean |
| Cyren | Dec 25, 2026 | Clean |
| Dr. Web | Dec 25, 2026 | Clean |
| eScan | Dec 25, 2026 | Clean |
| Fortinet | Dec 25, 2026 | Clean |
| G DATA | Dec 25, 2026 | Clean |
| Ikarus | Dec 25, 2026 | Clean |
| K7 AV | Dec 25, 2026 | Clean |
| Kaspersky | Dec 25, 2026 | Clean |
| Trend Micro | Dec 24, 2026 | Clean |
| VBA32 | Dec 25, 2026 | Clean |
| ZXCore | Dec 25, 2026 | Clean |

</details>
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
