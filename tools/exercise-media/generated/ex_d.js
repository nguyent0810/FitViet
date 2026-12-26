// W3-F calisthenics skill-tree exercises (keys = CalisthenicsExerciseNames constants).
import * as E from './equipment.js';
import { F, STAND, hands, legsA, armsA, PLANK_HI } from './lib.js';

const BAR = [2, 132, 0];
const bar = (sc, c = BAR, half = 34) => E.pullupBar(sc, c, { half, posts: false });
/** Parallel (dip) bars along x at height y, rails at z = ±zr. */
const pbars = (sc, y = 80, zr = 18, x0 = -22, x1 = 26) => {
  for (const s of [-1, 1]) {
    E.tube(sc, [[x0, y, s * zr], [x1, y, s * zr]], 1.5, { layer: 'back', pieces: 4 });
    for (const x of [x0 + 4, x1 - 4]) E.tube(sc, [[x, y, s * zr], [x, 0, s * zr]], 1.4, { layer: 'back' });
  }
};
const legsHang = legsA({ p: 3, a: 3 }, { p: -2, a: 2 }, { footDir: 'neutral' });
const hang = (over = {}) => ({ ...STAND, root: [0, 66, 0], ...hands([2, 129, 18], [0, 0, 1]), ...legsHang, ...over });
const top = (over = {}) => ({ ...STAND, root: [-2, 92, 0], chest: { pitch: -6 }, head: { pitch: -10 }, ...hands([2, 129, 18], [0.2, -1, 0.9]), ...legsA({ p: 8, a: 3 }, { p: -6, a: 2 }, { footDir: 'neutral' }), ...over });
const lLegs = legsA({ p: 88, a: 3 }, { p: 90, a: 2 }, { footDir: 'neutral' });
/** Front lever family: body horizontal, face up, under the bar. */
const lever = (legs, over = {}) => ({ root: [10, 99, 0], pelvis: { pitch: -90 }, chest: { pitch: -90 }, head: { pitch: 10 }, ...hands([-3, 129, 18], [0, 0, 1]), ...legs, ...over });
/** Support above a straight bar at height y (hands on the bar at hip height). */
const support = (y, over = {}) => ({ root: [-2, y + 3, 0], chest: { pitch: 6 }, ...hands([6, y, 18], [-1, 0, 0.3]), ...legsA({ p: 14, a: 3 }, { p: 10, a: 2 }, { footDir: 'neutral' }), ...over });
const handstand = (over = {}) => ({ root: [2, 68, 0], pelvis: { pitch: 180 }, chest: { pitch: 182 }, head: { pitch: 30 }, ...hands([2, 5, 13], [1, 0, 0.3]), ...legsA({ p: 178, a: 3 }, { p: 180, a: 2 }, { footDir: 'point' }), ...over });
const kickUp = { ...STAND, root: [16, 55, 0], legR: { foot: F(30, 8), knee: [1, 0, 0] }, legL: { foot: [2, 8, -8], footDir: [1, -0.6, 0] }, ...armsA({ p: 176, a: 8 }, { p: 178, a: 6 }) };
/** Standing on the right leg, left leg straight out in front. */
const oneLeg = (over = {}) => ({ ...STAND, legR: { foot: F(0, 7) }, legL: { thigh: { p: 60, a: 3 }, shin: { p: 64, a: 2 }, footDir: 'neutral' }, ...armsA({ p: 80, a: 8 }, { p: 82, a: 6 }), ...over });
const pistolBottom = (over = {}) => ({ root: [-16, 26, 0], pelvis: { pitch: 48 }, chest: { pitch: 40 }, head: { pitch: -20 }, legR: { foot: F(2, 7), knee: [1, 0, 0.25] }, legL: { thigh: { p: 82, a: 4 }, shin: { p: 86, a: 3 }, footDir: 'neutral' }, ...armsA({ p: 84, a: 8 }, { p: 86, a: 6 }), ...over });
/** On low parallel bars (y = 30): straight arms, hips between the rails. */
const lowSupport = (legs, over = {}) => ({ root: [-2, 34, 0], chest: { pitch: 4 }, ...hands([0, 30, 18], [-1, 0, 0.2]), ...legs, ...over });

export const EX_D = {
  // ---------------- pull-up bar ----------------
  PULL_SCAPULAR: {
    yaw: 40,
    frames: [hang({ root: [0, 64, 0], head: { pitch: -6 } }), hang({ root: [0, 70, 0], chest: { pitch: -10 }, head: { pitch: -16 } })],
    equip(sc) { bar(sc); },
  },
  PULL_NEGATIVE: {
    yaw: 40,
    frames: [top(), hang()],
    equip(sc) { bar(sc); },
  },
  PULL_BAND_ASSISTED: {
    yaw: 40,
    frames: [hang(), top()],
    equip(sc, J) { bar(sc); E.tube(sc, [[2, 130, -4], J.anR, [2, 130, 4]], 0.8, { bias: 3 }); },
  },
  PULL_CHEST_TO_BAR: {
    yaw: 40,
    frames: [hang(), top({ root: [-8, 98, 0], chest: { pitch: -22 }, head: { pitch: -18 }, ...hands([2, 129, 20], [-0.6, -1, 0.8]) })],
    equip(sc) { bar(sc); },
  },
  PULL_L_SIT: {
    yaw: 30,
    frames: [hang({ pelvis: { pitch: -8 }, ...lLegs }), top({ pelvis: { pitch: -8 }, ...lLegs })],
    equip(sc) { bar(sc); },
  },
  MU_NEGATIVE: {
    yaw: 34,
    frames: [
      support(129),
      { ...STAND, root: [-14, 100, 0], pelvis: { pitch: 8 }, chest: { pitch: 34 }, head: { pitch: -10 }, ...hands([2, 129, 18], [-1, -0.2, 0.4]), ...legsA({ p: 18, a: 3 }, { p: 10, a: 2 }, { footDir: 'neutral' }) },
    ],
    equip(sc) { bar(sc); },
  },
  MU_BAR: {
    yaw: 34,
    frames: [hang({ root: [-2, 66, 0] }), support(129)],
    equip(sc) { bar(sc); },
  },
  FL_TUCK: {
    yaw: 8,
    frames: [hang(), lever({ legR: { kneeAt: [-6, 118, 7], foot: [12, 112, 7], footDir: 'neutral' }, legL: { kneeAt: [-6, 118, -7], foot: [12, 112, -7], footDir: 'neutral' } }, { pelvis: { pitch: -70 }, chest: { pitch: -84 } })],
    equip(sc) { bar(sc, [-3, 132, 0]); },
  },
  FL_ADVANCED_TUCK: {
    yaw: 8,
    frames: [hang(), lever({ legR: { kneeAt: [12, 124, 7], foot: [36, 122, 7], footDir: 'neutral' }, legL: { kneeAt: [12, 124, -7], foot: [36, 122, -7], footDir: 'neutral' } })],
    equip(sc) { bar(sc, [-3, 132, 0]); },
  },
  FL_ONE_LEG: {
    yaw: 8,
    frames: [hang(), lever({ legR: { foot: [59, 99, 7], footDir: 'point' }, legL: { kneeAt: [12, 124, -7], foot: [36, 122, -7], footDir: 'neutral' } })],
    equip(sc) { bar(sc, [-3, 132, 0]); },
  },

  // ---------------- dips ----------------
  DIP_SUPPORT_HOLD: {
    yaw: 34,
    frames: [
      { ...STAND, root: [0, 55, 0], ...hands([2, 80, 18], [-1, 0, 0.3]) },
      { root: [0, 84, 0], chest: { pitch: 4 }, ...hands([2, 80, 18], [-1, 0, 0.3]), ...legsA({ p: 4, a: 3 }, { p: -10, a: 2 }, { footDir: 'neutral' }) },
    ],
    equip(sc) { pbars(sc); },
  },
  DIP_NEGATIVE: {
    yaw: 34,
    frames: [
      { root: [0, 84, 0], chest: { pitch: 4 }, ...hands([2, 80, 18], [-1, 0, 0.3]), ...legsA({ p: 4, a: 3 }, { p: -10, a: 2 }, { footDir: 'neutral' }) },
      { root: [-4, 66, 0], pelvis: { pitch: 10 }, chest: { pitch: 24 }, head: { pitch: -10 }, ...hands([2, 80, 18], [-1, 0.1, 0.25]), ...legsA({ p: 10, a: 3 }, { p: -30, a: 2 }, { footDir: 'neutral' }) },
    ],
    equip(sc) { pbars(sc); },
  },
  DIP_STRAIGHT_BAR: {
    yaw: 34,
    frames: [
      support(95),
      { root: [-12, 80, 0], pelvis: { pitch: 18 }, chest: { pitch: 36 }, head: { pitch: -14 }, ...hands([6, 95, 18], [-1, 0.1, 0.3]), ...legsA({ p: 22, a: 3 }, { p: 14, a: 2 }, { footDir: 'neutral' }) },
    ],
    equip(sc) { bar(sc, [6, 98, 0]); },
  },

  // ---------------- push-up / handstand ----------------
  PUSH_ARCHER: {
    yaw: 14,
    frames: [
      { ...PLANK_HI, ...hands([30, 5, 30], [-0.3, 0, 1]) },
      { ...PLANK_HI, root: [0, 19, 2], pelvis: { pitch: 80 }, chest: { pitch: 82, roll: 6 }, armR: { hand: [26, 5, 28], elbow: [-0.6, 0.8, 0.6] }, armL: { hand: [26, 5, -44] } },
    ],
    equip(sc) { E.mat(sc, -60, 45, { w: 26 }); },
  },
  HS_ELEVATED_PIKE: {
    yaw: 22,
    frames: [
      { root: [4, 60, 0], pelvis: { pitch: 150 }, chest: { pitch: 148 }, head: { pitch: 20 }, legR: { foot: [-24, 28, 7], footDir: [0.6, -1, 0] }, legL: { foot: [-24, 28, -7], footDir: [0.6, -1, 0] }, ...hands([24, 5, 13], [-1, 0, 0.3]) },
      { root: [6, 50, 0], pelvis: { pitch: 158 }, chest: { pitch: 160 }, head: { pitch: 30 }, legR: { foot: [-24, 28, 7], footDir: [0.6, -1, 0] }, legL: { foot: [-24, 28, -7], footDir: [0.6, -1, 0] }, ...hands([24, 5, 13], [-0.5, 0.8, 1]) },
    ],
    equip(sc) { E.bench(sc, { x0: -36, x1: -12, top: 22, w: 12 }); },
  },
  HS_WALL_HOLD: {
    yaw: 24,
    frames: [kickUp, handstand({ root: [0, 68, 0], pelvis: { pitch: 186 }, chest: { pitch: 184 } })],
    equip(sc) { E.box(sc, [-14, 60, 0], [1.5, 60, 26], {}, { layer: 'back' }); },
  },
  HS_WALL_PUSHUP: {
    yaw: 24,
    frames: [
      handstand({ root: [0, 68, 0], pelvis: { pitch: 186 }, chest: { pitch: 184 } }),
      handstand({ root: [0, 54, 0], pelvis: { pitch: 186 }, chest: { pitch: 186 }, head: { pitch: 20 }, ...hands([4, 5, 16], [1, 0, 0.8]) }),
    ],
    equip(sc) { E.box(sc, [-14, 60, 0], [1.5, 60, 26], {}, { layer: 'back' }); E.mat(sc, -6, 14, { w: 10 }); },
  },
  HS_FREESTANDING: {
    yaw: 24,
    frames: [
      kickUp,
      handstand(),
    ],
    equip(sc) { E.mat(sc, -30, 40); },
  },

  // ---------------- pistol squat ----------------
  PISTOL_BOX: {
    yaw: 26,
    frames: [oneLeg(), pistolBottom({ root: [-14, 32, 0], pelvis: { pitch: 30 }, chest: { pitch: 30 } })],
    equip(sc) { E.bench(sc, { x0: -38, x1: -6, top: 26, w: 12 }); },
  },
  PISTOL_ASSISTED: {
    yaw: 26,
    frames: [
      oneLeg({ armR: { hand: [30, 84, 12], elbow: [0, -1, 0.3] } }),
      pistolBottom({ armR: { hand: [32, 52, 12], elbow: [0, -1, 0.3] } }),
    ],
    equip(sc) { E.post(sc, 36, 12, 0, 140, 2.2); },
  },
  PISTOL: {
    yaw: 26,
    frames: [oneLeg(), pistolBottom()],
  },

  // ---------------- L-sit ----------------
  CORE_TUCK_L_SIT: {
    yaw: 30,
    frames: [
      lowSupport({ legR: { foot: F(30, 7), knee: [1, 1, 0] }, legL: { foot: F(30, -7), knee: [1, 1, 0] } }, { root: [-2, 26, 0] }),
      lowSupport({ legR: { kneeAt: [16, 52, 7], foot: [12, 30, 7], footDir: 'neutral' }, legL: { kneeAt: [16, 52, -7], foot: [12, 30, -7], footDir: 'neutral' } }, { chest: { pitch: 12 } }),
    ],
    equip(sc) { pbars(sc, 30, 18, -24, 22); },
  },
  CORE_L_SIT: {
    yaw: 30,
    frames: [
      lowSupport({ legR: { kneeAt: [16, 52, 7], foot: [12, 30, 7], footDir: 'neutral' }, legL: { kneeAt: [16, 52, -7], foot: [12, 30, -7], footDir: 'neutral' } }, { chest: { pitch: 12 } }),
      lowSupport(legsA({ p: 88, a: 3 }, { p: 90, a: 2 }, { footDir: 'point' }), { chest: { pitch: 10 } }),
    ],
    equip(sc) { pbars(sc, 30, 18, -24, 22); },
  },
};


