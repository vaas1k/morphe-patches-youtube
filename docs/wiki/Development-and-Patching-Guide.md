# Development and Patching Guide

## macOS Build Environment

Required tools:
- **JDK 21** (Homebrew): `/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home`
- **Android SDK** (`ANDROID_HOME`): `$HOME/Library/Android/sdk`
- **Gradle wrapper**: `./gradlew` (included in repo)
- **Morphe CLI** (`morphe-desktop-*-all.jar`) + official **Morphe Patches** (`.mpp`) + stock target YouTube APK (kept outside git)

Export environment variables when running Gradle directly:

```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :patches:buildAndroid --no-daemon
```

Generated `.mpp` artifact: `patches/build/libs/patches-*.mpp`.

---

## Side-by-Side Dev Patching (`YouTube Dev`)

Always patch and verify on a **cloned dev package** (`app.morphe.android.youtube.dev`, custom name `YouTube Dev`) so you never overwrite a daily-driver `app.morphe.android.youtube` install.

You can use the helper script [`scripts/build-and-patch-dev.sh`](https://github.com/vaas1k/morphe-patches-youtube/blob/main/scripts/build-and-patch-dev.sh), or run `morphe-desktop` CLI manually.

### Critical CLI Flag Ordering

`-e <patch-name>` **must** appear before its `-O <key=value>` option flags:

```bash
java -jar /path/to/morphe-desktop-*-all.jar patch \
  -p=/path/to/patches-official.mpp \
  -e 'Clone app' -O packageName=app.morphe.android.youtube.dev \
  -e 'Custom branding' -O 'customName=YouTube Dev' \
  -p=patches/build/libs/patches-*.mpp \
  --striplibs=arm64-v8a \
  --validate \
  -r patch-result.json \
  -o yt-patched-dev.apk \
  /path/to/youtube-stock.apk
```

Checklist:
1. Check that `patch-result.json` reports `"success": true` and that all target patches applied without errors.
2. When `morphe-desktop` builds locally, keep APKs, `.jar`, `.mpp`, and `patch-result.json` outside git (or note `.gitignore` ignores `*.apk`, `*.jar`, `build/`).

---

## Verifying Patched Bytecode in the Output APK

Do not rely solely on high-level patcher logs when adding or changing smali hooks. Inspect the resulting DEX directly using `dexlib2` (already bundled inside `morphe-desktop-*-all.jar`) to confirm:
- The target method contains the injected `invoke-static` / `invoke-virtual` call.
- Every register used in `invoke-static { ... }` or `iget` / `iput` fits valid Dalvik encoding constraints.
- Extension classes from `extensions/extension.mpe` are merged into DEX cleanly with no missing types.

---

## Morphe Patcher & Smali Pitfalls

1. **Top-level helper imports**: Helper functions such as `classDefByOrNull` and `resourceFile` are top-level Kotlin functions in `app.morphe.patcher.patch.*` (`import app.morphe.patcher.patch.classDefByOrNull`, `import app.morphe.patcher.patch.resourceFile`).
2. **`Match.classDef` mutability**: `Match.classDef` from a `Fingerprint` match is already a `MutableClass` (and `Match.method` is a `MutableMethod`).
3. **Escaping `$` in Kotlin smali literals**: Nested Dalvik descriptors use `$`. Inside Kotlin triple-quoted or standard string literals, escape `$` where needed so Kotlin does not treat `$CppProxy` or `$TruncateAt` as string interpolation:
   - In standard `"..."` strings (e.g., fingerprints): `"Lcom/google/android/libraries/elements/interfaces/ByteStore\$CppProxy;"`
   - Inside triple-quoted `"""..."""` smali blocks: `${'$'}` (e.g., `TextUtils${'$'}TruncateAt`).
4. **High-register methods (`p0 >= v16`, e.g., Litho `TextComponent`)**:
   - Standard `iget-object` / `invoke-static` opcodes only address 4-bit registers (`v0`–`v15`). In methods with many registers, `p0` is often above `v15`.
   - Move `p0` into a validated low register (`findFreeRegister(...) < 16`) with `move-object/from16 vX, p0` before `iget-object vX, vX, $field` or non-range invokes.
   - Check `reg < 16` before emitting 4-bit instructions.
5. **Multiple insertions in the same method**:
   - Collect `(instructionIndex, smaliBlock)` pairs and apply them in **strictly descending index order** (`edits.sortedByDescending { it.first }`) using `addInstructionsAtControlFlowLabel(...)` so earlier insertions never shift later indices.
