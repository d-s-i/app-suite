plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    jacoco
}

android {
    namespace = "app.local.audiobook"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.local.audiobook"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        providers.gradleProperty("audiobookAcceptanceFeature").orNull?.let { feature ->
            require(feature.matches(Regex("AUDIOBOOK-001-F0[1-4]"))) { "Unknown audiobookAcceptanceFeature: $feature" }
            testInstrumentationRunnerArguments["class"] =
                "app.local.audiobook.acceptance.${feature.replace("-", "")}AcceptanceTest"
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = true }
    sourceSets.getByName("androidTest").java.srcDir(rootProject.layout.projectDirectory.dir(".ai/tasks/AUDIOBOOK-001/acceptance/generated"))
}

val generateAcceptance by tasks.registering(Exec::class) {
    workingDir(project.projectDir)
    commandLine("node", "tools/generate-acceptance.mjs")
    inputs.dir(rootProject.file(".ai/tasks/AUDIOBOOK-001/features"))
    inputs.file(project.file("tools/generate-acceptance.mjs"))
    outputs.dir(rootProject.file(".ai/tasks/AUDIOBOOK-001/acceptance/generated"))
}
tasks.matching { it.name == "preDebugAndroidTestBuild" }.configureEach { dependsOn(generateAcceptance) }
tasks.register("acceptanceTest") {
    group = "verification"
    dependsOn("connectedDebugAndroidTest")
}
kotlin { jvmToolchain(17) }

jacoco { toolVersion = "0.8.13" }
tasks.register<JacocoReport>("coverage") {
    group = "verification"
    description = "JVM instruction coverage for Audiobook and its shared player controls."
    dependsOn("testDebugUnitTest")
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
    sourceDirectories.setFrom(files("src/main/java", rootProject.file("shared/design/src/main/java")))
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")),
        fileTree(layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")),
        fileTree(rootProject.layout.projectDirectory.dir("shared/design/build/tmp/kotlin-classes/debug")),
    )
    reports {
        xml.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/debug/jacoco.xml"))
    }
    outputs.upToDateWhen { false }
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
