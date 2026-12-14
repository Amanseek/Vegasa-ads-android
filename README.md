# Vegasa Ads — Android

AI ad maker for any business. Make a moving video ad, post, story, square or flyer in a minute, change it by typing or speaking, and share it on WhatsApp.

## Install a test build on your phone

1. On your phone, open **Releases** on this GitHub page (or `github.com/Amanseek/Vegasa-ads-android/releases/latest`).
2. Tap the `VegasaAds-N.apk` file to download it.
3. Open it. If asked, allow "Install unknown apps" for your browser.
4. Newer builds install over older ones; your ads are kept.

Every push to `main` builds a new APK automatically (GitHub Actions).

## Ad sizes

| Format | Ratio | Size |
|---|---|---|
| Video (MP4, 6 s) | 9:16 | 1080×1920 design, 720×1280 video |
| Post | 4:5 | 1080×1350 |
| Square | 1:1 | 1080×1080 |
| Story | 9:16 | 1080×1920 |
| Flyer | A-paper | 1240×1754 |

## Code map

- `data/` – app state (saved on the phone), ideas, festivals, four languages, on-device "AI" for voice and chat edits
- `render/` – draws ads, makes the MP4, share/save, reads shop boards (ML Kit, on device)
- `work/` – daily ad, festival and planned-post reminders (WorkManager)
- `ui/` – Compose screens: Home, My ads, Ideas, Brand, Editor, sheets, Help, Support, About, Plans, Onboarding

## Signing

`keystore/test.jks` is a **test-only** key so test builds update each other. Play Store releases must use a separate private upload key that is never committed.

## Licences

3D icons: Microsoft Fluent Emoji (MIT).
