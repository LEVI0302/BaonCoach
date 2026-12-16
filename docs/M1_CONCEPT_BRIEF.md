# M1 Concept Brief + UI/UX Blueprint — BaonCoach

*ITMSD 1 Final Project (DOrSU FaCET) • Week 15 deliverable draft — fill in
your name/ID/section and adapt the wording in your own voice before submitting.*

## 1. Concept brief (1 page)

- **Project title:** BaonCoach — Smart Weekly Allowance & Budget Coach
- **Chosen track:** Track C — Embedded Process AI (Smart Workflow),
  with a clearly-labelled offline Demo Mode fallback. No chat interface.
- **Target user:** a college student (e.g. BSIT, DOrSU Mati) who receives a
  weekly baon allowance and spends it on fares, food, load, and school needs.
- **Problem:** small daily spends are invisible until the allowance runs out
  mid-week; manual budgeting apps demand too much typing, so students abandon them.
- **Solution:** log an expense in ~5 seconds, tap **Smart Categorize**, and
  Gemini (structured JSON) assigns category + bucket (Needs/Wants/Savings)
  + a practical tip. **Weekly Coach** converts the last 7 days of real
  spending into a one-week plan (allocations, tips, watch-outs) as cards.
- **Why this fits the rubric:** focused real-world workflow (§2 design rule),
  domain-grounded prompts (§3.2), structured JSON output (§3.2 step 2),
  6 screens + persistence (§5), honest Demo-vs-Live labelling (Mandatory Rules).
- **Sample prompt (categorize, abridged — full text in `GeminiClient.kt`):**

  > "You are BaonCoach… Classify this ONE expense. category: exactly one of
  > [Food & Dining, Transport, …]. bucket: exactly one of [Needs, Wants,
  > Savings]. tip: one short practical tip. reason: one short sentence.
  > Return ONLY valid JSON… Expense: Jeep fare to school — ₱15.00.
  > Weekly allowance: ₱2,000.00. Already spent in the last 7 days: ₱640.00…"

## 2. Core user flows

1. **First launch:** Welcome (3 pages) → set allowance/goal/% → Home.
2. **Log + sort:** Add → type or quick-chip → (optional date-stepper) →
   Smart Categorize → review/edit AI card → Save → lands in History.
3. **Plan:** Coach → adjust allowance/goal/% → Generate → plan cards →
   auto-saved → reopen anytime from History → Plan Detail.
4. **Review/fix:** History → Expense Detail → change category if AI erred →
   Save (Home bars update). Delete anywhere via confirm dialog.
5. **Settings:** change budget inputs, add/replace Gemini key, toggle Demo
   Mode, replay welcome, clear all data.

## 3. Figma blueprint (recreate 1 frame per screen, 412 × 915 dp)

Colour palette (Material 3 roles — see `ui/theme/Theme.kt`):

| Token | Hex | Used for |
|---|---|---|
| Primary teal | `#0F766E` | Buttons, hero accents, selected nav |
| On primary | `#FFFFFF` | Text on teal |
| Primary container | `#CCFBF1` | Hero/result cards |
| Secondary (text-safe amber-brown) | `#92400E` | Small amber text (contrast-safe) |
| Secondary container | `#FEF3C7` | Tip cards, Demo banner |
| Background | `#F7FAF9` | App canvas |
| Surface | `#FFFFFF` | Cards/rows |
| Error container | `#FDECEA` | Error + watch-out cards |

Typography: Material 3 scale — headline 28/23sp bold, title 20/16sp
semibold, body 16/14sp, peso amounts in headline/title bold.

Per-screen wireframe notes:

- **Welcome:** centred 96dp icon disc, headline, body copy, dots, Back/Next row (≥54dp). Last page adds allowance field (₱ prefix), goal field, savings-% slider.
- **Home:** greeting + date range; teal hero card (remaining ₱ huge, progress bar, spent/%); savings card; Add/Plan button pair; tip card (amber); category bars card (avatar + bar + ₱); recent list (3) with "See all".
- **Add Expense:** header; amber Demo banner (when active); 2×2 quick-chip grid (≥48dp); three text fields; date stepper row (− date +); category grid 3-col (≥48dp), bucket grid 3-col; full-width sparkle primary button; loading row / error+Retry card / AI result card (teal) with source chip; Save + Clear buttons.
- **Coach:** header; Demo banner; inputs card (allowance, goal, slider + spent-context line); sparkle Generate button; loading/error states; plan cards (summary teal → allocation cards with %/₱/bar → tips ✓ list → watch-outs error card); saved-plans list.
- **History:** header; Expenses/Plans segmented tabs (52dp, saved counts); search field; expense rows (category avatar, title, category•date, ₱); footer total. Plans tab mirrors Coach's saved list.
- **Details:** back header (48dp), teal amount hero, amber tip card with "why", label/value card, editable category/bucket grids, Save-changes (disabled until changed), Delete (red outline → confirm dialog).
- **Settings:** AI-status teal card; budget card (fields + slider); key card (password field + Show/Hide ≥48dp, help text, Demo switch row); Save; privacy card (✓ lines); replay + clear-data buttons; version footer.

Icon set: custom vector drawables in `res/drawable` (home, add, sparkle,
history-clock, settings-sliders, back, delete, wallet, check) — no icon
library download needed; launcher icon = wallet + peso coin (adaptive icon).

## 4. Figma deliverable checklist (M1/M4)

- [x] Created 7 frames from §3 — **https://www.figma.com/design/DwF5LJU4K5fC4V2pCVhbnq**
      (01 Welcome Setup, 02 Home, 03 Add Expense, 04 Weekly Coach, 05 History,
      06 Expense Detail, 07 Settings; 412px wide, auto-height, fully editable).
- [x] Applied the palette + type tokens above as a local `BaonCoach Tokens`
      variable collection (design-library search returned no components on this
      student plan, so a local `Button/Primary` component carries the reuse);
      all primary targets are ≥52px tall in the frames.
- [x] Dropped 11 PNGs from the *running app* (8 emulator `docs/screenshots/01–08` + 3 live-phone `09–11`; submit the recommended six: 01, 05, 06, 09, 10, 11)
      into `docs/screenshots/` for the M4 submission (guideline §7.8).
