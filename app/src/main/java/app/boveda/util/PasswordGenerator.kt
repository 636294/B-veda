package app.boveda.util

import java.security.SecureRandom

/**
 * Generador de contrasenas con SecureRandom. Garantiza al menos un caracter
 * de cada conjunto activado y mezcla el resultado. Implementacion original.
 */
object PasswordGenerator {

    const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    const val DIGITS = "0123456789"
    const val SYMBOLS = "!@#\$%^&*()-_=+[]{};:,.<>?"

    fun generate(
        length: Int = 16,
        useLower: Boolean = true,
        useUpper: Boolean = true,
        useDigits: Boolean = true,
        useSymbols: Boolean = true
    ): String {
        val sets = mutableListOf<String>()
        if (useLower) sets.add(LOWER)
        if (useUpper) sets.add(UPPER)
        if (useDigits) sets.add(DIGITS)
        if (useSymbols) sets.add(SYMBOLS)
        require(sets.isNotEmpty()) { "Activa al menos un conjunto de caracteres" }
        val safeLength = length.coerceIn(sets.size, 128)
        val random = SecureRandom()
        val pool = sets.joinToString("")
        val chars = ArrayList<Char>(safeLength)
        // Un caracter garantizado por conjunto activado.
        for (set in sets) {
            chars.add(set[random.nextInt(set.length)])
        }
        // El resto sale del conjunto combinado.
        while (chars.size < safeLength) {
            chars.add(pool[random.nextInt(pool.length)])
        }
        // Mezcla Fisher-Yates con SecureRandom.
        for (i in chars.size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return chars.joinToString("")
    }
}
