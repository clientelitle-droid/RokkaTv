package tv.rokka.player

data class TvChannel(
    val name: String,
    val streamUrl: String,
    val group: String = "",
    val logo: String = "",
    val id: String = ""
)

object M3uParser {
    private val attributePattern = Regex("""([\\w-]+)="([^"]*)"""")

    fun parse(content: String): List<TvChannel> {
        val result = mutableListOf<TvChannel>()
        var name: String? = null
        var group = ""
        var logo = ""
        var id = ""

        content.lineSequence().forEach { raw ->
            val line = raw.trim().removePrefix("\\uFEFF")
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val delimiter = findTitleDelimiter(line)
                    val metadata = if (delimiter >= 0) line.substring(0, delimiter) else line
                    name = if (delimiter >= 0) line.substring(delimiter + 1).trim().ifBlank { "Canal" } else "Canal"
                    val attributes = attributePattern.findAll(metadata).associate { match ->
                        match.groupValues[1].lowercase() to match.groupValues[2]
                    }
                    group = attributes["group-title"].orEmpty()
                    logo = attributes["tvg-logo"].orEmpty()
                    id = attributes["tvg-id"].orEmpty()
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> group = line.substringAfter(':').trim()
                line.isNotBlank() && !line.startsWith("#") && name != null -> {
                    if (line.startsWith("http://", true) || line.startsWith("https://", true)) {
                        result.add(TvChannel(name!!, line, group, logo, id))
                    }
                    name = null
                    group = ""
                    logo = ""
                    id = ""
                }
            }
        }
        return result
    }

    private fun findTitleDelimiter(line: String): Int {
        var quoted = false
        for (index in line.indices) {
            when (line[index]) {
                '"' -> quoted = !quoted
                ',' -> if (!quoted) return index
            }
        }
        return -1
    }
}
