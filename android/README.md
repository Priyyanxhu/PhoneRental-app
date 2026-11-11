# PhoneRent — Android App (Kotlin + Jetpack Compose)

Native Android client for the P2P Smartphone Rental & Marketplace platform.

## Features

- (Temporarily) No login/registration: the app opens straight into browsing. Auth and KYC code has been removed; protected actions will return 401 until it is restored.
- Browse active, box-verified phone listings
- List a phone (catalog search or manual entry) with dynamic rent preview
- **Mandatory box verification** capture (CameraX / system camera)
- Rental request + 5-month lock-in tracking
- Monthly rent payment via **Razorpay Checkout SDK**
- Lender dashboard with **post-contract Sell / Return** options
- Payment history with late fees
- FCM push notification service (payment reminders, contract expiry)

## Project structure

```
android/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/                         # strings, colors, theme, launcher vector
        └── java/com/phonerental/app/
            ├── PhoneRentalApp.kt        # @HiltAndroidApp
            ├── MainActivity.kt          # Compose entry point
            ├── di/                      # Hilt modules (Network, Database)
            ├── data/
            │   ├── remote/              # Retrofit ApiService + DTOs
            │   ├── local/               # Room DB, DAOs, entities
            │   └── repository/          # Auth, Listing, Contract, Payment repos
            ├── viewmodel/               # Auth, Listing, Contract, Payment VMs
            ├── ui/
            │   ├── theme/               # Material 3 theme
            │   ├── navigation/          # Type-safe NavHost + routes
            │   ├── components/          # Reusable Compose widgets
            │   └── screens/
            │       ├── auth/            # Login, Register, KYC
            │       ├── catalog/         # Phone database search
            │       ├── listing/         # Browse, Create, Box verify, Detail
            │       ├── contract/        # My contracts, Contract detail
            │       ├── dashboard/       # Lender post-contract dashboard
            │       └── payment/         # Payment history
            └── util/                    # SessionManager, DateUtils, Razorpay, FCM
```

## Setup

1. **Set up the local database and backend**: from `../backend`, start PostgreSQL with
   `powershell -ExecutionPolicy Bypass -File scripts/local-db.ps1 start`, run
   `npm run db:init` once to create the database and apply `../database/schema.sql`,
   then `npm run dev` (port 4000).
2. **Connect the app to the backend** (default `http://10.0.2.2:4000/api/v1/`):
   - Emulator: works out of the box (`10.0.2.2` = host machine).
   - Physical device over USB: forward the port, then launch the app:
     ```bash
     adb reverse tcp:4000 tcp:4000
     ```
     The client automatically switches to `http://127.0.0.1:4000/api/v1/` on real
     devices, so no Gradle edit is needed. If the phone is on the same Wi-Fi and you
     prefer its LAN IP, build with `-PapiBaseUrl=http://192.168.1.10:4000/api/v1/`.
3. **Razorpay**: add your test key in `RazorpayHelper` (key comes from the backend order response).
4. **Firebase (optional)**: add `google-services.json` to `app/` and apply the `com.google.gms.google-services` plugin if you enable push.
5. Build:
   ```bash
   cd android
   ./gradlew assembleDebug
   ```
   Or open the `android/` folder in Android Studio and run on an emulator/device (minSdk 24).

## Business rules mirrored on the client

| Rule | Where |
|------|-------|
| >8-month phone age → 30% rent discount | `util/DateUtils.previewMonthlyRent`, server `calculate-rent` |
| 5-month lock-in gate for sell/return | `ContractDetailScreen` uses `eligibility` from `/contracts/:id/eligibility` |
| Box verification required before publish | `BoxVerificationScreen` + `ListingDetailScreen` disables rent until `box_verification_status == "approved"` |

## Notes

- The backend is the source of truth for rent, lock-in dates, and eligibility. The client only previews values.
- Payment success is confirmed by the backend webhook (`payment.captured`), not solely by the client callback.
- Razorpay `Checkout.open` result callbacks should be wired via `PaymentResultWithDataListener` in `MainActivity` for production.
