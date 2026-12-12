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
> **[v1.0.0](https://github.com/vaas1k/morphe-patches-youtube/releases/tag/v1.0.0)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**2 patches** across **1 app**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**YouTube**](PATCHES.md#youtube-comgoogleandroidyoutube) | 2 | — | [`com.google.android.youtube`](https://play.google.com/store/apps/details?id=com.google.android.youtube) |
<!-- PATCHES_END -->

### 🛠️ Building locally

- Run `./gradlew buildAndroid`
- The built patches `.mpp` file is found in `patches/build/libs/patches-*.mpp`
- Patch using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop) or Morphe Manager together with the official Morphe Patches bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

vaas1k YouTube Patches are licensed under the [GNU General Public License v3.0](LICENSE)
