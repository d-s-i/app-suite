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
            override fun onCustomAction(action: String, extras: android.os.Bundle?) {
                MediaCommand.fromAction(action)?.takeIf { it.bookOnly }?.let(command)
            }
        })
    }

    // Notifications tied to an active media session are exempt from POST_NOTIFICATIONS.
    @SuppressLint("NotificationPermission")
    fun update(title: String, artist: String?, durationMs: Long, player: Player, active: Boolean, loading: Boolean,
        speed: Float = 1f, previousLabel: String = "Précédent", nextLabel: String = "Suivant",
        positionMs: Long = player.currentPosition, book: Boolean = false) {
        if (!session.isActive) session.isActive = true
        session.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs.coerceAtLeast(0)).build())
        val bookActions = if (book) bookActions(speed) else emptyList()
        session.setPlaybackState(playbackState(player, active, loading, positionMs, speed, bookActions))
        manager.notify(NOTIFICATION, buildNotification(title, artist, active, previousLabel, nextLabel, bookActions))
    }

    private fun playbackState(player: Player, active: Boolean, loading: Boolean, positionMs: Long, speed: Float,
        bookActions: List<CardAction>): PlaybackState {
        val transport = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE
        val skip = PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT
        return PlaybackState.Builder().setActions(if (bookActions.isEmpty()) transport or skip else transport)
            .setState(sessionState(player, active, loading), positionMs.coerceAtLeast(0), if (player.isPlaying) speed else 0f)
            .apply { bookActions.forEach { addCustomAction(it.command.action, it.label, it.icon) } }.build()
    }

    private fun sessionState(player: Player, active: Boolean, loading: Boolean): Int = when {
        loading || active && player.playbackState == Player.STATE_BUFFERING -> PlaybackState.STATE_BUFFERING
        player.isPlaying -> PlaybackState.STATE_PLAYING
        else -> PlaybackState.STATE_PAUSED
    }

    fun notification(title: String, artist: String?, playing: Boolean,
        previousLabel: String = "Précédent", nextLabel: String = "Suivant"): Notification =
        buildNotification(title, artist, playing, previousLabel, nextLabel, emptyList())

    private fun buildNotification(title: String, artist: String?, playing: Boolean, previousLabel: String,
        nextLabel: String, bookActions: List<CardAction>): Notification = Notification.Builder(context, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title).setContentText(artist)
        .setContentIntent(launch).setOnlyAlertOnce(true).setOngoing(playing).setVisibility(Notification.VISIBILITY_PUBLIC)
        .apply {
            val sides = bookActions.ifEmpty { listOf(
                CardAction(MediaCommand.PREVIOUS, previousLabel, android.R.drawable.ic_media_previous),
                CardAction(MediaCommand.NEXT, nextLabel, android.R.drawable.ic_media_next),
            ) }
            addAction(sides[0].notificationAction())
            addAction(if (playing) action(android.R.drawable.ic_media_pause, "Pause", MediaCommand.PAUSE)
                else action(android.R.drawable.ic_media_play, "Lecture", MediaCommand.PLAY))
            sides.drop(1).forEach { addAction(it.notificationAction()) }
        }
        .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
        .build()

    private data class CardAction(val command: MediaCommand, val label: String, val icon: Int)

    private fun CardAction.notificationAction() = action(icon, label, command)

    private fun bookActions(speed: Float) = listOf(
        CardAction(MediaCommand.BOOK_BACK, "Reculer de 15 secondes", R.drawable.ic_flow_book_back),
        CardAction(MediaCommand.BOOK_FORWARD, "Avancer de 15 secondes", R.drawable.ic_flow_book_forward),
        CardAction(MediaCommand.BOOK_SPEED, "Vitesse : ${formatBookSpeed(speed)}",
            speedIcons[AUDIOBOOK_SPEEDS.indexOf(speed).takeIf { it >= 0 } ?: 3]),
    )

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
        private val speedIcons = listOf(R.drawable.ic_flow_speed_025, R.drawable.ic_flow_speed_05,
            R.drawable.ic_flow_speed_075, R.drawable.ic_flow_speed_1, R.drawable.ic_flow_speed_125,
            R.drawable.ic_flow_speed_15, R.drawable.ic_flow_speed_175, R.drawable.ic_flow_speed_2)
    }
}
