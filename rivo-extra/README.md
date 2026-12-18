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
    - `RivoConnectService.kt` + `RivoConnectModels.kt`: Auth (`POST /api/auth/login`, `POST /api/auth/register`, `GET /api/auth/me`, `POST /api/auth/update-profile`), real MongoDB playlists & visibility toggle (`POST /api/playlists/:id/toggle-visibility`), Direct Messages, Friends Listening Activity, Discord Rich Presence sync, and Leaderboard (`GET /api/stats/leaderboard`).
    - `RivoCatalogService.kt`: Playlist details (`GET /api/playlists/:id`), Artist profiles (`GET /api/artists/:name`), and Admin Portal (`GET /api/admin/analytics`, `/api/admin/users`, `/api/admin/tracks`).
    - Screens: `RivoProfileScreen.kt`, `RivoAccountPlaylistScreen.kt`, `RivoArtistScreen.kt`, `RivoDirectMessagesScreen.kt`, `RivoChatThreadContent.kt` (with `JAM-XXXX` invite cards & auto-scroll), `RivoFriendActivityScreen.kt`, `RivoListeningStatsScreen.kt`, `RivoAdminScreen.kt`.
  - **Jam Session (`modules/jam/`):** `JamScreen.kt` & `JamActiveContent.kt` (room code card, Copy/Sync Audio, Collaborative Control banner, Now Playing controls, listeners list, Leave Jam).
  - **Quran (`modules/quran/`):** `QuranScreen.kt` (13 reciters, dynamic 114-surah list from `mp3quran.net/api/v3/suwar`, search, and 7 live 24/7 radio stations).
  - **Search (`modules/search/`):** `SearchScreen.kt` (10 colorful genre cards + Arabic & English trending chips).
  - **Library & Offline (`modules/library/`):** Unified library with Followed Artists row, 2-column Rivo account playlists grid (`PUB`/`PRIV`), and `OfflineLibraryFallback.kt`.
  - **Settings & Cache (`modules/settings/`, `core/server/`):** `SYSTEM CONSOLE / SETTINGS & ENGINE` header, default country `EG`, Discord Rich Presence card, `CacheManager.kt` (200 MB cap + startup orphan pruning).
- **Native Audio & Rust (`composeApp/src/commonMain/rust/`, `iosApp/`):**
  - Audio analysis, loudness normalization, Discord RPC (`1440997674630250506`), MobileVLCKit (iOS) / ExoPlayer (Android) / vlcj (Desktop).
  - **Bundle ID:** `com.rivo.extra` (completely separate from `com.rivo.app`).

---

## Building via GitHub Actions (`mohamedLIOT1/ipa-apk`)
Both workflows automatically upload artifacts **and** publish direct `.apk` / `.ipa` files to the `rivo-extra-latest` GitHub Release:
```bash
gh workflow run rivo-extra-android.yml -R mohamedLIOT1/ipa-apk --ref main
gh workflow run rivo-extra-ios.yml -R mohamedLIOT1/ipa-apk --ref main
```

To check build status:
```bash
gh run list -R mohamedLIOT1/ipa-apk --limit 4
```

---

## Local Development Notes
- **JDK:** 17 or 21 required.
- **Android Debug:** `./gradlew :composeApp:assembleStableDebug`
- **Desktop Run:** `./gradlew :composeApp:run`
- **iOS:** Open `iosApp/iosApp.xcworkspace` on macOS after running `pod install --project-directory=iosApp`.
