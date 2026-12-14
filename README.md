# Penny — Android expense tracker

Penny is a native Android app built with Kotlin and Android SDK views (no browser or WebView). It includes five screens: Overview, Transactions, Budgets, Reports, and Settings. Transactions are stored locally in SQLite on the device.

## Open in Android Studio
1. Open Android Studio and choose **Open**.
2. Select this repository folder (the folder containing `settings.gradle.kts`).
3. Allow Gradle sync to finish, then select an emulator or Android phone and press **Run ▶**.

Requirements: Android Studio with Android SDK 35 and JDK 17. The first Gradle sync needs an internet connection to download the Android Gradle Plugin.

## Where things live

- `MainActivity.kt` builds the screens and handles button taps.
- `FinanceDatabase.kt` reads and writes transactions in SQLite.
- `Transaction.kt` describes one income or expense entry.
- `app/build.gradle.kts` contains the Android app settings.

The app keeps transaction amounts signed: expenses are negative, and income is positive. Budget limits and the selected currency are stored in Android preferences.
