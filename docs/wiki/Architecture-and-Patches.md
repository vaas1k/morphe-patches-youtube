# Architecture and Patches

## Repository Structure

```text
morphe-patches-youtube/
├── patches/src/main/kotlin/app/vaas1k/morphe/patches/
│   ├── shared/
│   │   ├── AddOnPreferences.kt          # Merges <screen> entries into morphe_addon_prefs.xml
│   │   └── Constants.kt                 # COMPATIBILITY_YOUTUBE target
│   └── youtube/
│       ├── expandreadmore/
│       │   ├── ExpandReadMorePatch.kt   # Bytecode hooks & preferences
│       │   └── Fingerprints.kt          # Smali fingerprints for Litho/Multiplatform/ByteStore/Proto
│       ├── geminiask/
│       │   └── GeminiAskPatch.kt        # Vector drawable, preferences, RegisterAddOns hook
│       └── shared/
│           └── Fingerprints.kt          # RegisterAddOnsFingerprint
├── extensions/extension/
│   ├── stub/                            # compileOnly stubs for official Morphe runtime classes
│   └── src/main/java/app/vaas1k/morphe/extension/youtube/
│       ├── ExpandReadMore.java          # Litho, TextView, ByteStore, ElementProtoParser runtime hooks
│       ├── ProtoWireRewriter.java       # Zero-schema protobuf wire-level truncated string rewriter
│       ├── VideoFullTextFetcher.java    # Innertube /next + /oembed fetcher & Litho relayout trigger
│       └── GeminiAsk.java               # Player overlay / legacy button handler
├── scripts/                             # Helper scripts for local build, dev patching, ADB log watch, Wiki sync
├── docs/wiki/                           # Source of truth for GitHub Wiki pages
└── .github/workflows/                   # Release + semantic-release + Wiki sync workflows
```

## Morphe Add-on Classloader & Stub Model

A Morphe add-on bundle runs inside an **isolated classloader** alongside the official Morphe extension runtime baked into the patched APK:

- Official Morphe runtime APIs (`BooleanSetting`, `VideoInformation`, `ContextInterface`, `AddOnApi`, `PlayerOverlayButton`, `LegacyPlayerControlsPatch`, `VideoState`, `LegacyPlayerControlButton`) are declared as `compileOnly` stubs under `extensions/extension/stub/`.
- At runtime in the patched YouTube APK, the official Morphe extension supplies those classes (the stubs are not packaged into `extension.mpe`).
- Optional reflection is used when calling classes that may or may not exist depending on which official patches were enabled (e.g., `app.morphe.extension.shared.patches.LithoRelayoutPatch#relayoutOutdatedTexts`).
- Patch settings are written to `morphe_addon_prefs.xml` via `appendAddOnPreferences(...)`, which the official Morphe Settings patch merges into Morphe settings in the app.

---

## Patch 1: Expand Read More

**Files:** `ExpandReadMorePatch.kt`, `Fingerprints.kt`, `ExpandReadMore.java`, `ProtoWireRewriter.java`, `VideoFullTextFetcher.java`  
**Setting:** `morphe_expand_read_more` (default `true`)

Because YouTube truncates text at multiple layers (Litho layout, native `TextView`, Multiplatform native paragraphs, client-side C++ `ByteStore` collapse state, and server-side truncated strings in Elements protobuf payloads), the patch hooks every layer consistently:

### 1. Litho `TextComponent` & `TextViewComponent`
- `TextComponentOnCreateLayoutFingerprint` hooks `onCreateLayout`:
  - `overrideMaxLines(int, CharSequence, Object)` uses `ContextInterface` (`patch_getIdentifier()`, `patch_getPathBuilder()`) to raise `maxLines` to `Integer.MAX_VALUE` for multi-line blocks, "Read more"/"See more" truncation cues, and 1-line content contexts (`video_lockup`, `lockup_metadata`, `video_metadata`, `description`, `comment`, `post`, `shorts`, etc.), while preserving UI chrome (`pivot_bar`, `chip`, `button`, `badge`, `duration`, `timestamp`, `tab_`, `menu`, etc.).
  - `overrideTruncationTextIfExpanded` clears custom "Read more"/"See more" labels when expanded.
  - `overrideEllipsizeIfExpanded` clears `TextUtils.TruncateAt` (`END`, `MARQUEE`, etc.) when `maxLines == Integer.MAX_VALUE`.
  - `onLithoTextLoaded(Object, CharSequence)` detects the watch-page header metadata line (`video_metadata` ending with `...more` / `…more` / `...ещё`) and appends the full video description inline via `SpannableStringBuilder` while preserving existing spans.
- `TextViewComponent` measure/bounds-defined (`overrideMaxLines`) and mount (`overrideMaxLinesForMount` returning `0`) hooks prevent late truncation during layout/mount.
- `ExpandableTextComponentInitialStateFingerprint` (`overrideInitialExpandedState`) forces expandable text components to initialize in `Boolean.TRUE` state.

### 2. Multiplatform Elements & Native Android TextViews
- `MultiplatformTextLayoutFingerprint` + `ParagraphHasTruncatedAltFingerprint` (`overrideMaxLinesIfFlagged`) removes line clamps when `maxLines >= 2` or `jniHasTruncatedAlt()` is true.
- `MultiplatformTextTypeLayoutFingerprint`, `LithoTextLayoutBuilderFingerprint`, `ExtraStaticLayoutBuilderFingerprint`, and `MultiplatformStaticLayoutFingerprint` (`overrideMultiLineMaxLines`) keep multi-line `StaticLayout.Builder` un-capped.
- `YouTubeTextViewTruncateRunFingerprint` (`expandYouTubeTextView`) and `setText` hooks on `YouTubeTextView` and `YouTubeAppCompatTextView` (`expandTextView`) uncap multi-line views and expandable 1-line views matched by resource entry name (`title`, `description`, `subtitle`, `body`, `content`, etc., excluding `duration`, `time`, `badge`, `tab`, `chip`, `button`, etc.).

### 3. `ByteStore$CppProxy` Structured Description State
- `ByteStoreSetBytesFingerprint`, `ByteStoreSetBytesWithMetadataFingerprint`, `ByteStoreGetBytesFingerprint`, and `ByteStoreCppProxyConstructorFingerprint` track active `ByteStore$CppProxy` instances via `registerByteStore` and rewrite state key `structured-description-body-state-id` (and matching `*description*state*` keys) to `EXPANDED_DESCRIPTION_STATE = {0x10, 0x01}`.

### 4. Elements Protobuf Payload Rewriting & Network Fetch
- `ElementProtoParserFingerprint` intercepts decoded Element protobuf `byte[]` payloads (`onElementLoaded`) and delegates to `ProtoWireRewriter.rewriteIfTruncated`.
- `ProtoWireRewriter` performs a zero-allocation fast pre-check for watch/description markers or ellipsis + `/vi/<id>` or `/vi_webp/<id>` markers, validates protobuf wire structure, isolates unique 11-char `videoId` subtrees, strips truncation markers (`"…"` / `"..."` / `"see more"` / `"read more"` / `"…more"` / localized equivalents), and matches prefixes against full titles/descriptions from `VideoFullTextFetcher`.
- `VideoFullTextFetcher` maintains an LRU cache (`512` entries, 10 min valid TTL / 1 min failure TTL) and fetches missing metadata asynchronously (or bounded blocking off the main thread) via `POST /youtubei/v1/next?prettyPrint=false&fields=...` (`WEB` client) with `youtubei.googleapis.com` and `/oembed` fallbacks. Once new full text arrives, it calls `LithoRelayoutPatch.relayoutOutdatedTexts()` on the main thread so already-mounted feed/watch cards refresh immediately.

---

## Patch 2: Gemini Ask

**Files:** `GeminiAskPatch.kt`, `GeminiAsk.java`, `RegisterAddOnsFingerprint` (`youtube/shared/Fingerprints.kt`)  
**Setting:** `morphe_gemini_button` (default `true`)

- Writes vector drawable `res/drawable/morphe_gemini_button.xml` and appends a switch preference after `morphe_external_downloader_overlay_button`.
- Hooks `AddOnManager.registerAddOns()` to invoke `GeminiAsk.register()`, registering both modern `PlayerOverlayButton` (`!LegacyPlayerControlsPatch.RESTORE_OLD_PLAYER_BUTTONS`) and legacy player controls listeners (`AddOnApi.createLegacyButton`).
- On click, builds an `ACTION_SEND` (`text/plain`) intent targeted at `com.google.android.apps.bard` with `https://youtu.be/<videoId>`. Checks `queryIntentActivities` beforehand and shows a `"Gemini is not installed"` toast if Gemini is absent, avoiding YouTube's generic error toast.
