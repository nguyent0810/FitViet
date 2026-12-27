# Exercise motion system (phase 1: prototype + quality gate; phase 2: whole catalog — see §9; wired into every screen — see §10)

Branch `r2-motion-proto`, 2026-12-27. Code: `app/src/main/java/com/fitviet/app/ui/exercise/motion/`.
Data: `app/src/main/assets/motion/specs/<group>.json` (phase 1: `exercises.json`, now split). Gallery (debug only):
`app/src/debug/java/com/fitviet/app/debug/MotionGalleryActivity.kt`. Contact sheets: `docs/ui/r2-motion-proto/`.

## 1. Why

Exercise media today comes from three sources in three styles: Everkinetic line art (2 frames, crossfaded),
66 wger stills (mixed styles) and 154 drawings from our own figure generator (2 frames, some bad poses). The
"clip" is a 2-frame crossfade. Phase 1 replaces this, for 12 representative exercises, with one code-driven
system: a stylised mannequin animated from skeleton keyframes at 60 fps, equipment in the same style, target
muscles lit in the theme accent. Nothing in production uses it yet; no existing media was touched.

## 2. Architecture

```
exercises.json ──MotionLibraryJson──▶ MotionEntry(catalogKey, nameVi, PatternRequest)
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
`MotionLibrary.runtimeFor(context, catalogKey)` (keyed by `ExerciseEntity.catalogKey`, the library's
stable slug). Everything else is internal detail of a deep module.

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
- **Look** (see §2b, pass 3, for the current construction). Each body chain (trunk with neck, head, each
  arm, each leg) is built from analytic swept sections (`Sweep`, `BodySweep.kt`): elliptical cross-sections
  along the bones whose exact projected width gives a smooth outline from any camera angle, with the anatomy
  in the sections and matching joint radii so the parts of a chain union into one continuous silhouette.
  Each group is drawn as one union: a merged grown-shape fill for the contour, then the fills, then a lit
  copy of every part for two-tone shading. Target muscles are tapered belly shapes clipped to the chain's
  own outline: primary muscles in the brand lime with a soft glow and a darker edge, secondary muscles a
  softer lime-into-body tone. Far-side limbs are a tone darker; one light gradient spans the whole body so
  groups meet without tonal seams; a soft contact shadow grounds the figure.
- **Theme, motion, cost.** Colours come from `HrColors` at draw time (both themes). Reduced motion →
  the spec's most informative still. The clock runs only while `playing`, the host is RESUMED and the canvas
  is on screen; the clock is read only inside the draw lambda, so a frame never recomposes. Thumbnails use
  `still = true`: one cached scene, no frame loop.

## 2b. Art pass: style A/B and the decision

After review the first look ("flat grey mannequin, pasted ellipses, plates hiding the body") was reworked.
Two candidates were built on the same scene code (`MotionStyle`) and compared on squat, bench and pull-up
in both themes: `docs/ui/r2-motion-proto/style-ab.png`.

- **A · refined solid** (chosen, the default): two-tone cel shading done without clipping (every shape
  gets a smaller copy shifted towards the light, drawn in the lit tone over the shadow tone), a dark contour
  plus a translucent light rim outside it so the figure separates from the dark card, broader shoulders and
  a tapered waist, bulkier forearms and calves, closed fists (palm + knuckle bar across the grip axis), shoes
  with heel, instep and sole. Muscles are tapered belly shapes (teardrop towards the insertion, spindle for
  the biceps) inside their ellipsoid, lime with a soft glow; parts of the same limb in front of a lit belly
  are redrawn over it (forearm over biceps at the top of a curl).
- **B · premium line**: monoline contour over a near-background fill, accent-filled muscles, faint
  anatomical lines. Elegant in the light theme (close to refined Everkinetic), but in the dark theme the
  body nearly disappears into the card, the muscles float, and the contour exposes the segment
  construction (where limbs join the torso) more than A does.

Why A: it reads at 56 dp and at full size in both themes, it has volume (B is flat), the rim keeps the
silhouette clear on dark, and the muscle highlights sit *on* a body instead of floating in outline.

Composition rules applied to both: near-side plates that sit in front of the body become a see-through
"ghost" (faint fill + edges) so the torso stays readable; equipment tones sit a step closer to the card than
the body; rig posts, cable towers, pulleys, cables and the mat are scenery that framing ignores (they may
run off the card), so the figure and the essential equipment fill the cell; framing padding 4%; a soft
contact shadow.

### Pass 3 · from mannequin to athletic figure (current)

Review of pass 2: composition good, but the figure still read as a wooden artist's mannequin (spherical
knee/ankle joints, segmented limbs, mitten fists, egg head). Pass 3 rebuilt the body drawing; templates,
solver, specs and equipment are unchanged. Comparison of every exercise's still, both themes:
`docs/ui/r2-motion-proto/pass3-compare.png`.

- **Seamless body (`Sweep`).** A body part is a chain of elliptical cross-sections (centre, front/side axes,
  semi-axes, an offset of the section's middle) swept along the bone. For the screen-space axis at each
  section the projected half-width on either side is exact for an ellipse
  (`√((rf·f·n)² + (rs·s·n)²) ± offset`), so a biceps bulges forward, a calf backwards, the chest and glutes
  show in side view and the V-taper in front view, whatever the camera. The outline is Catmull-Rom cubics
  through the section edges with half-ellipse caps whose tangents continue the sides. Joint ends are
  circular sections of a shared radius (`ELBOW_R`, `KNEE_R` …) capped by a semicircle on the joint, so two
  parts union into a circular arc outside the bend and a crease inside: no joint spheres, no Path.op, no
  per-frame boolean geometry (the union is the non-zero fill, the contour is the merged grown copies).
- **Anatomy in the sections.** Trunk and neck are one sweep from the crotch to under the jaw through the
  pelvis, lumbar and chest frames: glutes, a natural waist, ribs widening into lats and chest, the shoulder
  line and the trapezius slope into the neck. Arm: deltoid dome (its size follows arm elevation, so a raised
  arm has no lump in the armpit), a pinch at the deltoid insertion, biceps/triceps belly, forearm swell,
  slim wrist. Leg: full upper thigh, quads teardrop above the knee, straight shin with the calf at the back,
  slim Achilles.
- **Head.** One chin-to-crown sweep (jaw tapering forward into the chin, cheekbones, widest cranium, crown),
  a minimal nose, and short hair drawn exactly: the hair is the part of a slightly larger ellipsoid behind a
  hairline plane; the plane's central section projects to an ellipse tangent to the hair silhouette, so the
  visible hair is a crescent (face towards us) or the cap-side half plus that ellipse's bulge (back towards
  us), with a gentle arc kept when the plane is seen edge-on. No face features.
- **Hands and feet.** A fist when the hand is within 4.5 cm of a grip (bar, dumbbell, handle): back of the
  hand to the knuckles, the fingers rolled round the grip axis, the thumb closing from the medial side. A
  flat hand on the floor when the hand is low and free (push-up, plank, burpee): heel of the palm under the
  wrist, fingers forward along the floor, thumb splayed. Otherwise a relaxed open hand. Trainers: heel
  counter, collar, instep, toe spring, and a darker sole as overlay layers over the leg.
- **Limb roots.** A limb drawn in front of the trunk would show its contour across the hip or shoulder. Its
  root part's contour now fades in along the bone (alpha ramp) and the root joins the trunk's contour pass
  instead, so the silhouette keeps its edge where the thigh or deltoid stands out past the trunk and there
  is no seam inside. Legs sort against the trunk by the hip joint (`LEG_DEPTH_BIAS`), not the trunk's mean
  depth, which a pitched camera brings "nearer" than the thighs.
- **Shading.** Base tone for all skin parts, then every part's lit copy (shrunk, shifted to the light), so
  the light falls continuously across the joints; the whole-body gradient is kept. Overlays (hair, shoe,
  sole) are drawn whole on top. Muscle highlights are clipped to the chain's skin, fade out when the
  muscle faces away, and get a thin darker edge (primary) so they sit on the smooth body; a part of the same
  chain well in front of a lit muscle is redrawn over it with its contour faded at its own joint.
- **Renderers.** Gradient alphas now multiply the ink's own alpha (the translucent rim keeps its alpha under
  a fade); the Compose renderer opens one clip block for consecutive ops sharing a clip. API additions only
  (`Sweep`, `Section`, `Shapes.conic`); `SceneBuilder`, `Scene`, `Op` and `MotionRuntime` are unchanged
  for callers.
- **Review tool.** `MotionTurntableTool` renders one exercise's still from seven camera yaws (both themes)
  to check anatomy from every side.

## 3. Data format

### 3.1 `assets/motion/exercises.json`

```json
{ "version": 1, "exercises": [
  { "key": "barbell-squat", "nameVi": "Squat tạ đòn", "id": "back_squat",
    "pattern": "squat", "position": "standing", "implement": "barbell",
    "params": { "barPosition": "back", "stanceWidth": 17, "toeOut": 20, "depth": 41, "ecc": 2.0 },
    "primary": ["QUADS", "GLUTES"], "secondary": ["ADDUCTORS"],
    "camera": { "yaw": 28, "pitch": 8 } } ] }
```

| field | required | meaning |
|---|---|---|
| `key` | yes | the exercise's `catalogKey` (assets/exercises/catalog.json); a test checks it exists, that `nameVi` matches, and that `pattern` and `position` agree with the catalog row |
| `nameVi` | no | for humans and the debug gallery |
| `id` | no | stable animation id (defaults to `exercise`) |
| `pattern` | yes | lower-case name of the library's `domain.MovementPattern` (ExerciseTaxonomy.kt); phase 1 has templates for 12 of the 24 patterns, see §5 |
| `position` | no | lower-case `domain.BodyPosition` (`standing`, `bent_over`, `seated`, `supine`, `prone`, `side_lying`, `kneeling`, `half_kneeling`, `quadruped`, `plank`, `hanging`, `support`, `inverted`, `lunge_stance`) |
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
| `core_anti_extension` (plank) | forearm plank (breathing hold) | `footPitch` 72 |
| `arm_curl` | standing curl | `gripType` supinated/neutral/pronated, `elbowForward` 14, `topBend` 136 |
| `chest_fly` | standing cable fly | `pulleyHeight` 188, `elbowBend` 24, `lean` 14 |
| `cardio`, `plyometric` | burpee (the only conditioning template so far) | — |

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

1. Add one entry to `exercises.json` keyed by the row's `catalogKey` (pattern, position, implement, the 1–3 params that differ, muscles if
   the template defaults are wrong for this variant).
2. Render its sheet on the JVM — no emulator needed:
   `MOTION_SHEETS_DIR=build/motion-sheets MOTION_ONLY=<id> ./gradlew.bat testDebugUnitTest --tests '*MotionSheetsTool*'`
   (`MOTION_BIG=1` adds 760 px stills). The tool prints any joint-limit / reach / floor violation per frame.
3. `./gradlew.bat testDebugUnitTest --tests '*motion*'` — `MotionSpecsTest` checks every shipped entry:
   catalog key exists with the same name, pattern and position, spec resolves, loop has no seam, every frame within joint limits (120 samples per loop),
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

## 5. Scaling to the 973-exercise catalog (phase 2)

Master now carries the expanded library (973 exercises = 373 bases + 600 variants, schema v30). Every row has
`catalogKey`, `movementPattern` (24 values, `domain/ExerciseTaxonomy.kt`), `bodyPosition`, `equipmentCodes`
(43 types), `laterality`, grip type/width, stance, `inclineDeg` and `familyKey`. The motion data is keyed by
`catalogKey` and its pattern/position keys are the taxonomy's names, so most entries can be **derived, not
authored**:

1. **Resolve from the row.** pattern ← `movementPattern`; position ← `bodyPosition`; implement ← the main
   `equipmentCodes` entry; `gripWidth` NARROW/SHOULDER/WIDE → 18/26/40 cm lateral; `stanceWidth`
   HIP/SHOULDER/WIDE → 11/17/26 cm, SPLIT/STAGGERED → lunge-stance feet; `gripType` → forearm pronation;
   `inclineDeg` → bench back angle and trunk lean; `laterality` UNILATERAL/ALTERNATING → one-side / alternate
   reps; muscles ← the row's primary/secondary labels via `MuscleRegion.fromLabel` (already used by the body
   map).
2. **Families share one entry.** A variant inherits its family base's entry (`familyKey`) and only its
   differing fields change the parameters, so the 600 variants cost ~nothing once their bases are done.
3. **Overrides** in `exercises.json` only where the data is not enough (an odd camera, a tempo, a quirk).
4. **One-off moves** (olympic lifts, mobility/stretch poses) get raw keyframes: the `Pose` model is already
   complete; phase 2 adds a JSON keyframe schema (`"pattern": "keyframes"`) parsed into the same `MotionSpec`.
5. **Coverage test.** A unit test walks `ExerciseCatalog.seedRows(...)` and asserts every row resolves to a
   spec (exact template, or a declared fallback for its pattern + position) and passes the joint-limit /
   contact / smoothness checks — coverage cannot silently regress. Phase 1 already asserts that its 13
   entries' keys, names, patterns and positions agree with the catalog.

### 5.1 Coverage of the 973 today and per template

Counts from `catalog.json` (pattern × position buckets):

| taxonomy pattern | rows | phase-1 template | rows in a covered bucket | of which equipment already drawn | planned templates (positions) |
|---|---:|---|---:|---:|---|
| MOBILITY | 101 | — | 0 | 0 | hold + authored key pose (standing 33, seated 17, supine 14, side-lying 8, quadruped 7…) |
| HINGE | 76 | deadlift, hip thrust | 59 | 35 | + back extension (prone 11), KB swing, good morning, single-leg RDL via params |
| SHOULDER_ISOLATION | 67 | — | 0 | 0 | raise (standing 48: lateral/front/rear via params), prone raise (8), shrug, upright row |
| HORIZONTAL_PUSH | 62 | bench | 29 | 20 | push-up (plank 21), seated machine press (5), standing cable press (5), dips |
| VERTICAL_PULL | 52 | pull-up | 29 | 21 | lat pulldown (seated 8), supine/kneeling variants (10) |
| VERTICAL_PUSH | 51 | standing press | 20 | 9 | seated press (12), dip / support (12), pike/handstand |
| ARM_CURL | 50 | standing curl | 29 | 22 | seated/preacher/incline curl (11), supine (7) |
| HORIZONTAL_PULL | 48 | bent row | 17 | 9 | seated cable/machine row (11), standing cable row (7), inverted row (supine 5) |
| OLYMPIC | 46 | — | 0 | 0 | clean, snatch, jerk families (keyframe-heavy templates with params) |
| SQUAT | 45 | squat | 39 | 22 | + machine squat (seated 6: leg press/hack), split squat |
| LUNGE | 44 | lunge | 43 | 24 | + lateral lunge, step-up (box) via params |
| CORE_FLEXION | 44 | — | 0 | 0 | crunch / sit-up (supine 26), hanging leg raise (5), cable crunch |
| ARM_EXTENSION | 41 | — | 0 | 0 | pushdown/overhead (standing 15), skull crusher (supine 13), kickback (bent-over 4) |
| CARDIO | 41 | burpee | 1 | 1 | jumping jack, high knees, rope, machines (bike/rower/treadmill silhouettes) |
| LEG_ISOLATION | 40 | — | 0 | 0 | leg extension/curl machines (seated 9, standing 12), quadruped kickback (5), side-lying (5) |
| PLYOMETRIC | 36 | — | 0 | 0 | jump squat, box jump, broad jump, bounds (standing 27) |
| CORE_ANTI_EXTENSION | 22 | plank | 12 | 10 | ab wheel, dead bug, body saw |
| GRIP | 20 | — | 0 | 0 | wrist curl (seated 7), hangs/holds (standing 8) |
| CHEST_FLY | 18 | cable fly | 7 | 6 | dumbbell fly (supine 8), pec deck |
| CORE_LATERAL | 18 | — | 0 | 0 | side plank (side-lying 10), side bend (standing 7) |
| CALF | 15 | — | 0 | 0 | standing (9) / seated (5) calf raise |
| CORE_ROTATION | 14 | — | 0 | 0 | Russian twist, woodchop (standing 8) |
| CARRY | 13 | — | 0 | 0 | walk cycle with implement (13) |
| CORE_ANTI_ROTATION | 9 | — | 0 | 0 | Pallof press, bird dog |
| **total** | **973** | **12 templates** | **284 (29%)** | **178 (18%)** | |

"Rows in a covered bucket" = the template exists for that pattern + position; "equipment already drawn" =
also only barbell/dumbbell/cable/bench/rack/pull-up bar/bodyweight. The gap inside covered buckets is mostly
equipment (kettlebell 53 rows, machines 58, bands 47, boxes 37, Smith 21, EZ/trap bar 14) and variant
parameters (sumo/RDL/front-foot-elevated…), not new templates.

**Estimate.** Adding ~10 equipment kinds (kettlebell, EZ/trap bar, band, box, Smith, landmine, ~6 simplified
machine silhouettes) lifts the phase-1 buckets from 178 to ~270 rows. About **35 more templates** (≈48 in
total) reach **~830 rows (~85%)**; the last ~140 (mobility poses, olympic lifts, odd implements) need a
hold/keyframe template plus 1–4 authored poses each. Per-exercise cost: a derived variant ≈ 0 (review its
sheet in a batch: the JVM sheets tool renders hundreds per minute, ~1 min of human/agent review each); an
override ~5 min; a new template ½–1½ days including validation; a raw-keyframe exercise ~30–60 min. Rough
total: ~35–45 template-days + ~4–6 days of one-off poses + ~2–3 days of sheet review — best split across
agents by pattern family, each owning its templates and validator cases.

## 6. Size and performance

- Code: ~2,900 lines of Kotlin in `ui/exercise/motion/` (engine + 12 templates + Compose renderer);
  data 2.4 KB of JSON for 13 entries (~200 bytes per entry; ~150–200 KB for 1000 entries if fully explicit,
  much less if derived). Release APK after merging master (incl. the library expansion): 11.96 MB unsigned;
  the motion code's own share was not isolated (it is code only, no assets beyond the JSON; tens of KB after R8).
  Compare: the 578 bundled drawings weigh 4.58 MB today, all of which the system can eventually replace.
- (Numbers below are from the first build; pass 3 figures — 58–106 ops, 0.51 ms build, ~3 ms per figure — are in §7.)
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

- **Anatomical richness.** After pass 3 (§2b) the figure reads as a smooth, athletic human illustration:
  continuous limbs without visible joints, chest/lat taper and waist, glutes, deltoids and calves in the
  silhouette, a head with short hair, fists that wrap the grip, flat hands on the floor and trainers. It is
  still a stylised, faceless figure with simple two-tone shading: next to the Everkinetic line art it wins
  on motion, consistency, readability at small sizes and muscle highlighting, but the line art keeps finer
  detail (muscle striation, faces, separate fingers). Pre-rendered 3D apps remain ahead on realism and
  lighting.
- **Remaining tells.** The pecs in a front view read as two lime ovals rather than one fan-shaped muscle; the
  hairline is a single smooth curve; the shading is cel (two tones), not soft; fingers are a mass, not
  separate; a near limb crossing its own chain (forearm over biceps, shin over thigh seen end-on) can show a
  faint occlusion edge near the joint.
- **Small figures in some cells.** Moves that travel (burpee) or reach high (pull-up, overhead press) are
  framed over the whole loop, so in a landscape card the figure is narrower than in the old stills.

Verdict: motion and biomechanics are at top-app level; the look is now a sleek, consistent illustration
style that no longer reads as a mannequin, in both themes. It is not photoreal; next steps would be a soft
shading mode (gradient along each part's section normal instead of the lit copy), per-muscle fan shapes for
pecs/lats, and per-move camera framing (follow-cam for travelling moves).

Perf after pass 3 (same-session A/B on MuMu, debug gallery grid with every figure animating, final builds,
three runs per theme, no screen recording): pass 3 median per run 24/29/31/48/57/69 ms, pass 2
32/38/38/42/42/65 ms — the shared emulator was busy during some runs; the quiet runs give pass 3 24–31 ms vs
pass 2 32–42 ms, i.e. no regression and likely a little faster (~2.5 ms per figure). Draw ops per figure fell
from ~110–145 to 58–106 (sweeps replace many ellipsoids; muscle highlights add 10–30 clipped ops). Scene
build 0.51 ms per frame (solo mode, back squat).

## 8. Risks

- Art polish is the long pole: the engine and data scale well, but each new equipment type and body
  position needs a look check in both themes.
- Painter's-algorithm depth sorting per body part can mis-order crossing limbs in unusual poses (yoga,
  olympic catches); the spec tests do not catch draw-order mistakes — sheet review does.
- Performance on low-end devices is unmeasured (only MuMu). If needed, render the loop into a bitmap
  cache off the main thread (the scene is renderer-independent, so this is a renderer swap).
- The plan's 1000-exercise mapping depends on the library's pattern/param fields being reliable; a wrong
  field yields a wrong-but-valid animation, so the review step must stay.


## 9. Phase 2: every catalog exercise animated (branch `r2-motion-phase2`, 2026-12-27)

**Result: 975 / 975 catalog exercises resolve to an animation that passes the per-frame gate** (13 explicit
entries, 962 derived from catalog fields; the `unsupported` lists are empty). Group contact sheets:
`docs/ui/r2-motion-phase2/<pattern>[-n].png` (3 key frames per exercise, dark theme, every page reviewed).

### 9.1 Structure (supersedes §3.1 file layout)

- **Spec files per group** in `assets/motion/specs/`: `lower` (SQUAT, LUNGE, CALF), `hinge` (HINGE,
  LEG_ISOLATION), `push`, `pull`, `arms` (ARM_CURL, ARM_EXTENSION, SHOULDER_ISOLATION, GRIP), `core` (5 CORE_* +
  CARRY), `conditioning` (PLYOMETRIC, OLYMPIC, CARDIO), `mobility`. `MotionLibraryJson.merge` loads them all; a
  catalogKey defined twice (in one file or across files) is an error. Each file has an `unsupported` list
  (`{key, reason}`) — the coverage test requires every key on it to really fail to resolve, so it can only shrink.
  New entry fields: `equipment` (row's full equipment list), params may carry `variant`.
- **Templates: one file per family** — `PatternsLower/Hinge/Push/Pull/Arms/Core/Conditioning/Olympic/Mobility.kt`,
  shared helpers in `TemplateKit.kt` (mirroring, `alternate()` for alternating reps, `breathingSequence()` for
  holds, `gripZ` / `stanceZ` / `pronationOf` from row words, `sideOf`). `MotionPatterns.build` dispatches by
  pattern; each family's `variantOf(row)` maps a catalog row to a template variant with keyword rules on its
  catalogKey (then familyKey). Templates are strict: a request they can't animate correctly throws → unsupported.
- **Derivation** (`MotionDerivation.resolve(row, explicit)`), runtime entry `MotionLibrary.runtimeFor(context,
  exercise: ExerciseEntity)`: pattern ← `movementPattern`, position ← `bodyPosition`, implement ← main
  equipment code (`Implement` mirrors `EquipmentType`), `equipment` ← all codes, generic params `grip`
  (narrow/shoulder/wide), `gripType`, `stance`, `incline`, `side` (one/alternate from laterality), `variant`
  from the family rules, muscles from the row labels (`MuscleMapCalculator.exerciseRegions`). A variant whose
  family base has an explicit entry inherits its params/camera/muscles, but its own distinguishing fields win
  (non-default grip/stance/incline/side, implement, body position). Explicit own entry wins over everything.
- **Pose / solver extensions**: `roll` (whole-body roll about the trunk axis: side planks, side-lying),
  spine `twist` and `sideBend` (split 40/60 lumbar/thoracic; limits ±50° / ±40°), anchors `FOOT_R/L`, `FEET`,
  `CHEST`, `HEAD`, `SEAT`; foot-held equipment is placed after leg IK.
- **Equipment geometry** (`EquipmentGeometry.kt`, drawn through a small `EquipmentPainter` hook in
  SceneBuilder, same primitives/style): kettlebell (hanging or racked), EZ bar, trap bar, stick, Smith rails,
  power rack, landmine (pivot → linked sleeve end), band, box, dip bars, rings, suspension straps, medicine and
  stability balls, plate (3 orientations), sled, stationary bike (crank arms follow the feet), rower (seat
  follows the pelvis), treadmill (belt top = floor, can incline), foam roller, ab wheel, hyper bench / GHD,
  machine seat (+ back pad at any angle), machine frame, machine pad / roller on a lever, leg-press sled, rope
  (sagging, multi-point), sandbag, wall, marker; incline / decline / upright bench via `EquipmentItem.angle`.
  `EquipmentDims` exports bike/rower/kettlebell dimensions for templates.

### 9.2 Quality gate over the whole catalog

`MotionCoverageTest`: every row animated or documented unsupported; unsupported lists honest; explicit keys are
catalog keys; duplicate keys fail; **joint limits, reach/contact, floor at 24 samples per loop and loop seam +
60 fps smoothness (pop detection) for all 975 rows**; derivation/family-inheritance unit cases. Writes
`app/build/reports/motion-coverage.txt` (per-pattern table + variant per exercise). The 13 phase-1 specs keep
their stricter checks in `MotionSpecsTest` (120 samples, bar over midfoot, planted feet, hands on bar).
All motion tests: ~20 s wall including compile (the coverage class itself runs in a few seconds).
Tools (env-gated, not checks): `MotionGroupSheetsTool` (`MOTION_GROUP_SHEETS_DIR` — absolute path, tests run in
`app/`; `MOTION_GROUPS`, `MOTION_THEME=light`), `MotionSheetsTool` (`MOTION_ONLY=<catalogKey>` now works for
any row), `MotionEquipmentSheetTool`, `MotionUnsupportedTool` (`MOTION_WRITE_UNSUPPORTED=1`, rewrites the lists).
The motion assets and catalog are Gradle test inputs, so editing only JSON re-runs the tests.

### 9.3 Coverage per pattern

| pattern | rows | animated | | pattern | rows | animated |
|---|---:|---:|---|---|---:|---:|
| SQUAT | 45 | 45 | | ARM_CURL | 50 | 50 |
| HINGE | 77 | 77 | | ARM_EXTENSION | 41 | 41 |
| LUNGE | 44 | 44 | | SHOULDER_ISOLATION | 67 | 67 |
| CALF | 15 | 15 | | GRIP | 20 | 20 |
| LEG_ISOLATION | 40 | 40 | | CORE_ANTI_EXTENSION | 22 | 22 |
| HORIZONTAL_PUSH | 63 | 63 | | CORE_ANTI_ROTATION | 9 | 9 |
| VERTICAL_PUSH | 51 | 51 | | CORE_LATERAL | 18 | 18 |
| CHEST_FLY | 18 | 18 | | CORE_FLEXION | 44 | 44 |
| HORIZONTAL_PULL | 48 | 48 | | CORE_ROTATION | 14 | 14 |
| VERTICAL_PULL | 52 | 52 | | CARRY | 13 | 13 |
| PLYOMETRIC | 36 | 36 | | OLYMPIC | 46 | 46 |
| CARDIO | 41 | 41 | | MOBILITY | 101 | 101 |

~330 template variants in total (each family's `variantOf` lists them; the coverage report shows the variant
chosen for every exercise).

### 9.4 Honest weak list (valid on every frame, but approximate or hard to read)

- **Equipment stand-ins**: tire flip (tire = upright disc, never flips), sledgehammer (rope + ball, no tire),
  log (capsule), rickshaw (trap bar), yoke (barbell), captain's chair (dip bars, no back pad), recumbent / outdoor
  bike (upright bike drawing), stair climber / step mill / elliptical (treadmill frame), machines generic (seat +
  tower + lever pads), Jefferson squat bar (two landmine halves), weighted push-up (sandbag on the back).
- **Missing joints**: no wrist flexion (wrist curls, finger curls, deviations, wrist roller, wrist circles rock the
  forearm), no neck side-bend (neck stretch uses a small trunk bend), feet can't roll onto their edges (side
  planks, side-lying).
- **Travel done in place**: carries and sled work walk on the spot (stance foot slides), band walks, bear crawl,
  shuttle run (never turns), broad/lateral jumps walk back.
- **Read poorly**: side-lying foam rolling (IT band, lats, peroneals look like a plank), side-lying lateral raise /
  external rotation, clamshell (needs a top-down camera), pigeon (folded forward), dive-bomber push-up (barely
  arches), push-up to side plank (rolls ~45°), archer / spiderman / commando lateral shifts, shrugs (small at
  thumbnail size), L-sit (hips low on the bars), KB halo (bell behind the head), jump rope (V through a point).
- **Simplified sequences**: Turkish get-up (no windmill pause), man maker / devil press (no push-up), kipping,
  muscle-up turnover, rope climb (tucked legs), olympic catches fairly shallow, kettlebells always racked in
  swings/cleans (bottoms-up looks like a normal clean), jumps slightly floaty (smooth easing for the 60 fps gate).
- **Bands round the legs are not drawn** (banded bridge / clamshell / fire hydrant / abduction).
- Muscle highlights come from the catalog's labels, so they are only as good as those labels.

## 10. Wired into the app: the single source of exercise visuals (branch `r2-motion-wire`, 2026-12-27)

The engine now draws every exercise image in production; the 578 bundled drawings (`ek_` / `wger_` / `gen_`,
`res/drawable-nodpi`, ~6 MB) and their credits list are gone. Wiring lives in `ui/exercise/ExerciseMedia.kt`
(lists, workout) and `ui/exercise/ExerciseHeroPlayer.kt` (detail hero); no engine file changed behaviour.

| Surface | What it shows |
|---|---|
| Library (all exercises, muscle-group screens, handbook), exercise picker, program search results, monthly-plan day rows, workout preview cards, skills screens, detail "alternatives" | **Still** (`ExerciseThumbnail` / `ExerciseMediaBox(animate = false)`): the spec's `staticPose` |
| Exercise detail | **Hero player** (`ExerciseHeroPlayer`): loop, play/pause, 0.5× / 1×, camera Side · 3/4 · Front, muscle legend |
| Live workout (straight sets, superset) | **Animated** figure of the current exercise (`ExerciseMediaBox(animate = true)`) |
| Custom exercise | derived like a catalog row when it carries a movement pattern; otherwise `ExercisePlaceholder` |

- **Resolution** (`ExerciseMotion`): `MotionLibrary.runtimeFor(context, ExerciseEntity)` for every row (explicit
  entry → family → derived). A custom row has no catalogKey, so it gets a synthetic one (`custom:<uuid>:<updatedAt>`)
  and goes through the same derivation; today's custom form records no movement pattern, so customs show the
  placeholder. Results (hits and misses) are memoised per key; any exception → placeholder, never a crash.
  Resolving runs on `Dispatchers.Default` the first time an exercise is seen.
- **Stills: render once, cache bitmaps.** A still is rendered off the main thread into an `ImageBitmap`
  (`CanvasDrawScope` on a bitmap canvas, the same `drawMotionScene` the live canvas uses) with a *private*
  `MotionRuntime` built from the shared spec (engine caches such as `MotionClip.solvedKeys` are not thread-safe, so the
  shared runtime stays main-thread only). Cache: a byte-bounded `LruCache` keyed by (exercise key, width px,
  height px, theme = isLight + paper + accent ARGB), 1/10 of the heap clamped to 4–32 MB (~200 thumbnails at 64 dp ×
  3x), at most two renders in flight, trimmed on `onTrimMemory`. Fixed-size thumbnails know their pixel size on the
  first composition, so a row scrolling back in is a synchronous cache hit (no placeholder flash); fill-width cards
  remember their last measured size per exercise for the same effect. Scrolling the 975-row list therefore draws
  bitmaps only: no scene builds or path rasterising on the UI thread.
- **Animated canvas** (`ExerciseMotionCanvas`): the runtime for the chosen camera is prepared on `Dispatchers.Default`
  (still + 40-sample loop framing forced there), then used on the main thread only. The loop framing is used for
  the still too, so pressing play never makes the figure jump. The clock (`withFrameNanos`) runs only while
  playing, the host is RESUMED (`repeatOnLifecycle`) and the canvas has on-screen bounds (`boundsInWindow`); the
  clock is read only in the draw lambda. Pause freezes on the current frame. In the workout the figure stops during
  rest (straight: `!isResting`; superset: only the active half animates, both are stills while resting).
- **Hero controls**: camera presets are yaw 0 / 35 / 90 (`MotionAngle`); the preset nearest the authored camera is
  selected first and renders the authored yaw exactly. Reduced motion starts paused on the still; the user's play
  button still works. The legend swatches are `MotionPalette` colours for `MUSCLE_PRIMARY` (= `AccentFill`) and
  `MUSCLE_SECONDARY`. Thumbnail → hero uses `hrSharedBounds` (container transform) on both ends.
- **Perf (MuMu, `benchmark` build = release R8 config, 975-row "Tất cả bài tập" list, 20 flings down + 10 up, fresh
  process, `dumpsys gfxinfo`)**: MuMu's GPU completion pacing swings between runs (the same baseline APK measured
  27 % and 22 % legacy-janky in quiet runs, and ~19 ms/frame swap→complete in a busy run), so the UI-side stage times
  are the stable comparison. Same-session back-to-back: **before** 21.5 % legacy janky (p90 19 ms), **after**
  0.1 % (p90 5 ms); new-style "Janky frames" 0 % for both. Frame stages (last 120 frames, p50/p90): UI thread
  1.47/2.35 ms before vs 1.03–1.15/1.64–1.75 ms after; RenderThread issue 0.64/1.15 vs 0.53/0.80 ms.
- **Size**: release APK (unsigned, R8) **11.96 MB → 7.55 MB**.
- **Credits**: the media-credits model, screen section and `assets/credits/exercise_media.json` are removed; the
  screen keeps the "Hình minh hoạ bài tập" section with one line (vi + en) saying the animations are FitViet's own,
  drawn in code by its motion engine. free-exercise-db (text, Unlicense), USDA, skill-tree sources and fonts stay.
  `ContentCreditsTest` checks no exercise drawings ship and every file a credits asset names exists;
  `ExerciseMotionWiringTest` checks every seeded row resolves through the production path. `tools/exercise-media/`
  scripts that wrote into `app/` now exit with a "retired" message.

## 11. Polish after wiring (branch `r2-motion-polish`, 2026-12-27)

Follow-ups to §10. No engine file changed (body rendering, templates, specs and equipment geometry are untouched);
everything lives in the app's wiring (`ui/exercise/`) and the custom-exercise domain code. Schema stays v30.

- **Custom exercises animate.** The create / edit form has an optional "Kiểu chuyển động" section: 33 gym-goer
  movements (`domain/CustomMotion.kt`) in 6 groups (Chân · mông, Đẩy, Kéo, Tay · vai, Bụng, Toàn thân · cardio)
  instead of the 24 raw patterns, a live preview (same derivation as a saved row, theme-aware, loops; reduced motion
  shows the still), quick picks suggested from the muscle group + equipment chip (+ "Đơn khớp" for isolation), and
  "Không chọn". The best suggestion pre-fills the choice ("Gợi ý" badge) until the user picks or clears one; editing
  an older custom exercise suggests one too. Stored in existing v30 columns: `movementPattern`, `bodyPosition`,
  `laterality` (BILATERAL), `equipmentCodes` (implement from the chip + supports such as BENCH / RACK / DIP_BARS /
  PULL_UP_BAR). There is no separate body-position picker: each movement knows its usual position per implement
  (bench press → supine + bench, cable row → seated, dumbbell row → bent over), which is friendlier than asking for
  a position, and the choice reads back from (pattern, position, implement) — unique per implement, unit-tested.
  Templates pick variants with keyword rules on the catalog key; a custom row has none, so `ExerciseMotion.derivable`
  builds a digits-only synthetic key (`custom-<hash>-<len>-<updatedAt>`, so a uuid's hex letters can never spell a
  keyword like "dead" or "face") plus the words of the catalog exercise the movement resembles
  (`CustomMotionSetup.lookalike`, e.g. `triceps-pushdown` for a cable "Duỗi tay sau", `overhead-triceps-extension`
  for a dumbbell one). Stretches use the exact catalog key (mobility recipes are looked up by key). Where the engine
  has no version of a move with the chosen implement it draws a stand-in (`animateWith`: kettlebell bridge → dumbbell,
  machine pulldown → cable, barbell fly → dumbbells); only the drawing changes, never the stored equipment.
  `CustomMotionAnimationTest`: all 33 × 7 equipment combinations animate through the production path and pass the
  joint-limit check at 12 samples per loop.
- **Hero "Chính diện" for lying exercises** (SUPINE / PRONE / SIDE_LYING rows whose still has the trunk within 46° of
  horizontal, which includes a superman top and 30–45° incline benches): the preset looks from the feet end (yaw from
  the head→pelvis direction of the static skeleton) raised to 40° pitch, so head, chest and hands read above the legs.
  Viewing from the head end was rejected: the head then covers the chest and the movement reads upside down
  (`docs/ui/r2-motion-polish/hero_lying_front_before_after.png`; exploration sheets also tried pitch 8/35/50 and
  yaw ±90/135). The label stays "Chính diện": it is still the lifter seen head-on, just from higher up.
- **Hero controls** (1×, play/pause) sit in a 40 dp strip at the bottom of the card that the figure never enters
  (canvas bottom padding); the card grew 248 → 280 dp so the figure keeps its size. Chosen over moving them into the
  camera row (at 360 dp width the three labels plus two 48 dp buttons do not fit without ellipsizing "Chính diện",
  worse with font scaling) and over a scrim (feet would still sit under the buttons). Targets stay 48 dp.
- **Compact thumbnail framing** (`MotionFraming.compactBounds`, only for `ExerciseThumbnail` ≤ 72 dp): frame the figure
  plus the framed equipment within 16 % of the figure's larger side; the rest (machine lever arms, landmine bars, wide
  plates) crops at the card edge. Scenery the engine already leaves unframed (towers, uprights, rails) stays out.
  Fill-width cards and the hero keep the engine's framing. Sheet:
  `docs/ui/r2-motion-polish/thumbs_tall_equipment_before_after.png` (12 exercises at 56 dp × 3).
- **Barbell bench press near plate over the chest: not fixable cleanly by camera or framing.** At the authored
  -34°/22° and at every side or 3/4 alternative checked (0°, 0° at 40° pitch, +22°, −60°) the near plate lands on
  the chest, the near hand or the head; framing cannot move it. Only the feet-end elevated view is clean, which
  loses the side read the list and workout rely on, and a per-exercise camera override would make one row look
  unlike its neighbours. The hero's "Chính diện" now gives that clean view. A real fix belongs in the equipment
  ghosting (e.g. ghost only the plate rim), outside this branch's scope. Evidence: `bench_press_cameras.png`.
- Review sheets: `MotionPolishSheetsTool` (`MOTION_POLISH_DIR=<abs dir>`).
