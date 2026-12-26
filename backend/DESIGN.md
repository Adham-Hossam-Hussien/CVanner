# Design

The look of CVanner's pages. Tokens and shared parts live in `frontend/src/base.css`.

## Idea

A scanner in a quiet room. The name is CV + scanner, so a bar of light passes over the CV and the skills it finds light up. The colours are muted because people read and type here, and bright ones tire the eyes.

## Colour

Every region is brand blue, tint or paper, set with `.on-brand`, `.on-tint` or `.on-paper`. Those classes set the text, line, field and button colours, so parts work on all three.

| Token | Value | Use |
| --- | --- | --- |
| `--brand` | `#3f4fa3` | The scanner: landing page opening, before-and-after section and close |
| `--brand-deep` | `#33418c` | The navbar, and the part of the CV the light hasn't reached |
| `--action` | `#3f4fa3` | Buttons and links on light regions |
| `--night` | `#1c2347` | Text on light regions |
| `--paper` | `#fcfcff` | The CV, the job sheet and form fields |
| `--tint` | `#e8ecf9` | The matching page's background, the CV drop area and the marked-up offer, and the steps and job offer sections on the landing page |
| `--mark` | `#ffe08a` | A skill named in a job offer, before any check, and "CV" in the logo |
| `--match-fill` | `#bfe6cb` | Behind a skill that is in the CV |
| `--missing-fill` | `#f8d3d0` | Behind a skill that is missing, with a dashed red outline |
| `--match`, `--missing` | set per region | Green and red for state text and icons. Lighter on brand blue |
| `--light` | `#fff3c9` | The bar of light on brand blue |

The softer text, line and field colours sit next to these in `base.css`.

Keep it calm: no pure white, no pure black and no fully saturated colour. Body text needs a contrast of at least 4.5:1.

State is never shown by colour alone. Every result also has an icon and a text label.

## Type

Archivo, self-hosted, one variable font. Headings use the `.display` class: weight 720, stretched to 110%. Everything else is normal width.

## Shape

Sheets and bands have square corners. Buttons and fields have a 4px radius. The only shadow is the soft one under the light.

## Motion

The light is the one authored movement, and it moves slowly.

- **Landing:** it sweeps the sample CV once, in 3.4 seconds. A mouse can move it by hand, and "Scan it again" replays it. Touch doesn't move it, so the page can scroll.
- **Matching:** it runs up and down the whole sheet while a CV is being checked, 2.2 seconds each way.
- **Reduced motion:** no sweep. The landing page shows the finished result.

## Pages

- **Landing** (`index.html`, `src/landing.css`): static HTML with two small scripts. `src/scan.js` runs the scan, and without it the page shows the finished result. `src/offer.js` finds the skills in a pasted job offer and hands the whole offer to the matching page inside the same tab. One action, "Check my CV".
  Below the opening, each section shows a real piece of the product: the form, a result, the skill list. Don't fill a section with large words alone.
- **Matching** (`check.html`, `src/App.jsx`, `src/Result.jsx`, `src/check.css`): the React screen. One paper sheet over a brand blue band.
  - **Form:** the CV on the left, the whole job offer on the right, one button along the bottom. Skills found in the offer are listed as it's pasted.
  - **Result:** replaces the form. The score sits in the band with one block per skill. Missing skills come first and largest, then the job offer itself, marked up: green is in the CV, red with a dashed outline is missing.
- **Navbar:** a deeper blue bar across the top of both pages with the logo on the left and one outlined link on the right, "How it works". "Check my CV" stays out of it, because the opening already has that button. Not white: that cuts it off from the page. It stays in place while scrolling.

Sam Taylor, the sample CV and the sample job offer are made up. The opening says so under the CV.
