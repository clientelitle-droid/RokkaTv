package tv.rokka.player

import android.app.Activity
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class CatalogPlayerActivity : Activity() {
    private var player: ExoPlayer? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = intent.getStringExtra("title").orEmpty()
        val url = intent.getStringExtra("url").orEmpty()
        val root = FrameLayout(this)
        val view = PlayerView(this).apply { useController = true }
        root.addView(view, FrameLayout.LayoutParams(-1, -1))
        val label = TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(12, 8, 12, 8)
            setBackgroundColor(0x99000000.toInt())
        }
        root.addView(label, FrameLayout.LayoutParams(-1, -2, android.view.Gravity.TOP))
        setContentView(root)
        if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
            player = ExoPlayer.Builder(this).build().also {
                view.player = it
                it.setMediaItem(MediaItem.fromUri(url))
                it.prepare()
                it.playWhenReady = true
                it.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        label.text = "Error de reproducción: ${error.errorCodeName}"
                    }
                })
            }
        } else {
            label.text = "Dirección de reproducción no válida."
        }
    }
    override fun onStop() {
        super.onStop()
        player?.pause()
    }
    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
