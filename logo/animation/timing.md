# eSaglyk logo animation: timing

Technique: build-on with stagger. Only rotation, position and opacity change.
Rotation: positive is clockwise, the same in SVG and on Android.
All pieces end at their original drawing: rotation 0, position 0, opacity 1.

Easing for every movement: cubic-bezier(0.4, 0, 0.2, 1). It starts slowly and settles softly. Fades are linear.

## A. symbol.html (1.0 s)

Coordinates: `ic_launcher_foreground.svg`, viewBox `0 0 108 108`.

| Piece | Property | Start | End | From | To | Pivot (x, y) | Easing |
|---|---|---|---|---|---|---|---|
| Pharmacy (pale left piece, `#DCECF5`) | rotation | 0.00 s | 0.58 s | -30° | 0° | 54, 54 | cubic-bezier(0.4, 0, 0.2, 1) |
| Pharmacy | opacity | 0.00 s | 0.25 s | 0 | 1 | none | linear |
| Doctor (white "e" piece, `#FFFFFF`) | rotation | 0.08 s | 0.64 s | +30° | 0° | 54, 54 | cubic-bezier(0.4, 0, 0.2, 1) |
| Doctor | opacity | 0.08 s | 0.33 s | 0 | 1 | none | linear |
| Patient (orange dot, `#FFB340`) | rotation around the symbol's centre | 0.60 s | 0.94 s | -20° | 0° | 54, 54 | cubic-bezier(0.4, 0, 0.2, 1) |
| Patient | opacity | 0.60 s | 0.72 s | 0 | 1 | none | linear |
| Everything | still | 0.94 s | 1.00 s | original logo | original logo | none | none |

The dot does not change size. Rotating it around the symbol's centre moves it along the circle, clockwise, from the right.

## B. logo.html (2.0 s)

Coordinates: `logo-horizontal-white.svg` and `logo-horizontal.svg`, viewBox `0 0 1006 256`.
The symbol uses the same times, values and easing as A. The pivot for all three pieces is 128, 128.

| Piece | Property | Start | End | From | To | Pivot | Easing |
|---|---|---|---|---|---|---|---|
| Name "eSaglyk" | position x | 1.00 s | 1.80 s | -12 | 0 | none | cubic-bezier(0.4, 0, 0.2, 1) |
| Name "eSaglyk" | opacity | 1.00 s | 1.50 s | 0 | 1 | none | linear |
| Everything | still | 1.80 s | 2.00 s | original logo | original logo | none | none |

The 12 px are SVG units, so the distance grows and shrinks with the logo.

## Space

- Smallest gap between the two large pieces while moving: 5.7 units (6.1 at rest).
- Smallest gap between the dot and the pieces: 2.1 units, at the start of its path (6.7 at rest). Do not start the dot more than 20° away: at 25° it nearly touches the bar of the "e".
- Farthest point from the centre: 27.0 units. The allowed circle has radius 36 (two thirds of 108).

## Notes for the Android AnimatedVectorDrawable

- Put each path in its own `<group>` with `pivotX="54"` and `pivotY="54"`, then animate `rotation`.
- A `<group>` has no opacity. Animate `fillAlpha` on the `<path>` instead.
- Write the easing as a `<pathInterpolator>` with `controlX1="0.4"`, `controlY1="0"`, `controlX2="0.2"`, `controlY2="1"`.
- Multiply seconds by 1000 for `startOffset` and `duration`. Total: 1000 ms.
- Keep the 108 x 108 viewport, so the symbol stays inside the visible circle.
