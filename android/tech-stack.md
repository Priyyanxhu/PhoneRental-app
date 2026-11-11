# Android Tech Stack — Phone Rental & Marketplace

## Gradle (app/build.gradle.kts)

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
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
    }

    buildTypes {
        release {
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

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}

dependencies {
    // Compose
    implementation("androidx.compose.ui:ui:1.6.1")
    implementation("androidx.compose.material3:material3:1.2.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.6.1")
    implementation("androidx.compose.material:material-icons-extended:1.6.1")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Hilt DI
    implementation("com.google.dagger:hilt-android:2.49")
    kapt("com.google.dagger:hilt-android-compiler:2.49")

    // Networking
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")
    kapt("com.squareup.moshi:moshi-kotlin-codegen:1.15.1")

    // Coroutines & Lifecycle
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

    // Room (offline cache)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    implementation("androidx.room:room-compose:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    // Images
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Payments
    implementation("com.razorpay:checkout:2.8.10")
    // Cashfree: implementation("app.cashfree.cashfree-pg-sdk:cashfree-pg-sdk:2.x")

    // Firebase
    implementation("com.google.firebase:firebase-messaging:24.0.0")
    implementation("com.google.firebase:firebase-analytics:21.5.0")

    // Camera
    implementation("androidx.camera:camera-core:1.3.0")
    implementation("androidx.camera:camera-camera2:1.3.0")
    implementation("androidx.camera:camera-view:1.3.0")

    // Utils
    implementation("com.github.bumptech.glide:glide:4.16.0")
}
```

## Key Packages

```
com.phonerental.app
├── di                 # Hilt modules (NetworkModule, RepositoryModule)
├── domain
│   ├── model          # User, Listing, Contract, Payment, KYC, PhoneModel data classes
│   ├── repository     # Repository interfaces
│   └── usecase        # Use cases (ListPhones, SearchCatalog, CreateListing, UploadBoxPhoto, RentPhone, PayRent)
├── data
│   ├── repository     # Repository implementations (Retrofit + Room)
│   ├── remote         # Retrofit API service, DTOs
│   └── local          # Room DAOs, entities, AppDatabase
├── ui
│   ├── theme          # Material3 theme, colors, typography
│   ├── screens        # Compose screens per route
│   │   ├── auth       # Login, Register, OTP, KYC upload
│   │   ├── catalog    # Phone catalog search, model detail
│   │   ├── listing    # Browse, Listing detail, Create listing, Box verification upload
│   │   ├── contract   # My contracts, Contract detail, Eligibility (sell/return)
│   │   ├── payment    # Payment sheet, Payment history
│   │   └── dashboard  # Lender dashboard (sell/return options)
│   └── components     # Reusable Compose components
├── util               # Extensions, constants, date helpers, validation
└── MainActivity.kt    # Compose entry point
```

## Navigation (Type-safe)

```kotlin
@Serializable object Login
@Serializable object Register
@Serializable data class KycUpload(val userId: String)
@Serializable data class CatalogSearch(val query: String? = null)
@Serializable data class ListingDetail(val listingId: String)
@Serializable data class CreateListing(val phoneModelId: String? = null)
@Serializable data class BoxVerification(val listingId: String)
@Serializable data class ContractDetail(val contractId: String)
@Serializable object LenderDashboard
```

## Key Compose Screens

| Screen | Purpose |
|--------|---------|
| LoginScreen | Email/phone + OTP auth |
| KycUploadScreen | Aadhaar/ID + selfie capture |
| CatalogSearchScreen | Search phone database, auto-populate specs |
| CreateListingScreen | Manual entry fallback + catalog selection |
| BoxVerificationScreen | CameraX capture of original box (IMEI proof) |
| ListingDetailScreen | Phone specs, rent calc, box verification status |
| ContractDetailScreen | Rent breakdown, lock-in status, pay |
| LenderDashboardScreen | Post-contract sell vs return options |
| PaymentHistoryScreen | Monthly installments, late fees |

## Permissions (AndroidManifest.xml)

```xml
<uses-permission android:name="android.permission.INTERNET"/>
<uses-permission android:name="android.permission.CAMERA"/>
<uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"/>
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="32"/>
```

## Integration Points

- **Auth**: JWT access/refresh stored in EncryptedSharedPreferences (Security crypto).
- **Payments**: Razorpay Checkout SDK opened from PaymentViewModel via ActivityResultLauncher.
- **Push**: Firebase MessagingService handles payment_due, late_fee, contract_expiry, box_verification_approved notifications.
- **Images**: Coil with memory/disk cache for listing photos & box photos.
- **Offline**: Room caches active contracts & payment schedule; sync on reconnect.
- **Box Verification**: CameraX captures box photo; uploaded via multipart to `POST /api/v1/listings/:id/box-verification`.

## Build & Release

```bash
./gradlew assembleRelease
# Signing: keystore in android/app/release.keystore (do not commit)
```

---
