# Rivo Extra — Public Build Repo (`ipa-apk`)

See **[rivo-extra/README.md](rivo-extra/README.md)** for full architecture, collaborator, and AI agent instructions.

## Direct Downloads (No `.zip`)
- **Android APK:** https://github.com/mohamedLIOT1/ipa-apk/releases/download/rivo-extra-latest/RivoExtra-android.apk
- **iOS IPA (Unsigned):** https://github.com/mohamedLIOT1/ipa-apk/releases/download/rivo-extra-latest/RivoExtra-ios.ipa
- **Latest Release:** https://github.com/mohamedLIOT1/ipa-apk/releases/tag/rivo-extra-latest

## Trigger Builds
```bash
gh workflow run rivo-extra-android.yml -R mohamedLIOT1/ipa-apk --ref main
gh workflow run rivo-extra-ios.yml -R mohamedLIOT1/ipa-apk --ref main
```
