---
name: CVanner
description: Compares a CV with a job offer and shows which skills are missing.
colors:
  brand: "#0e5a43"
  brand-deep: "#0a4231"
  brand-ink: "#f4fbf7"
  brand-soft: "#c6e4d6"
  brand-line: "#37795f"
  action: "#0f6b4f"
  action-deep: "#0a523c"
  busy: "#a9cfbf"
  night: "#10231c"
  night-soft: "#4a5f55"
  paper: "#fdfefd"
  tint: "#e9f4ed"
  line: "#d2e1d8"
  field: "#6b8478"
  error: "#ab3322"
  mark: "#ffe08a"
  light: "#ffe9a3"
  dim: "#8fc0ab"
  match-fill: "#bfeacd"
  missing-fill: "#ffdbd1"
  match-on-brand: "#a8edc3"
  missing-on-brand: "#ffc6b8"
typography:
  display:
    fontFamily: "Figtree Variable, system-ui, sans-serif"
    fontSize: "clamp(2.5rem, 1.35rem + 4.6vw, 4.75rem)"
    fontWeight: 680
    lineHeight: 1.06
    letterSpacing: "-0.035em"
  headline:
    fontFamily: "Figtree Variable, system-ui, sans-serif"
    fontSize: "clamp(2rem, 1.4rem + 2.2vw, 3.25rem)"
    fontWeight: 680
    lineHeight: 1.06
    letterSpacing: "-0.035em"
  title:
    fontFamily: "Figtree Variable, system-ui, sans-serif"
    fontSize: "1.375rem"
    fontWeight: 650
    lineHeight: 1.25
    letterSpacing: "-0.015em"
  body:
    fontFamily: "Figtree Variable, system-ui, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.55
  hint:
    fontFamily: "Figtree Variable, system-ui, sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.55
rounded:
  chip: "8px"
  control: "10px"
  sheet: "12px"
  panel: "20px"
  stage: "clamp(20px, 2.6vw, 32px)"
components:
  button-primary:
    backgroundColor: "{colors.action}"
    textColor: "{colors.paper}"
    rounded: "{rounded.control}"
    padding: "0.5rem 1.25rem"
  button-primary-hover:
    backgroundColor: "{colors.action-deep}"
  button-primary-on-brand:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.brand}"
  button-primary-busy:
    backgroundColor: "{colors.busy}"
    textColor: "{colors.night}"
  input:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.night}"
    rounded: "{rounded.control}"
    padding: "0.5rem 0.75rem"
  skill-chip:
    backgroundColor: "{colors.mark}"
    textColor: "{colors.night}"
    rounded: "{rounded.chip}"
    padding: "0.25rem 0.75rem"
  mark-match:
    backgroundColor: "{colors.match-fill}"
    textColor: "{colors.night}"
  mark-missing:
    backgroundColor: "{colors.missing-fill}"
    textColor: "{colors.night}"
---

# Design

The look of CVanner's pages. The CSS is the source: tokens and shared parts live in `frontend/src/base.css`. Change a value there and here together.

## Overview

A clean, familiar product site: light page, one deep green, large type, and the real result shown early. The name is CV + scanner, so one thing moves: a bar of light passes over a sample CV and the skills it finds light up.

## Colors

Every region is brand green, tint or paper, set with `.on-brand`, `.on-tint` or `.on-paper`. Those classes set the text, line, field and button colors, so parts work on all three.

| Token | Value | Use |
| --- | --- | --- |
| `--brand` | `#0e5a43` | The sample check, the second check, the close, and the band on the matching page |
| `--brand-deep` | `#0a4231` | The part of the sample CV the light hasn't reached |
| `--brand-ink`, `--brand-soft` | `#f4fbf7`, `#c6e4d6` | Main and softer text on brand green |
| `--brand-line` | `#37795f` | Lines on brand green |
| `--action` | `#0f6b4f` | Buttons and links on light regions, "CV" in the logo, and "in your CV" text |
| `--action-deep` | `#0a523c` | Buttons while hovered |
| `--busy` | `#a9cfbf` | The submit button while a CV is being checked |
| `--night`, `--night-soft` | `#10231c`, `#4a5f55` | Main and softer text on light regions |
| `--paper` | `#fdfefd` | The page, the navbar, the CV, form fields, and buttons on brand green |
| `--tint` | `#e9f4ed` | The matching page's background, the CV drop area, the marked-up offer, the step panels and the job offer section |
| `--line` | `#d2e1d8` | Dividers on light regions |
| `--field` | `#6b8478` | Borders of form fields |
| `--error` | `#ab3322` | Form errors and "missing" text on light regions |
| `--mark` | `#ffe08a` | A skill named in a job offer, before any check, and one line of the PDF icon |
| `--light` | `#ffe9a3` | The bar of light on brand green |
| `--dim` | `#8fc0ab` | Text of the sample CV the light hasn't reached |
| `--match-fill` | `#bfeacd` | Behind a skill that is in the CV |
| `--missing-fill` | `#ffdbd1` | Behind a skill that is missing, with a dashed `--error` outline |
| `--match` | `#0f6b4f`, on brand `#a8edc3` | Text and icons for a skill that is in the CV |
| `--missing` | `--error`, on brand `#ffc6b8` | Text and icons for a skill that is missing |

Body text needs a contrast of at least 4.5:1, and field borders at least 3:1.

State is never shown by color alone. Every result also has an icon and a text label. This matters more now that green is both the brand and "found".

## Typography

Figtree, self-hosted, one variable font.

| Role | Size | Weight | Line height | Tracking |
| --- | --- | --- | --- | --- |
| Landing headline (`h1.display`) | `clamp(2.5rem, 1.35rem + 4.6vw, 4.75rem)` | 680 | 1.06 | -0.035em |
| Landing section heading (`h2.display`) | `clamp(2rem, 1.4rem + 2.2vw, 3.25rem)` | 680 | 1.06 | -0.035em |
| Matching page headline | `2.5rem`, `3.5rem` from 51.25rem wide | 680 | 1.06 | -0.035em |
| Matching page `h2` and `legend` | `1.5rem` | 680 | 1.2 | none |
| Landing `h3` | `1.375rem` | 650 | 1.25 | -0.015em |
| Body | `1rem` | 400 | 1.55 | none |
| Hint (`.hint`) | `0.875rem` | 400 | 1.55 | none |

Before changing the font, check the space after "CV". Some fonts, such as Onest, close it up, and "CV is" reads as one word.

## Layout

- `.wrap` holds the content: at most `80rem` wide, with `clamp(1.25rem, 3.5vw, 3.5rem)` of space at the sides.
- Landing sections have `clamp(4rem, 8vw, 7.5rem)` above and below. Panels in a group sit `1.25rem` apart.
- The landing page adds columns at `40rem` and `60rem`, the matching page at `51.25rem`.

## Elevation & Depth

`--lift` is the one shadow: `0 1px 2px rgb(10 66 49 / 0.08), 0 18px 40px -16px rgb(10 66 49 / 0.28)`. The matching sheet and the job offer tool use it. Everything else is flat and set apart by color. The light has its own soft glow.

## Shapes

| Radius | Use |
| --- | --- |
| `8px` | Skill chips on the landing page |
| `10px` (`--radius`) | Buttons, fields, the CV drop area and the marked-up offer |
| `12px` | The sample CV and the white panels inside steps |
| `20px` (`--radius-large`) | Large panels and the matching sheet |
| `clamp(20px, 2.6vw, 32px)` | The sample check and the close |

## Components

- **Primary button** (`.primary`): `--action` with `--paper` text, weight 650, at least `2.75rem` high, `0.5rem 1.25rem` padding. On brand green it is `--paper` with `--brand` text. Hover uses `--action-deep`, pressing scales it to 0.97. `.big` has `0.95rem 1.875rem` padding and `1.125rem` text.
- **Secondary button** (`.secondary`): the same shape with no fill and `--action` text. The border is `--action` on the matching page and `--line` on the landing page. Hover fills it with `--tint`.
- **Quiet button** (`.quiet`): underlined `--action` text without a border, for an action that isn't part of the main task, such as "Delete my data".
- **Danger button** (`.danger`): a primary button filled with `--error`. Only for the final step of deleting something.
- **Text field:** `--paper` with a `1px` `--field` border, at least `2.75rem` high. An error turns the border `--error` and adds a message below, `0.875rem` at weight 600.
- **CV drop area** (`.file`): `--tint` with a `2px` dashed `--field` border. The border turns solid once a file is chosen or dragged over it.
- **Highlighted skill** (`.mark`): `--mark` before a check, `--match-fill` when found, `--missing-fill` with a `1.5px` dashed outline when missing. Corners are `0.25em`.
- **Result label** (`.skill-state`): a check icon and "In your CV", or a circle and "Missing". Icons are drawn with strokes, not filled.
- **Skill chip** (landing page): one for each skill the pasted offer names, filled with `--mark`, with a `1px` darker border and `0.25rem 0.75rem` padding.
- **Skill blocks** (`.meter`): one block per skill, filled with `--match` when found and outlined in `--missing` when missing.
- **Focus:** a `3px` outline in the region's button color, `2px` away from the part.
- **Navbar** (`.navbar`): `--paper` with a `1px` `--line` border under it, at least `4.5rem` high, on both pages. It stays in place while scrolling. The landing page has "How it works", "Questions" and "Check my CV"; narrow phones keep only the button. The matching page has "How it works".

## Motion

The light is the one authored movement, and it moves slowly.

- **Landing:** it sweeps the sample CV once, in 3.4 seconds, and the score, blocks and labels fill in as it passes each skill. A mouse can move it by hand, and "Scan it again" replays it. Touch doesn't move it, so the page can scroll.
- **Matching:** it runs up and down the whole sheet while a CV is being checked, 2.2 seconds each way.
- **Reduced motion:** no sweep. The landing page shows the finished result.

## Pages

- **Landing** (`frontend/index.html`, `frontend/src/landing.css`): static HTML with two small scripts. `scan.js` runs the scan, and without it the page shows the finished result. `offer.js` asks the backend for the skills in a pasted job offer and hands the whole offer to the matching page inside the same tab. One action, "Check my CV".
  - Order: centred opening, sample check, steps, job offer tool, before and after, questions, close.
  - Each section shows a real piece of the product. Don't fill a section with large words alone, and don't put small labels above headings.
  - Questions are native `<details>`. The one about what is saved starts open.
- **Matching** (`frontend/check.html`, and `App.jsx`, `Result.jsx`, `check.css` in `frontend/src`): the React screen. One paper sheet over a brand green band.
  - **Form:** the CV on the left, the whole job offer on the right, one button along the bottom. Skills found in the offer are listed as it's pasted. A pasted link opens at once and its text fills the same field; a typed link gets an "Open the link" button. If a link can't be read, the button says "Try again" next to a link that opens the page in a new tab.
  - **Result:** replaces the form. The score sits in the band with one block per skill. Missing skills come first and largest, then the job offer itself, marked up: green is in the CV, red with a dashed outline is missing.
  - **Delete my data:** the last row of the sheet, on the result and on the form, while this browser has saved CVs. It asks for confirmation in the same row, without a dialog. Afterwards the band says the data is deleted.
  - **Waiting:** after 3 seconds, a line of hint text says the server may be starting. It takes the place of the text next to the button, so nothing moves.

Sam Taylor, the sample CV and the sample job offer are made up. The landing page says so under the sample check.
