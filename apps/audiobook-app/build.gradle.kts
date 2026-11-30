plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.local.audiobook"
    compileSdk = 35
    defaultConfig {
        applicationId = "app.local.audiobook"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

dependencies {
    implementation(project(":design"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui:1.7.8")
    implementation("androidx.compose.foundation:foundation:1.7.8")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.7.8")
}
