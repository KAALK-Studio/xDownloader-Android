# MIES Design Language
## Android Design System — iGet Reference Specification
### Visual Language, Bilingual LTR/RTL Architecture, Interaction Model & Performance Standard

**Version:** 2.3 (iGet Production Edition)  
**Publisher:** Hoorband Studio (`https://hoorband.com` · `info@hoorband.com`)  
**Reference Application:** iGet (`com.hoorband.iget`)  
**Platform:** Android (API 26+, Adaptive Tablet-First & Handheld-Ready)  
**Language Scope:** Bilingual English (LTR) & Persian / فارسی (RTL) with Build-Time Language Toggle  
**Design Philosophy:** Less Is More — Quiet Precision  
**Product Philosophy:** Professional Capability. Minimal Resource Consumption.  

---

## Summary of v2.3 Evolution

This edition updates the design language to match the implemented **iGet** architecture:

1. **Neutral Granite & Deep Granite Discipline:** Enforces the exact 11-token Granite (Light) and Deep Granite (Dark) palettes, paired with one user-configurable muted Accent Color (`Muted Blue` default) and zero decorative color clutter.
2. **Bilingual LTR/RTL & Bundled Typography:** Replaces English-only constraints with full English (LTR, system sans-serif) and Persian (RTL, locally bundled `Vazirmatn` font family) support, guarded by a build-time toggle (`ENABLE_LANGUAGE_SWITCHER`) and BiDi isolation on numeric transfer/speed indicators.
3. **Streamlined Two-Row Ribbon & Persistent Sidebar:** Combines the Hamburger trigger, Ribbon Tabs (`Download`, `Queue`, `View`), Pin, and Collapse controls on a compact 48dp upper row, above a single non-wrapping 48dp command strip supporting Icon-Only, Icon + Label, and Label-Only modes with contextual state highlighting. Automatically docks the 312dp Application Menu as a persistent sidebar at `width >= 840dp`.
4. **Domain-Focused Status Bar + Dedicated Resource Monitor:** Moves live CPU, GPU, RAM, Network, Storage, and Battery Task-Manager charts (500ms rolling 30s history) into a dedicated **Resource Usage** section in the Application Menu, leaving the mandatory bottom Status Bar clean for live active/total counts, BiDi-safe download/upload rates, Scheduler window, and Speed Limit cap.

---

# 1. PURPOSE AND SCOPE

This specification defines the visual system, shell layout, interaction contracts, localization rules, and performance discipline for **iGet** and companion Android applications by **Hoorband Studio**.

Modern Android hardware offers desktop-class CPU, memory, storage, and networking capabilities. Applications should expose full professional capability—multi-segment downloads, BitTorrent/Magnet swarm management, queue ordering, speed limiting, scheduling, and real-time hardware telemetry—without desktop visual clutter or wasteful rendering overhead.

## 1.1 Core Statement

**Professional Capability. Minimal Resource Consumption.**

Every visual token, surface, control, and background collector must justify its CPU, GPU, memory, and battery footprint.

## 1.2 Engineering & Design Principles

1. **Less Is More:** Eliminate decorative complexity while keeping professional workflows one tap or click away.
2. **Quiet Precision:** Rely on thin 1dp borders, subtle lightness steps, and restrained accents rather than heavy shadows or bright fills.
3. **True Functional Integrity:** Every visible control, ribbon command, menu switch, and telemetry metric must execute real logic backed by durable persistence (`Room`), `OkHttp`, `jlibtorrent`, SAF storage, and foreground services. Never render placeholder data or dead-end controls.
4. **Bilingual Parity:** Maintain identical command hierarchy, spacing, and clarity in both English (LTR) and Persian (RTL), while protecting directional technical strings (URLs, speeds, timers) from BiDi reversal.
5. **Resource Discipline:** Real-time hardware telemetry must sample on background threads at fixed intervals (`500ms`), pause when backgrounded, and throttle UI state emission when the chart panel is closed.

---

# 2. VISUAL FOUNDATION & COLOR TOKENS

All colors are provided via centralized semantic tokens (`MiesColors` via `LocalMiesColors`) and bridged into `MaterialTheme.colorScheme`. Hardcoded hex values inside UI composables are strictly prohibited.

## 2.1 Neutral Grayscale Palettes

### Light Theme — Granite

| Token | Role | HEX |
|---|---|---|
| `background` | Root canvas, Ribbon header, Status Bar | `#E7E7E5` |
| `surface` | Command strip, drawer body, input fields, secondary buttons | `#EEEEEC` |
| `surfaceElevated` | Cards, dialogs, dropdown menus, menu accordion cards | `#F3F3F1` |
| `textPrimary` | Primary labels, titles, active tab text | `#333331` |
| `textSecondary` | Metadata, subtitles, inactive tab labels | `#686865` |
| `textTertiary` | Captions, inactive scheduler, hints | `#8A8A86` |
| `border` | 1dp structural outlines & dividers between shell regions | `#C9C9C5` |
| `divider` | Subtle list row separators & progress tracks | `#D8D8D4` |
| `disabled` | Disabled icons and labels | `#B8B8B3` |
| `iconPrimary` | Primary toolbar and row action icons | `#555550` |
| `iconSecondary` | Secondary chevrons, disclosure and metadata icons | `#858580` |
| `onAccent` | Text/icons rendered atop solid accent fills | `#F3F3F1` |

### Dark Theme — Deep Granite (Default)

| Token | Role | HEX |
|---|---|---|
| `background` | Root canvas, Ribbon header, Status Bar | `#292A29` |
| `surface` | Command strip, drawer body, input fields, secondary buttons | `#323332` |
| `surfaceElevated` | Cards, dialogs, dropdown menus, menu accordion cards | `#3B3C3A` |
| `textPrimary` | Primary labels, titles, active tab text | `#E4E4E0` |
| `textSecondary` | Metadata, subtitles, inactive tab labels | `#B0B0AA` |
| `textTertiary` | Captions, inactive scheduler, hints | `#8D8D87` |
| `border` | 1dp structural outlines & dividers between shell regions | `#555651` |
| `divider` | Subtle list row separators & progress tracks | `#41423F` |
| `disabled` | Disabled icons and labels | `#666760` |
| `iconPrimary` | Primary toolbar and row action icons | `#D0D0CA` |
| `iconSecondary` | Secondary chevrons, disclosure and metadata icons | `#A2A29B` |
| `onAccent` | Text/icons rendered atop solid accent fills | `#292A29` |

**Neutrality Rules:**
- Pure `#FFFFFF` and `#000000` are forbidden as standard UI surfaces or text colors.
- Dark theme defaults to `MiesThemeMode.DARK` on first launch; users may switch between **System**, **Light**, and **Dark** at runtime.
- Never tint root backgrounds or list surfaces with green, blue, or warm hues.

## 2.2 Single-Accent Color System

Only **one** non-neutral Accent Color is active at a time. The default accent is **Muted Blue (`#718DA8`)**.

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
- `accentContainer`: `accent.copy(alpha = 0.16f)` (Light) / `accent.copy(alpha = 0.20f)` (Dark) — used for active switches, highlighted state borders/pills, and primary icon emphasis.
- `selectedSurface`: `accent.copy(alpha = 0.10f)` (Light) / `accent.copy(alpha = 0.12f)` (Dark) — used for selected download rows/cards.

## 2.3 Telemetry Graph Color Exception

To replicate familiar Task-Manager legibility inside the **Resource Usage** panel without introducing backdrop blur:
- `chartAppBlue`: `#4F8CC2` (Light) / `#6DA8D6` (Dark), rendered as a solid stroke with **50% alpha (`0.50f`)** area fill representing **App consumption**.
- `chartSystemGreen`: `#539B6D` (Light) / `#72B588` (Dark), rendered as a solid stroke with **50% alpha (`0.50f`)** area fill representing **Total System consumption**.
- Unfilled canvas area above the system curve represents **Available / Free** capacity.

---

# 3. GEOMETRY, SPACING & TYPOGRAPHY

## 3.1 Borders & Corner Radii (`MiesDimens`)

- **Standard Border Width:** `1.dp` (`borderWidth`). Avoid heavy elevation drop shadows (`0.dp` shadow elevation across cards, buttons, and menus).
- **Corner Radius Scale:**
  - `radiusSmall`: `4.dp` (small badges, segmented-selector inner pills, swatch chips)
  - `radiusButton` / `radiusInput` / `radiusSmallContainer`: `6.dp` (buttons, text fields, ribbon action tiles, resource cards)
  - `radiusCard` / `radiusNavSelection`: `8.dp` (accordion cards, grid cards, dialog file boxes)
  - `radiusDialog` / `radiusPanel`: `9.dp` (modal dialogs and large panels)

## 3.2 Spacing Scale (`4dp` Grid)

`space1 = 4.dp`, `space2 = 8.dp`, `space3 = 12.dp`, `space4 = 16.dp`, `space5 = 20.dp`, `space6 = 24.dp`, `space8 = 32.dp`, `space10 = 40.dp`, `space12 = 48.dp`.

## 3.3 Typography & Localization Pairing

| Token | Size | Line Height | Weight |
|---|---|---|---|
| `display` | `28sp` | `34sp` | Medium (500) |
| `pageTitle` | `22sp` | `28sp` | Medium (500) |
| `sectionTitle` | `16sp` | `22sp` | SemiBold (600) |
| `bodyLarge` | `16sp` | `24sp` | Regular (400) |
| `body` | `14sp` | `20sp` | Regular (400) |
| `secondary` | `12sp` | `16sp` | Regular (400) |
| `caption` | `11sp` | `14sp` | Regular (400) |
| `button` | `14sp` | `18sp` | Medium (500) |

- **English (`LTR`):** Uses Android system `FontFamily.SansSerif` (Roboto).
- **Persian (`RTL`):** Uses locally bundled **Vazirmatn** `.ttf` fonts (`Regular`, `Medium`, `SemiBold`, `Bold` in `res/font/vazirmatn_*.ttf`)—never runtime downloadable fonts.
- **Tabular Numerals:** Apply `fontFeatureSettings = "tnum"` on download speeds, sizes, ETAs, percentages, scheduler times, and telemetry readouts to eliminate horizontal jitter during 500ms updates.
- **Store / Build Feature Switch:** `AppBuildFeatures.ENABLE_LANGUAGE_SWITCHER` (`1` = expose English/Persian switcher in Settings; `0` = strip switcher and lock English LTR for international store variants).

---

# 4. ICONOGRAPHY

All UI symbols use `MiesIcons`, constructed as uniform `24 × 24dp` Compose `ImageVector` outlines:
- **Stroke:** `1.7dp` width, `StrokeCap.Round`, `StrokeJoin.Round`, zero decorative gradients.
- **Tactile Clarity:** Overflow menus (`MoreVertical`) and drag grips use `1.7f` dot radii for clear visual contrast on high-DPI screens.
- **Sizing:** `18dp` inside Ribbon/Header buttons (`36–48dp` interactive hit area), `16dp` inside compact menu/row headers, `12dp` inside Status Bar speed arrows.

---

# 5. APPLICATION SHELL ARCHITECTURE

`MiesDownloadManagerScreen` (`MiesApplicationShell.kt`) enforces an edge-to-edge (`enableEdgeToEdge()`) adaptive container honoring display cutouts, system status/navigation bars, and rounded screen corners via `rememberMiesDisplaySafePadding()`.

## 5.1 Adaptive Dual-Layout Structure

- **Compact & Medium Windows (`maxWidth < 840.dp`):**
  - Uses `ModalNavigationDrawer` for the `312dp` Application Menu.
  - Displays the Hamburger button at the leading edge of the Ribbon's upper row.
- **Expanded / Tablet Windows (`maxWidth >= 840.dp`):**
  - Docks the `312dp` Application Menu permanently as a side panel separated by a `1dp` border, omitting the redundant Hamburger button from the Ribbon header.

## 5.2 Two-Row Command Ribbon (`MiesRibbon`)

The Ribbon sits at the top of the main shell column (and may be hidden entirely via `Show Ribbon` in Appearance settings, in which case the Workspace header exposes a compact expand button):

### Upper Row (`48dp` height + `topInset` / `cutoutStart` / `cutoutEnd`)
1. **Hamburger Button** (leading edge, shown only on `< 840dp`).
2. **Horizontal Tab Strip:** `Download`, `Queue`, `View` — active expanded tab shows `FontWeight.Medium`, `textPrimary`, and a `30dp × 2dp` bottom accent bar.
3. **Trailing Controls:** **Pin** toggle (visible when expanded) + **Collapse/Expand** chevron.

### Lower Command Strip (`48dp` height, `colors.surface`, single non-wrapping horizontal row)
- **Presentation Modes:** User-configurable between **Icon-Only** (default), **Icon + Label**, and **Label-Only** (`showButtonLabels` / `showButtonIcons`).
- **Auto-Hide & Pin States (`RibbonState`):**
  - `PINNED`: Lower command strip remains permanently open.
  - `EXPANDED` (when `autoHideRibbon = true`): Temporarily revealed on tab tap or expand trigger; automatically collapses when executing a command, interacting with the Workspace, or pressing Back.
  - `COLLAPSED`: Lower strip hidden to maximize Workspace height; upper row stays accessible.
- **Implemented Tab Commands:**
  - **Download:** `Add` (accent-highlighted) · `Export` | `Location` · `Redownload` · `Recheck` (enabled for Torrent/Magnet selection) · `Trackers` (enabled for Torrent/Magnet selection) | `Remove` · `Delete + Files`.
  - **Queue:** `Start` · `Force Start` · `Pause` · `Stop` | `Start All` · `Stop All` | `Order` dropdown (`Order Added`, `Name`, `Size`, `Progress`).
  - **View:** `Filter` dropdown (`All`, `Active`, `Paused`, `Completed`, `Failed`) · `Sort` dropdown (`Date Added`, `Name`, `Size`, `Type`, `Progress`) · `Search` toggle | `List` / `Grid` layout switch | `Reset`.

### Contextual Ribbon State Highlighting
In the **Queue** tab, when items are selected, `Start`, `Force Start`, `Pause`, and `Stop` dynamically highlight **only** the state shared by all currently selected items (e.g., `Pause` highlights only if selected items are `PAUSED`; `Force Start` highlights only when active/seeding with `forceStarted = true`). Unselected or mixed-state buttons never display misleading default highlights.

## 5.3 Application Menu (`MiesApplicationMenu` — 312dp)

Uses a scrollable **single-accordion** column (at most one section expanded at a time) plus a pinned footer card:

1. **Settings:** Default Download Folder (`OpenDocumentTree` SAF picker), `Pause on metered network`, `Auto-start queued items`, `Language` (`English` / `فارسی`, controlled by `ENABLE_LANGUAGE_SWITCHER`), `Segments` stepper (`1–16`), `Parallel Slots` stepper (`1–8`).
2. **Appearance:** `Theme` (`System` / `Light` / `Dark`), `Accent Color` (8 swatches), and toggles for `Show Ribbon`, `Show Ribbon Icons`, `Auto-hide Ribbon`, `Show Status Bar`, `Show Button Labels`, and `Show Button Icons`.
3. **Scheduler:** Master enable switch + `Start Time` and `End Time` steppers (`HH:mm`).
4. **Speed Limiter:** Master enable switch + `Download` and `Upload` cap steppers with `KB/s` / `MB/s` unit selectors.
5. **Resource Usage:** Embedded Task-Manager live monitor (`0.5s` sample cadence, 60-point / 30-second rolling charts) displaying:
   - **RAM:** App PSS (`blue 50%`), System Used (`green 50%`), Available.
   - **CPU:** App Process CPU (`Process.getElapsedCpuTime`), System CPU (`/proc/stat`, `cpufreq`, `/proc/loadavg` fallback), core count, source label.
   - **GPU:** App Render (`Window.FrameMetrics` GPU/total render time), System GPU (Adreno/Mali/devfreq sysfs when readable). Zero fake interpolation; fixed 500ms tick progression prevents flat-line stretching across idle periods.
   - **Network:** App vs System `TrafficStats` throughput + active transport (`Wi-Fi`, `Cellular`, `Ethernet`, `VPN`, `Offline`) and adaptive peak scale.
   - **Storage / Disk:** App `/proc/self/io` & System `/proc/diskstats` throughput, App data footprint, Used/Free device storage (`StatFs`).
   - **Battery & Power:** Charge level, charging/discharging state, real-time Power (`W`) & Current (`mA`), temperature (`°C`), and voltage (`mV`).
6. **Footer Identity Card:** Displays `iGet` · `v1.0.0`, `Developer: Hoorband Studio`, `https://hoorband.com`, `info@hoorband.com`, and a destructive `Exit` action (`finishAffinity()`).

## 5.4 Workspace (`DownloadWorkspace` & `DownloadItemRow`)

Occupies all remaining vertical space (`Modifier.weight(1f)`):
- Supports **List** (`LazyColumn`) and responsive **Grid** (`LazyVerticalGrid`) modes.
- Header bar shows `Downloads` (or `<N> Selected` with `Select All` / `Clear`), optional inline Search bar, and compact `Expand Ribbon` trigger if the Ribbon is hidden.
- Each item displays: source/file-type icon (or multi-select checkbox), title, host + status pill (`Downloading`, `Paused`, `Stopped`, `Queued`, `Completed`, `Failed`, `Seeding`, `Force`), linear progress bar, speed / transferred / ETA / segments, and a bold `MoreVertical` (`⋮`) menu offering `Details`, `Start`/`Pause`/`Stop`, `Force Start`, `Start/Stop Seeding`, `Set Location`, `Redownload`, `Force Recheck`, `Edit Trackers`, `Move to Top`, `Move to Bottom`, `Select`/`Deselect`, `Remove`, and `Delete + Files`.
- Supports multi-input interactions: Tap, Long-Press context menu, Desktop Right-Click context menu, pointer hover states, and Back-button unwinding (`Dialog -> Drawer -> Search -> Selection -> Temporary Ribbon`).

## 5.5 Mandatory Two-Line Status Bar (`MiesStatusBar`)

Anchored at the bottom (`statusBarMinHeight = 50.dp` + `bottomInset` + side cutout safe padding), toggleable via `Show Status Bar` (enabled by default):
- **Leading Column (2 lines):**
  - Line 1: `<N> active · <M> total` (prefixed by `<K> sel ·` when items are selected).
  - Line 2 (BiDi-locked `LayoutDirection.Ltr`): `[dlSpeed] [↓]` · `4dp bold dot` · `[↑] [ulSpeed]`.
- **Trailing Column (2 lines, right-aligned):**
  - Line 1: `Sched: HH:mm–HH:mm` (or `No schedule`).
  - Line 2: `Limit: ↓X · ↑Y` (or `Limit: Unlimited`).

## 5.6 Modals & System Dialogs (`DownloadDialogsHost`)

All dialogs share `MiesDialog` (`9dp` corner radius, `1dp` border, `surfaceElevated` background, solid dim scrim without blur):
- **Add Downloads:** Mixed multi-line URL/magnet/torrent input, `Paste`, `.torrent` file picker (`OpenDocument`), and segment count selector.
- **Download Details:** Metadata summary (host, save path, source URL/magnet, status note), tracker list, and per-file BitTorrent priority checkboxes (`Select All`, `Select None`, `Invert`).
- **Set Location:** Folder path text field + `Browse Device Folder` (`OpenDocumentTree`).
- **Edit Trackers:** Multi-line announce URL editor for BitTorrent/Magnet tasks.
- **Delete + Files:** Explicit destructive confirmation removing both queue entries and local/exported files.
- **Export Queue List:** Formatted `.txt` queue preview with `Copy All` and `CreateDocument` (`iget-queue.txt`) file export.

---

# 6. LIFECYCLE, PERSISTENCE & PERFORMANCE ENGINEERING

- **Persistence (`Room` — `iget.db`):** Stores `DownloadTaskEntity`, `DownloadSegmentEntity`, `TorrentFileEntity`, and `AppSettingsEntity` so queue items, segment byte ranges, torrent file selections, theme, accent, language, scheduler, and speed limits survive process restarts.
- **Transfer Engines:**
  - **HTTP/HTTPS (`HttpDownloadRunner`):** `HEAD` + `Range: bytes=0-0` probing, positional `FileChannel` multi-segment writes, and **dynamic connection work-stealing** (when any segment finishes and closes its connection, the largest remaining active segment `>= 256 KB` is split in half and immediately assigned to a newly spawned HTTP Range connection).
  - **BitTorrent & Magnet (`TorrentEngine` via `jlibtorrent`):** DHT, LSD, UPnP/NAT-PMP, uTP, `.resume` persistence, live metadata capture, selective file priorities (`NORMAL` / `IGNORE`), `forceRecheck()`, tracker replacement, and seeding control.
- **Foreground Execution & Storage:** `DownloadForegroundService` (`foregroundServiceType="dataSync"`, channel `iget_transfers`) keeps active downloads/seeds alive with live speed notifications; completed files export without broad storage permissions via SAF `OpenDocumentTree` or `MediaStore.Downloads` (`API 29+`).
- **Telemetry Overhead Guard:** FrameMetrics attach only while the Activity is `STARTED`; `500ms` sampling runs on `Dispatchers.IO`; Compose chart recomposition is skipped whenever the `Resource Usage` section is collapsed or the drawer is closed.

---

# 7. IMPLEMENTATION CHECKLIST FOR FUTURE UPDATES

When adding features to **iGet** or sibling **Hoorband Studio** apps:
1. Reference `MiesTheme.colors`, `MiesTheme.typography`, `MiesTheme.strings`, and `MiesDimens`—never hardcode colors, radii, or user-facing strings.
2. Verify both **Granite (Light)** and **Deep Granite (Dark)** themes with **Muted Blue** and alternate accents.
3. Test both **English (LTR)** and **Persian (RTL with `Vazirmatn`)**, checking BiDi numeric segments and `ENABLE_LANGUAGE_SWITCHER = 0` builds.
4. Confirm compact (`< 840dp`) and tablet (`>= 840dp`) layouts, `Auto-hide` vs `Pinned` ribbon states, and safe-area insets.
5. Ensure zero placeholder UI: every new control must connect to real `ViewModel`, `Room`, and engine behavior.
