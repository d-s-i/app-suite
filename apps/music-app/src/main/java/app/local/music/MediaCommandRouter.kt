package app.local.music

/** Wire actions shared by the notification and media-session callbacks. */
internal enum class MediaCommand(val action: String, val bookOnly: Boolean = false) {
    PLAY("app.local.music.PLAY"), PAUSE("app.local.music.PAUSE"),
    PREVIOUS("app.local.music.PREVIOUS"), NEXT("app.local.music.NEXT"),
    BOOK_BACK("app.local.music.BOOK_BACK", true), BOOK_FORWARD("app.local.music.BOOK_FORWARD", true),
    BOOK_SPEED("app.local.music.BOOK_SPEED", true);

    companion object {
        private val byAction = entries.associateBy(MediaCommand::action)
        fun fromAction(action: String): MediaCommand? = byAction[action]
    }
}

/** Both sources interpret media commands through the same four transport operations. */
internal class MediaCommandTarget(val play: () -> Unit, val pause: () -> Unit,
    val previous: () -> Unit, val next: () -> Unit) {
    private val controls = mapOf(MediaCommand.PLAY to play, MediaCommand.PAUSE to pause,
        MediaCommand.PREVIOUS to previous, MediaCommand.NEXT to next)

    fun dispatch(command: MediaCommand) { controls[command]?.invoke() }
}

internal class MediaCommandRouter(private val music: MediaCommandTarget, private val book: MediaCommandTarget,
    private val bookAction: (MediaCommand) -> Unit = {}) {
    fun dispatch(command: MediaCommand, bookActive: Boolean) {
        if (command.bookOnly) {
            if (bookActive) bookAction(command)
        } else (if (bookActive) book else music).dispatch(command)
    }
}
