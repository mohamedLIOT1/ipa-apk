# Rivo Extra

**Rivo Extra** is the cross-platform (Android, iOS, Desktop) music streaming client built with **Kotlin Multiplatform**, **Compose Multiplatform**, and **Rust** (`uniffi`), styled with the **Rivo** visual identity and connected to the live Rivo backend (`https://rivo-m.duckdns.org/api`).

---

## Important Instructions for AI Agents & Collaborators

> **Read this first before building or pushing:**
> 1. **Dedicated Public Build Repo:** Do **NOT** make the main private `mohamedLIOT1/rivo` repository public (it contains the main Rivo app and `server/`).
> 2. **Always build APK & IPA on:** `https://github.com/mohamedLIOT1/ipa-apk` (public repo with free unlimited GitHub Actions minutes for Linux & macOS).
> 3. **Direct Release Downloads (never send GitHub Actions `.zip` links!):**
>    - **Android APK (direct):** `https://github.com/mohamedLIOT1/ipa-apk/releases/download/rivo-extra-latest/RivoExtra-android.apk`
>    - **iOS IPA (direct, unsigned for Sideloadly/AltStore/TrollStore):** `https://github.com/mohamedLIOT1/ipa-apk/releases/download/rivo-extra-latest/RivoExtra-ios.ipa`
>    - **Release page:** `https://github.com/mohamedLIOT1/ipa-apk/releases/tag/rivo-extra-latest`
> 4. **Security:** Only push `rivo-extra/` and the two workflows (`.github/workflows/rivo-extra-android.yml` and `.github/workflows/rivo-extra-ios.yml`) to `mohamedLIOT1/ipa-apk`. Never push `.env`, keystores, signing certs, or `server/`.
> 5. **Local Download Preference:** When running builds from Mohamed's machine, download only `RivoExtra-ios.ipa` locally (do not download `.apk` locally — share the direct release link instead).

---

## Key Architecture
- **Frontend UI (`composeApp/src/commonMain/kotlin/...`):**
  - **Shell & Navigation:** `App.kt`, `AppBottombar.kt` (4 tabs: `Music`, `Search`, `Quran`, `Library` with smooth tab animation), `RivoTopBar.kt` (persistent across `Home`, `Search`, `Quran`, `Library`, `Profile`, `Stats`, `Admin`; includes search, chat icon, top-right `RIVO MENU` popup, and user avatar), and `AppFloatingPlayer.kt` (swipe left/right to skip, animated live-stream progress bar).
  - **Rivo Social, Profile, Playlists, Artist, Stats & Admin (`core/rivo/`, `modules/rivo_connect/`):**
    - `RivoConnectService.kt` + `RivoConnectModels.kt`: Auth (`POST /api/auth/login`, `POST /api/auth/register`, `GET /api/auth/me`, `POST /api/auth/update-profile`), disk caching (`rivo_connect_cache.json`), real MongoDB playlists & visibility toggle (`POST /api/playlists/:id/toggle-visibility`), artist follow sync (`POST /api/users/follow-artist`), Rivo user search (`GET /api/users/search`), Direct Messages (25-message pagination + `Load older messages`, emoji picker & reactions via `POST /api/chat/react`, unread badge), Friends Listening Activity, Discord Rich Presence sync, and Leaderboard (`GET /api/stats/leaderboard`).
    - `RivoCatalogService.kt`: Playlist details (`GET /api/playlists/:id`), Artist profiles (`GET /api/artists/:name`), and Admin Portal (`GET /api/admin/analytics`, `/api/admin/users`, `/api/admin/tracks`).
    - Screens: `RivoProfileScreen.kt`, `RivoAccountPlaylistScreen.kt`, `RivoArtistScreen.kt` (auto-resolves to unified `ArtistScreen` when a metadata plugin is active), `RivoDirectMessagesScreen.kt`, `RivoChatThreadContent.kt` (with `JAM-XXXX` invite cards, emoji picker, reactions & bottom-anchored scroll), `RivoFriendActivityScreen.kt`, `RivoListeningStatsScreen.kt`, `RivoAdminScreen.kt`.
  - **Jam Session (`core/jam/`, `modules/jam/`):** Connects directly to Rivo's Socket.IO server (`wss://rivo-m.duckdns.org`) using `JAM-XXXX` codes (`JamRoomClient.kt`, `JamRoomService.kt`, `JamScreen.kt`, `JamActiveContent.kt`), sharing the host's stream URL with automatic drift/seek sync.
  - **Quran (`modules/quran/`):** `QuranScreen.kt` (13 reciters, dynamic 114-surah list from `mp3quran.net/api/v3/suwar`, search, and 7 live 24/7 radio stations).
  - **Search (`modules/search/`, `core/ui/component/RivoTopBar.kt`):** Live top-bar search (`RivoTopBarSearchBridge`), 3-column adaptive grid (`108.dp`), Rivo user search in `Users` tab, 10 colorful genre cards + Arabic & English trending chips.
  - **Downloads & Offline Lyrics (`modules/downloads/`, `modules/lyrics/`, `rust/metadata.rs`):** Embeds lyrics (`write_audio_lyrics` / `read_audio_lyrics`) + `.lrc` sidecar during downloads and via the `Lyrics` button in Vault (`DownloadsScreen.kt`), and reads offline synced lyrics in `LyricsViewModel.kt`.
  - **YouTube Audio & Prefetch (`RealNewPipeAudioAPI.kt`, `StreamingUrlRepository.kt`):** Searches YouTube Music by title+artist first and pre-fetches the next queue track's stream URL 1.5s after playback starts.
  - **Library & Offline (`modules/library/`):** Unified library with Followed Artists row, 2-column Rivo account playlists grid (`PUB`/`PRIV`), and `OfflineLibraryFallback.kt`.
  - **Settings & Cache (`modules/settings/`, `core/server/`):** `SYSTEM CONSOLE / SETTINGS & ENGINE` header, default country `EG`, Discord Rich Presence card, `CacheManager.kt` (200 MB cap + startup orphan pruning).
- **Native Audio & Rust (`composeApp/src/commonMain/rust/`, `iosApp/`):**
  - Audio analysis, loudness normalization, Discord RPC (`1440997674630250506`), MobileVLCKit (iOS) / ExoPlayer (Android) / vlcj (Desktop).
  - **Bundle ID:** `com.rivo.extra` (completely separate from `com.rivo.app`).

---

## Building via GitHub Actions (`mohamedLIOT1/ipa-apk`)
Both workflows automatically upload artifacts **and** publish direct `.apk` / `.ipa` files to both `rivo-extra-latest` and the versioned `rivo-extra-v<VERSION>` GitHub Release:
```bash
gh workflow run rivo-extra-android.yml -R mohamedLIOT1/ipa-apk --ref main
gh workflow run rivo-extra-ios.yml -R mohamedLIOT1/ipa-apk --ref main
```

To check build status:
```bash
gh run list -R mohamedLIOT1/ipa-apk --limit 4
```

---

## Tagging & Release Isolation (Preventing Conflicts with Regular Rivo)
Because `mohamedLIOT1/ipa-apk` may host releases for both regular Rivo and Rivo Extra:
1. **Always use Rivo Extra tags:** Use `rivo-extra-v<VERSION>` (e.g. `rivo-extra-v6.4.0`) and `rivo-extra-latest`. Never use plain `v*` or `latest` for Rivo Extra.
2. **Always prefix assets with `RivoExtra-`:** e.g. `RivoExtra-android.apk`, `RivoExtra-ios.ipa`, and `RivoExtra-patch-<old>-to-<new>.rpatch`.
3. **Client-side guard (`AppReleaseSelector.kt` & `AppUpdateService.kt`):** Rivo Extra parses `rivo-extra-v*` SemVer tags and ignores any release whose assets do not start with `RivoExtra`.

---

## Binary Delta Patching (`.rpatch`) & Common Install Pitfalls
Rivo Extra supports Android in-app binary delta updates (`RPATCH1` format via `scripts/make_apk_patch.py` and `AppUpdateInstaller.android.kt`) with automatic fallback to full APK download if patching fails.
- **Check Frequency & Manual Check:** Automatic background update checks run every **6 hours** (`GitHubTtl.UPDATE_CHECK = 6.hours` in `GitHubClient.kt`). Users can also trigger an immediate uncached check from **Settings → Updates → Check for Updates** (`AppUpdateService.checkForUpdateNow()`).

**Why a `.rpatch` or APK update might fail to install on a device (and how to avoid it):**
1. **Signing Key Mismatch (Most Common):** Android refuses to install an update over an existing app if their signing certificates differ (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
   - **Fixed via GitHub Secrets (`v6.5.1+`):** `.github/workflows/rivo-extra-android.yml` decodes `RIVO_KEYSTORE_BASE64`, `RIVO_KEYSTORE_PASSWORD`, `RIVO_KEY_ALIAS`, and `RIVO_KEY_PASSWORD` from `mohamedLIOT1/ipa-apk` secrets into `rivo-extra-release.jks` + `local.properties` (`release.signing.*`), which `composeApp/build.gradle.kts` applies to both `debug` and `release` builds. Never commit `.jks` or `local.properties` to git. (Note: users upgrading from `v6.5.0` or older ephemeral-signed builds must uninstall/reinstall once onto `v6.5.1` to adopt the persistent certificate; all subsequent `.rpatch` updates will install seamlessly.)
2. **Base APK Mismatch:** `RivoExtra-patch-<old>-to-<new>.rpatch` is computed byte-for-byte against the previous `rivo-extra-latest` APK. Never overwrite `rivo-extra-latest` with a re-built APK of the same `versionName` without bumping `version` in `composeApp/build.gradle.kts`, or devices on the older build will fail the size/byte check (and fall back to full APK download).
3. **"Install unknown apps" Permission Disabled:** Android requires the user to grant **Install unknown apps** (`REQUEST_INSTALL_PACKAGES`) for Rivo Extra in system settings.
4. **Version Downgrade / Equal `versionCode`:** Android rejects installing an APK with a lower `versionCode` than the installed one.
5. **Modified / Split / Cloned APK on Device:** If the installed APK was modified, cloned, or installed via split APKs, `context.applicationInfo.sourceDir` will not match the release APK bytes.
6. **Low Storage in Cache:** Reconstructing `rivo-extra-update.apk` in `cacheDir` requires free space roughly equal to the full APK size (~170 MB).

---

## Local Development Notes
- **JDK:** 17 or 21 required.
- **Android Debug:** `./gradlew :composeApp:assembleStableDebug`
- **Desktop Run:** `./gradlew :composeApp:run`
- **iOS:** Open `iosApp/iosApp.xcworkspace` on macOS after running `pod install --project-directory=iosApp`.
