package app.local.audiobook.acceptance

import android.content.ContentResolver
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import app.local.audiobook.AudiobookApp
import app.local.audiobook.BookCatalog
import app.local.audiobook.MainActivity
import app.local.audiobook.PlaybackService
import app.suite.design.SuiteTheme
import org.junit.Assert.*
import org.junit.Rule

/** Development Gherkin adapter. All actions hit the rendered UI; fixtures live in the test APK. */
open class AudiobookSteps {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val resolver: ContentResolver get() = instrumentation.context.contentResolver
    private val fixtureControl = android.net.Uri.parse("content://app.local.audiobook.fixturecontrol")
    private data class Definition(val pattern: Regex, val action: (MatchResult) -> Unit)
    private val definitions = mutableListOf<Definition>()
    private fun step(pattern: String, action: (MatchResult) -> Unit) { definitions += Definition(Regex(pattern), action) }
    protected fun tag(value: String) = ui.onNodeWithTag(value, useUnmergedTree = true)
    private fun multiplier(value: Float) = hasText(app.local.audiobook.formatSpeed(value)) and hasTestTag("speed-label")

    private fun selectSpeed(index: Int) {
        tag("speed-label-adjuster").performClick()
        tag("speed-label-popup-list").performScrollToIndex(index)
        tag("speed-label-popup-item-$index").performClick()
    }

    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        require(id.matches(Regex("AUDIOBOOK-001-S(0[1-9]|1[0-9])"))) { "Unknown scenario: $id" }
        resetFixture()
        backgroundMode = false
        registerLibrarySteps()
        registerPlaybackSteps()
        registerProgressSteps()
        registerBackgroundSteps()
        var phase = "Given"
        try {
            steps.forEach { (keyword, text) ->
                if (keyword != "And") phase = keyword
                val qualified = "$phase $text"
                val matches = definitions.mapNotNull { definition -> definition.pattern.matchEntire(qualified)?.let { definition to it } }
                check(matches.size == 1) { "$id: expected exactly one handler for '$qualified', found ${matches.size}" }
                try { matches.single().let { (definition, match) -> definition.action(match) } }
                catch (failure: Throwable) { throw AssertionError("$id: $qualified", failure) }
            }
        } finally {
            if (backgroundMode) {
                shell("input keyevent KEYCODE_WAKEUP")
                android.os.SystemClock.sleep(400)
                unlockTestScreen()
                shell("cmd statusbar collapse")
            }
        }
    }

    private fun setFixtureHidden(hidden: Boolean) {
        // External fixture state only; the app still imports through Android's public picker.
        resolver.call(fixtureControl, "setUnavailable", "Voyage.m4a", Bundle().apply { putBoolean("hidden", hidden) })
    }

    protected fun resetFixture() {
        // Dedicated test device only; never run development acceptance on the owner's AVD.
        val avd = instrumentation.uiAutomation.executeShellCommand("getprop ro.boot.qemu.avd_name")
            .use { fd -> android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().readText().trim() }
        check(avd == "monorepo-001-test") { "Refusing to alter non-test AVD: '$avd'" }
        shell("input keyevent KEYCODE_WAKEUP")
        android.os.SystemClock.sleep(400)
        unlockTestScreen()
        shell("cmd statusbar collapse")
        ui.waitUntil(5_000) { instrumentation.uiAutomation.rootInActiveWindow?.packageName?.toString() != "com.android.systemui" }
        ui.activity.stopService(android.content.Intent(ui.activity, PlaybackService::class.java))
        ui.waitUntil(5_000) { PlaybackService.activeBook.value == null }
        ui.activity.getSharedPreferences("library", 0).edit().clear().commit()
        setFixtureHidden(false)
        ui.activityRule.scenario.onActivity { it.setContent { SuiteTheme { AudiobookApp() } } }
        ui.waitForIdle()
        tag("add-file").assertIsDisplayed()
    }

    private fun find(text: String): AccessibilityNodeInfo? {
        val root = instrumentation.uiAutomation.rootInActiveWindow ?: return null
        return root.findAccessibilityNodeInfosByText(text).firstOrNull { it.text?.toString() == text || it.contentDescription?.toString() == text }
    }
    private fun clickable(text: String): AccessibilityNodeInfo? {
        val root = instrumentation.uiAutomation.rootInActiveWindow ?: return null
        return root.findAccessibilityNodeInfosByText(text).asSequence()
            .filter { it.text?.toString() == text || it.contentDescription?.toString() == text }
            .mapNotNull { node ->
                var target: AccessibilityNodeInfo? = node
                while (target != null && !target.isClickable) target = target.parent
                target
            }.firstOrNull()
    }
    private fun visibleAccessibilityTexts(): List<String> {
        val found = mutableListOf<String>()
        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null || found.size >= 80) return
            node.text?.toString()?.takeIf(String::isNotBlank)?.let(found::add)
            node.contentDescription?.toString()?.takeIf(String::isNotBlank)?.let(found::add)
            for (index in 0 until node.childCount) walk(node.getChild(index))
        }
        walk(instrumentation.uiAutomation.rootInActiveWindow)
        return found
    }
    private fun click(text: String) {
        var target: AccessibilityNodeInfo? = null
        try { ui.waitUntil(10_000) { clickable(text)?.also { target = it } != null } }
        catch (failure: Throwable) { throw AssertionError("Missing clickable '$text'; visible: ${visibleAccessibilityTexts()}", failure) }
        val button = requireNotNull(target)
        if (instrumentation.uiAutomation.rootInActiveWindow?.packageName?.toString() == "com.android.systemui" &&
            ui.activity.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked) {
            // Keyguard media buttons can expose ACTION_CLICK without dispatching it; send a real touch to their bounds.
            val bounds = android.graphics.Rect()
            button.getBoundsInScreen(bounds)
            check(!bounds.isEmpty) { "No touch bounds for $text" }
            injectTap(bounds.centerX().toFloat(), bounds.centerY().toFloat())
        } else check(button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) { "Picker click rejected: $text" }
    }
    protected fun chooseLibraryRootFixture() {
        tag("library-settings").performClick()
        tag("choose-library-folder").performClick()
        ui.waitUntil(10_000) { instrumentation.uiAutomation.rootInActiveWindow?.packageName?.toString() == "com.android.documentsui" }
        if (find("Files in Audiobook fixtures") == null) {
            click("Show roots")
            click("Audiobook fixtures")
        }
        click("USE THIS FOLDER")
        click("ALLOW")
    }

    private fun chooseFixture(name: String, folder: Boolean = false) {
        tag(if (folder) "add-folder" else "add-file").performClick()
        ui.waitUntil(10_000) { instrumentation.uiAutomation.rootInActiveWindow?.packageName?.toString() == "com.android.documentsui" }
        if (find("Files in Audiobook fixtures") == null) {
            click("Show roots")
            click("Audiobook fixtures")
        }
        if (folder) {
            click(name)
            click("USE THIS FOLDER")
            click("ALLOW")
        } else click(name)
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("book-${if (name == "Atlas.mp3") "Atlas" else name}", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun bookCount(): Int = ui.onAllNodes(SemanticsMatcher("book entry") {
        it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }
            .let { tag -> tag.startsWith("book-") && tag != "book-cover" }
    }, useUnmergedTree = true).fetchSemanticsNodes().size

    protected fun prepareFixtureFile(name: String) {
        resetFixture()
        chooseFixture(name)
    }
    protected fun prepareFixtureFolder(name: String) {
        resetFixture()
        chooseFixture(name, folder = true)
    }

    private fun pauseAtMinute(name: String, skips: Int = 4) {
        chooseFixture(name)
        tag("book-${if (name == "Atlas.mp3") "Atlas" else name}").performClick()
        tag("play-pause").performClick()
        ui.waitUntil(10_000) { PlaybackService.activeBook.value != null && PlaybackService.playing.value }
        tag("play-pause").performClick()
        ui.waitUntil(10_000) { !PlaybackService.playing.value }
        repeat(skips) { n ->
            tag("forward").performClick()
            ui.waitUntil(10_000) { PlaybackService.elapsed.value >= (n + 1) * 15_000L }
        }
        tag("elapsed").assertTextEquals(app.local.audiobook.formatDuration(skips * 15_000L))
    }

    private fun registerLibrarySteps() {
        step("Given the audiobook app is installed") { tag("add-file").assertIsDisplayed() }
        step("When the listener opens the Android app drawer") {
            shell("input keyevent KEYCODE_HOME")
            ui.waitUntil(5_000) {
                instrumentation.uiAutomation.rootInActiveWindow?.packageName?.toString() == "com.android.launcher3"
            }
            // Framework display metrics include the entire launcher rather than an app content inset.
            val display = android.graphics.Point()
            @Suppress("DEPRECATION")
            ui.activity.windowManager.defaultDisplay.getRealSize(display)
            // Swipe through the lower workspace, above the system navigation area.
            val x = display.x / 2
            val swipe = "input swipe $x ${display.y * 4 / 5} $x ${display.y / 5} 350"
            // Launcher can report focus before the Home transition accepts gestures.
            instrumentation.uiAutomation.waitForIdle(500, 5_000)
            shell(swipe)
            val automation = instrumentation.uiAutomation
            val serviceInfo = automation.serviceInfo
            val originalFlags = serviceInfo.flags
            serviceInfo.flags = originalFlags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            automation.serviceInfo = serviceInfo
            try {
                ui.waitUntil(5_000) {
                    automation.rootInActiveWindow
                        ?.findAccessibilityNodeInfosByViewId("com.android.launcher3:id/apps_list_view")
                        ?.any { it.isVisibleToUser } == true
                }
            } catch (failure: androidx.compose.ui.test.ComposeTimeoutException) {
                throw AssertionError("Launcher3 app drawer did not open after '$swipe' on $display: ${visibleAccessibilityTexts()}", failure)
            } finally {
                serviceInfo.flags = originalFlags
                automation.serviceInfo = serviceInfo
            }
        }
        step("Then the app is listed as Audiobooks with a book icon") {
            ui.waitUntil(5_000) { clickable("Audiobooks") != null }
            // Verify the exact packaged artwork for this entry; launcher rendering is public QA.
            val activity = ui.activity
            val launchIntent = requireNotNull(activity.packageManager.getLaunchIntentForPackage(activity.packageName))
            @Suppress("DEPRECATION")
            val launcherEntry = activity.packageManager.getActivityInfo(requireNotNull(launchIntent.component), 0)
            assertEquals("Audiobooks", launcherEntry.loadLabel(activity.packageManager).toString())
            assertEquals(app.local.audiobook.R.mipmap.ic_audiobooks_launcher, launcherEntry.iconResource)
            val icon = launcherEntry.loadIcon(activity.packageManager) as android.graphics.drawable.AdaptiveIconDrawable
            val expected = activity.getDrawable(app.local.audiobook.R.drawable.ic_audiobooks_book)!!
            fun raster(drawable: android.graphics.drawable.Drawable): android.graphics.Bitmap {
                val bitmap = android.graphics.Bitmap.createBitmap(108, 108, android.graphics.Bitmap.Config.ARGB_8888)
                drawable.setBounds(0, 0, 108, 108)
                drawable.draw(android.graphics.Canvas(bitmap))
                return bitmap
            }
            assertTrue("Launcher foreground must match the packaged book", raster(expected).sameAs(raster(icon.foreground)))
        }
        step("When the listener opens Audiobooks from that entry") { click("Audiobooks") }
        step("Then the audiobook library is displayed") {
            tag("add-file").assertIsDisplayed()
            ui.onNodeWithText("Bibliothèque").assertIsDisplayed()
        }
        step("Given the local file Atlas.mp3 has title Atlas, author Alice Martin, cover art and a duration of 02:00:00") {
            assertEquals(0, bookCount())
            assertNotNull(instrumentation.context.assets.open("Atlas.mp3").use { it.read() })
        }
        step("Given the local file Voyage.m4a contains playable audio but no title, author or cover art") {
            assertEquals(0, bookCount())
            assertNotNull(instrumentation.context.assets.open("Voyage.m4a").use { it.read() })
        }
        step("Given the local folder Récit contains playable 01.mp3, 02.m4a and 03.mp3 files without bibliographic information") {
            assertEquals(0, bookCount())
            assertEquals(listOf("01.mp3", "02.m4a", "03.mp3", "cover.txt", "subfolder"),
                instrumentation.context.assets.list("Récit")?.sorted())
        }
        step("Given the folder also contains cover.txt and a subfolder containing 04.mp3") {
            assertNotNull(instrumentation.context.assets.open("Récit/subfolder/04.mp3").use { it.read() })
        }
        step("Given Voyage.m4a is in the library and its saved position is 00:01:00") {
            pauseAtMinute("Voyage.m4a")
            tag("back-to-library").performClick()
        }
        step("When the listener adds Atlas.mp3 to the library") { chooseFixture("Atlas.mp3") }
        step("When the listener adds Voyage.m4a to the library") { chooseFixture("Voyage.m4a") }
        step("When the listener adds the folder Récit to the library") { chooseFixture("Récit", folder = true) }
        step("When the listener moves Voyage.m4a away using the device file manager") {
            // Development-only fixture simulates a file moved outside the app; external QA uses the real file manager.
            setFixtureHidden(true)
        }
        step("When the listener reopens the library") { ui.activityRule.scenario.onActivity { it.setContent { SuiteTheme { AudiobookApp() } } } }
        step("Then the library contains one book titled (Atlas|Voyage.m4a|Récit)") {
            val title = it.groupValues[1]
            ui.waitUntil(10_000) { ui.onAllNodesWithTag("book-$title", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            assertEquals(1, bookCount())
            tag("book-$title").assertIsDisplayed()
        }
        step("Then that book displays Alice Martin, its cover art and a duration of 02:00:00") {
            ui.onNodeWithText("Alice Martin").assertIsDisplayed()
            ui.onNodeWithText("02:00:00").assertIsDisplayed()
            ui.waitUntil(10_000) { ui.onAllNodesWithTag("book-cover", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            tag("book-cover").assertIsDisplayed()
        }
        step("Then that book displays Auteur inconnu and a generic cover") {
            ui.onNodeWithText("Auteur inconnu").assertIsDisplayed()
            tag("generic-cover").assertIsDisplayed()
        }
        step("Then its chapter list contains 01.mp3, 02.m4a and 03.mp3 in that order") {
            tag("book-Récit").performClick()
            tag("open-chapters").performClick()
            val chapters = listOf("01.mp3", "02.m4a", "03.mp3").mapIndexed { index, name ->
                val row = tag("chapter-$index")
                ui.onNode(hasText(name) and hasAnyAncestor(hasTestTag("chapter-$index")), useUnmergedTree = true)
                    .assertExists()
                row.fetchSemanticsNode().positionInRoot
            }
            assertTrue(chapters.zipWithNext().all { (first, next) -> first.y < next.y && first.x == next.x })
            tag("chapter-list").performScrollToIndex(2)
            tag("chapter-2").assertIsDisplayed()
        }
        step("Then neither cover.txt nor the subfolder track appears in its chapter list") {
            ui.onNodeWithText("cover.txt").assertDoesNotExist()
            tag("chapter-3").assertDoesNotExist()
        }
        step("Then Voyage.m4a remains in the library with the message Fichier introuvable") {
            ui.waitUntil(10_000) { ui.onAllNodesWithText("Fichier introuvable").fetchSemanticsNodes().isNotEmpty() }
            tag("book-Voyage.m4a").assertIsDisplayed()
            ui.onNodeWithText("Fichier introuvable").assertIsDisplayed()
        }
        step("Then starting Voyage.m4a does not begin playback") {
            tag("book-Voyage.m4a").performClick()
            tag("play-pause").assertDoesNotExist()
            assertFalse(PlaybackService.playing.value)
        }
        step("Then the timeline does not allow seeking in Voyage.m4a") {
            val timeline = tag("progress")
            if (ui.onAllNodesWithTag("progress", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) {
                timeline.assert(SemanticsMatcher("No seek action for an unavailable book") {
                    !it.config.contains(androidx.compose.ui.semantics.SemanticsActions.SetProgress)
                })
                timeline.performTouchInput { click(center); swipeRight() }
            }
        }
        step("Then its saved position remains 00:01:00") { tag("elapsed").assertTextEquals("00:01:00") }
    }

    private var pausedAt = 0L
    private fun displayedMillis(tagName: String): Long {
        val text = tag(tagName).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
            .single().text.split(':').map(String::toLong)
        return (text[0] * 3600 + text[1] * 60 + text[2]) * 1000
    }
    private fun assertPlayingChapter(name: String) {
        ui.onNodeWithText("Chapitres · $name").assertIsDisplayed()
        tag("play-pause").assert(hasContentDescription("Pause"))
    }
    private fun shell(command: String): String = instrumentation.uiAutomation.executeShellCommand(command).use { fd ->
        android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().readText()
    }
    private fun input(action: Int, x: Float, y: Float, downAt: Long) {
        val event = android.view.MotionEvent.obtain(downAt, android.os.SystemClock.uptimeMillis(), action, x, y, 0)
        event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
        try { check(instrumentation.uiAutomation.injectInputEvent(event, true)) { "Could not deliver test-device touch" } }
        finally { event.recycle() }
    }
    private fun injectTap(x: Float, y: Float) {
        val down = android.os.SystemClock.uptimeMillis()
        input(android.view.MotionEvent.ACTION_DOWN, x, y, down)
        android.os.SystemClock.sleep(80)
        input(android.view.MotionEvent.ACTION_UP, x, y, down)
    }
    private fun unlockTestScreen() {
        val keyguard = ui.activity.getSystemService(android.app.KeyguardManager::class.java)
        if (!keyguard.isKeyguardLocked) return
        val display = ui.activity.resources.displayMetrics
        val x = display.widthPixels / 2f
        val from = display.heightPixels * .9f
        val to = display.heightPixels * .2f
        val down = android.os.SystemClock.uptimeMillis()
        input(android.view.MotionEvent.ACTION_DOWN, x, from, down)
        for (step in 1..12) {
            android.os.SystemClock.sleep(30)
            input(android.view.MotionEvent.ACTION_MOVE, x, from + (to - from) * step / 12f, down)
        }
        input(android.view.MotionEvent.ACTION_UP, x, to, down)
        ui.waitUntil(3_000) { !keyguard.isKeyguardLocked }
    }
    private var backgroundPausedAt = 0L
    private var backgroundMode = false
    private fun registerBackgroundSteps() {
        step("Given Atlas.mp3 is playing in the audiobook app") {
            chooseFixture("Atlas.mp3")
            tag("book-Atlas").performClick()
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        }
        step("When the listener switches to another app") {
            backgroundMode = true
            shell("am start -a android.settings.SETTINGS")
            ui.waitUntil(10_000) { instrumentation.uiAutomation.rootInActiveWindow?.packageName?.toString() == "com.android.settings" }
        }
        step("When the listener locks the phone and turns its screen off") {
            backgroundMode = true
            shell("input keyevent KEYCODE_SLEEP")
        }
        step("Then Atlas.mp3 keeps playing") {
            val before = PlaybackService.elapsed.value
            android.os.SystemClock.sleep(1_500)
            assertTrue("Foreground audio position must advance outside the app", PlaybackService.elapsed.value > before)
        }
        step("Then the audiobook playback notification offers pause and resume controls") {
            shell("cmd statusbar expand-notifications")
            ui.waitUntil(10_000) { clickable("Pause") != null }
        }
        step("When the listener turns the screen on without unlocking the phone") { shell("input keyevent KEYCODE_WAKEUP") }
        step("Then the lock screen offers playback controls") {
            val keyguard = ui.activity.getSystemService(android.app.KeyguardManager::class.java)
            try { ui.waitUntil(10_000) { keyguard.isKeyguardLocked && clickable("Pause") != null } }
            catch (failure: Throwable) {
                throw AssertionError("keyguard=${keyguard.isKeyguardLocked}, visible=${visibleAccessibilityTexts()}", failure)
            }
        }
        step("When the listener pauses playback (from the notification|on the lock screen)") { click("Pause") }
        step("Then playback pauses") {
            try { ui.waitUntil(10_000) { !PlaybackService.playing.value } }
            catch (failure: Throwable) {
                throw AssertionError("Still playing=${PlaybackService.playing.value}, keyguard=" +
                    ui.activity.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked +
                    ", visible=${visibleAccessibilityTexts()}", failure)
            }
            backgroundPausedAt = PlaybackService.elapsed.value
            android.os.SystemClock.sleep(1_200)
            assertEquals(backgroundPausedAt, PlaybackService.elapsed.value)
        }
        step("When the listener resumes playback (from the notification|on the lock screen)") { click("Play") }
    }

    private var speedStart = 0L
    private var speedStartClock = 0L
    private fun registerProgressSteps() {
        step("Given Voyage\\.m4a is open at 1× and has no chapters") {
            chooseFixture("Voyage.m4a")
            tag("book-Voyage.m4a").performClick()
            tag("open-chapters").assertDoesNotExist()
            tag("speed-label").assertTextEquals("1×")
        }
        step("Then the speed control at rest shows only 1× without a border or side chevrons") {
            tag("speed-label").assertTextEquals("1×")
            val control = tag("speed-label-adjuster")
            val outer = control.fetchSemanticsNode().boundsInRoot
            val label = tag("speed-label").fetchSemanticsNode().boundsInRoot.translate(-outer.topLeft)
            val pixels = control.captureToImage().toPixelMap()
            val background = pixels[0, 0]
            for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                if (!label.contains(Offset(x + .5f, y + .5f))) {
                    assertEquals("Unexpected drawing outside multiplier at ($x,$y)", background, pixels[x, y])
                }
            }
        }
        step("Then it is on the transport row immediately to the right of forward 15 seconds") {
            val button = tag("speed-label-adjuster").fetchSemanticsNode().boundsInRoot
            val forward = tag("forward").fetchSemanticsNode().boundsInRoot
            val gap = with(ui.density) { androidx.compose.ui.unit.Dp(8f).toPx() }
            assertTrue(button.left - forward.right in 0f..gap &&
                kotlin.math.abs(button.center.y - forward.center.y) <= 1f)
        }
        step("When the listener swipes (up|down) directly on the multiplier") {
            val upward = it.groupValues[1] == "up"
            tag("speed-label-adjuster").performTouchInput {
                val top = Offset(center.x, height * .1f)
                val bottom = Offset(center.x, height * .9f)
                swipe(if (upward) bottom else top, if (upward) top else bottom, durationMillis = 400)
            }
        }
        step("Then a multiplier (greater|less) than ([0-9.]+)× is displayed without opening a chooser") {
            val value = tag("speed-label").fetchSemanticsNode().config[SemanticsProperties.Text]
                .single().text.removeSuffix("×").toFloat()
            val limit = it.groupValues[2].toFloat()
            assertTrue(value in app.local.audiobook.SPEEDS)
            assertTrue(if (it.groupValues[1] == "greater") value > limit else value < limit)
            tag("speed-label-popup").assertDoesNotExist()
        }
        step("When the listener taps the multiplier") { tag("speed-label-adjuster").performClick() }
        step("Then a vertically scrollable speed wheel opens") {
            tag("speed-label-popup-list").assertIsDisplayed().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
        }
        step("When the listener selects ([0-9.]+)× from the wheel") {
            val index = app.local.audiobook.SPEEDS.indexOf(it.groupValues[1].toFloat())
            tag("speed-label-popup-list").performScrollToIndex(index)
            tag("speed-label-popup-item-$index").performClick()
        }
        step("Then the wheel closes and the multiplier shows ([0-9.]+)×") {
            tag("speed-label-popup").assertDoesNotExist()
            ui.onNode(multiplier(it.groupValues[1].toFloat()), useUnmergedTree = true).assertIsDisplayed()
        }
        step("Given Atlas.mp3 is playing at 1×") {
            chooseFixture("Atlas.mp3")
            tag("book-Atlas").performClick()
            ui.onNode(multiplier(1f), useUnmergedTree = true).assertIsDisplayed()
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        }
        step("When the listener selects ([0-9.]+)× playback speed") {
            val speed = it.groupValues[1].toFloat()
            selectSpeed(app.local.audiobook.SPEEDS.indexOf(speed))
            ui.waitUntil(5_000) { ui.onAllNodes(multiplier(speed), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
            speedStart = displayedMillis("elapsed")
            speedStartClock = android.os.SystemClock.elapsedRealtime()
        }
        step("Then the displayed playback speed is ([0-9.]+)×") {
            ui.onNode(multiplier(it.groupValues[1].toFloat()), useUnmergedTree = true).assertIsDisplayed()
        }
        step("Then audio continues playing at ([0-9.]+)×") {
            val speed = it.groupValues[1].toFloat()
            android.os.SystemClock.sleep(12_000)
            val elapsedReal = android.os.SystemClock.elapsedRealtime() - speedStartClock
            val elapsedAudio = displayedMillis("elapsed") - speedStart
            assertTrue("Speed $speed: $elapsedAudio ms of audio over $elapsedReal ms real time",
                kotlin.math.abs(elapsedAudio - elapsedReal * speed) <= 2_500)
            tag("play-pause").assert(hasContentDescription("Pause"))
        }
        step("Given Atlas.mp3 was paused at 00:01:00") {
            pauseAtMinute("Atlas.mp3")
            ui.waitForIdle()
            assertEquals("Atlas must be durably saved before another book opens", 60_000L,
                BookCatalog(ui.activity).all().single { it.title == "Atlas" }.position)
            tag("back-to-library").performClick()
        }
        step("Given Voyage.m4a was paused at 00:02:00") {
            pauseAtMinute("Voyage.m4a", skips = 8)
            tag("back-to-library").performClick()
        }
        step("When the listener returns to (Atlas.mp3|Voyage.m4a) from the library") {
            val name = if (it.groupValues[1] == "Atlas.mp3") "Atlas" else it.groupValues[1]
            if (ui.onAllNodesWithTag("back-to-library").fetchSemanticsNodes().isNotEmpty()) tag("back-to-library").performClick()
            tag("book-$name").performClick()
        }
        step("Given Atlas.mp3 was paused at 00:01:00 with playback speed 1.5×") {
            pauseAtMinute("Atlas.mp3")
            selectSpeed(app.local.audiobook.SPEEDS.indexOf(1.5f))
            ui.onNode(multiplier(1.5f), useUnmergedTree = true).assertIsDisplayed()
        }
        step("When the listener restarts the phone and reopens Atlas.mp3") {
            // Development surrogate: re-create Activity and Service. External QA must perform a genuine phone reboot.
            ui.activity.stopService(android.content.Intent(ui.activity, PlaybackService::class.java))
            ui.waitUntil(5_000) { PlaybackService.activeBook.value == null }
            ui.activityRule.scenario.recreate()
            tag("book-Atlas").performClick()
        }
        step("Then the selected playback speed is 1.5×") {
            ui.onNode(multiplier(1.5f), useUnmergedTree = true).assertIsDisplayed()
        }
        step("Then resuming Atlas.mp3 begins from 00:01:00 at 1.5×") {
            tag("elapsed").assertTextEquals("00:01:00")
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { displayedMillis("elapsed") > 60_000 }
            tag("play-pause").assert(hasContentDescription("Pause"))
        }
    }

    private var beforeLeavingPlayer = 0L
    private var beforeTimelineDrag = 0L

    private fun timestampMillis(text: String): Long = text.split(':').fold(0L) { total, part ->
        total * 60L + part.toLong()
    } * 1000L

    private fun tapTimeline(fraction: Float) {
        tag("progress").performTouchInput { click(Offset((width - 1) * fraction, center.y)) }
    }

    private fun dragTimeline(to: Float) {
        val bar = tag("progress")
        val range = bar.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        val start = (range.current / range.range.endInclusive).coerceIn(0f, 1f)
        val inset = with(ui.density) { androidx.compose.ui.unit.Dp(6f).toPx() }
        bar.performTouchInput {
            swipe(Offset(inset + (width - 2 * inset) * start, center.y),
                Offset((width - 1) * to, center.y), durationMillis = 400)
        }
    }

    private fun registerPlaybackSteps() {
        step("Given Voyage\\.m4a is open at 00:00:00 and has not been played") {
            chooseFixture("Voyage.m4a")
            tag("book-Voyage.m4a").performClick()
            tag("elapsed").assertTextEquals("00:00:00")
            assertNull(PlaybackService.activeBook.value)
        }
        step("When the listener taps the 15 beneath the (rewind|forward) icon( twice)?") {
            val button = if (it.groupValues[1] == "rewind") "backward" else "forward"
            val label = ui.onNode(hasText("15") and hasAnyAncestor(hasTestTag(button)), useUnmergedTree = true)
            repeat(if (it.groupValues[2].isEmpty()) 1 else 2) { label.performTouchInput { click(center) } }
        }
        step("Then playback has not started") {
            tag("play-pause").assert(hasContentDescription("Lire"))
            assertNull(PlaybackService.activeBook.value)
        }
        step("Given Voyage\\.m4a lasts (00:05:00) and is paused at (00:00:00)") {
            chooseFixture("Voyage.m4a")
            tag("book-Voyage.m4a").performClick()
            tag("total-duration").assertTextEquals(it.groupValues[1])
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { PlaybackService.playing.value }
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { !PlaybackService.playing.value }
            tapTimeline(0f)
            ui.waitUntil(5_000) { displayedMillis("elapsed") == timestampMillis(it.groupValues[2]) }
        }
        step("When the listener taps (the midpoint of the timeline|three quarters of the way along the book timeline)") {
            tapTimeline(if (it.groupValues[1].startsWith("the midpoint")) .5f else .75f)
        }
        step("Then the elapsed time is between ([0-9:]+) and ([0-9:]+) inclusive") {
            val expected = timestampMillis(it.groupValues[1])..timestampMillis(it.groupValues[2])
            ui.waitUntil(5_000) { displayedMillis("elapsed") in expected }
        }
        step("Then playback remains paused") { tag("play-pause").assert(hasContentDescription("Lire")) }
        step("When the listener returns to the library and reopens Voyage\\.m4a") {
            beforeLeavingPlayer = displayedMillis("elapsed")
            tag("back-to-library").performClick()
            tag("book-Voyage.m4a").performClick()
        }
        step("Then the elapsed time is the same as just before leaving the player") {
            assertEquals(beforeLeavingPlayer, displayedMillis("elapsed"))
        }
        step("When the listener drags the timeline marker to the (right|left) endpoint") {
            dragTimeline(if (it.groupValues[1] == "right") 1f else 0f)
        }
        step("Given Récit has three 65-second tracks named 01\\.mp3, 02\\.m4a and 03\\.mp3") {
            chooseFixture("Récit", folder = true)
            // Android's container metadata includes encoder padding; the fixture is specified in whole seconds.
            assertEquals(listOf("01.mp3", "02.m4a", "03.mp3").map { it to "00:01:05" },
                BookCatalog(ui.activity).all().single { it.title == "Récit" }.tracks
                    .map { it.name to app.local.audiobook.formatDuration(it.duration) })
        }
        step("Given 01\\.mp3 is playing from the start of the book") {
            tag("book-Récit").performClick()
            tag("elapsed").assertTextEquals("00:00:00")
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { PlaybackService.playing.value }
            assertPlayingChapter("01.mp3")
        }
        step("When the listener drags the timeline marker back to one quarter of the book timeline") {
            beforeTimelineDrag = displayedMillis("elapsed")
            dragTimeline(.25f)
        }
        step("Then playback continues from the earlier position without pressing Play") {
            val after = displayedMillis("elapsed")
            assertTrue(after < beforeTimelineDrag)
            ui.waitUntil(10_000) { displayedMillis("elapsed") > after }
            tag("play-pause").assert(hasContentDescription("Pause"))
        }
        step("Given Atlas.mp3 is in the library and the player is paused at 00:01:00") { pauseAtMinute("Atlas.mp3") }
        step("Given Atlas.mp3 is paused at 00:01:00") { pauseAtMinute("Atlas.mp3") }
        step("When the listener starts playback") { tag("play-pause").performClick() }
        step("Then the elapsed time on the left advances from ([0-9:]+)") {
            val expected = timestampMillis(it.groupValues[1])
            ui.waitUntil(10_000) { displayedMillis("elapsed") > expected }
        }
        step("Then the total duration on the right stays at ([0-9:]+)") {
            val total = tag("total-duration")
            total.assertTextEquals(it.groupValues[1])
            assertTrue(tag("elapsed").fetchSemanticsNode().boundsInRoot.right <= total.fetchSemanticsNode().boundsInRoot.left)
        }
        step("When the listener pauses playback") {
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Lire").fetchSemanticsNodes().isNotEmpty() }
            pausedAt = displayedMillis("elapsed")
        }
        step("Then the position stops advancing") {
            android.os.SystemClock.sleep(1_200)
            assertEquals(pausedAt, displayedMillis("elapsed"))
        }
        step("When the listener resumes playback") { tag("play-pause").performClick() }
        step("Then playback continues from the paused position") {
            if (backgroundMode) ui.waitUntil(10_000) { PlaybackService.playing.value && PlaybackService.elapsed.value > backgroundPausedAt }
            else ui.waitUntil(10_000) { displayedMillis("elapsed") > pausedAt }
        }
        step("When the listener skips forward once") { tag("forward").performClick() }
        step("When the listener skips backward once") { tag("backward").performClick() }
        step("Then the (?:displayed position|elapsed time) is ([0-9:]+)") {
            val expected = it.groupValues[1]
            val millis = timestampMillis(expected)
            ui.waitUntil(5_000) { displayedMillis("elapsed") == millis }
            tag("elapsed").assertTextEquals(expected)
        }
        step("Given the Récit book contains 01.mp3, 02.m4a and 03.mp3 in that order") { chooseFixture("Récit", folder = true) }
        step("Given the listener is playing 01.mp3") {
            tag("book-Récit").performClick()
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
            assertPlayingChapter("01.mp3")
        }
        step("When the listener chooses the next chapter") { tag("next-chapter").performClick() }
        step("When the listener chooses the previous chapter") { tag("previous-chapter").performClick() }
        step("When the listener selects (03.mp3|End) from the chapter list") {
            tag("open-chapters").performClick()
            tag("chapter-list").performScrollToIndex(2)
            val chapter = tag("chapter-2")
            ui.onNode(hasText(it.groupValues[1]) and hasAnyAncestor(hasTestTag("chapter-2")), useUnmergedTree = true)
                .assertIsDisplayed()
            chapter.performClick()
        }
        step("Then (01\\.mp3|02\\.m4a|03\\.mp3|Middle|End) is the playing chapter") {
            ui.waitUntil(10_000) { ui.onAllNodesWithText("Chapitres · ${it.groupValues[1]}").fetchSemanticsNodes().isNotEmpty() }
            assertPlayingChapter(it.groupValues[1])
        }
        step("Given Voyage.m4a has no chapter information and is in the library") { chooseFixture("Voyage.m4a") }
        step("When the listener opens Voyage.m4a in the player") {
            tag("book-Voyage.m4a").performClick()
            tag("play-pause").performClick()
        }
        step("Then the player offers continuous playback") {
            tag("play-pause").assert(hasContentDescription("Pause"))
            ui.waitUntil(10_000) { displayedMillis("elapsed") > 0 }
        }
        step("Then the chapter list and chapter navigation controls are hidden") {
            tag("open-chapters").assertDoesNotExist()
            tag("previous-chapter").assertDoesNotExist()
            tag("next-chapter").assertDoesNotExist()
        }
        step("Given Atlas.mp3 has three embedded chapters named Start, Middle and End") { chooseFixture("Atlas.mp3") }
        step("Given Start is playing") {
            tag("book-Atlas").performClick()
            tag("play-pause").performClick()
            ui.waitUntil(10_000) { ui.onAllNodesWithText("Chapitres · Start").fetchSemanticsNodes().isNotEmpty() }
            assertPlayingChapter("Start")
        }
    }
}
