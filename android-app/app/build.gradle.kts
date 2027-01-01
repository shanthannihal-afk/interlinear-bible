import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Databases produced by ../data-pipeline ("npm run all"), Brotli-compressed (*.db.br)
// and committed, so a plain checkout builds without downloading the sources.
val bibleData: File = file("bible-data")

android {
    namespace = "org.openinterlinear.bible"
    compileSdk = 37

    defaultConfig {
        applicationId = "org.hebrewgreekbible.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 33
        versionName = "1.10.0"
    }

    buildTypes {
        release {
            // Signed with the local debug key so test builds install on a phone.
            // F-Droid removes this line and signs with its own key (fdroid/README.md).
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        noCompress += "br" // already compressed
        // The app's own languages; drops the libraries' others. Without a language here Android would not show the app in it (OwnTexts).
        localeFilters += listOf("en", "te", "hi", "ta", "es", "bn")
    }
    sourceSets {
        getByName("main") {
            assets.srcDir(bibleData)
        }
    }
    // The reader chooses the language inside the app, so Google Play must deliver all of them, not only the phone's own.
    bundle {
        language {
            enableSplit = false
        }
    }
    // No Google dependency metadata blob, as required for F-Droid.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

// The app's texts in languages that are still being made (OwnLanguages.kt) stay out of the release.
androidComponents {
    onVariants(selector().withBuildType("release")) { it.androidResources.ignoreAssetsPatterns.add("!<dir>ui") }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

val checkBibleData by tasks.registering {
    val core = bibleData.resolve("bible-core.db.br")
    doLast {
        if (!core.exists()) {
            throw GradleException("Missing $core. Build the data first: cd data-pipeline && npm run all")
        }
    }
}
tasks.named("preBuild") { dependsOn(checkBibleData) }

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.brotli.dec)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
