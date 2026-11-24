package com.naveenapps.expensemanager.feature.settings.pispi

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.nio.charset.StandardCharsets

/**
 * Personal PI-SPI transfer QR (Merchant Channel 731).
 *
 * The payload contains only the SHID payment address. It deliberately excludes the phone
 * number and custom display name. Field order and CRC follow the BCEAO PI-SPI sandbox guide.
 */
internal object PiSpiQrCode {
    private const val GUI = "int.bceao.pi"
    private const val MERCHANT_CHANNEL_TRANSFER = "731"

    fun isValidShid(shid: String): Boolean = SHID_PATTERN.matches(shid)

    fun buildPayload(shid: String): String {
        require(SHID_PATTERN.matches(shid)) { "The SHID must be a valid UUID v4." }

        val merchantAccountInformation = tlv("00", GUI) + tlv("01", shid)
        val additionalData = tlv("11", MERCHANT_CHANNEL_TRANSFER)

        val payloadWithoutCrc = buildString {
            append("000201")
            append(tlv("36", merchantAccountInformation))
            append("52040000")
            append("5303952")
            append("5802CI")
            append("5901X")
            append("6001X")
            append(tlv("62", additionalData))
            append("6304")
        }
        return payloadWithoutCrc + crc16Ccitt(payloadWithoutCrc)
    }

    fun createBitmap(shid: String, size: Int = 768): Bitmap {
        val payload = buildPayload(shid)
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 4,
            EncodeHintType.CHARACTER_SET to StandardCharsets.UTF_8.name(),
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, size, 0, 0, size, size)
        }
    }

    private fun tlv(tag: String, value: String): String =
        tag + value.length.toString().padStart(2, '0') + value

    private fun crc16Ccitt(value: String): String {
        var crc = 0xFFFF
        value.toByteArray(StandardCharsets.UTF_8).forEach { byte ->
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }

    private val SHID_PATTERN = Regex(
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-4[0-9a-fA-F]{3}-[89aAbB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}"
    )
}
