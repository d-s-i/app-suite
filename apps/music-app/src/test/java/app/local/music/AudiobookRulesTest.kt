package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudiobookRulesTest {
    private val found = listOf(
        AudiobookDocument("folder", "root", "Atlas", directory = true),
        AudiobookDocument("01", "folder", "01 - Départ.mp3", directory = false, size = 10, modified = 100),
        AudiobookDocument("02", "folder", "02 - Traversée.m4a", directory = false, size = 12, modified = 100),
        AudiobookDocument("nested", "folder", "Annexes", directory = true),
        AudiobookDocument("99", "nested", "99 - Bonus.mp3", directory = false, size = 8, modified = 100),
        AudiobookDocument("root-audio", "root", "Racine.mp3", directory = false, size = 8, modified = 100),
        AudiobookDocument("solo", "root", "Solo", directory = true),
        AudiobookDocument("solo-track", "solo", "01 - Livre.M4A", directory = false, size = 9, modified = 100),
    )

    @Test fun onlyDirectSubfoldersAndTheirDirectMp3M4aFilesFormBooks() {
        assertEquals(listOf("Atlas", "Solo"), groupAudiobookFolders("root", found).map { it.name })
        val atlas = groupAudiobookFolders("root", found).first()
        assertEquals(listOf("01 - Départ.mp3", "02 - Traversée.m4a"), atlas.tracks.map { it.name })
        assertEquals(listOf("01 - Livre.M4A"), groupAudiobookFolders("root", found).last().tracks.map { it.name })
        assertFalse(isAudiobookTrack("00 - Note.txt", directory = false))
        assertFalse(isAudiobookTrack("Annexes", directory = true))
    }

    @Test fun incrementalRefreshReusesUnchangedMetadataAndReadsNewOrChangedFiles() {
        val old = listOf(
            BookTrackRecord("01", "01 - Départ.mp3", 10, 100, durationMs = 40_000),
            BookTrackRecord("02", "02 - Traversée.m4a", 12, 100, durationMs = 50_000),
        )
        val current = listOf(
            AudiobookDocument("00", "folder", "00 - Prologue.mp3", false, 9, 100),
            AudiobookDocument("01", "folder", "01 - Départ.mp3", false, 10, 100),
            AudiobookDocument("02", "folder", "02 - Traversée.m4a", false, 12, 200),
        )
        val scanned = mutableListOf<String>()
        val result = refreshAudiobookTracks("folder", current, old) { document ->
            scanned += document.id
            AudiobookTrackMetadata(durationMs = if (document.id == "00") 30_000 else 55_000)
        }
        assertEquals(listOf("00", "02"), scanned)
        assertEquals(listOf("00", "01", "02"), result.map { it.id })
        assertEquals(40_000, result[1].durationMs)
        assertEquals(55_000, result[2].durationMs)
    }

    @Test fun documentStampRequiresKnownSizeAndPositiveModificationTime() {
        val track = found[1]
        val variants = listOf(track.copy(size = null), track.copy(size = -1),
            track.copy(modified = null), track.copy(modified = 0), track.copy(size = 0))
        for (document in variants) {
            val cached = BookTrackRecord(document.id, document.name, document.size, document.modified, 40_000)
            val refreshed = refreshAudiobookTracks("folder", listOf(document), listOf(cached)) {
                AudiobookTrackMetadata(durationMs = 55_000)
            }
            // Zero-length files have a known size; unlike a negative sentinel, zero is cacheable.
            assertEquals(document.toString(), if (document.size == 0L) 40_000L else 55_000L,
                refreshed.single().durationMs)
        }
    }

    @Test fun missingRenamedOrResizedChaptersRefreshEvenWithUnchangedModificationTime() {
        val track = found[1]
        val cached = BookTrackRecord(track.id, track.name, track.size, track.modified, 40_000)
        val variants = listOf(track to cached.copy(missing = true),
            track.copy(name = "01 - Nouveau nom.mp3") to cached, track.copy(size = 20) to cached)
        for ((document, previous) in variants) {
            val refreshed = refreshAudiobookTracks("folder", listOf(document), listOf(previous)) {
                AudiobookTrackMetadata(durationMs = 55_000)
            }.single()
            assertEquals(document.name, refreshed.name)
            assertEquals(55_000L, refreshed.durationMs)
            assertFalse(refreshed.missing)
        }
    }

    @Test fun addingAChapterBeforeTheResumeAnchorKeepsFileAndInFilePosition() {
        val old = listOf(
            BookTrackRecord("01", "01 - Départ.mp3", 10, 100, durationMs = 40_000),
            BookTrackRecord("02", "02 - Traversée.m4a", 12, 100, durationMs = 50_000),
        )
        val progress = BookProgress(started = true, trackId = "02", trackPositionMs = 20_000)
        val refreshed = listOf(
            BookTrackRecord("00", "00 - Prologue.mp3", 9, 100, durationMs = 30_000),
            old[0], old[1],
        )
        val total = audiobookTotalPosition(refreshed, progress)
        assertEquals("02", audiobookTarget(refreshed, total).trackId)
        assertEquals(90_000, total)
        assertEquals(20_000, audiobookTarget(refreshed, total).trackPositionMs)
    }

    @Test fun statusIsDerivedFromWhetherPlaybackStartedAndReachedTheBookEnd() {
        val tracks = listOf(BookTrackRecord("01", "01.mp3", 10, 100, durationMs = 40_000))
        assertEquals(AudiobookStatus.NOT_STARTED, audiobookStatus(tracks, null))
        assertEquals(AudiobookStatus.IN_PROGRESS,
            audiobookStatus(tracks, BookProgress(started = true, trackId = "01", trackPositionMs = 0)))
        assertEquals(AudiobookStatus.IN_PROGRESS,
            audiobookStatus(tracks, BookProgress(started = true, trackId = "01", trackPositionMs = 39_999)))
        assertEquals(AudiobookStatus.FINISHED,
            audiobookStatus(tracks, BookProgress(started = true, trackId = "01", trackPositionMs = 40_000)))
    }

    @Test fun seekAndFifteenSecondSkipsUseOneTimelineAcrossAllTracks() {
        val tracks = listOf(
            BookTrackRecord("01", "01.mp3", 10, 100, durationMs = 40_000),
            BookTrackRecord("02", "02.m4a", 12, 100, durationMs = 50_000),
        )
        val afterForward = skipAudiobook(tracks, BookProgress(true, "01", 35_000), 15_000)
        assertEquals(BookPlaybackTarget("02", 10_000), afterForward)
        assertEquals(BookPlaybackTarget("01", 35_000),
            skipAudiobook(tracks, BookProgress(true, "02", 10_000), -15_000))
        assertEquals(0, audiobookTarget(tracks, -5_000).let { audiobookTotalPosition(tracks, BookProgress(true, it.trackId, it.trackPositionMs)) })
        assertEquals(90_000, audiobookTotalPosition(tracks, BookProgress(true, "02", 80_000)))
    }

    @Test fun savedPositionPastTheBeginningCountsAsInProgressBeforeFirstPlay() {
        val tracks = listOf(BookTrackRecord("01", "01.mp3", 10, 100, durationMs = 40_000),
            BookTrackRecord("02", "02.m4a", 12, 100, durationMs = 50_000))
        val draft = BookProgress(false, "02", 15_000)
        assertEquals(AudiobookStatus.NOT_STARTED, audiobookStatus(tracks, BookProgress(false, "01", 0)))
        assertEquals(AudiobookStatus.IN_PROGRESS, audiobookStatus(tracks, BookProgress(false, "01", 15_000)))
        assertEquals(AudiobookStatus.IN_PROGRESS, audiobookStatus(tracks, BookProgress(false, "02", 0)))
        assertEquals(AudiobookStatus.IN_PROGRESS, audiobookStatus(tracks, BookProgress(false, "02", 50_000)))
        assertEquals(AudiobookStatus.IN_PROGRESS, audiobookStatus(tracks, draft))
        assertEquals(55_000L, audiobookTotalPosition(tracks, draft))
        assertEquals(BookPlaybackTarget("02", 15_000), audiobookTarget(tracks, audiobookTotalPosition(tracks, draft)))
    }

    @Test fun openingResumesTheSavedChapterOrRestartsAFinishedBook() {
        val book = AudiobookBook("atlas", "Atlas", "Auteur", null, listOf(
            BookTrackRecord("01", "01.mp3", 10, 100, durationMs = 40_000),
            BookTrackRecord("02", "02.m4a", 12, 100, durationMs = 50_000),
        ))
        assertEquals(BookPlaybackTarget("01", 0), audiobookOpeningTarget(book, null))
        assertEquals(BookPlaybackTarget("02", 15_000), audiobookOpeningTarget(book, BookProgress(false, "02", 15_000)))
        assertEquals(BookPlaybackTarget("02", 12_000), audiobookOpeningTarget(book, BookProgress(true, "02", 12_000)))
        assertEquals(BookPlaybackTarget("01", 0), audiobookOpeningTarget(book, BookProgress(true, "02", 50_000)))
    }

    @Test fun lastChapterCompletionUsesMetadataDurationEvenWhenDecoderEndsEarlier() {
        val first = BookTrackRecord("01", "01.mp3", 10, 100, durationMs = 40_000)
        val last = BookTrackRecord("02", "02.mp3", 12, 100, durationMs = 5_000)
        val tracks = listOf(first, last)
        val completed = audiobookTrackPosition(last, last.id, 4_980L, ended = true)
        assertEquals(5_000L, completed)
        assertEquals(AudiobookStatus.FINISHED, audiobookStatus(tracks, BookProgress(true, last.id, completed)))
        assertEquals(4_980L, audiobookTrackPosition(last, last.id, 4_980L, ended = false))
        assertEquals(39_980L, audiobookTrackPosition(last, first.id, 39_980L, ended = true))
        assertEquals(0L, audiobookTrackPosition(null, null, -1L, ended = true))
        val unknownLength = last.copy(durationMs = 0)
        assertEquals(0L, audiobookTrackPosition(unknownLength, unknownLength.id, 0, ended = true))
    }

    @Test fun chapterNavigationTargetsAdjacentTrackStartsAndSpeedChoicesAreBounded() {
        val tracks = listOf(
            BookTrackRecord("01", "01.mp3", 10, 100, durationMs = 40_000),
            BookTrackRecord("02", "02.m4a", 12, 100, durationMs = 50_000),
            BookTrackRecord("03", "03.mp3", 11, 100, durationMs = 60_000),
        )
        assertEquals(BookPlaybackTarget("01", 0), navigateAudiobookChapter(tracks, "01", -1))
        assertEquals(BookPlaybackTarget("02", 0), navigateAudiobookChapter(tracks, "01", 1))
        assertEquals(BookPlaybackTarget("01", 0), navigateAudiobookChapter(tracks, "02", -1))
        assertEquals(BookPlaybackTarget("03", 0), navigateAudiobookChapter(tracks, "02", 1))
        assertEquals(AUDIOBOOK_SPEEDS, listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f))
        assertTrue(isAudiobookSpeed(1.5f))
        assertFalse(isAudiobookSpeed(1.4f))
    }
}
