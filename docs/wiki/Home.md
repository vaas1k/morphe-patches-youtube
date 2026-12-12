# vaas1k Morphe YouTube Patches Wiki

Personal Morphe add-on patch bundle for **YouTube Android** (`com.google.android.youtube`), designed to be applied alongside the official [Morphe Patches](https://github.com/MorpheApp/morphe-patches) in a single patch run via Morphe Manager or Morphe CLI.

## Morphe Manager Source

Add this repository URL in **Morphe Manager -> Sources -> Add**:

```text
https://github.com/vaas1k/morphe-patches-youtube
```

## Included Patches

| Patch | Summary | Default | Setting Key |
| :--- | :--- | :--- | :--- |
| **Expand Read More** | Expands truncated video titles, descriptions (`Read more` / `See more` / `...more`), comments, posts, and server-ellipsized Element cards immediately and in full. Fetches missing full titles/descriptions when truncated server-side. | `true` | `morphe_expand_read_more` |
| **Gemini Ask** | Adds a Gemini button to the video player overlay (or legacy player controls) that shares `https://youtu.be/<videoId>` directly to the Gemini app (`com.google.android.apps.bard`). | `true` | `morphe_gemini_button` |

## Documentation Map

- **[Architecture and Patches](Architecture-and-Patches)** — Repository structure, Morphe add-on classloader/stub model, and how `Expand Read More` & `Gemini Ask` work end-to-end.
- **[Development and Patching Guide](Development-and-Patching-Guide)** — macOS build environment, side-by-side `YouTube Dev` CLI patching, DEX verification with `dexlib2`, and Morphe smali/Kotlin pitfalls.
- **[YouTube Internals and Pitfalls](YouTube-Internals-and-Pitfalls)** — `ElementProtoParser`, `ByteStore$CppProxy` protobuf state wiring (`{0x10, 0x01}`), and Innertube `fields=`-filtered `/next` vs `/player` quirks.
- **[Android and HyperOS Testing](Android-HyperOS-Testing)** — Testing on Android / HyperOS devices (`adb` deep links, live logcat streaming for 128 KiB ring buffers, `screencap` wakefulness checks).
- **[Release and CI](Release-and-CI)** — `main`/`dev` branching, semantic-release conventional commits, bundle generation, and automated Wiki sync.
