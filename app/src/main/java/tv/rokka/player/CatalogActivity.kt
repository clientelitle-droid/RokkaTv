package tv.rokka.player

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.ScrollView
import java.util.concurrent.Executors

class CatalogActivity : Activity() {
    private val io = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var endpoint: EditText
    private lateinit var list: ListView
    private lateinit var adapter: CatalogAdapter
    private var allItems: List<CatalogItem> = emptyList()
    private var visibleItems: List<CatalogItem> = emptyList()
    private var selectedType = "all"
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 18, 26)
        window.navigationBarColor = Color.rgb(16, 18, 26)
        val prefs = getSharedPreferences("rokka_catalog", MODE_PRIVATE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.rgb(16, 18, 26))
        }
        root.addView(TextView(this).apply {
            text = "ROKKA TV  /  CATÁLOGO"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 12)
        })
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        nav.addView(makeButton("TV EN VIVO") { finish() }, LinearLayout.LayoutParams(0, -2, 1f))
        nav.addView(makeButton("TODO") { selectedType = "all"; render() }, LinearLayout.LayoutParams(0, -2, 1f))
        nav.addView(makeButton("PELÍCULAS") { selectedType = "movie"; render() }, LinearLayout.LayoutParams(0, -2, 1f))
        nav.addView(makeButton("SERIES") { selectedType = "series"; render() }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(nav)

        root.addView(TextView(this).apply {
            text = "FUENTE DEL CATÁLOGO"
            textSize = 12f
            setTextColor(Color.rgb(32, 201, 151))
            setPadding(0, 14, 0, 6)
        })
        endpoint = EditText(this).apply {
            hint = "URL del catálogo JSON autorizado"
            setSingleLine(true)
            textSize = 13f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(37, 42, 58))
            setText(prefs.getString("endpoint", ""))
        }
        root.addView(endpoint)
        root.addView(makeButton("CONECTAR / ACTUALIZAR CATÁLOGO") {
            val url = endpoint.text.toString().trim()
            if (url.isBlank()) {
                status.text = "Falta la dirección de la fuente autorizada."
            } else {
                prefs.edit().putString("endpoint", url).apply()
                connectCatalog(url)
            }
        })
        root.addView(makeButton("IMPORTAR CATÁLOGO JSON DESDE ARCHIVO") {
            openCatalogPicker()
        })
        status = TextView(this).apply {
            text = "El catálogo todavía no está conectado. Añade la URL de una API autorizada para cargar películas, series, temporadas y episodios."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, 8, 0, 8)
        }
        root.addView(status)
        val search = EditText(this).apply {
            hint = "Buscar título o categoría"
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(37, 42, 58))
            addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString().orEmpty()
                    render()
                }
                override fun afterTextChanged(s: android.text.Editable?) {}
            })
        }
        root.addView(search)
        adapter = CatalogAdapter(this)
        list = ListView(this).apply {
            this.adapter = this@CatalogActivity.adapter
            setBackgroundColor(Color.rgb(16, 18, 26))
            setOnItemClickListener { _, _, position, _ -> visibleItems.getOrNull(position)?.let { showDetails(it) } }
        }
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        val cachedCatalog = prefs.getString("catalog_json_cache", null)
        if (!cachedCatalog.isNullOrBlank()) {
            try {
                allItems = CatalogRepository.parse(cachedCatalog)
                render()
                status.text = "Catálogo guardado: ${allItems.size} elementos."
            } catch (_: Exception) {
                status.text = "El catálogo guardado no se pudo recuperar. Importa un JSON válido."
            }
        }
        val savedEndpoint = prefs.getString("endpoint", "").orEmpty()
        if (savedEndpoint.isNotBlank()) connectCatalog(savedEndpoint)
    }

    private val openCatalogRequest = 4207

    private fun openCatalogPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        try {
            startActivityForResult(intent, openCatalogRequest)
        } catch (_: Exception) {
            status.text = "No se pudo abrir el selector de archivos."
        }
    }

    @Deprecated("Using the platform document picker for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != openCatalogRequest || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        status.text = "Leyendo catálogo JSON…"
        io.execute {
            try {
                val body = contentResolver.openInputStream(uri)?.use { input ->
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
                } ?: error("No se pudo abrir el archivo.")
                val result = CatalogRepository.parse(body)
                runOnUiThread {
                    allItems = result
                    getSharedPreferences("rokka_catalog", MODE_PRIVATE).edit()
                        .putString("catalog_json_cache", body).apply()
                    render()
                    status.text = "Catálogo importado: ${result.size} elementos."
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "No se pudo importar: ${e.message ?: "JSON no válido"}"
                }
            }
        }
    }

    private fun connectCatalog(url: String) {
        status.text = "Conectando con la fuente…"
        io.execute {
            try {
                val result = CatalogRepository.load(url)
                runOnUiThread {
                    allItems = result
                    getSharedPreferences("rokka_catalog", MODE_PRIVATE).edit()
                        .putString("catalog_json_cache", CatalogRepository.lastLoadedJson).apply()
                    render()
                    status.text = "Catálogo recibido: ${result.size} elementos."
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "No se pudo cargar: ${e.message ?: "error de conexión"}" }
            }
        }
    }

    private fun makeButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 11f
        setOnClickListener { action() }
    }

    private fun render() {
        if (!::adapter.isInitialized) return
        visibleItems = allItems.filter {
            (selectedType == "all" || it.normalizedType == selectedType) &&
                (query.isBlank() || it.title.contains(query, true) || it.category.contains(query, true))
        }
        adapter.submit(visibleItems)
    }

    private fun showDetails(item: CatalogItem) {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 12, 24, 8)
        }
        content.addView(TextView(this).apply {
            text = item.title
            textSize = 20f
            setTextColor(Color.WHITE)
        })
        content.addView(TextView(this).apply {
            text = item.overview.ifBlank { "Sin descripción disponible." }
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, 10, 0, 10)
        })
        val scroll = ScrollView(this).apply { addView(content) }
        val dialog = AlertDialog.Builder(this)
            .setView(scroll)
            .setNegativeButton("Cerrar", null)
        if (item.normalizedType == "series") {
            item.seasons.forEach { season ->
                content.addView(TextView(this).apply {
                    text = season.title
                    textSize = 15f
                    setTextColor(Color.rgb(32, 201, 151))
                    setPadding(0, 8, 0, 4)
                })
                season.episodes.forEach { episode ->
                    content.addView(makeButton(episode.title) {
                        if (episode.streamUrl.isNotBlank()) openPlayer(episode.title, episode.streamUrl)
                        else status.text = "Este episodio no tiene una dirección de reproducción."
                    })
                }
            }
        } else {
            content.addView(makeButton("REPRODUCIR") {
                if (item.streamUrl.isNotBlank()) openPlayer(item.title, item.streamUrl)
                else status.text = "Este título no tiene una dirección de reproducción."
            })
        }
        dialog.show()
    }

    private fun openPlayer(title: String, url: String) {
        startActivity(Intent(this, CatalogPlayerActivity::class.java).apply {
            putExtra("title", title)
            putExtra("url", url)
        })
    }

    override fun onDestroy() {
        io.shutdownNow()
        if (::adapter.isInitialized) adapter.close()
        super.onDestroy()
    }
}
