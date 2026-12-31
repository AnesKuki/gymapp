plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "io.github.aneskuki.gymapp"
    compileSdk = 36
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "io.github.aneskuki.gymapp"
        minSdk = 28
        targetSdk = 36
        versionCode = 23
        versionName = "0.5.0"

        // Mit -PtestApp entsteht „Gym Test“, eine eigene App neben der echten: zum Ausprobieren vor einem Release.
        val isTestApp = providers.gradleProperty("testApp").isPresent
        if (isTestApp) applicationIdSuffix = ".test"
        manifestPlaceholders["appLabel"] = if (isTestApp) "Gym Test" else "@string/app_name"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    lint {
        // Jeder Text muss auf Deutsch und Englisch da sein, sonst bricht `lint` ab.
        fatal += listOf("MissingTranslation", "ExtraTranslation")
        // Die Versionen sind bewusst an das installierte SDK gebunden, siehe libs.versions.toml.
        disable += listOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
        warningsAsErrors = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

// Jede Fassung der Datenbank liegt im Repo, damit sich Migrationen testen lassen.
room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.health.connect)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.play.services.code.scanner)
    implementation(libs.zxing.core)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.androidx.health.connect.testing)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    debugImplementation(libs.compose.ui.test.manifest)
}
