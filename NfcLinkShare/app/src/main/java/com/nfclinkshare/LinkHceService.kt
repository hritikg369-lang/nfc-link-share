package com.nfclinkshare

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.cardemulation.HostApduService
import android.os.Bundle

/**
 * Emulates an NFC Forum Type 4 Tag containing one NDEF URI record (your link).
 * When another phone taps this one, its system tag reader:
 *   1. SELECTs the NDEF application (AID D2760000850101)
 *   2. SELECTs + READs the Capability Container file (E103)
 *   3. SELECTs + READs the NDEF file (E104)  -> finds the URL and opens it.
 */
class LinkHceService : HostApduService() {

    private enum class File { NONE, CC, NDEF }

    private var appSelected = false
    private var selectedFile = File.NONE
    private var ndefFile = ByteArray(0)

    override fun processCommandApdu(apdu: ByteArray, extras: Bundle?): ByteArray {
        if (!LinkStore.isEnabled(this)) return SW_NOT_FOUND
        val link = LinkStore.getLink(this) ?: return SW_NOT_FOUND
        if (apdu.size < 4) return SW_UNKNOWN

        val ins = apdu[1]
        val p1 = apdu[2]

        return when {
            // SELECT by AID: 00 A4 04 00 07 D2760000850101 (00)
            ins == INS_SELECT && p1 == 0x04.toByte() -> {
                if (apdu.size >= 12 && apdu.copyOfRange(5, 12).contentEquals(NDEF_AID)) {
                    appSelected = true
                    selectedFile = File.NONE
                    ndefFile = buildNdefFile(link)
                    SW_OK
                } else SW_NOT_FOUND
            }

            // SELECT by file ID: 00 A4 00 0C 02 E1 03 / E1 04
            ins == INS_SELECT && p1 == 0x00.toByte() && appSelected && apdu.size >= 7 -> {
                val fid = apdu.copyOfRange(5, 7)
                when {
                    fid.contentEquals(CC_FILE_ID) -> { selectedFile = File.CC; SW_OK }
                    fid.contentEquals(NDEF_FILE_ID) -> { selectedFile = File.NDEF; SW_OK }
                    else -> SW_NOT_FOUND
                }
            }

            // READ BINARY: 00 B0 offsetHi offsetLo Le
            ins == INS_READ_BINARY && appSelected -> {
                val data = when (selectedFile) {
                    File.CC -> buildCcFile(ndefFile.size)
                    File.NDEF -> ndefFile
                    File.NONE -> return SW_NOT_FOUND
                }
                val offset = ((apdu[2].toInt() and 0xFF) shl 8) or (apdu[3].toInt() and 0xFF)
                var le = if (apdu.size >= 5) apdu[4].toInt() and 0xFF else 0
                if (le == 0) le = 256
                if (offset > data.size) return SW_WRONG_OFFSET
                val end = minOf(offset + le, data.size)
                data.copyOfRange(offset, end) + SW_OK
            }

            else -> SW_UNKNOWN
        }
    }

    override fun onDeactivated(reason: Int) {
        appSelected = false
        selectedFile = File.NONE
    }

    /** NDEF file = 2-byte length (NLEN) + NDEF message with a URI record. */
    private fun buildNdefFile(link: String): ByteArray {
        val msg = NdefMessage(NdefRecord.createUri(link)).toByteArray()
        return byteArrayOf((msg.size shr 8).toByte(), (msg.size and 0xFF).toByte()) + msg
    }

    /** Capability Container: tells the reader where the NDEF file is and that it's read-only. */
    private fun buildCcFile(ndefFileSize: Int): ByteArray {
        val maxSize = maxOf(ndefFileSize, 0x0100)
        return byteArrayOf(
            0x00, 0x0F,             // CC length = 15
            0x20,                   // Mapping version 2.0
            0x00, 0x3B,             // MLe: max bytes per READ
            0x00, 0x34,             // MLc: max bytes per UPDATE
            0x04, 0x06,             // NDEF File Control TLV (T=4, L=6)
            0xE1.toByte(), 0x04,    // NDEF file ID
            (maxSize shr 8).toByte(), (maxSize and 0xFF).toByte(), // max NDEF file size
            0x00,                   // read access: free
            0xFF.toByte()           // write access: none (other phones can't overwrite it)
        )
    }

    companion object {
        private const val INS_SELECT: Byte = 0xA4.toByte()
        private const val INS_READ_BINARY: Byte = 0xB0.toByte()

        private val NDEF_AID = byteArrayOf(0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01)
        private val CC_FILE_ID = byteArrayOf(0xE1.toByte(), 0x03)
        private val NDEF_FILE_ID = byteArrayOf(0xE1.toByte(), 0x04)

        private val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
        private val SW_NOT_FOUND = byteArrayOf(0x6A, 0x82.toByte())
        private val SW_WRONG_OFFSET = byteArrayOf(0x6B, 0x00)
        private val SW_UNKNOWN = byteArrayOf(0x6F, 0x00)
    }
}
