---
name: "DoodleMove — Coloring Book Fitness"
description: "A playful, paper-and-ink fitness design system styled like a children's coloring book where movement fills the page with crayon color."
---

## Overview

DoodleMove turns daily movement into a tactile, roughly crumpled children's coloring book. Instead of intimidating telemetry, dark dashboards, or clinical charts, the interface feels like a scrunched-and-flattened sheet of heavy drawing paper pinned with hand-cut activity scraps. Bold black ink outlines frame every card, button, and illustration; unstarted activities appear as crisp black-and-white line art on creased paper, and completing movement fills them with cheerful crayon colors.

Designed for adults and families who want a lighthearted, low-pressure break from serious fitness apps, the aesthetic blends **Roughly Crumpled Paper Craft** with **Playful Storybook Illustration**—featuring irregular hand-cut corners, masking-tape strips, and slight paper-scrap tilts.

## Colors

The palette pairs warm drawing-paper neutrals and deep marker-ink outlines with bright crayon-box accents. Semantic roles adapt between light and dark modes, while core paper, ink, and crayon tokens stay constant for illustrations, borders, and earned color fills.

- **Ink & Paper:** `ink` (`#1E1B18`) provides bold, high-contrast outlines and typography; `paper` (`#FFFDF7`) gives the warm, matte feel of a coloring book page.
- **Crayon Accents:** `primary` (Cherry Crayon), `secondary` (Sky Marker), `tertiary` (Tangerine), `crayon-yellow` (Sunny Crayon), and `crayon-green` (Leaf Crayon) are used as earned fills, stickers, and primary actions.

```yaml
colors:
  ink: "#1E1B18"
  paper: "#FFFDF7"
  crayon-yellow: "#FFD166"
  crayon-green: "#06D6A0"
  light:
    primary: "#B20112"
    on-primary: "#FFFFFF"
    primary-container: "#D62828"
    on-primary-container: "#FFF1EF"
    secondary: "#0051D5"
    on-secondary: "#FFFFFF"
    secondary-container: "#316BF3"
    on-secondary-container: "#FEFCFF"
    tertiary: "#7B4D00"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#9C6300"
    on-tertiary-container: "#FFF2E7"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FFF8F7"
    on-background: "#281716"
    surface: "#FFF8F7"
    surface-dim: "#F2D3CF"
    surface-bright: "#FFF8F7"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FFF0EE"
    surface-container: "#FFE9E6"
    surface-container-high: "#FFE2DE"
    surface-container-highest: "#FBDBD8"
    on-surface: "#281716"
    surface-variant: "#FFDAD6"
    on-surface-variant: "#5C403D"
    outline: "#906F6B"
    outline-variant: "#E5BDB9"
    inverse-surface: "#3F2C2A"
    inverse-on-surface: "#FFEDEA"
    inverse-primary: "#FFB4AB"
    shadow: "#000000"
    scrim: "#000000"
  dark:
    primary: "#FFB4AB"
    on-primary: "#690006"
    primary-container: "#D62828"
    on-primary-container: "#FFF1EF"
    secondary: "#B4C5FF"
    on-secondary: "#002A78"
    secondary-container: "#0053DB"
    on-secondary-container: "#CDD7FF"
    tertiary: "#FFB95F"
    on-tertiary: "#472A00"
    tertiary-container: "#9C6300"
    on-tertiary-container: "#FFF2E7"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#1F0F0E"
    on-background: "#FBDBD8"
    surface: "#1F0F0E"
    surface-dim: "#1F0F0E"
    surface-bright: "#483432"
    surface-container-lowest: "#190A09"
    surface-container-low: "#281716"
    surface-container: "#2C1B19"
    surface-container-high: "#382523"
    surface-container-highest: "#43302E"
    on-surface: "#FBDBD8"
    surface-variant: "#5C403D"
    on-surface-variant: "#E5BDB9"
    outline: "#AC8884"
    outline-variant: "#5C403D"
    inverse-surface: "#FBDBD8"
    inverse-on-surface: "#3F2C2A"
    inverse-primary: "#BD1119"
    shadow: "#000000"
    scrim: "#000000"
```

## Typography

A three-font expressive pairing gives headlines the chunky charm of marker lettering while keeping controls and timers effortless to read mid-workout:
- **Boogaloo** (`headline`) brings bouncy, hand-lettered warmth to page titles, encouragement stamps, and workout names.
- **Capriola** (`body`) is a friendly rounded sans-serif with generous counters for clear scanning on mobile screens.
- **Sono** (`mono`) provides soft, rounded tabular numerals for timers, step counts, and streak days.

```yaml
typography:
  display-lg:
    fontFamily: "Boogaloo"
    fontSize: 40px
    fontWeight: 400
    lineHeight: 44px
    letterSpacing: 0.2px
  display-lg-mobile:
    fontFamily: "Boogaloo"
    fontSize: 32px
    fontWeight: 400
    lineHeight: 36px
    letterSpacing: 0.2px
  headline-lg:
    fontFamily: "Boogaloo"
    fontSize: 28px
    fontWeight: 400
    lineHeight: 32px
    letterSpacing: 0.1px
  headline-md:
    fontFamily: "Boogaloo"
    fontSize: 22px
    fontWeight: 400
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Capriola"
    fontSize: 18px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Capriola"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Capriola"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Capriola"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Capriola"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.3px
  mono-md:
    fontFamily: "Sono"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Sono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first single-column layout (`390px` base) with generous `20px` page margins and `16px` gutters so chunky, ink-outlined cards never feel cramped. All spacing follows a `4px` base grid.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 20px
  gutter-xl: 28px
  section: 32px
  page-margin: 20px
```

## Elevation & Depth

DoodleMove uses **Bold Ink Borders** and **Hard-Edge Paper Shadows** instead of soft diffused blurs or glassmorphism:
- Interactive cards and primary buttons sit on `paper` or `surface-container-lowest` with a crisp `2px` solid `ink` border and a flat `3px 3px 0px` offset shadow in `ink`.
- Pressing a button translates it `2px` down and right while collapsing the offset shadow, mimicking a physical rubber stamp or thick sticker.
- Never use `backdrop-blur`, soft drop shadows, or translucent glass layers.

## Shapes

Corners are friendly, plump, and slightly generous—never razor-sharp, never overly pill-obsessed except on sticker chips and primary stamp buttons.

```yaml
rounded:
  sm: 8px
  DEFAULT: 14px
  md: 18px
  lg: 24px
  xl: 32px
  full: 9999px
```

## Motion & Micro-interaction

Motion is springy and tactile, like flipping a coloring page or pressing a sticker down. Interactive feedback is snappy (`120ms`), while coloring-in fills and sticker stamps pop in with a slight overshoot. Respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and color.

```yaml
motion:
  press-stamp:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  crayon-fill:
    duration: 300ms
    delay: 0ms
    timingFunction: cubic-bezier(0.34, 1.56, 0.64, 1)
  page-flip:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Encouraging, playful, and delightfully simple—like a friendly camp counselor or a favorite picture book. Never preachy, guilt-tripping, or overly technical.
- **Capitalisation:** Sentence case for headings and body copy; cheerful short exclamations ("NICE!", "STAMPED!") in uppercase for stickers and stamps.
- **Terminology:** Workouts are "Pages" or "Doodles"; streaks are "Sticker Rows"; goals are "Color-Ins".
- **Button and action labels:** Action verbs that feel fun and concrete ("Color This In", "Start Hopping", "Place Today's Stamp").
- **Numbers & units:** Tabular figures (`Sono`) for minutes, steps, and streaks ("12 min", "3 / 4 Colored").

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`

## Do's and Don'ts

- **Do** frame primary cards and buttons with `2px` solid `ink` borders and flat hard-edge offset shadows (`shadow-[3px_3px_0px_#1E1B18]` or equivalent CSS).
- **Do** contrast uncolored/unstarted items (white paper + black line art) against completed items (bright crayon fills like `crayon-yellow`, `crayon-green`, or `primary-container`).
- **Do** keep copy short, chunky, and scannable with generous whitespace around each illustration.
- **Don't** use soft blurred shadows, `backdrop-blur`, gradients, or dark neon glows.
- **Don't** use clinical fitness jargon ("VO2 Max", "Hypertrophy", "Caloric Deficit").
