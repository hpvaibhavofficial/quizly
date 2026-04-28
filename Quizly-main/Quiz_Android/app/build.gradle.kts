import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.kotlin.parcelize)

}

// Optional: in local.properties set quiz.dev.local=true to use emulator host (10.0.2.2) for debug.
// Default debug backend is Railway so physical devices work without changing URLs.
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.reader()?.use { load(it) }
}
val quizDebugUseLocalBackend =
    localProps.getProperty("quiz.dev.local", "false").equals("true", ignoreCase = true)

android {
    namespace = "com.example.quizz_app"
    compileSdk {
        version = release(36)
    }

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.ayushman.quizly"
        minSdk = 24
        targetSdk = 36
        // Bump for every Play upload; must be strictly higher than the last published version.
        versionCode =4
        versionName = "1.2.5"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        // Debug: same applicationId as release so google-services.json matches.
        // Default: Railway (works on physical devices). Set quiz.dev.local=true in local.properties for emulator -> PC.
        debug {
            versionNameSuffix = "-debug"

            isDebuggable = true
            manifestPlaceholders["usesCleartextTraffic"] = "true"

            if (quizDebugUseLocalBackend) {
                buildConfigField(
                    "String",
                    "BASE_URL",
                    "\"http://10.0.2.2:8080/\""
                )
                buildConfigField(
                    "String",
                    "WS_URL",
                    "\"ws://10.0.2.2:8080/ws/quiz\""
                )
            } else {
                buildConfigField(
                    "String",
                    "BASE_URL",
                    "\"https://lucky-connection-production.up.railway.app/\""
                )
                buildConfigField(
                    "String",
                    "WS_URL",
                    "\"wss://lucky-connection-production.up.railway.app/ws/quiz\""
                )
            }
        }

        // Release: Railway production
        release {
            isMinifyEnabled = false
            manifestPlaceholders["usesCleartextTraffic"] = "false"
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            buildConfigField(
                "String",
                "BASE_URL",
                "\"https://lucky-connection-production.up.railway.app/\""
            )
            buildConfigField(
                "String",
                "WS_URL",
                "\"wss://lucky-connection-production.up.railway.app/ws/quiz\""
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")

    // 2. Coroutines Android (Provides Dispatchers.Main)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")

    // WebSocket Support for Multiplayer
    implementation("org.java-websocket:Java-WebSocket:1.5.3")
    
    // STOMP over WebSocket
    implementation("com.github.NaikSoftware:StompProtocolAndroid:1.6.6")
    
    // RxJava (required by Stomp library)
    implementation("io.reactivex.rxjava2:rxjava:2.2.21")
    implementation("io.reactivex.rxjava2:rxandroid:2.1.1")

    // 3. Lifecycle ViewModel (Essential for viewModelScope)
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")

    // 4. Lifecycle Runtime (Essential for lifecycleScope in Fragments)
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.fragment:fragment-ktx:1.8.3")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    implementation("androidx.coordinatorlayout:coordinatorlayout:1.2.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    // Firebase BoM: Auth, FCM (push from Console / HTTP v1), Analytics.
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-messaging-ktx")
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    // Classic account-picker fallback when Credential Manager returns NoCredentialException
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    
    // Lottie for animations
    implementation("com.airbnb.android:lottie:6.3.0")
    
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

// Windows: AGP can throw IllegalArgumentException: 'other' has different root when the IDE listing
// task relativizes paths across drive letters (e.g. project on D:\, keystore or cache on C:\).
// Disabling *BundleIdeListingFile* does not affect the .aab; it only skips Studio bundle metadata.
afterEvaluate {
    // Skipping IdeListing also skips its output; disable the redirect task that expects that JSON.
    tasks.matching {
        it.name.contains("IdeListingFile", ignoreCase = true) ||
            it.name.contains("BundleListingFileRedirect", ignoreCase = true)
    }.configureEach { enabled = false }
}