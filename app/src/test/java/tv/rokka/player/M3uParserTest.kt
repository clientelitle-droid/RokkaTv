package tv.rokka.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {
    @Test
    fun parsesMetadataWithCommaInsideQuotedAttributeAndTitle() {
        val input = """#EXTM3U
#EXTINF:-1 tvg-id="news" group-title="News, World" tvg-logo="https://img.example/logo.png",Channel, One
https://stream.example/live.m3u8
"""
        val channels = M3uParser.parse(input)
        assertEquals(1, channels.size)
        assertEquals("Channel, One", channels[0].name)
        assertEquals("News, World", channels[0].group)
        assertEquals("news", channels[0].id)
        assertEquals("https://img.example/logo.png", channels[0].logo)
    }

    @Test
    fun supportsExtgrpAndBom() {
        val input = "\uFEFF#EXTM3U\n#EXTINF:-1,Canal Dos\n#EXTGRP:Deportes\nhttps://stream.example/tv\n"
        val channels = M3uParser.parse(input)
        assertEquals(1, channels.size)
        assertEquals("Deportes", channels[0].group)
    }

    @Test
    fun ignoresCommentsMalformedEntriesAndNonHttpUrls() {
        val input = """#EXTM3U
#EXTINF:-1,No URL
not-a-url
#EXTINF:-1,Comentario
#EXTVLCOPT:http-user-agent=Test
#EXTINF:-1,Canal válido
https://stream.example/live
"""
        val channels = M3uParser.parse(input)
        assertEquals(1, channels.size)
        assertEquals("Canal válido", channels[0].name)
        assertTrue(channels[0].streamUrl.startsWith("https://"))
    }
}
