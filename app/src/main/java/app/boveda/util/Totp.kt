package app.boveda.util

import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Codigos TOTP segun RFC 6238 (HMAC-SHA1, periodo de 30 s, 6 digitos),
 * con decodificador Base32 propio (RFC 4648). Implementacion original.
 */
object Totp {

    private const val PERIOD_SECONDS = 30L
    private const val DIGITS = 6
    private const val MODULO = 1_000_000

    /** Genera el codigo actual; devuelve null si el secreto no es Base32 valido. */
    fun generate(secretBase32: String, timeMillis: Long = System.currentTimeMillis()): String? {
        val keyBytes = decodeBase32(secretBase32) ?: return null
        if (keyBytes.isEmpty()) return null
        val counter = timeMillis / 1000L / PERIOD_SECONDS
        val message = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(message)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val code = binary % MODULO
        return code.toString().padStart(DIGITS, '0')
    }

    /** Segundos que quedan para que caduque el codigo actual (1..30). */
    fun secondsRemaining(timeMillis: Long = System.currentTimeMillis()): Int {
        val seconds = timeMillis / 1000L
        return (PERIOD_SECONDS - (seconds % PERIOD_SECONDS)).toInt()
    }

    /** Decodifica Base32 tolerando espacios, guiones y minusculas. */
    fun decodeBase32(input: String): ByteArray? {
        val clean = input.uppercase().replace(" ", "").replace("-", "")
        if (clean.isEmpty()) return null
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val output = ArrayList<Byte>(clean.length * 5 / 8 + 1)
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            if (ch == '=') break
            val value = alphabet.indexOf(ch)
            if (value < 0) return null
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                output.add(((buffer shr bitsLeft) and 0xFF).toByte())
            }
        }
        return output.toByteArray()
    }
}
