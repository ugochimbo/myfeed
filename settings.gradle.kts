pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Snap Camera Kit (com.snap.camerakit) publishes to Maven Central.
        mavenCentral()
    }
}

rootProject.name = "MyFeed"
include(":app")
