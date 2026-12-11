plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Accounts (Google sign-in) switch on only when you add app/google-services.json from your Firebase project.
// Without that file the app still builds and simply runs in "this phone only" mode.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Release signing comes from environment variables (set by the release workflow from GitHub secrets).
// Without them, release builds fall back to the fixed debug key so they still build.
val keystorePath: String? = System.getenv("KEYSTORE_FILE")

android {
    namespace = "app.studyfocus"
    compileSdk = 34

    defaultConfig {
        applicationId = "app.studyfocus"
        minSdk = 26
        targetSdk = 34
        versionCode = 7
        versionName = "5.0"
    }

    // A fixed key, so every build is signed the same way and a new build installs over the old one.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (keystorePath != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    lint {
        checkReleaseBuilds = false
    }

    buildFeatures {
        buildConfig = true
    }

    // Two kinds of build: "user" for friends and "dev" for you (installs next to the user app and adds a Dev tab).
    flavorDimensions += "tier"
    productFlavors {
        create("user") {
            dimension = "tier"
            buildConfigField("boolean", "IS_DEV", "false")
        }
        create("dev") {
            dimension = "tier"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("boolean", "IS_DEV", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.1.2"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("androidx.credentials:credentials:1.2.2")
    implementation("androidx.credentials:credentials-play-services-auth:1.2.2")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}
