package tv.rokka.player

import com.google.gson.JsonObject

data class CatalogEpisode(
    val title: String,
    val streamUrl: String,
    val number: Int = 0
)

data class CatalogSeason(
    val title: String,
    val episodes: List<CatalogEpisode>
)

data class CatalogItem(
    val id: String,
    val title: String,
    val type: String,
    val overview: String = "",
    val posterUrl: String = "",
    val streamUrl: String = "",
    val category: String = "",
    val year: String = "",
    val seasons: List<CatalogSeason> = emptyList()
) {
    val normalizedType: String
        get() = type.lowercase().let {
            when (it) {
                "movie", "pelicula", "película" -> "movie"
                "series", "serie" -> "series"
                else -> "live"
            }
        }

    companion object {
        fun fromJson(json: JsonObject): CatalogItem {
            val seasons = json.getAsJsonArray("seasons")?.mapIndexedNotNull { index, element ->
                val season = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapIndexedNotNull null
                val episodes = season.getAsJsonArray("episodes")?.mapIndexedNotNull { episodeIndex, episodeElement ->
                    val episode = episodeElement.takeIf { it.isJsonObject }?.asJsonObject
                        ?: return@mapIndexedNotNull null
                    CatalogEpisode(
                        title = episode.string("title").ifBlank { "Episodio ${episodeIndex + 1}" },
                        streamUrl = episode.string("streamUrl"),
                        number = episode.int("number", episodeIndex + 1)
                    )
                }.orEmpty()
                CatalogSeason(
                    title = season.string("title").ifBlank { "Temporada ${index + 1}" },
                    episodes = episodes
                )
            }.orEmpty()

            return CatalogItem(
                id = json.string("id").ifBlank { json.string("title") },
                title = json.string("title").ifBlank { "Sin título" },
                type = json.string("type").ifBlank { "movie" },
                overview = json.string("overview"),
                posterUrl = json.string("poster"),
                streamUrl = json.string("streamUrl"),
                category = json.string("category"),
                year = json.string("year"),
                seasons = seasons
            )
        }
    }
}

private fun JsonObject.string(name: String): String {
    val value = get(name) ?: return ""
    return if (value.isJsonNull || !value.isJsonPrimitive) "" else value.asString
}

private fun JsonObject.int(name: String, default: Int): Int {
    val value = get(name) ?: return default
    return runCatching { value.asInt }.getOrDefault(default)
}
