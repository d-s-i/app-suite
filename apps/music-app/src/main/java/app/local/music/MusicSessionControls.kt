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
internal class MusicSessionControls(private val context: Context, private val command: (MediaCommand) -> Unit) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val session = MediaSession(context, "Flow")
    private val launch = PendingIntent.getActivity(context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)

    init {
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Lecture musicale", NotificationManager.IMPORTANCE_LOW))
        session.setSessionActivity(launch)
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = command(MediaCommand.PLAY)
            override fun onPause() = command(MediaCommand.PAUSE)
            override fun onSkipToPrevious() = command(MediaCommand.PREVIOUS)
            override fun onSkipToNext() = command(MediaCommand.NEXT)
            override fun onStop() = command(MediaCommand.PAUSE)
        })
    }

    // Notifications tied to an active media session are exempt from POST_NOTIFICATIONS.
    @SuppressLint("NotificationPermission")
    fun update(title: String, artist: String?, durationMs: Long, player: Player, active: Boolean, loading: Boolean,
        speed: Float = 1f, previousLabel: String = "Précédent", nextLabel: String = "Suivant",
        positionMs: Long = player.currentPosition) {
        if (!session.isActive) session.isActive = true
        session.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs.coerceAtLeast(0)).build())
        session.setPlaybackState(playbackState(player, active, loading, positionMs, speed))
        manager.notify(NOTIFICATION, notification(title, artist, active, previousLabel, nextLabel))
    }

    private fun playbackState(player: Player, active: Boolean, loading: Boolean, positionMs: Long, speed: Float): PlaybackState {
        val state = sessionState(player, active, loading)
        return PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT)
            .setState(state, positionMs.coerceAtLeast(0), if (player.isPlaying) speed else 0f).build()
    }

    private fun sessionState(player: Player, active: Boolean, loading: Boolean): Int = when {
        loading || active && player.playbackState == Player.STATE_BUFFERING -> PlaybackState.STATE_BUFFERING
        player.isPlaying -> PlaybackState.STATE_PLAYING
        else -> PlaybackState.STATE_PAUSED
    }

    fun notification(title: String, artist: String?, playing: Boolean,
        previousLabel: String = "Précédent", nextLabel: String = "Suivant"): Notification = Notification.Builder(context, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title).setContentText(artist)
        .setContentIntent(launch).setOnlyAlertOnce(true).setOngoing(playing).setVisibility(Notification.VISIBILITY_PUBLIC)
        .addAction(action(android.R.drawable.ic_media_previous, previousLabel, MediaCommand.PREVIOUS))
        .addAction(if (playing) action(android.R.drawable.ic_media_pause, "Pause", MediaCommand.PAUSE)
            else action(android.R.drawable.ic_media_play, "Lecture", MediaCommand.PLAY))
        .addAction(action(android.R.drawable.ic_media_next, nextLabel, MediaCommand.NEXT))
        .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
        .build()

    private fun action(icon: Int, label: String, command: MediaCommand) = Notification.Action.Builder(
        android.graphics.drawable.Icon.createWithResource(context, icon), label, PendingIntent.getService(context, 0,
            Intent(context, MusicPlaybackService::class.java).setAction(command.action), PendingIntent.FLAG_IMMUTABLE)).build()

    fun release() {
        session.release()
        manager.cancel(NOTIFICATION)
    }

    companion object {
        const val NOTIFICATION = 1001
        private const val CHANNEL = "music-playback"
    }
}
