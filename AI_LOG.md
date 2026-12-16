# AI Prompt & Verification Log — BaonCoach (ITMSD 1 Final Project)

> **Student:** Leonard Vince Cabillada • **ID:** 2023-2138 • **Section:** BSIT-3F
> **Deliverable (§7.9):** 3–5 key build prompts, ≥2 bugs/issues caught and fixed,
> and what was tested on device. **Before submitting:** keep the scaffold entries
> below, then add *your own* Week 15–18 Antigravity / Google AI Studio prompts
> and device-test results in §F/§D. Do not submit entries you cannot explain.

---

## A. Key prompts used with the AI coding assistant (scaffold, Dec 2026)

These are condensed from the actual instruction set used to generate this project
from the official guidelines (6 pages). Re-run/adjust them in Antigravity or
Google AI Studio if you regenerate any module, and record your variants in §F.

| # | Prompt (condensed) | What it produced / changed |
|---|---|---|
| P1 | "Based on the ITMSD 1 guidelines, build a Track C (Embedded Process AI) **Smart Weekly Allowance & Budget Coach** in Kotlin + Jetpack Compose Material 3: ≥4 screens, Gemini `generateContent` with `responseMimeType=application/json`, local persistence, custom icon, secure key via `local.properties`/in-app Settings, labelled Demo Mode. First check this PC's Android Studio/JDK/SDK and pin versions that actually build here." | Concept choice, environment check (Studio 2026.2.3, JDK 25, SDK 37), version pinning research (AGP 9.5.3/Gradle 9.6.0/Kotlin 2.4.21/BOM 2026.12.00) |
| P2 | "Design the data layer: Expense/CoachPlan models, a SharedPreferences+JSON repository, a Gemini REST client (header auth `x-goog-api-key`, timeouts, friendly errors, defensive JSON parsing with allowed-category validation) and a pure-Kotlin offline DemoCoach with keyword categorisation and a data-driven weekly plan." | `data/Models.kt`, `BudgetRepository.kt`, `GeminiClient.kt`, `DemoCoach.kt` + 6 JVM unit tests |
| P3 | "Build the Compose UI: Welcome onboarding, Home dashboard (allowance hero, savings goal, category bars), Add Expense with one-tap Smart Categorize (loading/error+retry/AI result cards/day stepper/48dp grids), Weekly Coach plan cards, History with search + detail screens with edit-category and delete-confirm, Settings with masked API-key field and Demo switch. Material 3 teal/amber theme, bottom navigation, correct system-back behaviour." | All `ui/*Screen.kt`, `CommonUi.kt`, `theme/Theme.kt`, custom vector icons + adaptive launcher icon |
| P4 | "The build failed: `Unresolved reference APPLICATION_KEY` in the ViewModel factory and Compose 1.13.1 requires compileSdk 37.1 while 37.0 is installed. Fix both with the smallest correct change and rebuild." | Captured-repository factory (§C Bug #2); `compileSdk { version = release(37) { minorApiLevel = 1 } }` (§C Bug #3) |
| P5 | "Write the submission pack: README with run/build/defense sections, M1 concept brief + Figma blueprint, and this AI log with real bugs and honest verification status (live Gemini still needs the student's own key test)." | `README.md`, `docs/M1_CONCEPT_BRIEF.md`, this file |
| P6 | "Create the Figma screens from the §3 blueprint (teal/amber tokens, Roboto, 412px frames): Welcome setup, Home, Add Expense, Weekly Coach, History, Expense Detail, Settings. Search the design system first; if no library assets exist on this plan, build with local tokens + a reusable primary-button component and validate structurally + visually." | Figma file `DwF5LJU4K5fC4V2pCVhbnq` — 7 editable frames, 753 descendants, Roboto asserted, zero image fills; Home/Add screenshots inspected and Demo-vs-Live chip coherence fixed (see §D) |

## B. Runtime prompts inside the app (the graded "prompt engineering")

Full texts: `app/src/main/java/com/dorsu/baoncoach/data/GeminiClient.kt`.

- **Categorize:** persona (BaonCoach for a Filipino student, PHP) + closed
  category/bucket lists + one-line tip/reason contract + grounding fields
  (allowance, last-7-days spend, goal/%). Output: `{category,bucket,tip,reason}`.
- **Weekly plan:** grounding = per-category totals + ≤25 recent expenses;
  contract = `{summary, allocations[≤5], tips[3–5], watchOuts[1–3]}`,
  percents sum to 100. Temperature 0.2 for stable, boring JSON.
- **Testing the prompts before coding (do this in Week 17):** paste each
  prompt into Google AI Studio with sample expenses (₱15 jeep, ₱149 meal,
  ₱100 load), confirm raw JSON, then vary one input and confirm the JSON
  changes sensibly. Record results in §F.

## C. Bugs / issues caught and fixed

| # | Found | Cause | Fix | Evidence |
|---|---|---|---|---|
| 1 | **Version trap (caught before first build):** textbook pins (AGP 8.7/Gradle 8.9) cannot run on this PC's JDK 25; also AGP 9.x rejects the old `kotlin-android` plugin ("extension already registered"). | Studio 2026.2.3 ships JDK 25 + SDK 37; AGP 9.5 made Kotlin built-in. | Researched current docs; pinned AGP 9.5.3 + Gradle 9.6.0 (its listed default) and the Compose-compiler plugin 2.4.21 to align KGP. No kotlin-android line anywhere. | `gradle -v` on JDK 25 OK; later `assembleDebug` green (see §D). |
| 2 | **Compile error:** `Unresolved reference 'APPLICATION_KEY'` — `BudgetViewModel.kt:166`, `compileDebugKotlin FAILED`. | That `CreationExtras` key moved/was removed in lifecycle 2.11.x. | Factory now captures the `BudgetRepository` built from `LocalContext` in `BaonCoachApp` and ignores extras. Deleted the old companion factory. | Rebuild after fix progressed past Kotlin compile (failed later on Bug #3 instead). |
| 3 | **AAR metadata error:** `androidx.compose.*:1.13.1 requires compileSdk 37.1+`, project on 37.0. | BOM 2026.12.00 → Compose 1.13.1 adopted the 37.1 minor SDK; only 37.0 was installed. | `compileSdk { version = release(37) { minorApiLevel = 1 } }` (targetSdk stays 37); AGP auto-downloads `platforms;android-37.1`. | `assembleDebug` + `testDebugUnitTest` **BUILD SUCCESSFUL** (2m 30s). |
| 4 | **Hallucination guard (code-audit catch):** nothing stopped Gemini inventing a category like "Pet Food" or returning empty allocations, which would break the cards. | Trusting raw LLM JSON. | Parser validates against the 8 categories / 3 buckets with fallbacks, clamps percents, recomputes missing amounts, and throws a friendly error on empty allocations. | `GeminiClient.categorize/weeklyPlan`; unit tests cover the demo-side equivalents. *Student:* also probe this live in AI Studio (Week 17). |
| 5 | **Keyword typo (re-read catch):** DemoCoach personal-items keyword was typed with a wrong character (`sabón`/`sabun`), so the Filipino word for soap would never match. | Manual typing without a spell pass. | Corrected to `sabon` (soap) via scripted replace; re-read the rule list. | `DemoCoach.kt` rules; covered indirectly by keyword unit tests. |

> Add **at least 2 more rows from your own device testing** (Week 17) below —
> graders reward real found-and-fixed issues (Guidelines §8, AI Prompt Log 15pts).

| # | Date | Your bug (device/emulator) | Cause you found | Fix you applied |
|---|---|---|---|---|
| 6 | 15 Dec 2026 (emulator screenshot) | Welcome dots/Next button floated mid-screen with a huge empty bottom half on a tall phone (2400px emulator) | The whole page was one scrollable Column, so children packed at the top | Restructured `WelcomeScreen`: hero/form now live in a weighted scroll area and dots/buttons are pinned below it | Rebuilt + reinstalled; new `01-welcome.png` shows Next pinned near the bottom (y≈2098/2400). (Note: the first automated run also hit a slow-emulator "System UI isn't responding" dialog — the app rendered correctly behind it; dismissed via Wait + disabled window animations for testing.) |
| 7 | 16 Dec 2026 (live phone test) | Live categorize failed HTTP 404 "model not found" (`gemini-2.5-flash`); after switching models, coach calls intermittently hit HTTP 503 "model currently experiencing high demand" | Google retired `gemini-2.5-flash` for new users (404 message; `/models` list showed 71 models and the key itself was valid); the `3.5-flash-lite` pool then saturated intermittently (503 even for short prompts at times, while the same call succeeded minutes earlier) | Probed candidates with the app's exact JSON requests: `gemini-3.5-flash-lite` 200/1.3s categorize when available (Google's suggested replacement), `gemini-3.1-flash-lite` coach 200/2.4s, `gemini-3.5-flash` 200/12s. Set primary to `gemini-3.5-flash-lite`, added automatic **503 fallback chain** (lite → 3.1-flash-lite → 3.5-flash), raised token caps (2048/4096), last-JSON-part picker for thinking models, and string-percent/numeric-tip guards. Rebuilt and retested live on the phone: categorize + coach both succeed with "Live Gemini" chips (screenshots 09/10); bad-key (400) and 503 error cards both handled gracefully with Retry |

## D. Verification — what was tested, and what is still on you

Tested **during scaffolding on the dev PC (15 Dec 2026)**:

- [x] `.\gradlew.bat assembleDebug` — **BUILD SUCCESSFUL**; APK at
      `app\build\outputs\apk\debug\app-debug.apk` (≈12.7 MB).
- [x] `.\gradlew.bat testDebugUnitTest` — **6/6 tests pass**
      (`BudgetLogicTest`: jeep→Transport, notebook→School Supplies,
      unknown→Other, plan percents/amounts sum correctly, 7-day window, ₱ formatting).
- [x] `.\gradlew.bat lintDebug` — **BUILD SUCCESSFUL** (report in `app/build/reports/`).
- [x] Wrapper generated (Gradle 9.6.0) so the project builds without a local Gradle install.
- [x] **Figma file created and validated** (15 Dec 2026): 7 frames (Welcome Setup,
      Home, Add Expense, Weekly Coach, History, Expense Detail, Settings),
      753 descendants total, fonts asserted Roboto Regular/Medium/Bold, zero
      IMAGE fills, 5 `Button/Primary` instances. Home + Add screenshots were
      visually inspected; one coherence defect was found and fixed (Demo banner
      with a "Live Gemini" chip) by converting those chips + the Smart
      Categorize label to their Demo forms, then re-screenshot verified.
      Note: design-system search returned **no components/variables** on this
      student plan (only a default "Body" text style), so the frames use local
      `BaonCoach Tokens` color variables mirroring `Theme.kt` — be ready to
      explain that in the defense.

**Not yet tested — Week 17 device checklist (do these, then tick + date them):**

- [x] Install on emulator (`Medium_Phone_API_37.0`): `adb install` Success, cold
      launch `Status: ok`, process alive through the full walkthrough, zero
      FATAL lines in logcat. Phone install + cold launch also verified 15 Dec on
      the SM-F741W and the full flow tests were run live on it 16 Dec (see
      Live bullet below); the renamed `Cabillada_BaonCoach.apk` was
      install-tested on the phone 16 Dec.)
- [x] **Live** Gemini happy path on the physical phone (16 Dec, after Bug #7 model fix): Smart Categorize (jeep fare → Transport • Needs, "Live Gemini" chip) and Weekly Coach (live plan with allocations/tips/watch-outs, "Live Gemini" chip) both succeeded; Demo Mode turned OFF in Settings first. Screenshots: `09-live-categorize.png`, `10-live-coach-plan.png`.
- [x] Persistence (emulator): added the jeep expense + generated a coach plan →
      force-stop → relaunch → Home shows normally (onboarding skipped) and the
      expense is still in History. (Delete flow also verified on the phone
      16 Dec: Expense Detail → Delete → confirm → row removed with "Expense
      deleted" snackbar; sample expense then re-added live.)
- [x] Offline Demo path (emulator, no key): Demo banner shows; Smart Categorize
      matched "jeep" → Transport/Needs with a Demo Mode chip, and the Coach
      generated a full plan from the logged expense. Literal airplane-mode
      toggle test also completed by the student on the physical phone
      (16 Dec, student-reported) with Demo Mode off.
- [x] Bad-key handling (phone, 16 Dec): entered a fake key with Demo off → graceful "Gemini rejected the request (400)" error card + Retry, no crash (screenshot `11-live-badkey-error.png`); then cleared the key and re-verified a live categorize succeeds with the embedded key.
- [x] Back-button tour (emulator): Welcome Next ×3, Expense Detail → Back →
      History (origin preserved), tab → Home, Home → Back exits to the launcher
      (`topResumedActivity` = NexusLauncher), relaunch OK.
- [x] Accessibility check (physical phone, 16 Dec, student-reported): 200% font scale + TalkBack skim completed.
- [x] Capture screenshots + build Figma frames: 8 emulator PNGs + 3 live-phone PNGs in
      `docs/screenshots/01–11` (submit the recommended six: 01 Welcome,
      05 AI result (Demo), 06 History, 09 Live categorize, 10 Live coach,
      11 Bad-key error) and the 7-frame Figma file in P6 above. Public link
      sharing verified 16 Dec from a logged-out browser (all 7 frames visible).

## E. Key-security verification (run before every commit/submission)

```powershell
# From the BaonCoach folder — must print nothing:
Select-String -Path (Get-ChildItem -Recurse -File -Include *.kt,*.kts,*.toml,*.md | Where-Object { $_.FullName -notmatch '\\build\\' }).FullName -Pattern ('AI' + 'za[0-9A-Za-z_-]{10,}') -ErrorAction SilentlyContinue
git check-ignore local.properties   # must print: local.properties
git status --short                  # local.properties / build/ must NOT appear
```

## F. Your own prompt log (Weeks 15–18) — fill in as you work

| Date | Tool (Antigravity / AI Studio / other) | Prompt you used (shorten, keep intent) | Output you kept / rejected + how you verified it |
|---|---|---|---|
| 15 Dec 2026 | AI coding assistant | "Based on what's on the pictures, can you help me make a project?" — chose Track C Smart Weekly Allowance & Budget Coach, Kotlin + Jetpack Compose, Gemini structured JSON, secure key handling + labelled Demo Mode | Kept the scaffolded app; verified with `assembleDebug`, 6 JVM unit tests, and `lintDebug` passing, then ran it on emulator |
| 15 Dec 2026 | AI coding assistant + Figma | "Create Figma now" — generate the app screens in Figma from the M1 blueprint (teal/amber tokens, 7 frames) | Kept the 7-frame Figma file; verified it is fully editable and publicly viewable via the share link in a logged-out browser |
| 16 Dec 2026 | AI coding assistant + physical phone (SM-F741W) | "Can you test it in my phone?" — run live Smart Categorize and Weekly Coach on device with Demo Mode off | Kept the live results (Transport • Needs, live plan, "Live Gemini" chips; screenshots 09–10); testing exposed Bug #7 (retired model 404 + 503 spikes), fixed with the model fallback chain and re-verified live, including the bad-key error test |
