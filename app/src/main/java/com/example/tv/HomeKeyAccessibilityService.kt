package com.example.tv

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import org.json.JSONObject
import java.io.File

/**
 * On-TV Accessibility listener supporting:
 * 1) HOME key interception on Android TV / Fire TV firmware that blocks set-home-activity.
 * 2) Hardware Remote Button Remapping (Netflix, Prime, Red/Green/Yellow/Blue, Live Guide)
 *    loaded live from /sdcard/Download/MyTV/config.json.
 */
class HomeKeyAccessibilityService : AccessibilityService() {

    private var cachedRemaps: Map<Int, String> = emptyMap()
    private var lastConfigLoadMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null || event.action != KeyEvent.ACTION_UP) {
            return super.onKeyEvent(event)
        }

        if (event.keyCode == KeyEvent.KEYCODE_HOME) {
            launchMyTvHome()
            return true
        }

        val remaps = loadRemapsIfNeeded()
        val action = remaps[event.keyCode]
        if (!action.isNullOrBlank()) {
            executeRemapAction(action)
            return true
        }

        return super.onKeyEvent(event)
    }

    private fun executeRemapAction(action: String) {
        when (action) {
            "MYTV_HOME" -> launchMyTvHome()
            "MUTE" -> runCatching {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.adjustVolume(AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)
            }
            "YOUTUBE" -> launchPackage("com.google.android.youtube.tv")
            "SETTINGS" -> runCatching {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            else -> launchPackage(action)
        }
    }

    private fun launchMyTvHome() {
        val intent = Intent(this, TvLauncherActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        startActivity(intent)
    }

    private fun launchPackage(pkg: String) {
        runCatching {
            val launch = packageManager.getLeanbackLaunchIntentForPackage(pkg)
                ?: packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launch)
            }
        }
    }

    private fun loadRemapsIfNeeded(): Map<Int, String> {
        val now = System.currentTimeMillis()
        if (now - lastConfigLoadMs < 4_000L) return cachedRemaps
        lastConfigLoadMs = now
        val file = File("/sdcard/Download/MyTV/config.json")
        if (!file.exists() || !file.canRead()) return cachedRemaps
        runCatching {
            val json = JSONObject(file.readText())
            if (json.has("buttonRemaps")) {
                val obj = json.getJSONObject("buttonRemaps")
                val map = mutableMapOf<Int, String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    k.toIntOrNull()?.let { code -> map[code] = obj.getString(k) }
                }
                cachedRemaps = map
            }
        }
        return cachedRemaps
    }
}
