package app.local.music.acceptance

import org.junit.Test

class AudiobookLibraryPlaybackTest : MusicSteps() {
    @Test fun speedSwipeChangesNarrationWithoutOpeningThePickerOrStartingPlayback() =
        verifyInlineBookSpeed()

    @Test fun libraryPlaybackStaysOnTheListAndResumesWithoutLosingTheDetailAction() =
        verifyLibraryDirectPlayback()

    @Test fun miniPlayerAndNotificationUseFilenameInsteadOfEmbeddedTitle() =
        verifyBookChapterLabelOnPlaybackSurfaces()

    @Test fun timelineSeeksAcrossChaptersAfterStartingPlaybackInTheSameReader() =
        verifyBookTimelineAfterPlaybackStarts()

    @Test fun movedChapterCanBeSelectedAfterRescanWhilePaused() =
        verifyChapterSelectionAfterRescan(playing = false)

    @Test fun newChapterCanBeSelectedAfterRescanWhilePlaying() =
        verifyChapterSelectionAfterRescan(playing = true)

    @Test fun audiobookServiceActionsNavigateWhilePausedAndResume() =
        verifyAudiobookMediaCommands()

    @Test fun audiobookMediaSessionNavigatesWhilePausedAndResumes() =
        verifyAudiobookMediaCommands(viaSession = true)
}
