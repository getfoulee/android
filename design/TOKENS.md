# Tokens and shared components

> Protected file. Values taken from the iOS design system (`FouleeDesignSystem`) at `394346c`.

No dynamic colour: the palette is ours. No colour, size or radius is written in a screen: it comes from the
theme.

## Colours

| Role | Light | Dark |
|---|---|---|
| Background | `#FBF7F0` | `#17101F` |
| Text (ink) | `#241731` | `#FBF7F0` |
| Secondary text | `#5F566B` | `#B8AEC4` |
| Card | `#FFFFFF` | `#241731` |
| Quiet control (round button, secondary pill, segmented control) | `#EFE9E2` | `#33273F` |
| Primary pill, active day | gradient `#FF6036` to `#F2502A`, text `#241731` | same |
| Accent (selection, week bars, sliders, favourites) | `#7254D6`, gradient to `#6A4BD0` | `#C5AFFF` |
| Accent text | `#6A4BD0` | `#C5AFFF` |
| Minutes: ring and bars | `#E8521F` | `#FF6036` |
| Minutes: text | `#B83A14` | `#FF7A55` |
| Steps | `#7254D6` | `#C5AFFF` |
| Success, switch | `#239F42`, text `#15632A` | `#30D158` |
| Danger | `#C01E43` | `#FF5C7A` |
| Water | `#30B0C7` | `#40C8E0` |
| Track | `#E9E1DC` | `#40354A` |

Always dark, in both themes: hero card `#241731` with `#48374E` tracks, `#FFE67B` highlight, `#FF6036`
minutes, `#C5AFFF` steps. The running session is always in dark theme.

Sports: running, trail and treadmill `#D96C00` / `#FF9F0A`; walking and snow `#0097B7` / `#64D2FF`; hiking
`#239F42` / `#30D158`; cycling and triathlon `#0050A5` / `#4DA3FF`; strength, HIIT, yoga, rowing and
elliptical `#3230DF` / `#8E8CFF`; swimming: accent text. Their tile is the colour at 15 to 18 %.

Heart rate zones 1 to 5: `#7D7AFF`, `#30D158`, `#FFD60A`, `#FF6B35`, `#FF2D55`.

Shade over an illustration, left to right: `#1A0E2E` at 85 %, 75 % at the middle, 0 at 80 % of the width.

## Type

DM Sans, 400 and 700, bundled in the app (`Foulee/Resources/Fonts` on iOS, SIL Open Font License: its
licence file ships with it). Never downloaded at run time. Sizes in sp:

| Style | Size / line | Use |
|---|---|---|
| Clock | 96 / 104 bold | Running session |
| Display | 40 to 58 bold | Main figure of a hero |
| Large title | 34 / 41 bold | Screen title |
| Title 2 | 22 / 28 bold | Section title, figures |
| Title 3 | 20 / 25 bold | Row title, small figures |
| Body, headline | 17 / 22, regular or bold | Text, buttons |
| Callout | 16 / 21 | Explanations |
| Subheadline | 15 / 20 | Captions of a figure |
| Footnote | 13 / 18 | Notes, details of a row |
| Caption | 12 / 16 | Charts |

Section eyebrow: 13 bold, capitals, letter spacing 1.2.

## Shape and space

- Radius: hero 28, card 22, inner 16, chip 12. Pills and round buttons are full.
- Gutter 20, 24 in the first launch. 20 between sections of the home, 16 between cards.
- Primary and secondary pill: 56 high at least. Round button: 48, 58 beside a pill, 72 in a session.
- Touch target: 48 at least, even when the drawing is smaller.

## Shared components, built once

Primary and secondary pill, round button, card section with title and footer, settings row, switch row,
segmented control, slider with its value, stepper, day chip, ring, two-track day hero, illustration
banner (the sport's picture, shade, eyebrow, big figure, line), figure columns, session row, comparison
bar, empty state, notice with an action. Their drawing is in `html/`, their behaviour in
`Foulee/DesignSystem/Components` on iOS.

Illustrations: one per sport, in `Foulee/Resources/FouleeSports.xcassets` on iOS. Copy the file of the
sport, never redraw or generate one.
