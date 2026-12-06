package app.boveda.crypto

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Primitivas criptograficas de Boveda (implementacion original).
 *
 * - Derivacion de clave: PBKDF2-HMAC-SHA256, 210 000 iteraciones por defecto,
 *   sal aleatoria de 16 bytes, clave de 256 bits.
 * - Cifrado del contenido: AES-256-GCM con IV aleatorio de 12 bytes en cada
 *   guardado. Si la contrasena es incorrecta, la etiqueta GCM no verifica y
 *   el desbloqueo falla de forma limpia.
 */
object VaultCrypto {

    const val DEFAULT_ITERATIONS = 210_000

    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    private val random = SecureRandom()

    fun newSalt(): ByteArray = ByteArray(SALT_BYTES).also { random.nextBytes(it) }

    fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }

    /** Devuelve Base64( IV || texto cifrado + etiqueta GCM ). */
    fun encrypt(key: SecretKeySpec, plaintext: ByteArray): String {
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return encodeBase64(iv + ciphertext)
    }

    /** Lanza excepcion (AEADBadTagException) si la clave no es la correcta. */
    fun decrypt(key: SecretKeySpec, encoded: String): ByteArray {
        val combined = decodeBase64(encoded)
        require(combined.size > IV_BYTES) { "Datos de boveda corruptos" }
        val iv = combined.copyOfRange(0, IV_BYTES)
        val ciphertext = combined.copyOfRange(IV_BYTES, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun encodeBase64(data: ByteArray): String =
        Base64.encodeToString(data, Base64.NO_WRAP)

    fun decodeBase64(data: String): ByteArray =
        Base64.decode(data, Base64.NO_WRAP)
}
