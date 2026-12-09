package com.example.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.UiModeManager
import android.content.pm.PackageManager
import android.content.res.Configuration
import com.example.data.local.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Boot Persistence Guard for Android TV / Google TV:
 * Ensures that after a TV power cycle or OEM update, My TV Glass Dynamic Home
 * reloads its external config.json and optionally launches the configured boot auto-start app
 * or warms up the TV Home activity if running on a television device.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = PreferencesRepository(context.applicationContext)
                repo.syncFromExternalTvConfigIfPresent()
                val cfg = repo.configFlow.first()

                val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
                val isTvDevice = uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
                    context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)

                // Check if user configured a custom boot auto-start package in tv_home_state.json
                val bootFile = java.io.File("/sdcard/Download/MyTV/boot_autostart.txt")
                val bootPkg = if (bootFile.exists() && bootFile.canRead()) {
                    bootFile.readText().trim()
                } else ""

                if (bootPkg.isNotBlank() && bootPkg != context.packageName) {
                    TvAppLoader.launchApp(context, bootPkg)
                } else if (isTvDevice) {
                    val homeIntent = Intent(context, TvLauncherActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    }
                    runCatching { context.startActivity(homeIntent) }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
