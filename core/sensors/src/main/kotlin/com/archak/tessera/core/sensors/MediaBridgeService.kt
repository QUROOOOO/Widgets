package com.archak.tessera.core.sensors

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.palette.graphics.Palette
import com.archak.tessera.core.model.MediaState
import java.io.File
import java.io.FileOutputStream

class MediaBridgeService : NotificationListenerService() {

  private var sessionManager: MediaSessionManager? = null
  private val activeCallbacks = mutableListOf<Pair<MediaController, MediaController.Callback>>()
  private val mainHandler = Handler(Looper.getMainLooper())
  private var waveTickRunning = false

  private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
    attachControllerCallbacks(controllers.orEmpty())
    notifyWidgetsMediaChanged(isPlaying = hasPlayingSession(controllers.orEmpty()))
  }

  private val waveTickRunnable = object : Runnable {
    override fun run() {
      val state = readActiveMediaState(this@MediaBridgeService)
      if (state.isPlaying) {
        notifyWidgetsMediaChanged(isPlaying = true)
        mainHandler.postDelayed(this, 1800L)
      } else {
        waveTickRunning = false
      }
    }
  }

  override fun onListenerConnected() {
    super.onListenerConnected()
    val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
    sessionManager = msm
    val component = ComponentName(this, MediaBridgeService::class.java)
    runCatching {
      msm.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
      val active = msm.getActiveSessions(component)
      attachControllerCallbacks(active)
      notifyWidgetsMediaChanged(isPlaying = hasPlayingSession(active))
    }
  }

  override fun onListenerDisconnected() {
    stopWaveTicker()
    clearControllerCallbacks()
    runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
    super.onListenerDisconnected()
  }

  override fun onDestroy() {
    stopWaveTicker()
    clearControllerCallbacks()
    runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
    super.onDestroy()
  }

  private fun hasPlayingSession(controllers: List<MediaController>): Boolean =
    controllers.any { it.playbackState?.state == PlaybackState.STATE_PLAYING }

  private fun attachControllerCallbacks(controllers: List<MediaController>) {
    clearControllerCallbacks()
    for (controller in controllers.take(4)) {
      val cb = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
          notifyWidgetsMediaChanged(isPlaying = state?.state == PlaybackState.STATE_PLAYING)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
          notifyWidgetsMediaChanged(isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING)
        }
      }
      runCatching {
        controller.registerCallback(cb, mainHandler)
        activeCallbacks += controller to cb
      }
    }
  }

  private fun clearControllerCallbacks() {
    for ((controller, cb) in activeCallbacks) {
      runCatching { controller.unregisterCallback(cb) }
    }
    activeCallbacks.clear()
  }

  private fun startWaveTickerIfNeeded() {
    if (waveTickRunning) return
    waveTickRunning = true
    mainHandler.postDelayed(waveTickRunnable, 1800L)
  }

  private fun stopWaveTicker() {
    waveTickRunning = false
    mainHandler.removeCallbacks(waveTickRunnable)
  }

  private fun notifyWidgetsMediaChanged(isPlaying: Boolean) {
    if (isPlaying) startWaveTickerIfNeeded() else stopWaveTicker()
    val intent = Intent(ACTION_MEDIA_STATE_CHANGED).apply {
      setPackage(packageName)
    }
    sendBroadcast(intent)
    // Also send explicit component broadcast so widgets refresh even when UI process is asleep
    runCatching {
      val explicit = Intent(ACTION_MEDIA_STATE_CHANGED).apply {
        component = ComponentName(packageName, "com.archak.tessera.feature.widgets.WidgetActionReceiver")
      }
      sendBroadcast(explicit)
    }
  }

  companion object {
    const val ACTION_MEDIA_STATE_CHANGED = "com.archak.tessera.ACTION_MEDIA_STATE_CHANGED"
    private const val ART_CACHE_FILE = "current_album_art.jpg"
    @Volatile private var lastArtSignature: String = ""

    fun hasNotificationListenerAccess(context: Context): Boolean {
      val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
      return enabled.contains(context.packageName)
    }

    fun loadCachedAlbumArt(context: Context): Bitmap? {
      val f = File(context.cacheDir, ART_CACHE_FILE)
      if (!f.exists() || f.length() == 0L) return null
      return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    private fun saveAlbumArtIfChanged(context: Context, bmp: Bitmap, signature: String): String? {
      val f = File(context.cacheDir, ART_CACHE_FILE)
      if (signature == lastArtSignature && f.exists() && f.length() > 0L) {
        return f.absolutePath
      }
      return runCatching {
        val maxDim = 512
        val scale = (maxDim.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1)).coerceAtMost(1f)
        val target = if (scale < 1f) {
          Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
        } else bmp
        FileOutputStream(f).use { out ->
          target.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        lastArtSignature = signature
        f.absolutePath
      }.getOrNull()
    }

    fun readActiveMediaState(context: Context): MediaState {
      val hasPerm = hasNotificationListenerAccess(context)
      if (!hasPerm) return MediaState(hasPermission = false)

      val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        ?: return MediaState(hasPermission = true)
      val component = ComponentName(context, MediaBridgeService::class.java)
      val controllers: List<MediaController> = runCatching { msm.getActiveSessions(component) }.getOrDefault(emptyList())
      val active = controllers.firstOrNull {
        it.playbackState?.state == PlaybackState.STATE_PLAYING
      } ?: controllers.firstOrNull() ?: return MediaState(hasPermission = true)

      val meta = active.metadata
      val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: "Nothing Playing"
      val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
        ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
        ?: "Tap to open music"
      val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
      val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
      val artwork = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
      val artPath = artwork?.let { bmp ->
        saveAlbumArtIfChanged(context, bmp, "${active.packageName}|$title|$artist|${bmp.width}x${bmp.height}")
      } ?: File(context.cacheDir, ART_CACHE_FILE).takeIf { it.exists() && title != "Nothing Playing" }?.absolutePath
      val accent = artwork?.let { bmp ->
        runCatching { Palette.from(bmp).generate().getVibrantColor(0) }.getOrDefault(0).takeIf { it != 0 }
      }
      val state = active.playbackState
      val isPlaying = state?.state == PlaybackState.STATE_PLAYING
      val livePos = if (state != null && isPlaying) {
        val elapsed = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
        val computed = state.position + (elapsed * state.playbackSpeed).toLong()
        if (duration > 0L) computed.coerceIn(0L, duration) else computed.coerceAtLeast(0L)
      } else {
        state?.position ?: 0L
      }
      return MediaState(
        title = title,
        artist = artist,
        album = album,
        packageName = active.packageName,
        isPlaying = isPlaying,
        positionMs = livePos,
        durationMs = duration,
        accentColorArgb = accent,
        artworkPath = artPath,
        hasPermission = true,
      )
    }

    fun dispatchTransportCommand(context: Context, keyCode: Int) {
      if (hasNotificationListenerAccess(context)) {
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(context, MediaBridgeService::class.java)
        val controllers = runCatching { msm?.getActiveSessions(component).orEmpty() }.getOrDefault(emptyList())
        val controller = controllers.firstOrNull {
          it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()
        if (controller != null) {
          when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
              if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
              } else {
                controller.transportControls.play()
              }
              return
            }
            KeyEvent.KEYCODE_MEDIA_NEXT -> {
              controller.transportControls.skipToNext()
              return
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
              controller.transportControls.skipToPrevious()
              return
            }
          }
        }
      }
      val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
      am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
      am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
  }
}
