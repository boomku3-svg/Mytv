package com.example.adb

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

object AdbKeyEvents {
    const val KEYCODE_HOME = 3
    const val KEYCODE_BACK = 4
    const val KEYCODE_0 = 7
    const val KEYCODE_1 = 8
    const val KEYCODE_2 = 9
    const val KEYCODE_3 = 10
    const val KEYCODE_4 = 11
    const val KEYCODE_5 = 12
    const val KEYCODE_6 = 13
    const val KEYCODE_7 = 14
    const val KEYCODE_8 = 15
    const val KEYCODE_9 = 16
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
    const val KEYCODE_MEDIA_NEXT = 87
    const val KEYCODE_MEDIA_PREVIOUS = 88
    const val KEYCODE_MEDIA_REWIND = 89
    const val KEYCODE_MEDIA_FAST_FORWARD = 90
    const val KEYCODE_PAGE_UP = 92
    const val KEYCODE_PAGE_DOWN = 93
    const val KEYCODE_BUTTON_A = 96
    const val KEYCODE_BUTTON_B = 97
    const val KEYCODE_BUTTON_X = 99
    const val KEYCODE_BUTTON_Y = 100
    const val KEYCODE_BUTTON_L1 = 102
    const val KEYCODE_BUTTON_R1 = 103
    const val KEYCODE_BUTTON_START = 108
    const val KEYCODE_BUTTON_SELECT = 109
    const val KEYCODE_VOLUME_MUTE = 164
    const val KEYCODE_CHANNEL_UP = 166
    const val KEYCODE_CHANNEL_DOWN = 167
    const val KEYCODE_WINDOW = 171
    const val KEYCODE_GUIDE = 172
    const val KEYCODE_CAPTIONS = 175
    const val KEYCODE_SETTINGS = 176
    const val KEYCODE_TV_INPUT = 178
    const val KEYCODE_PROG_RED = 183
    const val KEYCODE_PROG_GREEN = 184
    const val KEYCODE_PROG_YELLOW = 185
    const val KEYCODE_PROG_BLUE = 186
    const val KEYCODE_MEDIA_AUDIO_TRACK = 222
    const val KEYCODE_SLEEP = 223
    const val KEYCODE_WAKEUP = 224
    const val KEYCODE_TV_INPUT_HDMI_1 = 243
    const val KEYCODE_TV_INPUT_HDMI_2 = 244
    const val KEYCODE_TV_INPUT_HDMI_3 = 245
    const val KEYCODE_TV_INPUT_HDMI_4 = 246
    const val KEYCODE_TV_ZOOM_MODE = 255

    fun digitKeyCode(digit: Int): Int = KEYCODE_0 + digit.coerceIn(0, 9)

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

    /**
     * Sends a standard Wake-on-LAN (WoL) UDP Magic Packet to wake sleeping Ethernet-connected TVs / Shield TV.
     */
    suspend fun sendWakeOnLan(macAddress: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = macAddress.trim().replace("-", ":").split(":")
            require(clean.size == 6) { "Enter a valid MAC address like AA:BB:CC:DD:EE:FF" }
            val macBytes = ByteArray(6) { idx -> clean[idx].toInt(16).toByte() }
            val packetBytes = ByteArray(6 + 16 * 6)
            for (i in 0 until 6) packetBytes[i] = 0xFF.toByte()
            for (i in 0 until 16) {
                System.arraycopy(macBytes, 0, packetBytes, 6 + i * 6, 6)
            }
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val address = InetAddress.getByName("255.255.255.255")
                val packet = DatagramPacket(packetBytes, packetBytes.size, address, 9)
                socket.send(packet)
            }
        }
    }
}
