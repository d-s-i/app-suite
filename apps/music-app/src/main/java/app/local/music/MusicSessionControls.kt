package app.local.music

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import androidx.media3.common.Player

/** Bridges the local player to Android's notification, lock screen and media buttons. */
internal class MusicSessionControls(private val context: Context, private val command: (String) -> Unit) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val session = MediaSession(context, "Flow")
    private val launch = PendingIntent.getActivity(context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)

    init {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Lecture musicale", NotificationManager.IMPORTANCE_LOW))
        session.setSessionActivity(launch)
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = command(PLAY)
            override fun onPause() = command(PAUSE)
            override fun onSkipToPrevious() = command(PREVIOUS)
            override fun onSkipToNext() = command(NEXT)
            override fun onStop() = command(PAUSE)
        })
    }

    // Notifications tied to an active media session are exempt from POST_NOTIFICATIONS.
    @SuppressLint("NotificationPermission")
    fun update(track: Track, player: Player, active: Boolean, loading: Boolean) {
        if (!session.isActive) session.isActive = true
        session.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, player.duration.coerceAtLeast(0)).build())
        val state = when {
            loading || active && player.playbackState == Player.STATE_BUFFERING -> PlaybackState.STATE_BUFFERING
            player.isPlaying -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        session.setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT)
            .setState(state, player.currentPosition, if (player.isPlaying) 1f else 0f).build())
        manager.notify(NOTIFICATION, notification(track, active))
    }

    fun notification(track: Track, playing: Boolean): Notification = Notification.Builder(context, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(track.title).setContentText(track.artist)
        .setContentIntent(launch).setOnlyAlertOnce(true).setOngoing(playing).setVisibility(Notification.VISIBILITY_PUBLIC)
        .addAction(action(android.R.drawable.ic_media_previous, "Précédent", PREVIOUS))
        .addAction(if (playing) action(android.R.drawable.ic_media_pause, "Pause", PAUSE)
            else action(android.R.drawable.ic_media_play, "Lecture", PLAY))
        .addAction(action(android.R.drawable.ic_media_next, "Suivant", NEXT))
        .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
        .build()

    private fun action(icon: Int, label: String, command: String) = Notification.Action.Builder(
        android.graphics.drawable.Icon.createWithResource(context, icon), label, PendingIntent.getService(context, 0,
            Intent(context, MusicPlaybackService::class.java).setAction(command), PendingIntent.FLAG_IMMUTABLE)).build()

    fun release() {
        session.release()
        manager.cancel(NOTIFICATION)
    }

    companion object {
        const val NOTIFICATION = 1001
        private const val CHANNEL = "music-playback"
        const val PLAY = "app.local.music.PLAY"
        const val PAUSE = "app.local.music.PAUSE"
        const val PREVIOUS = "app.local.music.PREVIOUS"
        const val NEXT = "app.local.music.NEXT"
    }
}
