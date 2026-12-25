package app.local.music.acceptance

import org.junit.Test

class AndroidAddedDateTest : MusicSteps() {
    @Test fun readsAndroidDateWithExistingMusicFolderGrant() = verifyAndroidAddedDate()
}
