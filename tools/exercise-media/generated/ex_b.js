// Cardio and stretching.
import * as E from './equipment.js';
import { Z, X, Y, F, mz, HANG, STAND, pose, hands, feet, armsA, legsA, SUPINE, HOOK, PRONE, ALL4, PLANK_HI, SEAT, FLOOR_SIT, stride, add, mul, sub, norm, lerp } from './lib.js';

const lift = (p, dy) => ({ ...p, root: add(p.root, [0, dy, 0]) });
/** Stride raised onto a machine deck of height h. */
const onDeck = (s, h, opts) => {
  const p = stride(s, opts);
  const out = { ...p, root: add(p.root, [0, h, 0]) };
  return out;
};
/** Seated on a bike saddle: pedal angle a (deg), crank centre c, radius r. */
function pedal(J0, c, r, a) { return [c[0] + Math.cos(a * Math.PI / 180) * r, c[1] + Math.sin(a * Math.PI / 180) * r, c[2]]; }
const bikeRider = (a, { root = [-11, 55, 0], c = [6, 19], r = 8, handsAt = [23, 66, 9], pitch = 30 } = {}) => ({
  root, pelvis: { pitch: pitch * 0.7 }, chest: { pitch }, head: { pitch: -pitch * 0.6 },
  legR: { foot: pedal(null, [c[0], c[1] + 3, 7], r, a), knee: [1, 0.3, 0], footDir: 'neutral' },
  legL: { foot: pedal(null, [c[0], c[1] + 3, -7], r, a + 180), knee: [1, 0.3, 0], footDir: 'neutral' },
  ...hands(handsAt, [-0.5, -1, 0.4]),
});
const treadRun = (s, inc = 0, run = true) => {
  const p = stride(s, { run, y: run ? 53 : 55, lean: run ? 10 : 3, reach: run ? 1 : 0.9 });
  return { ...p, root: add(p.root, [0, 7 + inc, 0]) };
};
/** Ground-contact walking/running with feet lifted by deck height. */
function liftFeet(p, h) {
  const q = { ...p };
  for (const k of ['legR', 'legL']) if (q[k]?.foot) q[k] = { ...q[k], foot: add(q[k].foot, [0, h, 0]) };
  return q;
}

export const EX_B = {
  // ---------------- cardio ----------------
  CARDIO_TREADMILL_RUN: { yaw: 22, frames: [treadRun(1), treadRun(-1)], equip(sc) { E.treadmill(sc, -48, 38); } },
  CARDIO_TREADMILL_WALK: { yaw: 22, frames: [liftFeet(treadRun(1, 0, false), 7), liftFeet(treadRun(-1, 0, false), 7)], equip(sc) { E.treadmill(sc, -48, 38); } },
  CARDIO_INCLINE_WALK: {
    yaw: 22,
    frames: [1, -1].map((s) => {
      const p = liftFeet(treadRun(s, 0, false), 0);
      const q = { ...p, root: add(p.root, [2, 8, 0]), chest: { pitch: 10 }, pelvis: { pitch: 6 } };
      q.legR = { ...q.legR, foot: add(q.legR.foot, [0, q.legR.foot[0] > 0 ? 15 : 9, 0]) };
      q.legL = { ...q.legL, foot: add(q.legL.foot, [0, q.legL.foot[0] > 0 ? 15 : 9, 0]) };
      return q;
    }),
    equip(sc) { E.treadmill(sc, -48, 38, { incline: 12 }); },
  },
  CARDIO_STATIONARY_BIKE: { yaw: 22, frames: [bikeRider(-60), bikeRider(120)], equip(sc) { E.bike(sc); } },
  CARDIO_AIR_BIKE_MACHINE: {
    yaw: 22,
    frames: [0, 1].map((k) => {
      const p = bikeRider(k ? 120 : -60, { pitch: 18 });
      return { ...p, armR: { hand: k ? [12, 62, 12] : [28, 70, 12], elbow: [-1, -0.5, 0.3] }, armL: { hand: k ? [28, 70, -12] : [12, 62, -12], elbow: [-1, -0.5, -0.3] } };
    }),
    equip(sc, J) {
      E.bike(sc, { fan: true, by: 62 });
      for (const g of [J.gripR, J.gripL]) E.tube(sc, [g, [g[0] + 6, 22, g[2] * 0.7]], 1.6, { layer: g[2] < 0 ? 'back' : undefined, bias: -2 });
    },
  },
  CARDIO_RECUMBENT_BIKE: {
    yaw: 22,
    frames: [0, 180].map((a) => ({
      root: [-6, 31, 0], pelvis: { pitch: -18 }, chest: { pitch: -22 }, head: { pitch: 10 },
      legR: { foot: pedal(null, [38, 25, 8], 8, a), knee: [0, 1, 0], footDir: 'neutral' },
      legL: { foot: pedal(null, [38, 25, -8], 8, a + 180), knee: [0, 1, 0], footDir: 'neutral' },
      ...hands([2, 32, 16], [-1, 0, 0.4]),
    })),
    equip(sc) { E.recumbentBike(sc); },
  },
  CARDIO_ELLIPTICAL: {
    yaw: 22,
    frames: [1, -1].map((s) => ({
      root: [0, 69, 0], pelvis: { pitch: 4 }, chest: { pitch: 6 },
      legR: { foot: [s * 12, 18 + s * 3, 8], knee: [1, 0, 0] }, legL: { foot: [-s * 12, 18 - s * 3, -8], knee: [1, 0, 0] },
      armR: { hand: [s > 0 ? 18 : 30, 86, 14], elbow: [-1, -1, 0.3] }, armL: { hand: [s > 0 ? 30 : 18, 86, -14], elbow: [-1, -1, -0.3] },
    })),
    equip(sc, J) {
      E.elliptical(sc);
      for (const k of ['R', 'L']) {
        const a = J['an' + k], g = J['grip' + k], s = k === 'R' ? 1 : -1;
        E.box(sc, add(a, [3, -4.5, 0]), [9, 1.2, 4], {}, { layer: s < 0 ? 'back' : undefined, bias: -3 });
        E.tube(sc, [add(g, [0, 8, 0]), add(g, [0, -6, 0]), [34, 26, s * 6]], 1.6, { layer: s < 0 ? 'back' : undefined, bias: 2 });
      }
    },
  },
  CARDIO_ROWING: {
    yaw: 22,
    frames: [
      { root: [-12, 19, 0], pelvis: { pitch: 20 }, chest: { pitch: 28 }, head: { pitch: -15 }, ...feet([26, 15, 7], [0.2, 1, 0.1], { footDir: [0.6, 1, 0] }), ...hands([28, 30, 9], [0, -1, 0.5]) },
      { root: [-34, 19, 0], pelvis: { pitch: -22 }, chest: { pitch: -26 }, head: { pitch: 15 }, ...feet([26, 15, 7], [0.2, 1, 0.1], { footDir: [0.6, 1, 0] }), ...hands([-22, 37, 10], [-1, -0.4, 0.6]) },
    ],
    equip(sc, J, i) {
      E.rower(sc, i ? -36 : -14);
      const g = lerp(J.gripR, J.gripL, 0.5);
      E.handle(sc, g, Z, 20, { bias: 3 });
      E.cable(sc, g, [44, 18, 0], { layer: undefined, bias: -4 });
    },
  },
  CARDIO_ROPE_JUMPING: {
    yaw: 66,
    frames: [
      { ...STAND, ...feet(F(0, 5), undefined, { footDir: [1, -0.4, 0] }), root: [0, 56, 0], ...hands([6, 54, 22], [-1, 0, 0.5]) },
      { ...STAND, root: [0, 63, 0], legR: { thigh: { p: 8, a: 2 }, shin: { p: -6, a: 2 }, footDir: 'point' }, legL: { thigh: { p: 8, a: 2 }, shin: { p: -6, a: 2 }, footDir: 'point' }, ...hands([6, 60, 22], [-1, 0, 0.5]) },
    ],
    equip(sc, J, i) {
      const pts = [];
      const gR = J.gripR, gL = J.gripL;
      for (let k = 0; k <= 16; k++) {
        const t = k / 16, ang = Math.PI * t;
        const z = gR[2] + (gL[2] - gR[2]) * t;
        const sag = Math.sin(ang);
        pts.push(i === 0 ? [gR[0] - 4 - sag * 10, gR[1] + sag * 76, z] : [gR[0] + sag * 3, gR[1] - sag * 58, z]);
      }
      E.tube(sc, pts, 0.6, { pieces: 4, layer: i === 0 ? 'back' : undefined });
      E.handle(sc, gR, Y, 6); E.handle(sc, gL, Y, 6);
    },
  },
  CARDIO_STAIRMASTER: {
    yaw: 22,
    frames: [1, -1].map((s) => ({
      root: [2, 72, 0], pelvis: { pitch: 8 }, chest: { pitch: 10 },
      legR: { foot: [8, s > 0 ? 26 : 12, 8], knee: [1, 0, 0] }, legL: { foot: [8, s > 0 ? 12 : 26, -8], knee: [1, 0, 0] },
      ...hands([30, 66, 14], [-1, -1, 0.3]),
    })),
    equip(sc, J) {
      E.stepper(sc, { x: 0 });
      for (const k of ['R', 'L']) E.box(sc, add(J['an' + k], [3, -4.6, 0]), [9, 1.3, 5], {}, { layer: k === 'L' ? 'back' : undefined, bias: -3 });
    },
  },
  CARDIO_STEP_MILL: {
    yaw: 30,
    frames: [1, -1].map((s) => ({
      root: [6, 75, 0], pelvis: { pitch: 10 }, chest: { pitch: 12 },
      legR: { foot: s > 0 ? [24, 26, 8] : [12, 16, 8], knee: [1, 0, 0] }, legL: { foot: s > 0 ? [12, 16, -8] : [24, 26, -8], knee: [1, 0, 0] },
      ...hands([22, 70, 17], [-1, -1, 0.3]),
    })),
    equip(sc) { E.stairs(sc, { x: 0, steps: 3, rise: 10, run: 12 }); },
  },
  CARDIO_TRAIL_RUN: { yaw: 22, frames: [stride(1, { lean: 12 }), stride(-1, { lean: 12 })] },
  CARDIO_HIGH_KNEES: {
    yaw: 22,
    frames: [1, -1].map((s) => {
      const up = s > 0 ? 'R' : 'L', dn = s > 0 ? 'L' : 'R';
      return {
        root: [0, 56, 0], pelvis: { pitch: -4 }, chest: { pitch: -2 },
        ['leg' + up]: { thigh: { p: 92, a: 3 }, shin: { p: 0, a: 2 }, footDir: 'point' },
        ['leg' + dn]: { foot: F(0, s > 0 ? -8 : 8, 7), footDir: [1, -0.5, 0] },
        ['arm' + up]: { upper: { p: -30, a: 8 }, fore: { p: 60, a: 4 } },
        ['arm' + dn]: { upper: { p: 45, a: 8 }, fore: { p: 135, a: -4 } },
      };
    }),
  },
  CARDIO_PROWLER_SPRINT: {
    yaw: 20,
    frames: [1, -1].map((s) => ({
      root: [0, 40, 0], pelvis: { pitch: 66 }, chest: { pitch: 72 }, head: { pitch: -40 },
      ['leg' + (s > 0 ? 'R' : 'L')]: { foot: F(14, 8 * s), knee: [1, 0, 0] },
      ['leg' + (s > 0 ? 'L' : 'R')]: { foot: [-42, 9, -8 * s], footDir: [1, -0.7, 0] },
      ...hands([48, 21, 9], [0, 0, 1]),
    })),
    equip(sc) { E.sled(sc, 72, { handleY: 18, low: true }); },
  },
  CARDIO_BURPEE: {
    yaw: 22,
    frames: [
      PLANK_HI,
      { ...STAND, root: [0, 63, 0], legR: { thigh: { p: 6, a: 4 }, shin: { p: -6, a: 3 }, footDir: 'point' }, legL: { thigh: { p: 6, a: 4 }, shin: { p: -6, a: 3 }, footDir: 'point' }, ...armsA({ p: 172, a: 14 }, { p: 176, a: 10 }), head: { pitch: -8 } },
    ],
  },
  CARDIO_JUMPING_JACK: {
    yaw: 72, elev: 4,
    frames: [
      pose(STAND, { legR: { foot: F(0, 6) }, legL: { foot: F(0, -6) }, ...armsA({ p: 0, a: 8 }, { p: 0, a: 6 }) }),
      pose(STAND, {
        root: [0, 57, 0], legR: { foot: F(2, 24, 8), footDir: 'point' }, legL: { foot: F(2, -24, 8), footDir: 'point' },
        ...armsA({ p: 0, a: 150 }, { p: 0, a: 165 }), head: { pitch: -5 },
      }),
    ],
  },
  CARDIO_BATTLE_ROPE: {
    yaw: 24,
    frames: [0, 1].map((k) => ({
      root: [-6, 45, 0], pelvis: { pitch: 26 }, chest: { pitch: 24 }, head: { pitch: -18 }, ...feet(F(4, 13), [1, 0, 0.3]),
      ...hands(k ? [26, 72, 10] : [28, 42, 10], [-0.6, -1, 0.5]),
    })),
    equip(sc, J, i) {
      for (const k of ['R', 'L']) {
        const g = J['grip' + k], pts = [];
        for (let n = 0; n <= 24; n++) {
          const t = n / 24, x = g[0] + t * 95;
          const amp = (1 - t * 0.6) * 12;
          const y = 4 + (g[1] - 4) * Math.pow(1 - t, 3) + Math.sin(t * Math.PI * 3 + (i ? Math.PI : 0)) * amp * Math.min(1, t * 4);
          pts.push([x, Math.max(2, y), g[2] * (1 - t * 0.6)]);
        }
        E.tube(sc, pts, 1.6, { pieces: 4, layer: k === 'L' ? 'back' : undefined, bias: -6 });
      }
    },
  },
  CARDIO_SHADOW_BOXING: {
    yaw: 36,
    frames: [
      { root: [0, 52, 0], pelvis: { pitch: 6, twist: 18 }, chest: { pitch: 8, twist: 22 }, head: { pitch: 10, yaw: -20 }, legL: { foot: F(14, -9), knee: [1, 0, 0] }, legR: { foot: [-14, 8, 10], footDir: [1, -0.5, 0.3] }, armL: { hand: [14, 86, -6], elbow: [0.2, -1, -0.4] }, armR: { hand: [12, 86, 4], elbow: [0, -1, 0.5] } },
      { root: [2, 52, 0], pelvis: { pitch: 6, twist: 10 }, chest: { pitch: 10, twist: 6 }, head: { pitch: 10, yaw: -8 }, legL: { foot: F(14, -9), knee: [1, 0, 0] }, legR: { foot: [-14, 8, 10], footDir: [1, -0.5, 0.3] }, armL: { hand: [44, 88, -6], elbow: [0, -1, -0.4] }, armR: { hand: [12, 86, 4], elbow: [0, -1, 0.5] } },
    ],
  },

  // ---------------- stretching ----------------
  STRETCH_HAMSTRING: {
    yaw: 22, elev: 10,
    frames: [
      { ...SUPINE, legR: { thigh: { p: 140, a: 3 }, shin: { p: 140, a: 2 }, footDir: 'neutral' }, ...hands([10, 30, 6], [0, 1, 0.5]) },
      { ...SUPINE, legR: { thigh: { p: 178, a: 3 }, shin: { p: 178, a: 2 }, footDir: 'neutral' }, head: { pitch: 10 }, ...hands([-6, 34, 6], [0, 1, 0.5]) },
    ],
    equip(sc, J) {
      const toe = J.toeR, ball = lerp(J.anR, J.toeR, 0.55);
      E.tube(sc, [J.gripR, add(ball, [0, 2, 0]), J.gripL], 0.7, { bias: 3 }); void toe;
      E.mat(sc, -60, 50);
    },
  },
  STRETCH_QUAD: {
    yaw: 4, elev: 78,
    frames: [0, 1].map((k) => ({
      root: [0, 14, 0], pelvis: { pitch: -90, twist: -90 }, chest: { pitch: -90, twist: -90 }, head: { pitch: 0 },
      legR: { thigh: { p: 95, a: 0 }, shin: { p: 92, a: 0 }, footDir: 'neutral' },
      legL: { kneeAt: k ? [18, 22, -12] : [24, 22, 0], foot: k ? [-4, 22, -14] : [2, 22, -8], knee: [0, 0, 1], footDir: [-0.3, 0, -1] },
      armR: { elbowAt: [-44, 6, 10], hand: [-40, 14, 2] },
      armL: { hand: k ? [-12, 26, -16] : [-6, 26, -12], elbow: [0, 1, 0] },
    })),
    equip(sc, J) { E.tube(sc, [J.gripL, add(J.anL, [2, 0, -2])], 0.7, { bias: 4 }); E.mat(sc, -55, 50, { w: 22 }); },
  },
  STRETCH_CALF_WALL: {
    yaw: 18,
    frames: [
      { ...STAND, root: [4, 55, 0], ...hands([32, 92, 13], [0, -1, 0.5]) },
      { root: [6, 53, 0], pelvis: { pitch: 22 }, chest: { pitch: 26 }, head: { pitch: -10 }, legR: { foot: F(16, 8), knee: [1, 0, 0] }, legL: { foot: F(-28, -8) }, ...hands([33, 88, 13], [0, -1, 0.5]) },
    ],
    equip(sc) { E.box(sc, [37, 65, 0], [2, 65, 30], {}, { layer: 'back' }); },
  },
  STRETCH_STANDING_LATERAL: {
    yaw: 76,
    frames: [
      { ...STAND, ...feet(F(0, 11)), ...armsA({ p: 0, a: 172 }, { p: 0, a: 178 }) },
      { ...STAND, ...feet(F(0, 11)), pelvis: { roll: 6 }, chest: { roll: 30 }, head: { roll: 12 }, armR: { upper: { p: 0, a: 150 }, fore: { p: 0, a: 140 } }, armL: { upper: { p: 0, a: 205 }, fore: { p: 0, a: 220 } } },
    ],
  },
  STRETCH_CHILDS_POSE: {
    yaw: 22,
    frames: [
      ALL4,
      {
        root: [-15, 17, 0], pelvis: { pitch: 104 }, chest: { pitch: 112 }, head: { pitch: 10 },
        legR: { kneeAt: [6, 5, 8], foot: [-20, 4, 8], footDir: [-1, -0.25, 0] }, legL: { kneeAt: [6, 5, -8], foot: [-20, 4, -8], footDir: [-1, -0.25, 0] },
        ...hands([38, 4, 11], [0, 1, 0.3]),
      },
    ],
    equip(sc) { E.mat(sc, -45, 55); },
  },
  STRETCH_CAT: {
    yaw: 22,
    frames: [
      pose(ALL4, { root: [0, 32, 0], pelvis: { pitch: 106 }, chest: { pitch: 78 }, head: { pitch: -50 } }),
      pose(ALL4, { root: [0, 34, 0], pelvis: { pitch: 58 }, chest: { pitch: 122 }, head: { pitch: 45 } }),
    ],
    equip(sc) { E.mat(sc, -45, 50); },
  },
  STRETCH_SHOULDER: {
    yaw: 50,
    frames: [
      { ...STAND },
      { ...STAND, armL: { upper: { p: 90, a: -55 }, fore: { p: 90, a: -75 } }, armR: { hand: [13, 82, 2], elbow: [0, -1, 0.6] }, head: { yaw: 15 } },
    ],
  },
  STRETCH_TRICEPS: {
    yaw: 50,
    frames: [
      { ...STAND },
      { ...STAND, armR: { upper: { p: 172, a: 10 }, fore: { p: -12, a: -18 } }, armL: { hand: [2, 104, 10], elbow: [0.6, 0, -1] }, head: { pitch: 10 } },
    ],
  },
  STRETCH_CHEST_FRONT_SHOULDER: {
    yaw: 34,
    frames: [
      { ...STAND, ...hands([10, 50, 26], [0, 0, 1]) },
      { ...STAND, ...hands([-14, 108, 32], [0, 0, 1]) },
    ],
    equip(sc, J) { E.tube(sc, [add(J.gripR, [0, 0, 12]), add(J.gripL, [0, 0, -12])], 1.2, { pieces: 4, bias: 2 }); },
  },
  STRETCH_SHOULDER_DISLOCATE: {
    yaw: 34,
    frames: [
      { ...STAND, ...hands([10, 50, 30], [0, 0, 1]) },
      { ...STAND, ...hands([-6, 118, 34], [0, 0, 1]) },
    ],
    equip(sc, J) { E.tube(sc, [add(J.gripR, [0, 0, 12]), add(J.gripL, [0, 0, -12])], 1.2, { pieces: 4, bias: 2 }); },
  },
  STRETCH_GROIN_BACK: {
    yaw: 40, elev: 10,
    frames: [
      { root: [0, 9, 0], pelvis: { pitch: -4 }, chest: { pitch: 0 }, ...feet([22, 6, 3], [0.2, 0.4, 1], { footDir: [1, 0.2, -0.6] }), ...hands([2, 92 - 55 + 10 + 20, 6], [0.3, 0.6, 1]) },
      { root: [0, 9, 0], pelvis: { pitch: 30 }, chest: { pitch: 62 }, head: { pitch: 20 }, ...feet([22, 6, 3], [0.2, 0.4, 1], { footDir: [1, 0.2, -0.6] }), ...hands([25, 38, 6], [0.3, 0.2, 1]) },
    ],
    equip(sc) { E.mat(sc, -30, 45); },
  },
  STRETCH_BUTTERFLY: {
    yaw: 58, elev: 10,
    frames: [
      { root: [0, 9, 0], pelvis: { pitch: -4 }, chest: { pitch: 2 }, ...feet([24, 6, 3], [0.2, 0.6, 1], { footDir: [1, 0.2, -0.6] }), ...hands([25, 12, 4], [-0.3, 0, 1]) },
      { root: [0, 9, 0], pelvis: { pitch: 10 }, chest: { pitch: 24 }, head: { pitch: 10 }, ...feet([24, 6, 3], [0.2, 0.2, 1], { footDir: [1, 0.2, -0.6] }), ...hands([25, 12, 4], [-0.3, 0, 1]) },
    ],
    equip(sc) { E.mat(sc, -30, 45); },
  },
  STRETCH_WORLDS_GREATEST: {
    yaw: 30, elev: 8,
    frames: [
      { root: [0, 30, 0], pelvis: { pitch: 50 }, chest: { pitch: 72 }, head: { pitch: -25 }, legR: { foot: F(28, 10), knee: [1, 0.3, 0.2] }, legL: { foot: [-44, 8, -8], footDir: [0.6, -1, 0] }, armR: { hand: [30, 5, 1], elbow: [0, 0, 1] }, armL: { hand: [30, 5, -9], elbow: [-0.5, 0, -1] } },
      { root: [0, 30, 0], pelvis: { pitch: 50 }, chest: { pitch: 72, twist: -60 }, head: { pitch: -5, yaw: -40 }, legR: { foot: F(28, 10), knee: [1, 0.3, 0.2] }, legL: { foot: [-44, 8, -8], footDir: [0.6, -1, 0] }, armR: { upper: { p: 178, a: 12 }, fore: { p: 178, a: 10 } }, armL: { hand: [30, 5, -9], elbow: [-0.5, 0, -1] } },
    ],
    equip(sc) { E.mat(sc, -55, 45); },
  },
  STRETCH_UPPER_BACK: {
    yaw: 30,
    frames: [
      { ...STAND, ...hands([30, 82, 2], [0, -1, 0.5]) },
      { ...STAND, pelvis: { pitch: -4 }, chest: { pitch: 16 }, head: { pitch: 30 }, ...hands([38, 80, 1], [0, -1, 0.7]) },
    ],
  },
  STRETCH_SEATED_CALF: {
    yaw: 24, elev: 10,
    frames: [
      { ...FLOOR_SIT, legL: { foot: F(20, -10), knee: [0.4, 1, 0] }, ...hands([20, 28, 6], [0, -1, 0.6]) },
      { ...FLOOR_SIT, pelvis: { pitch: 16 }, chest: { pitch: 36 }, head: { pitch: 5 }, legL: { foot: F(20, -10), knee: [0.4, 1, 0] }, ...hands([24, 24, 6], [0, -1, 0.6]) },
    ],
    equip(sc, J) { E.tube(sc, [J.gripR, add(J.toeR, [1, 1, 0]), J.gripL], 0.7, { bias: 3 }); E.mat(sc, -35, 60); },
  },
  STRETCH_HIP_FLEXOR: {
    yaw: 22,
    frames: [
      { root: [0, 30, 0], legR: { foot: F(24, 9), knee: [1, 0.4, 0] }, legL: { kneeAt: [-3, 4, -8], foot: [-27, 4, -8], footDir: 'point' }, armR: { hand: [21, 37, 10] }, armL: { hand: [6, 49, -9], elbow: [-0.5, 0, -1] } },
      { root: [9, 26, 0], pelvis: { pitch: -8 }, chest: { pitch: -12 }, head: { pitch: -10 }, legR: { foot: F(26, 9), knee: [1, 0.4, 0] }, legL: { kneeAt: [-6, 4, -8], foot: [-30, 4, -8], footDir: 'point' }, armR: { hand: [24, 36, 10] }, armL: { upper: { p: 172, a: 8 }, fore: { p: 176, a: 4 } } },
    ],
    equip(sc) { E.mat(sc, -40, 40); },
  },
  STRETCH_PIGEON: {
    yaw: 34, elev: 12,
    frames: [
      { root: [0, 15, 0], pelvis: { pitch: 0 }, chest: { pitch: 4 }, legR: { kneeAt: [18, 6, 10], foot: [8, 5, -14], footDir: [0, 0.3, -1] }, legL: { kneeAt: [-24, 5, -8], foot: [-48, 4, -8], footDir: [-1, -0.2, 0] }, ...hands([10, 4, 18], [-1, 0, 0.3]) },
      { root: [0, 15, 0], pelvis: { pitch: 40 }, chest: { pitch: 96 }, head: { pitch: -10 }, legR: { kneeAt: [18, 6, 10], foot: [8, 5, -14], footDir: [0, 0.3, -1] }, legL: { kneeAt: [-24, 5, -8], foot: [-48, 4, -8], footDir: [-1, -0.2, 0] }, armR: { elbowAt: [24, 4, 12], hand: [40, 4, 10] }, armL: { elbowAt: [24, 4, -12], hand: [40, 4, -10] } },
    ],
    equip(sc) { E.mat(sc, -60, 50); },
  },
  STRETCH_FIGURE_FOUR: {
    yaw: 28, elev: 14,
    frames: [
      { ...SUPINE, legL: { foot: F(28, -9), knee: [0.3, 1, 0] }, legR: { kneeAt: [16, 16, 22], foot: [20, 30, -6], footDir: [0, 1, -0.3] } },
      { ...SUPINE, head: { pitch: 15 }, legL: { kneeAt: [8, 36, -8], foot: [26, 34, -9], footDir: 'neutral' }, legR: { kneeAt: [8, 30, 24], foot: [12, 38, -6], footDir: [0, 1, -0.3] }, ...hands([10, 30, -6], [0, 1, 0.4]) },
    ],
    equip(sc) { E.mat(sc, -60, 45); },
  },
  STRETCH_COBRA: {
    yaw: 22,
    frames: [
      { ...PRONE, armR: { elbowAt: [16, 4, 18], hand: [24, 3, 14] }, armL: { elbowAt: [16, 4, -18], hand: [24, 3, -14] } },
      { ...PRONE, root: [0, 9, 0], pelvis: { pitch: 72 }, chest: { pitch: 26 }, head: { pitch: -30 }, ...hands([26, 4, 14], [-1, 0, 0.3]) },
    ],
    equip(sc) { E.mat(sc, -55, 45); },
  },
  STRETCH_OPEN_BOOK: {
    yaw: 4, elev: 78,
    frames: [0, 1].map((k) => ({
      root: [0, 14, 0], pelvis: { pitch: -90, twist: -90 }, chest: { pitch: -90, twist: k ? 0 : -90 }, head: { pitch: 0, yaw: k ? 0 : 0 },
      legR: { kneeAt: [16, 8, 20], foot: [-4, 7, 26], footDir: 'neutral' }, legL: { kneeAt: [16, 20, 22], foot: [-4, 18, 26], footDir: 'neutral' },
      armR: { hand: [-26, 6, 30], elbow: [0, -1, 0] },
      armL: k ? { hand: [-26, 6, -30], elbow: [0, 1, 0] } : { hand: [-26, 20, 30], elbow: [0, 1, 0] },
    })),
    equip(sc) { E.mat(sc, -55, 30, { w: 34 }); },
  },
  STRETCH_DOORWAY_CHEST: {
    yaw: 34,
    frames: [
      { ...STAND, armL: { elbowAt: [-2, 84, -30], hand: [-2, 104, -30] }, armR: HANG },
      { ...STAND, root: [8, 54, 0], chest: { pitch: 4 }, legR: { foot: F(20, 8), knee: [1, 0, 0] }, legL: { foot: F(-6, -8) }, armL: { elbowAt: [-2, 84, -30], hand: [-2, 104, -30] }, armR: HANG },
    ],
    equip(sc) { E.box(sc, [-6, 70, -34], [3, 70, 3], {}, { layer: 'back' }); },
  },
  STRETCH_DEEP_SQUAT_HOLD: {
    yaw: 30,
    frames: [
      { ...STAND, ...feet(F(2, 12)), ...hands([16, 76, 3], [0, -1, 1]) },
      { root: [-8, 20, 0], pelvis: { pitch: 30 }, chest: { pitch: 24 }, head: { pitch: -10 }, ...feet(F(4, 13), [1, 0.3, 0.6]), ...hands([22, 50, 3], [0, -1, 1]) },
    ],
  },
  STRETCH_NECK_SIDE: {
    yaw: 70, minY: 38,
    frames: [
      { ...STAND },
      { ...STAND, head: { roll: -30 }, armL: { hand: [2, 104, 4], elbow: [0, 0, -1] } },
    ],
  },
};
