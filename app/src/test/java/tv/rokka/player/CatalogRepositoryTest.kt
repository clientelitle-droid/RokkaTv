package tv.rokka.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CatalogRepositoryTest {
    @Test
    fun parsesMovieAndPreservesCatalogMetadata() {
        val json = """{
            "items": [{
                "id": "movie-1",
                "title": "Película de prueba",
                "type": "movie",
                "overview": "Descripción",
                "poster": "https://img.example/poster.jpg",
                "category": "Drama",
                "year": "2025",
                "streamUrl": "https://media.example/movie.m3u8"
            }]
        }"""
        val items = CatalogRepository.parse(json)
        assertEquals(1, items.size)
        val movie = items.single()
        assertEquals("movie-1", movie.id)
        assertEquals("Película de prueba", movie.title)
        assertEquals("movie", movie.normalizedType)
        assertEquals("Drama", movie.category)
        assertEquals("2025", movie.year)
        assertEquals("https://media.example/movie.m3u8", movie.streamUrl)
    }

    @Test
    fun parsesSeriesWithSeasonsAndEpisodes() {
        val json = """{
            "items": [{
                "id": "series-1",
                "title": "Serie de prueba",
                "type": "series",
                "seasons": [{
                    "title": "Temporada 1",
                    "episodes": [{
                        "number": 1,
                        "title": "Capítulo 1",
                        "streamUrl": "https://media.example/episode-1.m3u8"
                    }]
                }]
            }]
        }"""
        val series = CatalogRepository.parse(json).single()
        assertEquals("series", series.normalizedType)
        assertEquals(1, series.seasons.size)
        assertEquals("Temporada 1", series.seasons.single().title)
        val episode = series.seasons.single().episodes.single()
        assertEquals(1, episode.number)
        assertEquals("Capítulo 1", episode.title)
        assertEquals("https://media.example/episode-1.m3u8", episode.streamUrl)
    }

    @Test
    fun rejectsJsonWithoutItemsArray() {
        try {
            CatalogRepository.parse("""{"catalog": []}""")
            fail("Debió rechazar un JSON sin 'items'.")
        } catch (expected: IllegalStateException) {
            assertTrue(expected.message.orEmpty().contains("items"))
        }
    }

    @Test
    fun rejectsCatalogLargerThanFiveMegabytes() {
        try {
            CatalogRepository.parse(" ".repeat(5 * 1024 * 1024 + 1))
            fail("Debió rechazar un catálogo demasiado grande.")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("5 MB"))
        }
    }
}
