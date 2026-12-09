package com.example.remote.input

import com.example.adb.AdbClient
import com.example.adb.AdbKeyEvents
import com.example.adb.TvProToolbox

/**
 * Modular Remote Control & Text/Clipboard Input Service (`remote/input`).
 * Handles key events, escaped ADB clipboard/text injection (with optional Enter submit),
 * Air-Mouse pointer taps, and direct package launches.
 */
class TvRemoteInputService(
    private val adbClient: AdbClient,
    private val proToolbox: TvProToolbox
) {
    suspend fun sendKey(
        keyCode: Int,
        label: String,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Boolean {
        val res = adbClient.shell("input keyevent $keyCode")
        onLog("input keyevent $keyCode ($label)", if (res.success) "OK" else (res.errorMessage ?: "Failed"), !res.success, res.exitCode)
        return res.success
    }

    suspend fun sendTextOrClipboard(
        rawText: String,
        pressEnterAfter: Boolean = false,
        onLog: (String, String, Boolean, Int?) -> Unit
    ): Pair<Boolean, String> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return false to "Enter or paste text first."
        val escaped = AdbKeyEvents.escapeForInputText(trimmed)
        val res = adbClient.shellWithExitCode("input text \"$escaped\"")
        if (res.success && pressEnterAfter) {
            adbClient.shell("input keyevent ${AdbKeyEvents.KEYCODE_ENTER}")
        }
        onLog(
            "input text (${trimmed.length} chars)",
            if (res.success) {
                if (pressEnterAfter) "Sent text + ENTER to TV" else "Sent text to TV"
            } else {
                res.output.ifBlank { res.errorMessage ?: "Failed" }
            },
            !res.success,
            res.exitCode
        )
        return res.success to if (res.success) "Sent to TV!" else "Text input failed (exit=${res.exitCode})"
    }

    suspend fun injectAirMouseTap(
        normX: Float,
        normY: Float,
        onLog: (String, String, Boolean, Int?) -> Unit
    ) {
        proToolbox.injectAirMouseTap(normX, normY) { cmd, out, isErr ->
            onLog(cmd, out, isErr, if (isErr) 1 else 0)
        }
    }
}
