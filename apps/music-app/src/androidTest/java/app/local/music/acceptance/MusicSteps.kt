package app.local.music.acceptance

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Point
import android.media.MediaScannerConnection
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
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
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
        val restore = if (id == "MUSIC-001-S12") {
            phone = steps.mapNotNull { PhoneProfile.parse(it.second) }.single()
            configurePhone(phone)
        } else null
        try {
            steps.forEach { (keyword, text) ->
                try { step(text) } catch (e: AssertionError) { throw AssertionError("$id $keyword $text", e) }
            }
        } finally {
            try { installed.forEach { shell("rm -f -- $it") } }
            finally { restore?.invoke() }
        }
    }

    private fun step(text: String) {
        PhoneProfile.parse(text)?.let { assertPhone(it); return }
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

    private fun bounds(tag: String) = ui.onNodeWithTag(tag).assertIsDisplayed().getUnclippedBoundsInRoot()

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
        ui.onNodeWithContentDescription("En cours de lecture").performClick()
        ui.onNodeWithContentDescription("Ouvrir la file d’attente").performClick()
        if (title == null) ui.onNodeWithText("File vide").assertIsDisplayed()
        else ui.onNodeWithText(titleOf(title)).assertIsDisplayed()
        ui.onNodeWithContentDescription("Retour au lecteur").performClick()
        ui.onNodeWithContentDescription("Bibliothèque").performClick()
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
        ui.activityRule.scenario.recreate()
        val choose = ui.onAllNodesWithText("Choisir Music/").fetchSemanticsNodes().isNotEmpty()
        if (choose) {
            ui.onNodeWithText("Choisir Music/").performClick()
            clickSystem("Use this folder")
            clickSystem("Allow")
        }
    }

    private fun selectAndPlay(file: String) {
        openList()
        ui.waitUntil(7_000) { ui.onAllNodesWithText(titleOf(file)).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(titleOf(file)).performClick()
        ui.waitUntil(9_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(read { isPlaying })
        selected = file
    }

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
        require(Regex("/sdcard/(Music|Download)(/[\\w.-]+){1,2}").matches(target))
        shell("mkdir -p $root")
        assertFalse("Fixture already present: $target", shell("ls -1 $root").lineSequence().any { it == name })
        installed += target
        val (stdout, stdin) = automation.executeShellCommandRw("tee $target")
        val expectedBytes = instrumentation.context.assets.open(asset).use { it.readBytes() }
        val actualBytes = ParcelFileDescriptor.AutoCloseInputStream(stdout).use { output ->
            val writer = java.util.concurrent.FutureTask {
                ParcelFileDescriptor.AutoCloseOutputStream(stdin).use { it.write(expectedBytes) }
            }
            Thread(writer, "music-fixture-writer").start()
            output.readBytes().also { writer.get() }
        }
        assertArrayEquals(expectedBytes, actualBytes)
        assertEquals(expectedBytes.size.toString(), shell("stat -c %s $target").trim())
    }

    private fun launcher(packageName: String) = shell("cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p $packageName")
    private fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command))
        .bufferedReader().use { it.readText() }

    private companion object {
        val audioFiles = setOf("Piste-MP3.mp3", "Piste-M4A.m4a", "Piste-FLAC.flac", "Piste-Vorbis.ogg", "Piste-Opus.opus", "Piste-WAV.wav", "Piste-AAC.mp4")
        val videoFiles = setOf("Clip-MP4.mp4", "Clip-Ogg.ogv")
    }
}
