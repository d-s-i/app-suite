package app.local.music.acceptance

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Point
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.DocumentsContract
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.OptIn
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.test.platform.app.InstrumentationRegistry
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.local.music.AudiobookCatalog
import app.local.music.AudiobookStatus
import app.local.music.AUDIOBOOK_SPEEDS
import app.local.music.LibrarySort
import app.local.music.LibrarySortPreference
import app.local.music.MainActivity
import app.local.music.MusicPlaybackService
import app.local.music.listMusicDocuments
import app.local.music.readAndroidAddedAt
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
open class MusicSteps {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation
    private val installed = mutableListOf<String>()
    private var selected = ""
    private fun titleOf(file: String) = file.substringBeforeLast('.')
    private var pausedAt = 0L
    private var queueStartPosition = 0L
    private var interrupted = false
    private var anchorName = "A.mp3"
    private var expectedTransitions = 0
    private var transitions = emptyList<String>()
    private var audiobookSpeedStartPositionMs = 0L
    private var audiobookSpeedStartClockMs = 0L

    private fun verifyFixtureDevice() {
        assertEquals("monorepo-001-test", InstrumentationRegistry.getArguments().getString("musicVerifiedAvd"))
        assertTrue(shell("getprop ro.kernel.qemu").trim() == "1" || shell("getprop ro.boot.qemu").trim() == "1")
        assertEquals("1", shell("settings get global airplane_mode_on").trim())
    }

    protected fun verifyLibraryRefreshOnResume() {
        verifyFixtureDevice()
        val file = "Refresh.mp3"
        val scenario = ui.activityRule.scenario
        try {
            fixture("Piste-MP3.mp3", "Music", file)
            openList()
            ui.waitUntil(7_000) { ui.onAllNodesWithText(titleOf(file)).fetchSemanticsNodes().isNotEmpty() }
            val activity = ui.activity
            scenario.moveToState(Lifecycle.State.CREATED)
            shell("rm -f -- /sdcard/Music/$file")
            scenario.moveToState(Lifecycle.State.RESUMED)
            assertSame(activity, ui.activity)
            ui.waitUntil(7_000) { ui.onAllNodesWithText(titleOf(file)).fetchSemanticsNodes().isEmpty() }
        } finally {
            installed.forEach { shell("rm -f -- $it") }
        }
    }

    @After fun stopPlaybackService() {
        val context = instrumentation.targetContext
        context.stopService(Intent(context, MusicPlaybackService::class.java))
    }

    protected fun verifyBackgroundPlayback() {
        verifyFixtureDevice()
        val next = "Background-B.mp3"
        val scenario = ui.activityRule.scenario
        try {
            fixture("Layout-Playback.mp3", "Music", anchorName)
            fixture("Layout-Playback.mp3", "Music", next)
            selectAndPlay(anchorName)
            waitForAudio()
            addToQueue(next)
            val player = ui.activity.player
            scenario.moveToState(Lifecycle.State.CREATED)
            var position = 0L
            instrumentation.runOnMainSync {
                assertTrue(player.isPlaying)
                position = player.currentPosition
            }
            SystemClock.sleep(650)
            instrumentation.runOnMainSync {
                assertTrue(player.isPlaying && player.currentPosition > position)
                player.seekTo(player.duration - 150)
            }
            val deadline = SystemClock.uptimeMillis() + 8_000
            var advanced = false
            while (!advanced && SystemClock.uptimeMillis() < deadline) {
                instrumentation.runOnMainSync {
                    advanced = player.isPlaying && player.currentMediaItem?.localConfiguration?.uri.toString().endsWith(next)
                }
                if (!advanced) SystemClock.sleep(50)
            }
            assertTrue("The queued track should start while the activity is stopped", advanced)
            scenario.moveToState(Lifecycle.State.RESUMED)
            ui.onNodeWithTag("mini-title", useUnmergedTree = true).assertTextEquals(titleOf(next))
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- $it") }
        }
    }

    protected fun verifyLibrarySortPersistence() {
        verifyFixtureDevice()
        val preference = LibrarySortPreference(instrumentation.targetContext)
        val original = preference.load()
        try {
            preference.save(LibrarySort.TITLE_ASC)
            fixture("Piste-MP3.mp3", "Music", "Alpha.mp3")
            fixture("Piste-MP3.mp3", "Music", "Zulu.mp3")
            openList()
            ui.waitUntil(7_000) { ui.onAllNodesWithText("Zulu").fetchSemanticsNodes().isNotEmpty() }
            fun top(title: String) = ui.onNodeWithText(title).getUnclippedBoundsInRoot().top
            assertTrue(top("Alpha") < top("Zulu"))
            ui.onNodeWithContentDescription("Trier les titres").performClick()
            ui.onNodeWithText("Titre Z–A").performClick()
            assertTrue(top("Zulu") < top("Alpha"))
            ui.activityRule.scenario.recreate()
            ui.waitUntil(7_000) { ui.onAllNodesWithText("Alpha").fetchSemanticsNodes().isNotEmpty() }
            assertTrue(top("Zulu") < top("Alpha"))
            ui.onNodeWithContentDescription("Trier les titres").performClick()
            ui.onNodeWithText("Titre Z–A").assertIsSelected()
        } finally {
            preference.save(original)
            installed.forEach { shell("rm -f -- $it") }
        }
    }

    protected fun verifyAndroidAddedDate() {
        verifyFixtureDevice()
        val context = instrumentation.targetContext
        val resolver = context.contentResolver
        val file = "Android-Added.mp3"
        try {
            fixture("Piste-MP3.mp3", "Music", file)
            val scan = CountDownLatch(1)
            MediaScannerConnection.scanFile(context, arrayOf("/sdcard/Music/$file"), null) { _, _ -> scan.countDown() }
            assertTrue("Android media scan should finish", scan.await(8, TimeUnit.SECONDS))
            openList()
            val granted = resolver.persistedUriPermissions.single { it.isReadPermission &&
                DocumentsContract.getTreeDocumentId(it.uri) == "primary:Music" }.uri
            val document = listMusicDocuments(resolver, granted).single { it.name == file }
            val addedAt = document.readAndroidAddedAt(context, resolver, granted)
            assertNotNull("The existing Music tree grant should allow access to DATE_ADDED", addedAt)
            assertTrue(addedAt!! in 1..(System.currentTimeMillis() / 1000 + 1))
        } finally {
            installed.forEach { shell("rm -f -- $it") }
        }
    }

    private lateinit var phone: PhoneProfile
    private val longTrack = "D-${"Long-Track-Title-".repeat(7)}.mp3"
    private val lastTrack = "ZZ-Final.mp3"

    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        verifyFixtureDevice()
        if (id.matches(Regex("MUSIC-001-S1[3-9]|MUSIC-001-S2[0-9]|MUSIC-001-S3[0-4]"))) resetAudiobookFixture()
        val restore = if (id == "MUSIC-001-S12" || id == "MUSIC-001-S21") {
            phone = steps.mapNotNull { PhoneProfile.parse(it.second) }.single()
            configurePhone(phone)
        } else null
        try {
            steps.forEach { (keyword, text) ->
                try { if (!mediaCardStep(text)) step(text) } catch (e: AssertionError) { throw AssertionError("$id $keyword $text", e) }
            }
        } finally {
            try { installed.forEach { shell("rm -f -- ${shellQuote(it)}") } }
            finally {
                if (id.matches(Regex("MUSIC-001-S(2[6-9]|3[0-4])"))) shell("cmd statusbar collapse")
                f06Restore?.invoke()
                f06Restore = null
                restore?.invoke()
            }
        }
    }

    private val mediaTrack = "F06-Musique.mp3"
    private var f06Playing = false
    private var f06QueueSize = 0
    private var f06Position = 0L
    private var f06Speed = 1f
    private var f06MusicY = 0f
    private var f06Restore: (() -> Unit)? = null

    private fun openF06Music() {
        fixture("Piste-MP3.mp3", "Music", mediaTrack)
        selectAndPlay(mediaTrack)
        ui.onNodeWithContentDescription("En cours de lecture").performClick()
    }

    private fun openF06Book(playing: Boolean, position: Long = 0) {
        installAtlas()
        startBook("Atlas")
        val service = ui.activity.playbackService
        if (!playing) cardTransport().pause()
        ui.waitUntil(7_000) { read { playWhenReady } == playing }
        if (position != 0L) ui.runOnIdle { service.seekBook(position) }
        f06Playing = playing
    }

    private fun cardState() = checkNotNull(flowMediaController().playbackState)
    private fun cardTransport() = flowMediaController().transportControls
    private fun cardAction(name: String) = cardTransport().sendCustomAction("app.local.music.BOOK_$name", null)
    private fun cardPosition() = ui.runOnIdle { ui.activity.playbackService.bookPlayerPositionMs }
    private fun assertCardPosition(position: Long, playing: Boolean, tolerance: Long = 250) {
        ui.waitUntil(7_000) { kotlin.math.abs(cardPosition() - position) <= tolerance && read { playWhenReady } == playing }
    }

    private fun assertBookCardActions() {
        val expected = listOf("Reculer de 15 secondes", "Avancer de 15 secondes")
        val actions = cardState().customActions
        assertEquals(expected, actions.take(2).map { it.name.toString() })
        assertEquals(3, actions.size)
        assertTrue(actions.last().name.startsWith("Vitesse : "))
        assertTrue(cardState().actions and android.media.session.PlaybackState.ACTION_PLAY_PAUSE != 0L)
    }

    private fun mediaCardStep(text: String): Boolean {
        Regex("le lecteur (Musique|Livres) est ouvert et son contenu est (en lecture|en pause)").matchEntire(text)?.let {
            f06Playing = it.groupValues[2] == "en lecture"
            if (it.groupValues[1] == "Livres") openF06Book(f06Playing) else {
                openF06Music()
                if (!f06Playing) { cardTransport().pause(); ui.waitUntil(7_000) { read { !playWhenReady } } }
            }
            f06QueueSize = ui.runOnIdle { ui.activity.playbackService.screen.entries.size }
            return true
        }
        Regex("un livre est actif et (en lecture|en pause)").matchEntire(text)?.let {
            openF06Book(it.groupValues[1] == "en lecture"); return true
        }
        Regex("un livre est en lecture à ([0-9,]+)× et Flow est à l’arrière-plan").matchEntire(text)?.let {
            openF06Book(true)
            ui.runOnIdle { ui.activity.playbackService.setBookSpeed(it.groupValues[1].replace(',', '.').toFloat()) }
            shell("cmd statusbar expand-notifications")
            return true
        }
        Regex("la vitesse ([0-9,]+)× est appliquée et identifiable dans la carte sans rouvrir Flow").matchEntire(text)?.let {
            val speed = it.groupValues[1].replace(',', '.').toFloat()
            val label = "Vitesse : ${app.local.music.formatBookSpeed(speed)}"
            ui.waitUntil(7_000) { cardState().customActions.any { a -> a.name == label } }
            assertEquals(speed, read { playbackParameters.speed })
            return true
        }
        val tab = Regex("l’auditeur touche l’onglet (Musique|Livres)").matchEntire(text)
        val screen = Regex("le lecteur se ferme et la bibliothèque (Musique|Livres) s’affiche avec cet onglet sélectionné").matchEntire(text)
        when {
            tab != null -> ui.onNodeWithTag(if (tab.groupValues[1] == "Musique") "flow-tab-music" else "flow-tab-audiobooks").performClick()
            screen != null -> {
                ui.onNodeWithTag(if (screen.groupValues[1] == "Musique") "flow-tab-music" else "flow-tab-audiobooks").assertIsSelected()
                ui.onNodeWithTag("audiobook-player").assertDoesNotExist()
                ui.waitUntil(7_000) { ui.onAllNodesWithTag("now-playing").fetchSemanticsNodes().isEmpty() }
            }
            else -> return literalMediaCardStep(text)
        }
        return true
    }

    private fun literalMediaCardStep(text: String): Boolean {
        when (text) {
            "les onglets Musique et Livres sont visibles sous le lecteur" -> {
                ui.onNodeWithTag("flow-tab-music").assertIsDisplayed()
                ui.onNodeWithTag("flow-tab-audiobooks").assertIsDisplayed()
            }
            "le contenu conserve son état de lecture et la file musicale reste inchangée" -> {
                assertEquals(f06Playing, read { playWhenReady })
                assertEquals(f06QueueSize, ui.runOnIdle { ui.activity.playbackService.screen.entries.size })
            }
            "les deux lecteurs sont comparés sur un même profil d’écran haut" -> {
                f06Restore = configurePhone(PhoneProfile(412, 915, false, 1f))
                openF06Music()
                val transport = bounds("transport")
                f06MusicY = (transport.top.value + transport.bottom.value) / 2
                openF06Book(false)
            }
            "Lecture/Pause est centré et à la même hauteur dans les deux lecteurs" -> {
                val button = bounds("book-play-pause")
                assertEquals(f06MusicY, (button.top.value + button.bottom.value) / 2, 1f)
                assertEquals(centerX(bounds("audiobook-player")), centerX(button), 1f)
            }
            "le lecteur de livres est ouvert sur chacun des deux profils paysage F05" -> Unit // Profiles are applied in the geometry assertion below.
            "Lecture/Pause, Chapitres et les deux onglets restent accessibles sans défiler et sans chevauchement" -> {
                for (profile in listOf(PhoneProfile(640, 320, true, 1f), PhoneProfile(800, 360, true, 1.3f))) {
                    val restore = configurePhone(profile)
                    try {
                        if (ui.onAllNodesWithTag("audiobook-player").fetchSemanticsNodes().isEmpty()) {
                            ui.onNodeWithTag("flow-tab-audiobooks").performClick()
                            waitForBookCard("Atlas").performClick()
                        }
                        ui.onNodeWithTag("book-play-pause").assertIsDisplayed()
                        ui.onNodeWithTag("book-current-chapter-adjuster").assertIsDisplayed()
                        ui.onNodeWithTag("flow-tab-music").assertIsDisplayed()
                        ui.onNodeWithTag("flow-tab-audiobooks").assertIsDisplayed()
                        assertTrue(bounds("book-play-pause").bottom <= bounds("flow-tab-music").top)
                        assertTrue(bounds("book-current-chapter-adjuster").right <= bounds("book-play-pause").left)
                    } finally { restore() }
                }
            }
            "Chapitres reste à gauche de Lecture/Pause" -> {
                if (ui.onAllNodesWithTag("audiobook-player").fetchSemanticsNodes().isEmpty()) {
                    ui.onNodeWithTag("flow-tab-audiobooks").performClick(); waitForBookCard("Atlas").performClick()
                }
                assertTrue(bounds("book-current-chapter-adjuster").right <= bounds("book-play-pause").left)
            }
            "l’auditeur affiche la carte média du volet Android avec Flow à l’arrière-plan" -> shell("cmd statusbar expand-notifications")
            "la carte propose Reculer de 15 secondes, Lecture/Pause, Avancer de 15 secondes et Vitesse" -> assertBookCardActions()
            "ces commandes sont utilisables sans rouvrir Flow" -> {
                if (f06Playing) cardTransport().pause() else cardTransport().play()
                ui.waitUntil(7_000) { read { playWhenReady } != f06Playing }
            }
            "un livre actif est en pause à 00:35 et son premier chapitre dure 40 secondes" -> openF06Book(false, 35_000)
            "l’auditeur touche Avancer de 15 secondes dans la carte média" -> cardAction("FORWARD")
            "le livre reste en pause à 00:50 dans le deuxième chapitre" -> assertCardPosition(50_000, false)
            "l’auditeur touche Reculer de 15 secondes dans la carte média" -> cardAction("BACK")
            "le livre reste en pause à 00:35 dans le premier chapitre" -> assertCardPosition(35_000, false)
            "l’auditeur rejoue ces deux sauts en lecture à proximité de la même frontière" -> cardTransport().play()
            "les deux sauts franchissent la frontière dans leur sens respectif sans mettre la lecture en pause" -> {
                ui.waitUntil(7_000) { read { isPlaying } }
                cardAction("FORWARD"); assertCardPosition(51_000, true, 1_500)
                ui.waitUntil(7_000) { read { isPlaying } }
                cardAction("BACK"); assertCardPosition(36_000, true, 2_500)
            }
            "un livre actif est à moins de 15 secondes de son début" -> openF06Book(false, 3_000)
            "l’auditeur recule depuis la carte média" -> cardAction("BACK")
            "la position se cale au début du livre" -> assertCardPosition(0, false)
            "l’auditeur avance depuis la carte média à moins de 15 secondes de la fin du livre" -> {
                ui.runOnIdle { ui.activity.playbackService.seekBook(147_000) }
                assertCardPosition(147_000, false)
                cardAction("FORWARD")
            }
            "la position ne dépasse pas la fin et aucun autre livre ne démarre" -> {
                assertCardPosition(150_000, false)
                assertEquals("Atlas", ui.runOnIdle { ui.activity.playbackService.activeBook?.title })
            }
            "l’auditeur touche Vitesse une fois dans la carte média", "l’auditeur change la vitesse depuis la carte média" -> cardAction("SPEED")
            "un livre actif est en pause à une position non nulle" -> {
                openF06Book(false, 50_000); f06Position = cardPosition(); f06Speed = read { playbackParameters.speed }
            }
            "le livre reste en pause à la même position" -> {
                ui.waitUntil(7_000) { read { playbackParameters.speed } != f06Speed }; assertCardPosition(f06Position, false)
            }
            "l’auditeur rouvre Flow puis redémarre le téléphone" -> org.junit.Assume.assumeTrue("Real reboot requires the separate device QA pass", false)
            "la position et la vitesse choisie sont restaurées" -> error("Requires a test runner that survives device reboot")
            "un livre a une position de reprise et une file musicale est préparée" -> {
                openF06Music()
                ui.runOnIdle { val s = ui.activity.playbackService.screen; s.enqueue(checkNotNull(s.selected)) }
                f06QueueSize = ui.runOnIdle { ui.activity.playbackService.screen.entries.size }
                openF06Book(false, 50_000); assertCardPosition(50_000, false)
            }
            "l’auditeur passe du livre à la musique" -> selectAndPlay(mediaTrack)
            "la carte affiche Précédent, Lecture/Pause et Suivant sans commandes de livre" -> {
                val state = cardState()
                assertTrue(state.customActions.isEmpty())
                assertTrue(state.actions and android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L)
                assertTrue(state.actions and android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT != 0L)
            }
            "une commande de livre périmée ne modifie pas la lecture musicale" -> {
                val before = read { currentMediaItem to currentPosition }
                cardAction("FORWARD"); cardAction("SPEED")
                SystemClock.sleep(350)
                assertEquals(before.first, read { currentMediaItem })
                assertTrue(read { currentPosition } in before.second..(before.second + 3_000))
                assertEquals(1f, read { playbackParameters.speed })
            }
            "l’auditeur ouvre le lecteur de livres sans lancer la lecture" -> {
                openAudiobooksTab(); waitForBookCard("Atlas").performClick()
            }
            "la carte continue de contrôler la musique" -> assertTrue(cardState().customActions.isEmpty())
            "l’auditeur reprend le livre" -> {
                ui.onNodeWithTag("book-play-pause").performClick(); ui.waitUntil(7_000) { read { isPlaying } }
            }
            "la carte retrouve les commandes de livre et Flow conserve la reprise du livre et la file musicale" -> {
                assertBookCardActions(); assertCardPosition(51_000, true, 2_000)
                assertEquals(f06QueueSize, ui.runOnIdle { ui.activity.playbackService.screen.entries.size })
            }
            "un morceau joue et la file musicale contient un titre à venir" -> {
                openF06Music()
                ui.runOnIdle { val s = ui.activity.playbackService.screen; s.enqueue(checkNotNull(s.selected)) }
            }
            "l’auditeur active Arrêter après ce morceau dans le lecteur Musique" -> revealPlayerNode(hasTestTag("stop-after-track")).performClick()
            "le morceau finit sans répétition ni enchaînement et la file reste inchangée" -> {
                ui.runOnIdle { val p = ui.activity.player; p.seekTo(p.duration - 200) }
                ui.waitUntil(7_000) { read { playbackState == Player.STATE_ENDED && !playWhenReady } }
                assertEquals(1, ui.runOnIdle { ui.activity.playbackService.screen.entries.size })
            }
            "Arrêter après ce morceau n’est pas proposé dans le lecteur de livres" -> {
                openF06Book(false); ui.onNodeWithTag("stop-after-track").assertDoesNotExist()
            }
            else -> return false
        }
        return true
    }

    private fun resetAudiobookFixture() {
        val context = instrumentation.targetContext
        val preferences = context.getSharedPreferences("flow-audiobooks", 0)
        preferences.getString("rootUri", null)?.let { raw ->
            runCatching { context.contentResolver.releasePersistableUriPermission(Uri.parse(raw), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        context.stopService(Intent(context, MusicPlaybackService::class.java))
        preferences.edit().clear().commit()
        shell("rm -rf -- ${shellQuote("/sdcard/Audiobooks")}")
        installed.clear()
        ui.activityRule.scenario.recreate()
    }

    private fun step(text: String) {
        PhoneProfile.parse(text)?.let { assertPhone(it); return }
        if (audiobookStep(text)) return
        val direct = Regex("([\\w.-]+) est directement dans Music/ et l’appareil est hors ligne").matchEntire(text)
        val audio = Regex("([\\w.-]+) est un fichier audio lisible").matchEntire(text)
        val video = Regex("([\\w.-]+) est une vidéo lisible avec une piste audio").matchEntire(text)
        val choose = Regex("l’auditeur sélectionne ([\\w.-]+) dans la liste des morceaux et lance sa lecture").matchEntire(text)
        val audible = Regex("le son de ([\\w.-]+) est audible").matchEntire(text)
        val noVideo = Regex("aucune image de la piste vidéo de ([\\w.-]+) n’est affichée").matchEntire(text)
        when {
            direct != null -> fixture(direct.groupValues[1], "Music")
            audio != null -> assertTrue(audio.groupValues[1] in audioFiles)
            video != null -> assertTrue(video.groupValues[1] in videoFiles)
            choose != null -> selectAndPlay(choose.groupValues[1])
            audible != null -> {
                assertEquals(audible.groupValues[1], selected)
                waitForAudio()
                if (!selected.endsWith(".ogv")) assertTrue(read { currentMediaItem?.localConfiguration?.uri.toString() }.contains(selected))
            }
            noVideo != null -> {
                assertEquals(noVideo.groupValues[1], selected)
                assertFalse(read { currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO) })
            }
            else -> literal(text)
        }
    }

    private fun audiobookStep(text: String): Boolean {
        Regex("l’auditeur affiche (Pas commencés|En cours|Terminés)").matchEntire(text)?.let { match ->
            val status = when (match.groupValues[1]) {
                "Pas commencés" -> AudiobookStatus.NOT_STARTED
                "En cours" -> AudiobookStatus.IN_PROGRESS
                else -> AudiobookStatus.FINISHED
            }
            ui.onNodeWithTag(when (status) {
                AudiobookStatus.NOT_STARTED -> "filter-not-started"
                AudiobookStatus.IN_PROGRESS -> "filter-in-progress"
                AudiobookStatus.FINISHED -> "filter-finished"
            }).performScrollTo().performClick().assertIsSelected()
            return true
        }
        Regex("Atlas est en (pause|lecture) dans Traversée").matchEntire(text)?.let { match ->
            prepareAtlas()
            startAtlasChapter(index = 1, trackOffsetMs = 20_000, playing = match.groupValues[1] == "lecture")
            return true
        }
        if (text == "Atlas est en pause au milieu de Traversée") {
            prepareAtlas()
            startAtlasChapter(index = 1, trackOffsetMs = 20_000, playing = false)
            return true
        }
        Regex("le lecteur affiche ([0-9,]+×) comme vitesse active").matchEntire(text)?.let { match ->
            ui.onNodeWithTag("book-speed", useUnmergedTree = true).assertTextEquals(match.groupValues[1].replace(',', '.'))
            return true
        }
        Regex("l’auditeur choisit la vitesse ([0-9,]+×)").matchEntire(text)?.let { match ->
            val speed = match.groupValues[1].removeSuffix("×").replace(',', '.').toFloat()
            val index = AUDIOBOOK_SPEEDS.indexOf(speed)
            check(index >= 0) { "Unknown audiobook speed: $speed" }
            ui.onNodeWithTag("book-speed-adjuster").performClick()
            ui.onNodeWithTag("book-speed-popup-list").performScrollToIndex(index)
            ui.onNodeWithTag("book-speed-popup-item-$index").performClick()
            audiobookSpeedStartPositionMs = displayedBookPosition()
            audiobookSpeedStartClockMs = SystemClock.elapsedRealtime()
            return true
        }
        Regex("après 60 secondes réelles, la progression avance de (\\d+) secondes à une tolérance de 2 secondes")
            .matchEntire(text)?.let { match ->
                val expectedMs = match.groupValues[1].toLong() * 1000L
                assertNarrationProgress(expectedMs)
                return true
            }
        if (text == "Atlas est en lecture") {
            startAtlasChapter(index = 0, trackOffsetMs = 0, playing = true)
            return true
        }
        when (text) {
            "Audiobooks/Atlas/01 - Départ.mp3 et Audiobooks/Atlas/02 - Traversée.m4a sont présents" -> {
                fixture("F05/01-depart.mp3", "Audiobooks/Atlas", "01 - Départ.mp3")
                fixture("F05/02-traversee.m4a", "Audiobooks/Atlas", "02 - Traversée.m4a")
            }
            "Audiobooks/Solo/01 - Livre.mp3, Audiobooks/Racine.mp3 et Audiobooks/Atlas/Annexes/99 - Bonus.mp3 sont présents" -> {
                // Keep the embedded title different from the filename to exercise naming precedence.
                fixture("F05/nouveau.mp3", "Audiobooks/Solo", "01 - Livre.mp3")
                fixture("F05/solo.mp3", "Audiobooks", "Racine.mp3")
                fixture("F05/solo.mp3", "Audiobooks/Atlas/Annexes", "99 - Bonus.mp3")
            }
            "l’auditeur ouvre Livres audio dans Flow" -> openAudiobooksTab()
            "la bibliothèque affiche Atlas avec les chapitres 01 - Départ puis 02 - Traversée" -> {
                val card = waitForBookCard("Atlas").assertIsDisplayed()
                card.performClick()
                openBookChapters()
                ui.onNodeWithTag("book-current-chapter-popup-item-0").assertTextContains("01 - Départ", substring = true)
                ui.onNodeWithTag("book-current-chapter-popup-item-1").assertTextContains("02 - Traversée", substring = true)
                ui.onNodeWithTag("back-to-audiobook-library").performClick()
            }
            "la bibliothèque affiche Solo avec un seul chapitre" -> {
                ui.onNodeWithTag("book-card-Solo").assertIsDisplayed().performClick()
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("01 - Livre")
                ui.onNodeWithTag("back-to-audiobook-library").performClick()
            }
            "la bibliothèque n’affiche ni Racine ni Bonus" -> {
                ui.onNodeWithTag("book-card-Racine").assertDoesNotExist()
                ui.onNodeWithTag("book-card-Atlas/Annexes").assertDoesNotExist()
            }
            "Flow a déjà affiché les livres du dossier Audiobooks/" -> {
                fixture("F05/solo.mp3", "Audiobooks/Seed", "01 - Seed.mp3")
                openAudiobooksTab()
            }
            "Audiobooks/Nouveau/01 - Première piste.mp3 vient d’être ajouté" ->
                fixture("F05/solo.mp3", "Audiobooks/Nouveau", "01 - Première piste.mp3")
            "la bibliothèque affiche Nouveau sans ajout manuel du livre" -> waitForBookCard("Nouveau").assertIsDisplayed()
            "la bibliothèque affiche Première piste comme son unique chapitre" -> {
                ui.onNodeWithTag("book-card-Nouveau").performClick()
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextEquals("01 - Première piste")
            }
            "le livre Atlas est en pause dans Traversée à une position connue" -> {
                prepareAtlas()
                startAtlasChapter(index = 1, trackOffsetMs = 20_000, playing = false)
            }
            "Audiobooks/Atlas/00 - Prologue.mp3 vient d’être ajouté" ->
                fixture("F05/00-prologue.mp3", "Audiobooks/Atlas", "00 - Prologue.mp3")
            "Atlas reste un seul livre et ses chapitres apparaissent dans l’ordre alphabétique des fichiers" -> {
                openAudiobooksTab()
                waitForBookCard("Atlas").performClick()
                openBookChapters()
                ui.onNodeWithTag("book-current-chapter-popup-item-0").assertTextContains("00 - Prologue", substring = true)
                ui.onNodeWithTag("book-current-chapter-popup-item-1").assertTextContains("01 - Départ", substring = true)
                ui.onNodeWithTag("book-current-chapter-popup-item-2").assertTextContains("02 - Traversée", substring = true)
                ui.onNodeWithTag("book-current-chapter-popup-item-3").assertTextContains("03 - Arrivée", substring = true)
            }
            "la reprise d’Atlas reste dans Traversée à la même position" -> {
                ui.onNodeWithTag("book-current-chapter-popup-item-2").assertIsSelected()
                ui.onNodeWithTag("book-current-chapter-popup-cancel").performClick()
                ui.onNodeWithTag("book-play-pause").performClick()
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("02 - Traversée", substring = true)
                assertBookPositionNear(90_000L)
            }
            "Départ n’a jamais été lu" -> fixture("F05/01-depart.mp3", "Audiobooks/Pas commencé", "01 - Départ.mp3")
            "Traversée a été commencé mais n’a pas atteint la fin du livre" -> {
                fixture("F05/01-depart.mp3", "Audiobooks/En cours", "01 - Départ.mp3")
                openAudiobooksTab()
                startBook("En cours")
                ui.waitUntil(7_000) { displayedBookPosition() >= 500 }
                ui.onNodeWithTag("book-play-pause").performClick()
            }
            "Arrivée a atteint la fin du dernier chapitre" -> {
                fixture("F05/01-depart.mp3", "Audiobooks/Arrivée", "01 - Arrivée.mp3")
                openAudiobooksTab()
                startBook("Arrivée")
                read { seekTo((duration - 150).coerceAtLeast(0)) }
                ui.waitUntil(5_000) { read { !isPlaying && playbackState == Player.STATE_ENDED } }
                openAudiobooksTab()
            }
            "la bibliothèque affiche uniquement Départ" -> assertOnlyAudiobook("Pas commencé")
            "la bibliothèque affiche uniquement Traversée" -> assertOnlyAudiobook("En cours")
            "la bibliothèque affiche uniquement Arrivée" -> assertOnlyAudiobook("Arrivée")
            "A est en lecture dans Musique et B est le prochain morceau de la file manuelle" -> {
                fixture("Piste-MP3.mp3", "Music", "A.mp3")
                fixture("Piste-MP3.mp3", "Music", "B.mp3")
                openList()
                selectAndPlay("A.mp3", verifyMiniPlayer = true)
                addToQueue("B.mp3")
            }
            "Atlas a une progression enregistrée dans Traversée" -> {
                prepareAtlas()
                startAtlasChapter(index = 1, trackOffsetMs = 20_000, playing = false)
                selectAndPlay("A.mp3")
            }
            "l’auditeur lance Atlas depuis Livres audio" -> {
                openAudiobooksTab()
                ui.onNodeWithTag("book-card-Atlas").performClick()
                ui.onNodeWithTag("book-play-pause").performClick()
                ui.waitUntil(7_000) { read { isPlaying } }
            }
            "la lecture de A s’arrête et B reste dans la file manuelle" -> {
                assertFalse(ui.activity.playbackService.screen.playing)
                assertTrue(read { isPlaying })
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("02 - Traversée", substring = true)
                closeBookReaderIfOpen()
                ui.onNodeWithTag("flow-tab-music").performClick()
                verifyQueue("B.mp3")
            }
            "l’auditeur revient à Musique puis relance Atlas" -> {
                selectAndPlay("A.mp3")
                openAudiobooksTab()
                waitForBookCard("Atlas").performClick()
                ui.onNodeWithTag("book-play-pause").performClick()
                ui.waitUntil(7_000) { read { isPlaying } }
            }
            "la file manuelle contient toujours B" -> {
                closeBookReaderIfOpen()
                ui.onNodeWithTag("flow-tab-music").performClick()
                verifyQueue("B.mp3")
            }
            "Atlas reprend Traversée à sa position enregistrée" -> {
                openAudiobooksTab()
                waitForBookCard("Atlas").performClick()
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("02 - Traversée", substring = true)
                assertBookPositionNear(60_000L)
            }
            "Musique et Atlas ne sont jamais audibles simultanément" -> {
                assertTrue(read { mediaItemCount == 1 })
                assertTrue(read { isPlaying })
                assertEquals("Atlas", ui.activity.playbackService.activeBook?.title)
                assertFalse(ui.activity.playbackService.screen.playing)
            }
            "Atlas contient Départ, Traversée et Arrivée dans cet ordre" -> {
                prepareAtlas()
                openAudiobooksTab()
            }
            "l’auditeur touche Atlas dans la bibliothèque" -> waitForBookCard("Atlas").performClick()
            "Flow ouvre le lecteur sur Départ sans lancer la lecture" -> {
                ui.onNodeWithTag("audiobook-player").assertIsDisplayed()
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextEquals("Chapitres · 01 - Départ")
                assertFalse(read { isPlaying })
            }
            "l’auditeur ouvre la liste des chapitres" -> {
                val control = ui.onNodeWithTag("book-current-chapter-adjuster")
                val chapter = ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true)
                val before = chapter.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
                assertFalse(control.fetchSemanticsNode().config.contains(SemanticsActions.SetProgress))
                control.performTouchInput { swipeUp() }
                assertEquals(before, chapter.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text])
                ui.onNodeWithTag("book-current-chapter-popup").assertDoesNotExist()
                openBookChapters()
                ui.onNodeWithTag("book-current-chapter-popup-cancel").performClick()
                ui.onNodeWithTag("book-current-chapter-popup").assertDoesNotExist()
                assertEquals(before, chapter.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text])
                openBookChapters()
            }
            "les trois chapitres d’Atlas sont affichés dans l’ordre avec leur durée" -> {
                listOf("01 - Départ · 00:00:40", "02 - Traversée · 00:00:50", "03 - Arrivée · 00:01:00")
                    .forEachIndexed { index, label -> ui.onNodeWithTag("book-current-chapter-popup-item-$index").assertTextEquals(label) }
            }
            "l’auditeur sélectionne Traversée sans démarrer la lecture" -> ui.onNodeWithTag("book-current-chapter-popup-item-1").performClick()
            "Flow affiche Traversée en pause" -> {
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextEquals("Chapitres · 02 - Traversée")
                assertFalse(read { isPlaying })
            }
            "la lecture commence dans Traversée" -> {
                ui.waitUntil(7_000) { read { isPlaying } }
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextEquals("Chapitres · 02 - Traversée")
            }
            "l’auditeur ouvre la liste des chapitres et choisit Départ" -> {
                openBookChapters()
                ui.onNodeWithTag("book-current-chapter-popup-item-0").performClick()
            }
            "Flow sélectionne Départ et reste en pause", "Flow sélectionne Départ et reste en lecture" -> {
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextEquals("Chapitres · 01 - Départ")
                val playing = text.endsWith("lecture")
                if (playing) ui.waitUntil(7_000) { read { isPlaying } } else assertFalse(read { isPlaying })
            }
            "la liste des chapitres se ferme" -> ui.onNodeWithTag("book-current-chapter-popup-list").assertDoesNotExist()
            "Atlas est en pause au milieu de Traversée" -> startAtlasChapter(index = 1, trackOffsetMs = 20_000, playing = false)
            "l’auditeur choisit Chapitre précédent" -> ui.onNodeWithTag("book-previous-chapter").performClick()
            "Flow place la lecture au début de Départ et reste en pause" -> {
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("01 - Départ", substring = true)
                assertFalse(read { isPlaying })
                assertBookPositionNear(0)
            }
            "l’auditeur choisit Chapitre suivant" -> ui.onNodeWithTag("book-next-chapter").performClick()
            "Flow place la lecture au début de Traversée et reste en pause" -> {
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("02 - Traversée", substring = true)
                assertFalse(read { isPlaying })
                assertBookPositionNear(40_000L)
            }
            "Atlas a un titre, un auteur, une couverture et assez de chapitres pour défiler" -> {
                installAtlas()
                for (index in 4..16) fixture("F05/02-traversee.m4a", "Audiobooks/Atlas", "%02d - Supplement.m4a".format(index))
                openAudiobooksTab()
            }
            "l’auditeur consulte Atlas dans la bibliothèque puis ouvre son lecteur" -> {
                waitForBookCard("Atlas").assertIsDisplayed().performClick()
            }
            "couverture, titre, auteur, statut et liste de chapitres restent accessibles par défilement" -> {
                // The cover is decoded on IO; the placeholder does not satisfy this assertion.
                ui.waitUntil(5_000) {
                    ui.onAllNodesWithTag("audiobook-cover", useUnmergedTree = true).fetchSemanticsNodes().size == 1
                }
                revealBookNode("audiobook-cover")
                openBookChapters()
                revealBookNode("book-current-chapter-popup-list")
                ui.onNodeWithTag("book-current-chapter-popup-list").performScrollToIndex(15)
                ui.onNodeWithTag("book-current-chapter-popup-item-15").assertIsDisplayed()
                ui.onNodeWithTag("book-current-chapter-popup-confirm").assertIsDisplayed()
                ui.onNodeWithTag("book-current-chapter-popup-cancel").assertIsDisplayed().performClick()
                ui.onNodeWithTag("book-current-chapter-popup").assertDoesNotExist()
                if (matchesPhone(PhoneProfile(640, 320, true, 1f))) {
                    assertBookPositionNear(0)
                    confirmCenteredChapter(15)
                    assertBookPositionNear(750_000L)
                    confirmCenteredChapter(0)
                    assertBookPositionNear(0)
                }
            }
            "l’auditeur lance Atlas" -> {
                revealBookNode("book-play-pause")
                ui.onNodeWithTag("book-play-pause").performClick()
            }
            "le lecteur présente la couverture, le chapitre courant, la progression du livre et ses commandes sans chevauchement ni découpe" -> assertBookPlayerGeometry()
            "Atlas joue à 35 secondes de Départ, dont la durée est de 40 secondes" -> startAtlasChapter(index = 0, trackOffsetMs = 35_000, playing = true)
            "l’auditeur avance de quinze secondes" -> ui.onNodeWithTag("book-forward15").performClick()
            "Flow place la lecture dans Traversée à 10 secondes" -> {
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("02 - Traversée", substring = true)
                assertBookPositionNear(50_000L)
            }
            "l’auditeur recule de quinze secondes" -> ui.onNodeWithTag("book-back15").performClick()
            "Flow replace la lecture dans Départ à 35 secondes" -> {
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("01 - Départ", substring = true)
                assertBookPositionNear(35_000L)
            }
            "Atlas est en lecture" -> startAtlasChapter(index = 0, trackOffsetMs = 0, playing = true)
            "Atlas est à une position connue dans Traversée avec la vitesse 1,5×" -> {
                prepareAtlas()
                startAtlasChapter(index = 1, trackOffsetMs = 20_000, playing = false)
                ui.onNodeWithTag("book-speed-adjuster").performClick()
                val index = AUDIOBOOK_SPEEDS.indexOf(1.5f)
                ui.onNodeWithTag("book-speed-popup-list").performScrollToIndex(index)
                ui.onNodeWithTag("book-speed-popup-item-$index").performClick()
            }
            "Flow reprend Traversée à la position enregistrée" -> {
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true).assertTextContains("02 - Traversée", substring = true)
                assertBookPositionNear(60_000L)
            }
            "le lecteur affiche et applique toujours la vitesse 1,5×" -> {
                ui.onNodeWithTag("book-speed", useUnmergedTree = true).assertTextEquals("1.5×")
                assertEquals(1.5f, read { playbackParameters.speed }, 0f)
            }
            "l’auditeur ferme Flow et redémarre le téléphone" -> {
                // Development surrogate: stop the started service and recreate the activity; public QA performs the real AVD reboot.
                if (read { isPlaying }) ui.onNodeWithTag("book-play-pause").performClick()
                ui.activity.stopService(Intent(ui.activity, MusicPlaybackService::class.java))
                ui.activityRule.scenario.recreate()
                ui.waitForIdle()
            }
            "l’auditeur rouvre Flow et reprend Atlas" -> {
                openAudiobooksTab()
                ui.onNodeWithTag("book-card-Atlas").performClick()
                ui.onNodeWithTag("book-play-pause").performClick()
                ui.waitUntil(7_000) { read { isPlaying } }
            }
            "Flow affiche la bibliothèque Musique" -> {
                ui.onNodeWithTag("audiobook-library").assertDoesNotExist()
                ui.onNodeWithText("Musiques").assertIsDisplayed()
                ui.onNodeWithTag("flow-tab-music").assertIsSelected()
            }
            "Flow affiche la bibliothèque de livres audio" -> {
                ui.onNodeWithTag("audiobook-library").assertIsDisplayed()
                ui.onNodeWithTag("flow-tab-audiobooks").assertIsSelected()
            }
            "la navigation inférieure indique Livres comme section sélectionnée" -> ui.onNodeWithTag("flow-tab-audiobooks").assertIsSelected()
            "la navigation inférieure indique Musique comme section sélectionnée" -> ui.onNodeWithTag("flow-tab-music").assertIsSelected()
            "l’auditeur touche Livres dans la navigation inférieure" -> ui.onNodeWithTag("flow-tab-audiobooks").performClick()
            "l’auditeur touche Musique dans la navigation inférieure" -> ui.onNodeWithTag("flow-tab-music").performClick()
            "la navigation inférieure affiche les libellés Musique et Livres sous leurs icônes" -> {
                ui.onNodeWithTag("flow-bottom-navigation").assertIsDisplayed()
                for ((id, label) in listOf("flow-tab-music" to "Musique", "flow-tab-audiobooks" to "Livres")) {
                    val icon = ui.onNodeWithTag("$id-icon", useUnmergedTree = true)
                        .assertIsDisplayed().getUnclippedBoundsInRoot()
                    val text = ui.onNodeWithTag("$id-label", useUnmergedTree = true)
                        .assertIsDisplayed().assertTextEquals(label).getUnclippedBoundsInRoot()
                    assertTrue(icon.bottom <= text.top)
                }
            }
            else -> return false
        }
        return true
    }

    private fun installAtlas() {
        ensureFixture("F05/01-depart.mp3", "Audiobooks/Atlas", "01 - Départ.mp3")
        ensureFixture("F05/02-traversee.m4a", "Audiobooks/Atlas", "02 - Traversée.m4a")
        ensureFixture("F05/03-arrivee.mp3", "Audiobooks/Atlas", "03 - Arrivée.mp3")
    }

    private fun ensureFixture(asset: String, directory: String, name: String) {
        val path = "/sdcard/$directory/$name"
        if (shell("test -f ${shellQuote(path)} && echo present").trim() != "present") fixture(asset, directory, name)
    }

    private fun closeBookReaderIfOpen() {
        if (ui.onAllNodesWithTag("audiobook-player").fetchSemanticsNodes().isNotEmpty()) {
            ui.onNodeWithTag("back-to-audiobook-library").performClick()
        }
    }

    private fun confirmCenteredChapter(index: Int) {
        openBookChapters()
        val listTag = "book-current-chapter-popup-list"
        val itemTag = "book-current-chapter-popup-item-$index"
        ui.onNodeWithTag(listTag).performScrollToIndex(index)
        ui.onNodeWithTag(itemTag).assertIsSelected()
        val list = bounds(listTag)
        val item = bounds(itemTag)
        assertEquals("Chapter $index must be centered", (list.top.value + list.bottom.value) / 2,
            (item.top.value + item.bottom.value) / 2, 1f)
        ui.onNodeWithTag("book-current-chapter-popup-confirm").assertIsDisplayed().performClick()
        ui.onNodeWithTag("book-current-chapter-popup").assertDoesNotExist()
        ui.onNodeWithTag("book-play-pause").assert(hasContentDescription("Reprendre le livre"))
        assertFalse(read { isPlaying })
    }

    private fun openBookChapters() {
        ui.onNodeWithTag("book-current-chapter-adjuster").assertIsDisplayed().performClick()
    }

    private fun openAudiobooksTab() {
        closeBookReaderIfOpen()
        ui.onNodeWithTag("flow-tab-music").performClick()
        ui.onNodeWithTag("flow-tab-audiobooks").performClick()
        if (ui.onAllNodesWithText("Choisir Audiobooks/").fetchSemanticsNodes().isNotEmpty()) {
            ui.onNodeWithTag("choose-audiobooks-folder").performClick()
            ui.waitUntil(10_000) { instrumentation.uiAutomation.rootInActiveWindow?.packageName?.toString() == "com.android.documentsui" }
            if (!systemTextVisible("Use this folder")) clickSystem("Audiobooks")
            clickSystem("Use this folder")
            clickSystem("Allow")
        }
        ui.waitUntil(10_000) {
            ui.onAllNodesWithTag("audiobook-library").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun prepareAtlas() {
        installAtlas()
        openAudiobooksTab()
    }

    protected fun verifyInlineBookSpeed() {
        verifyFixtureDevice()
        resetAudiobookFixture()
        try {
            startAtlasChapter(index = 0, trackOffsetMs = 0, playing = true)
            val play = ui.onNodeWithTag("book-play-pause").performClick()
            ui.waitUntil(5_000) { read { !isPlaying && !playWhenReady } }
            val speed = ui.onNodeWithTag("book-speed-adjuster").assertIsDisplayed()
            ui.onNodeWithTag("book-speed", useUnmergedTree = true).assertTextEquals("1×")
            speed.performTouchInput { swipeUp() }
            ui.onNodeWithTag("book-speed-popup").assertDoesNotExist()
            val multiplier = read { playbackParameters.speed }
            assertTrue("Swiping up must increase playback speed; actual: $multiplier", multiplier > 1f)
            val expected = mapOf(1.25f to "1.25×", 1.5f to "1.5×", 1.75f to "1.75×", 2f to "2×")
            ui.onNodeWithTag("book-speed", useUnmergedTree = true).assertTextEquals(expected.getValue(multiplier))
            play.assert(hasContentDescription("Reprendre le livre"))
            assertFalse(read { isPlaying || playWhenReady })
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyBookTimelineAfterPlaybackStarts() {
        verifyFixtureDevice()
        resetAudiobookFixture()
        try {
            startAtlasChapter(index = 0, trackOffsetMs = 35_000, playing = false)
            ui.onNodeWithTag("book-play-pause").assert(hasContentDescription("Reprendre le livre")).performClick()
            ui.waitUntil(7_000) { read { isPlaying } }
            tapBookTimeline(75_000L, 150_000L)
            ui.waitUntil(5_000) { read { isPlaying } && kotlin.math.abs(displayedBookPosition() - 75_000L) <= 1_500 }
            ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true)
                .assertTextContains("02 - Traversée", substring = true)
            assertBookPositionNear(75_000L)
            assertTrue(read { isPlaying })
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyBookChapterLabelOnPlaybackSurfaces() {
        verifyFixtureDevice()
        resetAudiobookFixture()
        try {
            // Its embedded title is “01 - Première piste”.
            fixture("F05/nouveau.mp3", "Audiobooks/Solo", "01 - Livre.mp3")
            openAudiobooksTab()
            waitForBookCard("Solo")
            ui.onNodeWithTag("book-direct-play-Solo").performClick()
            waitForAudio()
            ui.onNode(hasText("01 - Livre") and hasAnyAncestor(hasTestTag("audiobook-mini-player")),
                useUnmergedTree = true).assertIsDisplayed()
            val notifications = ui.activity.getSystemService(android.app.NotificationManager::class.java)
            val notification = notifications.activeNotifications.single { it.id == app.local.music.MusicSessionControls.NOTIFICATION }
            assertEquals("Solo", notification.notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString())
            assertEquals("01 - Livre", notification.notification.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString())
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyLibraryDirectPlayback() {
        verifyFixtureDevice()
        resetAudiobookFixture()
        try {
            prepareAtlas()
            val rowControl = ui.onNodeWithTag("book-direct-play-Atlas")
            ui.waitUntil(10_000) { ui.onAllNodesWithTag("book-direct-play-Atlas").fetchSemanticsNodes().size == 1 }
            rowControl.assert(hasContentDescription("Écouter : Atlas")).performClick()
            waitForAudio()
            ui.onNodeWithTag("audiobook-library").assertIsDisplayed()
            ui.onNodeWithTag("audiobook-player").assertDoesNotExist()
            ui.onNodeWithTag("audiobook-mini-player").assertIsDisplayed()
            val mini = bounds("audiobook-mini-player")
            val art = bounds("mini-art", useUnmergedTree = true)
            val title = bounds("audiobook-mini-title", useUnmergedTree = true)
            val button = bounds("audiobook-mini-toggle")
            val progress = bounds("mini-progress")
            assertTrue(art.right <= title.left && title.right <= button.left)
            assertTrue(progress.top >= button.bottom && progress.bottom == mini.bottom)
            rowControl.assert(hasContentDescription("Mettre en pause : Atlas")).performClick()
            ui.waitUntil(5_000) { !read { isPlaying } }
            val saved = read { currentPosition }
            rowControl.assert(hasContentDescription("Reprendre : Atlas")).performClick()
            ui.waitUntil(5_000) { read { isPlaying && currentPosition > saved } }
            assertTrue(read { currentPosition in saved..(saved + 3_000) })
            rowControl.performClick()
            ui.waitUntil(5_000) { !read { isPlaying } }
            ui.onNodeWithTag("book-card-Atlas").performClick()
            ui.onNodeWithTag("audiobook-player").assertIsDisplayed()
            assertFalse(read { isPlaying })
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyChapterSelectionAfterRescan(playing: Boolean) {
        verifyFixtureDevice()
        resetAudiobookFixture()
        try {
            startAtlasChapter(index = 1, trackOffsetMs = 0, playing = true)
            if (!playing) {
                ui.onNodeWithTag("book-play-pause").performClick()
                ui.waitUntil(5_000) { read { !isPlaying && !playWhenReady } }
            }
            fixture("F05/00-prologue.mp3", "Audiobooks/Atlas", "00 - Prologue.mp3")
            openAudiobooksTab()
            waitForBookCard("Atlas").performClick()
            ui.waitUntil(10_000) { ui.onAllNodesWithText("00:03:00").fetchSemanticsNodes().isNotEmpty() }

            fun choose(index: Int, title: String, startMs: Long) {
                openBookChapters()
                ui.onNodeWithTag("book-current-chapter-popup-item-$index")
                    .assertTextContains(title, substring = true).performClick()
                ui.onNodeWithTag("book-current-chapter-popup").assertDoesNotExist()
                ui.onNodeWithTag("book-current-chapter", useUnmergedTree = true)
                    .assertTextContains(title, substring = true)
                if (playing) ui.waitUntil(7_000) { read { isPlaying } }
                else {
                    assertFalse(read { playWhenReady })
                    assertBookPositionNear(startMs)
                }
            }

            // A callback for another book must not take over the active reader.
            ui.runOnIdle {
                val service = ui.activity.playbackService
                val activeBook = checkNotNull(service.activeBook)
                service.selectBookChapter(activeBook.copy(id = "stale-book"), activeBook.tracks.first().id)
                assertEquals(activeBook.id, service.activeBook?.id)
                val loadedTrack = service.currentBookProgress().trackId
                service.selectBookChapter(activeBook, "missing-test-track")
                assertEquals(loadedTrack, service.currentBookProgress().trackId)
            }

            // Cover both an existing chapter whose index moved and a file absent from the old timeline.
            if (playing) {
                choose(0, "00 - Prologue", 0)
                choose(1, "01 - Départ", 30_000)
            } else {
                choose(1, "01 - Départ", 30_000)
                choose(0, "00 - Prologue", 0)
            }
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyAudiobookMediaCommands(viaSession: Boolean = false) {
        verifyFixtureDevice()
        resetAudiobookFixture()
        try {
            installAtlas()
            startBook("Atlas")
            val controls = if (viaSession) flowMediaController().transportControls else null
            fun command(action: String) = ui.runOnIdle {
                if (controls == null) {
                    val activity = ui.activity
                    activity.startService(android.content.Intent(activity, MusicPlaybackService::class.java)
                        .setAction("app.local.music.$action"))
                } else when (action) {
                    "PAUSE" -> controls.pause()
                    "NEXT" -> controls.skipToNext()
                    "PREVIOUS" -> controls.skipToPrevious()
                    "PLAY" -> controls.play()
                    else -> error("Unknown test action: $action")
                }
            }
            command("PAUSE")
            ui.waitUntil(5_000) { read { !isPlaying && !playWhenReady } }
            command("NEXT")
            ui.waitUntil(5_000) { displayedBookPosition() == 40_000L }
            assertFalse(read { playWhenReady })
            command("PREVIOUS")
            ui.waitUntil(5_000) { displayedBookPosition() == 0L }
            assertFalse(read { playWhenReady })
            command("PLAY")
            ui.waitUntil(7_000) { read { isPlaying } }
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyMusicMediaSession() {
        verifyFixtureDevice()
        stopPlaybackService()
        try {
            fixture("Piste-MP3.mp3", "Music", "Session transport.mp3")
            selectAndPlay("Session transport.mp3")
            val controls = flowMediaController().transportControls
            controls.pause()
            ui.waitUntil(5_000) { read { !isPlaying && !playWhenReady } }
            val pausedAt = read { currentPosition }
            controls.play()
            ui.waitUntil(7_000) { read { isPlaying && currentPosition > pausedAt } }
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyMusicMediaSessionRestartsEndedTrack() {
        verifyFixtureDevice()
        stopPlaybackService()
        val file = "Session restart.mp3"
        try {
            fixture("Piste-MP3.mp3", "Music", file)
            selectAndPlay(file)
            val controls = flowMediaController().transportControls
            val item = read { checkNotNull(currentMediaItem) }
            ui.runOnIdle {
                val service = ui.activity.playbackService
                // An isolated track in the playback order must end without auto-advancing.
                service.updateLibrary(listOf(checkNotNull(service.screen.selected)))
                val player = service.player
                assertTrue(player.duration > 3_000)
                player.seekTo(player.duration - 200)
            }
            ui.waitUntil(7_000) { read { playbackState == Player.STATE_ENDED } }
            assertEquals(item, read { currentMediaItem })
            controls.play()
            ui.waitUntil(7_000) { read { isPlaying && currentPosition in 1L..3_000L } }
            assertEquals(item, read { currentMediaItem })
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyMusicTimeline() {
        verifyFixtureDevice()
        stopPlaybackService()
        try {
            val file = "Timeline musicale QA.mp3"
            fixture("Layout-Playback.mp3", "Music", file)
            selectAndPlay(file)
            ui.onNodeWithContentDescription("En cours de lecture").performClick()
            val bar = revealPlayerNode(hasTestTag("music-timeline"))
            val item = read { currentMediaItem }
            val length = read { duration }
            bar.performTouchInput { click(Offset(width * .70f, center.y)) }
            ui.waitUntil(7_000) { read { isPlaying && currentPosition in (length * 60 / 100)..(length * 80 / 100) } }
            flowMediaController().transportControls.pause()
            ui.waitUntil(7_000) { read { !playWhenReady } }
            bar.performTouchInput { swipe(Offset(width * .70f, center.y), Offset(width * .25f, center.y), 350) }
            ui.waitUntil(7_000) { read { !playWhenReady && currentPosition in (length * 20 / 100)..(length * 30 / 100) } }
            assertEquals(item, read { currentMediaItem })
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    protected fun verifyStopAfterCurrentMusicTrack() {
        verifyFixtureDevice()
        stopPlaybackService()
        try {
            val file = "Arrêt en fin de morceau.mp3"
            fixture("Piste-MP3.mp3", "Music", file)
            selectAndPlay(file)
            ui.runOnIdle {
                val screen = ui.activity.playbackService.screen
                screen.changeMode(app.local.music.PlaybackMode.REPEAT_TRACK)
                screen.enqueue(checkNotNull(screen.selected))
            }
            ui.onNodeWithContentDescription("En cours de lecture").performClick()
            val stop = revealPlayerNode(hasTestTag("stop-after-track"))
            stop.assertIsNotSelected().performClick().assertIsSelected()
            stop.performClick().assertIsNotSelected()
            stop.performClick().assertIsSelected()
            val item = read { currentMediaItem }
            ui.runOnIdle {
                val player = ui.activity.playbackService.player
                player.seekTo(player.duration - 250)
            }
            ui.waitUntil(7_000) { read { playbackState == Player.STATE_ENDED && !playWhenReady } }
            assertEquals(item, read { currentMediaItem })
            ui.runOnIdle { assertEquals(1, ui.activity.playbackService.screen.entries.size) }
            stop.assertIsNotSelected()
            flowMediaController().transportControls.play()
            ui.waitUntil(7_000) { read { isPlaying && currentPosition in 1L..3_000L } }
        } finally {
            stopPlaybackService()
            installed.forEach { shell("rm -f -- ${shellQuote(it)}") }
        }
    }

    @Suppress("DEPRECATION") // Parcelable lookup also works on the instrumented app's older API targets.
    private fun flowMediaController(): android.media.session.MediaController {
        val activity = ui.activity
        val notifications = activity.getSystemService(android.app.NotificationManager::class.java)
        fun token(): android.media.session.MediaSession.Token? = notifications.activeNotifications
            .firstOrNull { it.id == app.local.music.MusicSessionControls.NOTIFICATION }?.notification?.extras
            ?.getParcelable(android.app.Notification.EXTRA_MEDIA_SESSION)
        ui.waitUntil(5_000) { token() != null }
        return android.media.session.MediaController(activity, checkNotNull(token()))
    }

    private fun startAtlasChapter(index: Int, trackOffsetMs: Long, playing: Boolean) {
        installAtlas()
        openAudiobooksTab()
        waitForBookCard("Atlas").performClick()
        openBookChapters()
        ui.onNodeWithTag("book-current-chapter-popup-item-$index").performClick()
        if (trackOffsetMs > 0) {
            val total = listOf(40_000L, 50_000L, 60_000L).take(index).sum() + trackOffsetMs
            tapBookTimeline(total, 150_000L)
            ui.waitUntil(5_000) { kotlin.math.abs(displayedBookPosition() - total) <= 1_000 }
        }
        if (!playing && read { isPlaying }) ui.onNodeWithTag("book-play-pause").performClick()
        if (playing) {
            ui.onNodeWithTag("book-play-pause").performClick()
            ui.waitUntil(7_000) { read { isPlaying } }
        }
    }

    private fun waitForBookCard(title: String): SemanticsNodeInteraction {
        val tag = "book-card-$title"
        ui.waitUntil(10_000) { ui.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1 }
        return ui.onNodeWithTag(tag)
    }

    private fun startBook(title: String) {
        openAudiobooksTab()
        waitForBookCard(title).performClick()
        ui.onNodeWithTag("book-play-pause").performClick()
        ui.waitUntil(7_000) { read { isPlaying } }
    }

    private fun tapBookTimeline(totalMs: Long, durationMs: Long) {
        val fraction = (totalMs.toFloat() / durationMs).coerceIn(0f, 1f)
        ui.onNodeWithTag("book-timeline").performTouchInput {
            val radius = 6.dp.toPx()
            click(Offset(radius + (width - 2 * radius) * fraction, center.y))
        }
    }

    private fun assertNarrationProgress(expectedMs: Long) {
        val changes = mutableListOf<String>()
        fun elapsed() = SystemClock.elapsedRealtime() - audiobookSpeedStartClockMs
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                    changes += "${elapsed()}ms:state=${player.playbackState},playing=${player.isPlaying},offset=${player.currentPosition}"
                }
            }
        }
        fun sample(): String = ui.runOnIdle {
            val service = ui.activity.playbackService
            val player = service.player
            val progress = service.currentBookProgress()
            val live = checkNotNull(service.activeBook).let { app.local.music.audiobookTotalPosition(it.tracks, progress) }
            "t=${elapsed()}ms, offset=${player.currentPosition}, book=$live, published=${service.bookPlayerPositionMs}, " +
                "speed=${player.playbackParameters.speed}"
        }
        read { addListener(listener) }
        val rawStart = sample()
        try {
            val remaining = 60_000L - elapsed()
            if (remaining > 0) SystemClock.sleep(remaining)
            val endBefore = sample()
            val actualMs = displayedBookPosition() - audiobookSpeedStartPositionMs
            val endAfter = sample()
            val events = ui.runOnIdle { changes.joinToString() }
            val diagnostic = "Expected $expectedMs ms, observed $actualMs ms; start=[$rawStart], " +
                "displayStart=$audiobookSpeedStartPositionMs; display bracket=[$endBefore]..[$endAfter]; events=[$events]"
            android.util.Log.i("FlowS23", diagnostic)
            assertTrue(diagnostic, kotlin.math.abs(actualMs - expectedMs) <= 2_000)
        } finally {
            read { removeListener(listener) }
        }
    }

    private fun displayedBookPosition(): Long {
        val text = ui.onNodeWithTag("book-elapsed", useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
            .joinToString("") { it.text }
        return text.split(':').fold(0L) { total, part -> total * 60L + part.toLong() } * 1000L
    }

    private fun assertBookPositionNear(expectedMs: Long) {
        assertTrue("Expected audiobook position $expectedMs ms, observed ${displayedBookPosition()} ms",
            kotlin.math.abs(displayedBookPosition() - expectedMs) <= 1_500)
    }

    private fun assertOnlyAudiobook(title: String) {
        ui.onNodeWithTag("book-card-$title").assertIsDisplayed()
        val cards = nodesWithTestTagPrefix("book-card-").fetchSemanticsNodes()
        assertEquals(1, cards.size)
        ui.onNodeWithTag("filter-all").performScrollTo().performClick().assertIsSelected()
        assertEquals(3, nodesWithTestTagPrefix("book-card-").fetchSemanticsNodes().size)
    }

    private fun assertBookPlayerGeometry() {
        ui.onNodeWithTag("audiobook-player").assertIsDisplayed()
        listOf("audiobook-cover", "book-title", "book-current-chapter", "book-timeline", "book-back15",
            "book-play-pause", "book-forward15", "book-speed").forEach(::revealBookNode)
        val transport = bounds("book-transport")
        val play = bounds("book-play-pause")
        val back = bounds("book-back15")
        val forward = bounds("book-forward15")
        val speed = bounds("book-speed-adjuster")
        assertEquals(centerX(transport), centerX(play), 1f)
        val chapters = bounds("book-current-chapter-adjuster")
        assertTrue(chapters.right <= back.left && back.right <= play.left &&
            play.right <= forward.left && forward.right <= speed.left)
    }

    private fun revealBookNode(tag: String) {
        val matcher = hasTestTag(tag)
        val node = ui.onNode(matcher, useUnmergedTree = true)
        val canScroll = ui.onAllNodes(matcher and hasAnyAncestor(hasScrollAction()), useUnmergedTree = true)
            .fetchSemanticsNodes().isNotEmpty()
        val before = node.fetchSemanticsNode().boundsInRoot
        if (canScroll) node.performScrollTo()
        try {
            node.assertIsDisplayed()
        } catch (failure: AssertionError) {
            val after = node.fetchSemanticsNode()
            val config = ui.activity.resources.configuration
            throw AssertionError("$tag not displayed on ${config.screenWidthDp}×${config.screenHeightDp}dp " +
                "at fontScale=${config.fontScale}; scrollAncestor=$canScroll; boundsBefore=$before; " +
                "boundsAfter=${after.boundsInRoot}; positionAfter=${after.positionInRoot}", failure)
        }
    }

    private fun displayedBookStatus(title: String): AudiobookStatus =
        AudiobookCatalog(instrumentation.targetContext).all().firstOrNull { it.title == title }?.let { book ->
            AudiobookCatalog(instrumentation.targetContext).progress(book.id)?.let { progress ->
                app.local.music.audiobookStatus(book.tracks, progress)
            } ?: AudiobookStatus.NOT_STARTED
        } ?: AudiobookStatus.NOT_STARTED

    private fun literal(text: String) {
        when (text) {
            "l’application de musique et Audiobook sont installées et l’appareil est hors ligne" -> {
                assertTrue(launcher("app.local.music").contains("app.local.music/"))
                assertTrue(launcher("app.local.audiobook").contains("app.local.audiobook/"))
            }
            "Racine.mp3 est directement dans Music/, Album.mp3 dans Music/Album/ et Externe.mp3 dans Download/" -> {
                fixture("Piste-MP3.mp3", "Music", "Racine.mp3")
                fixture("Piste-MP3.mp3", "Music/Album", "Album.mp3")
                fixture("Piste-MP3.mp3", "Download", "Externe.mp3")
            }
            "l’auditeur ouvre la liste des morceaux" -> openList()
            "l’entrée de lancement d’Audiobook reste distincte" -> assertNotEquals(launcher("app.local.music"), launcher("app.local.audiobook"))
            "la liste affiche Racine sans extension, mais ni Album ni Externe" -> {
                ui.waitUntil(7_000) { ui.onAllNodesWithText("Racine").fetchSemanticsNodes().isNotEmpty() }
                ui.onNodeWithText("Racine").assertIsDisplayed()
                listOf("Racine.mp3", "Album", "Externe").forEach { ui.onNodeWithText(it).assertDoesNotExist() }
            }
            "aucun fichier n’est placé directement dans Music/ et Album.mp3 est dans Music/Album/" -> {
                assertEquals("", shell("find /sdcard/Music -maxdepth 1 -type f").trim())
                fixture("Piste-MP3.mp3", "Music/Album", "Album.mp3")
            }
            "aucun morceau n’est proposé et aucun son n’est joué par l’application" -> {
                ui.waitUntil(7_000) { ui.onAllNodesWithText("Aucun morceau").fetchSemanticsNodes().isNotEmpty() }
                ui.onNodeWithText("Album").assertDoesNotExist()
                assertFalse(read { isPlaying })
                assertEquals(0, read { mediaItemCount })
            }
            "un morceau local est en cours de lecture et n’est ni au début ni à la fin" -> {
                fixture("Piste-MP3.mp3", "Music")
                selectAndPlay("Piste-MP3.mp3")
                waitForAudio()
            }
            "l’auditeur met la lecture en pause" -> ui.onNodeWithContentDescription("Pause").performClick()
            "le son du morceau s’arrête" -> {
                ui.waitUntil(3_000) { !read { isPlaying } }
                pausedAt = read { currentPosition }
                assertTrue(pausedAt >= 500)
                SystemClock.sleep(300)
                assertEquals(pausedAt, read { currentPosition })
            }
            "l’auditeur reprend la lecture" -> ui.onNodeWithContentDescription("Lecture").performClick()
            "le même morceau continue au point de pause, sans repartir du début ni sauter la portion mise en pause" -> {
                assertTrue(read { currentPosition } in pausedAt..pausedAt + 650)
                ui.waitUntil(3_000) { read { currentPosition } > pausedAt }
                assertTrue(read { currentMediaItem?.localConfiguration?.uri.toString() }.contains("Piste-MP3.mp3"))
            }
            "A est en cours de lecture et la file manuelle est vide" -> {
                listOf("A", "B", "C", "D").forEach { fixture("Piste-MP3.mp3", "Music", "$it.mp3") }
                selectAndPlay("A.mp3")
                waitForAudio()
                queueStartPosition = read {
                    addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) { if (!isPlaying) interrupted = true }
                        override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
                            interrupted = true
                        }
                    })
                    currentPosition
                }
                verifyQueue(null)
            }
            "B, C et D sont disponibles dans la bibliothèque" -> listOf("B", "C", "D").forEach {
                ui.onNodeWithText(it).assertIsDisplayed()
            }
            "l’auditeur utilise « Ajouter à la file d’attente » dans le menu … de B puis de C" -> {
                for (title in listOf("B", "C")) {
                    ui.onNodeWithContentDescription("Options pour $title").performClick()
                    ui.onNodeWithText("Ajouter à la file d’attente").performClick()
                    ui.onNodeWithText("Ajouté à la file d’attente").assertIsDisplayed()
                }
                ui.onNodeWithText("Ouvrir").performClick()
            }
            "la file affiche seulement B puis C à venir et A reste en cours" -> assertQueueOrder("B", "C")
            "l’auditeur fait glisser C devant B" -> {
                val before = ui.onNodeWithContentDescription("Déplacer B")
                val after = ui.onNodeWithContentDescription("Déplacer C")
                val distance = after.getUnclippedBoundsInRoot().top - before.getUnclippedBoundsInRoot().top
                after.performTouchInput { swipe(center, center.copy(y = center.y - distance.toPx()), 350) }
            }
            "la file affiche seulement C puis B à venir et A reste en cours" -> assertQueueOrder("C", "B")
            "la bibliothèque affiche A puis B puis C puis D" -> prepareOrder()
            "A vient d’être lancé depuis la bibliothèque en mode Jouer le titre suivant, sans aléatoire" -> {
                selectAndPlay(anchorName)
                waitForAudio()
                selectMode("Jouer le titre suivant", "Jouer le titre suivant")
                withPlayer { revealPlayerNode(hasContentDescription("Aléatoire : non")).assertIsDisplayed() }
                expectedTransitions = 3
            }
            "A est le dernier titre affiché dans la bibliothèque et est en cours de lecture en mode Jouer le titre suivant, avec l’aléatoire activé" -> {
                prepareOrder(last = true)
                selectAndPlay(anchorName)
                waitForAudio()
                withPlayer {
                    revealPlayerNode(hasContentDescription("Aléatoire : non")).performClick()
                    ui.onNodeWithContentDescription("Aléatoire : oui").assertIsDisplayed()
                }
                selectMode("Jouer le titre suivant", "Jouer le titre suivant")
                expectedTransitions = 3
            }
            "la file manuelle contient D puis C" -> addToQueue("D.mp3", "C.mp3")
            "les morceaux arrivent successivement à leur fin" -> transitions = List(expectedTransitions) { advance() }
            "D puis C sont joués avant B" -> assertEquals(listOf("D.mp3", "C.mp3", "B.mp3"), transitions)
            "la file manuelle est vide lorsque B commence" -> verifyQueue(null)
            "D puis C sont joués dans cet ordre" -> assertEquals(listOf("D.mp3", "C.mp3"), transitions.take(2))
            "le titre suivant est choisi dans la bibliothèque en mode aléatoire" -> {
                assertTrue(transitions.last() in listOf(anchorName, "B.mp3", "C.mp3", "D.mp3"))
                withPlayer { revealPlayerNode(hasContentDescription("Aléatoire : oui")).assertIsDisplayed() }
            }
            "la file manuelle reste vide pendant ce titre" -> verifyQueue(null)
            "A est en cours de lecture avec une file manuelle contenant B puis C" -> {
                prepareOrder()
                selectAndPlay(anchorName)
                waitForAudio()
                addToQueue("B.mp3", "C.mp3")
                expectedTransitions = 2
            }
            "l’auditeur active puis désactive la répétition du morceau" -> {
                selectMode("Jouer le titre suivant", "Répéter la même chanson")
                selectMode("Répéter la même chanson", "Jouer le titre suivant")
            }
            "les deux morceaux suivants sont B puis C et la file manuelle est vide" -> {
                assertEquals(listOf("B.mp3", "C.mp3"), transitions)
                verifyQueue(null)
            }
            "A est en cours de lecture en mode Répéter la même chanson et la file manuelle est vide" -> {
                prepareOrder()
                selectAndPlay(anchorName)
                waitForAudio()
                selectMode("Jouer le titre suivant", "Répéter la même chanson")
                verifyQueue(null)
            }
            "l’auditeur utilise « Ajouter à la file d’attente » dans le menu … de B" -> addToQueue("B.mp3")
            "A atteint sa fin" -> transitions = listOf(advance())
            "A redémarre depuis le début et B reste dans la file manuelle" -> {
                assertEquals(listOf(anchorName), transitions)
                verifyQueue("B.mp3")
            }
            "l’auditeur sélectionne Jouer le titre suivant et A atteint sa fin" -> {
                selectMode("Répéter la même chanson", "Jouer le titre suivant")
                transitions = listOf(advance())
            }
            "B commence et n’est plus dans la file manuelle" -> {
                assertEquals(listOf("B.mp3"), transitions)
                verifyQueue(null)
            }
            "A est en cours de lecture et la file manuelle contient B puis C" -> {
                if (::phone.isInitialized) prepareResponsiveLibrary() else prepareOrder()
                selectAndPlay(anchorName)
                waitForAudio()
                addToQueue("B.mp3", "C.mp3")
            }
            "la bibliothèque contient assez de morceaux pour défiler jusqu’à une dernière piste identifiable et D porte un nom long" -> {
                libraryList().performScrollToNode(hasText(titleOf(longTrack))).assertIsDisplayed()
                ui.onNodeWithContentDescription("Options pour ${titleOf(longTrack)}").assertIsDisplayed()
                libraryList().performScrollToIndex(0)
            }
            "l’auditeur consulte la bibliothèque" -> ui.onNodeWithText("Musiques").assertIsDisplayed()
            "les commandes de bibliothèque et le mini-lecteur restent accessibles sans chevauchement ni découpe" -> {
                assertLibraryGeometry()
                captureLayout("library")
            }
            "les commandes de bibliothèque restent près du titre et la pochette, le titre et Lecture/Pause sont regroupés dans le mini-lecteur" -> {
                assertTrue(bounds("library-heading").bottom <= bounds("library-controls").top)
                assertTrue(bounds("library-controls").bottom <= bounds("music-library-list").top)
                val mini = bounds("mini-player")
                val art = assertVisible(ui.onNodeWithTag("mini-art", useUnmergedTree = true), mini)
                val title = assertVisible(ui.onNodeWithTag("mini-title", useUnmergedTree = true), mini)
                assertTrue(art.right - art.left >= 51.dp)
                assertTrue(art.right <= title.left)
                assertTrue(title.right <= assertVisible(ui.onNodeWithContentDescription("Pause"), mini).left)
            }
            "la progression apparaît juste sous la rangée du mini-lecteur" -> {
                val progress = bounds("mini-progress")
                val button = ui.onNodeWithContentDescription("Pause").getUnclippedBoundsInRoot()
                assertTrue(progress.top >= button.bottom && progress.bottom == bounds("mini-player").bottom)
            }
            "la dernière piste est atteignable par défilement, même si les noms longs sont ellipsés" -> {
                val title = titleOf(lastTrack)
                libraryList().performScrollToNode(hasText(title))
                val list = bounds("music-library-list")
                assertVisible(ui.onNodeWithText(title), list)
                assertVisible(ui.onNodeWithContentDescription("Options pour $title"), list)
                assertTrue(list.bottom <= bounds("mini-player").top)
            }
            "l’auditeur ouvre les options de D dans la bibliothèque" -> {
                val action = "Options pour ${titleOf(longTrack)}"
                libraryList().performScrollToNode(hasContentDescription(action))
                ui.onNodeWithContentDescription(action).performClick()
            }
            "les actions du panneau restent accessibles sans chevauchement ni découpe" -> {
                val panel = bounds("track-actions-panel")
                val add = assertVisible(ui.onNodeWithText("Ajouter à la file d’attente"), panel)
                val open = assertVisible(ui.onNodeWithText("Ouvrir la file d’attente"), panel)
                assertTrue(add.bottom <= open.top)
            }
            "l’auditeur ajoute ce morceau à la file d’attente" -> ui.onNodeWithText("Ajouter à la file d’attente").performClick()
            "la confirmation d’ajout et son accès à la file restent visibles au-dessus du mini-lecteur" -> {
                val notice = bounds("queue-notice")
                val message = assertVisible(ui.onNodeWithText("Ajouté à la file d’attente"), notice)
                val open = assertVisible(ui.onNodeWithText("Ouvrir"), notice)
                assertTrue(message.right <= open.left && notice.bottom <= bounds("mini-player").top)
            }
            "le visuel, le titre, la progression, les commandes et l’accès à la file restent accessibles sans chevauchement ni découpe" -> {
                captureLayout("player")
                assertPlayerGeometry()
            }
            "le titre suit le visuel avant la progression et les commandes, sans autre contrôle intercalé" -> {
                val areas = listOf("track-art", "playing-title", "track-progress", "transport").map {
                    ui.onNodeWithTag(it).getUnclippedBoundsInRoot()
                }
                assertTrue(areas.zipWithNext().all { (first, next) -> first.bottom <= next.top })
            }
            "A figure comme morceau en cours et B, C puis D restent atteignables avec leurs poignées de déplacement, sans chevauchement ni découpe" -> assertResponsiveQueue()
            "le morceau en cours reste visuellement distinct des titres à venir" -> {
                assertTrue(bounds("queue-current").bottom <= bounds("up-next").top)
            }
            "l’auditeur ouvre En cours de lecture" -> ui.onNodeWithContentDescription("En cours de lecture").performClick()
            "un visuel carré domine la partie haute, au-dessus du titre et de la progression" -> {
                val art = bounds("track-art")
                val title = bounds("playing-title")
                val progress = bounds("track-progress")
                assertEquals((art.right - art.left).value, (art.bottom - art.top).value, 1f)
                val page = bounds("now-playing")
                val artWidth = (art.right - art.left).value
                val pageWidth = (page.right - page.left).value
                assertTrue(artWidth / pageWidth in .60f.. .80f)
                assertEquals(centerX(page), centerX(art), 1f)
                val transport = bounds("transport")
                assertTrue(art.bottom - art.top > transport.bottom - transport.top)
                assertTrue(art.bottom < title.top && title.bottom < progress.top)
                ui.onNodeWithText(titleOf(anchorName)).assertIsDisplayed()
            }
            "le lecteur affiche Liste de lecture en haut, le titre centré et cinq commandes alignées avec la file en dessous" -> {
                val page = bounds("now-playing")
                val header = assertVisible(ui.onNodeWithText("Liste de lecture"), page)
                assertEquals(centerX(page), centerX(header), 1f)
                assertTrue(header.bottom <= bounds("track-art").top)
                assertPlayerGeometry()
                assertNoExtraControls()
            }
            "l’auditeur ouvre la file depuis cet accès" -> ui.onNodeWithContentDescription("Ouvrir la file d’attente").performClick()
            "A figure au-dessus des titres à venir et B puis C ont chacun une poignée de déplacement à droite" -> {
                val list = bounds("up-next")
                ui.onNodeWithContentDescription("Morceau en cours : ${titleOf(anchorName)}").assertIsDisplayed()
                assertTrue(bounds("queue-current").bottom <= list.top)
                val titles = listOf("B", "C").map { title ->
                    val name = ui.onNodeWithText(title).assertIsDisplayed().getUnclippedBoundsInRoot()
                    val handle = ui.onNodeWithContentDescription("Déplacer $title").assertIsDisplayed().getUnclippedBoundsInRoot()
                    assertTrue(handle.left >= name.right && centerX(handle) > centerX(list))
                    name.top
                }
                assertTrue(titles[0] < titles[1])
            }
            "la file ne propose pas les commandes Aléatoire et Répéter" -> {
                for (label in listOf("Aléatoire", "Répéter")) {
                    ui.onAllNodes(hasText(label, substring = true) or hasContentDescription(label, substring = true))
                        .assertCountEquals(0)
                }
            }
            "ni le lecteur ni la file ne proposent minuteur, paroles, recommandations, partage, diffusion ou enregistrement de playlist" -> {
                assertNoExtraControls()
                verifyQueuePanelGestures()
            }
            else -> error("Unknown step: $text")
        }
    }

    private data class PhoneProfile(val width: Int, val height: Int, val landscape: Boolean, val font: Float) {
        companion object {
            private val sentence = Regex("le téléphone affiche (\\d+) par (\\d+) dp en (portrait|paysage) avec un texte à (\\d+) %")
            fun parse(text: String): PhoneProfile? = sentence.matchEntire(text)?.destructured?.let { (w, h, orientation, font) ->
                PhoneProfile(w.toInt(), h.toInt(), orientation == "paysage", font.toInt() / 100f)
            }
        }
    }

    private fun configurePhone(profile: PhoneProfile): () -> Unit {
        val size = shell("wm size").lineSequence().last { it.isNotBlank() }
        val density = shell("wm density").lineSequence().last { it.isNotBlank() }
        val rotation = shell("wm user-rotation").trim()
        val font = shell("settings get system font_scale").trim()
        val restore: () -> Unit = {
            shell("wm size ${size.substringAfter(": ").trim().takeIf { size.startsWith("Override") } ?: "reset"}")
            shell("wm density ${density.substringAfter(": ").trim().takeIf { density.startsWith("Override") } ?: "reset"}")
            shell("wm user-rotation $rotation")
            shell(if (font == "null") "settings delete system font_scale" else "settings put system font_scale $font")
        }
        try {
            val short = minOf(profile.width, profile.height)
            val long = maxOf(profile.width, profile.height)
            shell("wm density 160")
            shell("wm size ${short}x$long")
            shell("wm user-rotation lock ${if (profile.landscape) 1 else 0}")
            shell("settings put system font_scale ${profile.font}")
            assertPhone(profile)
            return restore
        } catch (failure: Throwable) {
            restore()
            throw failure
        }
    }

    @Suppress("DEPRECATION")
    private fun effectivePhone() = ui.runOnIdle {
        val config = ui.activity.resources.configuration
        val size = Point()
        ui.activity.display?.getRealSize(size)
        PhoneProfile(size.x, size.y, config.orientation == Configuration.ORIENTATION_LANDSCAPE,
            config.fontScale) to config.densityDpi
    }

    private fun matchesPhone(profile: PhoneProfile) = effectivePhone() == (profile to 160)

    private fun assertPhone(profile: PhoneProfile) {
        try {
            ui.waitUntil(10_000) { matchesPhone(profile) }
        } catch (failure: ComposeTimeoutException) {
            throw AssertionError("Expected $profile at 160 dpi; observed ${effectivePhone()}; " +
                "wm size: ${shell("wm size").trim()}; rotation: ${shell("wm user-rotation").trim()}", failure)
        }
    }

    private fun prepareResponsiveLibrary() {
        fixture("Layout-Playback.mp3", "Music", anchorName)
        (listOf("B.mp3", "C.mp3", longTrack, lastTrack) + (1..18).map { "Extra-$it.mp3" }).forEach {
            fixture("Piste-MP3.mp3", "Music", it)
        }
    }

    private fun captureLayout(screen: String) {
        if (InstrumentationRegistry.getArguments().getString("musicLayoutScreenshots") != "true") return
        ui.waitForIdle()
        val image = checkNotNull(automation.takeScreenshot())
        val filename = "music-${phone.width}x${phone.height}-${(phone.font * 100).toInt()}-$screen.png"
        instrumentation.targetContext.cacheDir.resolve(filename).outputStream().use {
            check(image.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
        }
        image.recycle()
    }

    private fun libraryList() = ui.onNodeWithTag("music-library-list")

    private fun assertVisible(node: SemanticsNodeInteraction, area: DpRect): DpRect {
        val rect = node.assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("$rect must be inside $area", rect.top >= area.top - 1.dp && rect.bottom <= area.bottom + 1.dp &&
            rect.left >= area.left - 1.dp && rect.right <= area.right + 1.dp && rect.left < rect.right && rect.top < rect.bottom)
        val clipped = node.getBoundsInRoot()
        assertTrue("$rect is clipped to $clipped", clipped.right - clipped.left >= rect.right - rect.left - 1.dp &&
            clipped.bottom - clipped.top >= rect.bottom - rect.top - 1.dp)
        return rect
    }

    private fun assertLibraryGeometry() {
        val page = ui.onRoot().getUnclippedBoundsInRoot()
        val heading = bounds("library-heading")
        assertVisible(ui.onNodeWithText("Musiques"), heading)
        val row = bounds("library-controls")
        assertTrue(heading.bottom <= row.top)
        val summary = assertVisible(ui.onNodeWithTag("library-summary"), row)
        val queue = assertVisible(ui.onNodeWithContentDescription("Ouvrir la file d’attente"), row)
        val sort = assertVisible(ui.onNodeWithContentDescription("Trier les titres"), row)
        assertTrue(summary.right <= sort.left && sort.right <= queue.left)
        ui.onNodeWithContentDescription("Aléatoire : non").assertDoesNotExist()
        ui.onNodeWithContentDescription("Mettre les fichiers locaux en pause").assertDoesNotExist()
        assertVisible(ui.onNodeWithTag("mini-player"), page)
        assertVisible(ui.onNodeWithContentDescription("En cours de lecture"), bounds("mini-player"))
    }

    private fun assertPlayerGeometry() {
        val page = bounds("now-playing")
        listOf("track-art", "playing-title", "track-progress", "transport").forEach { tag ->
            assertVisible(revealPlayerNode(hasTestTag(tag)), page)
        }
        val title = ui.onNodeWithTag("playing-title").getUnclippedBoundsInRoot()
        val art = ui.onNodeWithTag("track-art").getUnclippedBoundsInRoot()
        val progress = ui.onNodeWithTag("track-progress").getUnclippedBoundsInRoot()
        assertEquals(centerX(page), centerX(title), 1f)
        assertTrue(bounds("player-heading").top - page.top >= 15.dp)
        assertTrue(title.top - art.bottom >= 23.dp)
        assertTrue(progress.top - title.bottom >= 19.dp)
        val transport = bounds("transport")
        val playing = hasContentDescription("Pause") or hasContentDescription("Lecture")
        val controls = listOf(hasContentDescription("Répéter : Jouer le titre suivant"), hasContentDescription("Titre précédent"),
            playing, hasContentDescription("Titre suivant"), hasContentDescription("Aléatoire : non"))
            .map { assertVisible(ui.onNode(it), transport) }
        assertEquals(centerX(transport), centerX(controls[2]), 1f)
        assertTrue(controls.zipWithNext().all { (first, next) -> first.right <= next.left })
        controls.forEach { control ->
            assertEquals((transport.top + transport.bottom).value / 2, (control.top + control.bottom).value / 2, 1f)
            assertTrue(control.right - control.left >= 47.dp)
        }
        val queueRow = assertVisible(revealPlayerNode(hasTestTag("full-player-queue-row")), page)
        val queue = hasContentDescription("Ouvrir la file d’attente") and hasAnyAncestor(hasTestTag("full-player-queue"))
        assertEquals(queueRow.right.value, assertVisible(ui.onNode(queue), queueRow).right.value, 1f)
        val transportBounds = ui.onNodeWithTag("transport").getUnclippedBoundsInRoot()
        val progressAfterScroll = ui.onNodeWithTag("track-progress").getUnclippedBoundsInRoot()
        assertTrue(transportBounds.top - progressAfterScroll.bottom in 11.dp..29.dp)
        assertTrue(queueRow.top - transportBounds.bottom in 11.dp..29.dp)
    }

    private fun revealPlayerNode(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        val node = ui.onNode(matcher)
        if (ui.onAllNodes(matcher and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            node.performScrollTo()
        }
        return node
    }

    private fun assertResponsiveQueue() {
        val panel = bounds("queue-panel")
        assertVisible(ui.onNodeWithContentDescription("Morceau en cours : ${titleOf(anchorName)}"), panel)
        val list = ui.onNodeWithTag("up-next")
        listOf("B", "C", titleOf(longTrack)).forEachIndexed { index, title ->
            list.performScrollToIndex(index)
            val area = bounds("up-next")
            val name = assertVisible(ui.onNodeWithText(title), area)
            val handle = assertVisible(ui.onNodeWithContentDescription("Déplacer $title"), area)
            assertTrue(name.right <= handle.left)
        }
    }

    private fun verifyQueuePanelGestures() {
        val start = bounds("queue-panel").top
        val grip = ui.onNodeWithContentDescription("Poignée du panneau")
        grip.performTouchInput { swipe(center, center.copy(y = center.y - 100.dp.toPx()), 350) }
        assertTrue(bounds("queue-panel").top < start)
        grip.performTouchInput { swipe(center, center.copy(y = center.y + 100.dp.toPx()), 350) }
        assertEquals(start, bounds("queue-panel").top)
        grip.performTouchInput { swipe(center, center.copy(y = center.y + 100.dp.toPx()), 350) }
        ui.onNodeWithTag("queue-panel").assertDoesNotExist()
        ui.onNodeWithTag("now-playing").assertIsDisplayed()
        ui.onNodeWithTag("track-art").performTouchInput { swipe(center, center.copy(y = center.y + 120.dp.toPx()), 350) }
        ui.onNodeWithTag("now-playing").assertDoesNotExist()
        ui.onNodeWithContentDescription("En cours de lecture").assertIsDisplayed()
    }

    private fun centerX(rect: androidx.compose.ui.unit.DpRect) = (rect.left.value + rect.right.value) / 2f

    private fun bounds(tag: String) = bounds(tag, useUnmergedTree = false)

    private fun bounds(tag: String, useUnmergedTree: Boolean) =
        ui.onNodeWithTag(tag, useUnmergedTree = useUnmergedTree).assertIsDisplayed().getUnclippedBoundsInRoot()

    private fun assertNoExtraControls() {
        for (label in listOf("minuteur", "paroles", "recommandations", "partage", "diffusion", "enregistrer la playlist")) {
            ui.onAllNodes(hasText(label, substring = true, ignoreCase = true) or
                hasContentDescription(label, substring = true, ignoreCase = true)).assertCountEquals(0)
        }
    }

    private fun prepareOrder(last: Boolean = false) {
        anchorName = if (last) "Z.mp3" else "A.mp3"
        listOf(anchorName, "B.mp3", "C.mp3", "D.mp3").forEach { fixture("Piste-MP3.mp3", "Music", it) }
        openList()
        val expected = if (last) listOf("B.mp3", "C.mp3", "D.mp3", anchorName) else listOf(anchorName, "B.mp3", "C.mp3", "D.mp3")
        val rows = expected.map { hasText(titleOf(it)) and hasAnyAncestor(hasTestTag("music-library-list")) }
        ui.waitUntil(7_000) { rows.all { ui.onAllNodes(it).fetchSemanticsNodes().size == 1 } }
        val positions = rows.map { ui.onNode(it).getUnclippedBoundsInRoot().top }
        assertTrue(positions.zipWithNext().all { (first, next) -> first < next })
    }

    private fun addToQueue(vararg titles: String) = titles.forEach { title ->
        val action = "Options pour ${titleOf(title)}"
        if (::phone.isInitialized) libraryList().performScrollToNode(hasContentDescription(action))
        ui.onNodeWithContentDescription(action).performClick()
        ui.onNodeWithTag("track-actions-panel").assertIsDisplayed()
        ui.onNodeWithText("Ajouter à la file d’attente").performClick()
        ui.onNodeWithTag("track-actions-panel").assertDoesNotExist()
    }

    private fun withPlayer(assertControls: () -> Unit) {
        ui.onNodeWithContentDescription("En cours de lecture").performClick()
        assertControls()
        revealPlayerNode(hasContentDescription("Bibliothèque")).performClick()
    }

    private fun repeatControl(label: String) = ui.onNodeWithContentDescription("Répéter : $label")

    private fun selectMode(from: String, to: String) {
        ui.onNodeWithContentDescription("En cours de lecture").performClick()
        val modes = listOf("Jouer le titre suivant", "Répéter la même chanson")
        var index = modes.indexOf(from)
        repeat((modes.indexOf(to) - index + modes.size) % modes.size) {
            repeatControl(modes[index]).performClick()
            index = (index + 1) % modes.size
            repeatControl(modes[index]).assertIsDisplayed()
        }
        repeatControl(to).assertIsDisplayed()
        ui.onNodeWithContentDescription("Bibliothèque").performClick()
    }

    private fun verifyQueue(title: String?) {
        val musicMiniPlayer = hasContentDescription("En cours de lecture") and hasAnyAncestor(hasTestTag("mini-player"))
        val fromPlayer = ui.onAllNodes(musicMiniPlayer).fetchSemanticsNodes().isNotEmpty()
        if (fromPlayer) ui.onNode(musicMiniPlayer).performClick()
        ui.onNodeWithContentDescription("Ouvrir la file d’attente").performClick()
        if (title == null) ui.onNodeWithText("File vide").assertIsDisplayed()
        else ui.onNodeWithText(titleOf(title)).assertIsDisplayed()
        if (fromPlayer) {
            ui.onNodeWithContentDescription("Retour au lecteur").performClick()
            ui.onNodeWithContentDescription("Bibliothèque").performClick()
        } else ui.onNodeWithContentDescription("Bibliothèque").performClick()
    }

    private fun advance(): String {
        // Accelerate the fixture, but still let Media3 emit its actual end-of-media event.
        ui.waitUntil(5_000) { read { isPlaying && duration > 2_000 } }
        read { seekTo(duration - 350) }
        ui.waitUntil(6_000) { read { isPlaying && currentPosition in 0..1_000 } }
        return read { currentMediaItem?.localConfiguration?.uri?.lastPathSegment.orEmpty().substringAfterLast('/') }
    }

    private fun assertQueueOrder(first: String, second: String) {
        val upcoming = hasAnyAncestor(hasTestTag("up-next"))
        val firstNode = ui.onNode(upcoming and hasText(first)).assertIsDisplayed()
        val secondNode = ui.onNode(upcoming and hasText(second)).assertIsDisplayed()
        assertTrue(firstNode.getUnclippedBoundsInRoot().top < secondNode.getUnclippedBoundsInRoot().top)
        ui.onNode(upcoming and hasText("A")).assertDoesNotExist()
        ui.onNode(upcoming and hasText("D")).assertDoesNotExist()
        ui.onNode(hasContentDescription("Morceau en cours : A")).assertIsDisplayed()
        ui.onAllNodes(upcoming and hasContentDescription("Déplacer", substring = true)).assertCountEquals(2)
        assertTrue(read { !interrupted && isPlaying && currentPosition >= queueStartPosition &&
            currentMediaItem?.localConfiguration?.uri.toString().endsWith("A.mp3") })
    }

    private fun waitForAudio() {
        ui.waitUntil(9_000) { read { isPlaying && currentPosition >= 500 && (audioDecoderCounters?.renderedOutputBufferCount ?: 0) > 0 } }
    }

    private fun <T> read(action: androidx.media3.exoplayer.ExoPlayer.() -> T): T = ui.runOnIdle { ui.activity.player.action() }

    private fun openList() {
        closeBookReaderIfOpen()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithTag("flow-tab-music").performClick()
        val choose = ui.onAllNodesWithText("Choisir Music/").fetchSemanticsNodes().isNotEmpty()
        if (choose) {
            ui.onNodeWithText("Choisir Music/").performClick()
            clickSystem("Use this folder")
            clickSystem("Allow")
        }
    }

    private fun selectAndPlay(file: String, verifyMiniPlayer: Boolean = false) {
        openList()
        ui.waitUntil(7_000) { ui.onAllNodesWithText(titleOf(file)).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(titleOf(file)).performClick()
        if (verifyMiniPlayer) {
            ui.waitUntil(9_000) { read { isPlaying } }
            ui.onNodeWithTag("mini-player").assertIsDisplayed()
        }
        ui.waitUntil(9_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(read { isPlaying })
        selected = file
    }

    private fun audiobookChapterNodes() = nodesWithTestTagPrefix("book-chapter-")

    private fun nodesWithTestTagPrefix(prefix: String) = ui.onAllNodes(SemanticsMatcher("test tag starts with $prefix") { node ->
        node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }.startsWith(prefix)
    }, useUnmergedTree = true)

    private fun systemTextVisible(label: String): Boolean = automation.rootInActiveWindow
        ?.findAccessibilityNodeInfosByText(label).orEmpty().any { it.text?.toString()?.equals(label, ignoreCase = true) == true }

    private fun clickSystem(label: String) {
        val deadline = SystemClock.uptimeMillis() + 8_000
        do {
            val nodes = automation.rootInActiveWindow?.findAccessibilityNodeInfosByText(label).orEmpty()
            for (node in nodes) if (node.text?.toString()?.equals(label, ignoreCase = true) == true && click(node)) return
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < deadline)
        error("Android document picker control not found: $label")
    }

    private fun click(node: AccessibilityNodeInfo): Boolean =
        node.performAction(AccessibilityNodeInfo.ACTION_CLICK) || (node.parent?.let(::click) == true)

    private fun fixture(asset: String, dir: String, name: String = asset) {
        val root = "/sdcard/$dir"
        val target = "$root/$name"
        require(Regex("/sdcard/(Music|Download|Audiobooks)(/[\\p{L}\\p{N} ._-]+)*").matches(target))
        shell("mkdir -p ${shellQuote(root)}")
        assertFalse("Fixture already present: $target", shell("ls -1 ${shellQuote(root)}").lineSequence().any { it == name })
        installed += target
        val staged = "/data/local/tmp/flow-fixture-${java.util.UUID.randomUUID()}"
        val (stdout, stdin) = automation.executeShellCommandRw("tee $staged")
        val expectedBytes = instrumentation.context.assets.open(asset).use { it.readBytes() }
        val actualBytes = ParcelFileDescriptor.AutoCloseInputStream(stdout).use { output ->
            val writer = java.util.concurrent.FutureTask {
                ParcelFileDescriptor.AutoCloseOutputStream(stdin).use { it.write(expectedBytes) }
            }
            Thread(writer, "music-fixture-writer").start()
            output.readBytes().also { writer.get() }
        }
        try {
            assertArrayEquals(expectedBytes, actualBytes)
            shell("mv $staged ${shellQuote(target)}")
            assertEquals(expectedBytes.size.toString(), shell("stat -c %s ${shellQuote(target)}").trim())
        } finally {
            shell("rm -f -- $staged")
        }
    }

    private fun shellQuote(value: String) = "'${value.replace("'", "'\\''")}'"

    private fun launcher(packageName: String) = shell("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p $packageName")
    private fun shell(command: String): String {
        // UiAutomation splits the outer command into argv; let sh parse paths and operators from stdin.
        val (stdout, stdin) = automation.executeShellCommandRw("sh")
        return ParcelFileDescriptor.AutoCloseInputStream(stdout).bufferedReader().use { output ->
            ParcelFileDescriptor.AutoCloseOutputStream(stdin).bufferedWriter().use { it.appendLine(command) }
            output.readText()
        }
    }

    private companion object {
        val audioFiles = setOf("Piste-MP3.mp3", "Piste-M4A.m4a", "Piste-FLAC.flac", "Piste-Vorbis.ogg", "Piste-Opus.opus", "Piste-WAV.wav", "Piste-AAC.mp4")
        val videoFiles = setOf("Clip-MP4.mp4", "Clip-Ogg.ogv")
    }
}
