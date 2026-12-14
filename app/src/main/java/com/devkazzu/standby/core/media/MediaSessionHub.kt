package com.devkazzu.standby.core.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

 data class MusicSnapshot(
    val accessGranted: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: Uri? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val packageName: String = "",
) {
    val hasTrack: Boolean get() = title.isNotBlank() || artist.isNotBlank()
}

object MediaSessionHub {
    private val mutableSnapshot = MutableStateFlow(MusicSnapshot())
    val snapshot: StateFlow<MusicSnapshot> = mutableSnapshot.asStateFlow()

    @Volatile private var controller: MediaController? = null
    @Volatile private var controllerCallback: MediaController.Callback? = null

    @Synchronized
    fun refresh(context: Context) {
        try {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val sessions = manager.getActiveSessions(
                ComponentName(context, MediaSessionMonitorService::class.java)
            )
            val selected = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: sessions.firstOrNull()
            attach(selected)
            publish(selected, accessGranted = true)
        } catch (_: SecurityException) {
            attach(null)
            mutableSnapshot.value = MusicSnapshot(accessGranted = false)
        } catch (_: IllegalStateException) {
            attach(null)
            mutableSnapshot.value = MusicSnapshot(accessGranted = false)
        }
    }

    @Synchronized
    private fun attach(next: MediaController?) {
        if (controller?.sessionToken == next?.sessionToken) return
        controllerCallback?.let { old ->
            try { controller?.unregisterCallback(old) } catch (_: Exception) { }
        }
        controller = next
        controllerCallback = if (next == null) null else object : MediaController.Callback() {
            override fun onMetadataChanged(metadata: MediaMetadata?) {
                publish(controller, accessGranted = true)
            }

            override fun onPlaybackStateChanged(state: PlaybackState?) {
                publish(controller, accessGranted = true)
            }

            override fun onSessionDestroyed() {
                attach(null)
                mutableSnapshot.value = MusicSnapshot(accessGranted = true)
            }
        }
        controllerCallback?.let { callback ->
            try { next?.registerCallback(callback) } catch (_: Exception) { }
        }
    }

    private fun publish(target: MediaController?, accessGranted: Boolean) {
        val metadata = target?.metadata
        val playback = target?.playbackState
        val artwork = metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
        mutableSnapshot.value = MusicSnapshot(
            accessGranted = accessGranted,
            title = metadata?.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString().orEmpty(),
            artist = metadata?.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString()
                ?: metadata?.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.toString().orEmpty(),
            album = metadata?.getText(MediaMetadata.METADATA_KEY_ALBUM)?.toString().orEmpty(),
            artworkUri = artwork?.let(Uri::parse),
            playing = playback?.state == PlaybackState.STATE_PLAYING,
            positionMs = playback?.position?.coerceAtLeast(0L) ?: 0L,
            durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L,
            packageName = target?.packageName.orEmpty(),
        )
    }

    fun playPause() {
        val active = controller ?: return
        if (active.playbackState?.state == PlaybackState.STATE_PLAYING) {
            active.transportControls.pause()
        } else {
            active.transportControls.play()
        }
    }

    fun skipNext() { controller?.transportControls?.skipToNext() }
    fun skipPrevious() { controller?.transportControls?.skipToPrevious() }
    fun seekTo(positionMs: Long) { controller?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }

    fun clear() {
        attach(null)
        mutableSnapshot.value = MusicSnapshot()
    }
}

class MediaSessionMonitorService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaSessionHub.refresh(this)
    }

    override fun onListenerDisconnected() {
        MediaSessionHub.clear()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        MediaSessionHub.refresh(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        MediaSessionHub.refresh(this)
    }
}
