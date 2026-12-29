package com.archak.tessera.core.sensors

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import androidx.palette.graphics.Palette
import com.archak.tessera.core.model.MediaState

class MediaBridgeService : NotificationListenerService() {

  private var sessionManager: MediaSessionManager? = null
  private val activeCallbacks = mutableListOf<Pair<MediaController, MediaController.Callback>>()
  private val mainHandler = Handler(Looper.getMainLooper())

  private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
    attachControllerCallbacks(controllers.orEmpty())
    notifyWidgetsMediaChanged()
  }

  override fun onListenerConnected() {
    super.onListenerConnected()
    val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
    sessionManager = msm
    val component = ComponentName(this, MediaBridgeService::class.java)
    runCatching {
      msm.addOnActiveSessionsChangedListener(sessionsChangedListener, component, mainHandler)
      attachControllerCallbacks(msm.getActiveSessions(component))
      notifyWidgetsMediaChanged()
    }
  }

  override fun onListenerDisconnected() {
    clearControllerCallbacks()
    runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
    super.onListenerDisconnected()
  }

  override fun onDestroy() {
    clearControllerCallbacks()
    runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
    super.onDestroy()
  }

  private fun attachControllerCallbacks(controllers: List<MediaController>) {
    clearControllerCallbacks()
    for (controller in controllers.take(4)) {
      val cb = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
          notifyWidgetsMediaChanged()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
          notifyWidgetsMediaChanged()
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

  private fun notifyWidgetsMediaChanged() {
    val intent = Intent(ACTION_MEDIA_STATE_CHANGED).apply {
      setPackage(packageName)
    }
    sendBroadcast(intent)
  }

  companion object {
    const val ACTION_MEDIA_STATE_CHANGED = "com.archak.tessera.ACTION_MEDIA_STATE_CHANGED"

    fun hasNotificationListenerAccess(context: Context): Boolean {
      val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
      return enabled.contains(context.packageName)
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
      val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() } ?: "Tap to open music"
      val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
      val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
      val artwork = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
      val accent = artwork?.let { bmp ->
        runCatching { Palette.from(bmp).generate().getVibrantColor(0) }.getOrDefault(0).takeIf { it != 0 }
      }
      val state = active.playbackState
      return MediaState(
        title = title,
        artist = artist,
        album = album,
        packageName = active.packageName,
        isPlaying = state?.state == PlaybackState.STATE_PLAYING,
        positionMs = state?.position ?: 0L,
        durationMs = duration,
        accentColorArgb = accent,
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
