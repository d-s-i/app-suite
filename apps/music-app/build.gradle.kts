plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    jacoco
}

val releaseSigningDir = providers.environmentVariable("MUSIC_SIGNING_DIR")
    .getOrElse("${System.getProperty("user.home")}/.local/share/music-signing")
val releaseStore = file("$releaseSigningDir/music-release.p12")
val releasePassword = file("$releaseSigningDir/music-release.password")

android {
    namespace = "app.local.music"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.local.music"
        minSdk = 26
        targetSdk = 35
        versionCode = 15
        versionName = "0.1.14"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["musicVerifiedAvd"] = "monorepo-001-test"
        providers.gradleProperty("musicAcceptanceFeature").orNull?.let { feature ->
            require(feature.matches(Regex("MUSIC-001-F0[1-6]"))) { "Unknown musicAcceptanceFeature: $feature" }
            testInstrumentationRunnerArguments["class"] =
                "app.local.music.acceptance.${feature.replace("-", "")}AcceptanceTest"
        }
    }
    signingConfigs {
        create("musicRelease") {
            storeFile = releaseStore
            storeType = "PKCS12"
            keyAlias = "music-release"
            storePassword = releasePassword.takeIf { it.isFile }?.readText()?.trim()
            keyPassword = storePassword
        }
    }
    buildTypes.getByName("release") { signingConfig = signingConfigs.getByName("musicRelease") }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("androidTest").java.srcDir(rootProject.file(".ai/tasks/MUSIC-001/acceptance/generated"))
    sourceSets.getByName("test").resources.srcDir("src/androidTest/assets")
}

kotlin { jvmToolchain(17) }

jacoco { toolVersion = "0.8.13" }
tasks.register<JacocoReport>("coverage") {
    group = "verification"
    description = "JVM instruction coverage for all Music production classes."
    dependsOn("testDebugUnitTest")
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
    sourceDirectories.setFrom(files("src/main/java"))
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")),
        fileTree(layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")),
    )
    reports {
        xml.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/debug/jacoco.xml"))
    }
    outputs.upToDateWhen { false }
}

val generateAcceptance by tasks.registering(Exec::class) {
    commandLine("node", "tools/generate-acceptance.mjs")
    inputs.files(listOf("local-playback", "manual-queue", "playback-modes", "player-layout", "audiobooks-in-flow", "player-tabs-and-media-card").map { rootProject.file(".ai/tasks/MUSIC-001/features/$it.feature") })
    inputs.files("tools/generate-acceptance.mjs", rootProject.file("apps/calendar-app/tools/generate-acceptance.mjs"))
    outputs.dir(rootProject.file(".ai/tasks/MUSIC-001/acceptance/generated"))
}
tasks.matching { it.name == "preDebugAndroidTestBuild" }.configureEach { dependsOn(generateAcceptance) }
val verifyMusicAcceptanceDevice by tasks.registering {
    doLast {
        val serial = providers.environmentVariable("ANDROID_SERIAL").orNull
        require(serial?.matches(Regex("emulator-\\d+")) == true) { "Select the dedicated offline AVD with ANDROID_SERIAL" }
        val name = providers.exec { commandLine("adb", "-s", serial!!, "emu", "avd", "name") }
            .standardOutput.asText.get().lineSequence().first().trim()
        require(name == "monorepo-001-test") { "Music fixtures require monorepo-001-test, not $name" }
        val devices = providers.exec { commandLine("adb", "devices") }.standardOutput.asText.get()
            .lineSequence().drop(1).map { it.trim() }.filter { it.isNotEmpty() }.map { it.substringBefore('\t') }.toList()
        require(devices == listOf(serial)) { "Music acceptance requires the dedicated AVD to be the only attached device" }
    }
}
tasks.matching { it.name == "connectedDebugAndroidTest" }.configureEach { dependsOn(verifyMusicAcceptanceDevice) }
tasks.register("acceptanceTest") {
    group = "verification"
    dependsOn("connectedDebugAndroidTest")
}
val validateReleaseCredentials by tasks.registering {
    group = "verification"
    description = "Refuse release packaging when Music's private signing credentials are missing."
    doLast {
        check(releaseStore.isFile && releasePassword.isFile && releasePassword.readText().isNotBlank()) {
            "Music release signing credentials missing in $releaseSigningDir; restore the dedicated key/password or set MUSIC_SIGNING_DIR."
        }
    }
}
tasks.matching { it.name == "packageRelease" || it.name == "bundleRelease" }.configureEach {
    dependsOn(validateReleaseCredentials)
}
tasks.register<Exec>("testReleaseArtifact") {
    group = "verification"
    description = "Verify the signed release APK identity, certificate and debug separation."
    dependsOn("assembleRelease", "assembleDebug")
    workingDir(project.projectDir)
    commandLine("node", "--test", "tools/release-artifact.test.mjs")
}

dependencies {
    implementation(project(":design"))
    implementation("androidx.media3:media3-exoplayer:1.11.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui:1.7.8")
    implementation("androidx.compose.foundation:foundation:1.7.8")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.7.8")
}
