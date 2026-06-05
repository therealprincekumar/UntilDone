<div align="center">

# UntilDone

### Great plans deserve relentless execution.

**A local-first Android productivity app with focus tracking, mission progress, and explainable on-device insights.**

<br/>

![Android](https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-local-003B57?style=flat&logo=sqlite&logoColor=white)
![Privacy](https://img.shields.io/badge/Privacy-local--first-black?style=flat)

</div>

---

## Preview

<div align="center">
<table>
  <tr>
    <td align="center"><b>Login</b></td>
    <td align="center"><b>Signup</b></td>
    <td align="center"><b>Dashboard</b></td>
    <td align="center"><b>Focus Timer</b></td>
  </tr>
  <tr>
    <td><img src="Project_Report/screenshots/login_screen.png" width="190"/></td>
    <td><img src="Project_Report/screenshots/signup_screen.png" width="190"/></td>
    <td><img src="Project_Report/screenshots/home_dashboard_screen.png" width="190"/></td>
    <td><img src="Project_Report/screenshots/focus_timer_screen.png" width="190"/></td>
  </tr>
  <tr>
    <td align="center"><b>Mission Status</b></td>
    <td align="center"><b>Missions</b></td>
    <td align="center"><b>Insights</b></td>
    <td align="center"><b>Settings</b></td>
  </tr>
  <tr>
    <td><img src="Project_Report/screenshots/mission_status_screen.png" width="190"/></td>
    <td><img src="Project_Report/screenshots/missions_list_screen.png" width="190"/></td>
    <td><img src="Project_Report/screenshots/insights_screen.png" width="190"/></td>
    <td><img src="Project_Report/screenshots/settings_screen.png" width="190"/></td>
  </tr>
</table>
</div>

---

## What UntilDone Does

UntilDone is built around a simple loop: create a mission, work on it, log progress, and let the app tell you what needs attention next.

- **Missions:** create goal-like work units with a target, daily minimum, optional daily maximum, progress unit, and category tag.
- **Focus timer:** run focused work blocks and save completed focus sessions automatically.
- **Progress logging:** record mission progress against daily targets and mission-level history.
- **Missions board:** see active and completed missions separately.
- **Insights:** view execution points, streaks, weekly consistency, Smart Plan recommendations, and forecast signals.
- **Smart Plan:** get an explainable next-mission recommendation with risk level, forecast, focus block, and reason text.
- **Backup and restore:** export local JSON backups and restore through the Android file picker.
- **Local-first privacy:** personal productivity data stays on the device unless the user explicitly exports a backup.

---

## DSAI Alignment

This project is framed as:

**UntilDone: A Local-First Productivity Analytics and Rule-Based Recommendation System**

The DSAI contribution is the insight layer over the app's behavioral data. UntilDone converts private user activity into structured signals, then uses deterministic forecasting and recommendation heuristics to support better planning decisions.

The app stores and analyzes:

- `journeys`: mission targets, progress, daily targets, time spent, and completion state.
- `daily_logs`: daily progress, focus minutes, and number of missions worked on.
- `journey_progress_logs`: mission-specific progress history for per-mission forecasting.
- `focus_sessions`: completed focus blocks and timestamps.

The insight engine computes:

- recent progress and focus activity over rolling windows;
- weekly consistency and momentum scores;
- mission-level progress series;
- exponential moving average pace;
- linear trend slope;
- predicted days to completion;
- heuristic risk score and risk level;
- explainable next-mission ranking;
- suggested focus duration based on history and risk.

The system is intentionally transparent. It does not claim to train a black-box model. The recommendation is rule-based, local, explainable, and testable.

---

## Architecture

```text
Jetpack Compose UI
        |
        v
MainActivity + Screens
        |
        v
AppDatabase (SQLiteOpenHelper)
        |
        +--> users
        +--> journeys
        +--> daily_logs
        +--> journey_progress_logs
        +--> focus_sessions
        |
        v
ProductivityInsightEngine
        |
        v
Smart Plan + Forecast Signals UI
```

Key implementation files:

- `app/src/main/java/com/therealprince/untildone/MainActivity.kt`
- `app/src/main/java/com/therealprince/untildone/data/AppDatabase.kt`
- `app/src/main/java/com/therealprince/untildone/data/ProductivityInsightEngine.kt`
- `app/src/main/java/com/therealprince/untildone/ui/screens/AnalyticsScreen.kt`
- `app/src/main/java/com/therealprince/untildone/ui/screens/FocusTimerScreen.kt`
- `app/src/main/java/com/therealprince/untildone/ui/screens/JourneyDetailScreen.kt`
- `app/src/main/java/com/therealprince/untildone/ui/screens/SettingsScreen.kt`

---

## Privacy Model

UntilDone has no backend for productivity analytics. User accounts are local to the device, and passwords are stored as SHA-256 hashes in the local SQLite database.

Backups are written as JSON files under:

```text
Internal Storage/UntilDone/<user-name>/backup/
```

Manual backups are kept, while automatic backups retain the latest few generated files. Restore remaps mission progress logs to restored mission IDs so the forecast history remains usable after import.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Persistence:** SQLite through `SQLiteOpenHelper`
- **Serialization:** Gson for backup export/import
- **Architecture:** local data layer plus pure Kotlin insight engine
- **Minimum SDK:** Android 11, API 30
- **Target SDK:** API 36
- **Package:** `com.therealprince.untildone`

---

## Getting Started

Clone the repository:

```bash
git clone https://github.com/therealprince/UntilDone.git
cd UntilDone
```

Open the project in Android Studio, let Gradle sync, and run the `app` configuration on an Android 11+ device or emulator.

No Firebase project, cloud service, API key, or `.env` file is required for the local app flow.

You can also build from the terminal:

```bash
./gradlew assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

---

## Testing

Run unit tests:

```bash
./gradlew testDebugUnitTest
```

On Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest
```

The key DSAI-facing tests live in:

```text
app/src/test/java/com/therealprince/untildone/data/ProductivityInsightEngineTest.kt
```

---

## Academic Artifacts

The repository includes IIT Guwahati Term Project materials under `Project_Report/`:

- `Project_Report/main.tex`: LaTeX project report source.
- `Project_Report/main.pdf`: compiled report.
- `Project_Report/UntilDone_Project_Presentation.pptx`: project presentation deck.
- `Project_Report/screenshots/`: updated app screenshots used in the presentation and README.

The report and presentation position UntilDone as a DSAI-relevant Term Project through behavioral analytics, time-series feature extraction, forecasting heuristics, risk scoring, and explainable recommendations.

---

## Project Status

Current version: `1.1`

Implemented:

- local authentication;
- mission creation and progress tracking;
- focus timer and focus-session logging;
- analytics screen and Smart Plan card;
- mission-level progress history;
- backup and restore;
- settings and account reset/delete flows;
- project report and presentation artifacts.

Potential next steps:

- calibrate heuristic weights using longer-term user data;
- add forecast-error tracking;
- measure recommendation acceptance;
- improve backup encryption;
- add richer export options for personal analytics.

---

## License

This repository currently does not include a separate license file. Add one before distributing or reusing the project outside academic submission contexts.

---

<div align="center">

**Great plans deserve relentless execution.**

</div>
