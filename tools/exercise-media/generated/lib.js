// Shared pose fragments and helpers for exercises*.js.
import { add, mul, sub, norm, lerp } from './figure.js';

export const Z = [0, 0, 1], X = [1, 0, 0], Y = [0, 1, 0];
/** Ankle position for a foot resting on the floor (y = ankle height). */
export const F = (x, z, y = 6) => [x, y, z];
export const mz = (p) => [p[0], p[1], -p[2]];
export const HANG = { upper: { p: 3, a: 7 }, fore: { p: 8, a: 4 } };
export const STAND = { root: [0, 55, 0], legR: { foot: F(0, 8) }, legL: { foot: F(0, -8) }, armR: HANG, armL: HANG };
export const pose = (base, over = {}) => ({ ...base, ...over });
/** Same hand target for both hands, mirrored across the body's midline. */
export const hands = (p, elbow, extra = {}) => ({
  armR: { hand: p, elbow, ...extra }, armL: { hand: mz(p), elbow: elbow && mz(elbow), ...extra },
});
export const feet = (p, knee, extra = {}) => ({
  legR: { foot: p, knee, ...extra }, legL: { foot: mz(p), knee: knee && mz(knee), ...extra },
});
export const armsA = (upper, fore, extra = {}) => ({ armR: { upper, fore, ...extra }, armL: { upper, fore, ...extra } });
export const legsA = (thigh, shin, extra = {}) => ({ legR: { thigh, shin, ...extra }, legL: { thigh, shin, ...extra } });

/** Supine (on the back), head towards -x. */
export const SUPINE = {
  root: [0, 8, 0], pelvis: { pitch: -90 }, chest: { pitch: -90 },
  ...legsA({ p: 90, a: 3 }, { p: 90, a: 2 }),
  armR: { hand: [-4, 3, 17] }, armL: { hand: [-4, 3, -17] },
};
export const HOOK = feet(F(30, 9), [0.3, 1, 0]);
/** Prone (face down), head towards +x. */
export const PRONE = {
  root: [0, 8, 0], pelvis: { pitch: 90 }, chest: { pitch: 90 }, head: { pitch: -15 },
  ...legsA({ p: -90, a: 3 }, { p: -90, a: 2 }),
  armR: { hand: [6, 3, 18], elbow: [0, 1, 0.5] }, armL: { hand: [6, 3, -18], elbow: [0, 1, -0.5] },
};
/** Hands and knees. */
export const ALL4 = {
  root: [0, 33, 0], pelvis: { pitch: 90 }, chest: { pitch: 90 }, head: { pitch: -25 },
  legR: { kneeAt: [0, 4, 7], foot: [-24, 4, 7], footDir: [-1, -0.25, 0] },
  legL: { kneeAt: [0, 4, -7], foot: [-24, 4, -7], footDir: [-1, -0.25, 0] },
  ...hands([31, 5, 12], [-1, 0, 0.3]),
};
/** High plank / push-up top. */
export const PLANK_HI = {
  root: [0, 33, 0], pelvis: { pitch: 76 }, chest: { pitch: 76 }, head: { pitch: -15 },
  legR: { foot: [-47, 11, 6], footDir: [0.15, -1, 0] }, legL: { foot: [-47, 11, -6], footDir: [0.15, -1, 0] },
  ...hands([30, 5, 13], [-1, 0, 0.2]),
};
/** Seated on a flat bench (top y = 22), thighs level, feet flat. */
export const SEAT = {
  root: [0, 27, 0],
  legR: { kneeAt: [25, 28, 10], foot: F(27, 11) }, legL: { kneeAt: [25, 28, -10], foot: F(27, -11) },
};
/** Seated on the floor, legs straight. */
export const FLOOR_SIT = {
  root: [0, 9, 0], pelvis: { pitch: 0 }, chest: { pitch: 5 },
  ...legsA({ p: 90, a: 4 }, { p: 90, a: 2 }, { footDir: 'neutral' }),
};

/** Running stride: phase s = +1 right leg forward, -1 left leg forward. */
export function stride(s, { y = 53, lean = 8, reach = 1, run = true, root = [0, y, 0] } = {}) {
  const front = s > 0 ? 'R' : 'L', back = s > 0 ? 'L' : 'R';
  const zf = s > 0 ? 8 : -8;
  const legs = run
    ? {
      ['leg' + front]: { thigh: { p: 55 * reach, a: 2 }, shin: { p: -5, a: 2 }, footDir: 'neutral' },
      ['leg' + back]: { thigh: { p: -25 * reach, a: 2 }, shin: { p: -70, a: 2 }, footDir: 'neutral' },
    }
    : {
      ['leg' + front]: { foot: F(20 * reach, zf), knee: [1, 0, 0] },
      ['leg' + back]: { foot: [-20 * reach, 9, -zf], footDir: [1, -0.7, 0] },
    };
  const arms = run
    ? {
      ['arm' + front]: { upper: { p: -30, a: 8 }, fore: { p: 50, a: 4 } },
      ['arm' + back]: { upper: { p: 40, a: 8 }, fore: { p: 125, a: -6 } },
    }
    : {
      ['arm' + front]: { upper: { p: -18, a: 7 }, fore: { p: -5, a: 4 } },
      ['arm' + back]: { upper: { p: 20, a: 7 }, fore: { p: 35, a: 4 } },
    };
  return { root, pelvis: { pitch: lean * 0.5 }, chest: { pitch: lean }, ...legs, ...arms };
}

export { add, mul, sub, norm, lerp };
