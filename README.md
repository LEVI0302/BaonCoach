# BaonCoach — Smart Weekly Allowance & Budget Coach

**ITMSD 1 Final Project • Track C: Embedded Process AI (Smart Workflow)**
Native Android (Kotlin + Jetpack Compose Material 3) + Google Gemini API

**Figma UI (7 frames):** https://www.figma.com/design/DwF5LJU4K5fC4V2pCVhbnq
(Welcome Setup, Home, Add Expense, Weekly Coach, History, Expense Detail,
Settings — editable frames mirroring the Compose screens. Set the file's
sharing to "Anyone with the link can view" in Figma before submitting.)

> **Fill in before submission:** Student Name: ______________________  
> Student ID: ______________________ • Year & Section: ______________
> Final APK name: `<LastName>_BaonCoach.apk` (e.g. `DelaCruz_BaonCoach.apk`)

---

## 1. The problem (M1 concept in one paragraph)

A Filipino college student receives a weekly baon allowance, then spends it
in small untracked amounts — jeep fares, meals, load, photocopies — until
the money is gone days before the next allowance. Generic budgeting apps ask
for too much manual typing, and a generic "ask me anything" chatbot does not
solve the habit problem. **BaonCoach** lets the student log an expense in
seconds, taps one button (**Smart Categorize**), and Gemini silently sorts it
into a category + budget bucket with a practical tip. The **Weekly Coach**
then turns the student's *real* logged spending into a one-week plan
(allocations for Needs/Wants/Savings, tips, watch-outs) rendered as cards.
The AI works *inside* the task flow — there is no chat screen (Track C).

**Target user:** a DOrSU student living on a weekly allowance (default
₱2,000/week, fully editable), including back-dating fares/meals for a demo.

## 2. Screens (6 destinations + 2 detail screens — guideline minimum is 4)

| Screen | Purpose | Key UI |
|---|---|---|
| **Welcome** | First-launch onboarding (persisted), replayable from Settings | 3 info pages + allowance / savings-goal / savings-% setup |
| **Home** | Dashboard | Remaining-vs-allowance hero card, savings-goal progress, quick actions, latest AI tip, category bars, recent expenses |
| **Add Expense** ⭐ core AI | Log + one-tap AI sorting | Quick-fill demo chips, title/amount/note, date stepper, category + bucket grids (≥48dp), Smart Categorize button, AI result card, Save/Clear |
| **Weekly Coach** ⭐ core AI | One-tap weekly plan | Allowance/goal/% inputs, generate button, summary + allocation cards, tips, watch-outs, saved plans |
| **History** | Persistence proof | Expenses/Plans tabs, search, totals; rows open details |
| **Expense Detail** | Full record + fix-up | Amount, AI tip + "why", source chip, edit category/bucket, delete-with-confirm |
| **Plan Detail** | Saved plan re-rendered | Same plan cards as Coach, delete-with-confirm |
| **Settings** | Budget + AI connection | Allowance/goal/%, Gemini key field (show/hide), Demo Mode switch, privacy notes, replay welcome, clear all data |

**Navigation/back:** bottom `NavigationBar` (Home/Add/Coach/History/Settings).
System Back: detail → the list it was opened from; tab screens → Home;
Home → exits; Welcome pages step backwards. Edge-to-edge with
status-bar padding (safe area). Every button is ≥48dp (primary actions
54–56dp), Material 3 colour/typography hierarchy, loading/empty/error
states on the screens that need them.

## 3. How the AI works (defense-ready summary)

Single REST endpoint (Guidelines §3.2):

```
POST https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent
Header: x-goog-api-key: <key>        ← key never in the URL, never logged
Body:   generationConfig.responseMimeType = "application/json", temperature 0.2
```

**Workflow 1 — Smart Categorize** returns exactly:
`{category, bucket, tip, reason}`. The prompt lists the 8 allowed categories
and 3 buckets, the expense, the allowance, last-7-days spending, and the
savings goal. The parser *validates* the category/bucket against the allowed
lists (hallucinated values fall back to `Other`/sensible bucket), so the UI
cards are always renderable — no fragile markdown walls.

**Workflow 2 — Weekly Plan** receives per-category totals + up to 25 recent
expenses (grounding, so advice ties to real spending) and returns:
`{summary, allocations[{label,percent,amount,advice}], tips[], watchOuts[]}`.
Percents are clamped 0–100 and missing amounts are recomputed locally.

**503 resilience:** if the primary Flash model is momentarily overloaded
(HTTP 503 — observed live on 16 Dec), the client automatically retries the
next Flash model (`gemini-3.1-flash-lite`, then `gemini-3.5-flash`) before
surfacing the friendly error card + Retry. The primary model is configured
in `local.properties` as `GEMINI_MODEL` (BuildConfig), because `gemini-2.5-flash`
was retired for new users in Dec 2026 (see AI_LOG Bug #7).

Full prompt texts live in `data/GeminiClient.kt` (`categorize()` /
`weeklyPlan()`) — read them before the defense.

**Demo Mode (honest fallback, Mandatory Rule 2).** With no key, no
connection, or the Settings switch ON, requests are answered on-device by
`data/DemoCoach.kt` (keyword matcher + a plan computed from your real
expenses). Demo results are labelled "Demo Mode" in a banner and on every
result chip; live results say "Live Gemini". Nothing pretends to be live
when it is not.

**Privacy note:** live prompts send only expense title/amount/note and
weekly totals to Google. No names, accounts, photos, or location. Track C
needs no camera permission.

## 4. Persistence & state flow

`data/BudgetRepository.kt` stores expenses, plans, and settings as JSON in
private `SharedPreferences` (explicitly allowed by Guidelines §5.1) — they
survive force-close/restart. `ui/BudgetViewModel.kt` exposes one
`StateFlow<UiState>`; writes go to storage first, then state, so UI == saved
data. Screens collect state and call ViewModel functions only.

## 5. API key security (Mandatory Rule 1) ✅

Two supported routes, both secret-safe:

1. **Build-time:** put `GEMINI_API_KEY=<paste-your-key>` in `local.properties`
   (git-ignored). `app/build.gradle.kts` injects it into `BuildConfig`.
2. **In-app:** paste it in **Settings → Gemini API key**; stored only in
   this app's private on-device storage and overrides the build-time key.

Never hardcode a key in `.kt` files, never commit `local.properties`, and
never screenshot the key field. `.gitignore` already covers
`local.properties`, `build/`, `.gradle/`. Before submitting, verify:
search the repo for a real API-key pattern — it must return nothing (see `AI_LOG.md` §E).

## 6. Run it (Android Studio 2026.2.3 on this PC)

1. Open **Android Studio → Open** → select the `BaonCoach` folder → Trust project.
2. Let Gradle sync (downloads AGP 9.5.3 deps + the `android-37.1` platform).
3. Get a free key: Google AI Studio (`aistudio.google.com`, per guidelines)
   → Create API key → paste it into `local.properties` **or** Settings.
   (No key yet? Just run — Demo Mode works offline.)
4. Pick the `Medium_Phone_API_37.0` emulator (or your phone with USB debugging),
   press **Run ▶**. Live AI needs internet; Demo Mode does not.
5. First launch: finish the welcome screens, then try **Add → "Jeep fare to
   school • ₱15" quick chip → Smart Categorize → Save**, then **Coach →
   Generate my weekly plan**, then force-close/reopen to prove persistence.

CLI equivalents (PowerShell, using Studio's bundled JDK):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug          # APK -> app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat testDebugUnitTest      # 6 JVM unit tests (DemoCoach + formatting + 7-day window)
.\gradlew.bat lintDebug              # Android lint
```

**Submission APK:** copy `app-debug.apk` and rename it to
`<LastName>_BaonCoach.apk`, then install-test that exact file on a phone or
emulator. (The debug APK is signed for local testing; a signed release via
Build → Generate Signed App Bundle is optional extra credit, not required.)

## 7. Tech versions (pinned for Android Studio 2026.2.3 / JDK 25)

| Component | Version | Why |
|---|---|---|
| Gradle wrapper | 9.6.0 | AGP 9.5.3's required/default Gradle; runs on JDK 25 |
| Android Gradle Plugin | 9.5.3 | Built-in Kotlin (no `kotlin-android` plugin line — see AI_LOG Bug #1) |
| Kotlin / Compose compiler | 2.4.21 | Aligns KGP via the Compose compiler plugin |
| Compose BOM | 2026.12.00 | Latest BOM per current Compose docs (Compose 1.13.1) |
| compileSdk / targetSdk / minSdk | 37.1 / 37 / **26** | 37.1 required by Compose 1.13; 26 = Android 8.0 guideline minimum |
| activity-compose / lifecycle-viewmodel-compose | 1.13.0 / 2.11.1 | Per current Compose setup docs |
| Network | `HttpURLConnection` (stdlib) | Header auth, explicit timeouts, zero extra deps to break |
| Persistence | SharedPreferences + org.json | Guideline-allowed; no Room/KSP risk in a 4-week solo sprint |

## 8. Project structure

```
BaonCoach/
  app/src/main/java/com/dorsu/baoncoach/
    MainActivity.kt                  edge-to-edge host activity
    data/Models.kt                   Expense, CoachPlan, settings, categories
    data/BudgetRepository.kt         SharedPreferences JSON store + AI routing
    data/GeminiClient.kt             REST client, prompts, JSON contract, errors
    data/DemoCoach.kt                labelled offline demo coach (pure Kotlin)
    ui/BudgetViewModel.kt            StateFlow UI state + mutations
    ui/BaonCoachApp.kt               navigation host + bottom bar + back logic
    ui/Welcome/Home/AddExpense/Coach/History/DetailScreens/SettingsScreen.kt
    ui/CommonUi.kt                   chips, bars, banners, dialogs, touch targets
    ui/theme/Theme.kt                Material 3 teal/amber palette + type scale
    util/Format.kt                   ₱ formatting, dates, 7-day helpers
  app/src/test/.../BudgetLogicTest.kt   6 JVM unit tests
  docs/  M1 concept brief + Figma blueprint, screenshots/
  AI_LOG.md  prompt & verification log (required deliverable)
```

## 9. Milestone & deliverable checklist (Guidelines §6–7)

- [x] **M1 (Wk 15):** `docs/M1_CONCEPT_BRIEF.md` + Figma frames (link at the
      top of this README) built from its §3 blueprint.
- [x] **M2 (Wk 16):** this scaffold runs with 6+ screens + sample data flow
      (verified: full emulator walkthrough + cold launch on a physical phone).
- [x] **M3 (Wk 17):** live Gemini tested on the physical phone (16 Dec:
      categorize + coach with Live Gemini chips, after the Bug #7 model fix);
      device-test entries + bugs logged in `AI_LOG.md` §C/§D; `.gitignore`
      key hygiene verified (tracked-files secret scan clean).
- [ ] **M4 (Wk 18):** `<LastName>_BaonCoach.apk`, GitHub repo (exclude
      `build/`, `.gradle/`, `local.properties`), `docs/screenshots/` (11 captures in 01–11; submit the recommended six),
      `AI_LOG.md`, 5–7 min live demo + defense (cheat sheet below).

## 10. Defense cheat sheet (likely Q&A)

- **Why Track C, no chat?** The AI is embedded in two task flows
  (categorize, plan) returning structured JSON into cards — a chat box
  would be the "generic clone" the guidelines warn against.
- **Why JSON mode?** `responseMimeType=application/json` + allowed-value
  validation = reliable cards; markdown parsing breaks.
- **How is the prompt grounded?** Real allowance, goal, last-7-days totals,
  and recent expenses are computed locally and injected; the model must pick
  from fixed category/bucket lists.
- **Key security?** `local.properties` → BuildConfig or in-app private
  storage; header auth (`x-goog-api-key`); git-ignored; never logged.
- **Demo vs live honesty?** Routing lives in `BudgetRepository`; source is
  stored per record and chipped in the UI. Demo never calls itself live.
- **Persistence?** JSON in SharedPreferences via the repository; ViewModel
  StateFlow is the single UI source of truth; restart the app to prove it.
- **Why no `kotlin-android` plugin?** AGP 9.x has built-in Kotlin (2.2.10+
  default); the Compose compiler plugin aligns KGP to 2.4.21.
- **Why minSdk 26?** Guideline minimum (Android 8.0+), covers ~all student phones.
- **Known limits / roadmap:** SharedPreferences instead of Room (fine at this
  scale; migration = same JSON models → entities), no per-category budgets
  or notifications yet, rolling 7-day window instead of calendar weeks.

## 11. Responsible-AI note

This scaffold was generated with AI assistance under the course policy
(lead-designer/verifier workflow). Before defending, you must run it, test
live mode with your own key, fix at least the device issues you find, and
record them in `AI_LOG.md` — being unable to explain flows/prompts is
penalised more than any bug you honestly found and fixed.
