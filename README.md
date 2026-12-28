# Groove v3.0 — Ultimate Daily Hunter Quest Android App

A sleek, offline-first **Kotlin + Jetpack Compose (Material 3)** daily bodyweight workout app inspired by the **Solo Leveling Daily Quest System** — built for **3:00 PM daily continuous training**, with **custom vector workout logos**, **built-in countdown timers**, **5-axis Web Radar chart**, **interactive Body Evolution Simulator**, **horizontally scrollable charts & 16-week calendar**, **Achievements**, **Settings**, and **Daily CSV Log Export**.

## Download APK

Download the latest prebuilt APK from the **[Releases](https://github.com/secretrecipeburger-del/groove-gtg-android/releases)** tab on GitHub.

```bash
adb install -r groove-gtg-v3.0.0.apk
```

## What's New in v3.0.0
- **5-Axis Web Radar Chart** (`STR`, `PULL`, `AGI`, `VIT`, `DISC`) showing real-time Hunter balance.
- **Interactive Body Evolution Simulator**: stylized athlete silhouette driven by your **Weight (kg)**, **Height (cm)**, live **BMI**, actual muscle progress, **`−` / `+` Build Offset** to match your current body, and **`Now | +30d | +90d | +180d`** forecast preview.
- **Horizontally Scrollable Growth Line Chart & 16-Week Calendar Heatmap**: swipe left/right across past months and 90-day future projections.
- **Daily CSV Log Export**: auto-save daily CSV logs, **Save CSV…** to phone storage (SAF), and one-tap **Share CSV** (`FileProvider`).
- **Dedicated `Settings` Tab**: Body Profile, BMI, `−`/`+` offset, **Progression Speed** (`Gentle` / `Balanced` / `Steady`), Daily Alarm time (`3:00 PM`), Dark/Light Theme, CSV controls, and safe reset.
- **Hunter Achievements** (9 progress-tracked badges with XP rewards) + **Personal Records strip**.
- **Joy & Surprise Upgrades**: **Level-Up Celebration Dialog**, **radial spark burst** on clearing all 8 Daily Quests, **Grace Shields** (earned every 7 cleared days), and rotating **Daily System Quotes**.

## Build Locally

```bash
gradle testDebugUnitTest assembleDebug
# APK output: app/build/outputs/apk/debug/app-debug.apk
```
