// The learning engine is a standalone pure-Kotlin build so it can be built and
// tested without the Android SDK (`./gradlew -p engine test`). The app pulls it
// in as an included build.
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "engine"
