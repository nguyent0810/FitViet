# FitViet's own exercise drawings (generator)

Exercises with no openly licensed illustration (no Everkinetic drawing, see `../README.md`) get a drawing made
here: a parametric human figure (proportions, joints, two-bone IK for arms and legs) posed by keyframes, plus
simple equipment, rendered as black line art on white with Canvas 2D in headless Chrome and converted to the
same 800x533 WebP format as the Everkinetic files. The app re-inks the lines per theme (`IllustrationTint`).

These drawings are FitViet's own work. They are credited in `app/src/main/assets/credits/exercise_media.json`
with licence `Own work (FitViet)`, author `FitViet (generated, own work)`, file names `gen_<constant>_1.webp`
(start position) and `gen_<constant>_2.webp` (end position). The credits screen lists them under
"Hình minh hoạ do FitViet tạo".

## Files

| File | What it is |
|---|---|
| `figure.js` | Figure engine: proportions, skeleton from a pose, IK, orthographic camera, outline renderer, cylinders/boxes |
| `equipment.js` | Equipment builders: dumbbell, barbell, plates, bench, pads, cable column + cable, handle, rope/band tubes, kettlebell, ball, mat, pull-up bar, captain's chair, treadmill, bikes, elliptical, rower, stepper, stairs, sled, tire, sandbag, stone, yoke, carry frame, machine seat |
| `lib.js` | Shared pose fragments (standing, supine, prone, all fours, plank, seated) and helpers |
| `ex_a.js`, `ex_b.js`, `ex_c.js`, `ex_d.js` | **Pose keyframes per exercise** (key = `SeedExerciseNames` constant, or `CalisthenicsExerciseNames` for the W3-F skill-tree exercises in `ex_d.js`, `frames: [start, end]`, camera `yaw`/`elev`, `equip()`) |
| `page.html` | Renders one exercise: shared scale for both frames, bottom-aligned, 1600x1066 (2x), 5 px outline at 800 px |
| `render.mjs` | Serves this folder on 127.0.0.1, drives page.html with playwright-core, writes `out/png/<CONST>_1.png` / `_2.png` |
| `browser.mjs` | Finds a local Chrome/Edge (adapted from explainer-video, see below) |
| `to_webp.py` | 800x533 WebP (8-level lossless, `../line_art_webp.py`) into `res/drawable-nodpi/gen_*.webp`, rewrites the own-work credit entries and the generated block of `EXERCISE_PHOTOS` |
| `contact_sheet.py` | Review grid of rendered frames and reference images |

## Run

```sh
cd tools/exercise-media/generated
npm install                      # playwright-core only; uses the installed Chrome or Edge (or CHROME_PATH)
node render.mjs                  # all exercises, or: node render.mjs GLUTE_KICKBACK ABS_PLANK
python -I contact_sheet.py out/sheet.png 4 GLUTE_KICKBACK ../../../app/src/main/res/drawable-nodpi/ek_0077_relaxation.webp
python -I to_webp.py ../../..    # writes the WebP files, credits JSON and EXERCISE_PHOTOS block
```

Pose format (see `figure.js` `buildSkeleton`): `root` = hip centre; `pelvis`/`chest` = `{pitch, roll, twist}`
(pitch from vertical towards the front); `head` = `{pitch, yaw, roll}`; each limb either an IK target
(`hand`/`foot` + `elbow`/`knee` bend hint), a joint target (`elbowAt`/`kneeAt`), or absolute segment angles
(`{p, a}` = pitch from straight down towards the front, abduction away from the body). World units: standing
height ~105, floor y = 0, x = the figure's front, z = its right side.

To add an exercise: add an entry in one of the `ex_*.js` files, render it, check it in a contact sheet next to
Everkinetic drawings (`docs/ui/w4-generated-media/` has the review sheets), then run `to_webp.py`.

## explainer-video (MIT)

The approach (pure-code Canvas drawing rendered in headless Chrome through playwright-core, deterministic frames,
two-bone limbs) follows **doorlessai/explainer-video**, https://github.com/doorlessai/explainer-video, commit
`59c67820c7d50dedc981f2fb9fe688d1c129d707` (2026-12-26, package version 4.0.0). The repository is not vendored;
only `browser.mjs` is adapted from its `core/render/browser.mjs`. Its licence notice:

```
MIT License

Copyright (c) 2026 Crazy Mei (@CrazyKaomei / github.com/kaomei)

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

npm dependency: `playwright-core` (Apache-2.0), used only to drive the browser at build time; nothing from this
folder ships in the APK except the WebP files it produces.
