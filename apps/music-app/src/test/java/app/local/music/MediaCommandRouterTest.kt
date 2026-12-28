package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaCommandRouterTest {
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
