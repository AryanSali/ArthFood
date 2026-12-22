# ArthFood

**ArthFood** is an offline-first Android app for small food businesses to manage orders, billing, product stock, and vendor payments.

## Features

- **Orders and billing:** Create and edit customer orders, track order and payment status, and account for discounts, tax, delivery fees, and other charges.
- **Products and stock:** Maintain a product catalog with prices by weight and pack size. Stock tracking and low-stock thresholds are available.
- **Customers and vendors:** Keep customer details and order history, manage vendors, and record vendor payments. Self-manufacturers can toggle **Vendor Tracking** off to hide vendor menus and track optional making costs instead.
- **Business reports:** Review profit summaries and vendor payables. Export an Excel workbook with Orders, Item Breakdown, Profit Summary, and (when Vendor Tracking is enabled) Vendor Payables sheets.
- **Invoices and sharing:** Add business details and a logo, create invoice images, and share them from the app.
- **QR and backups:** Generate QR codes and export or restore app data using JSON backups.
- **Languages:** The app and invoices can each use English, Hindi, or Marathi.
- **WhatsApp order text:** Paste order text to create a parsed draft that can be reviewed and edited before saving.

## Tech stack

- Kotlin and Android
- Jetpack Compose with Material 3
- Room for local database storage and DataStore for preferences
- Kotlin Coroutines
- ZXing for QR code generation
- Gradle Kotlin DSL and a Gradle version catalog

The Android app's application ID is `com.arthfood.billing`. It supports Android API 24 and later, targets API 36, and is configured to compile with API 36.1.

## Getting Started

Download and Install (Android)

ArthFood is an Android application that can be installed directly on your Android device.

Requirements

- Android 7.0 (Nougat) or later.
- Available storage space for the application.

Installation Steps

1. Visit the "ArthFood GitHub Releases" (https://github.com/aryansali208-cloud/ArthFood/releases) page.
2. Download the latest "ArthFood.apk" file from the Assets section.
3. Open the downloaded APK file on your Android device.
4. If prompted, allow installation from this source in your Android settings.
5. Tap Install and wait for the installation to finish.
6. Open ArthFood and start managing your business!

Note: Only download APK files from the official ArthFood GitHub repository.

For Developers

If you want to build the application yourself:

Requirements

- Android Studio
- Android SDK (API 36.1)
- Compatible Java Development Kit (JDK)
- Gradle 9.3.1

Build Instructions

1. Clone the repository:
   
   git clone https://github.com/aryansali208-cloud/ArthFood.git

2. Open the project in Android Studio.

3. Allow Gradle to sync and download the required dependencies.

4. Build the debug APK using Android Studio:
   
   Build → Generate App Bundles or APKs → Generate APKs

5. Find the generated APK at:
   
   app/build/outputs/apk/debug/app-debug.apk

You can transfer this APK to your Android device and install it.

Running Tests

gradle :app:testDebugUnitTest
gradle :app:connectedDebugAndroidTest

The connected-device test requires an Android device or emulator.

Release Builds

Release builds require a signing keystore. Configure the following environment variables:

- "KEYSTORE_PATH"
- "STORE_PASSWORD"
- "KEY_PASSWORD"

Keep your signing credentials private and never upload them to GitHub.
### Build and run

Clone the repository and build the debug app:

```bash
git clone https://github.com/aryansali208-cloud/ArthFood.git
cd ArthFood

gradle :app:assembleDebug
```

To install the debug app on a connected Android device or emulator:

```bash
gradle :app:installDebug
```

The repository contains Gradle wrapper configuration under `gradle/wrapper/`, but does not include the `gradlew` or `gradlew.bat` launch scripts. The commands above therefore use a local Gradle installation.

### Run tests

```bash
gradle :app:testDebugUnitTest
gradle :app:connectedDebugAndroidTest
```

The connected-device test task requires an Android device or emulator.

### Configuration and release builds

The sample `.env.example` contains a commented Gemini API key placeholder. Gemini/Firebase AI dependencies are currently commented out in `app/build.gradle.kts`, so an API key is not needed for the active default build. If you enable that integration, keep real keys in local secrets and out of version control.

Release builds use a signing keystore. The build file reads `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`; it defaults the keystore path to `my-upload-key.jks` and uses the alias `upload`. These release credentials are not required for a debug build.

## Project structure

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── java/com/example/
│       │   │   ├── data/       # Room storage, models, and repository
│       │   │   ├── export/     # Invoice images, QR codes, JSON and Excel
│       │   │   ├── i18n/       # App and invoice strings
│       │   │   ├── licensing/
│       │   │   ├── ui/         # Compose screens, components, and theme
│       │   │   └── util/
│       │   └── res/            # Android resources
│       ├── test/               # Unit and Robolectric tests
│       └── androidTest/        # Instrumented Android tests
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/gradle-wrapper.properties
└── public/assets/              # Project assets
```

## Notes

- The repository metadata mentions a Gemini API capability, but the current Android build has the Firebase AI dependency commented out. This README describes features confirmed by the active app code and configuration.
- The repository does not specify an exact Android Studio or JDK version.
