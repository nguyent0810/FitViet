// FitViet exercise figure engine: a parametric human figure (proportions + joints) posed by keyframes,
// projected orthographically and drawn as clean black line art on white (fill white, outline black),
// like the Everkinetic drawings the app already ships. Runs in the browser (Canvas 2D) — render.mjs
// drives it with headless Chrome.
//
// World axes: x = the figure's forward, y = up, z = the figure's right side. Units: standing height ~105,
// floor at y = 0. Limb segment directions are absolute (world) unless a target is given (two-bone IK).
//
// The two-bone limb idea (two equal-ish bones meeting at an elbow/knee, solved from the end point and a bend
// hint) follows the stick-figure demos in doorlessai/explainer-video (MIT); see README.md.

export const DEG = Math.PI / 180;

// ---------- vector helpers ----------
export const v = (x = 0, y = 0, z = 0) => [x, y, z];
export const add = (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]];
export const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
export const mul = (a, s) => [a[0] * s, a[1] * s, a[2] * s];
export const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
export const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
export const len = (a) => Math.hypot(a[0], a[1], a[2]);
export const norm = (a) => { const l = len(a) || 1; return [a[0] / l, a[1] / l, a[2] / l]; };
export const lerp = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
/** Rotate vector a around unit axis k by angle t (Rodrigues). */
export function rot(a, k, t) {
  const c = Math.cos(t), s = Math.sin(t);
  return add(add(mul(a, c), mul(cross(k, a), s)), mul(k, dot(k, a) * (1 - c)));
}
const orth = (a, ref) => norm(sub(a, mul(ref, dot(a, ref))));

// ---------- proportions ----------
export const P = {
  ankleY: 6, shin: 24, thigh: 25, hipHalf: 6.2,
  lowSpine: 12, upSpine: 19, neck: 5.5, headR: 6.4,
  shoulderHalf: 11.6, shoulderDrop: 1.5,
  upperArm: 17.5, forearm: 15, hand: 6.5,
  r: {
    upperArm: [4.4, 3.4], forearm: [3.6, 2.5], hand: 2.5,
    thigh: [7.2, 4.8], shin: [4.7, 3.0], neck: 3.9,
  },
};

/**
 * Direction from angles. Torso: pitch from straight up toward +x, roll toward +z.
 * Limb: pitch from straight DOWN toward +x, abd = outward toward the limb's side (side = +1 right, -1 left).
 */
export const torsoDir = (pitch = 0, roll = 0) =>
  [Math.sin(pitch * DEG) * Math.cos(roll * DEG), Math.cos(pitch * DEG) * Math.cos(roll * DEG), Math.sin(roll * DEG)];
export const limbDir = (pitch, abd = 0, side = 1) =>
  [Math.sin(pitch * DEG) * Math.cos(abd * DEG), -Math.cos(pitch * DEG) * Math.cos(abd * DEG), side * Math.sin(abd * DEG)];

function frame(d, twist, refLat = [0, 0, 1]) {
  let lat = Math.abs(dot(refLat, d)) > 0.95 ? orth([0, 1, 0], d) : orth(refLat, d);
  if (twist) lat = rot(lat, d, twist * DEG);
  const fwd = cross(d, lat); // d x right = forward
  return { up: d, right: lat, fwd };
}

/** Two-bone IK: root a, target t, bone lengths l1/l2, bend hint direction h. Returns middle joint and end. */
function ik(a, t, l1, l2, h) {
  let d = sub(t, a);
  let dist = len(d);
  const u = norm(d);
  const maxR = (l1 + l2) * 0.9999;
  if (dist >= maxR) { return { mid: add(a, mul(u, l1)), end: add(a, mul(u, l1 + l2)) }; }
  dist = Math.max(dist, Math.abs(l1 - l2) + 0.01);
  const x = (l1 * l1 - l2 * l2 + dist * dist) / (2 * dist);
  const y = Math.sqrt(Math.max(0, l1 * l1 - x * x));
  let p = sub(h, mul(u, dot(h, u)));
  if (len(p) < 1e-6) p = Math.abs(u[1]) < 0.9 ? orth([0, 1, 0], u) : orth([1, 0, 0], u);
  p = norm(p);
  return { mid: add(add(a, mul(u, x)), mul(p, y)), end: add(a, mul(u, dist)) };
}

const resolveVec = (spec, side) => {
  if (Array.isArray(spec)) return norm(spec);
  // {p, a}: absolute limb angles
  return limbDir(spec.p ?? 0, spec.a ?? 0, side);
};

/**
 * Builds world joint positions from a pose.
 * pose = {
 *   root: [x,y,z] hip centre, pelvis: {pitch, roll, twist}, chest: {pitch, roll, twist}, head: {pitch, yaw, roll},
 *   armR/armL: { hand:[x,y,z] (world) | handRel:[dx,dy,dz] (from root), elbow:[hint] } or { upper:{p,a}, fore:{p,a} },
 *              wrist: {p,a}|vec (hand direction, default continues the forearm), grip: bool
 *   legR/legL: { foot:[x,y,z] | footRel, knee:[hint] } or { thigh:{p,a}, shin:{p,a} }, foot: 'flat'|'neutral'|'point'|vec
 * }
 */
export function buildSkeleton(pose) {
  const root = pose.root ?? [0, P.ankleY + P.shin + P.thigh, 0];
  const pv = pose.pelvis ?? {};
  const pd = torsoDir(pv.pitch ?? 0, pv.roll ?? 0);
  const pf = frame(pd, pv.twist ?? 0);
  const cv = pose.chest ?? {};
  const cd = torsoDir(cv.pitch ?? pv.pitch ?? 0, cv.roll ?? pv.roll ?? 0);
  const cf = frame(cd, cv.twist ?? pv.twist ?? 0, pf.right);
  const mid = add(root, mul(pd, P.lowSpine));
  const neckBase = add(mid, mul(cd, P.upSpine));
  const J = { root, mid, neckBase, pelvisF: pf, chestF: cf };
  // head
  const hv = pose.head ?? {};
  let hUp = cd, hF = cf.fwd, hR = cf.right;
  if (hv.yaw) { hF = rot(hF, hUp, hv.yaw * DEG); hR = rot(hR, hUp, hv.yaw * DEG); }
  if (hv.pitch) { hUp = rot(hUp, hR, hv.pitch * DEG); hF = rot(hF, hR, hv.pitch * DEG); }
  if (hv.roll) { hUp = rot(hUp, hF, hv.roll * DEG); hR = rot(hR, hF, hv.roll * DEG); }
  J.neckTop = add(neckBase, mul(hUp, P.neck));
  J.head = add(J.neckTop, mul(hUp, P.headR * 0.85));
  J.headF = { up: hUp, fwd: hF, right: hR };
  // arms
  for (const [key, side] of [['R', 1], ['L', -1]]) {
    const spec = pose['arm' + key] ?? {};
    const sh = add(add(neckBase, mul(cf.right, side * P.shoulderHalf)), mul(cd, -P.shoulderDrop));
    let el, wr;
    if (spec.elbowAt) {
      el = add(sh, mul(norm(sub(spec.elbowAt, sh)), P.upperArm));
      const f = spec.hand ? norm(sub(spec.hand, el)) : resolveVec(spec.fore ?? { p: 90 }, side);
      wr = add(el, mul(f, P.forearm));
    } else if (spec.hand || spec.handRel) {
      const t = spec.hand ?? add(root, spec.handRel);
      const hint = spec.elbow ? norm(spec.elbow) : norm(add(mul(cf.fwd, -1), mul(cf.right, side * 0.4)));
      const r = ik(sh, t, P.upperArm, P.forearm, hint);
      el = r.mid; wr = r.end;
    } else {
      const u = resolveVec(spec.upper ?? { p: 4, a: 6 }, side);
      el = add(sh, mul(u, P.upperArm));
      const f = resolveVec(spec.fore ?? spec.upper ?? { p: 8, a: 4 }, side);
      wr = add(el, mul(f, P.forearm));
    }
    const wdir = spec.wrist ? resolveVec(spec.wrist, side) : norm(sub(wr, el));
    J['sh' + key] = sh; J['el' + key] = el; J['wr' + key] = wr;
    J['hand' + key] = add(wr, mul(wdir, P.hand));
    J['grip' + key] = add(wr, mul(wdir, P.hand * 0.55));
  }
  // legs
  for (const [key, side] of [['R', 1], ['L', -1]]) {
    const spec = pose['leg' + key] ?? {};
    const hip = add(root, mul(pf.right, side * P.hipHalf));
    let kn, an;
    if (spec.kneeAt) {
      kn = add(hip, mul(norm(sub(spec.kneeAt, hip)), P.thigh));
      const f = spec.foot ? norm(sub(spec.foot, kn)) : resolveVec(spec.shin ?? { p: 0 }, side);
      an = add(kn, mul(f, P.shin));
    } else if (spec.foot || spec.footRel) {
      const t = spec.foot ?? add(root, spec.footRel);
      const hint = spec.knee ? norm(spec.knee) : norm(add(pf.fwd, mul(pf.right, side * 0.15)));
      const r = ik(hip, t, P.thigh, P.shin, hint);
      kn = r.mid; an = r.end;
    } else {
      const th = resolveVec(spec.thigh ?? { p: 0, a: 3 }, side);
      kn = add(hip, mul(th, P.thigh));
      const sn = resolveVec(spec.shin ?? spec.thigh ?? { p: 0, a: 3 }, side);
      an = add(kn, mul(sn, P.shin));
    }
    // foot direction
    const shinDir = norm(sub(an, kn));
    let fdir;
    const mode = spec.footDir ?? (an[1] < P.ankleY + 2.5 ? 'flat' : 'neutral');
    const bodyFwd = pf.fwd;
    if (Array.isArray(mode)) fdir = norm(mode);
    else if (mode === 'flat') {
      const yaw = (spec.toeOut ?? 8) * side * DEG;
      fdir = norm(rot(norm([bodyFwd[0], 0, bodyFwd[2]]), [0, 1, 0], -yaw));
      if (len([bodyFwd[0], 0, bodyFwd[2]]) < 0.2) fdir = norm([1, 0, 0]);
    } else {
      fdir = orth(bodyFwd, shinDir);
      if (mode === 'point') fdir = norm(add(fdir, mul(shinDir, 1.1)));
      if (typeof mode === 'number') fdir = norm(rot(fdir, norm(cross(shinDir, fdir)), mode * DEG));
    }
    const sole = mode === 'flat' ? [0, -1, 0] : shinDir;
    J['hip' + key] = hip; J['kn' + key] = kn; J['an' + key] = an;
    J['heel' + key] = add(add(an, mul(sole, 3.2)), mul(fdir, -2.6));
    J['toe' + key] = add(add(an, mul(sole, 3.4)), mul(fdir, 11.5));
  }
  return J;
}

// ---------- camera ----------
export function makeCamera(yawDeg = 25, elevDeg = 6) {
  const y = yawDeg * DEG, e = elevDeg * DEG;
  const c = [Math.sin(y), 0, Math.cos(y)];
  const right = [Math.cos(y), 0, -Math.sin(y)];
  const fwd = add(mul(c, Math.cos(e)), [0, Math.sin(e), 0]);
  const up = sub([0, Math.cos(e), 0], mul(c, Math.sin(e)));
  return {
    p: (pt) => [dot(pt, right), dot(pt, up), dot(pt, fwd)], // screen x, screen y (up), depth (toward viewer)
    view: fwd,
  };
}

// ---------- 2D shapes ----------
function circlePts(cx, cy, r, n = 28) {
  const out = [];
  for (let i = 0; i < n; i++) { const t = (i / n) * Math.PI * 2; out.push([cx + r * Math.cos(t), cy + r * Math.sin(t)]); }
  return out;
}
export function hull(pts) {
  const p = pts.slice().sort((a, b) => a[0] - b[0] || a[1] - b[1]);
  if (p.length < 3) return p;
  const crossZ = (o, a, b) => (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
  const lower = [], upper = [];
  for (const q of p) { while (lower.length >= 2 && crossZ(lower[lower.length - 2], lower[lower.length - 1], q) <= 0) lower.pop(); lower.push(q); }
  for (let i = p.length - 1; i >= 0; i--) { const q = p[i]; while (upper.length >= 2 && crossZ(upper[upper.length - 2], upper[upper.length - 1], q) <= 0) upper.pop(); upper.push(q); }
  upper.pop(); lower.pop();
  return lower.concat(upper);
}

/**
 * A drawable: { depth, blobs: [[{c:[x,y,z], r}...] ...] (each blob = convex hull of spheres, filled white with
 * black outline; blobs in one item share an outline), lines: [{pts3:[...], w}] interior detail strokes,
 * tubes: [{pts3, r}] }
 */
export class Scene {
  constructor() { this.items = []; }
  add(item) { this.items.push(item); return item; }
}

/** Projects + sorts + renders. opts: {ctx, cam, scale, ox, oy, lw} (screen px = ox + x*scale, oy - y*scale). */
export function drawScene(scene, opts) {
  const { ctx, cam, scale, ox, oy, lw } = opts;
  const P2 = (pt) => { const q = cam.p(pt); return [ox + q[0] * scale, oy - q[1] * scale, q[2]]; };
  const items = scene.items.map((it) => {
    let depth = it.depth;
    if (depth === undefined) {
      const pts = [];
      for (const b of it.blobs ?? []) for (const s of b) pts.push(s.c);
      for (const t of it.tubes ?? []) pts.push(...t.pts3);
      for (const f of it.faces ?? []) pts.push(...f.q);
      if (!pts.length) for (const l of it.lines ?? []) pts.push(...l.pts3);
      depth = pts.length ? pts.reduce((s, p) => s + cam.p(p)[2], 0) / pts.length : 0;
    }
    return { it, depth: depth + (it.bias ?? 0) + (it.layer === 'back' ? -1e4 : it.layer === 'front' ? 1e4 : 0) };
  });
  items.sort((a, b) => a.depth - b.depth);
  for (const { it } of items) {
    const view = cam.view;
    const vis = (it.faces ?? []).filter((f) => dot(f.n, view) > 1e-4).map((f) => f.q);
    const lines = (it.lines ?? []).filter((l) => !l.normal || dot(l.normal, view) > 0);
    drawItem(ctx, { ...it, lines, polys: [...(it.polys ?? []), ...vis] }, P2, scale, lw);
  }
}

function blobPoly(blob, P2, scale, inflate) {
  const pts = [];
  for (const s of blob) {
    const q = P2(s.c);
    const n = s.r * scale > 20 ? 40 : 24;
    pts.push(...circlePts(q[0], q[1], s.r * scale + inflate, n));
  }
  return hull(pts);
}
function fillPoly(ctx, poly, color) {
  if (!poly.length) return;
  ctx.beginPath(); ctx.moveTo(poly[0][0], poly[0][1]);
  for (let i = 1; i < poly.length; i++) ctx.lineTo(poly[i][0], poly[i][1]);
  ctx.closePath(); ctx.fillStyle = color; ctx.fill();
}
function strokePts(ctx, pts, w, closed = false, color = '#000') {
  if (pts.length < 2) return;
  ctx.beginPath(); ctx.moveTo(pts[0][0], pts[0][1]);
  for (let i = 1; i < pts.length; i++) ctx.lineTo(pts[i][0], pts[i][1]);
  if (closed) ctx.closePath();
  ctx.lineWidth = w; ctx.strokeStyle = color; ctx.lineCap = 'round'; ctx.lineJoin = 'round'; ctx.stroke();
}
function drawItem(ctx, it, P2, scale, lw) {
  const blobs = it.blobs ?? [];
  // tubes: polylines with a radius, outlined (rope, band, cable when thick)
  for (const t of it.tubes ?? []) {
    const pts = t.pts3.map(P2);
    strokePts(ctx, pts, 2 * t.r * scale + 2 * lw, false, '#000');
  }
  for (const b of blobs) fillPoly(ctx, blobPoly(b, P2, scale, lw), '#000');
  for (const t of it.tubes ?? []) {
    const pts = t.pts3.map(P2);
    if (2 * t.r * scale > 0.5) strokePts(ctx, pts, 2 * t.r * scale, false, '#fff');
  }
  for (const b of blobs) fillPoly(ctx, blobPoly(b, P2, scale, 0), '#fff');
  for (const l of it.lines ?? []) strokePts(ctx, l.pts3.map(P2), (l.w ?? 0.55) * lw, !!l.closed);
  for (const f of it.polys ?? []) { // flat faces (boxes): fill + outline
    const pts = f.map(P2);
    fillPoly(ctx, pts, '#fff');
    strokePts(ctx, pts, lw, true);
  }
}

// ---------- body to scene ----------
const capsule = (a, b, ra, rb) => [{ c: a, r: ra }, { c: lerp(a, b, 0.5), r: (ra + rb) / 2 }, { c: b, r: rb }];

/** Splits a capsule into overlapping convex pieces so the hull of (a..b) stays a tapered capsule. */
function seg(a, b, ra, rb) { return [{ c: a, r: ra }, { c: b, r: rb }]; }

function crossLine(a, b, t, r, cam, extra = 1.0) {
  // short stroke across a limb at parameter t, perpendicular on screen
  const c = lerp(a, b, t);
  const pa = cam.p(a), pb = cam.p(b);
  let dx = pb[0] - pa[0], dy = pb[1] - pa[1];
  const l = Math.hypot(dx, dy) || 1; dx /= l; dy /= l;
  // perpendicular in screen space -> back to world approx using camera right/up: emulate by small offsets
  return { c, nx: -dy, ny: dx, r: r * extra };
}

export function addBody(scene, J, cam, opts = {}) {
  const pf = J.pelvisF, cf = J.chestF;
  const view = cam.view;
  const facing = dot(cf.fwd, view); // >0: chest towards the viewer
  // ----- torso: hull of spheres (shoulders/deltoids, chest, lats, waist, hips, glutes)
  const chestC = lerp(J.mid, J.neckBase, 0.6);
  const T = (base, f, r_, u = 0) => add(add(add(base, mul(cf.fwd, f)), mul(cf.right, r_)), mul(cf.up, u));
  const Tp = (base, f, r_, u = 0) => add(add(add(base, mul(pf.fwd, f)), mul(pf.right, r_)), mul(pf.up, u));
  const torso = [
    { c: J.shR, r: 5.6 }, { c: J.shL, r: 5.6 },
    { c: T(chestC, 3.4, 6.2), r: 7.4 }, { c: T(chestC, 3.4, -6.2), r: 7.4 },
    { c: T(chestC, -3.4, 5.5), r: 7.6 }, { c: T(chestC, -3.4, -5.5), r: 7.6 },
    { c: T(J.neckBase, -0.5, 0, -1), r: 6.2 },
    { c: Tp(J.mid, 0.8, 4.8), r: 7.0 }, { c: Tp(J.mid, 0.8, -4.8), r: 7.0 },
    { c: Tp(J.hipR, -0.5, 0.8, 1.8), r: 7.4 }, { c: Tp(J.hipL, -0.5, -0.8, 1.8), r: 7.4 },
    { c: Tp(J.root, -3.6, 3, 0.2), r: 7.0 }, { c: Tp(J.root, -3.6, -3, 0.2), r: 7.0 },
  ];
  const lines = [];
  // waistband of the shorts (front half when visible)
  const band = [];
  for (let i = 0; i <= 16; i++) {
    const t = (i / 16) * Math.PI * 2;
    band.push({ p: Tp(J.root, Math.sin(t) * 7.6 - 1.4, Math.cos(t) * 10.4, 7.2), vis: Math.sin(t) });
  }
  // keep only the side facing the camera
  const bandVis = band.filter((b) => dot(sub(b.p, Tp(J.root, -1.4, 0, 7.2)), view) > -0.5).map((b) => b.p);
  if (bandVis.length > 2) lines.push({ pts3: bandVis, w: 0.55 });
  if (facing > 0.25) {
    // pectoral lower edges and the linea alba: a hint of the Everkinetic anatomy
    for (const s of [1, -1]) {
      const pts = [];
      for (let i = 0; i <= 8; i++) {
        const t = i / 8;
        pts.push(T(chestC, 7.2 + Math.sin(t * Math.PI) * 1.2, s * (1 + t * 9), -3.6 + Math.sin(t * Math.PI) * -1.2 + t * 4));
      }
      lines.push({ pts3: pts, w: 0.45 });
    }
    lines.push({ pts3: [T(chestC, 7.4, 0, -5), Tp(J.mid, 6.4, 0, 0), Tp(J.root, 6.6, 0, 9)], w: 0.4 });
  }
  scene.add({ blobs: [torso], lines, name: 'torso' });

  // ----- head + neck
  const hf = J.headF;
  const headBlob = [
    { c: J.head, r: P.headR },
    { c: add(add(J.head, mul(hf.fwd, 2.6)), mul(hf.up, -3.6)), r: 3.9 },
    { c: add(J.head, mul(hf.up, 1.4)), r: P.headR - 0.3 },
    { c: add(J.head, mul(hf.fwd, -1.0)), r: P.headR },
  ];
  const neckBlob = [{ c: add(J.neckBase, mul(cf.up, -1)), r: P.r.neck + 0.6 }, { c: add(J.neckTop, mul(hf.up, 1)), r: P.r.neck }];
  const earSide = dot(hf.right, view) >= 0 ? 1 : -1;
  const earVisible = Math.abs(dot(hf.right, view)) > 0.25;
  const earC = add(add(J.head, mul(hf.right, earSide * P.headR * 0.95)), add(mul(hf.up, -0.9), mul(hf.fwd, -1.5)));
  const ear = [];
  for (let i = 0; i <= 10; i++) { const t = -0.2 + (i / 10) * 2.2; ear.push(add(add(earC, mul(hf.fwd, Math.sin(t) * 1.4)), mul(hf.up, Math.cos(t) * 2.0))); }
  scene.add({ blobs: [neckBlob], bias: 0.6, name: 'neck' });
  scene.add({ blobs: [headBlob], lines: earVisible ? [{ pts3: ear, w: 0.5 }] : [], bias: 1.2, name: 'head' });

  for (const k of ['R', 'L']) {
    const sh = J['sh' + k], el = J['el' + k], wr = J['wr' + k], hand = J['hand' + k];
    const ua = norm(sub(el, sh)), fa = norm(sub(wr, el));
    // biceps/triceps bulge: offset towards the front of the arm
    const armFront = norm(sub(cf.fwd, mul(ua, dot(cf.fwd, ua))));
    const up = [{ c: add(sh, mul(ua, 1)), r: 5.0 }, { c: add(lerp(sh, el, 0.45), mul(armFront, 0.4)), r: 4.4 }, { c: el, r: 3.3 }];
    const fo = [{ c: el, r: 3.4 }, { c: lerp(el, wr, 0.28), r: 3.9 }, { c: wr, r: 2.4 }];
    const bend = Math.acos(Math.max(-1, Math.min(1, dot(ua, fa)))) / DEG;
    if (bend > 70) {
      scene.add({ blobs: [up], name: 'upper' + k });
      scene.add({ blobs: [fo], name: 'fore' + k, bias: opts.foreBias ?? 0.5 });
    } else {
      scene.add({ blobs: [up, fo], name: 'arm' + k });
    }
    const hd = norm(sub(hand, wr));
    scene.add({ blobs: [[{ c: add(wr, mul(hd, 1.2)), r: 2.6 }, { c: add(wr, mul(hd, 3.6)), r: 2.9 }, { c: hand, r: 2.1 }]], name: 'hand' + k, bias: 2.5 });
    // ----- leg
    const hip = J['hip' + k], kn = J['kn' + k], an = J['an' + k];
    const td = norm(sub(kn, hip)), sd = norm(sub(an, kn));
    const legBack = norm(sub(mul(pf.fwd, -1), mul(sd, dot(mul(pf.fwd, -1), sd))));
    const th = [{ c: hip, r: 7.6 }, { c: lerp(hip, kn, 0.4), r: 6.6 }, { c: kn, r: 4.4 }];
    const sn = [{ c: kn, r: 4.3 }, { c: add(lerp(kn, an, 0.3), mul(legBack, 1.3)), r: 4.5 }, { c: lerp(kn, an, 0.7), r: 3.0 }, { c: an, r: 2.7 }];
    const foot = [{ c: an, r: 3.0 }, { c: J['heel' + k], r: 2.8 }, { c: J['toe' + k], r: 2.0 }, { c: lerp(J['heel' + k], J['toe' + k], 0.6), r: 2.6 }];
    const kb = Math.acos(Math.max(-1, Math.min(1, dot(td, sd)))) / DEG;
    const hemC = lerp(hip, kn, 0.4);
    const across = norm(cross(td, view));
    const hr = 6.7;
    const hem = { pts3: [add(hemC, mul(across, hr)), add(hemC, mul(across, -hr))], w: 0.55 };
    if (kb > 65) {
      scene.add({ blobs: [th], lines: [hem], name: 'thigh' + k });
      scene.add({ blobs: [sn, foot], name: 'shin' + k, bias: 0.4 });
    } else {
      scene.add({ blobs: [th, sn, foot], lines: [hem], name: 'leg' + k });
    }
  }
}

// ---------- equipment primitives (all world units) ----------
/** Cylinder from centre c along unit axis ax, radius r, length L. Optional inner ring (plates). */
export function cylinder(c, ax, r, L, { ring = 0, n = 36 } = {}) {
  ax = norm(ax);
  const u = orth(Math.abs(ax[1]) < 0.9 ? [0, 1, 0] : [1, 0, 0], ax);
  const w = cross(ax, u);
  const blob = [];
  const a = add(c, mul(ax, -L / 2)), b = add(c, mul(ax, L / 2));
  // approximate the cylinder silhouette by spheres of radius ~L/2 along the rim circle
  const rr = Math.max(0.3, Math.min(L / 2, r * 0.25));
  for (let i = 0; i < n; i++) {
    const t = (i / n) * Math.PI * 2;
    const off = add(mul(u, Math.cos(t) * (r - rr)), mul(w, Math.sin(t) * (r - rr)));
    blob.push({ c: add(a, off), r: rr }, { c: add(b, off), r: rr });
  }
  const lines = [];
  if (ring) {
    // face ring on both faces (the visible one shows)
    for (const face of [a, b]) {
      const pts = [];
      for (let i = 0; i <= 24; i++) { const t = (i / 24) * Math.PI * 2; pts.push(add(face, add(mul(u, Math.cos(t) * ring), mul(w, Math.sin(t) * ring)))); }
      lines.push({ pts3: pts, w: 0.5, normal: face === a ? mul(ax, -1) : ax });
    }
  }
  return { blob, lines, a, b, ax };
}

export function sphere(c, r) { return [{ c, r }]; }

/** Axis-aligned-ish box: centre, half sizes [hx,hy,hz], yaw/pitch rotation (deg). Returns faces. */
export function boxFaces(c, h, { pitch = 0, yaw = 0, roll = 0 } = {}) {
  const R = (p) => {
    let q = p;
    if (roll) q = rot(q, [1, 0, 0], roll * DEG);
    if (pitch) q = rot(q, [0, 0, 1], -pitch * DEG);
    if (yaw) q = rot(q, [0, 1, 0], yaw * DEG);
    return add(c, q);
  };
  const corner = (sx, sy, sz) => R([sx * h[0], sy * h[1], sz * h[2]]);
  const faces = [
    { n: [1, 0, 0], q: [corner(1, -1, -1), corner(1, 1, -1), corner(1, 1, 1), corner(1, -1, 1)] },
    { n: [-1, 0, 0], q: [corner(-1, -1, -1), corner(-1, -1, 1), corner(-1, 1, 1), corner(-1, 1, -1)] },
    { n: [0, 1, 0], q: [corner(-1, 1, -1), corner(-1, 1, 1), corner(1, 1, 1), corner(1, 1, -1)] },
    { n: [0, -1, 0], q: [corner(-1, -1, -1), corner(1, -1, -1), corner(1, -1, 1), corner(-1, -1, 1)] },
    { n: [0, 0, 1], q: [corner(-1, -1, 1), corner(1, -1, 1), corner(1, 1, 1), corner(-1, 1, 1)] },
    { n: [0, 0, -1], q: [corner(-1, -1, -1), corner(-1, 1, -1), corner(1, 1, -1), corner(1, -1, -1)] },
  ];
  return faces.map((f) => {
    const n = sub(R(f.n), c);
    return { n, q: f.q };
  });
}

/** Projected bounds (world units, screen axes) of everything in the scene. */
export function sceneBounds(scene, cam) {
  let x0 = Infinity, x1 = -Infinity, y0 = Infinity, y1 = -Infinity;
  const ext = (p, r = 0) => { const q = cam.p(p); x0 = Math.min(x0, q[0] - r); x1 = Math.max(x1, q[0] + r); y0 = Math.min(y0, q[1] - r); y1 = Math.max(y1, q[1] + r); };
  for (const it of scene.items) {
    if (it.noBounds) continue;
    for (const b of it.blobs ?? []) for (const s of b) ext(s.c, s.r);
    for (const t of it.tubes ?? []) for (const p of t.pts3) ext(p, t.r);
    for (const f of it.faces ?? []) for (const p of f.q) ext(p);
    for (const l of it.lines ?? []) for (const p of l.pts3) ext(p);
  }
  return { x0, x1, y0, y1 };
}
