package com.musicnova.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.sin

class MusicWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = MusicWallpaperEngine()

    private inner class MusicWallpaperEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var stateJob: Job? = null
        private var artworkJob: Job? = null
        private var currentState = WallpaperTrackState()
        private var artwork: Bitmap? = null
        private var fallbackBlur: Bitmap? = null
        private var artworkUrl: String? = null
        private var blurEffect: RenderEffect? = null
        private var artworkRenderNode: RenderNode? = null
        private var visible = false
        private var surfaceWidth = 1
        private var surfaceHeight = 1
        private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val artworkPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val lyricPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 42f
            setShadowLayer(10f, 0f, 3f, android.graphics.Color.BLACK)
        }
        private val frame = object : Runnable {
            override fun run() {
                if (!visible) return
                drawFrame()
                handler.postDelayed(this, FRAME_INTERVAL_MS)
            }
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            if (isVisible) {
                startStateCollection()
                handler.removeCallbacks(frame)
                handler.post(frame)
            } else {
                handler.removeCallbacks(frame)
                stateJob?.cancel()
                stateJob = null
                if (artwork == null) {
                    artworkJob?.cancel()
                    artworkJob = null
                    artworkUrl = null
                }
            }
        }

        private fun startStateCollection() {
            if (stateJob?.isActive == true) return
            stateJob = scope.launch {
                WallpaperPlaybackState.state.collect { state ->
                    currentState = state
                    if (state.artworkUrl != artworkUrl) loadArtwork(state.artworkUrl)
                }
            }
        }

        private fun loadArtwork(url: String?) {
            artworkJob?.cancel()
            artworkUrl = url
            if (url.isNullOrBlank()) {
                artwork?.takeIf { !it.isRecycled }?.recycle()
                fallbackBlur?.takeIf { it !== artwork && !it.isRecycled }?.recycle()
                artwork = null
                fallbackBlur = null
                return
            }
            artworkJob = scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    var connection: HttpURLConnection? = null
                    try {
                        val parsed = Uri.parse(url)
                        if (parsed.scheme == "content" || parsed.scheme == "file") {
                            contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it) }
                        } else {
                            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 8000
                                readTimeout = 10000
                                instanceFollowRedirects = true
                            }
                            connection.inputStream.use { BitmapFactory.decodeStream(it) }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    } finally {
                        connection?.disconnect()
                    }
                }
                artwork?.takeIf { !it.isRecycled }?.recycle()
                fallbackBlur?.takeIf { it !== artwork && !it.isRecycled }?.recycle()
                artwork = bitmap
                updateFallbackBlur()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = max(1, width)
            surfaceHeight = max(1, height)
            updateFallbackBlur()
            if (visible) drawFrame()
        }

        private fun updateFallbackBlur() {
            fallbackBlur?.takeIf { it !== artwork && !it.isRecycled }?.recycle()
            fallbackBlur = null
            val source = artwork ?: return
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                fallbackBlur = Bitmap.createScaledBitmap(
                    source, max(1, surfaceWidth / 28), max(1, surfaceHeight / 28), true
                )
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) render(canvas)
            } catch (_: Exception) {
                // The surface can disappear between visibility and frame callbacks.
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) { }
                }
            }
        }

        private fun render(canvas: Canvas) {
            val width = canvas.width.toFloat()
            val height = canvas.height.toFloat()
            val colors = intArrayOf(
                currentState.dominantColor,
                currentState.mutedColor,
                currentState.vibrantColor,
                currentState.dominantColor
            )
            backgroundPaint.shader = LinearGradient(0f, 0f, width, height, colors, null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, width, height, backgroundPaint)
            backgroundPaint.shader = null

            artwork?.let { bitmap ->
                val destination = RectF(0f, 0f, width, height)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val effect = blurEffect ?: RenderEffect.createBlurEffect(42f, 42f, Shader.TileMode.CLAMP).also { blurEffect = it }
                    val node = artworkRenderNode ?: RenderNode("musicnova-wallpaper-art").also { artworkRenderNode = it }
                    node.setPosition(0, 0, canvas.width, canvas.height)
                    val recordingCanvas = node.beginRecording(canvas.width, canvas.height)
                    recordingCanvas.drawBitmap(bitmap, null, destination, artworkPaint)
                    node.endRecording()
                    node.setRenderEffect(effect)
                    canvas.drawRenderNode(node)
                } else {
                    // Low-resolution resampling gives API 26-30 a cheap blur approximation.
                    artworkPaint.alpha = 190
                    canvas.drawBitmap(fallbackBlur ?: bitmap, null, destination, artworkPaint)
                    artworkPaint.alpha = 255
                }
                overlayPaint.color = 0x99000000.toInt()
                canvas.drawRect(0f, 0f, width, height, overlayPaint)
            }

            val lyric = currentState.currentLyric?.takeIf { it.isNotBlank() }
            if (lyric != null) {
                val floatOffset = sin(System.currentTimeMillis() / 850.0).toFloat() * 8f
                canvas.drawText(ellipsize(lyric, lyricPaint, width * .84f), width / 2f, height * .76f + floatOffset, lyricPaint)
            } else if (currentState.title != null) {
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textSize = 30f
                    textAlign = Paint.Align.CENTER
                    alpha = 220
                }
                canvas.drawText(ellipsize(currentState.title.orEmpty(), titlePaint, width * .84f), width / 2f, height * .76f, titlePaint)
            }
        }

        private fun ellipsize(value: String, paint: Paint, maxWidth: Float): String {
            if (paint.measureText(value) <= maxWidth) return value
            var result = value
            while (result.isNotEmpty() && paint.measureText("$result…") > maxWidth) result = result.dropLast(1)
            return "$result…"
        }

        override fun onDestroy() {
            visible = false
            handler.removeCallbacks(frame)
            stateJob?.cancel()
            artworkJob?.cancel()
            scope.cancel()
            artwork?.takeIf { !it.isRecycled }?.recycle()
            fallbackBlur?.takeIf { !it.isRecycled }?.recycle()
            artwork = null
            fallbackBlur = null
            super.onDestroy()
        }
    }

    companion object {
        private const val FRAME_INTERVAL_MS = 33L // maximum 30 frames per second
    }
}
