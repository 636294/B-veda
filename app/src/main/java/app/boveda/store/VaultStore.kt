package app.boveda.store

import android.content.Context
import app.boveda.crypto.VaultCrypto
import app.boveda.model.VaultItem
import app.boveda.model.VaultSerializer
import org.json.JSONObject
import java.io.File
import javax.crypto.spec.SecretKeySpec

/**
 * Almacen de la boveda: un unico archivo JSON en el almacenamiento privado
 * de la app (filesDir) con esta forma:
 *
 * {
 *   "version": 1,
 *   "kdf": { "salt": "<base64>", "iterations": 210000 },
 *   "ciphertext": "<base64: IV + AES-256-GCM del JSON de elementos>"
 * }
 *
 * La clave derivada vive solo en memoria mientras la boveda esta abierta;
 * al bloquear, se descarta junto con los elementos descifrados.
 */
class VaultStore(context: Context) {

    private val file = File(context.filesDir, "boveda_vault.json")

    var isUnlocked: Boolean = false
        private set

    var items: List<VaultItem> = emptyList()
        private set

    private var key: SecretKeySpec? = null
    private var salt: ByteArray? = null
    private var iterations: Int = VaultCrypto.DEFAULT_ITERATIONS

    fun vaultExists(): Boolean = file.exists()

    /** Crea una boveda nueva y vacia protegida con la contrasena dada. */
    fun createVault(password: CharArray) {
        val newSalt = VaultCrypto.newSalt()
        val derived = VaultCrypto.deriveKey(password, newSalt, VaultCrypto.DEFAULT_ITERATIONS)
        salt = newSalt
        iterations = VaultCrypto.DEFAULT_ITERATIONS
        key = derived
        items = emptyList()
        isUnlocked = true
        persist()
    }

    /**
     * Intenta desbloquear. Devuelve false si la contrasena es incorrecta
     * (la etiqueta GCM no verifica) o si el archivo esta corrupto.
     */
    fun unlock(password: CharArray): Boolean {
        return try {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val kdf = root.getJSONObject("kdf")
            val storedSalt = VaultCrypto.decodeBase64(kdf.getString("salt"))
            val storedIterations = kdf.getInt("iterations")
            val derived = VaultCrypto.deriveKey(password, storedSalt, storedIterations)
            val plain = VaultCrypto.decrypt(derived, root.getString("ciphertext"))
            items = VaultSerializer.itemsFromJson(String(plain, Charsets.UTF_8))
            salt = storedSalt
            iterations = storedIterations
            key = derived
            isUnlocked = true
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Bloquea la boveda: descarta la clave y los datos en claro de memoria. */
    fun lock() {
        key = null
        items = emptyList()
        isUnlocked = false
    }

    /** Sustituye la lista de elementos y la persiste cifrada. */
    fun saveItems(newItems: List<VaultItem>) {
        check(isUnlocked) { "La boveda esta bloqueada" }
        items = newItems
        persist()
    }

    private fun persist() {
        val currentKey = key ?: return
        val currentSalt = salt ?: return
        val json = VaultSerializer.itemsToJson(items)
        val ciphertext = VaultCrypto.encrypt(currentKey, json.toByteArray(Charsets.UTF_8))
        val root = JSONObject()
        root.put("version", 1)
        root.put(
            "kdf",
            JSONObject()
                .put("salt", VaultCrypto.encodeBase64(currentSalt))
                .put("iterations", iterations)
        )
        root.put("ciphertext", ciphertext)
        file.writeText(root.toString(), Charsets.UTF_8)
    }
}
