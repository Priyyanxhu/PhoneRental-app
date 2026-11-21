import java.io.FileInputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    id("kotlin-kapt")
}

android {
    namespace = "com.phonerental.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.phonerental.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.1"

        // Base URL of the Node.js backend.
        // Defaults to the live Render HTTPS backend so Android Studio Run and release builds
        // connect out of the box without cleartext HTTP.
        // For local development override with -PapiBaseUrl=http://10.0.2.2:4000/api/v1/
        val apiBaseUrl = (project.findProperty("apiBaseUrl") as String?)
            ?: "https://phonerent-api.onrender.com/api/v1/"
        buildConfigField("String", "BASE_URL", "\"$apiBaseUrl\"")

        val detectedLanIp = NetworkInterface.getNetworkInterfaces()
            ?.toList()
            ?.filter { iface ->
                val d = iface.displayName.lowercase()
                !iface.isLoopback && iface.isUp &&
                    !d.contains("vmware") && !d.contains("virtual") && !d.contains("vbox") && !d.contains("hyper-v")
            }
            ?.flatMap { it.inetAddresses.toList() }
            ?.firstOrNull { it is Inet4Address && !it.isLoopbackAddress && !it.isLinkLocalAddress }
            ?.hostAddress
            ?: "127.0.0.1"
        val apiLanUrl = (project.findProperty("apiLanUrl") as String?)
            ?: "http://$detectedLanIp:4000/api/v1/"
        buildConfigField("String", "LAN_BASE_URL", "\"$apiLanUrl\"")

        val usesDefaultRenderHost = apiBaseUrl.contains("phonerent-api.onrender.com")
        val tlsPinHost = (project.findProperty("tlsPinHost") as String?)
            ?: if (usesDefaultRenderHost) "phonerent-api.onrender.com" else ""
        val tlsPinSha256 = (project.findProperty("tlsPinSha256") as String?)
            ?: if (usesDefaultRenderHost) {
                "sha256/kIdp6NNEd8wsugYyyIYFsi1ylMCED3hZbSR8ZFsa/A4=,sha256/mEflZT5enoR1FuXLgYYGqnVEoZvmf9c2bVBpiOjYQ0c=,sha256/K87oWBWM9UZfyddvDfoxL+8lpNyoUB2ptGtn0fv6G2Q="
            } else {
                ""
            }
        buildConfigField("String", "TLS_PIN_HOST", "\"$tlsPinHost\"")
        buildConfigField("String", "TLS_PIN_SHA256", "\"$tlsPinSha256\"")
    }

    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
        }
        create("release") {
            val keystorePropsFile = rootProject.file("keystore.properties")
            val keystoreProps = Properties()
            if (keystorePropsFile.exists()) {
                FileInputStream(keystorePropsFile).use { keystoreProps.load(it) }
            }
            val storeFilePath = keystoreProps.getProperty("storeFile")
                ?: System.getenv("KEYSTORE_FILE")
            val storePasswordVal = keystoreProps.getProperty("storePassword")
                ?: System.getenv("KEYSTORE_PASSWORD")
            val keyAliasVal = keystoreProps.getProperty("keyAlias")
                ?: System.getenv("KEY_ALIAS")
            val keyPasswordVal = keystoreProps.getProperty("keyPassword")
                ?: System.getenv("KEY_PASSWORD")

            if (!storeFilePath.isNullOrBlank() && !storePasswordVal.isNullOrBlank() &&
                !keyAliasVal.isNullOrBlank() && !keyPasswordVal.isNullOrBlank()
            ) {
                storeFile = rootProject.file(storeFilePath)
                storePassword = storePasswordVal
                keyAlias = keyAliasVal
                keyPassword = keyPasswordVal
            } else {
                // Fallback keeps local builds working; Google Play requires keystore.properties.
                initWith(getByName("debug"))
            }
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
            manifestPlaceholders["usesCleartextTraffic"] = "true"
            isMinifyEnabled = false
            // Local development default. The admin panel edits the
            // localhost:4000 backend (see admin-web/.env), so a debug build
            // must talk to the same backend/DB or every catalog edit looks
            // like it never reached the app. Release keeps the live Render
            // host; override with -PapiBaseUrl=... if you need a different one.
            buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:4000/api/v1/\"")
            buildConfigField("String", "TLS_PIN_HOST", "\"\"")
            buildConfigField("String", "TLS_PIN_SHA256", "\"\"")
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            manifestPlaceholders["usesCleartextTraffic"] = "false"
            isMinifyEnabled = true
            isShrinkResources = true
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
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.60.1")
    kapt("com.google.dagger:hilt-android-compiler:2.60.1")
    kapt("org.jetbrains.kotlinx:kotlinx-metadata-jvm:0.9.0")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

    // Networking
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.2")

    // Coroutines & Lifecycle
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

    // Room
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    kapt("androidx.room:room-compiler:2.8.5")

    // Images
    implementation("io.coil-kt:coil-compose:2.6.0")

    // DataStore for session
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Cashfree Chrome Custom Tabs Checkout
    implementation("androidx.browser:browser:1.8.0")

    // Razorpay payments
    implementation("com.razorpay:checkout:1.6.41")

    // Firebase push
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-messaging")

    // CameraX (box verification capture)
    implementation("androidx.camera:camera-core:1.3.0")
    implementation("androidx.camera:camera-camera2:1.3.0")
    implementation("androidx.camera:camera-view:1.3.0")
    implementation("androidx.camera:camera-lifecycle:1.3.0")

    // Permissions
    implementation("com.google.accompanist:accompanist-permissions:0.32.0")
}
