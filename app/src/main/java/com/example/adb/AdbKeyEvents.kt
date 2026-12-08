package com.example.adb

object AdbKeyEvents {
    const val KEYCODE_HOME = 3
    const val KEYCODE_BACK = 4
    const val KEYCODE_DPAD_UP = 19
    const val KEYCODE_DPAD_DOWN = 20
    const val KEYCODE_DPAD_LEFT = 21
    const val KEYCODE_DPAD_RIGHT = 22
    const val KEYCODE_DPAD_CENTER = 23
    const val KEYCODE_VOLUME_UP = 24
    const val KEYCODE_VOLUME_DOWN = 25
    const val KEYCODE_POWER = 26
    const val KEYCODE_ENTER = 66
    const val KEYCODE_DEL = 67
    const val KEYCODE_MENU = 82
    const val KEYCODE_MEDIA_PLAY_PAUSE = 85
    const val KEYCODE_MEDIA_REWIND = 89
    const val KEYCODE_MEDIA_FAST_FORWARD = 90
    const val KEYCODE_VOLUME_MUTE = 164
    const val KEYCODE_SETTINGS = 176
    const val KEYCODE_TV_INPUT = 178
    const val KEYCODE_TV_INPUT_HDMI_1 = 243
    const val KEYCODE_TV_INPUT_HDMI_2 = 244

    /**
     * Escapes text safely for `adb shell input text`.
     */
    fun escapeForInputText(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw) {
            when (ch) {
                ' ' -> sb.append("%s")
                '"', '\'', '\\', '(', ')', '&', '|', ';', '<', '>', '`', '$', '*', '?', '!' -> {
                    sb.append('\\').append(ch)
                }
                '\n', '\r' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
