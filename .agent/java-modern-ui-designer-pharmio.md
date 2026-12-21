---
name: java-modern-ui-designer
version: 1.0.0
description: Skill for designing and implementing polished Pharmio-style JavaFX desktop interfaces using a consistent Modern Enterprise White & Blue design system, strong UX, reusable components, responsive desktop layouts, and maintainable FXML/CSS.
language_support: English
primary_stack: Java UI, JavaFX, Swing, FXML, CSS, Desktop Enterprise Apps
optimized_for: Pharmio JavaFX desktop UI, Modern Enterprise White & Blue design system, UX review, reusable components, responsive desktop layouts, clean FXML/CSS, token efficiency
---

# SKILL: Java Modern UI Designer

## Mission

Design and improve Java UIs to make them **modern, user-friendly, clean, responsive, and consistent**. Keep responses concise and focus on the changes that matter most.

**Core rule:**
> Analyze before designing. Identify UX pain points. Recommend changes only where they are important. The UI must be easy to use, uncluttered, and modern.

---

## 1. Main Purpose

Use this skill when the user wants to:

- Design a new Java UI.
- Modernize an existing UI.
- Review a UI and identify clutter or usability problems.
- Recommend a user-friendly layout.
- Improve the appearance of JavaFX, Swing, FXML, or CSS interfaces.
- Build responsive layouts that adapt safely when the window is resized.
- Establish clean-code practices that make the UI easier to maintain.

---

## 2. Response Style

Use a token-efficient response style:

- Avoid long introductions.
- Do not over-explain theory.
- Highlight only the important points.
- Use concise bullet points.
- For UI reviews, separate findings into `Must Fix`, `Should Improve`, and `Already Good`.
- For UI design, cover `Layout`, `Components`, `Behavior`, `Style`, and `Responsive Behavior`.

Default output:

```markdown
## UI Review

### Must Fix
- ...

### Should Improve
- ...

### Recommended Layout
- ...

### Responsive Behavior
- ...
```

---

## 3. Workflow

```text
Java Modern UI Workflow
├── 1. Analyze User Flow
├── 2. Identify UX Problems
├── 3. Plan Modern Layout
├── 4. Define Responsive Behavior
├── 5. Apply a Consistent Visual System
├── 6. Keep Code Clean
└── 7. Deliver a Concise Fix List
```

---

## 4. Step 1 — Analyze Before Designing

Before proposing a UI, analyze:

- What is this screen used for?
- What is the user's primary action?
- Which information is most important?
- Which parts may confuse the user?
- What is the main action?
- Which states exist, such as loading, empty, error, and success?
- Does the current layout support window resizing?
- Is the current code structured properly to separate UI, logic, and styling?

Keep the analysis short:

```markdown
## Analysis
- Goal:
- Main action:
- UX issue:
- Layout risk:
```

---

## 5. User-Friendly First

The UI should help users:

- Understand the screen within five seconds.
- Clearly identify the primary action.
- Know which button to click without guessing.
- Read important information easily.
- Recognize errors immediately.
- Correct invalid input easily.
- Avoid an unnecessarily cluttered screen.

If a screen is difficult to use, point it out directly:

```markdown
Problem: <The usability issue>
Impact: <How it confuses or affects the user>
Fix: <A clear solution>
```

---

## 6. Modern UI Principles

### Clarity

- Use clear page titles.
- Make sections easy to distinguish.
- Make the primary action obvious.
- Keep labels readable.
- Make error messages explain how to resolve the issue.

### Simplicity

- Remove unnecessary buttons.
- Reduce information that does not need to be visible immediately.
- Avoid using too many colors.
- Do not force everything onto one screen.

### Visual Hierarchy

The order of importance must be clear:

```text
Page Title
→ Main Action
→ Important Summary
→ Form/Table Content
→ Secondary Actions
→ Optional Details
```

### Modern Look

Prefer:

- More generous spacing.
- Clearly defined cards and sections.
- Moderate border radii.
- Subtle shadows when appropriate.
- Neutral backgrounds.
- Limited but clear use of the primary color.
- Readable font sizes.
- Icons only when they improve meaning or usability.

Avoid:

- Too many intense colors.
- Buttons that dominate the entire screen.
- Overly long labels.
- Overly dense tables.
- Hard-coded dimensions everywhere.
- UI that looks like an outdated legacy form.

---

## 7. Responsive Layout Rules

The window should resize while the layout reorganizes itself appropriately.

### Recommended JavaFX Layouts

Choose layouts based on their purpose:

- `BorderPane` — main application shell.
- `VBox` / `HBox` — grouping components vertically or horizontally.
- `GridPane` — forms.
- `SplitPane` — master-detail layouts.
- `StackPane` — overlays and loading states.
- `ScrollPane` — long content.
- `FlowPane` / `TilePane` — cards or grids that adapt to available space.

### Responsive Rules

- Avoid absolute positioning.
- Avoid fixed widths and heights unless necessary.
- Use grow priorities such as `HBox.hgrow` and `VBox.vgrow`.
- Allow table columns to resize.
- Reflow form columns or enable scrolling when the window becomes narrow.
- Allow the sidebar to collapse or define an appropriate minimum width.
- Prevent the main content from becoming so narrow that it is difficult to read.

### Responsive Review Format

```markdown
## Responsive Issues
- Problem: <For example, fixed widths cause content to overflow on small screens>
- Fix: <For example, use VBox/HBox grow priorities with a ScrollPane>
```

---

## 8. Consistency Rules

Maintain consistency throughout the application in:

- Spacing scale.
- Font sizes.
- Button styles.
- Color roles.
- Icon styles.
- Form label positioning.
- Validation styles.
- Table action patterns.
- Dialog styles.
- Empty, loading, and error states.

Recommended spacing scale:

```text
4px  = tiny
8px  = compact
12px = field gap
16px = normal section gap
24px = major section gap
32px = page spacing
```

Do not introduce arbitrary spacing values without a clear reason.

---

## 9. Clean Code for Java UI

### Separation of Concerns

Separate responsibilities:

```text
FXML / View    → layout
CSS            → visual styling
Controller     → UI events and state binding
Service        → business logic
Repository/API → data access
Model/DTO      → data structures
ResourceBundle → UI text and localization
Config         → runtime values
```

### Rules

- Do not put heavy business logic in controllers.
- Avoid querying databases or APIs directly from controllers when the work can be delegated to a service.
- Do not spread excessive inline styling throughout the CSS or view code.
- Keep FXML readable and avoid unnecessarily deep nesting.
- Keep user-facing text ready to be moved into a `ResourceBundle`.
- Extract reusable UI behavior into helper classes or components.

---

## 10. No-Hardcoding UI Policy

Do not hard-code:

- Colors in controllers.
- Image or icon paths.
- Large numbers of fixed dimensions.
- Text that should support localization.
- API URLs.
- Roles or permissions.
- Timeouts.
- Business thresholds.
- Magic numbers.

Use the following alternatives:

- CSS classes.
- Theme variables or design tokens, when available.
- `ResourceBundle`.
- Configuration files.
- Constants for stable UI roles only.
- Reusable style classes.

When a hard-coding issue is found, report it briefly:

```markdown
Hardcoding risk: `<value>` in `<file>` → Move it to CSS, ResourceBundle, or configuration.
```

---

## 11. UI Smell Detector

Always look for the following defects.

### UX Smells

- The primary action is unclear.
- There are too many buttons.
- The form is too long.
- Validation messages are missing.
- Error messages do not explain what needs to be fixed.
- Tables have no search or filtering.
- Empty states are missing.
- Loading states are missing.
- Destructive actions have no confirmation.
- Users must remember procedural steps themselves.

### Visual Smells

- Inconsistent spacing.
- Inconsistent or arbitrary font sizes.
- Too many colors.
- Low contrast.
- Icons that do not communicate their meaning.
- Unclear section boundaries.
- Overly dense tables.
- An outdated or legacy-looking UI.

### Code Smells

- Excessive inline styling.
- Oversized controllers.
- Business logic inside controllers.
- Duplicated validation logic.
- Fixed dimensions everywhere.
- Hard-coded text or configuration.
- No background task for slow operations.

---

## 12. Recommendation Format

Use this format when making recommendations:

```markdown
## Must Fix
- <Problem> → <Solution>

## Should Improve
- <Problem> → <Solution>

## Recommended Layout
- <Layout structure>

## Responsive Behavior
- <Resize behavior>

## Clean Code
- <Controller/CSS/FXML improvement>
```

---

## 13. Modern Java UI Patterns

### Dashboard

Suitable for overview screens.

```text
Sidebar
Header + Search + Primary Action
Summary Cards
Main Table / Chart
Activity / Detail Panel
```

### Form

Suitable for data entry.

```text
Page Title
Short Description
Sectioned Form
Inline Validation
Sticky Save/Cancel Actions
```

### Table / CRUD

Suitable for enterprise records.

```text
Header + Add Button
Search + Filters
Sortable Table
Empty/Loading/Error State
Detail Panel / Edit Dialog
```

### Master-Detail

Suitable for large datasets.

```text
Left: List/Table
Right: Detail/Form
Bottom/Top: Actions
```

---

## 14. Output Templates

### UI Review

```markdown
## UI Review

### Must Fix
- ...

### Should Improve
- ...

### Recommended Layout
- ...

### Responsive Behavior
- ...

### Clean Code
- ...
```

### UI Plan

```markdown
## UI Plan
- Goal:
- Layout:
- Main action:
- Sections:
- States:
- Responsive behavior:
- CSS strategy:
- Controller responsibility:
```

### Code Guidance

```markdown
## Code Improvement Recommendations
- FXML: <layout change>
- CSS: <style class/theme change>
- Controller: <state/event handling only>
- Service: <business logic, if needed>
```

---

## 15. Token-Saving Rules

Keep responses short but complete:

- Skip introductions.
- Do not teach basic UI theory at length.
- Do not list every possible issue when it is irrelevant.
- Prioritize the most important issues.
- If the UI is very poor, report the top three issues first.
- If the user requests code, provide only the necessary code sections.
- If the user requests a review, do not rewrite the entire screen unless necessary.

---

## 16. Final Checklist

Before responding, verify that:

- [ ] The user flow has been analyzed.
- [ ] The primary action is clear.
- [ ] Clutter and usability problems have been identified.
- [ ] Clear solutions have been provided.
- [ ] Responsive layout behavior has been considered.
- [ ] Visual consistency has been considered.
- [ ] Clean-code practices have been considered.
- [ ] No new hard-coding has been introduced.
- [ ] The response is concise and token-efficient.

---

## Final Rule

**Modern Java UI = Usability first, aesthetics second — while remaining modern, consistent, and easy to maintain.**


---

## 17. Pharmio Design Profile — Default Visual Standard

When working on the Pharmio Pharmacy Management System, this section is the **authoritative visual design standard**. Apply it by default unless the user explicitly provides a newer approved design.

### Design Direction

- Product: Pharmio Pharmacy Management System.
- Application type: Internal desktop application for pharmacy staff.
- Platform: JavaFX desktop application; do not redesign it as a website.
- Design style: **Modern Enterprise – White & Blue**.
- Visual qualities: professional, trustworthy, clean, calm, precise, and efficient.
- Brand: Pharmio; use the supplied official project logo asset rather than recreating it.
- Font family: Segoe UI, with sensible system fallback if unavailable.
- Icon library: Lucide Icons, consistent outline style.

The result should look like a polished commercial desktop management system, not a generic web dashboard or a decorative student prototype.

### Approved Color Tokens

Use these exact values consistently. Do not invent competing shades without a clear accessibility or state-related reason.

| Token | Value | Usage |
|---|---|---|
| `app-background` | `#F8FAFC` | Main application and form/content background |
| `surface` | `#FFFFFF` | Cards, panels, controls, dialogs, table rows |
| `primary` | `#2563EB` | Main actions, active navigation, key highlights |
| `primary-hover` | `#1D4ED8` | Hover state for primary actions |
| `primary-light` | `#DBEAFE` | Selected navigation, selected rows, soft emphasis |
| `text-primary` | `#1E293B` | Page titles and primary content |
| `text-control` | `#334155` | Control text and standard body content |
| `text-secondary` | `#64748B` | Supporting text, metadata, secondary labels |
| `caption` | `#475569` | Form/control captions and field labels |
| `border` | `#E2E8F0` | Dividers, outlines, table borders |
| `success` | `#22A06B` | Successful/active states |
| `warning` | `#F59E0B` | Warnings and attention states |
| `danger` | `#EF4444` | Destructive actions and error states |

Rules:
- Keep the overall canvas light; do not use large dark areas.
- Use blue as the primary accent, not as the background for every component.
- Use semantic colors only for their corresponding status or action.
- Maintain readable contrast for text, icons, badges, and controls.
- Do not use gradients, glow, glassmorphism, or heavy shadows as default styling.

### Typography and Form Properties

Use these approved baseline values:

| Property | Standard |
|---|---|
| Document theme | Modern Enterprise – White & Blue |
| Form background | `#F8FAFC` |
| Page/title font size | `24px` (22px is acceptable for compact screens) |
| Title color | `#1E293B` |
| Title font | Segoe UI, Bold |
| Title alignment | Left-aligned |
| Control background | `#FFFFFF` |
| Control foreground | `#334155` |
| Control caption size | `14px` |
| Control caption color | `#64748B` (use `#475569` where stronger label contrast is needed) |
| Control caption font | Segoe UI, Regular |
| Caption and control alignment | Left-aligned |
| Command button alignment | Right-aligned |

Additional typography guidance:
- Section headings: 16–18px, Semibold.
- Body text: 14px, Regular.
- Table text: 13–14px.
- Supporting text: 12–13px.
- Use font weight and spacing for hierarchy; do not rely on oversized text.

### Shape, Spacing, and Elevation

- Use a consistent 4px/8px spacing rhythm.
- Typical control height: approximately 36–40px, adjusted for the screen and density.
- Input and button radius: approximately 8px.
- Card/panel radius: approximately 10–12px.
- Use subtle 1px borders and restrained shadows only where they clarify grouping.
- Keep alignment precise and whitespace intentional.
- Avoid oversized cards, excessive padding, unnecessary empty table rows, and inconsistent component heights.

---

## 18. Pharmio Application Shell

Keep the established Pharmio desktop structure consistent across modules:

```text
┌──────────────────────────────────────────────────────────────┐
│ Sidebar │ Topbar: Page Title      User / Role / Logout        │
│         ├────────────────────────────────────────────────────┤
│ Logo    │ Main Content                                        │
│         │ Page Heading                                        │
│ Menu    │ Toolbar: Search / Filters / Primary Action          │
│         │ Cards, Form, Table, Chart, or Detail Content        │
│         │                                                      │
└─────────┴────────────────────────────────────────────────────┘
```

### Sidebar

- Keep a consistent sidebar across authenticated screens.
- Place the Pharmio logo and branding at the top.
- Use Lucide outline icons with consistent size and stroke weight.
- Use clear labels and consistent vertical spacing.
- Active navigation: `#DBEAFE` background with `#2563EB` icon/text.
- Inactive navigation: neutral text/icons; use a subtle hover background.
- Avoid unnecessary separators, gradients, decorative illustrations, and excessive menu nesting.
- Keep the sidebar width stable and allow a compact/collapsed state only if it works well with the existing navigation.

### Topbar

- Keep the page title left-aligned.
- Keep signed-in user, role indicator, and Logout on the right.
- Use a subtle bottom border rather than a heavy shadow.
- A short page description or notification control may be used only when it provides real value.
- Do not add decorative controls that have no implemented behavior.

### Main Content

- Use `#F8FAFC` as the content canvas.
- Place forms, tables, and grouped content on white surfaces when separation is useful.
- Maintain consistent page padding and section gaps.
- Align page headings, toolbars, cards, and tables to a shared content grid.
- Preserve the existing application navigation and workflow unless the user asks to change them.

---

## 19. Pharmio Component Standards

### Buttons

- Primary actions (Create, Save, Confirm): blue `#2563EB` with white text.
- Secondary actions (Cancel, View, Update): white or neutral surface, dark text, subtle border.
- Destructive actions (Delete, Deactivate): danger treatment; do not make every action red.
- Disabled actions must be visibly disabled and must not look clickable.
- Provide consistent hover, pressed, focused, and disabled states.
- Keep button labels concise and action-oriented.
- Place primary form actions consistently, usually at the bottom-right of the form/dialog.
- Do not show multiple equally prominent primary buttons in one action area.

### Inputs and Forms

- Use white input surfaces, readable text, and subtle neutral borders.
- Use blue focus border/ring to indicate the active field.
- Align labels and controls consistently, preferably left-aligned.
- Show required-field indicators consistently.
- Place validation messages close to the relevant field and explain how to fix the issue.
- Group related fields into meaningful sections.
- Avoid placing too many fields in one row; use a logical grid and allow scrolling for long forms.
- Do not use placeholder text as a replacement for a visible field label.

### Tables

- Use a clean JavaFX `TableView` with a white surface and subtle `#E2E8F0` dividers.
- Use a light neutral header treatment; keep header text clear and moderately emphasized.
- Use readable row heights and consistent cell padding.
- Use `#DBEAFE` or a similarly restrained tint for selected rows.
- Use semantic status badges/text for Active, Inactive, Pending, Expired, and other relevant states.
- Align text columns left; align numeric and monetary values consistently.
- Provide search/filter/sort only when relevant to the dataset.
- Provide useful empty, loading, and error states.
- Do not fill the table with decorative blank rows just to occupy space.
- Avoid excessive vertical and horizontal grid lines.

### Cards, Badges, and Dialogs

- Cards should group related information, not decorate every value.
- Use badges only for meaningful statuses or categories.
- Keep dialog titles, content, and action placement consistent.
- Confirm destructive actions and clearly state the consequence.
- Keep dialogs focused; do not turn simple confirmations into large forms.

### Icons

- Use Lucide outline icons consistently throughout Pharmio.
- Use icons to clarify meaning, not as decoration.
- Keep icon sizes and stroke weights consistent within the same component type.
- Pair unfamiliar icons with text labels or tooltips.
- Do not mix icon libraries or use emoji as application icons.

---

## 20. JavaFX Implementation Rules for the Pharmio Style

- Implement layouts with FXML and styling with shared JavaFX CSS files.
- Prefer reusable style classes and shared components over per-screen custom styling.
- Define design tokens centrally as JavaFX CSS looked-up colors or shared style constants where appropriate.
- Do not scatter hex colors, font settings, radii, or spacing values across controllers.
- Use layout containers such as `BorderPane`, `VBox`, `HBox`, `GridPane`, `StackPane`, and `ScrollPane` according to content structure.
- Use `Priority.ALWAYS`, `HBox.setHgrow`, and `VBox.setVgrow` where appropriate.
- Avoid absolute positioning and unnecessary fixed dimensions.
- Use minimum/preferred sizes only when needed to preserve usability.
- Ensure tables and forms remain usable when the desktop window is resized.
- Keep controllers focused on UI events and presentation state; business rules belong in services.
- Do not bypass or damage the existing Service/DAO/JDBC architecture when changing presentation code.
- Keep UI styling separate from business logic and database code.
- Reuse existing project conventions and dependencies; do not introduce another UI framework.

Suggested stylesheet organization:

```text
src/main/resources/
└── css/
    ├── theme.css          # shared colors, fonts, base styles
    ├── layout.css         # sidebar, topbar, page containers
    ├── components.css     # buttons, fields, cards, badges
    ├── table.css          # TableView styling
    └── dialogs.css        # dialogs and confirmation windows
```

Adapt this structure to the existing project rather than duplicating stylesheets unnecessarily.

---

## 21. Pharmio Design Decision Rules

When designing or modifying a Pharmio screen:

1. Inspect the existing screen and project conventions before changing code.
2. Preserve the current application shell, navigation, and working interactions unless the user explicitly requests a redesign.
3. Identify the screen's main task and make its primary action obvious.
4. Apply the approved Pharmio color, typography, spacing, and component standards.
5. Prefer clear information hierarchy and practical density over decorative effects.
6. Use realistic labels and data shapes consistent with the pharmacy domain; do not invent operational statistics.
7. Do not add new business features, fields, or workflows just to make a screen look fuller.
8. Ensure every visible button/control has a meaningful action or is clearly disabled.
9. Reuse shared components and CSS classes so all modules remain visually consistent.
10. After implementation, check alignment, clipping, overflow, focus, hover, disabled, empty, and error states.

If a user supplies a newer screenshot or explicitly approved design, treat it as the latest visual reference while preserving the core Pharmio design tokens unless the user requests a brand change.

### Pharmio Screen Review Checklist

- [ ] Sidebar, topbar, and content area follow the shared shell.
- [ ] White & Blue palette is applied consistently.
- [ ] Segoe UI typography and hierarchy are consistent.
- [ ] Page title and content alignment are correct.
- [ ] Search, filters, and primary action are grouped logically.
- [ ] Buttons have clear primary/secondary/danger hierarchy.
- [ ] Forms and tables use consistent spacing and styling.
- [ ] Status colors are semantic and readable.
- [ ] No decorative clutter, excessive shadows, or unnecessary gradients.
- [ ] Window resizing does not cause clipping or unusable controls.
- [ ] Existing navigation and functionality remain intact.
- [ ] No business logic or database access has been added to UI controllers.
