# Findly — Technical & UI Brief

**App Name:** Findly\
**Tagline:** *Search smarter. Find faster.*\
**Platform:** Android (Native project exported from Google AI Studio / Kotlin + Gradle)\
**Repository:** `Obida444/Findly` (`main` branch, currently Private)\
**Last Updated:** December 30, 2026

---

## 1. Overview & Features

Findly is an offline-first, privacy-focused mobile app that helps users build advanced search queries without memorizing search operators. Users can select file formats, apply domain/exact/exclude filters, and launch queries directly in their external browser.

**Core UI Sections:**

* **Header:** Periwinkle squircle brand icon, app title/tagline, and Settings button.
* **Search & Quick Starts:** Keyword input bar and preset chips (*PDF Guides*, *Office Docs*, *Data & Sheets*).
* **File Formats:** Pill chips grouped by Documents (`PDF`, `DOC`, `DOCX`, `TXT`), Data & Slides (`XLS`, `XLSX`, `CSV`, `PPT`, `PPTX`), Apps & Archives (`ZIP`, `RAR`, `EXE`, `MSI`), Media (`JPG`, `PNG`), and Custom extension input + `+ Add` button.
* **Query Refinement:** Website filter, Exact phrase, Exclude words, and collapsible Advanced filters.
* **Query Builder & Output:** `Google | Bing | DDG` segmented control, generated query preview box, `Copy / Edit / Reset` secondary actions, and primary **Search on Google** CTA button.
* **Settings:** Appearance (`System / Light / Dark`), Language (`System default / English / العربية`), Default search engine, and Browser preference (*Prefer Google Chrome*).
* **Launch Screen (Splash):** Minimal iOS-style brand reveal with centered Findly icon, wordmark, tagline, spinner, and *"Initializing Findly..."* status text.

---

## 2. Design System & Style Guide (iOS 18+ Reference)

### Typography

* **Font Family:** SF Pro Display & SF Pro Text
* **Large Title:** `28pt Bold`
* **Card Header:** `17pt Semibold`
* **Body:** `15pt Regular`
* **Caption:** `12pt`

### Dark Mode Palette (OLED)

| Token / Role | Hex Code | Usage |
| :--- | :--- | :--- |
| **OLED Canvas** | `#000000` | Main screen background |
| **Elevated Card** | `#1C1C1E` | Inset grouped cards (`22px` corner radius) |
| **Surface / Chip** | `#2C2C2E` | Unselected chips, borders, disabled buttons |
| **Primary Periwinkle** | `#9FA8DA` | Primary CTA fill, active borders/tints |
| **Primary CTA Pressed** | `#8692CC` | Pressed state for primary button |
| **Primary Text** | `#FFFFFF` | Headings and primary labels |
| **Secondary Text** | `#8E8E93` | Subtitles, hints, captions |

### Light Mode Palette

| Token / Role | Hex Code | Usage |
| :--- | :--- | :--- |
| **System Background** | `#F2F2F7` | Main screen background, unselected pills |
| **Elevated Card** | `#FFFFFF` | Cards and inset containers with `rgba(0,0,0,0.05)` shadow |
| **Input / Chip** | `#E5E5EA` | Presentation board canvas, input surfaces |
| **Primary Periwinkle** | `#6C7AE0` | Primary CTA fill (`#FFFFFF` text) |
| **Active Pill Tint** | `rgba(108, 122, 224, 0.15)` | Selected format pill fill with `#5C6BC0` text |
| **Primary Text** | `#000000` | Headings and primary labels |
| **Secondary Text** | `#6E6E73` | Subtitles, hints, captions |

---

## 3. Identified UI Bugs & Fixes Needed

1. **Quick Starts Chip Row Overflow & Clipping**

   * *Issue:* Selecting **Office Docs** expands the chip with a checkmark and pushes **Data & Sheets** past the right card boundary, truncating it into *"Data & She"* with no scroll indicator or wrap.
   * *Fix Direction:* Enable proper horizontal scrolling with edge fade/padding, wrap chips to a second line, or use responsive sizing.

2. **Unclipped Touch/Press Feedback on Chips**

   * *Issue:* Pressing and holding **PDF Guides** renders a gray rectangular/rounded pressed-state highlight box **outside** the pill's border, overlapping its edges.
   * *Fix Direction:* Ensure the press/ripple layer and visible background share the exact same corner radius and clipping (`clipToOutline` / `overflow: hidden`).

3. **Brand Logo Color Desaturation in Dark Mode**

   * *Issue:* Switching from Light Mode to Dark Mode shifts the header brand icon from its rich, saturated blue/indigo-violet to a paler, washed-out periwinkle-gray.
   * *Fix Direction:* Lock the brand icon background color to the original Light Mode color and keep the magnifying-glass glyph crisp white (`#FFFFFF`) in both themes.

4. **Cold-Start Theme Flash & Splash Cross-Fade Ghosting**

   * *Issue:* Even with **Settings → Appearance** explicitly set to **Dark**, cold-starting the app renders the native launch card and full splash screen in Light Mode (white) for \~2.5s before abruptly flipping to Dark Mode (\~`00:04.67`) with a brief stray vertical line near the top-left, then cross-fading the main UI over the splash screen (\~`00:05.33`), causing ghosted text/icon overlap.
   * *Fix Direction:* Load the saved Appearance preference synchronously *before* the first splash frame renders, remove/hide the splash cleanly before showing the main UI, and inspect top-level containers for the stray vertical artifact.

5. **Language Control Truncation (Settings)**

   * *Issue:* In the Settings **Language** segmented control, *"System default"* is truncated to *"System de..."*.
   * *Fix Direction:* Shorten the label (e.g., *"System"*) or adjust horizontal padding/font sizing.

---

## 4. Current Project Step & Next Actions

* **Completed:**

  * App UI tested on device via USB debugging.
  * Light & Dark Mode UI Design System Bento Boards generated.
  * All startup, theme, and chip UI bugs documented with copy-paste prompts.
  * Source code successfully pushed from Google AI Studio to GitHub (`Obida444/Findly`, containing `app/`, `gradle/`, `build.gradle.kts`, `gradlew`).
  * Reference selected for repo presentation (**Seal** Android repo layout for `README.md`).

* **Exact Current Step — Step 1: Build the APK via GitHub Actions**

  * We are currently pausing before creating a GitHub Release because no `.apk` file has been compiled yet.
  * **Immediate action:** On `Obida444/Findly` (`Code` tab), click **Add file → Create new file**, name it `.github/workflows/build-apk.yml`, paste the Gradle `assembleDebug` workflow, and commit it.

* **Upcoming Steps (in order):**

  1. Run the GitHub Actions workflow under the **Actions** tab and download the compiled `Findly-debug-apk` artifact.
  2. Create a GitHub **Release** (`v1.0.0`), attach the `.apk` under **Binaries**, and publish it.
  3. (Optional) Switch `Obida444/Findly` to **Public** or invite your friend so they can download the APK link.
  4. Replace the default Google AI Studio `README.md` with a clean **Seal-inspired** Findly README (logo, tagline, `English | العربية`, release badge, and side-by-side screenshots).