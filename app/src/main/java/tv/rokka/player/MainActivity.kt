package tv.rokka.player

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.HorizontalScrollView
import android.widget.ScrollView
import android.widget.TextView
import android.text.Editable
import android.text.TextWatcher
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class TvChannel(
    val name: String,
    val streamUrl: String,
    val group: String = "",
    val logo: String = "",
    val id: String = ""
)

class MainActivity : Activity() {
    private val io = Executors.newSingleThreadExecutor()
    private var player: ExoPlayer? = null
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var urlInput: EditText
    private lateinit var playerView: PlayerView
    private lateinit var searchInput: EditText
    private lateinit var groupBar: LinearLayout
    private var allChannels: List<TvChannel> = emptyList()
    private var selectedGroup: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 18, 26)
        window.navigationBarColor = Color.rgb(16, 18, 26)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(16, 18, 26))
            setPadding(16, 12, 16, 12)
        }
        val heading = TextView(this).apply {
            text = "ROKKA TV"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 4, 0, 12)
        }
        root.addView(heading)

        urlInput = EditText(this).apply {
            hint = "Pega la URL de tu lista M3U"
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(37, 42, 58))
        }
        root.addView(urlInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val load = Button(this).apply {
            text = "CARGAR LISTA"
            setOnClickListener { loadPlaylist(urlInput.text.toString().trim()) }
        }
        root.addView(load)

        status = TextView(this).apply {
            text = "Carga una lista M3U para ver tus canales."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 8)
        }
        root.addView(status)

        playerView = PlayerView(this).apply {
            useController = true
            setBackgroundColor(Color.BLACK)
        }
        root.addView(playerView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(210)
        ))

        val label = TextView(this).apply {
            text = "CANALES"
            textSize = 13f
            setTextColor(Color.rgb(32, 201, 151))
            setPadding(0, 14, 0, 8)
        }
        root.addView(label)

        searchInput = EditText(this).apply {
            hint = "Buscar canal o categoría"
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(12, 6, 12, 6)
            setBackgroundColor(Color.rgb(37, 42, 58))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    renderChannels()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        root.addView(searchInput)

        groupBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val groupScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(groupBar)
        }
        root.addView(groupScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
    }

    private fun loadPlaylist(address: String) {
        if (address.isBlank() || !(address.startsWith("https://") || address.startsWith("http://"))) {
            status.text = "Introduce una dirección HTTP o HTTPS válida."
            return
        }
        status.text = "Descargando y leyendo lista…"
        io.execute {
            var connection: HttpURLConnection? = null
            try {
                connection = URL(address).openConnection() as HttpURLConnection
                connection.connectTimeout = 12000
                connection.readTimeout = 20000
                connection.instanceFollowRedirects = true
                connection.setRequestProperty("User-Agent", "RokkaTV/0.2")
                connection.setRequestProperty("Accept", "application/x-mpegURL, audio/x-mpegurl, */*")
                val code = connection.responseCode
                if (code !in 200..299) error("HTTP $code")
                val body = connection.inputStream.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > 8 * 1024 * 1024) error("La lista supera el límite de 8 MB")
                        output.write(buffer, 0, count)
                    }
                    output.toString(Charsets.UTF_8.name())
                }
                val channels = parseM3u(body)
                runOnUiThread {
                    allChannels = channels
                    selectedGroup = ""
                    renderChannels()
                    val groups = channels.map { it.group }.filter { it.isNotBlank() }.distinct().size
                    status.text = if (channels.isEmpty()) "No se encontraron canales válidos en la lista."
                    else "Lista cargada: ${channels.size} canales · ${groups} grupos."
                }
            } catch (error: Exception) {
                val message = error.message?.take(100).orEmpty()
                runOnUiThread {
                    status.text = if (message.isBlank()) "No se pudo cargar la lista. Revisa la URL y la conexión."
                    else "Error al cargar la lista: $message"
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun renderChannels() {
        if (!::list.isInitialized) return
        val groups = allChannels.map { it.group }.filter { it.isNotBlank() }.distinct().sorted()
        groupBar.removeAllViews()
        (listOf("") + groups).forEach { group ->
            val button = Button(this).apply {
                text = if (group.isBlank()) "Todos" else group
                isAllCaps = false
                textSize = 11f
                setOnClickListener {
                    selectedGroup = group
                    renderChannels()
                }
            }
            groupBar.addView(button)
        }

        val query = if (::searchInput.isInitialized) searchInput.text.toString().trim() else ""
        val filtered = allChannels.filter { channel ->
            (selectedGroup.isBlank() || channel.group == selectedGroup) &&
                (query.isBlank() || channel.name.contains(query, true) || channel.group.contains(query, true))
        }
        list.removeAllViews()
        filtered.forEach { channel ->
            val item = Button(this).apply {
                text = if (channel.group.isBlank()) channel.name else "${channel.group} · ${channel.name}"
                isAllCaps = false
                setOnClickListener { play(channel) }
            }
            list.addView(item, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        if (allChannels.isNotEmpty()) {
            status.text = "Mostrando ${filtered.size} de ${allChannels.size} canales"
        }
    }

    private fun parseM3u(content: String): List<TvChannel> {
        val result = mutableListOf<TvChannel>()
        var name: String? = null
        var group = ""
        var logo = ""
        var id = ""
        val attributePattern = Regex("""([\w-]+)="([^"]*)"""")

        content.lineSequence().forEach { raw ->
            val line = raw.trim().removePrefix("\uFEFF")
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val metadata = line.substringBefore(',')
                    name = line.substringAfter(',', "").trim().ifBlank { "Canal" }
                    val attributes = attributePattern.findAll(metadata).associate { match ->
                        match.groupValues[1].lowercase() to match.groupValues[2]
                    }
                    group = attributes["group-title"].orEmpty()
                    logo = attributes["tvg-logo"].orEmpty()
                    id = attributes["tvg-id"].orEmpty()
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    group = line.substringAfter(':').trim()
                }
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

    private fun play(channel: TvChannel) {
        try {
            if (player == null) {
                player = ExoPlayer.Builder(this).build().also { playerView.player = it }
            }
            player?.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            player?.prepare()
            player?.play()
            status.text = "Reproduciendo: ${channel.name}"
        } catch (error: Exception) {
            status.text = "No se pudo iniciar este canal."
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        playerView.player = null
        player?.release()
        player = null
        io.shutdownNow()
        super.onDestroy()
    }
}
