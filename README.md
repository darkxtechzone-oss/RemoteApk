# DarkX Remote — by DarkX TECH

*Smart Control. Simplified.*

A Wi-Fi remote for **Android TV / Google TV**, written in Kotlin + Jetpack Compose (MVVM, Coroutines, StateFlow).
Everything stays on your local network — no cloud, no account, no analytics.

## Status

| Phase | Scope | State |
|---|---|---|
| 1 | Splash, onboarding, discovery (mDNS + SSDP/DIAL), manual IP, secure pairing, saved TVs, reconnect check, troubleshooting, GitHub Actions | **this release** |
| 2 | Remote controls (D-pad, volume, media, power), touchpad, virtual keyboard, haptics/sound | next |
| 3 | Customizable layouts, long-press actions, Settings page (branding, privacy, feedback, appearance) | planned |

## Supported protocol

**Android TV Remote Service v2** (the protocol used by the Google TV app):

- Discovery: mDNS service `_androidtvremote2._tcp`, plus SSDP/DIAL (`urn:dial-multiscreen-org:service:dial:1`).
- Pairing: TCP **6467**, TLS with a client certificate. The TV shows a 6-character code; the app proves it saw both
  certificates by sending a SHA-256 hash that includes that code.
- Control channel: TCP **6466**, TLS with the paired client certificate (Phase 2 sends key events here).

The client private key is generated in the **Android Keystore** and never leaves the device. TV certificates are
self-signed, so chain validation is skipped; trust comes from the pairing code, which binds both certificates.

Not supported: TVs that don't run the Android TV Remote service (Roku, Fire TV, Samsung Tizen, LG webOS, older Android TV).
The app detects this and shows a clear message instead of guessing at undocumented commands.

## Build

**Android Studio:** open the folder, let Gradle sync (JDK 17), run the `app` configuration.

**Command line** (Gradle 8.9+):

```bash
gradle assembleDebug assembleRelease
# APKs: app/build/outputs/apk/{debug,release}/
```

A Gradle wrapper isn't committed; run `gradle wrapper --gradle-version 8.9` once if you want one.

## GitHub Actions (automatic APKs)

`.github/workflows/build.yml` runs on every push to `main` (and manually via *Run workflow*). It builds the **debug**
and **release** APKs, uploads them as workflow artifacts, and publishes them on the **Releases** page
(tag `build-<run number>`).

Optional release signing — add these repository secrets (Settings → Secrets and variables → Actions):

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | `base64 -w0 my-release.jks` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key password |

Without them the release APK is signed with the debug key (installable, but not for Play Store).

## Install the APK

1. Open the repo's **Releases** page on your phone and download `DarkX-Remote-release.apk`.
2. Allow "Install unknown apps" for your browser when prompted, then open the file.

## Pairing

1. Phone and TV on the same Wi-Fi.
2. Tap **Scan network**, then **Pair** on your TV (or **Add by IP**).
3. Enter the 6-character code shown on the TV.
4. The TV is saved; open the app later and it re-checks the connection automatically.

## Limitations / notes

- Needs a working local network; client/AP isolation and guest Wi-Fi block discovery.
- Newer Android versions may add a dedicated "local network" permission. If scanning finds nothing on a new
  Android release, check the app's permissions in system settings.
- Not yet tested against every TV model — please report issues with TV brand/model and Android version.
