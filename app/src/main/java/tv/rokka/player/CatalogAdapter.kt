package tv.rokka.player

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class CatalogAdapter(private val activity: Activity) : BaseAdapter() {
    private val imageExecutor = Executors.newSingleThreadExecutor()
    private val cache = LruCache<String, Bitmap>(24)
    private var items: List<CatalogItem> = emptyList()

    fun submit(values: List<CatalogItem>) {
        items = values
        notifyDataSetChanged()
    }

    override fun getCount() = items.size
    override fun getItem(position: Int) = items[position]
    override fun getItemId(position: Int) = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val item = getItem(position)
        val row = (convertView as? LinearLayout) ?: LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            val poster = ImageView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(64), dp(92))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(Color.rgb(37, 42, 58))
            }
            addView(poster)
            val textColumn = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(4), 0)
            }
            textColumn.addView(TextView(activity).apply {
                tag = "title"
                textSize = 15f
                setTextColor(Color.WHITE)
            })
            textColumn.addView(TextView(activity).apply {
                tag = "meta"
                textSize = 12f
                setTextColor(Color.LTGRAY)
                setPadding(0, dp(5), 0, 0)
            })
            addView(textColumn, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val poster = row.getChildAt(0) as ImageView
        val column = row.getChildAt(1) as LinearLayout
        (column.getChildAt(0) as TextView).text = item.title
        (column.getChildAt(1) as TextView).text =
            listOf(item.year, item.category, item.normalizedType.uppercase())
                .filter { it.isNotBlank() }.joinToString(" · ")
        val imageUrl = item.posterUrl
        poster.tag = imageUrl
        poster.setImageBitmap(null)
        poster.setBackgroundColor(Color.rgb(37, 42, 58))
        if (imageUrl.startsWith("https://", true) || imageUrl.startsWith("http://", true)) {
            val cached = cache.get(imageUrl)
            if (cached != null) {
                poster.setImageBitmap(cached)
            } else {
                imageExecutor.execute {
                    try {
                        val connection = URL(imageUrl).openConnection() as HttpURLConnection
                        val bitmap = try {
                            connection.connectTimeout = 8000
                            connection.readTimeout = 10000
                            connection.instanceFollowRedirects = true
                            connection.inputStream.use { input ->
                                val output = ByteArrayOutputStream()
                                val buffer = ByteArray(8192)
                                var total = 0
                                var valid = true
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    total += count
                                    if (total > 3 * 1024 * 1024) {
                                        valid = false
                                        break
                                    }
                                    output.write(buffer, 0, count)
                                }
                                if (!valid) null else {
                                    val bytes = output.toByteArray()
                                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                                    val sample = if (bounds.outWidth > 256 || bounds.outHeight > 360) 2 else 1
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                                        BitmapFactory.Options().apply { inSampleSize = sample })
                                }
                            }
                        } finally {
                            connection.disconnect()
                        }
                        if (bitmap != null) {
                            cache.put(imageUrl, bitmap)
                            activity.runOnUiThread {
                                if (poster.tag == imageUrl) poster.setImageBitmap(bitmap)
                            }
                        }
                    } catch (_: Exception) { }
                }
            }
        }
        return row
    }

    fun close() {
        imageExecutor.shutdownNow()
    }

    private fun dp(value: Int) = (value * activity.resources.displayMetrics.density).toInt()
}
