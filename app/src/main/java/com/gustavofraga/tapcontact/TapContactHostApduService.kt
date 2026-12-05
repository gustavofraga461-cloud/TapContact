package com.gustavofraga.tapcontact

import android.nfc.cardemulation.HostApduService
import android.os.Bundle

class TapContactHostApduService : HostApduService() {
    private val aid = byteArrayOf(0xF0.toByte(), 0x01, 0x02, 0x03, 0x04, 0x05, 0x06)
    private var selected = false

    override fun processCommandApdu(commandApdu: ByteArray, extras: Bundle?): ByteArray {
        if (commandApdu.size >= 5 &&
            commandApdu[0] == 0x00.toByte() &&
            commandApdu[1] == 0xA4.toByte() &&
            commandApdu[2] == 0x04.toByte()
        ) {
            val length = commandApdu[4].toInt() and 0xFF
            selected = length == aid.size &&
                commandApdu.size >= 5 + length &&
                commandApdu.copyOfRange(5, 5 + length).contentEquals(aid)
            return if (selected) SW_OK else SW_NOT_FOUND
        }

        if (!selected || commandApdu.size < 5 ||
            commandApdu[0] != 0x80.toByte() ||
            commandApdu[1] != 0xCA.toByte()
        ) return SW_NOT_FOUND

        val offset = ((commandApdu[2].toInt() and 0xFF) shl 8) or
            (commandApdu[3].toInt() and 0xFF)
        val prefs = getSharedPreferences("profile", MODE_PRIVATE)
        val name = prefs.getString("name", "").orEmpty()
        val phone = prefs.getString("phone", "").orEmpty()
        if (name.isBlank() || phone.isBlank()) return SW_NOT_FOUND

        val safeName = name.replace("\\", "\\\\").replace("\r", " ").replace("\n", " ")
        val safePhone = phone.replace("\r", "").replace("\n", "")
        val vcard = "BEGIN:VCARD\r\nVERSION:3.0\r\nFN:$safeName\r\nTEL;TYPE=CELL:$safePhone\r\nEND:VCARD\r\n"
            .toByteArray(Charsets.UTF_8)
        if (offset >= vcard.size) return SW_OK
        val end = minOf(offset + MAX_CHUNK, vcard.size)
        return vcard.copyOfRange(offset, end) + SW_OK
    }

    override fun onDeactivated(reason: Int) {
        selected = false
    }

    companion object {
        private const val MAX_CHUNK = 220
        private val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
        private val SW_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
    }
}
