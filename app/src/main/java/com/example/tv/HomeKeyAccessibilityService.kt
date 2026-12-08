package com.example.tv

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Optional HOME_KEY_SERVICE accessibility listener that intercepts physical remote Home presses
 * on Android TV / Fire TV firmware that restricts `cmd package set-home-activity`.
 */
class HomeKeyAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event != null &&
            event.keyCode == KeyEvent.KEYCODE_HOME &&
            event.action == KeyEvent.ACTION_UP
        ) {
            val intent = Intent(this, TvLauncherActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }
            startActivity(intent)
            return true
        }
        return super.onKeyEvent(event)
    }
}
