# Kira

Kira (`com.kira.shell`) is a no-root Android system manager, safe debloater, App Ops editor, HyperOS tweaker, file tool and Shizuku shell for Android 12+ (`minSdk 31`, `targetSdk 35`). The UI is Kotlin + Jetpack Compose Material 3 with real acrylic / glassmorphism blur via **Haze**, custom wallpaper + banner, accent/title/acrylic customization, Coil image loading, floating navigation and Jetpack DataStore.

## Safety model

- **No root.** Kira does not call `su` or require Magisk.
- **Shizuku required** for system actions. Shizuku grants Kira permission to run commands as Android shell / ADB **UID 2000**, not UID 0.
- Package removal is `pm uninstall -k --user 0`, reversible for user 0 where Android/ROM permits. Restore uses `cmd package install-existing`.
- Freeze uses `pm disable-user`; unfreeze uses `pm enable`.
- Freeze, safe uninstall, file delete, recursive delete and arbitrary shell commands are not magic “safe” operations on a damaged ROM. Read confirmation dialogs, keep backups, and test on a non-critical app/file first.
- **APK installer** uses `pm install --bypass-low-target-sdk-block`. Only install trusted APKs. Bypassing Android’s low-target-SDK install block does **not** bypass signature, verification, storage, policy or Play Protect checks.
- **Private DNS** changes `private_dns_mode` / `private_dns_specifier`. AdGuard preset uses `dns.adguard.com`.
- **App Ops** uses `appops set` for `RUN_IN_BACKGROUND`, `WAKE_LOCK`, `READ_CLIPBOARD` (`allow` / `deny`). Denying ops can break apps.
- **File explorer** targets `/sdcard/Android/data`, `/sdcard/Android/obb`, copy/delete/rename. Access depends on Android + ROM + Shizuku shell permissions.
- **Wireless ADB** attempts `service.adb.tcp.port=5555`, `adb_wifi_enabled=1`, `adb tcpip 5555` when an `adb` binary exists, and optional `stop adbd; start adbd`. On many Android builds restarting `adbd` requires root or built-in Wireless debugging; errors are shown. Connect with `adb connect <phone-ip>:5555` only on a trusted network.
- **HyperOS presets** are best-effort. `com.miui.powerkeeper` cleanup/freezing, known `msa` / `analytics` / `systemAdSolution` / `daemon` packages, refresh-rate keys and animation scales vary by HyperOS version. Nothing here patches firmware.

## Screens

1. **Dashboard:** Shizuku connection, Shizuku Active / Safe Shell / device badges, customizable top banner title + image, CPU, Android version, battery temperature, current mA, RAM, Private DNS (Off / Auto / AdGuard / Custom), floating acrylic monitor overlay (FPS, battery temperature, current mA) using `SYSTEM_ALERT_WINDOW`.
2. **Apps:** system + user packages, search, filters, freeze/unfreeze, safe uninstall, restore, APK backup, trusted APK install, App Ops.
3. **Tweaks & Files:** HyperOS 120 Hz preset, ads/analytics preset, animation speed slider (0.05 steps, range 0..2x in generated source), Android/data + Android/obb file operations, mini ADB console + history, tcpip 5555.
4. **Customize:** acrylic blur radius, acrylic opacity, accent color, app wallpaper, banner image/title, frozen-package JSON export/import.

Default banner title: `KIRA // キラ`. Default accent: `#7C4DFF`. Frozen export format:

```json
{
  "app": "Kira",
  "version": 1,
  "kind": "frozen-packages",
  "frozenPackages": ["com.example.one", "com.example.two"]
}
```

A plain JSON array or `{ "frozenPackages": [...] }` is accepted on import. Import only adds disables; it does not unfreeze apps missing from JSON.

## Requirements

- Android 12 / API 31 or newer.
- Shizuku installed and started, then Kira permission granted in Shizuku.
- `SYSTEM_ALERT_WINDOW` granted in Android settings for floating monitor.
- `POST_NOTIFICATIONS` may need to be granted on Android 13+ for the foreground-service notification to be visible; the overlay permission is separate.
- HyperOS / MIUI-style devices for HyperOS-specific keys; other Android builds simply return errors/unsupported output.

## Build (CI, no local heavy tools)

No Android SDK, Gradle distribution, Java runtime or other heavy tools are downloaded for local builds. This repository is intentionally published for **GitHub Actions**.

`.github/workflows/build.yml` runs on every push and manual dispatch on `ubuntu-latest`:

1. JDK 17.
2. `gradle/actions/setup-gradle@v4`.
3. `gradle wrapper --gradle-version 8.9`.
4. `./gradlew assembleDebug`.
5. Copy output to `app-debug.apk`.
6. Upload `app-debug-apk` artifact.
7. Publish GitHub Release assets named `app-debug.apk`.

The generated source includes `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.properties`, and `gradle-wrapper.jar` is generated in CI. Locally, if you already have Gradle + Android SDK + JDK 17, run `gradle wrapper` once and then `./gradlew assembleDebug`; Kira itself does not require local builds.

## Shizuku setup

1. Install Shizuku.
2. Start Shizuku over ADB or wireless debugging.
3. Open Kira and tap **Connect**.
4. Approve Kira in Shizuku.
5. Confirm `Shizuku checkSelfPermission() == PERMISSION_GRANTED`.
6. Grant overlay permission only if you want the floating monitor.
7. Freeze/test on a disposable app before touching system packages.

## Architecture

- `KiraViewModel`: UI state, safe operations, image copying, JSON backup, Shizuku listener registration.
- `ShizukuShell` + `ShizukuUserService`: supported Shizuku `bindUserService`, `sh -c`, shell quoting, streamed binary APK copying to `/data/local/tmp`, concurrent stdout/stderr capture.
- `PackageRepository`: package discovery, `pm` operations, App Ops compatibility, APK backup/install.
- `HyperOsTweaks`, `PrivateDnsController`, `AppOpsController`, `ShizukuFileManager`.
- `OverlayService`: `TYPE_APPLICATION_OVERLAY`, Choreographer FPS, battery `EXTRA_TEMPERATURE`, `BATTERY_PROPERTY_CURRENT_NOW`, translucent acrylic-style glass panel. FPS measured by Kira’s overlay frame cadence unless a ROM exposes system-wide FPS; current is reported in mA after microamps conversion.
- `KiraSettingsRepository`: DataStore Preferences.

## Security / privacy

No analytics, telemetry, cloud upload, root escalation, hidden commands, token storage, or secret embedding. Shizuku commands and output remain on-device. Backed-up APKs go to `/sdcard/Download/KiraBackups`; chosen wallpaper/banner images are copied into app-private storage. GitHub tokens used to publish source repositories are separate from app runtime and are not added to project files.
