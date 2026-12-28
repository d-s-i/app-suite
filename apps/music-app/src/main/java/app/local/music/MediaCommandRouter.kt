package app.local.music

/** Wire actions shared by the notification and media-session callbacks. */
internal enum class MediaCommand(val action: String) {
    PLAY("app.local.music.PLAY"), PAUSE("app.local.music.PAUSE"),
    PREVIOUS("app.local.music.PREVIOUS"), NEXT("app.local.music.NEXT");

    companion object {
        private val byAction = entries.associateBy(MediaCommand::action)
        fun fromAction(action: String): MediaCommand? = byAction[action]
    }
}

/** Both sources interpret media commands through the same four transport operations. */
internal class MediaCommandTarget(val play: () -> Unit, val pause: () -> Unit,
    val previous: () -> Unit, val next: () -> Unit) {
    fun dispatch(command: MediaCommand) = when (command) {
        MediaCommand.PLAY -> play()
        MediaCommand.PAUSE -> pause()
        MediaCommand.PREVIOUS -> previous()
        MediaCommand.NEXT -> next()
    }
}

internal class MediaCommandRouter(private val music: MediaCommandTarget, private val book: MediaCommandTarget) {
    fun dispatch(command: MediaCommand, bookActive: Boolean) {
        val target = if (bookActive) book else music
        target.dispatch(command)
    }
}
