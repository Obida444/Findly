# Findly — Native Android Advanced Search Builder *(Final Implementation Plan)*

Findly (*Search smarter. Find faster.*) is a privacy-first, offline-capable native Android utility that turns visual search selections into deterministic, engine-aware queries and hands them off to an external browser—with zero AI APIs, accounts, analytics, databases, subscriptions, advertisements, or WebViews.

---

## Final Corrections & Decisions Summary

> [!IMPORTANT]
> All approved features, Kotlin/Jetpack Compose architecture, visual identity, grouped file formats, quick-start presets, Light/Dark/System themes, local query builder, clipboard actions, and external Chrome/browser integration remain unchanged. The five final corrections below lock down every technical edge case before build.

1. **Google `OR` reclassified as `UNVERIFIED`:** Because Google's current primary *Refine web searches* help page (`support.google.com/websearch/answer/2466433`) does not list `OR` among its primary documented operators (it lists `" "`, `site:`, `-`, `before:`, `after:`, plus Advanced Search), Findly classifies Google `OR` as **`UNVERIFIED`** rather than `SUPPORTED`. It still emits `(a OR b)` when selected, accompanied by an unobtrusive inline compatibility notice stating that `OR` is not listed in Google's primary consumer help doc and strict behavior is not guaranteed.
2. **Defensible Bing 10-term estimator (no naive token inflation):** Microsoft documents that *"Only the first 10 terms are used to get search results"* without publishing an exact tokenizer grammar for `OR`, parentheses, quoted phrases, or `operator:value` clauses. Findly therefore implements a transparent **estimated term counter** that excludes bare parentheses and standalone boolean connectors (`OR`, `AND`, `NOT`), counts each quoted exact phrase as **1 phrase term**, and counts each plain keyword or `operator:value` clause as **1 term**—while displaying a conservative caution if `estimatedTerms >= 9` or total raw words exceed `10`, and a clear limit warning when `estimatedTerms > 10`.
3. **Manual query editing across engine switches:** Manually edited query text is preserved verbatim when switching engines. Findly explicitly warns that manually written syntax is **not** auto-adapted for the newly selected engine and provides an explicit **Restore auto-generated** action.
4. **Mandatory confirmation before launching reduced queries:** If one or more selected filters are omitted because they are `UNSUPPORTED` by the active engine (in auto-generated mode), pressing **Search** never silently launches a reduced query. A concise confirmation dialog lists the omitted filters and requires the user to tap **Search Anyway** (or **Cancel**).
5. **Explicit APK build & delivery phase (with honest verification bounds):** Added a dedicated build/delivery phase running `assembleDebug`, verifying the APK artifact exists, documenting the exact APK path and install instructions, and explicitly noting that this cloud build container has **no Android Emulator or ADB**—so device/emulator installation testing cannot be run or claimed by the agent (verification uses JVM/Robolectric tests pinned to SDK 36, and the user previews via the AI Studio Streaming Emulator or installs locally).

### Remaining Uncertainties (Transparently Tracked)

- **Google `OR`, `intitle:`, `inurl:`, `intext:`:** Widely observed in community usage and historical behavior, but absent from Google's primary *Refine web searches* page. All four are classified **`UNVERIFIED`** with inline notices.
- **Bing exact tokenizer for the 10-term limit:** Microsoft does not specify whether `OR`, parentheses, quoted phrase words, or operator prefixes count separately. Findly labels its count as an estimate (`~N terms`) and cautions conservatively near the boundary.
- **Non-document `filetype:` values (`exe`, `msi`, `rar`, `zip`, `txt`, `csv`, `jpg`, `png`, custom extensions):** Crawling and indexing are less consistent than core document formats. Marked **`UNVERIFIED`** on Google/Bing and **`UNSUPPORTED`** on DuckDuckGo.
- **DuckDuckGo `OR` syntax:** Some help snippets mention `OR`, while DuckDuckGo also warns that syntax behavior varies across upstream sources and falls back to broader results. Findly takes the conservative stance of marking `OR` **`UNSUPPORTED`** on DuckDuckGo.

---

## 1. Overview & Core Concept

- **What It Does:** Converts visual selections into deterministic, syntax-highlighted search queries with transparent 4-state engine compatibility feedback, one-tap clipboard copying, inline manual editing, confirmation before launching reduced queries, and external browser search handoff.
- **Target Audience:** Everyday Android users, students, researchers, and IT helpers looking for legitimate public information, documents, software resources, and educational materials without memorizing operators.
- **Key Value:** Zero-friction local query building, honest cross-engine guidance, instant offline performance, and zero accounts, telemetry, ads, or embedded browsers.
- **Confirmed Product Defaults:**
  - Default search engine: **Google** (switchable to **Microsoft Bing** and **DuckDuckGo**).
  - File formats: 15 built-in formats grouped into *Documents* (`PDF`, `DOC`, `DOCX`, `TXT`), *Data & Slides* (`XLS`, `XLSX`, `CSV`, `PPT`, `PPTX`), *Apps & Archives* (`ZIP`, `RAR`, `EXE`, `MSI`), and *Media* (`JPG`, `PNG`), plus custom extension builder.
  - Quick-start presets: One-tap preset chips (*PDF Guides*, *Office Docs*, *Data & Sheets*, *Software Installers*, *Archives*, *Presentations*) beneath the topic input.
  - SDK: `minSdk = 26` (Android 8.0+ for native `java.time.LocalDate`), keeping template `compileSdk`/`targetSdk` (37), AGP, and Kotlin unchanged.
  - Unused libraries (Firebase AI, Room, Retrofit, OkHttp, Moshi) commented out; **DataStore Preferences** and **Navigation Compose** enabled.

---

## 2. Official-Documentation-Grounded Capability Matrix

Every filter uses one of four explicit states:

| State | Behavior in Findly |
| :--- | :--- |
| **Supported** | Generated normally using documented syntax. |
| **Adaptable** | Converted automatically to a verified equivalent with an inline explanation. |
| **Unsupported** | Form selection stays intact in the UI, omitted from the emitted query, surfaced with an inline warning, and triggers a confirmation dialog before launching **Search**. |
| **Unverified** | Emitted carefully with an inline compatibility notice cautioning that behavior is not guaranteed by primary official documentation. |

### Matrix by Search Engine

| Filter / Feature | Google | Microsoft Bing | DuckDuckGo |
| :--- | :--- | :--- | :--- |
| **Exact phrase (`"..."`)** | **Supported** | **Supported** | **Supported** |
| **Website (`site:`)** | **Supported** | **Supported** | **Supported** |
| **Exclude term (`-term`)** | **Supported** | **Supported** | **Supported** |
| **Document `filetype:`** (`pdf`, `doc`, `docx`, `xls`, `xlsx`, `ppt`, `pptx`) | **Supported** (`filetype:`) | **Supported** (`filetype:`) | **Supported** (`filetype:`, single format only; no `OR`) |
| **Other built-in formats** (`txt`, `csv`, `zip`, `rar`, `exe`, `msi`, `jpg`, `png`) & custom extensions | **Unverified** (emitted as `filetype:` with indexing caveat) | **Unverified** (emitted as `filetype:` with indexing caveat) | **Unsupported** (preserved in UI, omitted, warned, confirm on Search) |
| **Multiple formats / Alt terms (`OR` + parens)** | **Unverified** (emitted as `(a OR b)` with notice; not on primary *Refine web searches* doc) | **Supported** (uppercase `(a OR b)`) | **Unsupported** (preserved in UI, omitted, warned, confirm on Search) |
| **Page title (`intitle:`)** | **Unverified** (emitted with notice) | **Supported** (`intitle:`) | **Supported** (`intitle:`) |
| **Page URL (`inurl:`)** | **Unverified** (emitted with notice) | **Unsupported** (never mapped to `url:`; preserved in UI, omitted, warned, confirm on Search) | **Supported** (`inurl:`) |
| **Page body (`intext:`)** | **Unverified** (emitted with notice) | **Adaptable** (`intext:` → `inbody:` with conversion notice) | **Unsupported** (never mapped to `inbody:`; preserved in UI, omitted, warned, confirm on Search) |
| **Link anchor text (`inanchor:`)** | *Not in core UI* | *Documented reference only* | *Not in core UI* |
| **Date range (`before:` / `after:`)** | **Supported** (`before:YYYY-MM-DD`, `after:YYYY-MM-DD`) | **Unsupported** (preserved in UI; apply manually on Bing results page; confirm on Search) | **Unsupported** (preserved in UI; **no `df=`**; apply manually on DDG results page; confirm on Search) |
| **Term limit** | No fixed 10-term limit documented | **Estimated 10-term counter** (caution at `~9+` est. or `>10` raw words; warning at `>10` est.) | Inline reminder that complex queries may fall back to related results |

### Defensible Bing 10-Term Estimator Rules

- **Token classification:**
  - Excluded from estimated count: bare parentheses `(`, `)` and standalone uppercase boolean keywords `OR`, `AND`, `NOT`.
  - Counted as **1 term** each:
    - Each unquoted plain keyword word (including each `-excluded` word).
    - Each quoted exact phrase (e.g., `"MSI App Player"` = `1` phrase term, while its `3` inner words also add to `rawWordCount`).
    - Each `operator:value` clause (e.g., `site:msi.com`, `filetype:pdf`, `intitle:guide`, `inbody:setup`).
- **Warning thresholds:**
  - `estimatedTerms in 1..8 && rawWordCount <= 10`: Show calm counter pill (`~N / 10 terms`).
  - `estimatedTerms in 9..10 || (rawWordCount > 10 && estimatedTerms <= 10)`: Show soft **Caution** notice noting that Microsoft does not publish exact tokenizer rules for how phrases, operators, or `OR` count toward Bing's 10-term limit.
  - `estimatedTerms > 10`: Show **Warning** notice stating that the query likely exceeds Bing's documented 10-term limit and trailing terms/filters may be ignored.

### Mixed Supported & Unsupported Filters Rule

1. All form inputs remain preserved in the UI so switching back to another engine restores them immediately.
2. Only **Supported**, **Adaptable** (verified equivalent), and **Unverified** (with notice) segments appear in the emitted query.
3. **Unsupported** segments are listed clearly inside the query card's inline notice banner.
4. When **Search** is tapped while `omittedFilters.isNotEmpty()` (and not in manual override mode), Findly opens an **Unsupported Filters Confirmation Dialog** naming every omitted filter and letting the user choose **Cancel** or **Search Anyway**.

### Standard Search Destination URLs (No Undocumented Parameters)

- **Google:** `https://www.google.com/search?q=<utf8-encoded-query>`
- **Microsoft Bing:** `https://www.bing.com/search?q=<utf8-encoded-query>`
- **DuckDuckGo:** `https://duckduckgo.com/?q=<utf8-encoded-query>`

---

## 3. User Experience & Visual Design

- **Main Builder Screen:** Clean header (custom Findly logo mark, app name, tagline, Settings icon), prominent topic input, quick-start preset chips, grouped file format chips + custom extension input, Website filter, Exact phrase, Exclude words, and collapsible Advanced Filters (*Page title*, *Page URL*, *Page content*, *Alternative terms*, *Before/After date pickers*).
- **Engine Selector & Live Query Card:** Segmented selector (*Google* · *Bing* · *DuckDuckGo*), syntax-highlighted query display (operators in indigo, `OR`/parens in teal, `-exclude` in coral/error, exact phrases emphasized), Bing estimated term indicator when Bing is active, categorized inline compatibility notices (*Adapted*, *Unverified*, *Not applied*, *Bing 10-term caution/warning*), **Copy**, **Edit** (manual override), **Reset**, and primary **Search** button.
- **Manual Edit Across Engine Switch:** Switching engines while `manualQueryOverride != null` keeps the user's manual text verbatim, shows a prominent warning banner (*"Manual edit active — Findly does not automatically adapt manually written syntax for [Engine]."*), and keeps an explicit **Restore auto-generated** button directly accessible.
- **Date Filter UX:** Native Material 3 DatePickers for *After* and *Before* with ISO `YYYY-MM-DD` formatting and `after <= before` validation. On Bing or DuckDuckGo, a subtle helper caption under the pickers explains that dates remain saved for Google and must be applied manually on the results page.
- **Settings Screen:** Minimal native destination with *Default search engine*, *Appearance* (System / Light / Dark), *Browser preference* (Prefer Chrome / System default), *About Findly* (explicit privacy note), and *App version*.
- **Visual Identity & Accessibility:**
  - *Light:* Background `#F3F4F6`, Cards `#FFFFFF`, Primary Indigo `#5759DB`, Secondary Teal `#21A68A`, Text `#24252B`, Muted `#626673`, Hairline `#E4E6EC`, Warning `#FEF3C7` / `#92400E`, Info `#EEF0FF` / `#3E40A8`, Error `#DC2626`.
  - *Dark:* Background `#17181C`, Cards `#23252B`, Primary Soft Indigo `#8A8CF0`, Secondary Mint-Teal `#3CC9AA`, Text `#F2F3F7`, Muted `#9EA3B0`, Hairline `#31343D`, Warning `#3A311A` / `#FCD34D`, Info `#282A42` / `#B5B7FA`, Error `#F87171`.
  - Local bundled **Inter** (UI) and **JetBrains Mono** (query card), custom adaptive geometric magnifying-glass + filter-bar icon, edge-to-edge safe insets + IME scrolling, `48.dp` minimum touch targets, responsive width constraint (`600.dp` / two-pane on wide screens).

---

## 4. Privacy & Reliability Guarantees

- **Zero in-app network activity:** Findly declares **no** `INTERNET` permission and makes **no** HTTP requests, background tasks, or analytics calls.
- **Zero personal data collection:** No accounts, logins, cloud sync, history database, analytics, or ads. Only three local preferences persist via DataStore Preferences.
- **Explicit external search handoff:** Both the main Search card footer and *About Findly* clearly state: *"Findly works offline and collects no data. Pressing Search sends your query to your selected search engine through your external browser."*
- **Safe public-search focus:** Presets cover only legitimate documents, spreadsheets, slides, software installers, and archives.

---

## 5. Technical Architecture & Data Strategy *(Technical Reference)*

```text
┌───────────────────────────────────────────────────────────────────────────┐
│                            Findly Compose UI                              │
│                                                                           │
│  ┌─────────────────────────────────────┐  ┌────────────────────────────┐  │
│  │        SearchBuilderScreen          │  │       SettingsScreen       │  │
│  │  • Brand Header + Settings Icon     │  │  • Default Search Engine   │  │
│  │  • Topic Input + Validation         │  │  • Appearance (Sys/Lt/Dk)  │  │
│  │  • Quick-Start Preset Chips         │  │  • Browser Pref (Chrome)   │  │
│  │  • Grouped File Format Chips        │  │  • About & Privacy Note    │  │
│  │    + Custom Extension Builder       │  │  • App Version             │  │
│  │  • Website, Exact Phrase, Exclude   │  └─────────────┬──────────────┘  │
│  │  • Collapsible Advanced Filters     │                │                 │
│  │  • Engine Selector (G / Bing / DDG) │                │                 │
│  │  • Live Query Card (Syntax HL,      │                │                 │
│  │    Bing ~Terms, Notices, Copy,      │                │                 │
│  │    Edit/Restore, Reset, Search)     │                │                 │
│  │  • Unsupported Filter Confirm Dlg   │                │                 │
│  └──────────────────┬──────────────────┘                │                 │
└─────────────────────┼───────────────────────────────────┼─────────────────┘
                      │ observes StateFlow                │ updates prefs
                      ▼                                   ▼
┌───────────────────────────────────────────────────────────────────────────┐
│                         FindlyViewModel (MVVM)                            │
│  • BuilderUiState (SearchCriteria, activeEngine, manualQueryOverride,     │
│    manualEditEngine, advancedExpanded, pendingConfirmDialog, effects)     │
│  • Derived QueryBuildResult (recomputed deterministically on every edit)  │
│  • UserPreferences Flow (defaultEngine, themeMode, browserPreference)     │
└──────────┬─────────────────────────────────┬──────────────────────────────┘
           │ delegates                       │ reads / writes
           ▼                                 ▼
┌────────────────────────────────┐  ┌───────────────────────────────────────┐
│    Pure Local Domain Layer     │  │   DataStore Preferences Repository    │
│  • EngineCapabilityMatrix      │  │  • Default Engine (Google default)    │
│    (4 states per filter/engine)│  │  • Theme Mode (System / Light / Dark) │
│  • SearchQueryBuilder          │  │  • Browser Preference (Chrome pref)   │
│  • BingTermEstimator           │  └───────────────────────────────────────┘
│  • InputValidators (domain,    │
│    extension, phrase, dates)   │  ┌───────────────────────────────────────┐
│  • SearchUrlBuilder (std q=)   │  │       ExternalBrowserLauncher         │
│  • PresetCatalog               │  │  • Chrome check -> Default / Chooser  │
└────────────────────────────────┘  └───────────────────────────────────────┘
```

### Key State Interactions

- **`manualEditEngine: SearchEngine?`:** Recorded when manual edit mode begins. Whenever `activeEngine != manualEditEngine`, the UI displays the non-adaptation warning banner while preserving `manualQueryOverride` verbatim until the user taps **Restore auto-generated**.
- **`pendingSearchConfirmation: Boolean`:** Set to `true` when **Search** is tapped while `!isManualOverride && omittedFilters.isNotEmpty()`. Tapping **Cancel** dismisses cleanly without firing an Intent; tapping **Search Anyway** launches the external browser Intent.
- **External Browser Launch:** `<queries>` declares `com.android.chrome` and generic `https` `ACTION_VIEW` handlers (zero runtime permissions). Prefers Chrome if enabled and installed; falls back cleanly to default browser/chooser; surfaces a friendly snackbar if no browser handles `https`.

---

## 6. Test Plan (JUnit + Robolectric, pinned to SDK 36)

1. **Single & multiple file formats:** Google produces `filetype:pdf` and `(filetype:pdf OR filetype:exe OR filetype:rar)`; Bing produces uppercase `OR`.
2. **Google `OR` classification:** Verifies Google `OR` (both multi-format and alternative terms) is marked **`UNVERIFIED`** with inline compatibility notice.
3. **Unsupported file formats per engine:** DuckDuckGo accepts single document formats (`pdf`, `doc`, `docx`, `xls`, `xlsx`, `ppt`, `pptx`) and marks `exe`, `msi`, `rar`, `zip`, `txt`, `csv`, `jpg`, `png`, and arbitrary custom extensions **`UNSUPPORTED`** (preserved in state, omitted from query, warning emitted). Google/Bing mark non-document formats **`UNVERIFIED`**.
4. **`OR` compatibility:** DuckDuckGo marks alternative `OR` terms and multi-format `OR` groups **`UNSUPPORTED`** (preserved in state, omitted, warned).
5. **`inbody:` vs. `inurl:` differences:** Bing adapts `intext:` → `inbody:` (**`ADAPTABLE`** + notice) and marks `inurl:` **`UNSUPPORTED`** (asserts `url:` is never emitted). DuckDuckGo emits `inurl:` (**`SUPPORTED`**) and marks `intext:` **`UNSUPPORTED`** (asserts `inbody:` is never emitted). Google marks `intitle:`, `inurl:`, `intext:` **`UNVERIFIED`** with notices.
6. **Date filtering differences:** Google emits `before:`/`after:` and validates `after <= before`. Bing and DuckDuckGo omit inline dates, emit **no `df=` parameter**, and instruct manual filtering on the results page.
7. **Bing conservative 10-term estimator:** Asserts bare parentheses and standalone `OR`/`AND`/`NOT` do not inflate the count; quoted phrases count as 1 phrase term while tracking `rawWordCount`; caution triggers at `~9+` or `rawWordCount > 10`; warning triggers at `> 10` estimated terms.
8. **Mixed supported & unsupported filters:** Asserts supported/adapted clauses emit accurately while unsupported ones are recorded in `omittedFilters` and preserved in `SearchCriteria`.
9. **Engine switching without losing user input:** Switching `Google → Bing → DuckDuckGo → Google` preserves all fields and restores Google's full query.
10. **Manual query editing & engine-switch warning:** Asserts manual edits persist verbatim across engine switches, display the non-adaptation warning banner, and restore cleanly to `autoGeneratedQuery` on **Restore auto-generated**.
11. **Unsupported filter confirmation dialog:** Asserts tapping **Search** with omitted unsupported filters shows the confirmation dialog instead of immediately firing an Intent, **Cancel** aborts launch, and **Search Anyway** launches the external Intent.
12. **Validation, clipboard, URL encoding & browser fallback:** Empty/invalid domain/extension/date errors, exact `ClipboardManager` copy, UTF-8 `q=` URLs without undocumented parameters, Chrome targeting when installed, fallback when absent, and safe handling when no browser exists.
13. **Theme switching & DataStore persistence:** Light/Dark/System tokens apply immediately and preferences survive repository recreation.

---

## 7. APK Build & Delivery Phase

Once approved, execution will follow this exact build and verification sequence:

1. **Generate complete native Android project:** Configure `app_name`, unique `applicationId`, `minSdk = 26`, local Inter & JetBrains Mono fonts, custom adaptive Findly icon, clean manifest (`<queries>` only, no `INTERNET`), Lean Gradle dependencies, and all Kotlin/Compose source files.
2. **Compile & run automated tests:** Execute `compile_applet` and `./gradlew :app:testDebugUnitTest` (Robolectric pinned to SDK 36), fixing any compilation or test failures.
3. **Build Debug APK:** Execute `./gradlew :app:assembleDebug` and resolve any packaging or resource errors.
4. **Verify APK artifact:** Confirm `app/build/outputs/apk/debug/app-debug.apk` exists on disk and report its exact path and file size.
5. **Emulator / device testing honesty & delivery instructions:**
   - **Important environment constraint:** This cloud build environment does **not** expose an Android Emulator or `adb` to the agent. Therefore, the agent will **not** claim to have installed or interactively launched the APK on a device/emulator.
   - Instead, the final delivery will provide:
     - Verified `compile_applet`, unit/Robolectric test, and `assembleDebug` results.
     - Exact APK path (`app/build/outputs/apk/debug/app-debug.apk`).
     - Clear instructions to test interactively via the **AI Studio Streaming Android Emulator** or install the APK locally (`adb install app/build/outputs/apk/debug/app-debug.apk` or via Android Studio / APK export).
