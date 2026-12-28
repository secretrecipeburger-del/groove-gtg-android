# Groove v2.0 — Daily Hunter Quest Android App

A sleek, minimal-scroll **Kotlin + Jetpack Compose (Material 3)** daily bodyweight workout app inspired by the **Solo Leveling Daily Quest System** — designed for **daily continuous training (no rest days)** at **3:00 PM**, with **custom vector workout logos**, **built-in countdown timers**, and **Easy / Perfect / Hard auto-progression**.

## Download APK

Download the latest prebuilt APK from the **[Releases](https://github.com/secretrecipeburger-del/groove-gtg-android/releases)** tab on GitHub.

```bash
adb install -r groove-gtg-v2.0.0.apk
```

## What's Inside (v2.0.0)

### 1. Daily Quest (`Quest` tab) — Zero-Clutter Hunter System
- Sleek obsidian **System Window** dark theme (with Light/Dark toggle in the header).
- **Hunter Rank & XP System**: `E-RANK` → `D` → `C` → `B` → `A` → `S-RANK` (`+15 XP` per exercise, `+50 XP` Quest Clear bonus, `+10 XP` calibration bonus).
- **8 Preloaded Balanced Workouts** (with custom minimalist **vector logos**, zero emojis):
  - Push-ups (`20 reps`, Push / `STR`)
  - Pull-ups (`5 reps`, Pull / `BACK`)
  - Chin-ups (`6 reps`, Pull / `BACK`)
  - Pike Push-ups (`8 reps`, Push / `STR`)
  - Squats (`30 reps`, Legs / `AGI`)
  - Reverse Crunch (`15 reps`, Core / `VIT`)
  - Hanging Knee Raise (`10 reps`, Core / `VIT`)
  - Plank (`45 sec` **countdown timer**, Core / `VIT`)
- **Built-in Countdown Timer** for timed holds (`Plank` + any custom hold): Start / Pause / Reset / `+5 sec`, audio chime + haptic feedback, auto-completes the quest item.
- **Post-Workout Auto-Calibration (`Easy` / `Perfect` / `Hard`)**:
  - `Easy` → Gently increases tomorrow (`+2` high-rep, `+1` low-rep, `+5s` timer)
  - `Perfect` → Safe daily micro-progression calibrated for **7 days/week** (`+1` every 2–3 Perfect days)
  - `Hard` → Auto-eases tomorrow (`-2` / `-1` / `-5s`) to keep daily consistency injury-free.

### 2. Workout Plan (`Workout` tab)
- **Daily 3:00 PM Workout Alarm** (native time picker + enable/disable switch — replaces rest timers).
- Add/edit/remove exercises with **9 custom vector logos**, `Reps` vs `Timer (sec)` type, category (`STR`, `BACK`, `AGI`, `VIT`), and optional Goal target.

### 3. Hunter Stats (`Stats` tab)
- Rank, Level, XP bar, Streak, Best Streak, Quests Cleared.
- **Attribute Balance Bars** (`STR` / `BACK` / `AGI` / `VIT`).
- **Daily Growth Forecast Line Chart** (actual progression + conservative 30/60-day daily projection + Goal line & ETA weeks).
- **28-Day Quest Log Heatmap**.

## Build Locally

```bash
gradle testDebugUnitTest assembleDebug
# APK output: app/build/outputs/apk/debug/app-debug.apk
```
