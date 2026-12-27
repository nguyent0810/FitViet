# Exercise motion system (phase 1: prototype + quality gate)

Branch `r2-motion-proto`, 2026-12-27. Code: `app/src/main/java/com/fitviet/app/ui/exercise/motion/`.
Data: `app/src/main/assets/motion/exercises.json`. Gallery (debug only):
`app/src/debug/java/com/fitviet/app/debug/MotionGalleryActivity.kt`. Contact sheets: `docs/ui/r2-motion-proto/`.

## 1. Why

Exercise media today comes from three sources in three styles: Everkinetic line art (2 frames, crossfaded),
66 wger stills (mixed styles) and 154 drawings from our own figure generator (2 frames, some bad poses). The
"clip" is a 2-frame crossfade. Phase 1 replaces this, for 12 representative exercises, with one code-driven
system: a stylised mannequin animated from skeleton keyframes at 60 fps, equipment in the same style, target
muscles lit in the theme accent. Nothing in production uses it yet; no existing media was touched.

## 2. Architecture

```
exercises.json ──MotionLibraryJson──▶ MotionEntry(exercise name, PatternRequest)
                                            │  pattern + position + implement + params + muscles + camera
                                            ▼
                                  MotionPatterns.build()  ── movement-pattern templates (Kotlin)
                                            │  solves the geometry: bar over midfoot, straight arms, planted feet
                                            ▼
                                  MotionSpec  { keyframes: Map<name, Pose>, sequence: List<Step>, staticPose,
                                                camera, equipment, primary/secondary MuscleRegion }
                                            ▼
                    MotionClip.poseAt(t) ── interpolates drivers between keyframes (eased, via-poses)
                                            ▼
                    PoseSolver.solve(pose)  ── trunk FK → body anchors → equipment → arm IK/FK →
                                               hand-held equipment → leg IK/FK  ⇒ Skeleton
                                            ▼
                    SceneBuilder.build(sk)  ── projected ellipsoids / capsules / cylinders / boxes, grouped,
                                               depth-sorted, merged  ⇒ Scene (paths + abstract inks)
                              ┌─────────────┴──────────────┐
                    drawMotionScene (Compose)        AwtSceneRenderer (JVM tests: contact sheets)
```

The public surface is small: `ExerciseAnimation(spec | runtime, modifier, playing, still)` and
`MotionLibrary.runtimeFor(context, exerciseNameVi)`. Everything else is internal detail of a deep module.

Key decisions:

- **Drivers, not joint angles.** A keyframe (`Pose`) says where the pelvis is, how the trunk leans and
  flexes, and for each limb either an IK target (a world point, a point in the pelvis/chest frame, or a point
  on a piece of equipment) with a bend direction, or FK angles. Interpolation happens on drivers and every
  frame is solved again, so "feet planted" and "hands on the bar" hold exactly on in-between frames, not only
  at keyframes. Grounded feet only author x/z and pitch; the solver puts the sole on the floor.
- **3D skeleton, orthographic camera.** One rig gives side, front and any 3/4 view; the default is a side
  view turned ~22–30° towards the front (far limbs visible, side-view readability kept). Per-exercise camera
  is a template default plus an optional JSON override.
- **Constraint helpers in the solver**: `Pin` (keep a body anchor on a point, e.g. upper back on the bench
  in a hip thrust), `reachAssist` (the trunk follows a bar that is a few mm out of reach between keyframes),
  never-through-the-floor for free feet, and an ankle-range clamp for feet in the air.
- **Renderer-independent scene.** `SceneBuilder` emits flat paths with an abstract `Ink` and a lightness
  `shade`; `MotionPalette` maps inks to colours from `HrColors` (paper, accent fill, light/dark). The same
  scene is drawn by Compose on device and by java.awt in unit tests, so contact sheets reviewed off device
  are exactly what the app draws.
- **Look.** The body is a union of projected ellipsoids (exact silhouettes under orthographic projection)
  and tapered capsules (sphere-swept cones), grouped per body part. Each group is drawn as one union: a
  merged grown-shape fill for the contour, then the fills, so a limb has one clean outline. Muscle bellies
  shape the silhouette (glutes, calves, delts, pecs, lats) and carry the highlight: primary muscles in the
  brand lime with a soft light spot and a darker inner edge, secondary muscles a softer lime-into-body tone,
  resting muscles a faint form light. Far-side limbs are a tone darker; one light gradient spans the whole
  body so groups meet without tonal seams; a seam patch hides the hip joint where the near leg overlaps the
  pelvis; a soft contact shadow grounds the figure.
- **Theme, motion, cost.** Colours come from `HrColors` at draw time (both themes). Reduced motion →
  the spec's most informative still. The clock runs only while `playing`, the host is RESUMED and the canvas
  is on screen; the clock is read only inside the draw lambda, so a frame never recomposes. Thumbnails use
  `still = true`: one cached scene, no frame loop.

## 3. Data format

### 3.1 `assets/motion/exercises.json`

```json
{ "version": 1, "exercises": [
  { "exercise": "Squat tạ đòn", "id": "back_squat",
    "pattern": "squat", "position": "standing", "implement": "barbell",
    "params": { "barPosition": "back", "stanceWidth": 17, "toeOut": 20, "depth": 41, "ecc": 2.0 },
    "primary": ["QUADS", "GLUTES"], "secondary": ["ADDUCTORS"],
    "camera": { "yaw": 28, "pitch": 8 } } ] }
```

| field | required | meaning |
|---|---|---|
| `exercise` | yes | seed exercise `nameVi` (the app's exercise key; a test checks it exists in `SeedData.exercises`) |
| `id` | no | stable animation id (defaults to `exercise`) |
| `pattern` | yes | `MovementPattern` key (below) |
| `position` | no | `standing`, `seated`, `supine`, `prone`, `hanging`, `kneeling`, `bent_over` |
| `implement` | no | `barbell`, `dumbbell`, `cable`, `bodyweight`, `kettlebell`, `machine`, `band` |
| `params` | no | template parameters (numbers in cm / degrees / seconds, or words) |
| `primary`, `secondary` | no | `MuscleRegion` names (the body-map taxonomy); default = template's |
| `camera` | no | `yaw` (0 = side, 90 = front), `pitch` (look-down angle) |

Unknown patterns, positions, implements, muscle names or file versions throw at parse time (a unit test
parses the shipped file, so bad data fails the build, not the app).

Common params for every template: `ecc`, `pause`, `con`, `hold` (tempo, seconds). Defaults follow a
2-0-1 tempo with short turnarounds (eccentric ~2 s, brief pause, concentric ~1 s, hold).

### 3.2 Templates in phase 1 and their parameters

| pattern key (+ position) | template | params (defaults) |
|---|---|---|
| `squat` | back/front barbell, goblet/bodyweight | `barPosition` back/front, `stanceWidth` 17, `toeOut` 20, `depth` 41 (pelvis height at the bottom), `leanBottom` 41/22/30, `gripWidth` |
| `hinge` (standing) | conventional deadlift | `stanceWidth` 13, `toeOut` 8, `gripWidth` 27, `plateRadius` 22.5, `shoulderAhead` 4, `kneeAhead` 3, `kneeHeight` 50 |
| `hinge` + `supine` | hip thrust / bridge | `benchHeight` 40, `plateRadius`, `stanceWidth` 17, `footForward` 41, `leanTop` −84, `gripWidth` 34 |
| `lunge` | forward / walking lunge | `stanceWidth` 11, `stride` 64, `pelvisX` 18, `depth` 52 |
| `horizontal_push` (supine) | bench press | `benchHeight` 44, `gripWidth` 40, `footX` 60, `stanceWidth` 30 |
| `vertical_push` | standing overhead press | `gripWidth` 26, `stanceWidth` 14 |
| `horizontal_pull` (bent_over) | bent-over row | `stanceWidth` 15, `gripWidth` 28, `lean` 58, `kneeBend` 24 |
| `vertical_pull` (hanging) | pull-up | `barHeight` 232, `gripWidth` 36 |
| `core_anti_extension` (prone) | forearm plank (breathing hold) | `footPitch` 72 |
| `isolation_arm` | standing curl | `gripType` supinated/neutral/pronated, `elbowForward` 14, `topBend` 136 |
| `chest_fly` | standing cable fly | `pulleyHeight` 188, `elbowBend` 24, `lean` 14 |
| `plyometric` | burpee | — |

What a template does, using the deadlift as the example: for each bar height on the way up (floor, mid-shin,
knee, mid-thigh) it fixes the bar over midfoot, puts the shoulders slightly ahead of it with straight arms
(`straightArmDrop`) and bisects the trunk angle until the knee sits where it should relative to the bar
(shins against it at the floor, knees back out of its path at the knee pass). Lockout stands tall with the bar
on the thighs. The poses are passed through as `via` poses of one eased step, so the bar path is vertical and
there is no stop at the intermediate poses.

### 3.3 `Pose` drivers (for templates and one-off moves)

Conventions: centimetres and degrees; x = facing direction, y = up (floor at 0), z = the body's right. Limb
drivers use a *lateral* z (positive = outwards) mirrored for the left side, so symmetric poses are written once.

- `pelvis` (world), `lean` (0 upright, +90 prone head-forward, −90 supine), `yaw`, `lumbar`, `thoracic`
  (flexion +), `neck` (chin down +), `scapula` (protraction x, elevation y).
- Limbs: `LimbPose.foot(x, z, yaw, pitch, knee)`, `LimbPose.hand(target, space, equipment, elbow)`,
  `LimbPose.armFk(flex, abd, bend, rot, pronation)`, or FK legs (`ik = false`).
- `equipment` (keyed positions), `pin`, `effort` (0..1, drives the highlight pulse), `reachAssist`.
- Equipment: `BARBELL`, `DUMBBELL`, `BENCH`, `PULLUP_BAR`, `CABLE_STACK`, `CABLE_HANDLE` (cable drawn to its
  linked stack's pulley), `MAT`; mounts `Fixed`, `Keyed` (per-keyframe path), `Anchored` (upper back, front
  rack, hips, either hand, both hands).

## 4. Authoring guide

### 4.1 Adding an exercise that fits an existing template (minutes)

1. Add one entry to `exercises.json` (pattern, position, implement, the 1–3 params that differ, muscles if
   the template defaults are wrong for this variant).
2. Render its sheet on the JVM — no emulator needed:
   `MOTION_SHEETS_DIR=build/motion-sheets MOTION_ONLY=<id> ./gradlew.bat testDebugUnitTest --tests '*MotionSheetsTool*'`
   (`MOTION_BIG=1` adds 760 px stills). The tool prints any joint-limit / reach / floor violation per frame.
3. `./gradlew.bat testDebugUnitTest --tests '*motion*'` — `MotionSpecsTest` checks every shipped entry:
   seed name exists, spec resolves, loop has no seam, every frame within joint limits (120 samples per loop),
   planted feet do not slide, hands stay on the bar, no pops between 60 fps frames, bar over midfoot for
   squat/deadlift, deadlift arms straight, squat reaches depth.
4. Optionally check on device: `adb shell am start -n <pkg>/com.fitviet.app.debug.MotionGalleryActivity --es mode sheet --es id <id> --es theme light`.

### 4.2 Writing a new template (½–1½ days)

- Express the move as 2–5 named keyframes built from **constraints**, not hand-picked numbers: what must be
  where (bar over midfoot, shoulders over hands, back on the bench), what is planted, what is straight. Use the
  helpers in `MotionPatterns` (`hipHeightOver`, `straightArmDrop`, `midShoulder`, bisection over one free
  angle) and let IK do the limbs.
- Use `via` poses instead of extra stopping steps for curved paths (fly arc, deadlift knee pass).
- Keep FK for movements that are rotations about one joint (curl, raises) and IK for anything in contact.
- Tempo through `lowerFirst` / `liftFirst` with `Tempo.from(params, defaults)`.
- Pick `staticPose` = the frame that explains the exercise best at 56 dp (usually the bottom / peak contraction).
- Run the sheets tool and the spec tests until clean; look at the dark and light sheet before committing.

### 4.3 Validator messages, and what they usually mean

| message | usual cause / fix |
|---|---|
| `ARM_R misses its target by N cm` | the trunk is too far from the bar → solve the shoulder position from the bar (see `hingeAt`), or set `reachAssist` |
| `kneeX not over toes` | knee pole does not follow toe-out → pole `(1, 0, tan(toeOut))` |
| `ankleX=… outside` | shin too far forward for a flat foot → more trunk lean, or lift the heel (`pitch`) |
| `hipFlexX=… outside` | crouch too deep for the trunk angle → less lean or higher pelvis |
| `… foot under the floor` | a free foot's target is too low; the solver lifts free feet, so look at grounded/free switches |
| `… pops N cm` | a step's easing starts fast (`OUT`) or a via chain has uneven segments → `IN_OUT`, longer step |

## 5. Scaling to ~1000 exercises (phase 2)

The library is moving to ~900–1000 exercises (free-exercise-db merged with ours) with a movement-pattern axis
and animation-relevant fields (stance/grip width, incline, grip type, body position, implement, laterality).
The format is designed so that most exercises are **derived, not authored**:

1. **Auto-derive an entry from library data.** `pattern` ← movement pattern; `position` ← body position;
   `implement` ← implement; `params.gripWidth/stanceWidth` ← narrow/shoulder/wide mapped to cm;
   `params.incline` ← incline angle; `params.gripType` ← grip; `laterality` ← unilateral/alternating;
   muscles ← the seed's primary/secondary labels through `MuscleRegion.fromLabel` (already used by the body
   map). A generator writes `exercises.json` (or the resolver does it at runtime with JSON only for
   overrides); a test asserts **every library exercise resolves to a spec** (exact template, or a declared
   fallback template for its pattern), so coverage cannot silently regress.
2. **Overrides** only where the data is not enough (an odd camera, a special tempo, a variant the fields do
   not describe).
3. **One-off moves** (olympic lifts, yoga/stretch poses) get raw keyframes: the `Pose` model is already
   complete; phase 2 adds a JSON keyframe schema (`"pattern": "keyframes"`) parsed into the same `MotionSpec`.

Mapping from the library's pattern axis to templates (phase-1 templates in bold, planned in plain):

| library pattern | templates (by position / implement) |
|---|---|
| squat | **squat** (back/front/goblet/bodyweight), split squat, pistol, machine (leg press, hack) |
| hinge | **deadlift** (conv/sumo/RDL/stiff-leg/single-leg via params), **hip thrust/bridge** (supine), back extension (prone), kettlebell swing |
| lunge / single-leg | **lunge** (forward/walking/reverse via `direction`), lateral lunge, step-up |
| horizontal push | **bench** (flat/incline/decline via `incline`, barbell/dumbbell), push-up family, dip, machine press |
| vertical push | **standing press** (barbell/dumbbell), seated press, push press, pike / handstand push-up |
| horizontal pull | **bent row** (barbell/dumbbell/one-arm), seated cable row, chest-supported row, inverted row, face pull |
| vertical pull | **pull-up/chin-up** (`gripType`), lat pulldown (seated), straight-arm pulldown |
| isolation arm | **curl** (standing; seated/preacher/incline via position), triceps pushdown, overhead extension, skull crusher, kickback |
| isolation shoulder | lateral/front raise, rear-delt fly, upright row, shrug |
| isolation leg | leg extension, leg curl (lying/seated/standing), abduction/adduction, cable kickback |
| calf | standing / seated calf raise |
| core anti-extension / flexion / rotation | **plank** (+ side plank, hollow), crunch / sit-up, leg raise (lying/hanging), Russian twist, woodchop, Pallof, dead bug, bird dog, ab wheel |
| carry | farmer / suitcase walk (walk cycle) |
| plyometric / cardio | **burpee**, jumping jack, jump squat, box jump, high knees, mountain climber |
| chest fly | **cable fly** (+ dumbbell fly supine, pec deck seated) |
| olympic | clean, snatch, jerk (keyframes) |
| mobility / stretch | hold template + authored key pose (keyframes) |

**Estimate.** About **55–65 templates** (each with 3–8 parameters) cover ~90–95% of ~1000 exercises; the rest
(~50–100: olympic lifts, yoga/stretch poses, unusual machines) need 1–4 authored keyframes each.
Per-exercise cost: a derived entry costs nothing beyond review of its sheet (~1–3 min, batchable: the sheets
tool renders hundreds per minute); an override ~5 min; a new template ½–1½ days including validation; a
raw-keyframe exercise ~30–60 min. Rough total for phase 2: ~50 template-days + ~2–3 days of review +
~5–8 days of one-offs — so it should be split across several agents by pattern family, each owning a few
templates and their validator cases.

Equipment still to add for full coverage: kettlebell, EZ bar, trap bar, incline/decline bench, adjustable
bench back, machines (simplified silhouettes: leg press, lat pulldown, seated row, pec deck, leg curl/extension),
box, band, rings, GHD, landmine, rope handle.

## 6. Size and performance

- Code: ~2,900 lines of Kotlin in `ui/exercise/motion/` (engine + 12 templates + Compose renderer);
  data 2.4 KB of JSON for 13 entries (~200 bytes per entry; ~150–200 KB for 1000 entries if fully explicit,
  much less if derived). Release APK delta: see PROGRESS.md (measured with `assembleRelease`). Compare: the
  578 bundled drawings weigh 4.58 MB today.
- Scene build (solve + IK + projection + paths): **0.23 ms per frame** on the MuMu emulator (measured in the
  gallery's solo mode, 600 frames).
- Draw: ~110–145 draw ops per figure after merging (contour = one merged path per group, consecutive same-ink
  fills merged, faint form lights deferred, no clipped strokes). On MuMu, the **debug gallery with 12 figures
  animating at once** renders at a median 24 ms per frame (90th pct 46 ms; was 57 ms before the merging pass);
  one figure is ~2 ms. Production will animate one figure at a time (exercise detail / workout player);
  thumbnails are a single cached still. Device profiling switches: `--es off strokes,radials,bands`.
- Allocation: per frame one `Scene` (~150 small objects + path arrays); paths are converted into two
  reusable Compose `Path`s; the body gradient's brush is built once per frame (small brush cache).

## 7. Honest self-assessment

What is good:

- One system and one style for every exercise, in both themes, with real interpolated motion and correct
  biomechanics by construction: bar vertical over midfoot in the squat and deadlift, neutral spine in hinges,
  knees tracking the toes, full range of motion, planted contacts, no impossible joint angles — all enforced
  by tests on every frame, not eyeballed.
- Target muscles lit in the brand accent while they work (primary vs secondary), mapped to the same
  `MuscleRegion` taxonomy as the body map, which no source in the current media can do.
- Cheap: no assets per exercise, ~0.2 ms build per frame, one still for thumbnails.

Where it falls short of the best apps (Fitbod, Muscle & Motion, Jefit's 3D renders, Apple Fitness+ video):

- **Anatomical richness.** The figure is a smooth stylised mannequin, not a sculpted body. Next to the
  Everkinetic line art it reads cleaner and moves, but it has less anatomical detail (see
  `before-after-dark.png`). Top apps use pre-rendered 3D (skin, lighting, cloth) or video; we will not reach
  that look with vector shapes, but we can close much of the gap (below).
- **Silhouette smoothness.** Unions of ellipses still show small bumps at some angles (back, hips in a
  3/4 view) and the joints are simplified (knee is a sphere, hands are mittens, feet are shoe shapes).
- **Barbell occlusion.** In side views the near plate covers part of the body (true to life, but less
  readable); cameras were tuned per exercise (e.g. bench seen from the head side) to limit it.
- **Hands and grips** are generic; no finger poses; the bar does not visibly sit in the palm.

Verdict: the motion and biomechanics are at a top-app level; the static look is "clean premium
illustration", a clear step up in consistency and motion over today's media, below 3D-rendered apps in
anatomical detail. Recommended before rollout: one dedicated art pass (smoother torso via more, smaller
blended shapes; proper hands/feet; subtle muscle striation on highlights; optional athletic clothing tone
to break up the grey), then phase 2 by pattern family.

## 8. Risks

- Art polish is the long pole: the engine and data scale well, but each new equipment type and body
  position needs a look check in both themes.
- Painter's-algorithm depth sorting per body part can mis-order crossing limbs in unusual poses (yoga,
  olympic catches); the spec tests do not catch draw-order mistakes — sheet review does.
- Performance on low-end devices is unmeasured (only MuMu). If needed, render the loop into a bitmap
  cache off the main thread (the scene is renderer-independent, so this is a renderer swap).
- The plan's 1000-exercise mapping depends on the library's pattern/param fields being reliable; a wrong
  field yields a wrong-but-valid animation, so the review step must stay.
