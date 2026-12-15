# Heritage Hub

An Android Rotation Planner for School Heritage Exhibitions

## 1. Project Overview

Heritage Hub helps teachers organise student groups visiting exhibition stations. A teacher selects stations, enters session timings and generates a timetable showing where each group should be in each round. The app calculates whether all visits fit within the session. Scheduling and local storage work offline.

## 2. Problem Statement

A manual timetable can put two groups at one station, assign unequal visits or omit a station. Recalculating every start and finish time after a change introduces further opportunities for mistakes. Teachers also need to account for movement between stations before deciding whether the exhibition can finish on time.

## 3. Objectives

- Give each group one visit to every selected station without conflicts.
- Calculate the total duration, finish time and remaining time or shortfall.
- Keep the latest valid schedule available offline for retrieval and editing.
- Provide a readable timetable that teachers can share or copy.

## 4. Target Users

Teachers and facilitators managing school heritage exhibitions.

## 5. Application Features

- **Planner** accepts the group count, start time, station selection, minutes per station, transition minutes and available session minutes. A native time picker, checkboxes, Select all, Clear all, a live selection counter and field-level validation support data entry.
- **Exhibit stations** appear in a fixed order. The nine labels are Drawbridge Terengganu, Pasar Payang, Kampung Cina, Kampung Losong, Masjid Kristal, Pantai Pandak, Pantai Batu Buruk, Muzium Negeri Terengganu and Kompleks Kraf Noor Arfa (NACC).
- **Schedule** displays circular rotations, group assignments, round times and a session feasibility summary. A shortfall still produces a complete timetable. Times crossing midnight include a day indicator.
- **Saved Plan** automatically retains the latest successfully saved schedule and timestamp. Expand rounds independently, load the inputs into Planner for editing or confirm deletion. Resetting Planner leaves the saved record intact.
- **Sharing** opens the Android Sharesheet or copies the same plain-text schedule to the clipboard. The user chooses the recipient and completes the sharing action.
- **About** contains expandable application, disclaimer and academic sections, a repository link and a Dark Mode switch. The app follows the system theme until the first manual selection, then remembers that choice.

## 6. Technology Stack

| Technology | Use |
|---|---|
| Kotlin | Application logic and Android screen controllers |
| Android XML Views | Scrollable layouts, fragments and vector drawables |
| Android Studio | Development, SDK management and emulation |
| Material Components 1.14.0 | Form fields, cards, buttons, switch and bottom navigation |
| SharedPreferences | Private local schedule and theme settings |
| Android Intents | Text sharing and opening the repository |
| JUnit 4.13.2 | Local JVM tests |
| AndroidX Test | AndroidJUnitRunner, ActivityScenario and instrumentation |
| Gradle Kotlin DSL | Gradle 9.6.0 wrapper and Android Gradle Plugin 9.5.3 |
| Android SDK | Minimum 24, compile and target 37 |

## 7. Application Screenshots

These captures come from an isolated Pixel 4 emulator running Android API 36. The compact dark-mode capture uses 130% font scaling. Personal details remain collapsed.

| Planner | Schedule | Saved Plan |
|---|---|---|
| <img src="docs/screenshots/planner.png" width="230" alt="Planner inputs and station selection"> | <img src="docs/screenshots/schedule-result.png" width="230" alt="Two minutes remaining and round assignments"> | <img src="docs/screenshots/saved-plan.png" width="230" alt="Saved timestamp and expanded first round"> |
| **About** | **Dark mode** | **Validation** |
| <img src="docs/screenshots/about.png" width="230" alt="Collapsed About sections and theme switch"> | <img src="docs/screenshots/dark-mode.png" width="230" alt="Compact dark Planner with larger type"> | <img src="docs/screenshots/validation.png" width="230" alt="Group count exceeds selected stations"> |
| **Time shortfall** | **App drawer** | **Home screen** |
| <img src="docs/screenshots/overtime.png" width="230" alt="Three extra minutes required"> | <img src="docs/screenshots/launcher-icon.png" width="230" alt="Heritage house icon in the app drawer"> | <img src="docs/screenshots/home.png" width="230" alt="Heritage Hub shortcut on the home screen"> |

## 8. Scheduling Algorithm

The scheduler assigns zero-based indexes to groups and stations. Index 0 represents the first group or station. Each new round advances every group by one station.

```text
stationIndex = (groupIndex + roundIndex) % stationCount
```

The modulo operator returns the remainder after division. With three stations, index 3 wraps to 0. Adding the same round offset to distinct starting indexes preserves their separation. If there were more groups than stations, at least two groups would need the same station. The validator rejects that input.

The number of rounds equals the station count. Across those rounds, each group visits every index exactly once, including when some stations are unoccupied in a round.

Excerpt from [RotationScheduler.kt](app/src/main/java/com/example/stesenwarisan/logic/RotationScheduler.kt):

```kotlin
val assignments = List(input.groupCount) { groupIndex ->
    // Wrap back to station zero when the group reaches the end.
    val stationIndex = ((groupIndex.toLong() + roundIndex) % stationCount).toInt()
    GroupAssignment(groupIndex + 1, stations[stationIndex])
}
```

```text
Required minutes = (Station count × Visit minutes)
                 + ((Station count - 1) × Transition minutes)

Time margin = Available minutes - Required minutes
```

Groups visit stations simultaneously. Transitions occur only between rounds, so the last visit ends the session. A positive margin is spare time, zero is an exact fit and a negative margin indicates how many additional minutes are required. Calculations use Long arithmetic to accommodate large durations.

## 9. Example Schedule

**Worked example.** Three groups start at 09:00. Each visit lasts 8 minutes, with 2 minutes between visits and 30 minutes available.

1. Drawbridge Terengganu
2. Pasar Payang
3. Kampung Cina

| Round | Time | Group 1 | Group 2 | Group 3 |
|---|---|---|---|---|
| 1 | 09:00–09:08 | Drawbridge Terengganu | Pasar Payang | Kampung Cina |
| 2 | 09:10–09:18 | Pasar Payang | Kampung Cina | Drawbridge Terengganu |
| 3 | 09:20–09:28 | Kampung Cina | Drawbridge Terengganu | Pasar Payang |

Three rounds require 24 minutes of visits and 4 minutes of transitions. The session finishes at **09:28** after **28 minutes**, leaving **2 minutes**.

## 10. Project Structure

Kotlin files below are relative to `app/src/main/java/com/example/stesenwarisan/`.

| File or directory | Responsibility |
|---|---|
| `HeritageApplication.kt`, `MainActivity.kt` | Apply the startup theme, host fragments and manage navigation and system insets |
| `PlannerFragment.kt`, `logic/PlannerForm.kt` | Read and validate form inputs, load plans and start generation |
| `logic/ScheduleValidator.kt`, `logic/RotationScheduler.kt` | Validate scheduling rules, calculate rotations and format time |
| `model/` | ScheduleInput, GroupAssignment, ScheduleRound, ScheduleResult and session status |
| `ScheduleFragment.kt`, `ScheduleRenderer.kt` | Restore and display the current result and render shared timetable cards |
| `SavedFragment.kt`, `storage/SchedulePreferences.kt` | Save a versioned JSON record, validate it on retrieval and rebuild the timetable |
| `sharing/ScheduleTextFormatter.kt`, `sharing/ScheduleShareHelper.kt` | Format the timetable and prepare the native share and clipboard actions |
| `AboutFragment.kt`, `AcademicDetails.kt`, `storage/ThemePreferences.kt` | About sections, optional local information and persistent theme selection |

Layouts and launcher resources are under `app/src/main/res/`. Local and device tests are under `app/src/test/` and `app/src/androidTest/` respectively.

## 11. Installation and Setup

1. Install Android Studio with support for the Android Gradle Plugin version above. Use a compatible Gradle JDK, such as Android Studio's bundled runtime.
2. In SDK Manager, install Android SDK Platform 37, Android SDK Build-Tools and Platform-Tools. Install the emulator and an API 24 or newer system image if required.
3. Clone the repository.

```powershell
git clone https://github.com/rhfzdn/HeritageHub.git
cd HeritageHub
```

4. Open the repository root in Android Studio and synchronise Gradle. The internal project name may appear as `StesenWarisan`. The first build requires access to download the Gradle distribution and dependencies.
5. Select the `app` configuration and a running emulator or USB-debugging-enabled Android device. Click **Run**.
6. To build a debug APK from Windows PowerShell, run the wrapper at the project root.

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## 12. Academic Configuration and Privacy

The app compiles without the optional private file. Public programme and course information remains available when personal fields are absent. To personalise a local submission, copy [academic.example.properties](academic.example.properties) from the repository root only if the destination does not already exist.

```powershell
New-Item -ItemType Directory -Force app/src/main/assets | Out-Null
if (!(Test-Path app/src/main/assets/academic.properties)) {
    Copy-Item academic.example.properties app/src/main/assets/academic.properties
}
```

Edit only `app/src/main/assets/academic.properties` locally. Example values:

```properties
fullName=Example Student
studentId=0000000000
group=Example Group
```

Git ignores the private file. Schedule storage and export use exhibition data only. **A personalised APK contains the supplied academic information in its assets. Keep that APK private.** Review staged files and screenshots before publication.

## 13. Testing

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

Use an isolated emulator for device tests. [Testing evidence](docs/TESTING.md) separates expected outcomes from observed results.

- **Automated results.** 53 local tests passed across validation, scheduling, planner restoration, export and optional configuration. The debug build succeeded. Direct AndroidJUnitRunner execution passed 14 tests covering storage, share and clipboard payloads, theme settings, About and application context.
- **Manual checks.** An isolated API 36 emulator exercised scheduling, validation, saved plan management, the Sharesheet, dark mode, rotation and responsive layouts at two display densities.
- **Blocked checks.** Lint dependency resolution and the Gradle connected runner were blocked. The direct run used the existing signed test APK with the current debug app. Additional device and launcher checks remain outstanding.

## 14. Known Limitations

- Groups cannot outnumber the selected stations. The nine station labels are predefined.
- Only the latest valid saved schedule is retained. There is no online synchronisation.
- Duration estimates assume uniform visit and transition times. The app has no live travel or venue availability data.
- A manual theme selection persists until the user changes it again. The switch offers light and dark choices.

## 15. Educational Disclaimer

Heritage Hub is an educational planning utility designed for school heritage exhibitions. The listed locations are used as exhibition station labels. Generated schedules are estimates based on user-provided inputs and do not represent actual travel times, venue availability or official tourism information.

## 16. Academic Context

Heritage Hub was developed for an individual academic assignment.

| Field | Details |
|---|---|
| Course | ICT602 – Mobile Technology and Development |
| Programme | Bachelor of Computer Science (Honours) Mobile Computing |
| Theme | Education and Culture |
