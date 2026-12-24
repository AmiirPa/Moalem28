pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google(); mavenCentral()
        // Flutter engine (embedding + libflutter.so) for the original «قبول شو» apps that run inside معلم ۲۸.
        maven("https://storage.googleapis.com/download.flutter.io")
    }
}
rootProject.name = "Moalem28"
include(":app")
