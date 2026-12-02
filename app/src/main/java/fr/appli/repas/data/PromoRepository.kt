package fr.appli.repas.data

import android.content.Context
import fr.appli.repas.core.Promotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/**
 * Promotions connues sur ce téléphone :
 * - celles saisies à la main ou lues sur une photo de prospectus ;
 * - celles relevées automatiquement, publiées dans le dépôt GitHub (fichier promos/promos.json).
 */
class PromoRepository(context: Context) {

    private val prefs = context.getSharedPreferences("promos", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(Promotion.serializer())

    @Serializable
    private data class RemoteFile(val updatedAt: String? = null, val promotions: List<Promotion> = emptyList())

    fun local(): List<Promotion> = read(KEY_LOCAL)
    fun remote(): List<Promotion> = read(KEY_REMOTE)
    fun all(): List<Promotion> = local() + remote()

    fun add(promo: Promotion) = write(KEY_LOCAL, local() + promo)
    fun addAll(promos: List<Promotion>) = write(KEY_LOCAL, local() + promos)
    fun delete(id: String) = write(KEY_LOCAL, local().filterNot { it.id == id })

    /** Retire les promotions terminées depuis plus d'une semaine. */
    fun purgeOld(today: LocalDate) =
        write(KEY_LOCAL, local().filter { !LocalDate.parse(it.endDate).isBefore(today.minusDays(7)) })

    /** Identifiants des promos déjà signalées par une notification. */
    var notified: Set<String>
        get() = prefs.getStringSet(KEY_NOTIFIED, emptySet()) ?: emptySet()
        set(value) { prefs.edit().putStringSet(KEY_NOTIFIED, value).apply() }

    /**
     * Télécharge les promotions relevées automatiquement. Renvoie null si le fichier
     * n'est pas joignable (pas de réseau, ou relevé automatique pas encore en place).
     */
    suspend fun refreshRemote(): List<Promotion>? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(REMOTE_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            try {
                if (conn.responseCode != 200) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val promos = json.decodeFromString(RemoteFile.serializer(), body).promotions
                write(KEY_REMOTE, promos)
                promos
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun read(key: String): List<Promotion> =
        prefs.getString(key, null)?.let { runCatching { json.decodeFromString(listSerializer, it) }.getOrNull() } ?: emptyList()

    private fun write(key: String, list: List<Promotion>) {
        prefs.edit().putString(key, json.encodeToString(listSerializer, list)).apply()
    }

    companion object {
        private const val KEY_LOCAL = "local_v1"
        private const val KEY_REMOTE = "remote_v1"
        private const val KEY_NOTIFIED = "notified_v1"
        const val REMOTE_URL = "https://raw.githubusercontent.com/rfstrez-star/appli-repas/main/promos/promos.json"
    }
}
