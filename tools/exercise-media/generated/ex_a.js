// Glutes, forearms, functional/strongman.
import * as E from './equipment.js';
import { Z, X, Y, F, mz, HANG, STAND, pose, hands, feet, armsA, legsA, SUPINE, HOOK, ALL4, SEAT, add, mul, sub, norm, lerp } from './lib.js';

const thrust = (y, pitch) => ({
  root: [0, y, 0], pelvis: { pitch }, chest: { pitch }, head: { pitch: y < 20 ? 25 : 40 },
  ...feet(F(27, 11), [0.2, 1, 0.2]),
});
const thrustBench = (sc) => E.bench(sc, { x0: -50, x1: -27, top: 22, w: 18 });

/** Bent over on a flat bench along x: wrists over the far edge. */
const overBench = (wrist) => ({
  root: [-13, 28, 0], pelvis: { pitch: 42 }, chest: { pitch: 66 }, head: { pitch: -10 },
  legR: { kneeAt: [-14, 4, 8], foot: [-38, 4, 8], footDir: [-1, -0.25, 0] },
  legL: { kneeAt: [-14, 4, -8], foot: [-38, 4, -8], footDir: [-1, -0.25, 0] },
  armR: { elbowAt: [6, 27, 8], hand: [22, 27, 8], wrist }, armL: { elbowAt: [6, 27, -8], hand: [22, 27, -8], wrist },
});

/** Floor pick-up position (bar at shin height). */
const pull = (grip = 14, over = {}) => ({
  root: [-10, 36, 0], pelvis: { pitch: 52 }, chest: { pitch: 56 }, head: { pitch: -30 },
  ...feet(F(3, 9), [1, 0, 0.35]),
  ...hands([6, 20, grip], [0, 0, 1]), ...over,
});
/** Bar resting on the front of the shoulders, elbows high. */
const rack = (over = {}) => ({
  ...STAND, ...hands([14, 84, 13], [1, -0.6, 0.6]), ...over,
});
const barAt = (sc, J, opts = {}) => E.barbell(sc, lerp(J.gripR, J.gripL, 0.5), Z, opts);

export const EX_A = {
  // ---------------- glutes ----------------
  GLUTE_BARBELL_HIP_THRUST: {
    yaw: 42,
    frames: [{ ...thrust(13, -66), ...hands([3, 23, 15], [0, 1, 0]) }, { ...thrust(27, -90), ...hands([3, 37, 15], [0, 1, 0]) }],
    equip(sc, J) { thrustBench(sc); E.barbell(sc, add(J.root, [3, 10, 0]), Z, { bias: 3 }); },
  },
  GLUTE_DB_HIP_THRUST: {
    yaw: 18,
    frames: [{ ...thrust(13, -66), ...hands([4, 22, 6], [0, 1, 0.3]) }, { ...thrust(27, -90), ...hands([4, 36, 6], [0, 1, 0.3]) }],
    equip(sc, J) { thrustBench(sc); E.dumbbell(sc, add(J.root, [4, 10, 0]), Z, { s: 1.1, bias: 3 }); },
  },
  GLUTE_MACHINE_HIP_THRUST: {
    yaw: 22,
    frames: [{ ...thrust(13, -66), ...hands([2, 22, 16], [0, 1, 0.4]) }, { ...thrust(27, -90), ...hands([2, 36, 16], [0, 1, 0.4]) }],
    equip(sc, J) {
      thrustBench(sc);
      const c = add(J.root, [3, 10, 0]);
      E.box(sc, c, [5, 2.5, 14], {}, { bias: 4 });
      for (const s of [-1, 1]) E.tube(sc, [add(c, [0, 0, s * 16]), [40, c[1] + 4, s * 16], [44, 0, s * 16]], 1.8, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -1 : 0 });
      E.box(sc, [6, 1.2, 0], [50, 1.2, 18], {}, { layer: 'back' });
    },
  },
  GLUTE_KICKBACK: {
    yaw: 22,
    frames: [ALL4, pose(ALL4, { legR: { thigh: { p: -98, a: 3 }, shin: { p: -165, a: 2 }, footDir: 'neutral' }, head: { pitch: -20 } })],
    equip(sc) { E.mat(sc, -45, 45); },
  },
  GLUTE_PHYSIOBALL_BRIDGE: {
    yaw: 18,
    frames: [
      { ...thrust(14, -60), root: [0, 14, 0], ...hands([-6, 18, 16], [0, 1, 0]) },
      { ...thrust(30, -88), root: [0, 30, 0], ...hands([4, 38, 9], [0, 1, 0.6]) },
    ],
    equip(sc) { E.ball(sc, [-36, 16, 0], 16, { layer: 'back' }); },
  },
  GLUTE_PULL_THROUGH: {
    yaw: 20,
    frames: [
      { root: [-12, 49, 0], pelvis: { pitch: 72 }, chest: { pitch: 78 }, head: { pitch: -35 }, ...feet(F(4, 14), [1, 0, 0.4]), ...hands([-12, 26, 2], [0, 0, 1]) },
      { ...STAND, ...feet(F(4, 14)), ...hands([12, 48, 2], [0, 0, 1]) },
    ],
    equip(sc, J) {
      const g = lerp(J.gripR, J.gripL, 0.5);
      E.handle(sc, g, X, 7, { bias: 3 });
      E.cable(sc, g, [-62, 10, 0], { layer: 'back' });
      E.cableColumn(sc, -62, 0, 10, { top: 40 });
    },
  },
  GLUTE_BAND_HIP_EXTENSION: {
    yaw: 18,
    frames: [
      { ...STAND, chest: { pitch: 6 }, ...hands([25, 70, 8], [0, -1, 1]) },
      { ...STAND, root: [2, 55, 0], pelvis: { pitch: 10 }, chest: { pitch: 14 }, ...hands([25, 70, 8], [0, -1, 1]), legR: { thigh: { p: -34, a: 4 }, shin: { p: -40, a: 3 }, footDir: 'neutral' } },
    ],
    equip(sc, J) { E.post(sc, 30, 0, 0, 100, 2.6); E.tube(sc, [[29, 10, 0], J.anR], 0.7, { layer: 'back' }); },
  },
  GLUTE_CABLE_ABDUCTION: {
    yaw: 74,
    frames: [
      { ...STAND, armL: { hand: [2, 70, -30], elbow: [0, -1, -1] }, armR: { hand: [0, 62, 14], elbow: [-0.3, 0, 1] } },
      { ...STAND, armL: { hand: [2, 70, -30], elbow: [0, -1, -1] }, armR: { hand: [0, 62, 14], elbow: [-0.3, 0, 1] }, pelvis: { roll: -4 }, chest: { roll: -6 }, legR: { thigh: { p: 0, a: 32 }, shin: { p: 0, a: 32 }, footDir: 'neutral' } },
    ],
    equip(sc, J) { E.cableColumn(sc, 4, -40, 8, { top: 115 }); E.cable(sc, J.anR, [4, 8, -40]); },
  },
  GLUTE_BAND_LATERAL_WALK: {
    yaw: 70,
    frames: [
      { root: [-3, 49, 0], pelvis: { pitch: 18 }, chest: { pitch: 14 }, ...feet(F(3, 10), [1, 0, 0.3]), ...hands([12, 58, 8], [0, -1, 1]) },
      { root: [-3, 48, 0], pelvis: { pitch: 18 }, chest: { pitch: 14 }, legR: { foot: F(3, 24), knee: [1, 0, 0.4] }, legL: { foot: F(3, -9), knee: [1, 0, -0.3] }, ...hands([12, 58, 8], [0, -1, 1]) },
    ],
    equip(sc, J) { E.tube(sc, [add(J.anR, [0, 4, 0]), add(J.anL, [0, 4, 0])], 0.8, { bias: 6 }); },
  },
  GLUTE_FIRE_HYDRANT: {
    yaw: 40, elev: 16,
    frames: [ALL4, pose(ALL4, { pelvis: { pitch: 90, twist: -6 }, legR: { kneeAt: [-2, 24, 30], foot: [-22, 22, 30], footDir: 'neutral' } })],
    equip(sc) { E.mat(sc, -45, 45); },
  },
  GLUTE_CLAMSHELL: {
    yaw: 18, elev: 20,
    frames: [0, 1].map((open) => ({
      root: [0, 14, 0], pelvis: { pitch: -90, twist: -90 }, chest: { pitch: -90, twist: -90 }, head: { pitch: 0 },
      legR: { kneeAt: [12, 8, 20], foot: [-8, 7, 26], footDir: 'neutral' },
      legL: { kneeAt: open ? [12, 34, 16] : [12, 20, 22], foot: [-8, 18, 26], footDir: 'neutral' },
      armR: { elbowAt: [-44, 6, 10], hand: [-40, 14, 2] }, armL: { hand: [4, 22, 14], elbow: [0, 1, 0] },
    })),
    equip(sc) { E.mat(sc, -55, 30, { w: 22 }); },
  },
  GLUTE_FROG_PUMP: {
    yaw: 40, elev: 14,
    frames: [
      { ...SUPINE, head: { pitch: 15 }, legR: { foot: F(22, 4), knee: [0.2, 0.6, 1] }, legL: { foot: F(22, -4), knee: [0.2, 0.6, -1] } },
      { ...SUPINE, root: [0, 21, 0], pelvis: { pitch: -66 }, chest: { pitch: -80 }, head: { pitch: 35 }, legR: { foot: F(22, 4), knee: [0.2, 0.6, 1] }, legL: { foot: F(22, -4), knee: [0.2, 0.6, -1] } },
    ],
    equip(sc) { E.mat(sc, -55, 40); },
  },
  GLUTE_SINGLE_LEG_RDL: {
    yaw: 20,
    frames: [
      { ...STAND, legR: { foot: F(-4, 8, 9), footDir: [1, -0.6, 0] }, armR: { upper: { p: 2, a: 6 }, fore: { p: 3, a: 4 } } },
      {
        root: [-6, 53, 0], pelvis: { pitch: 82 }, chest: { pitch: 86 }, head: { pitch: -30 },
        legL: { foot: F(0, -8), knee: [1, 0, 0] }, legR: { thigh: { p: -80, a: 3 }, shin: { p: -82, a: 3 }, footDir: 'neutral' },
        armR: { upper: { p: 0, a: 4 }, fore: { p: 0, a: 2 } }, armL: { upper: { p: 30, a: 25 }, fore: { p: 40, a: 20 } },
      },
    ],
    equip(sc, J) { E.dumbbell(sc, J.gripR, Z, { s: 1, bias: 3 }); },
  },
  GLUTE_CURTSY_LUNGE: {
    yaw: 38,
    frames: [
      { ...STAND, ...hands([16, 76, 3], [0, -1, 1]) },
      {
        root: [-2, 37, 1], pelvis: { pitch: 8, twist: -8 }, chest: { pitch: 6 }, ...hands([16, 58, 3], [0, -1, 1]),
        legL: { foot: F(6, -9), knee: [1, 0, -0.1] }, legR: { foot: [-22, 9, -16], knee: [0.2, -0.5, 0.4], footDir: [1, -0.8, 0] },
      },
    ],
  },
  GLUTE_SEATED_BAND_ABDUCTION: {
    yaw: 64,
    frames: [
      { ...SEAT, pelvis: { pitch: 10 }, chest: { pitch: 18 }, ...hands([2, 23, 18], [-1, 0, 1]), legR: { kneeAt: [24, 28, 9], foot: F(27, 10) }, legL: { kneeAt: [24, 28, -9], foot: F(27, -10) } },
      { ...SEAT, pelvis: { pitch: 10 }, chest: { pitch: 18 }, ...hands([2, 23, 18], [-1, 0, 1]), legR: { kneeAt: [21, 28, 22], foot: F(27, 11) }, legL: { kneeAt: [21, 28, -22], foot: F(27, -11) } },
    ],
    equip(sc, J) {
      E.bench(sc, { x0: -16, x1: 10, top: 22, w: 18 });
      E.tube(sc, [lerp(J.hipR, J.knR, 0.85), lerp(J.hipL, J.knL, 0.85)], 0.9, { bias: 8 });
    },
  },

  // ---------------- forearm ----------------
  FOREARM_DUMBBELL_WRIST_CURL_UP: {
    yaw: 30,
    frames: [{ p: 25 }, { p: 150 }].map((wrist) => ({
      ...SEAT, pelvis: { pitch: 30 }, chest: { pitch: 38 }, head: { pitch: 10 },
      armR: { elbowAt: [9, 36, 9], hand: [25, 36, 9], wrist }, armL: { elbowAt: [9, 36, -9], hand: [25, 36, -9], wrist },
    })),
    equip(sc, J) { E.bench(sc, { x0: -22, x1: 12, top: 22 }); E.dumbbell(sc, J.gripR, Z, { s: 0.8 }); E.dumbbell(sc, J.gripL, Z, { s: 0.8 }); },
  },
  FOREARM_DUMBBELL_WRIST_CURL_DOWN: {
    yaw: 30,
    frames: [{ p: 15 }, { p: 125 }].map((wrist) => ({
      ...SEAT, pelvis: { pitch: 30 }, chest: { pitch: 38 }, head: { pitch: 10 },
      armR: { elbowAt: [9, 36, 9], hand: [25, 36, 9], wrist }, armL: { elbowAt: [9, 36, -9], hand: [25, 36, -9], wrist },
    })),
    equip(sc, J) { E.bench(sc, { x0: -22, x1: 12, top: 22 }); E.dumbbell(sc, add(J.gripR, [0, 0, 0]), Z, { s: 0.8 }); E.dumbbell(sc, J.gripL, Z, { s: 0.8 }); },
  },
  FOREARM_CABLE_WRIST_CURL: {
    yaw: 30,
    frames: [{ p: 25 }, { p: 150 }].map((wrist) => ({
      ...SEAT, pelvis: { pitch: 30 }, chest: { pitch: 38 }, head: { pitch: 10 },
      armR: { elbowAt: [9, 36, 6], hand: [25, 36, 6], wrist }, armL: { elbowAt: [9, 36, -6], hand: [25, 36, -6], wrist },
    })),
    equip(sc, J) {
      E.bench(sc, { x0: -22, x1: 12, top: 22 });
      const g = lerp(J.gripR, J.gripL, 0.5);
      E.handle(sc, g, Z, 22, { bias: 3 });
      E.cable(sc, g, [62, 8, 0], { layer: undefined, bias: -3 });
      E.cableColumn(sc, 62, 0, 8, { top: 40 });
    },
  },
  FOREARM_BARBELL_WRIST_CURL_UP: {
    yaw: 50,
    frames: [overBench({ p: 20 }), overBench({ p: 150 })],
    equip(sc, J) { E.bench(sc, { x0: -2, x1: 30, top: 22 }); barAt(sc, J, { half: 45, plateR: 10, bias: 3 }); },
  },
  FOREARM_BARBELL_WRIST_CURL_DOWN: {
    yaw: 50,
    frames: [overBench({ p: 12 }), overBench({ p: 125 })],
    equip(sc, J) { E.bench(sc, { x0: -2, x1: 30, top: 22 }); barAt(sc, J, { half: 45, plateR: 10, bias: 3 }); },
  },
  FOREARM_WRIST_ROLLER: {
    yaw: 24,
    frames: [0, 1].map((k) => ({ ...STAND, ...hands([32, 82, 9], [0, -1, 0.3], { wrist: { p: k ? 120 : 75 } }) })),
    equip(sc, J, i) {
      const g = lerp(J.gripR, J.gripL, 0.5);
      E.handle(sc, g, Z, 26, { bias: 3 });
      const bottom = i ? 62 : 22;
      E.cable(sc, g, [g[0], bottom + 6, 0], { layer: undefined, bias: 2 });
      E.plate(sc, [g[0], bottom, 0], Z, 7, 2.5, { bias: 2 });
    },
  },
  FOREARM_PLATE_PINCH: {
    yaw: 24,
    frames: [
      { root: [-12, 38, 0], pelvis: { pitch: 45 }, chest: { pitch: 50 }, head: { pitch: -25 }, ...feet(F(2, 10), [1, 0, 0.3]), armR: { hand: [6, 18, 16] }, armL: { hand: [8, 34, -12] } },
      { ...STAND, armR: { upper: { p: 2, a: 10 }, fore: { p: 2, a: 8 } } },
    ],
    equip(sc, J) { E.plate(sc, add(J.gripR, [0, -9, 1]), Z, 10, 4.5, { bias: 3 }); },
  },
  FOREARM_FINGER_CURLS: {
    yaw: 50,
    frames: [{ p: -20 }, { p: 70 }].map((wrist) => ({ ...STAND, ...hands([10, 52, 13], [-1, 0, 0.2], { wrist }) })),
    equip(sc, J) { barAt(sc, J, { half: 50, plateR: 14, bias: 3 }); },
  },
  FOREARM_RICKSHAW_CARRY: {
    yaw: 22,
    frames: [
      { root: [-10, 40, 0], pelvis: { pitch: 40 }, chest: { pitch: 42 }, head: { pitch: -25 }, ...feet(F(2, 9), [1, 0, 0.2]), ...hands([2, 30, 19], [0, 0, 1]) },
      { ...STAND, ...hands([2, 50, 19], [0, 0, 1]), legR: { foot: F(14, 8), knee: [1, 0, 0] }, legL: { foot: [-14, 8, -8], footDir: [1, -0.6, 0] } },
    ],
    equip(sc, J) { E.frameCarry(sc, J.gripR, J.gripL); },
  },
  FOREARM_DEAD_HANG: {
    yaw: 40,
    frames: [
      { ...STAND, ...hands([2, 118, 18], [0, 0, 1]), head: { pitch: -12 } },
      { ...STAND, root: [0, 66, 0], ...hands([2, 129, 18], [0, 0, 1]), legR: { thigh: { p: 4, a: 3 }, shin: { p: -4, a: 2 }, footDir: 'neutral' }, legL: { thigh: { p: 4, a: 3 }, shin: { p: -4, a: 2 }, footDir: 'neutral' } },
    ],
    equip(sc) { E.pullupBar(sc, [2, 132, 0], { half: 34, posts: false }); },
  },

  // ---------------- functional ----------------
  FUNC_CLEAN_AND_JERK: {
    yaw: 50,
    frames: [
      pull(15),
      { root: [0, 49, 0], pelvis: { pitch: -2 }, chest: { pitch: -4 }, legR: { foot: F(24, 8), knee: [1, 0, 0] }, legL: { foot: [-28, 9, -8], footDir: [1, -0.7, 0], knee: [1, -0.3, 0] }, ...hands([-1, 124, 16], [0, 0, 1]) },
    ],
    equip(sc, J) { barAt(sc, J, { half: 56 }); },
  },
  FUNC_CLEAN: {
    yaw: 50,
    frames: [pull(15), { ...rack(), root: [-8, 42, 0], pelvis: { pitch: 26 }, chest: { pitch: 8 }, ...feet(F(4, 11), [1, 0, 0.35]), ...hands([10, 74, 13], [1, -0.4, 0.6]) }],
    equip(sc, J) { barAt(sc, J, { half: 56 }); },
  },
  FUNC_SNATCH: {
    yaw: 50,
    frames: [pull(27), { root: [-10, 30, 0], pelvis: { pitch: 34 }, chest: { pitch: 14 }, ...feet(F(6, 15), [1, 0, 0.5]), ...hands([-4, 108, 30], [0, 0, 1]) }],
    equip(sc, J) { barAt(sc, J, { half: 60 }); },
  },
  FUNC_HANG_CLEAN: {
    yaw: 50,
    frames: [
      { root: [-5, 53, 0], pelvis: { pitch: 24 }, chest: { pitch: 30 }, head: { pitch: -15 }, ...feet(F(2, 9), [1, 0, 0.2]), ...hands([12, 42, 15], [0, 0, 1]) },
      { ...rack(), root: [-4, 49, 0], pelvis: { pitch: 10 }, chest: { pitch: 2 }, ...feet(F(3, 11), [1, 0, 0.3]), ...hands([12, 80, 13], [1, -0.4, 0.6]) },
    ],
    equip(sc, J) { barAt(sc, J, { half: 56 }); },
  },
  FUNC_SLED_PUSH: {
    yaw: 20,
    frames: [1, -1].map((s) => ({
      root: [0, 46, 0], pelvis: { pitch: 50 }, chest: { pitch: 58 }, head: { pitch: -35 },
      ['leg' + (s > 0 ? 'R' : 'L')]: { foot: F(10, 8 * s), knee: [1, 0, 0] },
      ['leg' + (s > 0 ? 'L' : 'R')]: { foot: [-38, 9, -8 * s], footDir: [1, -0.7, 0] },
      ...hands([44, 54, 9], [0, -1, 0.5]),
    })),
    equip(sc, J) { E.sled(sc, 62, { handleY: 56 }); },
  },
  FUNC_TIRE_FLIP: {
    yaw: 22,
    frames: [
      { root: [-14, 34, 0], pelvis: { pitch: 55 }, chest: { pitch: 62 }, head: { pitch: -35 }, ...feet(F(0, 11), [1, 0, 0.3]), ...hands([16, 9, 14], [0, -0.3, 1]) },
      { root: [6, 50, 0], pelvis: { pitch: 28 }, chest: { pitch: 34 }, head: { pitch: -20 }, legR: { foot: F(20, 9), knee: [1, 0, 0] }, legL: { foot: [-18, 9, -9], footDir: [1, -0.7, 0] }, ...hands([42, 62, 14], [0, -1, 0.4]) },
    ],
    equip(sc, J, i) { if (i === 0) E.tire(sc, [48, 7, 0], 0); else E.tire(sc, [56, 33, 0], 62); },
  },
  FUNC_SANDBAG_LOAD: {
    yaw: 22,
    frames: [
      { root: [-12, 33, 0], pelvis: { pitch: 50 }, chest: { pitch: 62 }, head: { pitch: -30 }, ...feet(F(2, 13), [1, 0, 0.5]), ...hands([12, 14, 8], [0, 0, 1]) },
      { ...STAND, root: [10, 55, 0], chest: { pitch: 4 }, ...feet(F(10, 10)), ...hands([34, 58, 9], [0, -1, 1]) },
    ],
    equip(sc, J, i) {
      E.box(sc, [44, 22, 0], [10, 22, 14], {}, { layer: 'back' });
      E.sandbag(sc, i === 0 ? [16, 9, 0] : [42, 52, 0], Z, { bias: i === 0 ? 4 : -1 });
    },
  },
  FUNC_ATLAS_STONES: {
    yaw: 22,
    frames: [
      { root: [-12, 31, 0], pelvis: { pitch: 50 }, chest: { pitch: 66 }, head: { pitch: -30 }, ...feet(F(0, 15), [1, 0, 0.6]), ...hands([12, 14, 12], [0, 0, 1]) },
      { root: [6, 56, 0], pelvis: { pitch: 18 }, chest: { pitch: 30 }, head: { pitch: -10 }, ...feet(F(4, 12)), ...hands([30, 66, 11], [0, 0, 1]) },
    ],
    equip(sc, J, i) {
      E.box(sc, [44, 26, 0], [11, 26, 13], {}, { layer: 'back' });
      E.stone(sc, i === 0 ? [14, 13, 0] : [42, 65, 0], 13, { bias: i === 0 ? 0 : -2 });
    },
  },
  FUNC_YOKE_WALK: {
    yaw: 50,
    frames: [1, -1].map((s) => ({
      ...STAND, chest: { pitch: 4 },
      ['leg' + (s > 0 ? 'R' : 'L')]: { foot: F(14, 8 * s), knee: [1, 0, 0] },
      ['leg' + (s > 0 ? 'L' : 'R')]: { foot: [-12, 9, -8 * s], footDir: [1, -0.7, 0] },
      ...hands([-3, 86, 28], [0, -1, 1]),
    })),
    equip(sc, J) { E.yoke(sc, -4, 84); },
  },
  FUNC_FARMERS_WALK: {
    yaw: 22,
    frames: [1, -1].map((s) => ({
      ...STAND,
      ['leg' + (s > 0 ? 'R' : 'L')]: { foot: F(14, 8 * s), knee: [1, 0, 0] },
      ['leg' + (s > 0 ? 'L' : 'R')]: { foot: [-12, 9, -8 * s], footDir: [1, -0.7, 0] },
      ...armsA({ p: 0, a: 12 }, { p: 0, a: 10 }),
    })),
    equip(sc, J) {
      for (const g of [J.gripR, J.gripL]) {
        E.tube(sc, [add(g, [-16, 0, 0]), add(g, [16, 0, 0])], 1.6, { layer: g[2] < 0 ? 'back' : undefined, bias: 3 });
        for (const dx of [-14, 14]) E.plate(sc, add(g, [dx, 0, 0]), X, 10, 4, { layer: g[2] < 0 ? 'back' : undefined, bias: 3 });
      }
    },
  },
  FUNC_KETTLEBELL_SWING: {
    yaw: 18,
    frames: [
      { root: [-14, 45, 0], pelvis: { pitch: 58 }, chest: { pitch: 62 }, head: { pitch: -25 }, ...feet(F(3, 13), [1, 0, 0.3]), armR: { hand: [-3, 28, 3] }, armL: { hand: [-3, 28, -3] } },
      { root: [0, 55, 0], pelvis: { pitch: -4 }, chest: { pitch: -6 }, ...feet(F(3, 13)), armR: { hand: [34, 81, 3] }, armL: { hand: [34, 81, -3] } },
    ],
    equip(sc, J, i) {
      const g = lerp(J.gripR, J.gripL, 0.5);
      const dir = norm(sub(g, lerp(J.shR, J.shL, 0.5)));
      E.kettlebell(sc, add(g, mul(dir, 9)), { up: mul(dir, -1), side: Z, bias: i === 0 ? 1 : 2 });
    },
  },
  FUNC_DB_THRUSTER: {
    yaw: 22,
    frames: [
      { root: [-14, 31, 0], pelvis: { pitch: 40 }, chest: { pitch: 26 }, head: { pitch: -15 }, ...feet(F(4, 12), [1, 0, 0.45]), ...hands([10, 62, 16], [0.5, -1, 0.4]) },
      { ...STAND, ...feet(F(4, 12)), ...hands([2, 120, 16], [0, 0, 1]) },
    ],
    equip(sc, J) { E.dumbbell(sc, J.gripR, X, { bias: 3 }); E.dumbbell(sc, J.gripL, X, { bias: 3, layer: undefined }); },
  },
  FUNC_MED_BALL_SLAM: {
    yaw: 22,
    frames: [
      { ...STAND, root: [0, 56, 0], chest: { pitch: -8 }, head: { pitch: -10 }, ...feet(F(2, 11), undefined, { footDir: [1, -0.4, 0] }), ...hands([4, 120, 6], [0, 0, 1]) },
      { root: [-12, 38, 0], pelvis: { pitch: 50 }, chest: { pitch: 62 }, head: { pitch: -30 }, ...feet(F(3, 12), [1, 0, 0.4]), ...hands([26, 14, 7], [0, 0, 1]) },
    ],
    equip(sc, J) { E.ball(sc, add(lerp(J.gripR, J.gripL, 0.5), [2, 1, 0]), 9, { bias: 3 }); },
  },
};
