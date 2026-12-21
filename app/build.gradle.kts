import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing, from keystore.properties in the project root (gitignored): storeFile,
// keyAlias, and passwordFile (a file holding only the password, used for the store and the
// key). Without keystore.properties (a fresh clone, the CI build) the release build still
// works, just unsigned.
val releaseSigning = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val releasePassword: String? by lazy {
    releaseSigning.getProperty("passwordFile")?.let { file(it).readText().trim() }
}

android {
    namespace = "com.lilstiffy.mockgps"
    compileSdk = 34

    defaultConfig {
        // This fork's own ID, so it installs next to the original app (com.lilstiffy.mockgps),
        // which is signed with another key. Never change it again: an app with a new ID is a
        // new app, and updates stop reaching people.
        applicationId = "com.radiaku.mockgps"
        minSdk = 28
        targetSdk = 34
        versionCode = 7
        versionName = "1.1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (!releaseSigning.isEmpty) {
            create("release") {
                storeFile = file(releaseSigning.getProperty("storeFile"))
                storePassword = releasePassword
                keyAlias = releaseSigning.getProperty("keyAlias")
                keyPassword = releasePassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {

    implementation("androidx.core:core-ktx:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.activity:activity-compose:1.8.1")
    implementation(platform("androidx.compose:compose-bom:2023.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2023.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // MapLibre map (OpenFreeMap tiles, no API key). The OpenGL ES build: the default
    // android-sdk renders with Vulkan and crashes where no Vulkan GPU is available.
    implementation("org.maplibre.gl:android-sdk-opengl:13.8.0")

    // Viewmodel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.2")

    //Gson
    implementation("com.google.code.gson:gson:2.10.1")

    // Coil: place photos in search results. 2.5.0 is built on Compose 1.5.4, the BOM above,
    // so it doesn't pull Compose forward (2.6+ would).
    implementation("io.coil-kt:coil-compose:2.5.0")

}