package tv.rokka.player

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.HorizontalScrollView
import android.widget.ListView
import android.widget.TextView
import android.text.Editable
import android.text.TextWatcher
import android.widget.AdapterView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val io = Executors.newSingleThreadExecutor()
    private var player: ExoPlayer? = null
    private lateinit var status: TextView
    private lateinit var list: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var urlInput: EditText
    private lateinit var playerView: PlayerView
    private lateinit var searchInput: EditText
    private lateinit var groupBar: LinearLayout
    private var allChannels: List<TvChannel> = emptyList()
    private var displayedChannels: List<TvChannel> = emptyList()
    private var selectedGroup: String = ""
    private var currentChannelName: String = ""
    private lateinit var preferences: SharedPreferences
    private val favoriteUrls = linkedSetOf<String>()
    private var favoritesOnly = false
    private val openPlaylistRequest = 4102
    private val maxPlaylistBytes = 8 * 1024 * 1024

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = getSharedPreferences("rokka_library", MODE_PRIVATE)
        favoriteUrls.addAll(preferences.getStringSet("favorites", emptySet()) ?: emptySet())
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
        val catalogButton = Button(this).apply {
            text = "ABRIR CATÁLOGO · PELÍCULAS Y SERIES"
            isAllCaps = false
            setOnClickListener { startActivity(Intent(this@MainActivity, CatalogActivity::class.java)) }
        }
        root.addView(catalogButton)

        urlInput = EditText(this).apply {
            hint = "Pega la URL de tu lista M3U/M3U8"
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

        val sourceActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val load = Button(this).apply {
            text = "CARGAR URL"
            setOnClickListener { loadPlaylist(urlInput.text.toString().trim()) }
        }
        sourceActions.addView(load, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val openFile = Button(this).apply {
            text = "ABRIR ARCHIVO"
            setOnClickListener { openPlaylistPicker() }
        }
        sourceActions.addView(openFile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(sourceActions)

        status = TextView(this).apply {
            text = "Carga una lista M3U/M3U8 por URL o desde tu dispositivo."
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
        val favoritesButton = Button(this).apply {
            text = "★ FAVORITOS"
            isAllCaps = false
            setOnClickListener {
                favoritesOnly = !favoritesOnly
                text = if (favoritesOnly) "★ MOSTRANDO FAVORITOS" else "★ FAVORITOS"
                renderChannels()
            }
        }
        root.addView(label)
        root.addView(favoritesButton)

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
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderChannels() }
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

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        list = ListView(this).apply {
            this.adapter = this@MainActivity.adapter
            setBackgroundColor(Color.rgb(16, 18, 26))
            setOnItemClickListener { _: AdapterView<*>, _, position: Int, _ ->
                displayedChannels.getOrNull(position)?.let { play(it) }
            }
            setOnItemLongClickListener { _, _, position, _ ->
                displayedChannels.getOrNull(position)?.let { channel ->
                    if (!favoriteUrls.add(channel.streamUrl)) favoriteUrls.remove(channel.streamUrl)
                    preferences.edit().putStringSet("favorites", favoriteUrls.toSet()).apply()
                    status.text = if (channel.streamUrl in favoriteUrls) "Añadido a favoritos: ${channel.name}" else "Quitado de favoritos: ${channel.name}"
                    renderChannels()
                }
                true
            }
        }
        root.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        val savedSource = preferences.getString("playlist_source", null)
        if (!savedSource.isNullOrBlank()) {
            if (savedSource.startsWith("http://", true) || savedSource.startsWith("https://", true)) {
                urlInput.setText(savedSource)
                loadPlaylist(savedSource)
            } else {
                loadLocalPlaylist(Uri.parse(savedSource))
            }
        }
    }

    private fun openPlaylistPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "audio/x-mpegurl", "application/vnd.apple.mpegurl",
                "application/x-mpegURL", "text/plain", "application/octet-stream"
            ))
        }
        try {
            startActivityForResult(intent, openPlaylistRequest)
        } catch (_: Exception) {
            status.text = "No se pudo abrir el selector de archivos."
        }
    }

    @Deprecated("Using the platform document picker for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != openPlaylistRequest || resultCode != RESULT_OK) return
        data?.data?.let { uri ->
            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            preferences.edit().putString("playlist_source", uri.toString()).apply()
            loadLocalPlaylist(uri)
        }
    }

    private fun loadLocalPlaylist(uri: Uri) {
        status.text = "Leyendo lista del dispositivo…"
        io.execute {
            try {
                val body = contentResolver.openInputStream(uri)?.use { readLimited(it) }
                    ?: error("No se pudo abrir el archivo")
                val channels = M3uParser.parse(body)
                runOnUiThread { applyPlaylist(channels, uri.toString()) }
            } catch (error: Exception) {
                val message = error.message?.take(100).orEmpty()
                runOnUiThread {
                    status.text = if (message.isBlank()) "No se pudo leer la lista seleccionada."
                    else "Error al leer la lista: $message"
                }
            }
        }
    }

    private fun loadPlaylist(address: String) {
        if (address.isBlank() || !(address.startsWith("https://", true) || address.startsWith("http://", true))) {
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
                connection.setRequestProperty("User-Agent", "RokkaTV/0.4")
                connection.setRequestProperty("Accept", "application/x-mpegURL, audio/x-mpegurl, */*")
                val code = connection.responseCode
                if (code !in 200..299) error("HTTP $code")
                val body = connection.inputStream.use { readLimited(it) }
                val channels = M3uParser.parse(body)
                runOnUiThread { applyPlaylist(channels, address) }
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

    private fun readLimited(input: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > maxPlaylistBytes) error("La lista supera el límite de 8 MB")
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun applyPlaylist(channels: List<TvChannel>, source: String) {
        allChannels = channels
        preferences.edit().putString("playlist_source", source).apply()
        selectedGroup = ""
        renderChannels()
        val groups = channels.map { it.group }.filter { it.isNotBlank() }.distinct().size
        status.text = if (channels.isEmpty()) "No se encontraron canales válidos en la lista."
        else "Lista cargada: ${channels.size} canales · $groups grupos."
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
        displayedChannels = allChannels.filter { channel ->
            (!favoritesOnly || channel.streamUrl in favoriteUrls) &&
                (selectedGroup.isBlank() || channel.group == selectedGroup) &&
                (query.isBlank() || channel.name.contains(query, true) || channel.group.contains(query, true))
        }
        adapter.clear()
        adapter.addAll(displayedChannels.map { channel ->
            if (channel.group.isBlank()) channel.name else "${channel.group} · ${channel.name}"
        })
        adapter.notifyDataSetChanged()
        if (allChannels.isNotEmpty()) status.text = "Mostrando ${displayedChannels.size} de ${allChannels.size} canales"
    }

    private fun play(channel: TvChannel) {
        try {
            currentChannelName = channel.name
            if (player == null) {
                player = ExoPlayer.Builder(this).build().also { exo ->
                    playerView.player = exo
                    exo.addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            when (playbackState) {
                                Player.STATE_BUFFERING -> status.text = "Conectando: $currentChannelName…"
                                Player.STATE_READY -> status.text = "Reproduciendo: $currentChannelName"
                                Player.STATE_ENDED -> status.text = "La transmisión de $currentChannelName ha terminado."
                            }
                        }
                        override fun onPlayerError(error: PlaybackException) {
                            status.text = "No se pudo reproducir $currentChannelName: ${error.errorCodeName}"
                        }
                    })
                }
            }
            player?.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            player?.prepare()
            player?.play()
            status.text = "Conectando: ${channel.name}…"
        } catch (_: Exception) {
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
