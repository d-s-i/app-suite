pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "app-suite"
include(":calendar", ":design", ":audiobook", ":music")
project(":calendar").projectDir = file("apps/calendar-app")
project(":design").projectDir = file("shared/design")
project(":audiobook").projectDir = file("apps/audiobook-app")
project(":music").projectDir = file("apps/music-app")
