# Groove v3.1 — Daily Hunter Quest Power Pack

A sleek, offline-first **Kotlin + Jetpack Compose (Material 3)** daily bodyweight workout app inspired by the **Solo Leveling Daily Quest System** — built for **3:00 PM daily continuous training**, with **custom vector workout logos**, **countdown timers**, **5-axis Web Radar chart**, **Body Evolution Simulator**, **scrollable graphs & 16-week calendar**, **Achievements XP**, **Grace Shields**, **CSV logs**, and **full JSON Backup/Restore**.

## Download APK

Download the latest prebuilt APK from **[GitHub Releases](https://github.com/secretrecipeburger-del/groove-gtg-android/releases)**.

```bash
adb install -r groove-gtg-v3.1.0.apk
```

## What's New in v3.1.0 (Power Pack)
- **Per-Exercise `Easy / Perfect / Hard`**: rate individual workouts independently inside the rep/timer dialog without affecting the others (and zero double-adjustment with the overall session rating).
- **Real Achievement XP & Unlock Popups**: unlocking any of the 9 Hunter Achievements actually awards its bonus XP and shows an **Achievement Unlocked** celebration dialog.
- **Real Grace Shield Streak Protection**: earn 1 shield per 7 cleared days (max 2 reserve) — automatically bridges a single missed day to protect your streak and highlights protected days on the calendar.
- **Upgraded Plank / Hold Timer**: **Keep Screen On** during holds, optional **`3-2-1` prep countdown**, **halfway chime + haptic pulse**, and inline `Easy / Perfect / Hard` claim chips.
- **Calendar Day Tap Inspector**: tap any tile on the 16-week calendar to inspect that exact day's logged exercises, ratings, XP, and Shield status.
- **Weight & BMI Trend Graph**: logs daily weight entries and plots a clean trend chart with quick `+ Log` action.
- **Reboot-Safe 3:00 PM Alarm + Notification Actions**: `BOOT_COMPLETED` receiver preserves your daily alarm after restarts, plus **`Start Now`** and **`Snooze 15m`** buttons.
- **Full JSON Backup & Restore** alongside daily auto-saved CSV logs.

## Build Locally

```bash
gradle testDebugUnitTest assembleDebug
# APK output: app/build/outputs/apk/debug/app-debug.apk
```
