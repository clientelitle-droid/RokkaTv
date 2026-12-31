package tv.rokka.player

import org.json.JSONObject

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
        get() = type.lowercase().let { if (it == "movie" || it == "pelicula" || it == "película") "movie" else if (it == "series" || it == "serie") "series" else "live" }

    companion object {
        fun fromJson(json: JSONObject): CatalogItem {
            val seasonsJson = json.optJSONArray("seasons")
            val seasons = buildList {
                if (seasonsJson != null) for (i in 0 until seasonsJson.length()) {
                    val season = seasonsJson.optJSONObject(i) ?: continue
                    val episodesJson = season.optJSONArray("episodes")
                    val episodes = buildList {
                        if (episodesJson != null) for (j in 0 until episodesJson.length()) {
                            val episode = episodesJson.optJSONObject(j) ?: continue
                            add(CatalogEpisode(
                                title = episode.optString("title", "Episodio ${j + 1}"),
                                streamUrl = episode.optString("streamUrl"),
                                number = episode.optInt("number", j + 1)
                            ))
                        }
                    }
                    add(CatalogSeason(season.optString("title", "Temporada ${i + 1}"), episodes))
                }
            }
            return CatalogItem(
                id = json.optString("id", json.optString("title")),
                title = json.optString("title", "Sin título"),
                type = json.optString("type", "movie"),
                overview = json.optString("overview"),
                posterUrl = json.optString("poster"),
                streamUrl = json.optString("streamUrl"),
                category = json.optString("category"),
                year = json.optString("year"),
                seasons = seasons
            )
        }
    }
}
