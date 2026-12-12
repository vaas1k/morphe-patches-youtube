# Release and CI

## Branching Model

- `main`: Production release branch (`vX.Y.Z`).
- `dev`: Prerelease / development branch kept synchronized with `main` via `.github/workflows/release.yml`'s `backmerge` job.
  - Because `backmerge` fast-forwards `main -> dev` (`git push origin main:dev`) or merges `main` into `dev`, ensure `main` and `dev` share a clean common history.

---

## Semantic Release & Commit Conventions

Configured in [`.releaserc`](https://github.com/vaas1k/morphe-patches-youtube/blob/main/.releaserc) and [`.github/workflows/release.yml`](https://github.com/vaas1k/morphe-patches-youtube/blob/main/.github/workflows/release.yml):

| Commit Prefix | Release Type | CHANGELOG Section |
| :--- | :--- | :--- |
| `feat:` | `minor` (`v1.X.0`) | ✨ New Features |
| `fix:` | `patch` (`v1.0.X`) | 🐛 Bug Fixes |
| `perf:` | `patch` | 🔧 Improvements |
| `bump:` | `patch` | 🚀 Updated App Support |
| `BREAKING CHANGE` | `major` | — |
| `docs:` / `chore:` / `ci:` | No release | Skips release; runs `./gradlew :patches:buildAndroid clean --no-daemon` compile check |

On a releasing push to `main`:
1. `@MorpheApp/changelog` and `gradle-semantic-release-plugin` prepare version `vX.Y.Z`.
2. `./gradlew generatePatchesList` updates `patches-list.json`, and `.github/scripts/generate_patches_readme.py` updates `PATCHES.md` and the `<!-- PATCHES_START -->` ... `<!-- PATCHES_END -->` block in `README.md`. (Never hand-edit text inside those README markers.)
3. `@semantic-release/github` publishes `patches/build/libs/patches-<version>.mpp` as a GitHub Release asset alongside build provenance attestation (`actions/attest-build-provenance`).
4. `patches-bundle.json` is committed and pushed back to `main` (`chore: Publish vX.Y.Z in patches-bundle.json [skip ci]`), and `backmerge` fast-forwards `dev`.

### Watching Releases & Syncing Local `main`

```bash
gh run watch --exit-status
git pull --ff-only origin main
```

---

## GitHub Wiki Sync (`docs/wiki/` -> `.wiki.git`)

All Wiki pages live under [`docs/wiki/`](https://github.com/vaas1k/morphe-patches-youtube/tree/main/docs/wiki) so documentation changes go through normal Git history and reviews:

- **Automated**: [`.github/workflows/sync-wiki.yml`](https://github.com/vaas1k/morphe-patches-youtube/blob/main/.github/workflows/sync-wiki.yml) runs on pushes to `main` touching `docs/wiki/**` (and on `workflow_dispatch`) and pushes `docs/wiki/*.md` to `<repo>.wiki.git`.
- **Manual**: Run [`./scripts/sync-wiki.sh`](https://github.com/vaas1k/morphe-patches-youtube/blob/main/scripts/sync-wiki.sh).

> **Note:** GitHub requires initializing a repository's Wiki git backend once via UI by creating any initial page at `https://github.com/vaas1k/morphe-patches-youtube/wiki/_new` before `.wiki.git` accepts pushes. Until that one-time initialization happens, the `Sync Wiki` workflow prints a warning and exits cleanly (`0`).
