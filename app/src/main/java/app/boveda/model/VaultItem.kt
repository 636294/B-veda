package app.boveda.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Tipos de elemento que puede guardar la boveda. */
enum class ItemType { LOGIN, CARD, NOTE }

/**
 * Un elemento de la boveda. Los campos se usan segun el tipo:
 * - LOGIN: username, password, url, totpSecret
 * - CARD:  holder, number, expiry, cvv
 * - NOTE:  body
 * `notes` es comun a los tres tipos.
 */
data class VaultItem(
    val id: String = UUID.randomUUID().toString(),
    val type: ItemType = ItemType.LOGIN,
    val name: String = "",
    val username: String = "",
    val password: String = "",
    val url: String = "",
    val totpSecret: String = "",
    val holder: String = "",
    val number: String = "",
    val expiry: String = "",
    val cvv: String = "",
    val body: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("name", name)
        put("username", username)
        put("password", password)
        put("url", url)
        put("totpSecret", totpSecret)
        put("holder", holder)
        put("number", number)
        put("expiry", expiry)
        put("cvv", cvv)
        put("body", body)
        put("notes", notes)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    companion object {
        fun fromJson(o: JSONObject): VaultItem = VaultItem(
            id = o.optString("id", UUID.randomUUID().toString()),
            type = runCatching { ItemType.valueOf(o.optString("type", "LOGIN")) }
                .getOrDefault(ItemType.LOGIN),
            name = o.optString("name"),
            username = o.optString("username"),
            password = o.optString("password"),
            url = o.optString("url"),
            totpSecret = o.optString("totpSecret"),
            holder = o.optString("holder"),
            number = o.optString("number"),
            expiry = o.optString("expiry"),
            cvv = o.optString("cvv"),
            body = o.optString("body"),
            notes = o.optString("notes"),
            createdAt = o.optLong("createdAt", 0L),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }
}

/** Serializacion del contenido completo de la boveda (antes de cifrar). */
object VaultSerializer {

    fun itemsToJson(items: List<VaultItem>): String {
        val array = JSONArray()
        items.forEach { array.put(it.toJson()) }
        return JSONObject().put("items", array).toString()
    }

    fun itemsFromJson(json: String): List<VaultItem> {
        val root = JSONObject(json)
        val array = root.optJSONArray("items") ?: return emptyList()
        val result = ArrayList<VaultItem>(array.length())
        for (i in 0 until array.length()) {
            result.add(VaultItem.fromJson(array.getJSONObject(i)))
        }
        return result
    }
}
