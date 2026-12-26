// Chest, back, shoulders, triceps, abs, legs.
import * as E from './equipment.js';
import { Z, X, Y, F, mz, HANG, STAND, pose, hands, feet, armsA, legsA, SUPINE, HOOK, PRONE, ALL4, PLANK_HI, SEAT, FLOOR_SIT, add, mul, sub, norm, lerp } from './lib.js';

const mid = (J) => lerp(J.gripR, J.gripL, 0.5);
/** Lying on a flat bench (top 22) along x, head towards -x, feet on the floor. */
const BENCH_LIE = {
  root: [0, 29, 0], pelvis: { pitch: -90 }, chest: { pitch: -90 }, head: { pitch: 0 },
  legR: { foot: F(30, 13), knee: [0.5, 1, 0.3] }, legL: { foot: F(30, -13), knee: [0.5, 1, -0.3] },
};
const flatBench = (sc) => E.bench(sc, { x0: -46, x1: 12, top: 22 });
/** Seated on a machine seat (top y = 26). */
const MSEAT = {
  root: [0, 31, 0], pelvis: { pitch: -6 }, chest: { pitch: -8 },
  legR: { kneeAt: [25, 33, 11], foot: F(27, 12) }, legL: { kneeAt: [25, 33, -11], foot: F(27, -12) },
};
const handlesX = (sc, J, w = 8) => { for (const k of ['R', 'L']) E.handle(sc, J['grip' + k], X, w, { bias: 1, layer: k === 'L' ? undefined : undefined }); };
const plank = (over = {}) => ({ ...PLANK_HI, ...over });
const pushDown = (hz = 13, over = {}) => ({
  ...PLANK_HI, root: [0, 17, 0], pelvis: { pitch: 80 }, chest: { pitch: 82 }, head: { pitch: -15 },
  legR: { foot: [-47, 10, 6], footDir: [0.15, -1, 0] }, legL: { foot: [-47, 10, -6], footDir: [0.15, -1, 0] },
  ...hands([22, 5, hz], [-0.6, 0.8, 0.8]), ...over,
});
const stand = (over = {}) => ({ ...STAND, ...over });
const split = { legR: { foot: F(12, 9), knee: [1, 0, 0] }, legL: { foot: [-16, 7, -9], footDir: [1, -0.25, 0] } };

export const EX_C = {
  // ---------------- triceps ----------------
  TRICEPS_OVERHEAD_ROPE_EXTENSION: {
    yaw: 24,
    frames: [
      stand({ ...split, pelvis: { pitch: 18 }, chest: { pitch: 22 }, head: { pitch: -10 }, root: [0, 53, 0], ...hands([-4, 92, 5], [0.5, 1, 0.3]) }),
      stand({ ...split, pelvis: { pitch: 18 }, chest: { pitch: 22 }, head: { pitch: -10 }, root: [0, 53, 0], ...hands([28, 122, 5], [0.5, 1, 0.3]) }),
    ],
    equip(sc, J) { const g = mid(J); E.tube(sc, [J.gripR, add(g, [-4, -2, 0]), J.gripL], 1, { bias: 2 }); E.cable(sc, add(g, [-4, -2, 0]), [-48, 10, 0], { layer: 'back' }); E.cableColumn(sc, -48, 0, 10, { top: 40 }); },
  },
  TRICEPS_CLOSE_GRIP_DUMBBELL_PRESS: {
    yaw: 40,
    frames: [
      { ...BENCH_LIE, ...hands([-18, 38, 6], [0.4, -1, 0.6]) },
      { ...BENCH_LIE, ...hands([-20, 63, 6], [0.4, -1, 0.6]) },
    ],
    equip(sc, J) { flatBench(sc); E.dumbbell(sc, J.gripR, X, { bias: 3 }); E.dumbbell(sc, J.gripL, X, { bias: 3 }); },
  },
  TRICEPS_BAND_PUSHDOWN: {
    yaw: 24,
    frames: [
      stand({ chest: { pitch: 8 }, ...hands([16, 80, 6], [-1, -0.4, 0.2]) }),
      stand({ chest: { pitch: 8 }, ...hands([10, 50, 6], [-1, 0, 0.2]) }),
    ],
    equip(sc, J) { E.pullupBar(sc, [12, 128, 0], { half: 30, posts: false }); for (const k of ['R', 'L']) E.tube(sc, [J['grip' + k], [12, 127, J['grip' + k][2] * 0.5]], 0.8, { bias: 2 }); },
  },

  // ---------------- shoulders ----------------
  DELT_STANDING_MILITARY_PRESS: {
    yaw: 50,
    frames: [stand({ ...hands([12, 84, 15], [1, -0.7, 0.6]) }), stand({ ...hands([2, 121, 15], [0, 0, 1]) })],
    equip(sc, J) { E.barbell(sc, mid(J), Z, { bias: 3 }); },
  },
  DELT_PUSH_PRESS: {
    yaw: 50,
    frames: [
      stand({ root: [-4, 49, 0], pelvis: { pitch: 6 }, chest: { pitch: 2 }, ...feet(F(2, 10), [1, 0, 0.2]), ...hands([10, 79, 15], [1, -0.7, 0.6]) }),
      stand({ root: [0, 57, 0], ...feet(F(0, 10), undefined, { footDir: [1, -0.5, 0] }), ...hands([2, 123, 15], [0, 0, 1]) }),
    ],
    equip(sc, J) { E.barbell(sc, mid(J), Z, { bias: 3 }); },
  },
  DELT_ARNOLD_PRESS: {
    yaw: 40,
    frames: [
      { ...SEAT, ...hands([14, 84, 6], [0.4, -1, 0.3]) },
      { ...SEAT, ...hands([2, 118, 16], [0, 0, 1]) },
    ],
    equip(sc, J, i) { E.bench(sc, { x0: -16, x1: 10, top: 22 }); E.pad(sc, [-12, 52, 0], 2.4, 24, 9, -4); for (const k of ['R', 'L']) E.dumbbell(sc, J['grip' + k], i ? Z : X, { bias: 3 }); },
  },
  DELT_FACE_PULL: {
    yaw: 30,
    frames: [
      stand({ chest: { pitch: -4 }, ...hands([33, 86, 6], [0, -1, 0.4]) }),
      stand({ chest: { pitch: -4 }, ...hands([10, 94, 13], [-0.3, 0, 1]) }),
    ],
    equip(sc, J) { const g = mid(J); E.tube(sc, [J.gripR, add(g, [3, 0, 0]), J.gripL], 1, { bias: 2 }); E.cable(sc, add(g, [3, 0, 0]), [60, 92, 0]); E.cableColumn(sc, 60, 0, 92, { top: 125 }); },
  },
  DELT_CABLE_SHOULDER_PRESS: {
    yaw: 60,
    frames: [stand({ ...hands([6, 86, 19], [0, -1, 1]) }), stand({ ...hands([3, 121, 13], [0, 0, 1]) })],
    equip(sc, J) { for (const k of ['R', 'L']) { const s = k === 'R' ? 1 : -1; E.handle(sc, J['grip' + k], X, 7); E.cable(sc, J['grip' + k], [0, 8, s * 44]); E.cableColumn(sc, 0, s * 44, 8, { top: 40 }); } },
  },
  DELT_MACHINE_SHOULDER_PRESS: {
    yaw: 28,
    frames: [{ ...MSEAT, ...hands([4, 69, 17], [0, -1, 0.6]) }, { ...MSEAT, ...hands([3, 101, 13], [0, -1, 0.6]) }],
    equip(sc, J) {
      E.machineSeat(sc, { col: -24, colTop: 108 });
      for (const k of ['R', 'L']) {
        const g = J['grip' + k];
        E.handle(sc, g, X, 8, { bias: 1 });
        E.tube(sc, [add(g, [-3, 0, 0]), [-20, g[1] + 6, g[2]], [-24, 104, g[2] * 0.7]], 1.6, { layer: k === 'L' ? 'back' : undefined, bias: -2 });
      }
    },
  },
  DELT_CABLE_LATERAL_RAISE: {
    yaw: 72,
    frames: [
      stand({ armR: { hand: [8, 52, -4], elbow: [0, 0, 1] }, armL: { hand: [0, 72, -30], elbow: [0, -1, -1] } }),
      stand({ armR: { upper: { p: 10, a: 84 }, fore: { p: 10, a: 80 } }, armL: { hand: [0, 72, -30], elbow: [0, -1, -1] } }),
    ],
    equip(sc, J) { E.handle(sc, J.gripR, X, 6); E.cable(sc, J.gripR, [2, 8, -36]); E.cableColumn(sc, 2, -36, 8, { top: 110 }); },
  },
  DELT_REVERSE_PEC_DECK: {
    yaw: 44, elev: 14,
    frames: [
      { ...MSEAT, pelvis: { pitch: 6 }, chest: { pitch: 8 }, ...hands([34, 86, 7], [0, -1, 0.2]) },
      { ...MSEAT, pelvis: { pitch: 6 }, chest: { pitch: 8 }, armR: { upper: { p: 90, a: 82 }, fore: { p: 90, a: 84 } }, armL: { upper: { p: 90, a: 82 }, fore: { p: 90, a: 84 } } },
    ],
    equip(sc, J) {
      E.machineSeat(sc, { back: false, col: 30, colTop: 115 });
      E.pad(sc, [17, 66, 0], 2.6, 14, 10, 4, { layer: undefined, bias: -12 });
      for (const k of ['R', 'L']) E.handle(sc, J['grip' + k], Y, 8);
    },
  },
  DELT_PIKE_PUSHUP: {
    yaw: 22,
    frames: [
      { root: [0, 54, 0], pelvis: { pitch: 132 }, chest: { pitch: 132 }, head: { pitch: 20 }, legR: { foot: [-24, 10, 7], footDir: [0.6, -1, 0] }, legL: { foot: [-24, 10, -7], footDir: [0.6, -1, 0] }, ...hands([28, 5, 13], [-1, 0, 0.3]) },
      { root: [2, 46, 0], pelvis: { pitch: 140 }, chest: { pitch: 140 }, head: { pitch: 30 }, legR: { foot: [-24, 10, 7], footDir: [0.6, -1, 0] }, legL: { foot: [-24, 10, -7], footDir: [0.6, -1, 0] }, ...hands([28, 5, 13], [-0.5, 0.8, 1]) },
    ],
    equip(sc) { E.mat(sc, -40, 45); },
  },
  DELT_CABLE_EXTERNAL_ROTATION: {
    yaw: 70,
    frames: [
      stand({ armR: { upper: { p: 2, a: 4 }, fore: { p: 90, a: -50 } } }),
      stand({ armR: { upper: { p: 2, a: 4 }, fore: { p: 90, a: 60 } } }),
    ],
    equip(sc, J) { E.handle(sc, J.gripR, Y, 6); E.cable(sc, J.gripR, [12, 66, -44]); E.cableColumn(sc, 12, -44, 66, { top: 110 }); },
  },
  DELT_BAND_LATERAL_RAISE: {
    yaw: 72,
    frames: [
      stand({ ...armsA({ p: 0, a: 10 }, { p: 0, a: 8 }) }),
      stand({ ...armsA({ p: 8, a: 85 }, { p: 8, a: 82 }) }),
    ],
    equip(sc, J) { for (const k of ['R', 'L']) E.tube(sc, [J['grip' + k], add(J['an' + k], [3, -2, 0])], 0.8, { bias: 4 }); },
  },

  // ---------------- chest ----------------
  CHEST_PUSHUP_WIDE: {
    yaw: 30,
    frames: [plank({ ...hands([28, 5, 24], [-0.3, 0, 1]) }), pushDown(24, { ...hands([24, 5, 24], [-0.2, 0.6, 1]) })],
    equip(sc) { E.mat(sc, -60, 45); },
  },
  CHEST_KNEE_PUSHUP: {
    yaw: 26,
    frames: [
      { root: [0, 30, 0], pelvis: { pitch: 66 }, chest: { pitch: 66 }, head: { pitch: -15 }, legR: { kneeAt: [-22, 4, 7], foot: [-36, 18, 7], footDir: 'neutral' }, legL: { kneeAt: [-22, 4, -7], foot: [-36, 18, -7], footDir: 'neutral' }, ...hands([28, 5, 14], [-1, 0, 0.3]) },
      { root: [0, 18, 0], pelvis: { pitch: 78 }, chest: { pitch: 80 }, head: { pitch: -15 }, legR: { kneeAt: [-22, 4, 7], foot: [-36, 18, 7], footDir: 'neutral' }, legL: { kneeAt: [-22, 4, -7], foot: [-36, 18, -7], footDir: 'neutral' }, ...hands([24, 5, 14], [-0.6, 0.8, 0.8]) },
    ],
    equip(sc) { E.mat(sc, -45, 45); },
  },
  CHEST_INCLINE_PUSHUP: {
    yaw: 26,
    frames: [
      { root: [0, 44, 0], pelvis: { pitch: 62 }, chest: { pitch: 62 }, head: { pitch: -15 }, legR: { foot: [-38, 9, 6], footDir: [0.4, -1, 0] }, legL: { foot: [-38, 9, -6], footDir: [0.4, -1, 0] }, ...hands([36, 27, 14], [-1, 0, 0.3]) },
      { root: [2, 37, 0], pelvis: { pitch: 70 }, chest: { pitch: 72 }, head: { pitch: -15 }, legR: { foot: [-38, 9, 6], footDir: [0.4, -1, 0] }, legL: { foot: [-38, 9, -6], footDir: [0.4, -1, 0] }, ...hands([36, 27, 15], [-0.6, 0.8, 0.8]) },
    ],
    equip(sc) { E.bench(sc, { x0: 28, x1: 58, top: 22, w: 14 }); },
  },
  CHEST_INCLINE_MACHINE_PRESS: {
    yaw: 30,
    frames: [
      { ...MSEAT, pelvis: { pitch: -22 }, chest: { pitch: -30 }, head: { pitch: 10 }, ...hands([2, 74, 17], [-0.2, -1, 0.6]) },
      { ...MSEAT, pelvis: { pitch: -22 }, chest: { pitch: -30 }, head: { pitch: 10 }, ...hands([22, 98, 12], [-0.2, -1, 0.6]) },
    ],
    equip(sc, J) {
      E.machineSeat(sc, { backPitch: -30, backX: -16, col: -34, colTop: 105 });
      for (const k of ['R', 'L']) { const g = J['grip' + k]; E.handle(sc, g, X, 8); E.tube(sc, [g, [g[0] - 12, g[1] + 22, g[2] * 1.15], [-30, 104, g[2]]], 1.6, { layer: k === 'L' ? 'back' : undefined, bias: -3 }); }
    },
  },
  CHEST_LOW_CABLE_FLY: {
    yaw: 60,
    frames: [
      stand({ ...split, chest: { pitch: 4 }, armR: { hand: [6, 50, 38], elbow: [0, -0.3, 1] }, armL: { hand: [6, 50, -38], elbow: [0, -0.3, -1] } }),
      stand({ ...split, chest: { pitch: 4 }, ...hands([30, 86, 3], [0, -1, 0.6]) }),
    ],
    equip(sc, J) { for (const k of ['R', 'L']) { const s = k === 'R' ? 1 : -1; E.handle(sc, J['grip' + k], Y, 6); E.cable(sc, J['grip' + k], [0, 8, s * 50]); E.cableColumn(sc, 0, s * 50, 8, { top: 40 }); } },
  },
  CHEST_DUMBBELL_FLOOR_PRESS: {
    yaw: 34, elev: 10,
    frames: [
      { ...SUPINE, ...HOOK, armR: { elbowAt: [-16, 4, 24], hand: [-14, 22, 18] }, armL: { elbowAt: [-16, 4, -24], hand: [-14, 22, -18] } },
      { ...SUPINE, ...HOOK, ...hands([-18, 38, 13], [0, -0.2, 1]) },
    ],
    equip(sc, J) { E.dumbbell(sc, J.gripR, Z, { bias: 3 }); E.dumbbell(sc, J.gripL, Z, { bias: 3 }); E.mat(sc, -60, 40); },
  },

  // ---------------- back ----------------
  LAT_PULLDOWN: {
    yaw: 34,
    frames: [
      { ...MSEAT, pelvis: { pitch: -4 }, chest: { pitch: -10 }, head: { pitch: -10 }, ...hands([4, 116, 28], [0, 0, 1]) },
      { ...MSEAT, pelvis: { pitch: -8 }, chest: { pitch: -18 }, head: { pitch: -8 }, ...hands([8, 88, 25], [-0.3, -1, 1]) },
    ],
    equip(sc, J) {
      E.machineSeat(sc, { back: false, col: -18, colTop: 140 });
      E.box(sc, [24, 41, 0], [4, 2.5, 14], {}, { bias: 6 });
      const g = mid(J);
      E.tube(sc, [add(J.gripR, [0, 0, 9]), add(J.gripL, [0, 0, -9])], 1.3, { pieces: 4, bias: 3 });
      E.cable(sc, g, [g[0], 140, 0]);
      E.box(sc, [-6, 140, 0], [16, 2, 4], {}, { layer: 'back' });
    },
  },
  BACK_ONE_ARM_LAT_PULLDOWN: {
    yaw: 34,
    frames: [
      { ...MSEAT, chest: { pitch: -8 }, armR: { hand: [6, 116, 14], elbow: [0, 0, 1] }, armL: { hand: [16, 38, -10] } },
      { ...MSEAT, chest: { pitch: -10, roll: 6 }, armR: { hand: [6, 88, 18], elbow: [-0.3, -1, 1] }, armL: { hand: [16, 38, -10] } },
    ],
    equip(sc, J) {
      E.machineSeat(sc, { back: false, col: -18, colTop: 140 });
      E.box(sc, [24, 41, 0], [4, 2.5, 14], {}, { bias: 6 });
      E.handle(sc, J.gripR, X, 6); E.cable(sc, J.gripR, [J.gripR[0], 140, J.gripR[2]]);
      E.box(sc, [-6, 140, 0], [16, 2, 4], {}, { layer: 'back' });
    },
  },
  BACK_ONE_ARM_DUMBBELL_ROW: {
    yaw: 24, elev: 24,
    frames: [0, 1].map((k) => ({
      root: [-6, 45, 0], pelvis: { pitch: 80 }, chest: { pitch: 84 }, head: { pitch: -20 },
      legL: { kneeAt: [-6, 27, -6], foot: [-30, 27, -6], footDir: [-1, -0.2, 0] }, legR: { foot: F(-20, 17), knee: [1, 0, 0.3] },
      armL: { hand: [28, 26, -8], elbow: [-1, 0, -0.3] },
      armR: k ? { hand: [6, 46, 13], elbow: [-1, 0.6, 0.3] } : { upper: { p: 0, a: 4 }, fore: { p: 0, a: 2 } },
    })),
    equip(sc, J) { E.bench(sc, { x0: -36, x1: 34, top: 22, z: -6 }); E.dumbbell(sc, J.gripR, X, { bias: 3 }); },
  },
  BACK_BENT_OVER_ONE_ARM_ROW: {
    yaw: 30,
    frames: [0, 1].map((k) => ({
      root: [-6, 48, 0], pelvis: { pitch: 66 }, chest: { pitch: 72 }, head: { pitch: -25 }, legR: { foot: F(0, 12), knee: [1, 0, 0.2] }, legL: { foot: F(-14, -10), knee: [1, 0, 0] },
      armL: { hand: [24, 46, -10], elbow: [-1, 0, -0.3] },
      armR: k ? { hand: [6, 46, 11], elbow: [-1, 0.5, 0.3] } : { upper: { p: 2, a: 2 }, fore: { p: 2, a: 1 } },
    })),
    equip(sc, J) {
      const g = J.gripR;
      E.tube(sc, [[-70, 2, 4], add(g, [10, 1, 0])], 1.4, { pieces: 4, layer: 'back' });
      E.plate(sc, add(g, [8, 1, 0]), norm(sub(add(g, [6, 0, 0]), [-70, 2, 4])), 10, 3.4, { layer: 'back', bias: 1 });
    },
  },
  BACK_SEATED_MACHINE_ROW: {
    yaw: 30,
    frames: [
      { ...MSEAT, pelvis: { pitch: 8 }, chest: { pitch: 12 }, ...hands([40, 70, 9], [0, -1, 0.4]) },
      { ...MSEAT, pelvis: { pitch: -2 }, chest: { pitch: -4 }, ...hands([14, 68, 14], [-1, 0, 0.5]) },
    ],
    equip(sc, J) {
      E.machineSeat(sc, { back: false, col: 52, colTop: 110 });
      E.pad(sc, [20, 66, 0], 2.6, 12, 9, -2, { layer: undefined, bias: -14 });
      for (const k of ['R', 'L']) { const g = J['grip' + k]; E.handle(sc, g, Y, 8); E.tube(sc, [g, [48, g[1] + 2, g[2]]], 1.6, { layer: 'back' }); }
    },
  },
  BACK_CHEST_SUPPORTED_DB_ROW: {
    yaw: 30,
    frames: [0, 1].map((k) => ({
      root: [-14, 44, 0], pelvis: { pitch: 48 }, chest: { pitch: 50 }, head: { pitch: -25 },
      legR: { foot: F(-30, 10), knee: [1, 0, 0] }, legL: { foot: F(-30, -10), knee: [1, 0, 0] },
      ...(k ? hands([4, 58, 16], [-1, 0.5, 0.5]) : armsA({ p: 0, a: 6 }, { p: 0, a: 4 })),
    })),
    equip(sc, J) {
      E.pad(sc, [5, 45, 0], 2.6, 23, 10, 48, { layer: 'back' });
      E.post(sc, -10, 0, 0, 40, 2.2); E.box(sc, [-10, 1.2, 0], [20, 1.2, 12], {}, { layer: 'back' });
      for (const k of ['R', 'L']) E.dumbbell(sc, J['grip' + k], Z, { bias: 3 });
    },
  },
  BACK_BAND_ROW: {
    yaw: 26, elev: 8,
    frames: [
      { ...FLOOR_SIT, chest: { pitch: 8 }, ...hands([34, 30, 9], [0, -1, 0.3]) },
      { ...FLOOR_SIT, chest: { pitch: -4 }, ...hands([10, 30, 15], [-1, 0, 0.6]) },
    ],
    equip(sc, J) { for (const k of ['R', 'L']) E.tube(sc, [J['grip' + k], add(J['toe' + k], [0, 0, 0])], 0.8, { bias: 3 }); E.mat(sc, -35, 60); },
  },
  BACK_PRONE_YTW: {
    yaw: 30, elev: 30,
    frames: [
      { ...PRONE, chest: { pitch: 84 }, head: { pitch: -10 }, armR: { upper: { p: 100, a: 36 }, fore: { p: 100, a: 36 } }, armL: { upper: { p: 100, a: 36 }, fore: { p: 100, a: 36 } } },
      { ...PRONE, chest: { pitch: 84 }, head: { pitch: -10 }, armR: { upper: { p: 120, a: 80 }, fore: { p: 120, a: 80 } }, armL: { upper: { p: 120, a: 80 }, fore: { p: 120, a: 80 } } },
    ],
    equip(sc) { E.mat(sc, -60, 50, { w: 26 }); },
  },

  // ---------------- abs ----------------
  ABS_SITUP: {
    yaw: 22,
    frames: [
      { ...SUPINE, ...HOOK, armR: { hand: [-14, 22, -4], elbow: [0, 1, 0.5] }, armL: { hand: [-14, 22, 4], elbow: [0, 1, -0.5] } },
      { ...SUPINE, ...HOOK, pelvis: { pitch: -28 }, chest: { pitch: -8 }, head: { pitch: 14 }, armR: { hand: [15, 44, -3], elbow: [1, 0, 1] }, armL: { hand: [15, 44, 3], elbow: [1, 0, -1] } },
    ],
    equip(sc) { E.mat(sc, -60, 40); },
  },
  ABS_PLANK: {
    yaw: 24,
    frames: [
      { root: [0, 20, 0], pelvis: { pitch: 60 }, chest: { pitch: 72 }, head: { pitch: -15 }, legR: { kneeAt: [-18, 4, 7], foot: [-40, 6, 7], footDir: [-1, -0.2, 0] }, legL: { kneeAt: [-18, 4, -7], foot: [-40, 6, -7], footDir: [-1, -0.2, 0] }, armR: { elbowAt: [26, 4, 11], hand: [40, 4, 6] }, armL: { elbowAt: [26, 4, -11], hand: [40, 4, -6] } },
      { root: [0, 21, 0], pelvis: { pitch: 79 }, chest: { pitch: 80 }, head: { pitch: -15 }, legR: { foot: [-47, 11, 6], footDir: [0.15, -1, 0] }, legL: { foot: [-47, 11, -6], footDir: [0.15, -1, 0] }, armR: { elbowAt: [28, 4, 11], hand: [42, 4, 6] }, armL: { elbowAt: [28, 4, -11], hand: [42, 4, -6] } },
    ],
    equip(sc) { E.mat(sc, -60, 50); },
  },
  ABS_PLANK_SHOULDER_TAP: {
    yaw: 30,
    frames: [plank({ ...feet([-47, 11, 10], undefined, { footDir: [0.15, -1, 0] }) }), plank({ ...feet([-47, 11, 10], undefined, { footDir: [0.15, -1, 0] }), armR: { hand: [27, 30, -9], elbow: [0, -1, 1] } })],
    equip(sc) { E.mat(sc, -60, 45); },
  },
  ABS_MOUNTAIN_CLIMBER: {
    yaw: 24,
    frames: [1, -1].map((s) => ({
      ...PLANK_HI,
      ['leg' + (s > 0 ? 'R' : 'L')]: { foot: [-6, 12, 7 * s], knee: [0.3, -1, 0], footDir: [0.3, -1, 0] },
      ['leg' + (s > 0 ? 'L' : 'R')]: { foot: [-47, 11, -6 * s], footDir: [0.15, -1, 0] },
    })),
    equip(sc) { E.mat(sc, -60, 45); },
  },
  ABS_RUSSIAN_TWIST: {
    yaw: 52, elev: 10,
    frames: [1, -1].map((s) => ({
      root: [0, 9, 0], pelvis: { pitch: -34 }, chest: { pitch: -30, twist: 30 * s }, head: { yaw: 20 * s, pitch: 10 },
      ...feet([24, 14, 8], [0.3, 1, 0], { footDir: 'neutral' }),
      ...hands([12 , 34, 22 * s], [0, -1, 0]),
    })),
    equip(sc, J) { E.mat(sc, -40, 45); },
  },
  ABS_HANGING_LEG_RAISE: {
    yaw: 30,
    frames: [
      stand({ root: [0, 66, 0], ...hands([2, 129, 18], [0, 0, 1]), ...legsA({ p: 2, a: 3 }, { p: 0, a: 2 }, { footDir: 'neutral' }) }),
      stand({ root: [-2, 66, 0], pelvis: { pitch: -10 }, ...hands([2, 129, 18], [0, 0, 1]), ...legsA({ p: 90, a: 3 }, { p: 92, a: 2 }, { footDir: 'neutral' }) }),
    ],
    equip(sc) { E.pullupBar(sc, [2, 132, 0], { half: 34, posts: false }); },
  },
  ABS_CAPTAINS_CHAIR_KNEE_RAISE: {
    yaw: 48,
    frames: [
      stand({ root: [0, 66, 0], ...legsA({ p: 4, a: 3 }, { p: 2, a: 2 }, { footDir: 'neutral' }), armR: { elbowAt: [-2, 76, 16], hand: [14, 78, 16] }, armL: { elbowAt: [-2, 76, -16], hand: [14, 78, -16] } }),
      stand({ root: [0, 66, 0], pelvis: { pitch: -8 }, ...legsA({ p: 100, a: 4 }, { p: 10, a: 3 }, { footDir: 'neutral' }), armR: { elbowAt: [-2, 76, 16], hand: [14, 78, 16] }, armL: { elbowAt: [-2, 76, -16], hand: [14, 78, -16] } }),
    ],
    equip(sc) { E.captainsChair(sc, 2, 72); },
  },
  ABS_CRUNCH_MACHINE: {
    yaw: 30,
    frames: [
      { ...MSEAT, pelvis: { pitch: -4 }, chest: { pitch: -4 }, ...hands([8, 88, 14], [0, -1, 0.5]) },
      { ...MSEAT, pelvis: { pitch: 18 }, chest: { pitch: 48 }, head: { pitch: 15 }, ...hands([28, 74, 14], [0, -1, 0.5]) },
    ],
    equip(sc, J) {
      E.machineSeat(sc, { backPitch: -4, col: -24, colTop: 105 });
      for (const k of ['R', 'L']) { const g = J['grip' + k]; E.handle(sc, g, Y, 8); E.tube(sc, [g, [-14, 98, g[2] * 1.1], [-22, 100, g[2]]], 1.6, { layer: k === 'L' ? 'back' : undefined, bias: -2 }); }
    },
  },
  ABS_DEAD_BUG: {
    yaw: 30, elev: 14,
    frames: [
      { ...SUPINE, head: { pitch: 10 }, ...legsA({ p: 180, a: 4 }, { p: 90, a: 3 }, { footDir: 'neutral' }), ...armsA({ p: 180, a: 8 }, { p: 180, a: 6 }) },
      { ...SUPINE, head: { pitch: 10 }, legR: { thigh: { p: 180, a: 4 }, shin: { p: 90, a: 3 }, footDir: 'neutral' }, legL: { thigh: { p: 98, a: 4 }, shin: { p: 96, a: 3 }, footDir: 'neutral' }, armR: { upper: { p: -98, a: 8 }, fore: { p: -96, a: 6 } }, armL: { upper: { p: 180, a: 8 }, fore: { p: 180, a: 6 } } },
    ],
    equip(sc) { E.mat(sc, -70, 45); },
  },
  ABS_HOLLOW_HOLD: {
    yaw: 24, elev: 8,
    frames: [
      { ...SUPINE, ...armsA({ p: -92, a: 8 }, { p: -92, a: 6 }) },
      { ...SUPINE, root: [0, 7, 0], pelvis: { pitch: -88 }, chest: { pitch: -66 }, head: { pitch: 15 }, ...legsA({ p: 112, a: 3 }, { p: 112, a: 2 }, { footDir: 'neutral' }), ...armsA({ p: -112, a: 8 }, { p: -112, a: 6 }) },
    ],
    equip(sc) { E.mat(sc, -70, 55); },
  },
  ABS_BIRD_DOG: {
    yaw: 26,
    frames: [ALL4, pose(ALL4, { armR: { upper: { p: 96, a: 6 }, fore: { p: 96, a: 5 } }, legL: { thigh: { p: -92, a: 4 }, shin: { p: -92, a: 3 }, footDir: 'neutral' } })],
    equip(sc) { E.mat(sc, -60, 60); },
  },
  ABS_PALLOF_PRESS: {
    yaw: 38,
    frames: [
      stand({ root: [0, 52, 0], ...feet(F(2, 12), [1, 0, 0.3]), ...hands([16, 76, 2], [-0.5, -1, 0.5]) }),
      stand({ root: [0, 52, 0], ...feet(F(2, 12), [1, 0, 0.3]), ...hands([36, 78, 1], [0, -1, 0.5]) }),
    ],
    equip(sc, J) { const g = mid(J); E.handle(sc, g, Y, 7); E.cable(sc, g, [6, 78, -52]); E.cableColumn(sc, 6, -52, 78, { top: 115 }); },
  },
  ABS_CABLE_WOODCHOP: {
    yaw: 54,
    frames: [
      stand({ ...feet(F(2, 13)), pelvis: { twist: 20 }, chest: { twist: 40 }, head: { yaw: 30 }, ...{ armR: { hand: [6, 112, 30] }, armL: { hand: [6, 108, 24] } } }),
      stand({ root: [-2, 50, 0], ...feet(F(2, 13), [1, 0, 0.3]), pelvis: { pitch: 10, twist: -18 }, chest: { pitch: 18, twist: -40 }, head: { yaw: -25 }, ...{ armR: { hand: [16, 52, -22] }, armL: { hand: [14, 50, -26] } } }),
    ],
    equip(sc, J) { const g = mid(J); E.handle(sc, g, Y, 7); E.cable(sc, g, [4, 128, 46]); E.cableColumn(sc, 4, 46, 128, { top: 135 }); },
  },

  // ---------------- legs ----------------
  LEGS_SUMO_DEADLIFT: {
    yaw: 50,
    frames: [
      { root: [-8, 34, 0], pelvis: { pitch: 40 }, chest: { pitch: 46 }, head: { pitch: -25 }, ...feet(F(4, 20), [0.6, 0, 1], { toeOut: 30 }), ...hands([8, 20, 9], [0, 0, 1]) },
      stand({ ...feet(F(4, 20), undefined, { toeOut: 30 }), ...hands([6, 50, 9], [-1, 0, 0.3]) }),
    ],
    equip(sc, J) { E.barbell(sc, mid(J), Z, { bias: 3 }); },
  },
  LEGS_GLUTE_HAM_RAISE: {
    yaw: 24,
    frames: [
      { root: [25, 42, 0], pelvis: { pitch: 92 }, chest: { pitch: 96 }, head: { pitch: -10 }, legR: { kneeAt: [0, 40, 7], foot: [-23, 44, 7], footDir: 'neutral' }, legL: { kneeAt: [0, 40, -7], foot: [-23, 44, -7], footDir: 'neutral' }, ...hands([34, 50, 8], [0, -1, 1]) },
      { root: [2, 65, 0], pelvis: { pitch: 2 }, chest: { pitch: 4 }, legR: { kneeAt: [0, 40, 7], foot: [-23, 44, 7], footDir: 'neutral' }, legL: { kneeAt: [0, 40, -7], foot: [-23, 44, -7], footDir: 'neutral' }, ...hands([12, 80, 8], [0, -1, 1]) },
    ],
    equip(sc) {
      E.box(sc, [4, 33, 0], [10, 3, 10], { pitch: 0 }, { layer: 'back' });
      E.box(sc, [-28, 44, 0], [2, 7, 10], {}, { layer: 'back' });
      E.tube(sc, [[-28, 36, 0], [-20, 2, 0]], 2.2, { layer: 'back' });
      E.tube(sc, [[4, 30, 0], [8, 2, 0]], 2.2, { layer: 'back' });
      E.tube(sc, [[-34, 2, 0], [24, 2, 0]], 2, { layer: 'back' });
    },
  },
  LEGS_BULGARIAN_SPLIT_SQUAT: {
    yaw: 24,
    frames: [
      stand({ root: [6, 52, 0], legR: { foot: F(16, 8), knee: [1, 0, 0] }, legL: { foot: [-32, 26, -8], footDir: [-1, 0.3, 0] }, ...armsA({ p: 0, a: 10 }, { p: 0, a: 8 }) }),
      stand({ root: [2, 32, 0], chest: { pitch: 12 }, legR: { foot: F(16, 8), knee: [1, 0, 0] }, legL: { foot: [-32, 26, -8], footDir: [-1, 0.3, 0], knee: [0, -1, 0] }, ...armsA({ p: 0, a: 10 }, { p: 0, a: 8 }) }),
    ],
    equip(sc, J) { E.bench(sc, { x0: -52, x1: -26, top: 22 }); for (const k of ['R', 'L']) E.dumbbell(sc, J['grip' + k], X, { bias: 3 }); },
  },
  LEGS_BODYWEIGHT_SQUAT: {
    yaw: 28,
    frames: [stand({ ...feet(F(2, 10)) }), { root: [-15, 31, 0], pelvis: { pitch: 42 }, chest: { pitch: 34 }, head: { pitch: -20 }, ...feet(F(3, 11), [1, 0, 0.35]), ...hands([28, 78, 10], [0, -1, 0.3]) }],
  },
  LEGS_JUMP_SQUAT: {
    yaw: 28,
    frames: [
      { root: [-14, 33, 0], pelvis: { pitch: 42 }, chest: { pitch: 40 }, head: { pitch: -25 }, ...feet(F(3, 11), [1, 0, 0.35]), ...armsA({ p: -30, a: 8 }, { p: -25, a: 6 }) },
      stand({ root: [0, 72, 0], ...legsA({ p: 4, a: 4 }, { p: -4, a: 3 }, { footDir: 'point' }), ...armsA({ p: 20, a: 12 }, { p: 18, a: 10 }) }),
    ],
  },
  LEGS_BODYWEIGHT_REVERSE_LUNGE: {
    yaw: 26,
    frames: [
      stand({ ...hands([4, 66, 15], [-1, -0.3, 1]) }),
      stand({ root: [0, 31, 0], legR: { foot: F(20, 8), knee: [1, 0, 0] }, legL: { foot: [-30, 7, -8], knee: [0, -1, 0], footDir: [1, -0.6, 0] }, ...hands([4, 42, 15], [-1, -0.3, 1]) }),
    ],
  },
  LEGS_LATERAL_LUNGE: {
    yaw: 70,
    frames: [
      stand({ ...hands([16, 76, 3], [0, -1, 1]) }),
      { root: [-8, 34, 10], pelvis: { pitch: 30 }, chest: { pitch: 30 }, head: { pitch: -15 }, legR: { foot: F(4, 30), knee: [1, 0, 0.5] }, legL: { foot: F(2, -24) }, ...hands([22, 60, 13], [0, -1, 1]) },
    ],
  },
  LEGS_DB_ROMANIAN_DEADLIFT: {
    yaw: 24,
    frames: [
      stand({ ...armsA({ p: 4, a: 4 }, { p: 6, a: 2 }) }),
      { root: [-12, 52, 0], pelvis: { pitch: 72 }, chest: { pitch: 76 }, head: { pitch: -30 }, ...feet(F(0, 8), [1, 0, 0.1]), ...armsA({ p: 0, a: 4 }, { p: 0, a: 2 }) },
    ],
    equip(sc, J) { for (const k of ['R', 'L']) E.dumbbell(sc, J['grip' + k], Z, { bias: 3 }); },
  },
  LEGS_WALL_SIT: {
    yaw: 26,
    frames: [
      stand({ root: [-2, 55, 0], ...feet(F(4, 10)) }),
      { root: [-2, 31, 0], pelvis: { pitch: -2 }, chest: { pitch: -2 }, ...feet(F(24, 10), [1, 0.2, 0.2]), ...hands([22, 34, 15], [-1, 0, 0.3]) },
    ],
    equip(sc) { E.box(sc, [-14, 65, 0], [2, 65, 28], {}, { layer: 'back' }); },
  },
  LEGS_DB_CALF_RAISE: {
    yaw: 26,
    frames: [
      stand({ root: [0, 60, 0], ...feet(F(0, 8, 11)), ...armsA({ p: 2, a: 8 }, { p: 2, a: 6 }) }),
      stand({ root: [0, 67, 0], ...feet(F(4, 8, 18), undefined, { footDir: [1, -0.85, 0] }), ...armsA({ p: 2, a: 8 }, { p: 2, a: 6 }) }),
    ],
    equip(sc, J) { E.box(sc, [6, 2.5, 0], [8, 2.5, 18], {}, { layer: 'back' }); for (const k of ['R', 'L']) E.dumbbell(sc, J['grip' + k], X, { bias: 3 }); },
  },
  LEGS_SINGLE_LEG_CALF_RAISE: {
    yaw: 26,
    frames: [
      stand({ root: [0, 60, 0], legR: { foot: F(0, 8, 11) }, legL: { foot: [-12, 30, -8], footDir: 'neutral', knee: [1, 0, 0] }, armR: { hand: [30, 84, 12], elbow: [0, -1, 0.3] } }),
      stand({ root: [0, 67, 0], legR: { foot: F(4, 8, 18), footDir: [1, -0.85, 0] }, legL: { foot: [-12, 37, -8], footDir: 'neutral', knee: [1, 0, 0] }, armR: { hand: [30, 88, 12], elbow: [0, -1, 0.3] } }),
    ],
    equip(sc) { E.box(sc, [6, 2.5, 0], [8, 2.5, 18], {}, { layer: 'back' }); E.box(sc, [36, 65, 0], [2, 65, 28], {}, { layer: 'back' }); },
  },
};
