# Heritage Hub testing evidence

## Scope and environment

The eight cases below assess rotation calculations, validation and persistence. A pass applies to the stated objective and verification method. A JVM calculation test alone does not establish that the complete Android workflow passed.

- **Build** — Debug application, minimum SDK 24, target SDK 37.
- **Device** — Isolated Pixel 4 Android emulator, API 36, 1080 × 2280 pixels. No physical device was used.
- **Display configurations** — 440 dpi (approximately 393dp wide) at 100% font scale and 540 dpi (320dp wide) at 130%. Both use the same emulator. Portrait and landscape were inspected.
- **Evidence** — [Local logic tests](../app/src/test/java/com/example/stesenwarisan/logic/), [Android tests](../app/src/androidTest/java/com/example/stesenwarisan/) and [reviewed screenshots](screenshots/).

## Required test cases

The station count selects the first N entries in Planner order. The first five are Drawbridge Terengganu, Pasar Payang, Kampung Cina, Kampung Losong and Masjid Kristal. Nine selects the entire resource list. Times use the 24-hour clock. The three numeric durations are visit, transition and available minutes, in that order.

| ID | Category | Objective | Inputs | Expected result | Actual result | Status | Verification method |
|---|---|---|---|---|---|---|---|
| T01 | Normal | Check a complete reference rotation | 3 groups, 3 stations, 8/2/30, 09:00 | 3 rounds, 24 + 4 = 28 min, 09:28, 2 spare, 9 conflict-free assignments | 3 rounds, 24 visit and 4 transition minutes, 28 total, 09:28, 2 spare. All 9 assignments passed uniqueness and coverage checks. | PASS | PlannerFormTest.referenceUsesResourceOrder and [emulator result](screenshots/schedule-result.png) |
| T02 | Normal | Rotate fewer groups than stations | 2 groups, 4 stations, 10/3/60, 10:00 | 4 rounds, 40 + 9 = 49 min, 10:49, 11 spare, 8 assignments | 4 rounds, 40 visit and 9 transition minutes, 49 total, 10:49, margin +11, 8 assignments | PASS | JVM calculation and coverage checks in twoGroupsUseFourStations |
| T03 | Normal | Generate and save an over-time plan | 3 groups, 3 stations, 8/2/25, 09:00 | 28 min, 09:28, 3 extra minutes, complete saved timetable | 28 min, 09:28 and 3 extra minutes. All 3 rounds matched the reference. The app reported a successful save and the saved result opened in the Sharesheet. | PASS | shortfallKeepsEveryRound, SchedulePreferencesTest.exactAndOvertime and [emulator](screenshots/overtime.png) |
| T04 | Normal | Check five-station exact fit | 5 groups, 5 stations, 5/1/29, 14:00 | 5 rounds, 25 + 4 = 29 min, 14:29, exact fit, 25 assignments | 5 rounds, 25 visit and 4 transition minutes, 29 total, 14:29, exact fit, 25 assignments | PASS | JVM calculation and coverage checks in fiveStationsFillTheSession |
| T05 | Boundary | Test the shortest valid session | 1 group, 1 station, 1/0/1, 08:00 | 1 round, 1 assignment, 1 minute, no transition, 08:01, exact fit | 1 round and assignment, 1 required minute, 0 transition minutes, 08:01, exact fit | PASS | JVM calculation and coverage checks in oneMinuteSession |
| T06 | Boundary | Test the largest station selection | 9 groups, 9 stations, 8/2/90, 09:00 | 9 rounds, 72 + 16 = 88 min, 10:28, 2 spare, 81 conflict-free assignments | 9 rounds, 72 visit and 16 transition minutes, 88 total, 10:28, margin +2. All 81 assignments passed coverage and conflict checks. | PASS | PlannerFormTest.allNine and Android storage test replaceWithNineStations |
| T07 | Invalid | Protect the previous plan when groups exceed stations | Save T01, then 5 groups, 3 stations, 8/2/30, 09:00 | Group error, no new timetable, original record retained | Planner displayed the [group count error](screenshots/validation.png). No result opened. The saved file checksum matched T01. | PASS | tooManyGroups and emulator Generate action with SHA-256 comparison |
| T08 | Invalid | Protect the previous plan when no station is selected | Keep T01, then 3 groups, 0 stations, 8/2/30, 09:00 | Station error, no new timetable, original record retained | The error requested at least one exhibit station. Planner stayed open and the checksum matched T01. | PASS | clearedSelection and emulator Clear all and Generate actions with SHA-256 comparison |

T02, T04 and T05 were verified at the calculation layer. T06 also exercised Android storage. Full manual data entry for those four cases is pending.

## Automated results

| Suite or task | Passed | Failed | Skipped | Evidence or limitation |
|---|---:|---:|---:|---|
| Local JUnit | 53 | 0 | 0 | 23 scheduler, 13 planner form, 3 load, 10 formatter, 3 academic configuration and 1 sample test |
| Direct AndroidJUnitRunner | 14 | 0 | 0 | 7 storage, 3 sharing, 3 About and theme, 1 application context |
| Debug APK | — | — | — | assembleDebug succeeded |
| Gradle connectedDebugAndroidTest | — | — | — | BLOCKED before execution by access denial on the test debug keystore lock |
| Android Lint | — | — | — | BLOCKED while downloading lint-gradle 32.5.3 from Google Maven |

The direct instrumentation run used a previously built test APK for the unchanged Android test sources and the current debug application. Android SDK apksigner verified both APK signatures and matching signer certificates before installation. The Gradle connected task did not complete. No signing-validation task was excluded from the Gradle attempts.

Run the commands in [README section 13](../README.md#13-testing) to repeat the Gradle checks. Local XML reports are generated in `app/build/test-results/testDebugUnitTest/`.

## Additional checks

| Check | Expected behaviour | Observed result | Method |
|---|---|---|---|
| Validation | Reject missing, negative, zero where disallowed, decimal, non-numeric and overflowing values. Accept surrounding whitespace and zero transition. | Field and parser assertions passed. Correcting the group count removed its visible error. | JVM and emulator |
| Midnight | 23:50 plus 28 minutes ends at 00:18 the next day | Next-day formatting passed in scheduler, export and restored plan tests. | JVM and Android |
| Station selection | Select all and Clear all update the counter | 9 of 9 and 0 of 9 were displayed. The first three labels gave 3 of 9. | Emulator |
| Reset and restart | Retain T01 after a confirmed reset and relaunch | Checksum remained unchanged after reset. [Saved Plan](screenshots/saved-plan.png) displayed the original timestamp and result after a cold start. | Emulator |
| Load and edit | Restore inputs without generating another plan | Loading returned to Planner with the original groups, stations and timing. Changing available minutes to 25 produced T03 on Generate. | Emulator |
| Sharing and copying | Use identical plain text, preserve the record | Payload tests passed. The native Sharesheet opened for a retrieved plan. Cancelling retained the checksum. No message was sent. | Android tests and emulator |
| Delete | Cancel preserves the record and confirmation removes it | Cancel left the checksum unchanged. Confirmation displayed the empty state. Only an isolated test plan was removed. | Emulator and Android tests |
| Malformed storage | Preserve invalid records and prevent display as valid plans | Truncated, unsupported, inconsistent and incomplete records returned Unreadable and retained the original bytes. | Android storage tests |
| About | Keep sections independent, restore them and use the correct repository URI | Recreation, programme code, copyright and optional local field comparisons passed. Both link actions matched the expected GitHub URI under an activity monitor. | Android tests |
| Theme | Respect a manual override after restart | A cold launch displayed dark mode while Android was set to light. Three station selections and timings survived the earlier theme change. | Emulator and Android tests |
| Layout and navigation | Keep text readable and preserve the result during rotation | At 320dp and 130% font scale, station labels wrapped and schedule rows remained separate. Landscape retained assignments. Back returned to Planner. The native time picker opened and could be cancelled. | Emulator |
| Launcher | Display the original house without clipping | The green and white house appeared on the [home screen](screenshots/home.png) and in the [app drawer](screenshots/launcher-icon.png). Pixel Launcher abbreviated the text label. | API 36 circular mask |

## Outstanding manual testing

- Repeat T02, T04, T05 and T06 through the full Planner interface. Check all nine rounds and the longest station label at maximum font size.
- Repeat the eight workflows on another device or system image. Check API 24/25 legacy icons, themed icons on a compatible launcher, and square and squircle masks.
- Check TalkBack focus order, keyboard navigation, very large fonts and landscape keyboard behaviour. Verify a confirmed time change and restart after a device reboot.
- Check clipboard paste in an isolated editor. The automated test checks ClipData content. External delivery and live repository availability were outside this run.
- Run Lint and rebuild the instrumentation APK with an accessible signing lock and dependency repository. Review any diagnostics.
