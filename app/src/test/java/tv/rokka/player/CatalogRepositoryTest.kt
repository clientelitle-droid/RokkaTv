package tv.rokka.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogRepositoryTest {
    @Test fun parsesMovieAndMetadata() {
        val result = CatalogRepository.parse("""{"items":[{"id":"m1","title":"Film","type":"movie","overview":"Plot","poster":"https://img/p.jpg","category":"Drama","year":"2025","streamUrl":"https://media/m.m3u8"}]}""")
        assertEquals(1, result.size)
        assertEquals("movie", result.single().normalizedType)
        assertEquals("Drama", result.single().category)
        assertEquals("https://media/m.m3u8", result.single().streamUrl)
    }

    @Test fun parsesSeriesSeasonsAndEpisodes() {
        val result = CatalogRepository.parse("""{"items":[{"title":"Series","type":"series","seasons":[{"title":"S1","episodes":[{"title":"E1","number":1,"streamUrl":"https://media/e.m3u8"}]}]}]}""").single()
        assertEquals("series", result.normalizedType)
        assertEquals("E1", result.seasons.single().episodes.single().title)
    }

    @Test fun parsesRucoStyleNamedFieldsAndSectionsWithoutInventingData() {
        val result = CatalogRepository.parse("""{"movies":[{"vod_id":"v1","vod_name":"Movie A","pic":"https://img/a.jpg","url":"https://media/a.m3u8"}],"series":[{"series_name":"Show B","temporadas":[{"nombre":"Temporada 1","episodios":[{"nombre":"Cap 1","url":"https://media/c1.m3u8"}]}]}],"channels":[{"channel_name":"Canal C","url":"https://media/c.m3u8"}]}""")
        assertEquals(3, result.size)
        assertEquals("movie", result[0].normalizedType)
        assertEquals("series", result[1].normalizedType)
        assertEquals("live", result[2].normalizedType)
        assertEquals("Canal C", result[2].title)
    }

    @Test fun acceptsTopLevelArray() {
        assertEquals(1, CatalogRepository.parse("""[{"name":"Film"}]""").size)
    }

    @Test fun rejectsUnrecognizedEmptyJson() {
        try { CatalogRepository.parse("""{"meta":{}}"""); throw AssertionError("Expected failure") }
        catch (expected: IllegalArgumentException) { assertTrue(expected.message.orEmpty().contains("No se encontraron")) }
    }

    @Test fun rejectsOversizedJson() {
        try { CatalogRepository.parse(" ".repeat(5 * 1024 * 1024 + 1)); throw AssertionError("Expected failure") }
        catch (expected: IllegalArgumentException) { assertTrue(expected.message.orEmpty().contains("5 MB")) }
    }
}
