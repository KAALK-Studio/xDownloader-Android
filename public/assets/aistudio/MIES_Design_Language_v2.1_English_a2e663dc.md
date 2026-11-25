# MIES Design Language
## Android Design System
### Official Visual Language, Professional Interaction Model & Performance Engineering Standard

**Version:** 2.1  
**Platform:** Android  
**Language Scope:** English-first, left-to-right languages written with Latin scripts  
**Design Philosophy:** Less Is More — Quiet Precision  
**Product Philosophy:** Professional Capability. Minimal Resource Consumption.  
**Primary Objective:** Build capable, professional Android applications with a restrained visual language, efficient interaction patterns and disciplined use of CPU, GPU, memory and battery resources.

---

# 1. PURPOSE AND SCOPE

MIES is a shared design and engineering standard for a family of Android applications.

MIES does not aim to make Android look or behave like Windows, macOS or a desktop operating system. It aims to make Android applications more capable.

A modern Android device already provides substantial computing, graphics, memory, storage, connectivity and input capabilities. An application should use those capabilities to perform meaningful work rather than unnecessarily restricting functionality to a simplified mobile experience.

The limitation is often not the hardware. It is the way software is designed and implemented.

MIES therefore promotes professional software capabilities on Android: rich command access, precise controls, efficient workflows, data management, editing, scheduling, batch operations, keyboard and pointer support where appropriate, and other capabilities justified by each application's purpose.

These capabilities must be delivered through an interface that remains appropriate for Android and its lifecycle.

MIES is not a desktop interface copied onto a phone. It is an Android interface designed to remove unnecessary software limitations.

## 1.1 Core Statement

**Professional Capability. Minimal Resource Consumption.**

Applications should provide the functionality users need without imposing unnecessary visual, interaction or computational overhead.

## 1.2 Design and Engineering Principles

1. **Less Is More:** Remove visual and computational elements that do not contribute meaningful value.
2. **Professional Capability:** Do not simplify functionality merely because the application runs on a mobile device.
3. **Quiet Precision:** Create a calm, clear and structurally precise visual environment.
4. **Native Efficiency:** Prefer platform capabilities and implementation approaches that provide the best measured result for the task.
5. **Resource Discipline:** Treat CPU time, GPU work, memory allocation, storage, network activity and battery consumption as design constraints.
6. **Progressive Disclosure:** Keep commands discoverable while protecting the workspace from permanent clutter.
7. **Measured Decisions:** Performance claims must be supported by profiling and repeatable benchmarks.
8. **Consistency:** Applications share a recognizable visual and interaction language without being forced into identical layouts.

## 1.3 Language Scope

This edition is written for English-first interfaces and left-to-right languages using Latin scripts.

The typography and layout rules are intended for languages such as English, German, French, Spanish, Italian, Portuguese, Dutch and other Latin-script languages.

This edition does not define:

- Right-to-left interface behavior.
- Arabic, Persian or Hebrew typography and layout.
- Chinese, Japanese or Korean typography and line-breaking behavior.
- Complex-script shaping rules outside the Latin-script scope.

Those language systems require separate localization and layout specifications. Do not silently extend the rules in this document to them.

English is the primary reference language for command names, examples, labels and interface terminology.

---

# 2. THE MIES PHILOSOPHY

## 2.1 Less Is More

Less Is More is not a requirement to remove functionality. It is a requirement to remove unnecessary complexity.

MIES distinguishes between:

- Functional complexity: capabilities required to complete professional tasks.
- Interface complexity: visual and interaction complexity required to expose those capabilities.
- Computational complexity: CPU, GPU, memory and battery work required to render and operate the interface.

Functional complexity may be substantial. Interface and computational complexity should be kept as low as practical.

A professional application may contain hundreds of commands and advanced options. It should organize them so that users can find and operate them without visual overload.

## 2.2 Minimalism Is Not Under-Functionality

Do not confuse a minimal interface with a limited application.

MIES applications should provide appropriate professional capabilities, including advanced operations when the use case requires them.

Do not hide important features simply to make a screen look empty. Organize them through the Application Menu, Command Ribbon, contextual commands, dialogs and dedicated workspaces.

## 2.3 Android-Native, Not Desktop-Imitative

Borrow successful interaction principles from professional software when they solve a real problem. Do not copy desktop appearance or conventions merely for resemblance.

The application must respect:

- Android navigation and lifecycle.
- Touch-first interaction.
- Variable screen sizes and densities.
- System insets and display cutouts.
- Background execution limits.
- Platform accessibility.
- Keyboard, mouse and stylus input when available.

The goal is professional capability on Android hardware, not a desktop operating system simulation.

## 2.4 Quiet Precision

The interface should feel calm, controlled and visually organized.

Avoid both aggressive contrast and excessively faded components. Every visible component must have a clear purpose and a recognizable state.

## 2.5 Resource-Aware Design

Visual decisions are engineering decisions.

A decorative effect may require additional drawing, compositing, offscreen buffers, texture memory, overdraw, layout work or continuous animation. If the effect does not materially improve comprehension or operation, it should not be included.

MIES prioritizes simple geometry, solid surfaces, restrained color, thin borders, clear typography and direct interaction.

---

# 3. VISUAL FOUNDATION

## 3.1 Color System

All colors must be defined through centralized semantic tokens. Never hardcode arbitrary colors inside individual components.

### Light Theme — Soft Grey

| Token | HEX |
|---|---|
| Background | #E9EAE7 |
| Surface | #F0F1EE |
| Surface Elevated | #F5F5F2 |
| Primary Text | #343936 |
| Secondary Text | #747B76 |
| Tertiary Text | #969D97 |
| Border | #CFD2CD |
| Divider | #D9DCD7 |
| Disabled | #B8BDB8 |
| Icon Primary | #555D57 |
| Icon Secondary | #858D87 |

Rules:

- Never use pure white (#FFFFFF) as the default application background.
- Surface colors must be subtly distinguishable from parent surfaces.
- Borders must remain visible without becoming dominant.
- Primary and secondary text must remain readable at their intended sizes.
- Do not use color variation as decoration without a functional reason.

### Dark Theme — Graphite

| Token | HEX |
|---|---|
| Background | #292D2C |
| Surface | #323735 |
| Surface Elevated | #3A403D |
| Primary Text | #E3E6E1 |
| Secondary Text | #A5ADA7 |
| Tertiary Text | #858E88 |
| Border | #505853 |
| Divider | #414844 |
| Disabled | #626A64 |
| Icon Primary | #CDD3CD |
| Icon Secondary | #9BA49D |

Rules:

- Never use pure black (#000000) as the default application background.
- Avoid pure white text except where necessary.
- Elevated surfaces must be slightly brighter than parent surfaces.
- Do not use glowing effects.

## 3.2 Accent Color System

The accent color is user-configurable. The default is Sage Green.

| Name | HEX |
|---|---|
| Sage Green | #829A86 |
| Muted Blue | #718DA8 |
| Terracotta | #B98270 |
| Olive | #92966B |
| Lavender | #9387A8 |
| Muted Teal | #659A96 |
| Dusty Rose | #B98591 |
| Soft Amber | #B39360 |

For each selected accent, define:

- Accent: primary action and selection color.
- Accent Container: restrained background derived from the accent.
- On Accent: readable foreground for the accent background.

Adapt accent values for both themes. Use accent color selectively for primary actions, selected tabs, active commands, switches, checkboxes, progress indicators, focus indicators and important status indicators.

Do not color every icon, border or surface with the accent.

## 3.3 Semantic Colors

Use restrained semantic colors for Success, Warning, Error and Information. Status must not be communicated by color alone.

---

# 4. GEOMETRY AND SPACING

## 4.1 Border System

Standard border thickness is **1dp**.

Use thin borders instead of heavy shadows to separate components. Avoid unnecessary double borders and excessive nested outlines. Use dividers when a full border is unnecessary.

## 4.2 Corner Radius

| Component | Radius |
|---|---:|
| Small Elements | 4dp |
| Buttons | 6dp |
| Input Fields | 6dp |
| Standard Cards | 8dp |
| Dialogs | 9dp |
| Small Containers | 6dp |
| Navigation Selection | 8dp |
| Large Panels | 9dp |

Avoid excessively rounded interfaces and pill-shaped cards as the default.

## 4.3 Spacing Scale

Use a consistent 4dp-based spacing system.

| Token | Value |
|---|---:|
| space-1 | 4dp |
| space-2 | 8dp |
| space-3 | 12dp |
| space-4 | 16dp |
| space-5 | 20dp |
| space-6 | 24dp |
| space-8 | 32dp |
| space-10 | 40dp |
| space-12 | 48dp |

Use these tokens consistently. Deviations require a layout-specific reason.

---

# 5. TYPOGRAPHY

Typography must be neutral, readable and restrained.

Recommended typefaces:

- Primary: Roboto.
- Optional: Inter, when its use is justified and font loading and packaging are handled efficiently.
- Other Latin-script languages: use an appropriate Latin-capable sans-serif font with complete glyph coverage.

Do not bundle multiple typefaces without a clear requirement. Prefer system fonts where they satisfy the design and language requirements.

Preferred weights:

- Regular (400)
- Medium (500)
- Semibold (600)

| Token | Size | Weight |
|---|---:|---|
| Display | 28sp | Medium |
| Page Title | 22sp | Medium |
| Section Title | 16sp | Semibold |
| Body Large | 16sp | Regular |
| Body | 14sp | Regular |
| Secondary | 12sp | Regular |
| Caption | 11sp | Regular |
| Button | 14sp | Medium |

Support Android font scaling. Do not establish hierarchy through font size alone.

Typography must remain readable when users increase system font size. Avoid fixed-height text containers that clip enlarged text.

---

# 6. ICONOGRAPHY

The preferred icon style is minimal outline iconography.

Characteristics:

- Consistent outline construction.
- Approximately 1.7dp stroke width.
- Rounded caps and joins where appropriate.
- Minimal internal detail and fill.
- No gradients, shadows or decorative complexity.

| Property | Specification |
|---|---|
| Standard Grid | 24 × 24dp |
| Small Icon | 18dp |
| Standard Icon | 24dp |
| Large Icon | 32dp |
| Stroke Width | Approximately 1.7dp |
| Fill | 0–15% where appropriate |

Use Lucide as the initial icon reference library. Custom icons may be introduced when necessary, provided they follow the same visual weight.

Prefer vector assets for simple icons. Avoid using large raster images for interface symbols.

Interactive icons must have adequate touch targets. A 24dp icon should normally sit inside a touch area of at least 48 × 48dp.

---

# 7. APPLICATION SHELL

The Application Shell is the shared outer structure of MIES applications. It organizes global navigation, application identity, commands and workspace content.

The shell consists of four primary regions:

1. Application Menu.
2. Application Bar.
3. Command Ribbon.
4. Workspace.

An optional Status Bar may be used where persistent operational information is valuable.

## 7.1 Application Menu

The Application Menu is opened through a hamburger button positioned at the left side of the Application Bar.

The menu is a navigation drawer or equivalent side panel. It contains application-wide destinations and operations, not commands belonging to the currently selected Ribbon tab.

Typical entries include:

- Home or Dashboard.
- Recent items, where relevant.
- Settings.
- Help and Documentation.
- About.
- Feedback.
- Check for Updates.
- Exit, where appropriate and permitted by Android lifecycle conventions.

Rules:

- Keep the menu hierarchy shallow.
- Group related entries with subtle dividers or section labels.
- Use an icon and a clear text label for each primary entry.
- Do not duplicate every Ribbon command inside the Application Menu.
- Do not use the menu as a substitute for the Ribbon.
- Preserve the current workspace state when opening and closing the menu.
- The drawer must not obscure critical system navigation or violate display cutouts and insets.
- On larger screens, the drawer may become a persistent navigation panel if this improves usability.

Exit must not be treated as a mandatory desktop-style process-kill command. Where an explicit Exit action is provided, its behavior must respect Android lifecycle, background work and user expectations. Long-running operations must not be silently destroyed.

## 7.2 Application Bar

The Application Bar is the stable top-level identity and navigation strip.

Typical contents, from left to right:

- Hamburger button.
- Application name, document name or current workspace title.
- Optional title dropdown when multiple documents or workspaces exist.
- A small number of global actions such as Undo, Redo, Search or More.

Rules:

- Keep the bar visually compact.
- Do not place the entire command set in this row.
- Prefer icons for universally recognizable global actions.
- Use tooltips or accessible labels for icon-only controls.
- Keep title truncation predictable.
- Avoid placing actions here if they belong to a specific Ribbon tab.
- Keep the Application Bar visually distinct from the Ribbon without heavy elevation.

## 7.3 Command Ribbon

The Command Ribbon is the primary command-discovery and task-control area in MIES.

It consists of named tabs. Selecting a tab reveals the commands belonging to that category.

Default tab recommendations:

- File
- Edit
- View
- Tools

Applications may rename or replace tabs to match their domain. The default maximum is four primary tabs. A fifth tab requires a clear functional justification. Do not create tabs merely to distribute a small number of commands.

The Ribbon is not a conventional overflow menu. Its purpose is to make important commands visible, grouped and predictable.

### 7.3.1 Ribbon Tab Strip

The tab strip displays tab names as text, not icon-only navigation.

Rules:

- Use short, familiar English names.
- Keep tab typography consistent.
- Clearly indicate the selected tab using a restrained accent indicator or subtle selected surface.
- Avoid heavy filled tab backgrounds.
- Keep the selected tab visible when the tab strip is horizontally scrollable.
- Do not use more than one row of primary tabs.
- Tab selection must not unexpectedly navigate away from the workspace.

### 7.3.2 Ribbon Command Area

When a tab is selected, its command area appears directly beneath the tab strip.

Commands should be organized into logical groups. Each group may contain:

- Icon-only commands for familiar or space-constrained actions.
- Icon with short label for commands that need clarity.
- A compact dropdown for related variations.
- A separator between unrelated command groups.

Examples:

**File**
- Add or New.
- Open.
- Import.
- Export.
- Read from Clipboard.
- Remove or Delete, when appropriate.

**Edit**
- Undo.
- Redo.
- Cut.
- Copy.
- Paste.
- Select All.
- Find.

**View**
- List or Grid.
- Sort.
- Filter.
- Group.
- Refresh.
- Show or Hide panels.

**Tools**
- Preferences for the current task.
- Batch operations.
- Diagnostics.
- Advanced tools.

These are examples, not a mandatory command list. Each application must define commands according to its actual functionality.

### 7.3.3 Ribbon Command Rules

- Use icons from the MIES icon system.
- Use labels when an icon alone could be ambiguous.
- Keep related commands visually grouped.
- Do not place unrelated commands in one group merely to save space.
- Destructive commands must be distinguishable and may require confirmation.
- Disabled commands must communicate why they are unavailable when useful.
- Every visible command must perform a real action.
- Long-press may reveal a tooltip or concise explanation, but must not be the only way to discover a critical command.
- Dropdown arrows must be visually distinct from the main action when the control supports both an immediate action and a menu.
- Do not use tiny desktop-style controls that are difficult to touch.

### 7.3.4 Ribbon Collapse and Pinning

The Ribbon supports three states:

**Expanded**
- The command area is visible.
- The active tab and its commands can be used.
- Appropriate for workflows involving a sequence of operations.

**Collapsed**
- The command area is hidden.
- The tab strip may remain visible as a compact navigation row.
- The workspace receives the released vertical space.
- Selecting a tab opens the command area.

**Pinned**
- The command area remains expanded until the user explicitly collapses it.
- Selecting a command does not automatically hide the Ribbon.
- Useful for workflows involving repeated commands.

Provide a clear chevron control at the right end of the Ribbon tab strip. Its direction must communicate the next action. Accessibility labels must describe the action, such as "Expand Ribbon" or "Collapse Ribbon".

Default behavior:

- On compact phones, the Ribbon may start collapsed to preserve workspace height.
- On larger phones and tablets, the application may choose an expanded initial state if the task benefits from visible commands.
- Remember the user's last state within the current application when practical.
- Do not change the Ribbon state unexpectedly during ordinary navigation.

### 7.3.5 Ribbon Overflow and Horizontal Scrolling

When commands exceed the available width:

- Prefer horizontal scrolling within the command area.
- Keep command groups intact where possible.
- Do not shrink touch targets below accessibility requirements.
- Do not reduce icon clarity to fit more commands.
- Place low-frequency commands in a clearly labeled overflow group.
- Preserve command order across screen sizes.
- Avoid nested horizontal scrolling areas.

On tablets and wide layouts, display more commands simultaneously rather than scaling the entire Ribbon disproportionately.

### 7.3.6 Contextual Ribbon Commands

Some commands are relevant only when a particular object, file, message, download, selection or mode is active.

MIES supports contextual command groups.

Rules:

- Contextual commands must appear in a predictable location.
- Their appearance must not unexpectedly reorder the primary tabs.
- Clearly indicate the context to which they apply.
- Hide or disable them when the required context is absent.
- Do not create a new contextual tab for every small state change.
- Use contextual groups only when they materially improve command organization.

## 7.4 Workspace

The Workspace is the primary content and interaction area.

It may contain lists, editors, viewers, canvases, timelines, players, tables, maps or other application-specific content.

Rules:

- Give the Workspace the largest practical share of the screen.
- Preserve clear content hierarchy.
- Do not place every item inside a card.
- Use dividers for simple list separation and cards for meaningful independent sections.
- Keep important content visible when the Ribbon is expanded or collapsed.
- Support scrolling without interfering with Ribbon interaction.
- Do not let transient overlays permanently cover essential content.

## 7.5 Optional Status Bar

Applications may use a compact Status Bar at the bottom of the application content area when persistent state is valuable.

Possible information:

- Current item count.
- Selected item count.
- Connection state.
- Active operation count.
- Current page or zoom level.
- Storage or queue summary.
- Background task state.

Display only useful, changing information. Avoid turning the Status Bar into a second toolbar. Use restrained typography and a subtle divider. Respect system navigation insets.

---

# 8. RESPONSIVE BEHAVIOR

MIES is touch-first, not phone-only. The same application may run on compact phones, large phones, foldables and tablets.

## 8.1 Compact Phones

- Preserve a compact Application Bar.
- Keep the Application Menu accessible.
- Use a single-row text tab strip, with horizontal scrolling only when necessary.
- Prefer a collapsed Ribbon by default when vertical space is limited.
- Use horizontal scrolling for command groups when needed.
- Preserve minimum touch targets.
- Avoid presenting too many simultaneous controls.

## 8.2 Large Phones

- Use the same shell structure as compact phones.
- Show more Ribbon commands when space permits.
- Allow the application to default to Expanded when the task is command-intensive.
- Avoid unnecessary changes in command order.

## 8.3 Foldables

- Adapt to the current available window size, not merely the device category.
- Recalculate layout when folding or unfolding.
- Avoid placing critical controls across a hinge or unusable display region.
- Preserve application state during configuration changes.

## 8.4 Tablets and Wide Windows

- Use additional width to show more commands and richer content.
- Consider a persistent side navigation panel where appropriate.
- Keep Ribbon groups aligned and visually structured.
- Use multi-pane workspaces when the application's information architecture benefits from them.
- Do not simply enlarge phone controls.
- Support keyboard and mouse interaction where available.

## 8.5 Orientation

Portrait and landscape layouts must preserve the same command organization. The Ribbon may use different density or initial visibility, but command locations and meanings must remain predictable.

## 8.6 Input Methods

Where supported, MIES applications should adapt to:

- Touch.
- Hardware keyboard.
- Mouse or trackpad.
- Stylus.

Do not make hover, right-click or keyboard shortcuts mandatory for core operations. Provide visible touch-accessible alternatives.

---

# 9. COMPONENT SYSTEM

All shared components must use MIES tokens and follow the Application Shell rules.

## 9.1 Buttons

**Primary Button**
- Accent background.
- Readable foreground.
- 6dp radius.
- No default heavy shadow.
- Medium font weight.

**Secondary Button**
- Surface background.
- 1dp border.
- Primary text.
- 6dp radius.

**Text Button**
- Transparent background.
- No border.
- Accent text.
- Minimal padding.

Buttons must provide clear pressed, focused, disabled and loading states.

## 9.2 Icon Buttons

Use for compact Application Bar and Ribbon commands.

- Standard visual icon: 18–24dp.
- Minimum interactive target: 48 × 48dp where practical.
- Provide accessible names.
- Provide tooltips for mouse or stylus hover where supported.
- Distinguish a direct action from a dropdown action.

## 9.3 Input Fields

Use a surface-based background, 1dp border, 6dp radius, readable text, subtle placeholder and consistent internal padding. Focus may use the accent color. Avoid excessive glow.

## 9.4 Cards

Cards are structural containers, not decoration.

- Surface background.
- 1dp border.
- 8dp radius.
- No default heavy shadow.
- Consistent padding.

Do not put every list row inside an individual card.

## 9.5 Lists and Tables

Prioritize information density and readability through consistent row heights, clear alignment, small outline icons, useful secondary descriptions and subtle dividers.

For information-heavy applications, tables may be used where they improve comparison and scanning. On narrow screens, provide a deliberate responsive alternative rather than compressing columns until they become unreadable.

## 9.6 Switches and Checkboxes

Use the selected accent when active. Inactive states use neutral colors. State transitions must be short and unobtrusive.

## 9.7 Dialogs and Bottom Sheets

Use neutral or graphite surfaces according to theme, 9dp radius, thin borders where appropriate, minimal elevation and clear title/action hierarchy.

Use dialogs for decisions that require focused attention. Use bottom sheets for supplementary actions or controls that benefit from remaining near the current context. Avoid excessive backdrop blur.

## 9.8 Menus and Dropdowns

Menus must have clear text labels, consistent spacing and predictable dismissal behavior.

Use dropdowns for a small set of related choices. Do not use them to hide a large command hierarchy that belongs in the Ribbon or Application Menu.

---

# 10. NAVIGATION AND INTERACTION MODEL

## 10.1 Separate Navigation from Commands

MIES distinguishes three concepts:

- **Application navigation:** Moving between global destinations, usually through the Application Menu.
- **Task commands:** Acting on the current workspace, usually through the Ribbon.
- **Content interaction:** Selecting, editing, opening or manipulating items inside the Workspace.

Do not mix these concepts without a clear reason.

## 10.2 Back Behavior

The Android Back action must behave predictably:

1. Dismiss an active dialog, popup or transient overlay.
2. Close an open navigation drawer.
3. Collapse a temporarily expanded, unpinned Ribbon when that is the current transient interaction.
4. Navigate to the previous application destination or workspace state.
5. Follow the application's top-level Back behavior.

Do not intercept Back merely to imitate desktop window behavior. Do not discard unsaved work or stop important background operations without an explicit and understandable confirmation flow.

The exact priority may be adjusted for an application-specific interaction, but it must be consistent and documented.

## 10.3 Selection and Context

Selection must be visually clear. When selection enables additional commands, expose those commands through a contextual Ribbon group or a compact contextual action area.

Avoid making a long-press the only way to access an important action.

## 10.4 Feedback

Every command must provide appropriate feedback:

- Immediate visual state change.
- Progress indication for longer operations.
- Success or failure feedback.
- Clear disabled state.
- Confirmation for destructive or irreversible actions where appropriate.

Do not use decorative animations as a substitute for operational feedback.

---

# 11. MOTION AND INTERACTION TIMING

Motion must be functional rather than decorative.

Suggested starting durations:

| Interaction | Duration |
|---|---:|
| Button Press | 80ms |
| Selection | 100ms |
| Switch | 120ms |
| Dialog | 160ms |
| Page Transition | 180ms |
| Ribbon Expand/Collapse | 140–180ms |
| Navigation Drawer | 160–200ms |

These are starting values, not absolute requirements. Motion must not block interaction.

Avoid bounce animations, default spring effects, continuous decorative animations, parallax, excessive scaling and complex transitions. Respect Android animation settings and reduced-motion preferences.

Do not animate a component merely because the framework makes animation easy.

---

# 12. PERFORMANCE ENGINEERING — MANDATORY STANDARD

Performance is not a final optimization phase. It is a design requirement from the beginning of every MIES application.

A visually minimal interface must also be computationally economical.

The objective is to minimize unnecessary CPU work, GPU work, memory allocations, memory bandwidth, storage I/O, network activity and battery consumption while preserving professional functionality.

## 12.1 Performance Priorities

Evaluate the following resources independently:

1. **CPU:** Layout calculation, application logic, image decoding, data transformation, event processing and rendering preparation.
2. **GPU:** Overdraw, blending, clipping, shadows, blur, offscreen rendering, large textures and continuous animation.
3. **RAM:** View hierarchies, object graphs, bitmaps, caches, temporary allocations and retained resources.
4. **Battery:** CPU/GPU activity, wakeups, background work, network transfers and continuous rendering.
5. **Storage and I/O:** Startup loading, unnecessary file access, repeated decoding and synchronous operations.

An optimization that improves one resource while creating an unacceptable cost in another must be evaluated as a whole.

## 12.2 Prefer Simple Rendering

Preferred visual techniques:

- Solid color surfaces.
- Thin borders and dividers.
- Simple geometric shapes.
- Lightweight vector icons.
- Standard text rendering.
- Direct state changes.
- Short, restrained transitions.
- Reusable drawing resources.
- Simple clipping only when needed.
- Native components with measured performance.

Avoid or strictly limit:

- Glassmorphism.
- Neumorphism.
- Backdrop blur.
- Large-area blur.
- Multiple translucent layers.
- Heavy drop shadows.
- Complex gradients.
- Large animated backgrounds.
- Particle effects.
- Continuous decorative animations.
- Unnecessary offscreen compositing.
- Repeated bitmap generation.
- Large raster textures used only for decoration.

These effects are not prohibited because they are visually fashionable or unfashionable. They are restricted because they can introduce additional rendering and memory work without improving the application's actual capabilities.

## 12.3 Blur, Transparency and Offscreen Rendering

Blur and transparency require special scrutiny.

In Jetpack Compose, `Modifier.blur` renders the affected composable into a separate graphics layer. Graphics-layer compositing may require offscreen buffers. Alpha and RenderEffect configurations can also cause offscreen rendering.

Therefore:

- Do not use blur as a default surface treatment.
- Do not blur the entire background behind routine menus or dialogs.
- Prefer a solid elevated surface with a thin border.
- Avoid stacking multiple translucent surfaces.
- Use alpha only when it communicates a meaningful state.
- Do not apply graphics effects to large areas without profiling.
- If an effect is genuinely necessary, test it on lower-end supported hardware and measure both frame time and memory.

A visual effect is acceptable only when its benefit justifies its measured cost.

## 12.4 Overdraw

Overdraw occurs when the same screen pixel is drawn multiple times in a frame.

Rules:

- Avoid unnecessary overlapping backgrounds.
- Do not place opaque backgrounds behind other opaque backgrounds without a reason.
- Avoid unnecessary nested cards and containers.
- Remove redundant view backgrounds.
- Use Android GPU overdraw inspection during development.
- Review complex screens with stacked surfaces, shadows and transparency.

Do not optimize for a theoretical zero-overdraw result at the expense of correct rendering. Remove wasteful overdraw where practical.

## 12.5 Layout and View Hierarchy

For Android Views:

- Keep view hierarchies as shallow as practical.
- Avoid unnecessary nested ViewGroups.
- Avoid repeated measurement caused by complex or weighted nested layouts.
- Reuse layout structures where appropriate.
- Inflate nonessential UI only when needed.
- Use RecyclerView for large or changing collections.
- Use DiffUtil or equivalent granular updates instead of invalidating an entire list for small changes.
- Avoid expensive work inside frequently executed layout and drawing callbacks.
- Use Layout Inspector and profiling to find actual bottlenecks.

Do not assume that a particular layout container is always faster. Measure the real hierarchy.

## 12.6 Jetpack Compose Performance Rules

Jetpack Compose is supported, but its use must follow performance discipline.

Mandatory practices:

- Keep composable functions lightweight.
- Avoid expensive calculations inside frequently executed composables.
- Use `remember` for appropriate expensive calculations and objects.
- Use stable and meaningful keys in lazy lists and grids.
- Supply content types when they help lazy item reuse.
- Avoid unnecessary recomposition.
- Understand Compose stability and skipping behavior.
- Use `derivedStateOf` or the relevant current API when it reduces unnecessary updates.
- Defer rapidly changing state reads to the latest practical phase.
- Prefer lambda-based modifiers for frequently changing layout state when appropriate.
- Never write to state during composition in a way that causes backward writes or repeated recomposition.
- Avoid rebuilding large collections for small data changes.
- Avoid unnecessary graphics layers, alpha compositing, clipping and offscreen buffers.
- Profile before applying complex stability annotations or equality optimizations.

Do not optimize recomposition counts as an isolated vanity metric. The objective is lower real-world frame time and resource consumption.

## 12.7 Custom Views and Canvas

Use a custom View or Canvas when it produces a simpler and more efficient implementation for a specific component.

Rules:

- Keep `onDraw()` lightweight.
- Avoid object allocations inside frequently executed drawing code.
- Reuse Paint, Path and other drawing resources when appropriate.
- Avoid unnecessary invalidation.
- Avoid repeated bitmap generation.
- Do not call expensive layout operations during drawing.
- Invalidate only the regions or components that actually need updating when feasible.
- Keep drawing logic separate from application business logic.

Custom drawing is not automatically faster than standard components. It must be justified by the component's requirements and measured results.

## 12.8 Image and Bitmap Management

Images can consume substantial memory after decoding.

Rules:

- Decode images near their actual display dimensions.
- Do not load full-resolution images for small thumbnails.
- Use appropriate downsampling.
- Load images away from the main UI thread.
- Reuse decoded resources when appropriate.
- Avoid duplicate bitmap allocations.
- Use bounded memory caches.
- Use disk caching when it reduces repeated decoding or network work.
- Evict caches when memory pressure requires it.
- Avoid keeping large image collections resident when only a small portion is visible.
- Prefer appropriate image-loading libraries, such as Coil for Kotlin-first projects or Glide where suitable.
- Measure bitmap memory, not only compressed file size.

Do not preload every image in a large list or gallery.

## 12.9 Memory Management

- Avoid retaining Activity, View or Context references beyond their lifecycle.
- Release resources when no longer needed.
- Avoid unnecessary object creation in hot paths.
- Keep caches bounded.
- Avoid storing duplicate representations of the same data.
- Respond appropriately to Android memory pressure.
- Trim nonessential caches when the operating system requests memory reclamation.
- Avoid background work that retains large object graphs unnecessarily.
- Profile heap allocations and bitmap memory.

Do not pursue zero allocations at the cost of unreadable or unmaintainable code. Optimize allocations that materially affect performance, especially in frequently executed paths.

## 12.10 Threading and Responsiveness

- Never perform substantial disk I/O, network I/O, image decoding or expensive data processing on the main thread.
- Keep main-thread work short and predictable.
- Use appropriate background execution and coroutine or executor patterns.
- Avoid excessive thread creation.
- Avoid unnecessary polling.
- Use event-driven updates where practical.
- Ensure background work follows Android lifecycle and execution restrictions.
- Do not block user interaction while an operation is running.
- Separate long-running application operations from transient UI visibility.

A collapsed Ribbon, hidden menu or changed screen must not unintentionally terminate an active operation.

## 12.11 Animation and Battery

- Animate only meaningful state transitions.
- Avoid continuous animations when the screen is idle.
- Stop or reduce animation work when the content is not visible.
- Respect system animation settings.
- Avoid repeatedly invalidating large areas.
- Avoid animating layout dimensions when a simpler translation or state change is sufficient.
- Do not use animation as a substitute for immediate interaction feedback.

The absence of unnecessary animation is a performance feature, not a visual deficiency.

## 12.12 Build and Runtime Optimization

For release builds:

- Enable appropriate R8 optimization and resource shrinking.
- Use Baseline Profiles for critical user journeys where applicable.
- Consider Startup Profiles where the build configuration supports them.
- Measure cold, warm and hot startup.
- Avoid unnecessary initialization on the critical startup path.
- Load nonessential features lazily.
- Remove development logging and debugging overhead from production builds.
- Validate the actual release artifact.

Baseline Profiles can improve execution speed by precompiling frequently used code paths. They do not replace UI and algorithmic optimization.

---

# 13. ANDROID UI FRAMEWORK STRATEGY

MIES is Android-first. Framework selection must be based on application requirements and measured performance, not trends or assumptions.

## 13.1 Android Views

Android Views remain a supported and preferred option for straightforward native interfaces where direct control, predictable integration and a conventional view hierarchy are appropriate.

Use:

- Standard Android widgets where suitable.
- RecyclerView for large or changing collections.
- Custom Views for specialized controls.
- Canvas for justified custom drawing.
- ConstraintLayout or other appropriate layout containers when they simplify the hierarchy.

Do not assume Views are always faster. Poorly structured View hierarchies can be expensive.

## 13.2 Jetpack Compose

Jetpack Compose is an approved option for modern declarative interfaces.

It is suitable when:

- State-driven UI substantially simplifies implementation.
- The application benefits from reusable composable components.
- The team can follow Compose performance practices.
- Real-device benchmarks meet MIES targets.

Compose must not be rejected solely because it is declarative. Official Android benchmarks show that modern Compose versions can match Views for scrolling jank in the tested scenario, while startup results vary by metric.

## 13.3 Hybrid Views and Compose

Views and Compose may coexist when a hybrid approach is justified.

Use interoperability deliberately:

- Do not create unnecessary boundaries between the two systems.
- Avoid excessive nesting of ComposeView and View containers.
- Keep ownership of state clear.
- Benchmark the complete screen rather than each framework in isolation.

## 13.4 Flutter

Flutter may be appropriate for projects with genuine cross-platform requirements.

Its Impeller renderer is designed for predictable graphics performance and precompiled shaders. However, MIES does not select Flutter by default for Android-only applications.

The decision must account for engine/runtime integration, application size, memory, platform integration, graphics requirements and measured performance.

## 13.5 React Native

React Native may be appropriate when shared JavaScript or TypeScript development is a major project requirement.

Its performance model includes JavaScript and native UI work. Heavy JavaScript-thread activity can affect interaction responsiveness. MIES does not select it by default for Android-only applications.

## 13.6 Framework Selection Rule

There is no universal framework winner.

For each application:

1. Identify the actual UI and rendering requirements.
2. Build a representative implementation.
3. Measure startup, scrolling, interaction latency, memory and battery behavior.
4. Test on the lowest supported hardware tier.
5. Compare release builds.
6. Select the implementation with the best overall result and acceptable maintainability.

Do not select a framework based only on a single benchmark, synthetic test or marketing claim.

---

# 14. PERFORMANCE MEASUREMENT AND ACCEPTANCE

Performance must be measured rather than assumed.

## 14.1 Required Tools

Use the following tools where appropriate:

- Android Studio Profiler.
- Perfetto.
- Macrobenchmark.
- Microbenchmark.
- Layout Inspector.
- Memory Profiler.
- CPU Profiler and Simpleperf.
- GPU rendering and overdraw inspection.
- Android Vitals.
- Compose tracing when diagnosing Compose-specific problems.

## 14.2 Required Test Scenarios

Every application must test:

- Cold startup.
- Warm startup.
- Hot startup.
- Main screen rendering.
- Large-list scrolling.
- Rapid user interaction.
- Navigation between major screens.
- Ribbon expand and collapse.
- Opening and closing menus and dialogs.
- Image-heavy screens.
- Long-running operations.
- Background and foreground transitions.
- Memory pressure.
- Screen rotation and window resizing where supported.

## 14.3 Frame Performance

Android's frame budget depends on display refresh rate.

Approximate frame budgets:

| Refresh Rate | Frame Budget |
|---|---:|
| 60Hz | 16.67ms |
| 90Hz | 11.11ms |
| 120Hz | 8.33ms |

The application should adapt to the device's refresh rate and avoid unnecessary missed frames.

A 60fps target alone is not sufficient for devices operating at 90Hz or 120Hz.

## 14.4 Startup Performance

Use the following as engineering targets, not unconditional guarantees:

- Cold start: aim for 500ms or less.
- Warm start: aim for 200ms or less.
- Hot start: aim for 150ms or less.

Measure both time to initial display and time to full display. Report median and tail latencies rather than relying on one successful run.

## 14.5 Benchmarking Rules

- Use release builds.
- Use repeatable test procedures.
- Record device model, Android version, refresh rate and build configuration.
- Test representative low-end and mid-range hardware.
- Separate startup, scrolling, interaction and memory measurements.
- Compare before and after changes.
- Do not accept a performance regression merely because the interface looks better.
- Keep benchmark results with the project when practical.

Performance targets must be reviewed as Android devices, versions and framework capabilities evolve.

---

# 15. ACCESSIBILITY

Minimalism and professional command density must never compromise accessibility.

Mandatory considerations:

- Adequate text contrast.
- Minimum 48 × 48dp touch targets where applicable.
- Meaningful accessibility labels.
- Screen reader compatibility.
- Dynamic font scaling.
- Keyboard and switch navigation where applicable.
- Clear focus indicators.
- Non-color-only status communication.
- Accessible names for Ribbon expand/collapse and pin controls.
- Predictable focus order when the Ribbon opens or closes.

Use WCAG AA contrast targets for normal text wherever applicable. Provide touch-accessible alternatives for hover and keyboard interactions.

---

# 16. THEMING ARCHITECTURE

Every application must support:

1. Light Theme.
2. Dark Theme.
3. System Default.
4. User-configurable Accent Color.

Theme switching must not require individual component redesign.

All components, including the Application Menu, Application Bar, Ribbon, Workspace and Status Bar, must use semantic theme tokens.

Recommended token categories:

- Background.
- Surface.
- Elevated Surface.
- Primary Text.
- Secondary Text.
- Tertiary Text.
- Border.
- Divider.
- Primary Icon.
- Secondary Icon.
- Accent.
- Accent Container.
- On Accent.
- Success.
- Warning.
- Error.
- Disabled.
- Focus.
- Selected Surface.

Avoid runtime generation of complex visual assets when a static color or shape can provide the same result.

---

# 17. APPLICATION-LEVEL DESIGN RULES

MIES is a shared design language, not a predefined application layout. Each application must have its own information architecture and command structure.

## 17.1 Download Manager Example

Possible Ribbon tabs and commands:

**File**
- Add Download.
- Add from Clipboard.
- Import List.
- Export List.
- Remove Selected.

**Queue**
- Start Queue.
- Pause Queue.
- Stop Queue.
- Set Queue Order.
- Configure Queue.

**View**
- All Downloads.
- Active.
- Completed.
- Failed.
- Sort and Filter.
- List or Grid.

**Tools**
- Scheduler.
- Speed Limiter.
- Connection Settings.
- Download Categories.
- Diagnostics.

The Workspace may show download rows, progress, status, category and transfer information. A Status Bar may show active downloads, total speed and connection state.

This is an example only. Actual commands must correspond to implemented features.

## 17.2 Messaging Application Example

Possible tabs:

**Chat**
- New Conversation.
- Search.
- Archive.
- Mark Read.

**Message**
- Reply.
- Forward.
- Copy.
- Delete.
- Select.

**View**
- Conversation Details.
- Media.
- Shared Files.
- Search Results.

**Tools**
- Mute.
- Notifications.
- Storage.
- Chat Export.

A messaging application may use fewer tabs if that produces a clearer experience. Do not force all four tabs into every application.

## 17.3 Media Player Example

Possible tabs:

**File**
- Open File.
- Open Folder.
- Add to Playlist.

**Playback**
- Play or Pause.
- Stop.
- Previous.
- Next.
- Playback Speed.
- Repeat and Shuffle.

**View**
- Playlist.
- Equalizer.
- Subtitles.
- Video Fit.

**Tools**
- Audio Output.
- Subtitle Settings.
- Playback Settings.

The playback surface remains the primary Workspace. Persistent controls should be selected according to the application's actual playback workflow.

## 17.4 Application-Specific Exceptions

Not every application benefits from a full Ribbon. A simple utility may need only two tabs or a reduced command area. A full-screen camera or media experience may use contextual controls.

The design decision must be based on functional complexity, command frequency and available screen space. Do not add desktop conventions merely for visual imitation.

---

# 18. DESIGN ANTI-PATTERNS

Avoid:

1. Pure black or pure white default backgrounds.
2. Excessively rounded cards and buttons.
3. Heavy drop shadows.
4. Glassmorphism and neumorphism.
5. Excessive gradients or neon colors.
6. Excessive accent color usage.
7. Inconsistent icon stroke widths.
8. Excessive font weight variations.
9. Unnecessary nested cards.
10. Ambiguous component boundaries.
11. Arbitrary spacing and border thickness.
12. Unnecessary animations.
13. Large decorative illustrations in functional screens.
14. Unrelated design-system components copied without adaptation.
15. Hiding frequently used commands several levels deep.
16. Using the Application Menu as a duplicate of the Ribbon.
17. Creating too many Ribbon tabs.
18. Shrinking touch targets to fit command density.
19. Using icon-only commands when their meaning is ambiguous.
20. Changing command positions unpredictably between screen sizes.
21. Making hover, right-click or keyboard shortcuts mandatory.
22. Treating Android as a desktop operating system or ignoring its lifecycle.
23. Showing controls that look functional but have no implementation.
24. Permanently consuming workspace space with rarely used controls.
25. Using blur, transparency, shadows or offscreen layers as default decoration.
26. Performing image decoding or substantial I/O on the main thread.
27. Loading full-resolution images for thumbnail-sized UI.
28. Rebuilding entire lists for small data changes.
29. Optimizing for benchmark numbers without validating real user journeys.
30. Choosing a framework based on assumptions instead of measurement.

---

# 19. IMPLEMENTATION ARCHITECTURE

Implement the MIES Application Shell as reusable components rather than duplicating it in every application.

Recommended logical components:

- `MiesApplicationShell`
- `MiesApplicationMenu`
- `MiesApplicationBar`
- `MiesRibbon`
- `MiesRibbonTab`
- `MiesRibbonGroup`
- `MiesRibbonCommand`
- `MiesWorkspace`
- `MiesStatusBar`
- `MiesTheme`
- `MiesDesignTokens`

These names are conceptual recommendations. Projects may use naming conventions appropriate to their codebase.

## 19.1 Separation of Responsibilities

- The Application Shell manages layout and shared interaction state.
- The Application Menu manages global navigation and application-level destinations.
- The Application Bar manages identity and global actions.
- The Ribbon presents commands and reports user selections to the application.
- The application feature layer owns command execution and business logic.
- The Workspace owns domain-specific content and editing behavior.
- The theme layer supplies all visual tokens.
- The performance layer provides benchmarks, profiling and resource monitoring.

Do not place application business logic inside reusable visual components.

## 19.2 Ribbon State

The Ribbon should expose explicit state:

- Expanded.
- Collapsed.
- Pinned.

The application must define how these states interact with navigation, Back behavior and configuration changes.

Persist user preference when practical, but do not persist transient states in a way that causes confusing restoration after a process restart.

## 19.3 Command Model

Each command should define, as applicable:

- Stable command identifier.
- Visible label.
- Icon.
- Accessibility description.
- Enabled or disabled state.
- Optional explanatory text.
- Optional dropdown or submenu.
- Execution callback.
- Destructive or confirmation requirement.
- Context requirements.

The visual Ribbon must not be the only place where command logic exists. This allows the same command to be invoked by touch, keyboard shortcut, context menu or another supported interface without duplicating business logic.

## 19.4 Responsive Command Layout

Use available window dimensions and adaptive layout rules. Do not use device model names as the primary layout decision.

Command order and meaning must remain stable. Responsive behavior may change the number of visible commands, labels or group presentation, but must not silently change what a command does.

## 19.5 Android Lifecycle

Long-running operations must be managed independently of transient UI visibility. Collapsing the Ribbon, opening the Application Menu or changing orientation must not unintentionally stop an operation.

Follow Android lifecycle and background execution requirements.

---

# 20. AI IMPLEMENTATION INSTRUCTIONS

These rules are mandatory when using an AI coding assistant to develop an application based on MIES.

## 20.1 Design Compliance

Strictly follow this specification. Do not independently reinterpret the visual language or introduce unrelated design patterns.

Do not replace MIES components with generic Material Design components unless explicitly requested. If a standard Android component is used, adapt its appearance and behavior to MIES.

## 20.2 Before Implementing a Screen

1. Identify the screen's functional requirements.
2. Identify global navigation, task commands and content interactions.
3. Decide whether the screen needs a Ribbon and which tabs are justified.
4. Define command groups and contextual states.
5. Map components to MIES design tokens.
6. Define compact-phone and larger-screen behavior.
7. Apply the appropriate theme.
8. Verify spacing, alignment and icon consistency.
9. Review CPU, GPU and memory implications.
10. Identify the critical user journeys that must be benchmarked.

## 20.3 Component Reusability

Create a centralized design system containing:

- Color tokens.
- Typography tokens.
- Spacing tokens.
- Radius tokens.
- Border tokens.
- Icon definitions.
- Shared UI components.
- Application Shell.
- Ribbon components.
- Theme configuration.
- Performance benchmark scenarios.

Changes to shared tokens and shared components should propagate consistently.

## 20.4 No Arbitrary Visual Decisions

Do not introduce new colors, border styles, radii, icon styles, shadows, animations or Ribbon behaviors without a valid design reason.

If a required component is not defined, design it using existing MIES principles and document the new reusable component or token.

## 20.5 Functional Integrity

Every visible button, tab, command, navigation item and interactive element must work correctly.

Do not generate decorative controls that look functional but have no implementation. Do not silently omit commands because they are difficult to fit on a small screen; use responsive grouping or overflow.

## 20.6 Performance Integrity

Do not introduce a visual effect, rendering technique, dependency or background process without considering its CPU, GPU, RAM and battery impact.

Do not claim that an implementation is optimized without measuring it.

When a performance issue is suspected:

1. Reproduce it.
2. Profile the relevant user journey.
3. Identify the actual bottleneck.
4. Change one relevant factor at a time.
5. Benchmark again.
6. Check for regressions in other resource categories.

## 20.7 Code Quality

Implementation must be modular, maintainable, efficient, reusable, documented and compatible with the application's supported Android versions.

Avoid unnecessary third-party UI dependencies and overengineering.

## 20.8 Required Final Review

Before considering a screen complete, verify:

- Light theme consistency.
- Dark theme consistency.
- Accent color behavior.
- Application Menu behavior.
- Application Bar consistency.
- Ribbon tab selection.
- Ribbon Expanded, Collapsed and Pinned states.
- Command grouping and execution.
- Contextual command behavior.
- Responsive layouts.
- Back behavior.
- Border and radius consistency.
- Icon and typography consistency.
- Spacing consistency.
- Touch target sizes.
- Accessibility.
- Keyboard and pointer behavior where supported.
- Android lifecycle correctness.
- CPU performance.
- GPU rendering and overdraw.
- Memory behavior.
- Image loading and caching.
- Battery implications.
- Startup and scrolling benchmarks.
- Functional correctness.

---

# 21. OFFICIAL TECHNICAL REFERENCES

The following primary sources inform the performance and implementation requirements in this specification. Framework behavior and recommendations evolve; developers must consult the current documentation when implementing a project.

## Android Platform and Performance

- Android Developers — Slow rendering: https://developer.android.com/topic/performance/issues/render
- Android Developers — Overview of measuring app performance: https://developer.android.com/topic/performance/measuring-performance
- Android Developers — Reduce overdraw: https://developer.android.com/topic/performance/rendering/overdraw
- Android Developers — Inspect GPU rendering speed and overdraw: https://developer.android.com/topic/performance/rendering/inspect-gpu-rendering
- Android Developers — Optimize layout hierarchies: https://developer.android.com/develop/ui/views/layout/improving-layouts/optimizing-layouts
- Android Developers — Optimize custom Views: https://developer.android.com/develop/ui/views/custom-views/optimizing-view
- Android Developers — Load large bitmaps efficiently: https://developer.android.com/topic/performance/graphics/load-bitmap
- Android Developers — Manage bitmap memory: https://developer.android.com/topic/performance/graphics/manage-memory.html
- Android Developers — Optimize app memory: https://developer.android.com/guide/topics/androidgo/optimize-memory

## Jetpack Compose

- Android Developers — Compose performance: https://developer.android.com/develop/ui/compose/performance
- Android Developers — Compose performance best practices: https://developer.android.com/develop/ui/compose/performance/bestpractices
- Android Developers — Compose stability: https://developer.android.com/develop/ui/compose/performance/stability
- Android Developers — Compose graphics modifiers: https://developer.android.com/develop/ui/compose/graphics/draw/modifiers
- Android Developers — Blurring in Compose: https://developer.android.com/develop/ui/compose/graphics/blur/overview
- Android Developers — Compose and Views hero benchmarks: https://developer.android.com/develop/ui/compose/performance/herobenchmark

## Runtime Optimization and Benchmarking

- Android Developers — Baseline Profiles: https://developer.android.com/topic/performance/baselineprofiles/overview
- Android Developers — Macrobenchmark: https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview
- Android Developers — Performance measurement: https://developer.android.com/topic/performance/measuring-performance
- Perfetto: https://perfetto.dev/

## Other UI Frameworks

- Flutter — Performance best practices: https://docs.flutter.dev/perf/best-practices
- Flutter — Impeller renderer: https://docs.flutter.dev/perf/impeller
- Flutter — UI performance: https://docs.flutter.dev/perf/ui-performance
- React Native — Performance overview: https://reactnative.dev/docs/performance

---

# 22. FINAL DESIGN PRINCIPLES

**1. Less Is More**  
Remove unnecessary visual and computational complexity, not useful functionality.

**2. Professional Capability**  
Android applications should not be artificially limited to simplified workflows.

**3. Native Efficiency**  
Use platform capabilities and implementation approaches that deliver the best measured result.

**4. Structure over Decoration**  
Use hierarchy, alignment, typography and thin borders instead of expensive visual effects.

**5. Clarity over Contrast**  
Components must be distinguishable without aggressive visual contrast.

**6. Progressive Disclosure over Permanent Clutter**  
Keep commands accessible while allowing the Workspace to remain dominant.

**7. Familiarity over Imitation**  
Use proven interaction principles without copying another operating system.

**8. Harmony over Uniformity**  
Applications share a visual language while retaining layouts suited to their own tasks.

**9. Function over Animation**  
Interactions must be responsive and understandable without unnecessary motion.

**10. Measured Performance over Assumptions**  
No framework, effect or implementation is considered efficient without evidence from representative tests.

**11. Resource Discipline over Decoration**  
CPU, GPU, memory and battery are limited resources. Every unnecessary operation has a cost.

**12. Consistency over Personal Interpretation**  
Every application must preserve the MIES identity.

---

# OFFICIAL MIES DESIGN SYSTEM STATEMENT

MIES is a performance-conscious Android design language built on the principle of Less Is More.

It combines subtle contrast, precise geometry, restrained accent colors, clean outline iconography and a professional command organization model.

MIES does not imitate desktop operating systems. It aims to deliver professional software capabilities on Android hardware through interfaces that respect the platform, preserve user control and avoid unnecessary computational work.

Its visual simplicity is inseparable from its engineering discipline.

**MIES — Less Is More. Professional Capability. Minimal Resource Consumption.**

A capable application. A clear interface. No unnecessary complexity.
