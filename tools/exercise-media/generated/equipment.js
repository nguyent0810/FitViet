// Simple equipment drawn in the same line style as the figure. All builders add items to a Scene.
import { add, sub, mul, norm, cross, lerp, len, rot, DEG, cylinder, boxFaces } from './figure.js';

const Z = [0, 0, 1], X = [1, 0, 0], Y = [0, 1, 0];

export function line(scene, pts3, { w = 0.55, layer, bias = 0 } = {}) {
  scene.add({ lines: [{ pts3, w }], layer, bias });
}

/** Thin cable: a single line (no outline). */
export function cable(scene, a, b, opts = {}) {
  scene.add({ lines: [{ pts3: [a, b], w: opts.w ?? 0.5 }], depth: opts.depth, layer: opts.layer ?? 'back', bias: opts.bias ?? 0 });
}

export function tube(scene, pts3, r, opts = {}) {
  // split long tubes into pieces so they sort against the body
  const pieces = opts.pieces ?? 1;
  const n = pts3.length;
  for (let k = 0; k < pieces; k++) {
    const i0 = Math.floor((k * (n - 1)) / pieces), i1 = Math.floor(((k + 1) * (n - 1)) / pieces);
    scene.add({ tubes: [{ pts3: pts3.slice(i0, i1 + 1), r }], layer: opts.layer, bias: opts.bias ?? 0 });
  }
}

export function dumbbell(scene, c, axis = Z, { s = 1, layer, bias = 0 } = {}) {
  axis = norm(axis);
  const hl = 6.5 * s;
  const handle = cylinder(c, axis, 1.3 * s, hl * 2);
  for (const sgn of [-1, 1]) {
    const hc = add(c, mul(axis, sgn * (hl + 2.6 * s)));
    const h = cylinder(hc, axis, 4.6 * s, 5.2 * s, { ring: 2.2 * s });
    scene.add({ blobs: [h.blob], lines: h.lines, layer, bias: bias + 0.1 });
  }
  scene.add({ blobs: [handle.blob], layer, bias });
}

export function plate(scene, c, axis, r = 17, w = 3.2, opts = {}) {
  const p = cylinder(c, axis, r, w, { ring: r * 0.28 });
  scene.add({ blobs: [p.blob], lines: p.lines, layer: opts.layer, bias: opts.bias ?? 0 });
}

/** Barbell centred at c along axis; half length of the bar, plate radius (0 = empty bar). */
export function barbell(scene, c, axis = Z, { half = 56, plateR = 14, plates = 1, layer, barLayer, bias = 0 } = {}) {
  axis = norm(axis);
  const a = add(c, mul(axis, -half)), b = add(c, mul(axis, half));
  const N = 12;
  const pts = []; for (let i = 0; i <= N; i++) pts.push(lerp(a, b, i / N));
  tube(scene, pts, 1.2, { pieces: 6, layer: barLayer ?? layer, bias });
  if (plateR) for (const sgn of [-1, 1]) for (let k = 0; k < plates; k++) {
    plate(scene, add(c, mul(axis, sgn * (half - 9 - k * 3.6))), axis, plateR - k * 2.5, 3.4, { layer, bias: bias + 0.2 });
  }
}

/** Box item from centre/half sizes with rotation. */
export function box(scene, c, h, rotOpts = {}, opts = {}) {
  scene.add({ faces: boxFaces(c, h, rotOpts), layer: opts.layer, bias: opts.bias ?? 0, name: opts.name });
}

/** Flat bench: pad top at height top (y), from x0 to x1, centred at z. Optional incline back pad. */
export function bench(scene, { x0 = -30, x1 = 30, top = 22, z = 0, w = 6.5, layer = 'back' } = {}) {
  const cx = (x0 + x1) / 2, hx = (x1 - x0) / 2;
  box(scene, [cx, top - 2.2, z], [hx, 2.2, w], {}, { layer });
  for (const x of [x0 + 5, x1 - 5]) box(scene, [x, (top - 4.4) / 2, z], [1.6, (top - 4.4) / 2, 1.6], {}, { layer });
  box(scene, [cx, 1.2, z], [hx - 2, 1.2, w * 0.8], {}, { layer });
}

/** Pad rotated by pitch about z through a pivot, for incline benches / machine back rests. */
export function pad(scene, c, hx, hy, hz, pitch = 0, opts = {}) {
  box(scene, c, [hx, hy, hz], { pitch }, { layer: opts.layer ?? 'back', bias: opts.bias ?? 0 });
}

export function post(scene, x, z, y0, y1, r = 2.2, opts = {}) {
  box(scene, [x, (y0 + y1) / 2, z], [r, (y1 - y0) / 2, r], {}, { layer: opts.layer ?? 'back' });
}

/** Cable column with a pulley at (x, y, z); draws the column and the pulley wheel. */
export function cableColumn(scene, x, z, pulleyY, { top = 150, opts } = {}) {
  post(scene, x - 4, z, 0, top, 3.2);
  const p = cylinder([x, pulleyY, z], Z, 3.4, 2.2, { ring: 1.2 });
  scene.add({ blobs: [p.blob], lines: p.lines, layer: 'back', bias: 1 });
  box(scene, [x - 4, 1.5, z], [10, 1.5, 9], {}, { layer: 'back' });
}

export function handle(scene, c, axis = Z, w = 6, opts = {}) {
  const h = cylinder(c, axis, 1.4, w);
  scene.add({ blobs: [h.blob], layer: opts.layer, bias: opts.bias ?? 1.5 });
}

export function ball(scene, c, r, opts = {}) {
  const seam = [];
  for (let i = 0; i <= 20; i++) { const t = (i / 20) * Math.PI * 2; seam.push(add(c, [Math.cos(t) * r * 0.98, Math.sin(t) * r * 0.3, Math.sin(t) * r * 0.95])); }
  scene.add({ blobs: [[{ c, r }]], lines: opts.seam === false ? [] : [{ pts3: seam.filter((p) => p[2] >= c[2] - 0.1), w: 0.45 }], layer: opts.layer, bias: opts.bias ?? 0 });
}

export function kettlebell(scene, c, opts = {}) {
  // c = bell centre; handle above along up vector u
  const u = norm(opts.up ?? Y);
  const side = norm(opts.side ?? Z);
  const arc = [];
  for (let i = 0; i <= 12; i++) { const t = Math.PI * (i / 12); arc.push(add(add(c, mul(u, 5 + Math.sin(t) * 5.5)), mul(side, Math.cos(t) * 4.2))); }
  scene.add({ tubes: [{ pts3: arc, r: 1.3 }], layer: opts.layer, bias: (opts.bias ?? 0) - 0.1 });
  scene.add({ blobs: [[{ c, r: 6.2 }, { c: add(c, mul(u, -1.2)), r: 6.3 }]], layer: opts.layer, bias: opts.bias ?? 0 });
}

export function mat(scene, x0, x1, { z = 0, w = 16 } = {}) {
  box(scene, [(x0 + x1) / 2, 0.6, z], [(x1 - x0) / 2, 0.6, w], {}, { layer: 'back' });
}

export { Z, X, Y };

// ---------- larger equipment (kept deliberately simple) ----------
const T = (scene, pts, r, opts) => tube(scene, pts, r, opts);

export function pullupBar(scene, c, { half = 30, posts = true, top = 140 } = {}) {
  T(scene, [add(c, [0, 0, -half]), add(c, [0, 0, half])], 1.5, { layer: 'back', pieces: 4 });
  if (posts) for (const s of [-1, 1]) T(scene, [add(c, [-2, 0, s * half]), [c[0] - 6, 0, c[2] + s * half]], 1.8, { layer: 'back' });
  else for (const s of [-1, 1]) T(scene, [add(c, [0, 0, s * half]), add(c, [-6, 14, s * half])], 1.6, { layer: 'back' });
}

/** Captain's chair: back pad, two forearm pads, frame. Elbow pads at height y. */
export function captainsChair(scene, x, y) {
  box(scene, [x - 8, y - 5, 0], [2, 18, 11], {}, { layer: 'back' });
  for (const s of [-1, 1]) {
    box(scene, [x + 4, y, s * 16], [13, 1.8, 3.2], {}, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? 3 : 0 });
    T(scene, [[x + 16, y + 2, s * 16], [x + 18, y + 7, s * 16]], 1.6, { layer: s < 0 ? 'back' : undefined, bias: 3 });
    T(scene, [[x - 8, y - 2, s * 16], [x - 10, 0, s * 16]], 2, { layer: 'back' });
    T(scene, [[x + 14, y - 2, s * 16], [x + 18, 0, s * 16]], 2, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -6 : 0 });
  }
  box(scene, [x + 2, 1, 0], [22, 1, 18], {}, { layer: 'back' });
}

export function treadmill(scene, x0 = -45, x1 = 40, { incline = 0 } = {}) {
  const lift = (x) => 7 + ((x - x0) / (x1 - x0)) * incline;
  box(scene, [(x0 + x1) / 2, 3.5 + incline / 2, 0], [(x1 - x0) / 2, 3.5, 13], { pitch: -Math.atan2(incline, x1 - x0) / DEG }, { layer: 'back' });
  for (const s of [-1, 1]) T(scene, [[x1 - 4, lift(x1), s * 12], [x1 + 4, 62, s * 12]], 1.8, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -4 : 0 });
  for (const s of [-1, 1]) T(scene, [[x1 + 2, 56, s * 13], [x1 - 22, 56, s * 13]], 1.4, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -4 : 0 });
  box(scene, [x1 + 5, 64, 0], [3, 4, 13], { pitch: -25 }, { layer: 'back' });
}

/** Upright bike: saddle top at (sx, sy), crank centre (cx, cy), bars at (bx, by). */
export function bike(scene, { sx = -10, sy = 50, cx = 6, cy = 19, bx = 24, by = 66, fan = false } = {}) {
  box(scene, [sx, sy - 1.5, 0], [6, 1.6, 3.5], {}, { layer: 'back', bias: 2 });
  T(scene, [[sx + 1, sy - 3, 0], [cx, cy, 0]], 2.2, { layer: 'back' });
  T(scene, [[cx, cy, 0], [bx - 3, by - 6, 0]], 2.2, { layer: 'back' });
  T(scene, [[bx - 3, by - 6, 0], [bx, by, 0]], 1.6, { layer: 'back' });
  T(scene, [[bx, by, -10], [bx, by, 10]], 1.5, { layer: 'back' });
  T(scene, [[cx - 22, 1.5, 0], [cx + 28, 1.5, 0]], 2, { layer: 'back' });
  T(scene, [[cx, cy, 0], [cx - 18, 2, 0]], 2, { layer: 'back' });
  const fw = fan ? cylinder([cx + 22, 24, 0], Z, 20, 9, { ring: 15 }) : cylinder([cx + 18, 18, 0], Z, 12, 3, { ring: 5 });
  scene.add({ blobs: [fw.blob], lines: fw.lines, layer: 'back' });
  const cr = cylinder([cx, cy, 0], Z, 5, 2, { ring: 2 });
  scene.add({ blobs: [cr.blob], lines: cr.lines, layer: 'back', bias: 1 });
}

export function recumbentBike(scene) {
  box(scene, [-6, 24, 0], [12, 2.5, 11], {}, { layer: 'back' });
  box(scene, [-17, 46, 0], [2.4, 20, 10], { pitch: -18 }, { layer: 'back' });
  T(scene, [[-8, 21, 0], [36, 24, 0]], 2.4, { layer: 'back' });
  T(scene, [[-30, 1.5, 0], [44, 1.5, 0]], 2, { layer: 'back' });
  T(scene, [[-4, 21, 0], [-4, 2, 0]], 2.2, { layer: 'back' });
  const fw = cylinder([38, 22, 0], Z, 10, 6, { ring: 4 });
  scene.add({ blobs: [fw.blob], lines: fw.lines, layer: 'back' });
  for (const s of [-1, 1]) T(scene, [[-2, 24, s * 12], [6, 26, s * 15]], 1.3, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? 1 : 0 });
}

export function elliptical(scene) {
  T(scene, [[-40, 3, 0], [40, 3, 0]], 2.6, { layer: 'back' });
  box(scene, [34, 14, 0], [8, 12, 6], {}, { layer: 'back' });
  box(scene, [38, 62, 0], [3, 5, 9], { pitch: -20 }, { layer: 'back' });
  T(scene, [[34, 24, 0], [36, 58, 0]], 2.2, { layer: 'back' });
}

export function rower(scene, seatX = -10) {
  box(scene, [-5, 9, 0], [50, 1.6, 4], {}, { layer: 'back' });
  T(scene, [[-55, 2, 0], [-52, 8, 0]], 2, { layer: 'back' });
  box(scene, [seatX, 12, 0], [6, 1.6, 6], {}, { layer: 'back', bias: 1 });
  const fw = cylinder([52, 18, 0], Z, 13, 8, { ring: 6 });
  scene.add({ blobs: [fw.blob], lines: fw.lines, layer: 'back' });
  T(scene, [[40, 9, 0], [58, 2, 0]], 2, { layer: 'back' });
  for (const s of [-1, 1]) box(scene, [30, 13, s * 7], [1.5, 6, 3.5], { pitch: -35 }, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -8 : 0 });
}

export function stairs(scene, { x = 0, steps = 3, rise = 10, run = 14, w = 14, rails = true } = {}) {
  for (let i = 0; i < steps; i++) box(scene, [x + i * run + run / 2, (i + 0.5) * rise, 0], [run / 2, (i + 0.5) * rise, w], {}, { layer: 'back' });
  if (rails) for (const s of [-1, 1]) T(scene, [[x - 4, 0, s * (w + 3)], [x - 2, 55, s * (w + 3)], [x + steps * run, 55 + steps * rise * 0.4, s * (w + 3)]], 1.6, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -10 : 0 });
}

export function stepper(scene, { x = 0 } = {}) {
  box(scene, [x + 8, 3, 0], [26, 3, 14], {}, { layer: 'back' });
  box(scene, [x + 32, 40, 0], [5, 36, 10], {}, { layer: 'back' });
  for (const s of [-1, 1]) T(scene, [[x + 30, 62, s * 14], [x + 4, 62, s * 14]], 1.5, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -6 : 0 });
}

export function sled(scene, x, { handleY = 45, low = false } = {}) {
  box(scene, [x, 3, 0], [16, 3, 12], {}, { layer: 'back' });
  for (const s of [-1, 1]) T(scene, [[x - 10, 5, s * 9], [x - 12, handleY, s * 9]], 2, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? -2 : 0 });
  if (low) for (const s of [-1, 1]) T(scene, [[x - 12, 14, s * 9], [x - 20, 14, s * 9]], 1.8, {});
  for (let k = 0; k < 2; k++) plate(scene, [x + 4, 7 + k * 3.6, 0], Y, 11 - k, 3.4, { layer: 'back', bias: 1 + k });
}

export function tire(scene, c, tilt = 0) {
  const ax = [Math.sin(tilt * DEG), Math.cos(tilt * DEG), 0];
  const t = cylinder(c, ax, 30, 14, { ring: 17, n: 48 });
  scene.add({ blobs: [t.blob], lines: t.lines, layer: 'back' });
}

export function sandbag(scene, c, axis = Z, opts = {}) {
  const a = add(c, mul(norm(axis), -9)), b = add(c, mul(norm(axis), 9));
  scene.add({ blobs: [[{ c: a, r: 8 }, { c: b, r: 8 }, { c, r: 8.8 }]], lines: [{ pts3: [add(c, [0, 8.5, -3]), add(c, [0, 8.5, 3])], w: 0.5 }], layer: opts.layer, bias: opts.bias ?? 0 });
}

export function stone(scene, c, r = 13, opts = {}) {
  scene.add({ blobs: [[{ c, r }]], layer: opts.layer, bias: opts.bias ?? 0 });
}

export function yoke(scene, x, barY) {
  for (const s of [-1, 1]) {
    T(scene, [[x, 0, s * 30], [x, barY + 4, s * 30]], 2.4, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? 20 : 0 });
    plate(scene, [x, 10, s * 30], Y, 14, 3.4, { layer: s < 0 ? 'back' : undefined, bias: s > 0 ? 20 : 0 });
  }
  T(scene, [[x, barY, -30], [x, barY, 30]], 2.2, { layer: 'back', pieces: 4 });
}

export function frameCarry(scene, gripR, gripL, { rails = 24 } = {}) {
  for (const g of [gripR, gripL]) {
    const s = Math.sign(g[2]);
    T(scene, [[g[0] - rails, g[1], g[2]], [g[0] + rails * 0.6, g[1], g[2]]], 1.8, { layer: s < 0 ? 'back' : undefined, bias: 1 });
    T(scene, [[g[0] + rails * 0.6, g[1], g[2]], [g[0] + rails * 0.6, 3, g[2]]], 1.8, { layer: s < 0 ? 'back' : undefined, bias: 1 });
    T(scene, [[g[0] - rails, g[1], g[2]], [g[0] - rails, 3, g[2]]], 1.8, { layer: s < 0 ? 'back' : undefined, bias: -3 });
  }
  T(scene, [[gripR[0] - rails, 3, gripR[2]], [gripR[0] + rails * 0.6, 3, gripR[2]]], 1.8, { bias: 1 });
  T(scene, [[gripL[0] - rails, 3, gripL[2]], [gripL[0] + rails * 0.6, 3, gripL[2]]], 1.8, { layer: 'back' });
}

/** Generic seated machine: seat at height y (top), backrest pitch, column behind. */
export function machineSeat(scene, { x = 0, y = 26, back = true, backPitch = -8, backX = -11, col = -26, colTop = 105 } = {}) {
  box(scene, [x + 2, y - 2.5, 0], [13, 2.5, 13], {}, { layer: 'back' });
  post(scene, x + 2, 0, 0, y - 5, 2.4);
  box(scene, [x + 2, 1.2, 0], [14, 1.2, 12], {}, { layer: 'back' });
  if (back) pad(scene, [backX, y + 24, 0], 2.6, 22, 11, backPitch);
  if (col !== null) post(scene, col, 0, 0, colTop, 3);
}

export { DEG };
