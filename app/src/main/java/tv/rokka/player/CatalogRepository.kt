package tv.rokka.player

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL

object CatalogRepository {
    @Volatile var lastLoadedJson: String = ""
        private set

    fun load(endpoint: String): List<CatalogItem> {
        require(endpoint.startsWith("https://", true) || endpoint.startsWith("http://", true)) {
            "Introduce una URL HTTP o HTTPS válida."
        }
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 12000
            connection.readTimeout = 20000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "RokkaTV/0.7")
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) error("El servidor respondió HTTP ${code}.")
            val body = connection.inputStream.use { input ->
                val output = StringBuilder()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_BYTES) { "El catálogo supera el límite de 5 MB." }
                    output.append(String(buffer, 0, count, Charsets.UTF_8))
                }
                output.toString()
            }
            val result = parse(body)
            lastLoadedJson = body
            return result
        } finally { connection.disconnect() }
    }

    fun parse(body: String): List<CatalogItem> {
        require(body.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) {
            "El catálogo supera el límite de 5 MB."
        }
        val root = try { JsonParser.parseString(body) }
        catch (error: Exception) { throw IllegalArgumentException("El catálogo JSON no es válido.", error) }
        val output = mutableListOf<CatalogItem>()
        when {
            root.isJsonArray -> appendArray(root.asJsonArray, "movie", output)
            root.isJsonObject -> {
                val obj = root.asJsonObject
                val generic = firstArray(obj, "items", "list", "results", "data", "contents", "catalog")
                if (generic != null) appendArray(generic, "", output)
                else {
                    val sections = listOf(
                        "live" to listOf("live", "live_tv", "channels", "channel_list", "tv"),
                        "movie" to listOf("movies", "movie", "vod", "films"),
                        "series" to listOf("series", "tvshows", "tv_shows", "serials")
                    )
                    sections.forEach { (type, aliases) ->
                        aliases.forEach { key ->
                            val value = obj.get(key)
                            if (value != null && value.isJsonArray) appendArray(value.asJsonArray, type, output)
                        }
                    }
                }
            }
            else -> error("La raíz del catálogo debe ser un objeto o arreglo JSON.")
        }
        require(output.isNotEmpty()) {
            "No se encontraron elementos reconocibles. Se esperaba items/list/results/data o secciones live, movies y series."
        }
        return output.distinctBy { "${it.normalizedType}|${it.id}|${it.title}" }
    }

    private fun appendArray(array: JsonArray, defaultType: String, output: MutableList<CatalogItem>) {
        array.forEach { element ->
            if (!element.isJsonObject) return@forEach
            val item = CatalogItem.fromJson(element.asJsonObject, defaultType.ifBlank { "movie" })
            if (item.title != "Sin título") output += item
        }
    }

    private fun firstArray(obj: JsonObject, vararg names: String): JsonArray? =
        names.firstNotNullOfOrNull { name -> obj.get(name)?.takeIf { it.isJsonArray }?.asJsonArray }

    private const val MAX_BYTES = 5 * 1024 * 1024
}
