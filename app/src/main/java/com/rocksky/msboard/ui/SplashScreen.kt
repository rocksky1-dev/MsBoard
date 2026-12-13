package com.rocksky.msboard.ui

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.rocksky.msboard.R
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    var finished by remember { mutableStateOf(false) }
    var firstFrameRendered by remember { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    fun finishOnce() {
        if (!finished) {
            finished = true
            onSplashFinished()
        }
    }

    LaunchedEffect(Unit) {
        delay(3200L)
        finishOnce()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaPlayerRef?.stop()
                mediaPlayerRef?.release()
            }
            mediaPlayerRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .aspectRatio(16f / 9f),
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                            runCatching {
                                val mp = MediaPlayer().apply {
                                    setDataSource(ctx, Uri.parse("android.resource://${ctx.packageName}/${R.raw.msboard_splash}"))
                                    setSurface(Surface(surfaceTexture))
                                    isLooping = false
                                    setVolume(0f, 0f)
                                    setOnInfoListener { _, what, _ ->
                                        if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                                            firstFrameRendered = true
                                        }
                                        false
                                    }
                                    setOnPreparedListener { player ->
                                        runCatching {
                                            player.start()
                                            postDelayed({ firstFrameRendered = true }, 45L)
                                        }.onFailure { finishOnce() }
                                    }
                                    setOnCompletionListener { finishOnce() }
                                    setOnErrorListener { _, _, _ ->
                                        finishOnce()
                                        true
                                    }
                                    prepareAsync()
                                }
                                mediaPlayerRef = mp
                            }.onFailure {
                                finishOnce()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            runCatching {
                                mediaPlayerRef?.stop()
                                mediaPlayerRef?.release()
                            }
                            mediaPlayerRef = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {
                            if (!firstFrameRendered) {
                                firstFrameRendered = true
                            }
                        }
                    }
                }
            }
        )

        if (!firstFrameRendered) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            )
        }
    }
}
