package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMyTvColors

enum class PowerFeatureCategory(val id: String, val title: String) {
    ALL("all", "All (112)"),
    LAUNCHER_THEMES("launcher_home", "TV Home & Themes (22)"),
    DEBLOAT_BOOSTER("debloat", "Debloater & Tweaks (24)"),
    REMOTE_MACROS("remote", "Remote & Macros (22)"),
    FILES_NETWORK("network", "Files, Media & Net (24)"),
    AI_AUTOMATION("ai", "AI & Automation (20)")
}

data class PowerFeatureSpec(
    val number: Int,
    val id: String,
    val category: PowerFeatureCategory,
    val title: String,
    val subtitle: String,
    val adbOrActionCommand: String
)

object HundredPlusFeatureCatalog {

    val ALL_112_FEATURES: List<PowerFeatureSpec> = listOf(
        // =====================================================================
        // PILLAR 1: RESCUE MYTV HOME & UI / THEMES (1..22)
        // =====================================================================
        PowerFeatureSpec(1, "l1_open", PowerFeatureCategory.LAUNCHER_THEMES, "Open Rescue MyTV Home", "Launch your original Rescue MyTV Home screen", "ACTION:OPEN_TV_HOME"),
        PowerFeatureSpec(2, "l1_set_tv_safe", PowerFeatureCategory.LAUNCHER_THEMES, "Activate Rescue MyTV Home on TV (Stock Safe)", "Sets original Rescue MyTV Home on TV without disabling stock home", "ACTION:ACTIVATE_TV_HOME_ON_TV"),
        PowerFeatureSpec(3, "l1_restore_stock", PowerFeatureCategory.LAUNCHER_THEMES, "Switch Back to Default / Stock TV Home", "Instantly switches back to your original TV Home launcher", "ACTION:SWITCH_TO_DEFAULT_HOME"),
        PowerFeatureSpec(4, "l1_walnut_theme", PowerFeatureCategory.LAUNCHER_THEMES, "Apply CleanOS Walnut 3D Theme", "Applies warm walnut & champagne gold palette", "ACTION:THEME:cleanos_walnut_3d"),
        PowerFeatureSpec(5, "l1_dock_2x4", PowerFeatureCategory.LAUNCHER_THEMES, "8-Tile Pinned App Dock", "Configures 8 pinned streaming tiles on your TV Home dock", "ACTION:DOCK_COUNT:8"),
        PowerFeatureSpec(6, "l1_hero_zoom", PowerFeatureCategory.LAUNCHER_THEMES, "Hero Featured Row Focus Zoom", "Enables smooth focus zoom & crisp border glow on cards", "ACTION:HERO_ZOOM_ON"),
        PowerFeatureSpec(7, "l1_folders", PowerFeatureCategory.LAUNCHER_THEMES, "Smart Streaming & Game Folders", "Groups installed TV apps into Streaming, Live TV, Games & Tools", "ACTION:SORT:streaming"),
        PowerFeatureSpec(8, "l1_hidden_vault", PowerFeatureCategory.LAUNCHER_THEMES, "Hidden App Vault Manager", "Hides utility/background icons from the main TV dock", "ACTION:OPEN_CUSTOMIZE"),
        PowerFeatureSpec(9, "l1_parental_pin", PowerFeatureCategory.LAUNCHER_THEMES, "Parental PIN Lock (4-Digit Guard)", "Protects restricted apps & settings behind a 4-digit PIN", "ACTION:KIDS_MODE:true"),
        PowerFeatureSpec(10, "l1_kids_profile", PowerFeatureCategory.LAUNCHER_THEMES, "Kids Safe TV Profile Toggle", "Filters home row to kid-friendly apps and locks settings", "ACTION:KIDS_MODE_TOGGLE"),
        PowerFeatureSpec(11, "l1_aerial_screensaver", PowerFeatureCategory.LAUNCHER_THEMES, "Trigger 4K Aerial Screensaver", "Starts Android TV Dream / Aerial ambient screensaver now", "cmd dreams start-dreaming || service call dreams 1"),
        PowerFeatureSpec(12, "l1_burn_in_shift", PowerFeatureCategory.LAUNCHER_THEMES, "OLED Burn-In Pixel Shift Guard", "Subtly shifts UI elements periodically to protect OLED panels", "ACTION:OLED_SHIFT:true"),
        PowerFeatureSpec(13, "l1_overscan_reset", PowerFeatureCategory.LAUNCHER_THEMES, "TV Overscan Margin Calibrator (Reset)", "Resets TV overscan margins to crisp edge-to-edge 0,0,0,0", "wm overscan reset"),
        PowerFeatureSpec(14, "l1_status_widgets", PowerFeatureCategory.LAUNCHER_THEMES, "Top Bar Wi-Fi, Input, Clock & RAM Pills", "Enables live top-right status pills on TV Home", "ACTION:WIDGETS_ALL_ON"),
        PowerFeatureSpec(15, "l1_boot_target_home", PowerFeatureCategory.LAUNCHER_THEMES, "Boot Target: Rescue MyTV Home", "Launches Rescue MyTV Home automatically on TV power-on", "ACTION:BOOT_TARGET:home"),
        PowerFeatureSpec(16, "l1_boot_target_hdmi1", PowerFeatureCategory.LAUNCHER_THEMES, "Boot Target: Direct HDMI 1 Input", "Jumps straight to HDMI 1 on TV startup", "ACTION:BOOT_TARGET:hdmi1"),
        PowerFeatureSpec(17, "l1_custom_banners", PowerFeatureCategory.LAUNCHER_THEMES, "Sync Custom TV App Banners & Renames", "Pushes custom app labels and pinned order to TV config.json", "ACTION:SYNC_CONFIG"),
        PowerFeatureSpec(18, "l1_zero_lag_motion", PowerFeatureCategory.LAUNCHER_THEMES, "Instant 0ms Zero-Lag Motion Toggle", "Disables heavy transitions for ultra-fast D-pad response", "ACTION:ANIM_SPEED:0.0"),
        PowerFeatureSpec(19, "l1_60fps_spring", PowerFeatureCategory.LAUNCHER_THEMES, "60fps Liquid Glass Spring Motion", "Sets 0.25x hardware-accelerated snappy spring transitions", "ACTION:ANIM_SPEED:0.25"),
        PowerFeatureSpec(20, "l1_sort_az", PowerFeatureCategory.LAUNCHER_THEMES, "Sort TV Apps A-to-Z", "Orders all installed TV apps alphabetically", "ACTION:SORT:az"),
        PowerFeatureSpec(21, "l1_pull_sync", PowerFeatureCategory.LAUNCHER_THEMES, "Two-Way Sync: Pull TV Remote Changes", "Reads config changes made on the TV back into the phone", "ACTION:PULL_TV_SYNC"),
        PowerFeatureSpec(22, "l1_push_sync", PowerFeatureCategory.LAUNCHER_THEMES, "Two-Way Sync: Push 55-Theme Config to TV", "Pushes active theme, wallpaper, and dock layout to TV", "ACTION:SYNC_CONFIG"),

        // =====================================================================
        // PILLAR 2: ADB DEBLOATER, BOOSTER & SYSTEM TWEAKS (23..46)
        // =====================================================================
        PowerFeatureSpec(23, "db_auto_brand", PowerFeatureCategory.DEBLOAT_BOOSTER, "Auto-Detect TV Brand & Safe Preset", "Reads ro.product.manufacturer and selects brand-safe rules", "ACTION:AUTO_DETECT_BRAND"),
        PowerFeatureSpec(24, "db_safe_debloat", PowerFeatureCategory.DEBLOAT_BOOSTER, "Run Safe Ad & Bloatware Cleaner", "Disables selected ad/telemetry bloat with pre-change backup", "ACTION:RUN_SAFE_DEBLOAT"),
        PowerFeatureSpec(25, "db_anti_brick_verify", PowerFeatureCategory.DEBLOAT_BOOSTER, "Anti-Brick Shield Integrity Check", "Verifies WebView, Play Services, Wi-Fi & input packages are enabled", "pm list packages -e | grep -E 'webview|gms|vending|tv.settings'"),
        PowerFeatureSpec(26, "db_restore_all", PowerFeatureCategory.DEBLOAT_BOOSTER, "1-Tap Undo & Re-Enable Debloated Apps", "Restores disabled packages from latest backup snapshot", "ACTION:RESTORE_DEBLOATED_APPS"),
        PowerFeatureSpec(27, "db_ota_auditor", PowerFeatureCategory.DEBLOAT_BOOSTER, "Post-OTA Firmware Update Auditor", "Scans for bloatware re-enabled after a TV system update", "ACTION:RUN_OTA_AUDIT"),
        PowerFeatureSpec(28, "db_bg_limit_2", PowerFeatureCategory.DEBLOAT_BOOSTER, "Background App Process Limiter (Max 2)", "Limits background cached processes so streaming apps get max RAM", "service call activity 51 i32 2 2>/dev/null || settings put global always_finish_activities 0"),
        PowerFeatureSpec(29, "db_bg_limit_default", PowerFeatureCategory.DEBLOAT_BOOSTER, "Reset Background Process Limit to Standard", "Restores default Android TV multi-tasking process limit", "service call activity 51 i32 -1 2>/dev/null || true"),
        PowerFeatureSpec(30, "db_deep_cache", PowerFeatureCategory.DEBLOAT_BOOSTER, "Deep Trim All TV App Caches (999GB)", "Runs pm trim-caches 999G to reclaim internal flash storage", "ACTION:DEEP_TRIM_CACHE"),
        PowerFeatureSpec(31, "db_orphan_apks", PowerFeatureCategory.DEBLOAT_BOOSTER, "Clean Orphan APKs & /data/local/tmp", "Deletes leftover installer .apk and temp files on TV", "ACTION:CLEAN_ORPHAN_APKS"),
        PowerFeatureSpec(32, "db_quick_boost", PowerFeatureCategory.DEBLOAT_BOOSTER, "Measured RAM Boost (Before vs After MB)", "Frees background memory and measures exact MB reclaimed", "ACTION:QUICK_RAM_BOOST"),
        PowerFeatureSpec(33, "db_anim_025", PowerFeatureCategory.DEBLOAT_BOOSTER, "Turbo Animation Scale (0.25x Speed)", "Sets window, transition & animator scales to 0.25x", "ACTION:ANIM_SPEED:0.25"),
        PowerFeatureSpec(34, "db_anim_050", PowerFeatureCategory.DEBLOAT_BOOSTER, "Snappy Animation Scale (0.5x Speed)", "Sets window, transition & animator scales to 0.5x", "ACTION:ANIM_SPEED:0.5"),
        PowerFeatureSpec(35, "db_anim_100", PowerFeatureCategory.DEBLOAT_BOOSTER, "Restore Stock 1.0x Animation Speed", "Resets all 3 Android animation scales back to 1.0x", "ACTION:ANIM_SPEED:1.0"),
        PowerFeatureSpec(36, "db_dpi_320", PowerFeatureCategory.DEBLOAT_BOOSTER, "4K Crisp Display DPI Scaler (320 DPI)", "Sets TV display density to 320 DPI for standard 1080p/4K UI", "wm density 320"),
        PowerFeatureSpec(37, "db_dpi_260", PowerFeatureCategory.DEBLOAT_BOOSTER, "Compact Cinema DPI Scaler (260 DPI)", "Fits more app tiles and text on screen with 260 DPI", "wm density 260"),
        PowerFeatureSpec(38, "db_dpi_reset", PowerFeatureCategory.DEBLOAT_BOOSTER, "Reset TV Display DPI to Factory Default", "Runs wm density reset", "wm density reset"),
        PowerFeatureSpec(39, "db_sleep_60m", PowerFeatureCategory.DEBLOAT_BOOSTER, "Set TV Auto-Sleep Idle Timer (60 Min)", "Sets screen_off_timeout to 3,600,000 ms (60 minutes)", "settings put system screen_off_timeout 3600000"),
        PowerFeatureSpec(40, "db_grant_perms", PowerFeatureCategory.DEBLOAT_BOOSTER, "Grant Leanback & Dump Diagnostics Permissions", "Grants DUMP and WRITE_SECURE_SETTINGS to Rescue MyTV on TV", "pm grant com.aistudio.mytv.kzvqmx android.permission.DUMP 2>/dev/null || true"),
        PowerFeatureSpec(41, "db_ram_scorecard", PowerFeatureCategory.DEBLOAT_BOOSTER, "Refresh Live RAM & Health Scorecard", "Calculates TV health score (0-100) from free RAM, temp & storage", "ACTION:REFRESH_TELEMETRY"),
        PowerFeatureSpec(42, "db_retail_demo_kill", PowerFeatureCategory.DEBLOAT_BOOSTER, "Retail Store Demo Mode Killer", "Disables retail demo loop overlays on showroom/refurb TVs", "ACTION:KILL_RETAIL_DEMO"),
        PowerFeatureSpec(43, "db_apps_only_on", PowerFeatureCategory.DEBLOAT_BOOSTER, "Enable Google TV Apps-Only Mode", "Hides sponsored movie carousels on stock Google TV Home", "ACTION:APPS_ONLY:true"),
        PowerFeatureSpec(44, "db_apps_only_off", PowerFeatureCategory.DEBLOAT_BOOSTER, "Disable Google TV Apps-Only Mode", "Restores standard Google TV recommendation rows", "ACTION:APPS_ONLY:false"),
        PowerFeatureSpec(45, "db_dexopt_bg", PowerFeatureCategory.DEBLOAT_BOOSTER, "Optimize TV App Compilation (bg-dexopt)", "Triggers Android ART background dex optimization for faster app loads", "cmd package bg-dexopt-job"),
        PowerFeatureSpec(46, "db_storage_df", PowerFeatureCategory.DEBLOAT_BOOSTER, "Live Internal Flash & Partition Storage Map", "Shows /data free space and mount utilization via df -h", "df -h /data /sdcard"),

        // =====================================================================
        // PILLAR 3: SMART REMOTE, MEDIA, MACROS & DISPLAY (47..68)
        // =====================================================================
        PowerFeatureSpec(47, "rm_hdmi1", PowerFeatureCategory.REMOTE_MACROS, "Instant HDMI 1 Source Switch", "Sends hardware KEYCODE_TV_INPUT_HDMI_1 to TV", "input keyevent 243"),
        PowerFeatureSpec(48, "rm_hdmi2", PowerFeatureCategory.REMOTE_MACROS, "Instant HDMI 2 Source Switch", "Sends hardware KEYCODE_TV_INPUT_HDMI_2 to TV", "input keyevent 244"),
        PowerFeatureSpec(49, "rm_hdmi3", PowerFeatureCategory.REMOTE_MACROS, "Instant HDMI 3 Source Switch", "Sends hardware KEYCODE_TV_INPUT_HDMI_3 to TV", "input keyevent 245"),
        PowerFeatureSpec(50, "rm_hdmi4", PowerFeatureCategory.REMOTE_MACROS, "Instant HDMI 4 Source Switch", "Sends hardware KEYCODE_TV_INPUT_HDMI_4 to TV", "input keyevent 246"),
        PowerFeatureSpec(51, "rm_cec_wake", PowerFeatureCategory.REMOTE_MACROS, "HDMI-CEC One-Touch Wake TV", "Wakes TV & switches active source via HDMI-CEC", "input keyevent KEYCODE_WAKEUP"),
        PowerFeatureSpec(52, "rm_macro_movie", PowerFeatureCategory.REMOTE_MACROS, "Movie Night Macro", "Dims alerts, trims RAM, sets smooth motion & opens cinema mode", "ACTION:MACRO:movie_night"),
        PowerFeatureSpec(53, "rm_macro_gaming", PowerFeatureCategory.REMOTE_MACROS, "Low-Latency Gaming Mode Macro", "Sets 0.0x animations, trims background RAM & boosts responsiveness", "ACTION:MACRO:gaming_mode"),
        PowerFeatureSpec(54, "rm_macro_bedtime", PowerFeatureCategory.REMOTE_MACROS, "Bedtime Night Cap Macro", "Enables blue-light comfort, lowers volume & prepares sleep timer", "ACTION:MACRO:bedtime"),
        PowerFeatureSpec(55, "rm_macro_turbo", PowerFeatureCategory.REMOTE_MACROS, "Turbo Clean & Speed Macro", "Runs cache trim, kills stray background apps & boosts animations", "ACTION:MACRO:turbo_clean"),
        PowerFeatureSpec(56, "rm_mute_toggle", PowerFeatureCategory.REMOTE_MACROS, "Instant TV Volume Mute / Unmute", "Toggles TV audio mute state over ADB", "input keyevent KEYCODE_VOLUME_MUTE"),
        PowerFeatureSpec(57, "rm_vol_up", PowerFeatureCategory.REMOTE_MACROS, "Volume Up Step (+)", "Raises TV speaker/soundbar volume by 1 step", "input keyevent KEYCODE_VOLUME_UP"),
        PowerFeatureSpec(58, "rm_vol_down", PowerFeatureCategory.REMOTE_MACROS, "Volume Down Step (-)", "Lowers TV speaker/soundbar volume by 1 step", "input keyevent KEYCODE_VOLUME_DOWN"),
        PowerFeatureSpec(59, "rm_play_pause", PowerFeatureCategory.REMOTE_MACROS, "Media Play / Pause Toggle", "Toggles media playback in YouTube, Netflix, Prime & Kodi", "input keyevent KEYCODE_MEDIA_PLAY_PAUSE"),
        PowerFeatureSpec(60, "rm_next_track", PowerFeatureCategory.REMOTE_MACROS, "Media Next Track / Episode", "Skips to next media item", "input keyevent KEYCODE_MEDIA_NEXT"),
        PowerFeatureSpec(61, "rm_prev_track", PowerFeatureCategory.REMOTE_MACROS, "Media Previous Track", "Returns to previous media item", "input keyevent KEYCODE_MEDIA_PREVIOUS"),
        PowerFeatureSpec(62, "rm_sleep_now", PowerFeatureCategory.REMOTE_MACROS, "Put TV to Instant Standby Sleep", "Sends KEYCODE_SLEEP safely over ADB", "input keyevent KEYCODE_SLEEP"),
        PowerFeatureSpec(63, "rm_screenshot", PowerFeatureCategory.REMOTE_MACROS, "Capture Live 1080p TV Screenshot", "Captures current TV display buffer directly to phone", "ACTION:TAKE_SCREENSHOT"),
        PowerFeatureSpec(64, "rm_audio_only_on", PowerFeatureCategory.REMOTE_MACROS, "Audio-Only Screen Dim Mode (Music)", "Dims display while Spotify/YouTube music keeps playing", "ACTION:AUDIO_ONLY:true"),
        PowerFeatureSpec(65, "rm_audio_only_off", PowerFeatureCategory.REMOTE_MACROS, "Wake Display from Audio-Only Mode", "Restores full screen brightness immediately", "ACTION:AUDIO_ONLY:false"),
        PowerFeatureSpec(66, "rm_blue_light_on", PowerFeatureCategory.REMOTE_MACROS, "Night Blue-Light Eye Comfort Filter", "Activates warm night-display tint for late-night viewing", "ACTION:BLUE_LIGHT:true"),
        PowerFeatureSpec(67, "rm_fps_overlay_on", PowerFeatureCategory.REMOTE_MACROS, "Toggle Live 60fps GPU Frame Monitor", "Enables on-TV GPU frame timing bars for smooth tuning", "ACTION:FPS_OVERLAY:true"),
        PowerFeatureSpec(68, "rm_call_mute", PowerFeatureCategory.REMOTE_MACROS, "Auto-Mute TV on Incoming Phone Call", "Toggles automatic TV mute when your phone rings", "ACTION:TOGGLE_MUTE_ON_CALL"),

        // =====================================================================
        // PILLAR 4: FILE MANAGER, APK SIDELOADER & NETWORK SUITE (69..92)
        // =====================================================================
        PowerFeatureSpec(69, "fn_dns_adguard", PowerFeatureCategory.FILES_NETWORK, "Enable AdGuard TV-Wide Ad-Block DNS", "Sets Private DNS to dns.adguard-dns.com across all apps", "ACTION:DNS:adguard"),
        PowerFeatureSpec(70, "fn_dns_cloudflare", PowerFeatureCategory.FILES_NETWORK, "Enable Cloudflare 1.1.1.1 Fast DNS", "Sets low-latency Cloudflare encrypted DoT DNS", "ACTION:DNS:cloudflare"),
        PowerFeatureSpec(71, "fn_dns_quad9", PowerFeatureCategory.FILES_NETWORK, "Enable Quad9 Malware Shield DNS", "Sets dns.quad9.net to block malicious domains", "ACTION:DNS:quad9"),
        PowerFeatureSpec(72, "fn_dns_nextdns", PowerFeatureCategory.FILES_NETWORK, "Enable NextDNS Encrypted Privacy", "Sets dns.nextdns.io for encrypted DNS queries", "ACTION:DNS:nextdns"),
        PowerFeatureSpec(73, "fn_dns_off", PowerFeatureCategory.FILES_NETWORK, "Reset Private DNS to Default Router", "Turns off Private DNS override", "ACTION:DNS:off"),
        PowerFeatureSpec(74, "fn_wifi_diag", PowerFeatureCategory.FILES_NETWORK, "Wi-Fi Signal Strength, RSSI & Link Speed", "Reads live dBm signal, 2.4/5GHz band & Mbps link rate", "ACTION:WIFI_DIAGNOSTICS"),
        PowerFeatureSpec(75, "fn_wifi_reset", PowerFeatureCategory.FILES_NETWORK, "Flush & Heal TV Wi-Fi Stack", "Resets TV network interface & DNS cache without wiping saved passwords", "ACTION:WIFI_RESET"),
        PowerFeatureSpec(76, "fn_speed_probe", PowerFeatureCategory.FILES_NETWORK, "Run Live TV Download Speed Probe", "Measures real network throughput directly on the TV", "ACTION:SPEED_PROBE"),
        PowerFeatureSpec(77, "fn_dns_bench", PowerFeatureCategory.FILES_NETWORK, "Benchmark DNS Latency (AdGuard vs 1.1.1.1)", "Pings DNS resolvers from the TV to find lowest latency", "ACTION:DNS_BENCHMARK"),
        PowerFeatureSpec(78, "fn_ntp_fix", PowerFeatureCategory.FILES_NETWORK, "Fix TV Clock Sync & Captive Portal", "Fixes SSL/YouTube errors caused by wrong TV date or captive portal", "ACTION:FIX_CLOCK_CAPTIVE"),
        PowerFeatureSpec(79, "fn_browse_dl", PowerFeatureCategory.FILES_NETWORK, "Browse TV /sdcard/Download Folder", "Lists APKs, videos & photos in TV Downloads", "ACTION:BROWSE:/sdcard/Download"),
        PowerFeatureSpec(80, "fn_browse_mytv", PowerFeatureCategory.FILES_NETWORK, "Browse TV /sdcard/Download/MyTV Config", "Inspects synced wallpapers & config.json on TV", "ACTION:BROWSE:/sdcard/Download/MyTV"),
        PowerFeatureSpec(81, "fn_usb_list", PowerFeatureCategory.FILES_NETWORK, "List Mounted USB OTG Flash Drives", "Checks /storage for external USB sticks & hard drives", "ls -la /storage"),
        PowerFeatureSpec(82, "fn_list_user_apks", PowerFeatureCategory.FILES_NETWORK, "List All Installed 3rd-Party TV Apps", "Runs pm list packages -3 on connected TV", "pm list packages -3"),
        PowerFeatureSpec(83, "fn_list_disabled", PowerFeatureCategory.FILES_NETWORK, "Audit All Disabled Packages on TV", "Runs pm list packages -d to review disabled bloat", "pm list packages -d"),
        PowerFeatureSpec(84, "fn_widevine_check", PowerFeatureCategory.FILES_NETWORK, "Check Widevine L1/L3 4K DRM & HDR", "Inspects hardware DRM security level & Dolby/HDR support", "ACTION:INSPECT_HARDWARE"),
        PowerFeatureSpec(85, "fn_logcat_errors", PowerFeatureCategory.FILES_NETWORK, "Read Live TV Crash & Error Logcat", "Pulls recent fatal/error lines from Android TV logcat", "ACTION:REFRESH_LOGCAT"),
        PowerFeatureSpec(86, "fn_ip_routes", PowerFeatureCategory.FILES_NETWORK, "Show TV IPv4 Address & Gateway Route", "Displays active wlan0/eth0 IP and router gateway", "ip route"),
        PowerFeatureSpec(87, "fn_ping_google", PowerFeatureCategory.FILES_NETWORK, "Ping Internet Gateway (Latency Test)", "Runs 3 ICMP pings to 8.8.8.8 from TV", "ping -c 3 8.8.8.8"),
        PowerFeatureSpec(88, "fn_cpu_info", PowerFeatureCategory.FILES_NETWORK, "Inspect TV SoC CPU Cores & Architecture", "Reads ro.product.cpu.abi & hardware chipset specs", "getprop ro.product.cpu.abi; getprop ro.hardware; getprop ro.board.platform"),
        PowerFeatureSpec(89, "fn_thermal_check", PowerFeatureCategory.FILES_NETWORK, "Check TV SoC Thermal & Temperature Zones", "Reads hardware thermal sensors to detect overheating", "dumpsys thermalservice | head -n 25"),
        PowerFeatureSpec(90, "fn_display_modes", PowerFeatureCategory.FILES_NETWORK, "Inspect 4K 60Hz / 24Hz Supported Display Modes", "Lists active TV resolution & HDMI refresh rate modes", "dumpsys display | grep -E 'mActiveMode|SupportedModes' | head -n 10"),
        PowerFeatureSpec(91, "fn_bt_paired", PowerFeatureCategory.FILES_NETWORK, "List Paired Bluetooth Remotes & Audio", "Reads paired BLE remotes, gamepads & soundbars", "dumpsys bluetooth_manager | grep -i -E 'Bonded|Connected' | head -n 15"),
        PowerFeatureSpec(92, "fn_open_settings", PowerFeatureCategory.FILES_NETWORK, "Open Native Android TV System Settings", "Jumps directly to TV System Settings via ADB", "am start -a android.settings.SETTINGS"),

        // =====================================================================
        // PILLAR 5: NEXT-LEVEL AI & SMART AUTOMATION (93..112)
        // =====================================================================
        PowerFeatureSpec(93, "ai_heal_adb", PowerFeatureCategory.AI_AUTOMATION, "AI Self-Heal ADB Offline / Unauthorized", "Runs smart ADB socket recovery & reconnect diagnostics", "ACTION:AI_HEAL_ADB"),
        PowerFeatureSpec(94, "ai_scan_tv", PowerFeatureCategory.AI_AUTOMATION, "Smart Subnet & mDNS TV Auto-Discovery", "Scans local Wi-Fi for Android TV & Google TV devices", "ACTION:SCAN_TV"),
        PowerFeatureSpec(95, "ai_multi_tv", PowerFeatureCategory.AI_AUTOMATION, "Multi-TV Health Sweep (All Saved TVs)", "Checks online status across all saved living/bedroom TVs", "ACTION:MULTI_TV_CHECK"),
        PowerFeatureSpec(96, "ai_open_youtube", PowerFeatureCategory.AI_AUTOMATION, "AI Quick Launch: YouTube TV", "Opens YouTube directly on your TV", "ACTION:OPEN_APP:YouTube"),
        PowerFeatureSpec(97, "ai_open_netflix", PowerFeatureCategory.AI_AUTOMATION, "AI Quick Launch: Netflix TV", "Opens Netflix directly on your TV", "ACTION:OPEN_APP:Netflix"),
        PowerFeatureSpec(98, "ai_open_prime", PowerFeatureCategory.AI_AUTOMATION, "AI Quick Launch: Prime Video", "Opens Amazon Prime Video on your TV", "ACTION:OPEN_APP:Prime Video"),
        PowerFeatureSpec(99, "ai_open_hotstar", PowerFeatureCategory.AI_AUTOMATION, "AI Quick Launch: JioHotstar", "Opens JioHotstar / Disney+ Hotstar on your TV", "ACTION:OPEN_APP:JioHotstar"),
        PowerFeatureSpec(100, "ai_open_spotify", PowerFeatureCategory.AI_AUTOMATION, "AI Quick Launch: Spotify TV", "Opens Spotify music player on your TV", "ACTION:OPEN_APP:Spotify"),
        PowerFeatureSpec(101, "ai_open_plex", PowerFeatureCategory.AI_AUTOMATION, "AI Quick Launch: Plex Media Server", "Opens Plex on your TV", "ACTION:OPEN_APP:Plex"),
        PowerFeatureSpec(102, "ai_open_kodi", PowerFeatureCategory.AI_AUTOMATION, "AI Quick Launch: Kodi Media Center", "Opens Kodi on your TV", "ACTION:OPEN_APP:Kodi"),
        PowerFeatureSpec(103, "ai_kill_youtube", PowerFeatureCategory.AI_AUTOMATION, "Force-Stop Frozen YouTube App", "Kills stuck YouTube process cleanly via am force-stop", "am force-stop com.google.android.youtube.tv"),
        PowerFeatureSpec(104, "ai_kill_netflix", PowerFeatureCategory.AI_AUTOMATION, "Force-Stop Frozen Netflix App", "Kills stuck Netflix process cleanly via am force-stop", "am force-stop com.netflix.ninja"),
        PowerFeatureSpec(105, "ai_kill_prime", PowerFeatureCategory.AI_AUTOMATION, "Force-Stop Frozen Prime Video", "Kills stuck Prime Video process cleanly", "am force-stop com.amazon.amazonvideo.livingroom"),
        PowerFeatureSpec(106, "ai_model_31", PowerFeatureCategory.AI_AUTOMATION, "Switch AI Engine to gemini-3.1-flash-lite", "Selects gemini-3.1-flash-lite for AI Agent & Wallpapers", "ACTION:SELECT_AI_MODEL:gemini-3.1-flash-lite"),
        PowerFeatureSpec(107, "ai_model_35", PowerFeatureCategory.AI_AUTOMATION, "Switch AI Engine to gemini-3.5-flash-lite", "Selects gemini-3.5-flash-lite for AI Agent & Wallpapers", "ACTION:SELECT_AI_MODEL:gemini-3.5-flash-lite"),
        PowerFeatureSpec(108, "ai_model_25", PowerFeatureCategory.AI_AUTOMATION, "Switch AI Engine to gemini-2.5-flash", "Selects gemini-2.5-flash for AI Agent & Wallpapers", "ACTION:SELECT_AI_MODEL:gemini-2.5-flash"),
        PowerFeatureSpec(109, "ai_model_20", PowerFeatureCategory.AI_AUTOMATION, "Switch AI Engine to gemini-2.0-flash", "Selects gemini-2.0-flash for AI Agent & Wallpapers", "ACTION:SELECT_AI_MODEL:gemini-2.0-flash"),
        PowerFeatureSpec(110, "ai_model_latest", PowerFeatureCategory.AI_AUTOMATION, "Switch AI Engine to gemini-flash-latest", "Selects gemini-flash-latest for AI Agent & Wallpapers", "ACTION:SELECT_AI_MODEL:gemini-flash-latest"),
        PowerFeatureSpec(111, "ai_battery_remotes", PowerFeatureCategory.AI_AUTOMATION, "Check Bluetooth Remote Battery Levels", "Scans connected BLE remotes for low-battery warnings", "ACTION:REFRESH_TELEMETRY"),
        PowerFeatureSpec(112, "ai_security_audit", PowerFeatureCategory.AI_AUTOMATION, "Run 105-Layer Security & Anti-Tamper Self-Audit", "Verifies hardware-bound Device ID, signature, and runtime watchdogs", "ACTION:SECURITY_AUDIT")
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HundredPlusFeaturesHubCard(
    selectedAiModel: String,
    lastExecutedOutput: String,
    onExecuteFeature: (PowerFeatureSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMyTvColors.current
    var selectedCategory by rememberSaveable { mutableStateOf(PowerFeatureCategory.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredFeatures = remember(selectedCategory, searchQuery) {
        HundredPlusFeatureCatalog.ALL_112_FEATURES.filter { item ->
            val matchesCat = selectedCategory == PowerFeatureCategory.ALL || item.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.subtitle.lowercase().contains(q) ||
                item.adbOrActionCommand.lowercase().contains(q) ||
                "#${item.number}" in q
            matchesCat && matchesSearch
        }
    }

    CartoonPopCard(
        borderColor = extended.glowStart,
        modifier = modifier
            .fillMaxWidth()
            .testTag("hundred_plus_features_hub_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = extended.glowStart)
                Column {
                    Text(
                        text = "100+ Power Features & Functions Hub (112 Active)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Rescue MyTV Home • 55 Themes • Safe Debloater • Air-Mouse/Macros • Network • AI ADB ($selectedAiModel)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("Search 112 features (e.g. TV Home, Stock Home, DPI, DNS, HDMI, AI)...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hundred_plus_search_input")
        )

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PowerFeatureCategory.entries, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = {
                        Text(
                            text = cat.title,
                            fontWeight = if (selectedCategory == cat) FontWeight.ExtraBold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("hundred_plus_cat_${cat.id}")
                )
            }
        }

        if (lastExecutedOutput.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF090D16),
                border = BorderStroke(1.dp, extended.success.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Latest Feature Execution Output:",
                        color = extended.success,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = lastExecutedOutput.take(360),
                        color = Color(0xFFE2E8F0),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            filteredFeatures.forEach { feature ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("power_feature_item_${feature.number}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = extended.glowStart.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "#${feature.number}",
                                        color = extended.glowStart,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = feature.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = feature.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = feature.adbOrActionCommand,
                                    color = Color(0xFF38BDF8),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onExecuteFeature(feature) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("run_power_feature_btn_${feature.number}")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Run", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
