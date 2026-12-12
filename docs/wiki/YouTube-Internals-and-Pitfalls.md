# YouTube Internals and Pitfalls

This page documents empirical findings about YouTube Android's UI/data layers and Innertube endpoints uncovered while building **Expand Read More**.

## 1. `ElementProtoParser` (`Lashu;->b`)

- **Access flags**: The target parser method in YouTube (`Lashu;->b` in tested builds) is **package-private** (`AccessFlags.STATIC`), **not** `AccessFlags.PUBLIC`. Matching `AccessFlags.PUBLIC` silently fails to resolve it.
- **Interaction with official `ElementProtoParserHookPatch`**:
  - Official Morphe patches clone the parser method into a `patch_parseNewElement`-style wrapper and call `app.morphe.extension.shared.patches.ElementProtoParserPatch.setHookedElement([B[B)V`.
  - In `ElementProtoParserFingerprint`, filter `!method.name.startsWith("patch_")` so the fingerprint matches the original structure cleanly.
  - At patch time (`patchElementProtoParser`), first search the matched class for the instruction invoking `ElementProtoParserPatch.setHookedElement([B[B)V` and inject `ExpandReadMore.onElementLoaded([B)[B` right before it. Fall back to hooking `RETURN_OBJECT` on the original method only if the official hook is absent.

---

## 2. `ByteStore$CppProxy` Structured Description State

- **Wire format for `structured-description-body-state-id`**:
  - Template `description_rich_text_list.eml-js-fe` reads state key `structured-description-body-state-id`.
  - The protobuf boolean state `expanded = true` is **field 2**, wire bytes `{0x10, 0x01}` (base64 **`EAE=`**), **not** `{0x08, 0x01}` (field 1). Using `{0x08, 0x01}` leaves structured descriptions collapsed.
- **Tracking & overriding live instances**:
  - `ByteStore$CppProxy` can hold native C++ state across re-renders or overwrite keys from native/JS calls (`l`, `m`, `o`, `q` bytecode methods).
  - Hook both byte-setting methods (`ByteStoreSetBytesFingerprint`, `ByteStoreSetBytesWithMetadataFingerprint`) and byte-reading methods (`ByteStoreGetBytesFingerprint`), excluding `NATIVE` methods.
  - Also hook `ByteStore$CppProxy.<init>(J)V` (`registerByteStore`) to track weak references to active `ByteStore` instances and push `EXPANDED_DESCRIPTION_STATE` (`{0x10, 0x01}`) proactively whenever description-related Element payloads pass through `ProtoWireRewriter`.
  - Protect reflected `set` writes with a `ThreadLocal<Boolean>` (`IN_BYTE_STORE_WRITE`) to prevent re-entrant recursion when the setter itself is hooked.

---

## 3. Innertube Full Title & Description Fetching

- **`/youtubei/v1/player` vs `/youtubei/v1/next`**:
  - Unauthenticated `POST /youtubei/v1/player` frequently fails with `LOGIN_REQUIRED` and returns empty `videoDetails`.
  - Prefer a lightweight `fields=`-filtered `POST /youtubei/v1/next` (`WEB` client, ~1.5 KB response payload) targeting only:
    ```text
    engagementPanels.engagementPanelSectionListRenderer(
      panelIdentifier,
      content.structuredDescriptionContentRenderer.items(
        videoDescriptionHeaderRenderer.title,
        expandableVideoDescriptionBodyRenderer.attributedDescriptionBodyText.content,
        expandableVideoDescriptionBodyRenderer.description.runs
      )
    )
    ```
  - Fall back to `https://youtubei.googleapis.com/youtubei/v1/next?...` and then `https://www.youtube.com/oembed?url=...&format=json` (for full title when `/next` structured description is unavailable).
- **Inspecting Android mobile panels during debugging**:
  - When probing Android-specific engagement panels (such as `video-description-ep-identifier`) via Innertube `/next` from a test client, pass `"clientFormFactor": "SMALL_FORM_FACTOR"` and `"osName": "Android"` in the client context so YouTube returns mobile panel payloads.
- **Re-laying out already mounted Litho cards**:
  - Feed/watch cards are often already mounted before network fetch completes on a background thread. Cache results in `VideoFullTextFetcher` and invoke `LithoRelayoutPatch.relayoutOutdatedTexts()` on the main `Looper` once full text arrives so mounted cards redraw with the untruncated text.
