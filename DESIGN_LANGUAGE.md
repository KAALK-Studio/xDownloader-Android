# Hoor Design Language
## Android Design System — iGet Reference Specification
### Visual Language, Symmetrical Shell Architecture, Bilingual LTR/RTL & Engineering Standard

**Version:** 0.1 *(Successor to MIES 2.3 — iGet Production Edition)*  
**Publisher:** Hoorband Studio (`https://hoorband.com` · `info@hoorband.com`)  
**Reference Application:** iGet Download Manager (`com.hoorband.iget` · `v1.0.0`)  
**Platform:** Android (API 26–36, Edge-to-Edge, Adaptive Handheld & Tablet)  
**Language Scope:** Bilingual English (LTR) & Persian / فارسی (RTL) with Build-Time Toggle  
**Design Philosophy:** Less Is More — Quiet Precision  
**Product Philosophy:** Professional Capability. Minimal Resource Consumption.

---

## Summary of Evolution (MIES 2.3 → Hoor v0.1)

**Hoor Design Language v0.1** codifies the refined visual, structural, and reliability architecture proven in **iGet Download Manager**:

1. **Pixel-Matched Grid & Symmetrical Rounded Panels:** Establishes strict `8.dp` (`space2`) outer margins on all four edges (`start`, `end`, `top`, `bottom`) and `9.dp` (`radiusPanel`) corner radii across both the Workspace box and Application Menu cards, anchored between a synchronized two-tier `48.dp + 48.dp` upper header/ribbon and a synchronized `50.dp` bottom status/footer strip.
2. **Pane-Scoped Edge-to-Edge Safe Insets:** Isolates `displayCutout` insets per pane (`menuSafePadding` vs `shellSafePadding`) in persistent side-by-side layouts (`>= 840.dp`), computes outer clearance via `maxOf(edgePad, cutout)` without additive margin bloat, and restricts rounded-corner clearance (`extraBottomFromCorner`) strictly to `bottomInset`.
3. **Streamlined Navigation Menu & Identity Footer:** Replaces the legacy Appearance section with **Interface** (housing Language, Theme, Accent, and all Ribbon/Status/Button visibility toggles), replaces the separate footer card with a clean two-tier branded header (`[Logo] iGet Download Manager v1.0.0` + `Options:` sub-row) and a Status-Bar-aligned footer (`Developed by Hoorband Studio` link + copyright + adaptive `Exit` button obeying button label/icon preferences).
4. **8-Second Rolling Speed Monitor & Build-Flagged Telemetry:** Promotes a dedicated **Speed Monitor** accordion section (`0.5s`-sampled 8-second moving average chart with `50%` opacity area fills for Download and Upload), while gating heavy hardware Resource Usage telemetry behind `AppBuildFeatures.ENABLE_RESOURCE_USAGE`.
5. **Interactive Torrent/Magnet Staging & Lifecycle Hardening:** Introduces staged `.torrent` / `magnet:?` metadata & tracker prefetching with hierarchical file-selection trees, user-visible `.nomedia` temporary staging directories, user-friendly network mode pills (`Any Network` / `Wi-Fi Only`), and crash-resilient foreground service & Room transaction contracts.

---

# 1. PURPOSE AND SCOPE

This specification defines the visual language, spatial grid, interaction patterns, localization rules, and systems engineering discipline for **iGet Download Manager** and all Android applications crafted by **Hoorband Studio**.

## 1.1 Core Statement

**Professional Capability. Minimal Resource Consumption.**

Every surface, border, chart, and background worker must deliver desktop-grade utility without visual noise, wasted pixels, or unguarded runtime overhead.

## 1.2 Design & Engineering Principles

1. **Less Is More:** Remove redundant chrome, drop shadows, and decorative color clutter so user content and controls remain sharp and immediately scannable.
2. **Architectural Alignment:** Horizontal dividers, header tiers, rounded container margins (`8.dp`), corner radii (`9.dp`), and bottom utility bars must align seamlessly across adjacent panes in both Portrait (drawer) and Landscape/Tablet (split-view).
3. **Quiet Precision:** Communicate hierarchy through `1.dp` structural borders, subtle Granite lightness steps, tabular numerals (`tnum`), and a single restrained Accent Color.
4. **True Functional Integrity:** Never ship placeholder controls or fake telemetry. Every visible action connects directly to persistent `Room` state, `OkHttp`, `jlibtorrent`, Storage Access Framework (`SAF`), or foreground service execution.
5. **Bilingual Parity:** Maintain identical structure, spacing, and tactile behavior in English (`LTR`) and Persian (`RTL`), while shielding directional technical strings (transfer rates, speeds, URLs, timers) from BiDi inversion.

---

# 2. VISUAL FOUNDATION & COLOR TOKENS

All colors flow through centralized semantic tokens (`MiesColors` via `LocalMiesColors`, bridged into `MaterialTheme.colorScheme`). Hardcoded hex strings inside UI composables are forbidden.

## 2.1 Neutral Grayscale Palettes

### Light Theme — Granite

| Token | Role | HEX |
|---|---|---|
| `background` | Root canvas, Header/Ribbon top tier, Status/Footer bar | `#E7E7E5` |
| `surface` | Command strip, `Options:` sub-tier, inputs, secondary pills | `#EEEEEC` |
| `surfaceElevated` | Rounded Workspace panel, accordion cards, dialogs, menus | `#F3F3F1` |
| `textPrimary` | Titles, active tab labels, primary values | `#333331` |
| `textSecondary` | Subtitles, metadata, inactive tabs, developer prefix | `#686865` |
| `textTertiary` | Captions, copyright line, inactive scheduler hints | `#8A8A86` |
| `border` | `1.dp` structural outlines & shell region dividers | `#C9C9C5` |
| `divider` | Subtle row separators & progress tracks | `#D8D8D4` |
| `disabled` | Disabled controls and text | `#B8B8B3` |
| `iconPrimary` | Primary toolbar and action icons | `#555550` |
| `iconSecondary` | Chevrons, metadata and disclosure icons | `#858580` |
| `onAccent` | Text/icons rendered over solid accent fills | `#F3F3F1` |

### Dark Theme — Deep Granite (Default)

| Token | Role | HEX |
|---|---|---|
| `background` | Root canvas, Header/Ribbon top tier, Status/Footer bar | `#292A29` |
| `surface` | Command strip, `Options:` sub-tier, inputs, secondary pills | `#323332` |
| `surfaceElevated` | Rounded Workspace panel, accordion cards, dialogs, menus | `#3B3C3A` |
| `textPrimary` | Titles, active tab labels, primary values | `#E4E4E0` |
| `textSecondary` | Subtitles, metadata, inactive tabs, developer prefix | `#B0B0AA` |
| `textTertiary` | Captions, copyright line, inactive scheduler hints | `#8D8D87` |
| `border` | `1.dp` structural outlines & shell region dividers | `#555651` |
| `divider` | Subtle row separators & progress tracks | `#41423F` |
| `disabled` | Disabled controls and text | `#666760` |
| `iconPrimary` | Primary toolbar and action icons | `#D0D0CA` |
| `iconSecondary` | Chevrons, metadata and disclosure icons | `#A2A29B` |
| `onAccent` | Text/icons rendered over solid accent fills | `#292A29` |

**Neutrality Rules:**
- Pure `#FFFFFF` and `#000000` are prohibited as UI surfaces or text colors.
- Default first-launch theme is **Dark (Deep Granite)**; runtime switching supports **System**, **Light**, and **Dark**.
- Root backgrounds and list canvases remain strictly neutral Granite.

## 2.2 Single-Accent Color System

Only **one** non-neutral Accent Color is active globally (**Muted Blue** default):

| Accent Name | Dark / Base HEX | Light Action HEX |
|---|---|---|
| **Muted Blue (Default)** | `#718DA8` | `#56728D` |
| Sage Green | `#829A86` | `#637B67` |
| Terracotta | `#B98270` | `#9C6655` |
| Olive | `#92966B` | `#73774E` |
| Lavender | `#9387A8` | `#75698A` |
| Muted Teal | `#659A96` | `#4B7D79` |
| Dusty Rose | `#B98591` | `#9A6874` |
| Soft Amber | `#B39360` | `#937544` |

Derived accent tokens:
- `accentContainer`: `accent.copy(alpha = 0.16f)` (Light) / `accent.copy(alpha = 0.20f)` (Dark) — active filter pills, switches, and highlighted ribbon states.
- `selectedSurface`: `accent.copy(alpha = 0.10f)` (Light) / `accent.copy(alpha = 0.12f)` (Dark) — selected queue rows/cards.
- **Semantic Inline Links & Badges:** Version tags (`v1.0.0`) and clickable attribution links (`Hoorband Studio`) use `colors.accent` (underlined for links).

## 2.3 Chart Series Palette (Speed Monitor & Telemetry)

For dual-series timeline charts (`SpeedMonitorPanel` and optional `ResourceUsagePanel`):
- `chartSystemGreen`: `#539B6D` (Light) / `#72B588` (Dark) — **Download Speed** (or System load) with `1.5.dp` rounded stroke and **50% alpha (`0.50f`)** area fill to baseline.
- `chartAppBlue`: `#4F8CC2` (Light) / `#6DA8D6` (Dark) — **Upload Speed** (or App load) with `1.5.dp` rounded stroke and **50% alpha (`0.50f`)** area fill to baseline.
- Chart grid uses crisp `4 × 6` subdivisions in `colors.divider.copy(alpha = 0.7f)` inside a `colors.background` frame bordered by `1.dp` `colors.border`.

---

# 3. GEOMETRY, SPACING & TYPOGRAPHY

## 3.1 Borders & Corner Radii (`MiesDimens`)

- **Standard Border Width:** `1.dp` (`borderWidth`); `0.dp` drop shadows on cards, panels, and buttons.
- **Corner Radius Scale:**
  - `radiusSmall`: `4.dp` — badges, segmented-selector inner tabs, chart frames, small inline links.
  - `radiusButton` / `radiusInput` / `radiusSmallContainer`: `6.dp` — action buttons, text fields, ribbon pills, filter boxes, menu brand logo badge.
  - `radiusCard` / `radiusNavSelection`: `8.dp` — item cards inside lists/grids and dialog file containers.
  - `radiusDialog` / `radiusPanel`: `9.dp` — **all top-level workspace panels, menu accordion cards, and modal dialogs**.

## 3.2 Spacing & Symmetrical Margin Contract (`4.dp` Grid)

`space1 = 4.dp`, `space2 = 8.dp`, `space3 = 12.dp`, `space4 = 16.dp`, `space5 = 20.dp`, `space6 = 24.dp`, `space8 = 32.dp`, `space10 = 40.dp`, `space12 = 48.dp`.

**Hoor v0.1 Rounded-Container Margin Contract:**
- Every primary rounded panel (`Downloads` workspace box and all Application Menu accordion cards) uses **`8.dp` (`space2`)** on all four outer edges (`start`, `end`, `top`, `bottom`), with **`12.dp` (`space3`)** internal content padding.
- Across the `1.dp` vertical split-view divider (`maxWidth >= 840.dp`), both panels sit exactly `8.dp` from the divider (`8.dp | 1.dp | 8.dp`).

## 3.3 Typography & Localization Pairing

| Token | Size | Line Height | Weight |
|---|---|---|---|
| `display` | `28.sp` | `34.sp` | Medium (500) |
| `pageTitle` | `22.sp` | `28.sp` | Medium (500) |
| `sectionTitle` | `16.sp` | `22.sp` | SemiBold (600) |
| `bodyLarge` | `16.sp` | `24.sp` | Regular (400) |
| `body` | `14.sp` | `20.sp` | Regular (400) |
| `secondary` | `12.sp` | `16.sp` | Regular (400) |
| `caption` | `11.sp` | `14.sp` | Regular (400) |
| `button` | `14.sp` | `18.sp` | Medium (500) |

- **English (`LTR`):** System `FontFamily.SansSerif`.
- **Persian (`RTL`):** Locally bundled **Vazirmatn** `.ttf` family (`Regular`, `Medium`, `SemiBold`, `Bold` in `res/font/vazirmatn_*.ttf`).
- **Tabular Numerals:** `fontFeatureSettings = "tnum"` on live speeds, ETA, progress %, scheduler windows, and chart readouts.
- **Language Switcher Feature Flag:** `AppBuildFeatures.ENABLE_LANGUAGE_SWITCHER` (`1` = shown under **Interface**; `0` = hidden and locked to English LTR).

---

# 4. ICONOGRAPHY & BRAND MARK

- **UI Icons (`MiesIcons`):** Uniform `24 × 24.dp` vector outlines (`1.7.dp` stroke, `StrokeCap.Round`, `StrokeJoin.Round`), `18.dp` in ribbon/footer buttons, `16.dp` in menu/workspace headers, `12.dp` in status-bar transfer arrows.
- **App Logo & Adaptive Icon:** Minimal monochrome download stroke vector (`ic_launcher_foreground.xml` in `#E4E4E0` over `#292A29 → #353735` Deep Granite adaptive background, plus `24.dp` UI vector `ic_brand_logo.xml`), rendered at `26.dp` (`16.dp` icon inside a `surfaceElevated` `radiusButton` `6.dp` framed badge with `1.dp` border) in the Application Menu header.

---

# 5. APPLICATION SHELL & SAFE-INSET ARCHITECTURE

`MiesDownloadManagerScreen` (`MiesApplicationShell.kt`) runs full edge-to-edge (`enableEdgeToEdge()`) with hardware-aware insets via `rememberMiesDisplaySafePadding()`.

## 5.1 Pane-Scoped Safe-Area Rules (`MiesSafeInsets`)

1. **Vertical Rounded-Corner Clearance Only:** API 31+ `RoundedCorner` radii (`POSITION_BOTTOM_LEFT`, `POSITION_BOTTOM_RIGHT`) adjust **`bottomInset`** (`extraBottomFromCorner`) so bottom status/footer text never clips in curved corners. Corner radii **never** inflate left or right horizontal margins.
2. **Outer-Only Cutout Clearance:** `cutoutStart` / `cutoutEnd` measure `WindowInsets.displayCutout` only on the physical edge(s) touching the screen bezel:
   - In **Persistent Split-View (`maxWidth >= 840.dp`)**:
     - Menu receives `menuSafePadding = safePadding.copy(cutoutEnd = 0.dp, ...)`
     - Workspace shell receives `shellSafePadding = safePadding.copy(cutoutStart = 0.dp, ...)`
   - In **Drawer Mode (`< 840.dp`)**: Menu zeroes `cutoutEnd`; Workspace uses full `safePadding`.
3. **Non-Additive Padding:** Outer horizontal margins use `maxOf(edgePad, cutout)`—never `edgePad + cutout`—keeping 0° and 180° landscape rotations compact and free of double-margin gaps.

## 5.2 Synchronized Two-Tier Upper Header (`MiesRibbon` ↔ Menu Header)

Both panes share identical vertical tracks from `safePadding.topInset`:
- **Tier 1 (`48.dp` height on `colors.background` + `1.dp` bottom divider):**
  - **Application Menu:** `[26.dp Logo]` · **`iGet Download Manager`** (`15.sp` Bold) · **`v1.0.0`** (`11.5.sp` SemiBold in `colors.accent`).
  - **Ribbon:** Hamburger trigger (`< 840.dp` only) + Tabs (`Download`, `Queue`, `View` with `30.dp × 2.dp` active bottom accent bar) + `Pin` + `Collapse/Expand`.
- **Tier 2 (`48.dp` height on `colors.surface` + `1.dp` bottom divider, synchronized `AnimatedVisibility`):**
  - **Application Menu:** **`Options:`** (`گزینه‌ها:` in Persian).
  - **Ribbon:** Single non-wrapping command strip supporting **Icon-Only**, **Icon + Label**, and **Label-Only** via `MiesAdaptiveActionButton` (`36.dp` button, `18.dp` icon).
  - **Contextual Highlighting (Queue Tab):** `Start`, `Force Start`, `Pause`, and `Stop` highlight only when all selected items share that exact state.

## 5.3 Application Menu (`MiesApplicationMenu` — `304.dp + startPad`)

Uses `colors.background` canvas and a scrollable single-accordion column (`space2 = 8.dp` spacing and outer padding; `radiusPanel = 9.dp` cards on `surfaceElevated`):

1. **Settings:**
   - **Download Folder** (`OpenDocumentTree` SAF selector).
   - **Network Mode** segmented pill: `Any Network` vs `Wi-Fi Only` (`pauseOnMetered`).
   - **Auto-start queued items** switch (enabled by default).
   - **Segments** (`1–32`) and **Parallel Slots** (`1–32`) numeric steppers.
2. **Interface** *(evolved from Appearance)*:
   - **Language** segmented pill (`English` / `فارسی`, when `ENABLE_LANGUAGE_SWITCHER == 1`).
   - **Theme** segmented pill (`System` / `Light` / `Dark`).
   - **Accent Color** (8 circular `26.dp` swatches).
   - Layout & Ribbon toggles: `Show Ribbon`, `Expand Ribbon Bar`, `Auto-hide Ribbon`, `Show Status Bar`, `Show Button Labels`, `Show Button Icons`.
3. **Scheduler:** Master switch + `Start Time` / `End Time` steppers (`HH:mm`).
4. **Speed Limiter:** Master switch + `Download` and `Upload` cap steppers (`KB/s` / `MB/s`).
5. **Speed Monitor:** Live `0.5s`-sampled **8-second moving average** dual-series chart (`30s` / `60` slots) plotting **Download** (`chartSystemGreen`, `50%` fill) and **Upload** (`chartAppBlue`, `50%` fill) with live average readout and adaptive peak scale.
6. *(Optional Build-Flagged)* **Resource Usage:** Hidden by default (`AppBuildFeatures.ENABLE_RESOURCE_USAGE = 0`); when set to `1`, renders the 6-panel CPU/GPU/RAM/Network/Storage/Battery monitor (`500ms` background sampling).

## 5.4 Synchronized Bottom Bar (`MiesStatusBar` ↔ Menu Footer)

Both panes terminate at `safePadding.bottomInset` with a `1.dp` top divider and `50.dp` (`statusBarMinHeight`) row on `colors.background`:
- **Menu Footer:**
  - **Leading (2 lines):** Line 1 `Developed by ` (`textSecondary`) + underlined clickable **`Hoorband Studio`** (`colors.accent`, opens `https://hoorband.com`); Line 2 `© 2026 All rights reserved.` (`10.sp`, `textTertiary`).
  - **Trailing:** Adaptive **`Exit`** button (`MiesAdaptiveActionButton`, `36.dp` height, `surfaceBackground = true`), dynamically honoring `Show Button Labels` and `Show Button Icons`.
- **Workspace Status Bar (`MiesStatusBar`, toggleable via `Show Status Bar`):**
  - **Leading (2 lines):** Active/Total/Selected count + BiDi-locked (`LayoutDirection.Ltr`) `[dlSpeed] ↓ • ↑ [ulSpeed]`.
  - **Trailing (2 lines, end-aligned):** `Sched: HH:mm–HH:mm` (or `No schedule`) + `Limit: ↓X · ↑Y` (or `Unlimited`).

## 5.5 Workspace (`DownloadWorkspace` & `DownloadItemRow`)

Occupies `Modifier.weight(1f)` inside an `8.dp`-margined `radiusPanel` (`9.dp`) container:
- Header shows `Downloads` (or `<N> Selected` + `Select All`/`Clear`), optional Search bar, fallback Menu/Expand triggers when Ribbon is hidden, and 5 equal-width status filter pills (`All`, `Active`, `Paused`, `Completed`, `Failed`).
- Supports **List** (`LazyColumn` with drag-and-drop reordering and edge auto-scroll) and **Grid** (`LazyVerticalGrid`) modes, tap/long-press/right-click context menus, and deterministic Back-button unwinding.

## 5.6 Dialogs (`DownloadDialogsHost`)

All dialogs use `MiesDialog` (`9.dp` radius, `1.dp` border, `surfaceElevated`, non-blur scrim):
- **Add Downloads:** Multi-line URL/magnet/torrent input, `Paste`, `.torrent` file picker (`OpenDocument`), text-list import, segment selector, and **Staged Torrent / Magnet Contents** tree (`Select All`, `Select None`, `Invert`, live magnet metadata/tracker prefetch with retry).
- **Download Details:** Metadata summary, trackers, live prefetch for magnet links, and editable per-file BitTorrent priority checkboxes.
- **Set Location / Edit Trackers / Delete + Files / Export Queue List** (`.txt` / `.json`).

---

# 6. PERSISTENCE, TRANSFER ENGINES & RELIABILITY CONTRACT

- **Persistence (`Room` — `iget.db`):** Stores `DownloadTaskEntity`, `DownloadSegmentEntity`, `TorrentFileEntity`, and `AppSettingsEntity`. Segment and torrent-file snapshot writes execute inside guarded `@Transaction` checks (`getTask(taskId) != null`) to eliminate `SQLiteConstraintException` races on concurrent deletion.
- **HTTP/HTTPS (`HttpDownloadRunner`):** `HEAD` + `Range` probing, positional `FileChannel` multi-segment writes with dynamic connection work-stealing (`>= 256 KB`), and sanitized final filenames before promotion.
- **BitTorrent & Magnet (`TorrentEngine` via `libtorrent4j`):** DHT, LSD, UPnP/NAT-PMP, uTP, `.resume` persistence, live metadata prefetch, selective file priorities, `forceRecheck()`, tracker replacement, and seeding control; all native JNI callbacks are wrapped in `runCatching`.
- **Visible `.nomedia` Staging & Storage:** Active transfers write inside a visible temporary staging folder containing `.nomedia` inside the chosen download directory so users can see progress in file managers without polluting Android MediaStore galleries.
- **Foreground Service & Bounded I/O:** `DownloadForegroundService` (`dataSync`, `targetSdk = 36`) always satisfies `startForeground(...)` prior to `stopForeground` / `stopSelf` (preventing Android 12+ `ForegroundServiceDidNotStartInTimeException` on fast completions) and binds a `CoroutineExceptionHandler`. URI reads are chunk-bounded (`16 MB` max for `.torrent` parsing, `2 MB` max for list imports) to prevent OOM.

---

# 7. IMPLEMENTATION CHECKLIST FOR FUTURE UPDATES

1. Consume `MiesTheme.colors`, `MiesTheme.typography`, `MiesTheme.strings`, and `MiesDimens`—never hardcode colors, radii, or user-facing strings.
2. Preserve the **`8.dp` outer margin + `9.dp` corner radius + `48.dp / 48.dp / 50.dp` grid alignment** between the Menu and Workspace panes.
3. Keep pane-scoped cutout insets (`menuSafePadding` / `shellSafePadding`) and non-additive `maxOf(edge, cutout)` margins; never apply rounded-corner offsets horizontally.
4. Verify **Granite (Light)** and **Deep Granite (Dark)**, **English (LTR)** and **Persian (`RTL` + `Vazirmatn`)**, and all three button presentation modes (**Icon-Only**, **Icon + Label**, **Label-Only**).
5. Ensure zero dead-end UI or mock data; keep all I/O, picker launches, and native callbacks defensively bounded and error-guarded.
