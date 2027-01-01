package tv.rokka.player

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object CatalogRepository {
    @Volatile
    var lastLoadedJson: String = ""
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
            connection.setRequestProperty("User-Agent", "RokkaTV/0.6")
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
                    require(total <= 5 * 1024 * 1024) { "El catálogo supera el límite de 5 MB." }
                    output.append(String(buffer, 0, count, Charsets.UTF_8))
                }
                output.toString()
            }
            lastLoadedJson = body
            return parse(body)
        } finally {
            connection.disconnect()
        }
    }

    fun parse(body: String): List<CatalogItem> {
        require(body.toByteArray(Charsets.UTF_8).size <= 5 * 1024 * 1024) {
            "El catálogo supera el límite de 5 MB."
        }
        val root = JSONObject(body)
        val items = root.optJSONArray("items") ?: error("El JSON debe contener un arreglo 'items'.")
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val parsed = CatalogItem.fromJson(item)
                if (parsed.title.isNotBlank()) add(parsed)
            }
        }
    }
}
