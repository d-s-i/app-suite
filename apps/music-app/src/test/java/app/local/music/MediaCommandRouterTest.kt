package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaCommandRouterTest {
    @Test fun bookActionsAreIgnoredAfterReturningToMusic() {
        val calls = mutableListOf<MediaCommand>()
        val transport = MediaCommandTarget({}, {}, {}, {})
        val router = MediaCommandRouter(transport, transport, calls::add)
        val commands = listOf(MediaCommand.BOOK_BACK, MediaCommand.BOOK_FORWARD, MediaCommand.BOOK_SPEED)
        commands.forEach { command ->
            val parsed = checkNotNull(MediaCommand.fromAction(command.action))
            router.dispatch(parsed, bookActive = false)
            router.dispatch(parsed, bookActive = true)
        }
        assertEquals(commands, calls)
    }

    @Test fun speedCyclesThroughAllEightRates() {
        assertEquals(listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f, .25f),
            AUDIOBOOK_SPEEDS.map(::nextAudiobookSpeed))
    }

    @Test fun eachWireActionDispatchesOnlyToTheCurrentSource() {
        val calls = mutableListOf<String>()
        fun target(source: String) = MediaCommandTarget(
            { calls += "$source:play" }, { calls += "$source:pause" },
            { calls += "$source:previous" }, { calls += "$source:next" },
        )
        val router = MediaCommandRouter(target("music"), target("book"))
        for (command in listOf("PLAY", "PAUSE", "PREVIOUS", "NEXT")) {
            val parsed = checkNotNull(MediaCommand.fromAction("app.local.music.$command"))
            router.dispatch(parsed, bookActive = false)
            router.dispatch(parsed, bookActive = true)
        }
        assertEquals(listOf("music:play", "book:play", "music:pause", "book:pause",
            "music:previous", "book:previous", "music:next", "book:next"), calls)
        assertNull(MediaCommand.fromAction("app.local.music.UNKNOWN"))
    }
}
