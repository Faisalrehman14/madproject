# Penny — Android expense tracker

Penny is a native Android app built with Kotlin and Android SDK views (no browser or WebView). It includes five screens: Overview, Transactions, Budgets, Reports, and Settings. Transactions are stored locally in SQLite on the device.

## Open in Android Studio
1. Open Android Studio and choose **Open**.
2. Select this repository folder (the folder containing `settings.gradle.kts`).
3. Allow Gradle sync to finish, then select an emulator or Android phone and press **Run ▶**.

Requirements: Android Studio with Android SDK 35 and JDK 17. The first Gradle sync needs an internet connection to download the Android Gradle Plugin.

## Code files ka asaan intro

- `MainActivity.kt` app ki main file hai. Is mein paanch screens, buttons aur forms hain.
- `MoneyDatabase.kt` phone ke SQLite database mein records save, read aur delete karti hai.
- `MoneyEntry.kt` ek income ya kharch ka record batati hai: naam, category, amount aur date.
- `app/build.gradle.kts` Android app ki build settings rakhti hai.

Code mein Roman Urdu comments har main hissa ka kaam samjhate hain. App explain karte waqt pehle `MainActivity`, phir `MoneyEntry`, aur aakhir mein `MoneyDatabase` dikhayein.

The app keeps transaction amounts signed: expenses are negative, and income is positive. Budget limits and the selected currency are stored in Android preferences.
