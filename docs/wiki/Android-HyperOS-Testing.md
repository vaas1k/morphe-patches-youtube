# Android and HyperOS Testing

All UI and runtime changes should be verified on a real Android device using the side-by-side `YouTube Dev` package (`app.morphe.android.youtube.dev`) before committing to `main`.

## 1. HyperOS ADB Workarounds

### Deep Links Instead of `input tap`
HyperOS blocks synthetic touch injection (`adb shell input tap`) unless specialized security settings are toggled. Drive navigation directly with Android intents:

```bash
adb shell am start -a android.intent.action.VIEW \
  -d "https://www.youtube.com/watch?v=<VIDEO_ID>" \
  app.morphe.android.youtube.dev
```

For Shorts, channels, or home feed verification, open the corresponding URL or launch the package activity with `am start`.

### Live Streaming `logcat` (128 KiB Ring Buffer)
HyperOS uses a small **128 KiB** `main` `logcat` ring buffer that wraps in **~2–5 seconds** under active app traffic. Running `adb logcat -d` after reproducing a UI interaction often misses initialization and hook logs.

Always clear and stream filtered logs **live in the background** during triggers using [`scripts/adb-debug-watch.sh`](https://github.com/vaas1k/morphe-patches-youtube/blob/main/scripts/adb-debug-watch.sh) or:

```bash
adb logcat -c
adb logcat -v time -s YT_EXPAND:V AndroidRuntime:E
```

Inspect live runtime logs/values before assuming why a UI change had no visible effect.

### Wakefulness Check Before Screenshots
Capturing a screenshot while the device is dozing or screen-off produces a completely black PNG. Check wakefulness first:

```bash
adb shell dumpsys power | grep mWakefulness
# Expect: mWakefulness=Awake
adb exec-out screencap -p > screen.png
```

---

## 2. Pre-Release Device Verification Checklist

When verifying **Expand Read More** on `app.morphe.android.youtube.dev`:
1. **Home / Subscriptions feed**: Confirm multi-line video titles and server-truncated cards expand cleanly (and refresh after background Innertube `/next` fetch + `LithoRelayoutPatch`).
2. **Watch page header**: Confirm the metadata line displays inline expanded description text instead of truncating at `...more` / `…ещё`.
3. **Structured Description panel**: Open the video description panel and confirm `description_rich_text_list` opens in expanded state (not collapsed behind "Read more" / "See more").
4. **Comments / Community posts**: Scroll comments and channel posts and confirm long texts show in full immediately without a "Read more" cutoff.
5. **Control chrome sanity check**: Confirm single-line UI pills, chips, buttons, timestamps, and bottom navigation tabs are not expanded or broken.
6. **Gemini Ask check**: Tap the Gemini overlay button in the player and confirm it targets `com.google.android.apps.bard` with `https://youtu.be/<videoId>` (or shows the `"Gemini is not installed"` toast if Gemini is absent).
7. **Clean debug logs**: Ensure no temporary verbose debug logging (`YT_EXPAND`, etc.) remains in Java/Kotlin sources before committing for release.
