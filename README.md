# Groove — Grease the Groove Android App

A clean, offline-first **Kotlin + Jetpack Compose (Material 3)** Android app built around **Grease the Groove (GtG)** strength training: frequent, sub-maximal, crisp sets spaced throughout the day—with built-in **anti-burnout satisfaction** so you finish feeling great instead of over-pushing.

## Download APK

Grab the latest prebuilt APK from the **Releases** tab on GitHub (or from **Actions → Build Android APK** artifacts).

```bash
adb install -r app-debug.apk
```

## Features (v1.1.0)

### 1. Today — Calm Execution & Anti-Burnout Guardrails
- **Workout emojis** on switcher chips and readiness ring (`🧗 Pull-ups`, `💪 Push-ups`, plus 16 curated emojis for custom exercises).
- **Live Readiness & Cooldown Ring** (`READY`, `RESTING` countdown, or `DONE ✓`).
- **Daily Sweet-Spot Progress Bar** — aims for **5–6 healthy days/week** (rest days are encouraged, not shamed!).
- **Groove Complete Celebration Card** — once you hit your daily target sets, the app gives you a clear, satisfying finish line (*"That's enough signal — rest and let strength settle overnight"*).
- **Smart Fatigue Guardrails**:
  - Soft warning if you try logging `>70%` of your max reps.
  - Logging a `Grindy` set automatically adds `+15 min` recovery time.
  - Logging **2 consecutive `Grindy` sets** shows a gentle **Smart Stop Check**.
- Local Android **rest reminder notifications** (`AlarmManager.setAndAllowWhileIdle` + Android 13+ permission support) and Snackbar **Undo**.

### 2. Exercises — Emoji Picker, Targets & Retests
- Pick from 16 curated workout emojis.
- Set strict **Max reps**, optional **Goal max reps**, working intensity (`30%–65%`), rest interval (`15–90m`), and daily sweet-spot sets (`3–15`).
- Shows estimated **days to goal** at a steady GtG pace.
- **Log Max Retest** workflow automatically updates GtG target reps and flags movements due for a retest after 14 days.

### 3. Analytics — Visual Proof You're on the Right Path
- **Strength Max Projection Line Chart** (`Canvas`): solid line for recorded retests + dashed conservative **30-day & 60-day estimate** + horizontal Goal line + ETA in weeks.
- **Confidence Metrics**: Total reps, **Fresh Quality %** (`Snappy` + `Solid`), and Best streak.
- **Week-over-Week Trend Card** comparing the last 7 days vs prior 7 days.
- **7-Day Total Reps Bar Chart** & **28-Day Consistency Heatmap**.
- **Quiet Milestones ("Brick by Brick")**: `First Groove`, `100 Reps`, `Crisp Form`, `5-Day Rhythm`, `500 Bricks`, `Level Up PR`.

## Build Locally

```bash
gradle testDebugUnitTest assembleDebug
# APK output: app/build/outputs/apk/debug/app-debug.apk
```
