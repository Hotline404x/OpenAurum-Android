plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.hotline404x.openaurum"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.hotline404x.openaurum"
        minSdk = 26
        targetSdk = 35
        versionCode = 26
        versionName = "0.7.0"
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    signingConfigs {
        if (System.getenv("AURUM_KEYSTORE_PATH") != null) {
            create("releaseKey") {
                storeFile = file(System.getenv("AURUM_KEYSTORE_PATH"))
                storePassword = System.getenv("AURUM_STORE_PASSWORD")
                keyAlias = System.getenv("AURUM_KEY_ALIAS")
                keyPassword = System.getenv("AURUM_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (signingConfigs.findByName("releaseKey") != null) {
                signingConfig = signingConfigs.getByName("releaseKey")
            }
        }
        // Same optimizer as production, signed for local updates only.
        create("optimized") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
        }
        // Local companion for testing audio alongside an APK signed by a different key.
        create("soundCheck") {
            initWith(getByName("optimized"))
            applicationIdSuffix = ".soundcheck"
            if ("release" !in matchingFallbacks) matchingFallbacks += listOf("release")
        }
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    val composeBom = platform("androidx.compose:compose-bom:2025.04.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
