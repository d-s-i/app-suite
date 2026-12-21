package app.local.audiobook

import org.junit.Assert.*
import org.junit.Test

class BookRulesTest {
    private val tracks = listOf(AudioTrack("01.mp3", "file:01", 65_000L), AudioTrack("02.m4a", "file:02", 65_000L))
    private val folder = AudioBook("folder", "Récit", "Auteur inconnu", null, 130_000L, tracks, true)

    @Test fun playerShowsLiveProgressOnlyForTheActiveBookAndPreviewTakesPriority() {
        val saved = folder.copy(position = 12_000)
        val active = playerProgress(saved, saved.id, true, 42_000)
        assertEquals(PlayerProgress(true, true, 42_000), active)
        assertEquals(42_000L, active.displayedPosition(null))
        assertEquals(0L, active.displayedPosition(0))
        assertEquals(PlayerProgress(false, false, 12_000), playerProgress(saved, "other", true, 42_000))
        assertEquals(PlayerProgress(true, false, 42_000), playerProgress(saved, saved.id, false, 42_000))
    }

    @Test fun timelineAndSavedProgressUseTheSameBoundedFraction() {
        assertEquals(0f, progressFraction(10, 0), 0f)
        assertEquals(0f, progressFraction(-10, 100), 0f)
        assertEquals(.5f, progressFraction(65_000, folder.duration), 0f)
        assertEquals(1f, progressFraction(100, 50), 0f)
        assertNull(savedProgressFraction(folder))
        assertNull(savedProgressFraction(folder.copy(position = 10, duration = 0)))
        assertEquals(.5f, savedProgressFraction(folder.copy(position = 65_000, missing = true))!!, 0f)
        assertTrue(timelineCanSeek(folder))
        assertFalse(timelineCanSeek(folder.copy(missing = true)))
        assertFalse(timelineCanSeek(folder.copy(duration = 0)))
    }

    @Test fun libraryCountUsesSingularOnlyForOneBook() {
        assertEquals("0 livres sur cet appareil", libraryCountLabel(0))
        assertEquals("1 livre sur cet appareil", libraryCountLabel(1))
        assertEquals("2 livres sur cet appareil", libraryCountLabel(2))
    }

    @Test fun seekPlanClampsBookEndpointsAndUsesTrackRelativeOffset() {
        assertEquals(BookSeek(0, 0, 0, false), planBookSeek(folder, -1))
        assertEquals(BookSeek(64_999, 0, 64_999, false), planBookSeek(folder, 64_999))
        assertEquals(BookSeek(65_000, 1, 0, false), planBookSeek(folder, 65_000))
        assertEquals(BookSeek(130_000, 1, 65_000, true), planBookSeek(folder, 130_001))
        assertEquals(BookSeek(0, 0, 0, false), planBookSeek(folder.copy(duration = 0), 10))
    }

    @Test fun oneMillisecondOfKnownDurationStillHasAnEnd() {
        val track = tracks.first().copy(duration = 1L)
        val book = folder.copy(duration = 1L, tracks = listOf(track))
        assertEquals(BookSeek(1, 0, 1, true), planBookSeek(book, 1))
        assertEquals(0L, resumePosition(1, book.duration))
    }

    @Test fun chapterPresentationKeepsFolderEmbeddedAndInactiveSourcesSeparate() {
        val embedded = listOf(EmbeddedChapter("Start", 0), EmbeddedChapter("End", 30_000))
        val trackNames = listOf("01.mp3", "02.m4a")
        assertEquals(PlayerChapters(trackNames, 1), playerChapters(folder, null, 65_000, embedded))
        assertEquals(PlayerChapters(trackNames, 0), playerChapters(folder, 0, 65_000, embedded))
        val file = folder.copy(folder = false, tracks = tracks.take(1), duration = 65_000L)
        val active = playerChapters(file, 0, 30_000, embedded)
        assertEquals(PlayerChapters(listOf("Start", "End"), 1), active)
        assertTrue(active.visibleWhen(expanded = true))
        assertFalse(active.visibleWhen(expanded = false))
        assertFalse(playerChapters(file, null, 30_000, embedded).visibleWhen(expanded = true))
        assertFalse(playerChapters(file, null, 30_000, embedded).hasNavigation)
        assertFalse(playerChapters(file, 0, 30_000, emptyList()).hasNavigation)
    }

    @Test fun playActionOnlyPausesOrResumesTheActiveBook() {
        assertEquals("open", playCommand(active = false, playing = false))
        assertEquals("open", playCommand(active = false, playing = true))
        assertEquals("resume", playCommand(active = true, playing = false))
        assertEquals("pause", playCommand(active = true, playing = true))
    }

    @Test fun onlyActiveBookAcceptsSeekWhileOpeningRequiresNoActiveBook() {
        assertTrue(acceptsPlaybackRequest("open", "first", null))
        assertFalse(acceptsPlaybackRequest("pause", null, null))
        assertTrue(acceptsPlaybackRequest("pause", null, "first"))
        assertFalse(acceptsPlaybackRequest("seek", null, null))
        assertFalse(acceptsPlaybackRequest("seek", "second", "first"))
        assertTrue(acceptsPlaybackRequest("seek", "first", "first"))
    }

    @Test fun reopeningAnEndedBookStartsAtZeroButUnknownDurationPreservesProgress() {
        assertEquals(0L, resumePosition(1000L, 1000L))
        assertEquals(999L, resumePosition(999L, 1000L))
        assertEquals(20L, resumePosition(20L, 0L))
    }

    @Test fun chapterSeekChoosesFolderOffsetsOrEmbeddedStartTimes() {
        val embedded = listOf(EmbeddedChapter("Start", 0), EmbeddedChapter("End", 30_000))
        val file = folder.copy(folder = false, tracks = tracks.take(1), duration = 65_000)
        assertEquals(65_000L, chapterSeekPosition(folder, embedded, "next", 0, 0) { error("Uses track index") })
        assertEquals(0L, chapterSeekPosition(folder, embedded, "previous", 1, 1) { error("Uses track index") })
        assertEquals(30_000L, chapterSeekPosition(file, embedded, "next", 0, 0) { 0 })
        assertEquals(0L, chapterSeekPosition(file, embedded, "previous", 1, 0) { 30_000 })
        assertEquals(30_000L, chapterSeekPosition(file, embedded, "chapter", 1, 0) { 0 })
        assertNull(chapterSeekPosition(file, emptyList(), "next", 0, 0) { error("No chapter") })
    }

    @Test fun chapterNavigationClampsPreviousNextAndDirectSelection() {
        assertEquals(0, chapterDestination("previous", 1, 0, 3))
        assertEquals(2, chapterDestination("next", 0, 1, 3))
        assertEquals(3, chapterDestination("next", 0, 3, 3))
        assertEquals(2, chapterDestination("chapter", 2, 0, 3))
        assertEquals(3, chapterDestination("chapter", 10, 0, 3))
    }

    @Test fun folderTracksAreSortedAndOnlyDirectAudio() {
        assertEquals(listOf("01.mp3", "02.m4a", "03.MP3"), folderTracks(listOf(
            TrackCandidate("03.MP3", false), TrackCandidate("04.mp3", true),
            TrackCandidate("cover.txt", false), TrackCandidate("02.m4a", false),
            TrackCandidate("01.mp3", false)
        )).map { it.name })
    }

    @Test fun fallbackMetadataAndDuration() {
        assertEquals("Voyage.m4a", displayTitle(null, "Voyage.m4a"))
        assertEquals("Atlas", displayTitle("Atlas", "Atlas.mp3"))
        assertEquals("Auteur inconnu", displayAuthor(null))
        assertEquals("02:00:00", formatDuration(7_200_000))
    }

    @Test fun chapterLabelFollowsSavedPosition() {
        val durations = listOf(88_000L, 99_000L)
        assertEquals(0, chapterAt(durations, 0))
        assertEquals(0, chapterAt(durations, 87_999))
        assertEquals(1, chapterAt(durations, 88_000))
        assertEquals(1, chapterAt(durations, 187_000))
    }

    @Test fun embeddedChaptersUseTheirOwnStartTimesInsteadOfTrackBoundaries() {
        val chapters = listOf(EmbeddedChapter("Start", 0), EmbeddedChapter("Middle", 2_400_000), EmbeddedChapter("End", 4_800_000))
        assertEquals(0, embeddedChapterAt(chapters, 0))
        assertEquals(0, embeddedChapterAt(chapters, 2_399_999))
        assertEquals(1, embeddedChapterAt(chapters, 2_400_000))
        assertEquals(2, embeddedChapterAt(chapters, 7_200_000))
        assertEquals(4_800_000L, embeddedChapterTarget(chapters, 2_400_000, 1))
        assertEquals(2_400_000L, embeddedChapterTarget(chapters, 4_800_000, -1))
        assertEquals(0L, embeddedChapterTarget(chapters, 0, -1))
        assertEquals(4_800_000L, embeddedChapterTarget(chapters, 4_800_000, 1))
    }

    @Test fun speedLabelsUseTheApprovedValuesWithoutTrailingZero() {
        assertEquals("1×", formatSpeed(1f))
        assertEquals("0.25×", formatSpeed(.25f))
        assertEquals("1.5×", formatSpeed(1.5f))
        assertEquals("2×", formatSpeed(2f))
    }

    @Test fun timelineSeekMapsVisibleEndpointsAndMiddleToBookTime() {
        assertEquals(0L, timelineSeekPosition(-20f, 100f, 120_000L, 6f))
        assertEquals(0L, timelineSeekPosition(6f, 100f, 120_000L, 6f))
        assertEquals(60_000L, timelineSeekPosition(50f, 100f, 120_000L, 6f))
        assertEquals(120_000L, timelineSeekPosition(94f, 100f, 120_000L, 6f))
        assertEquals(120_000L, timelineSeekPosition(150f, 100f, 120_000L, 6f))
        assertEquals(0L, timelineSeekPosition(50f, 0f, 120_000L, 6f))
        assertEquals(0L, timelineSeekPosition(50f, 100f, 0L, 6f))
    }

    @Test fun skipUsesTheLatestSavedBookOrFallsBackToTheSelection() {
        val selected = folder.copy(position = 20_000)
        val latest = folder.copy(position = 50_000)
        val other = folder.copy(id = "other", position = 90_000)
        assertEquals(latest.copy(position = 65_000), skippedSavedBook(listOf(other, latest), selected, 15_000))
        assertEquals(selected.copy(position = 5_000), skippedSavedBook(listOf(other), selected, -15_000))
        assertEquals("forward", skipAction(15_000))
        assertEquals("backward", skipAction(-15_000))
    }

    @Test fun repeatedSkipsBeforePlaybackAccumulateWithoutChangingTotalDuration() {
        val total = 300_000L
        var position = 0L
        repeat(3) { position = seekBy(position, 15_000L, total) }
        assertEquals(45_000L, position)
        position = seekBy(position, -15_000L, total)
        assertEquals(30_000L, position)
        assertEquals("00:05:00", formatDuration(total))
    }

    @Test fun positionsAreBoundedAndSpeedsAreExact() {
        assertEquals(0L, seekBy(5_000, -15_000, 60_000))
        assertEquals(60_000L, seekBy(59_000, 15_000, 60_000))
        assertEquals(75_000L, seekBy(60_000, 15_000, 120_000))
        assertEquals(listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f), SPEEDS)
    }
}
