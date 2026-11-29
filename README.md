# PennyTrack – Personal Finance & Budget Tracker

Android app (Java + XML) with Firebase Auth, Firebase Realtime Database, SQLite, MPAndroidChart.
Five tabs (TabLayout + ViewPager2): Home, Income (credit), Expenses (debit), Budgets, Reports.
Notifications screen opens from the bell icon on Home.

## Setup (5 minutes)
1. Open this folder in Android Studio (Koala 2024.1.1 or newer, JDK 17).
2. Create a Firebase project -> add an Android app with package `com.pennytrack.app`.
3. Download `google-services.json` and replace `app/google-services.json`.
4. Firebase console -> Authentication -> enable **Email/Password**.
5. Firebase console -> Realtime Database -> create database -> Rules:
```json
{
  "rules": {
    "users": {
      "$uid": {
        ".read": "$uid === auth.uid",
        ".write": "$uid === auth.uid"
      }
    }
  }
}
```
6. Sync Gradle and run.

## Data layout (Firebase = mirror of SQLite)
users/{uid}/profile, transactions, categories, budgets, notifications
