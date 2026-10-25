import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Vendored from termux/termux-app v0.118.3 (Apache-2.0 exception, see lib/NOTICE.md).
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.termux.view"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // api, not implementation: TerminalView/attachSession expose TerminalSession in its API.
    api(project(":lib:terminal-emulator"))
    implementation(libs.androidx.annotation)

    testImplementation(libs.junit)
}
