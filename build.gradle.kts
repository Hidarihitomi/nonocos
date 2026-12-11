buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        // Override AGP's built-in KGP so Kotlin and the Compose compiler stay aligned.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlin.get()}")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}
