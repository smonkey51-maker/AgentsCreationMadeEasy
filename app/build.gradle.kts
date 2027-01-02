plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.agenti"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "app.agenti"
        minSdk = 26
        targetSdk = 37
        // Sulla Action il numero di build cresce a ogni esecuzione: serve a capire quale APK è più recente.
        val build = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionCode = build
        versionName = "1.0.$build"
    }

    // Chiave fissa e non segreta: l'APK non va sugli store, ma deve poter
    // aggiornare l'installazione precedente invece di richiedere di disinstallare.
    signingConfigs {
        create("fissa") {
            storeFile = file("agenti.keystore")
            storePassword = "agenti-app"
            keyAlias = "agenti"
            keyPassword = "agenti-app"
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("fissa") }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("fissa")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }

    // Controllo statico: risorse inutilizzate e problemi gravi fanno fallire la verifica.
    lint {
        enable += "UnusedResources"
        abortOnError = true
        checkReleaseBuilds = false
        warningsAsErrors = false
        lintConfig = file("lint.xml")
    }
}

// Le foto delle schermate si fanno solo su richiesta: -Pfoto=cartella
tasks.withType<Test>().configureEach { providers.gradleProperty("foto").orNull?.let { systemProperty("foto", it) } }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.work.runtime)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.json)
}
