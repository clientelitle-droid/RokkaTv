package tv.rokka.player

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject

data class CatalogEpisode(val title: String, val streamUrl: String, val number: Int = 0)
data class CatalogSeason(val title: String, val episodes: List<CatalogEpisode>)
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
                "movie", "movies", "film", "films", "pelicula", "película", "vod" -> "movie"
                "series", "serie", "tvshow", "tv_show" -> "series"
                else -> "live"
            }
        }

    companion object {
        fun fromJson(json: JsonObject, defaultType: String = "movie"): CatalogItem {
            val rawSeasons = json.arrayAny("seasons", "temporadas")
                ?: json.objAny("seasons", "temporadas")?.let { it.entrySet().map { e -> e.value }.toJsonArray() }
            val seasons = rawSeasons?.mapIndexedNotNull { index, element ->
                val season = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapIndexedNotNull null
                val episodes = season.arrayAny("episodes", "episodios", "chapters", "capitulos")
                    ?.mapIndexedNotNull { episodeIndex, episodeElement ->
                        val episode = episodeElement.takeIf { it.isJsonObject }?.asJsonObject
                            ?: return@mapIndexedNotNull null
                        CatalogEpisode(
                            title = episode.stringAny("title", "name", "nombre", "titulo")
                                .ifBlank { "Episodio ${episodeIndex + 1}" },
                            streamUrl = episode.stringAny("streamUrl", "url", "link", "playUrl", "play_url", "file"),
                            number = episode.intAny(episodeIndex + 1, "number", "episode", "episode_number", "numero")
                        )
                    }.orEmpty()
                CatalogSeason(
                    title = season.stringAny("title", "name", "nombre", "titulo")
                        .ifBlank { "Temporada ${index + 1}" },
                    episodes = episodes
                )
            }.orEmpty()

            return CatalogItem(
                id = json.stringAny("id", "_id", "contentId", "content_id", "vod_id")
                    .ifBlank { json.stringAny("title", "name", "nombre") },
                title = json.stringAny("title", "name", "nombre", "vod_name", "channel_name", "series_name")
                    .ifBlank { "Sin título" },
                type = json.stringAny("type", "kind", "content_type").ifBlank { defaultType },
                overview = json.stringAny("overview", "description", "plot", "intro", "desc"),
                posterUrl = json.stringAny("poster", "posterUrl", "cover", "image", "pic", "logo"),
                streamUrl = json.stringAny("streamUrl", "url", "playUrl", "play_url", "link", "stream", "source"),
                category = json.stringAny("category", "genre", "group", "class", "category_name"),
                year = json.stringAny("year", "release_year", "releaseDate"),
                seasons = seasons
            )
        }
    }
}

private fun JsonObject.arrayAny(vararg names: String): JsonArray? =
    names.firstNotNullOfOrNull { name -> get(name)?.takeIf { it.isJsonArray }?.asJsonArray }
private fun JsonObject.objAny(vararg names: String): JsonObject? =
    names.firstNotNullOfOrNull { name -> get(name)?.takeIf { it.isJsonObject }?.asJsonObject }
private fun JsonObject.stringAny(vararg names: String): String {
    for (name in names) {
        val value = get(name) ?: continue
        if (value.isJsonPrimitive && !value.isJsonNull) return runCatching { value.asString }.getOrDefault("")
    }
    return ""
}
private fun JsonObject.intAny(default: Int, vararg names: String): Int {
    for (name in names) {
        val value = get(name) ?: continue
        runCatching { return value.asInt }
    }
    return default
}
private fun List<JsonElement>.toJsonArray(): JsonArray = JsonArray().also { array -> forEach(array::add) }
