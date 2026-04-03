package com.example.proyecto_final.ui.files

import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.proyecto_final.databinding.ActivityFileViewerBinding

class FileViewerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFileViewerBinding
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFileViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val fileType = intent.getStringExtra("FILE_TYPE")?.uppercase() ?: ""
        val fileUrl = intent.getStringExtra("FILE_URL") ?: ""

        if (fileUrl.isEmpty()) {
            Toast.makeText(this, "Error: URL no válida", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.btnClose.setOnClickListener { finish() }

        when {
            fileType.contains("IMAGE") -> showImage(fileUrl)
            fileType.contains("VIDEO") -> showVideo(fileUrl)
            fileType.contains("PDF") -> showPdfPlaceholder()
            else -> {
                Toast.makeText(this, "Tipo de archivo no soportado", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun showImage(url: String) {
        binding.ivImageViewer.visibility = View.VISIBLE
        binding.progressBar.visibility = View.VISIBLE
        
        Glide.with(this)
            .load(url)
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(e: GlideException?, model: Any?, target: Target<Drawable>, isFirstResource: Boolean): Boolean {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this@FileViewerActivity, "Error al cargar imagen", Toast.LENGTH_SHORT).show()
                    return false
                }

                override fun onResourceReady(resource: Drawable, model: Any, target: Target<Drawable>?, dataSource: DataSource, isFirstResource: Boolean): Boolean {
                    binding.progressBar.visibility = View.GONE
                    return false
                }
            })
            .into(binding.ivImageViewer)
    }

    private fun showVideo(url: String) {
        binding.playerView.visibility = View.VISIBLE
        binding.progressBar.visibility = View.VISIBLE
        setupPlayer(url)
    }

    private fun showPdfPlaceholder() {
        binding.pdfContainer.visibility = View.VISIBLE
    }

    private fun setupPlayer(url: String) {
        player = ExoPlayer.Builder(this).build().apply {
            val mediaItem = MediaItem.fromUri(url)
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
            
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    when (state) {
                        Player.STATE_BUFFERING -> binding.progressBar.visibility = View.VISIBLE
                        Player.STATE_READY -> binding.progressBar.visibility = View.GONE
                        Player.STATE_ENDED -> { /* Video terminado */ }
                        Player.STATE_IDLE -> { /* Jugador inactivo */ }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this@FileViewerActivity, "Error al reproducir video", Toast.LENGTH_SHORT).show()
                }
            })
        }
        binding.playerView.player = player
    }

    override fun onPause() {
        super.onPause()
        player?.pause()
    }

    override fun onStop() {
        super.onStop()
        releasePlayer()
    }

    override fun onDestroy() {
        super.onDestroy()
        releasePlayer()
    }

    private fun releasePlayer() {
        player?.release()
        player = null
    }
}
