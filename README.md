# Rescue MyTV — Android TV Wireless ADB Controller, Safe Debloater & 60fps Launcher

<p align="center">
  <img src="app/src/main/res/drawable/img_cleanos_postinstall_preview_1796838032357.jpg" alt="Rescue MyTV CleanOS TV Ultra 3D Launcher Preview" width="880" />
</p>

<p align="center">
  <a href="https://github.com/boomku3-svg/Mytv/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-F59E0B?style=for-the-badge&logo=android&logoColor=000000" alt="Download Latest APK" />
  </a>
  <img src="https://img.shields.io/badge/Platform-Android%20%26%20Android%20TV-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Platform Android & Android TV" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-0EA5E9?style=for-the-badge" alt="Min SDK 24" />
  <img src="https://img.shields.io/badge/License-MIT-10B981?style=for-the-badge" alt="MIT License" />
</p>

**Rescue MyTV** is a dual-mode Android phone controller and lightweight 60fps Android TV launcher built with Kotlin and Jetpack Compose. Without needing a laptop, USB cables, or PC ADB setup, it connects directly to your Android TV or Google TV over local Wi-Fi (or mobile hotspot) to remove bloatware and ad services safely, apply ad-free Private DNS, sideload APKs/FOSS TV apps, control your TV remotely, and install a clean, ad-free Apple TV / CleanOS Ultra 3D / CleanYourTV home screen with automatic pre-change restore points and safety rollback timers.

## Download & Install (Android Phone)

1. Open the **[Latest Releases Page](https://github.com/boomku3-svg/Mytv/releases/latest)**.
2. Tap **`RescueMyTV-release.apk`** (compact signed APK) to download it to your Android phone.
3. Open the downloaded `.apk` file and allow **"Install unknown apps"** if prompted.
4. **If Google Play Protect blocks or warns during installation** *(normal for direct GitHub APKs outside the Play Store)*:
   - Option A: Tap **More details > Install anyway** on the Play Protect popup.
   - Option B: Open **Google Play Store > Profile icon > Play Protect > Settings (gear icon)**, temporarily **pause / turn OFF "Scan apps with Play Protect"**, install `RescueMyTV-release.apk`, and then **turn Play Protect back ON immediately after installation**.
5. Launch **Rescue MyTV**, connect to your Android TV over the same Wi-Fi, and follow the [How to Use](#how-to-use-step-by-step-guide) steps below.

---

## Application Screenshots

### Phone Controller & Setup Flow

| Home & Wi-Fi ADB Hub | Safe Debloat & Boost Scorecard | 29 Launchers & GitHub Installer |
| :---: | :---: | :---: |
| <img src="public/assets/aistudio/Screenshot_20261209-115657_My_TV_306a2c49.png" alt="Home and Wi-Fi ADB Connect Screen" width="260" /> | <img src="public/assets/aistudio/Screenshot_20261209-115700_My_TV_7cdd42b5.png" alt="Safe Debloat and Boost Scorecard" width="260" /> | <img src="public/assets/aistudio/Screenshot_20261209-115702_My_TV_e5d1ef51.png" alt="29 TV Launchers and GitHub Repo Installer" width="260" /> |
| **Auto-Scan TV, 6-Digit Pairing & Quick Control Hub** | **12-Brand OEM Debloat & Live RAM Scorecard** | **GitHub Repo Inspector, 29 Looks & 4K Wallpapers** |

### Pro Tools, Live Verification & CleanTV Hub

| Pro Tools, File Hub & Remapper | Live TV Verification & 150s Undo | CleanTV Hub & Live Look Studio |
| :---: | :---: | :---: |
| <img src="public/assets/aistudio/Screenshot_20261209-115707_My_TV_c6c65761.png" alt="All Clean, Send Files and Hardware Remote Remapper" width="260" /> | <img src="public/assets/aistudio/Screenshot_20261209-114649_My_TV_939a3e85.png" alt="Live TV Verification and 150s Auto-Undo Safety" width="260" /> | <img src="public/assets/aistudio/Screenshot_20261210-144439_Clean_Your_TV_0020036a.png" alt="CleanTV Live Look and Spotlight Customizer" width="260" /> |
| **All Clean Engine, APK/File Pusher & Button Remapper** | **Verify-Before-Disable with 150s Auto-Rollback** | **CleanTV 0.5.0 Look, Spotlight & Dock Customizer** |

### CleanTV Dashboard & On-TV CleanOS 3D Launcher

| CleanTV TV Overview & Restore Point | On-TV CleanOS Ultra 3D Home Screen |
| :---: | :---: |
| <img src="public/assets/aistudio/Screenshot_20261210-144432_Clean_Your_TV_2ea9d4f1.png" alt="CleanTV Overview, Switched Off Apps and Restore Point" width="260" /> | <img src="app/src/main/res/drawable/img_cleanos_postinstall_preview_1796838032357.jpg" alt="On-TV CleanOS Ultra 3D Launcher" width="520" /> |

---

## Complete Feature Breakdown (All 6 Tabs)

### 1. Home Tab — Wi-Fi ADB Connection & Quick Control Hub
- **Zero-PC Wireless ADB Engine**: Connects directly from your Android phone to Android TV / Google TV over the same Wi-Fi network or mobile hotspot.
- **Auto-Scan TV & 6-Digit Wireless Pairing**: Automatically scans local subnets for ADB-enabled TVs (port `5555` and mDNS) and supports Android 11+ Wireless Debugging 6-digit pairing codes.
- **Same-Wi-Fi Auto-Connect & Auto-Clean on Connect**: Automatically reconnects to saved TVs and optionally trims caches on connect.
- **Multi-TV Profiles & Live Telemetry**: Save multiple living room / bedroom TVs, monitor live free RAM and connection state, and jump directly into any tool from the Quick Control Hub.

### 2. Clean Tab — Safe Debloat, Anti-Brick Shield & RAM Boost Scorecard
- **12-Brand OEM Debloat Profiles**: Pre-configured bloatware and ad-service rules for **Google TV, Android TV, Sony, TCL, Xiaomi / Mi TV, Hisense, Philips, Realme, OnePlus, Toshiba, Kodak/Thomson, and Generic TV Boxes**.
- **Hardcoded Anti-Brick Shield**: Permanently blocks disabling critical OS components (`Settings`, `SystemUI`, `PackageInstaller`, `Bluetooth`, `Wi-Fi`, `Play Store`, and your active launcher).
- **Mandatory Pre-Flight Restore Point**: Automatically backs up enabled/disabled package lists, stock launcher package, and system settings before any change is applied.
- **Live TV Boost Scorecard**: Measures real TV free RAM before and after cache trimming (`pm trim-caches 999G`) and UI animation acceleration (`0.5x` / `0x`).
- **One-Tap Resumable Undo Everything**: Re-enables disabled packages in reverse order and restores your OEM stock launcher—even if Wi-Fi drops mid-restore.
- **Post-OTA "Check My TV" Auditor**: Detects if a TV firmware update silently re-enabled OEM bloatware or reverted your default Home launcher.

### 3. Looks Tab — 29 Launchers, 55 Themes, AI Wallpapers & FOSS APK Hub
- **GitHub Launcher Inspector & TV Installer**:
  - Inspects any GitHub repository (defaults to `Gathin23/cleanyourtv`) for Release `.apk` assets or Gradle/Manifest metadata (`applicationId`, `HOME`, `LEANBACK_LAUNCHER` intents).
  - Supports **Local `.apk` Picker (SAF)** to sideload any custom launcher binary directly to your TV.
  - Strict **Verify-Before-Disable** order: pushes APK, runs `pm install -r -d`, verifies package and real foreground activity change before touching stock Home, backed by a **150-second Safe Auto-Undo** countdown.
- **29 TV Launcher Looks & Live 2-Way Sync**:
  - Includes Apple TV, CleanOS TV Ultra 3D, Projectivy-style, Frosted Glass, OLED Minimal, Cinema Hero, and more.
  - Push custom gallery photos in **4K (3840x2160)** or **HD (1920x1080)** straight to your TV Home wallpaper.
  - **2-Way Live Sync**: Pull changes made with your TV remote or push phone dock/pin/hide/rename settings, Kids Mode, OLED Burn-In Pixel Shift, and Boot Auto-Start app settings.
  - **Installed TV Launchers Switcher & JSON Profile Backup**: Scan installed `CATEGORY_HOME` launchers, switch active Home in 1 tap, and export/import full JSON profiles.
- **55 App Themes, 54 HD Wallpapers & AI 16:9 TV Wallpaper Studio**:
  - Switch between Obsidian Dark, Cartoon Pop UI, Daylight, and Material You with 55 curated color themes.
  - Generate custom widescreen **16:9 TV wallpapers** from text prompts using Gemini AI and install them live on your TV.
- **Direct URL APK Sideloader & Curated FOSS TV App Hub**:
  - Paste any direct `https://...apk` link to download and install on TV via ADB.
  - 1-tap open-source TV app catalog: **SmartTube Next**, **VLC for Android TV**, **LocalSend**, **Aerial Views (4K Apple TV Screensaver)**, and **Kodi Home Theater**.

### 4. Remote Tab — Live TV Remote, Keyboard & Input Switcher
- **Full Virtual D-Pad & Media Controls**: Up/Down/Left/Right/OK, Back, Home, Volume Up/Down/Mute, Play/Pause, Rewind/Fast-Forward, and Power/Sleep.
- **Direct Phone Keyboard Typing**: Type search queries, URLs, and logins from your phone keyboard directly into any TV text field.
- **Hardware TIS / HDMI-CEC Input Switcher**: Switch between `HDMI 1`, `HDMI 2`, `HDMI 3`, `HDMI 4`, and `AV` inputs.
- **Floating Glass TV Notifications**: Send custom on-screen toast alerts directly to your TV display.

### 5. Tools Tab — Pro Studio, File Explorer & Hardware Button Remapper
- **All Clean Engine (CleanYourTV Pipeline)**: One-tap full optimization combining safe debloat, AdGuard Private DNS, animation boost, cache cleanup, and clean Home activation with live ADB logs and auto error-fix.
- **Dual-Pane Phone <-> TV File & Split-APK Hub**: Browse `/sdcard`, `/Download`, and mounted USB drives; push photos, videos, music, docs, `.apk`, and multi-part `.xapk` bundles; pull files back to phone or clean residual files.
- **Hardware Remote Button Remapper**: Reassign OEM Netflix, Prime Video, Guide, or Red/Green/Yellow/Blue TV remote buttons using the on-TV Accessibility Service (`HomeKeyAccessibilityService`).
- **DNS Ping Benchmark & Network Doctor**: Benchmark AdGuard, Cloudflare `1.1.1.2` / `1.1.1.3`, Quad9, Mullvad, and Google DNS directly from your TV, apply Private DNS, run throughput probes, and fix clock/captive-portal "No Internet" bugs.
- **Cinema Display, Audio & OLED Calibration**: Night blue-light filter (`3400K`), custom resolution (`wm size`), font scaling, high-contrast text, Audio-Only OLED screen-off saver, Night Volume Cap, dead-pixel/OLED uniformity test slides, A/V sync beep pulse, and live GPU FPS bars.
- **Hardware Spec, Widevine DRM, Screen Recorder & Power Suite**: Inspect SoC/ABI/CPU cores/Widevine L1 or L3 DRM status, record 1080p MP4 TV screen clips, inspect live `logcat *:E` errors, analyze top storage-consuming TV apps, and trigger Reboot / Recovery / Bootloader / Power Off.

### 6. CleanTV Tab — Dedicated CleanYourTV 0.5.0-beta1 Hub
- **Guided 3-Step TV Setup Wizard**: Brand-aware walkthrough for enabling Developer Options and Debugging on your TV with Wi-Fi network mismatch detection.
- **17-Step Synchronized Install Pipeline**: Single source of truth linking overall percentage, live on-TV curtain overlay progress, and real-time ADB command status with resilient error handling.
- **Live Look, Dock & Cards Customizer**: Choose **Classic / Glass / Spotlight** styles, 4 to 8 apps per row, single-row scrolling, dock pinning, app labels, glow controls, and custom wallpapers.
- **Switched-Off Apps, Leftover Scanner & Atomic Rollback**: Re-enable any turned-off TV package individually, scan and clean temporary files/curtain helpers after OTA updates, or trigger instant atomic rollback to stock TV Home.

### Built-In AI Assistant & 108-Layer Integrity Shield
- **AI TV Diagnostic Assistant**: Powered by Firebase AI Logic (Gemini) to diagnose lag, ADB errors, bloatware questions, and optimal TV setups.
- **108-Layer Anti-Tamper & Security Shield**: Runtime integrity checks, intent validation, and local security audit panel.

---

## How to Use (Step-by-Step Guide)

### Step 1: Enable Debugging on Your Android TV / Google TV (One-Time Setup)
1. On your TV, open **Settings** (gear icon, top right).
2. Navigate to **System > About** (or **Device Preferences > About**).
3. Scroll down to **Android TV OS build** (or **Build**) and press **OK** on your TV remote **7 times** until you see *"You are now a developer!"*.
4. Press **Back** once, open **Developer options**, and turn **ON**:
   - **USB debugging** (required for Wi-Fi ADB on port `5555` on most TVs)
   - **Network debugging** or **Wireless debugging** (if available on Android 11+ TVs)

### Step 2: Connect Phone and TV
1. Make sure your **Android phone** and **Android TV** are connected to the **same Wi-Fi network** (or connect your TV to your phone's mobile hotspot).
2. Open **Rescue MyTV** on your phone.
3. On the **Home** tab, tap **Auto-Scan TV** — or tap **6-Digit Pair** if your TV uses Android 11+ Wireless Debugging pairing.
4. When a popup appears on your TV screen asking **"Allow USB debugging?"**, check **"Always allow from this computer"** and select **Allow / OK** using your TV remote.
5. Wait for the top pill badge to turn **green** with your TV's IP address (e.g., `192.168.1.42`).

### Step 3: Clean Your TV & Install Your New Home Screen
Choose whichever workflow fits your needs:
- **Fastest Full Setup (Recommended)**: Open the **CleanTV** tab (6th tab) or **Tools > All Clean My TV**, pick your preferred layout (Classic, Glass, Spotlight, or CleanOS 3D), and start the setup. A pre-change **Restore Point** is created automatically before anything changes.
- **Custom Bloatware Control**: Open the **Clean** tab, select your TV brand from the 12 presets, review toggled ad/tracking packages, and tap **Make it clean**.
- **Switch TV Launcher Looks**: Open the **Looks** tab, browse all **29 TV Launcher Looks** (or pick your own 4K photo / AI wallpaper), and tap **Use this look**.
- **Sideload Open-Source TV Apps**: Go to **Looks > FOSS & URL APK** to install SmartTube Next, VLC, LocalSend, Aerial Views, or Kodi in one tap, or paste any direct `.apk` URL.

### Step 4: Verify on TV (Safe Auto-Undo Protection)
- After switching your TV launcher, **Rescue MyTV** displays a live verification prompt with an automatic **90s–150s Safe Auto-Undo countdown**.
- Look at your TV screen:
  - Tap **"Yes, I see it"** to keep the clean new Home screen.
  - Tap **"No, put it back"** (or simply wait for the timer to expire) to automatically restore your stock OEM Home launcher.
- Anytime in the future, you can tap **Restore** / **Undo Everything** from the **Clean** or **CleanTV** tab to return your TV to its exact original factory state.

---

## Building From Source

### Prerequisites
- **Android Studio** (Ladybug or newer)
- **JDK 17+** (Gradle compiles with Java 11 bytecode target)
- **Android SDK 36** (`compileSdk = 36`, `minSdk = 24`)

### Build Commands
```bash
# Clone the repository
git clone https://github.com/boomku3-svg/Mytv.git
cd Mytv

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK (requires signing environment variables or local keystore)
./gradlew :app:assembleRelease
```

### Optional Environment Configuration
Copy `.env.example` to `.env` if you want to supply custom third-party keys locally (never commit `.env` or production keystores — both are excluded via `.gitignore`).

---

## Tech Stack & Architecture
- **UI**: Jetpack Compose + Material Design 3 + Custom OLED/Cartoon/Glass Dynamic Theming
- **Architecture**: MVVM + Repository Pattern (`ViewModel`, `StateFlow`, Kotlin Coroutines)
- **ADB Engine**: Pure-Kotlin Wi-Fi TCP/TLS ADB Client (`AdbClient`, `AdbKeyEvents`, `SafeDebloatEngine`, `CleanYourTvEngine`, `CleanYourTvPipelineRunner`, `GitHubLauncherInstaller`, `TvProStudioEngine`)
- **Local Storage**: Room Database (TV profiles, pre-flight restore snapshots, resumable restore queue, telemetry history) + DataStore / SharedPreferences
- **AI**: Firebase AI Logic (`Firebase.ai`) for TV troubleshooting and 16:9 wallpaper generation

---

## Disclaimer & Safety Notice
- **Rescue MyTV** uses standard Android ADB commands (`pm disable-user --user 0`, `cmd package set-home-activity`, `settings put global`) over your local network with your explicit TV authorization.
- All changes are **non-destructive and reversible** via the built-in Restore Point and Undo Everything engine.
- Core Android OS packages are protected by a hardcoded Anti-Brick Shield and cannot be disabled by the app.

## License
Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for full details.
