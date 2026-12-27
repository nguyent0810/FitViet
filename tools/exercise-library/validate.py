"""Validator for FitViet exercise-library authoring outputs.

Usage:
  python -I validate.py new <scratchpad>/lib/out/<chunk>.json <scratchpad>/lib/in/chunk_<chunk>.json <scratchpad>/lib/in/existing_full.json
  python -I validate.py overlay <scratchpad>/lib/out/overlay_<n>.json <scratchpad>/lib/in/existing_full.json <first_idx> <last_idx>
  python -I validate.py catalog app/src/main/assets/exercises/catalog.json   (the built asset, after build_catalog.py)
Prints every problem; exit code 1 when there is any.
"""
import json
import re
import sys

PATTERNS = {
    "SQUAT", "HINGE", "LUNGE", "HORIZONTAL_PUSH", "VERTICAL_PUSH", "HORIZONTAL_PULL", "VERTICAL_PULL", "CARRY",
    "CORE_ANTI_EXTENSION", "CORE_ANTI_ROTATION", "CORE_LATERAL", "CORE_FLEXION", "CORE_ROTATION",
    "ARM_CURL", "ARM_EXTENSION", "GRIP", "CHEST_FLY", "SHOULDER_ISOLATION", "LEG_ISOLATION", "CALF",
    "PLYOMETRIC", "OLYMPIC", "CARDIO", "MOBILITY",
}
EQUIPMENT = {
    "BODYWEIGHT", "BARBELL", "EZ_BAR", "TRAP_BAR", "DUMBBELL", "KETTLEBELL", "PLATE", "CABLE", "MACHINE",
    "SMITH_MACHINE", "BAND", "MEDICINE_BALL", "STABILITY_BALL", "BOSU_BALL", "FOAM_ROLLER", "BENCH", "BOX",
    "RACK", "PULL_UP_BAR", "DIP_BARS", "RINGS", "SUSPENSION", "LANDMINE", "SLED", "BATTLE_ROPE",
    "CLIMBING_ROPE", "JUMP_ROPE", "AB_WHEEL", "TREADMILL", "STATIONARY_BIKE", "ROWER", "ELLIPTICAL",
    "STAIR_CLIMBER", "SANDBAG", "STRONGMAN_IMPLEMENT", "STRAP", "STICK", "HYPER_BENCH", "GHD",
    "WRIST_ROLLER", "WEIGHT_BELT", "CHAINS", "LOW_BAR",
}
GROUPS = {"CHEST", "BACK", "LEGS", "GLUTEUS", "DELTOIDS", "BICEPS", "TRICEPS", "FOREARM", "ABS", "FUNCTIONAL", "CARDIO", "STRETCHING"}
MECH = {"COMPOUND", "ISOLATION"}
LEVEL = {"BEGINNER", "INTERMEDIATE", "ADVANCED"}
LATERALITY = {"BILATERAL", "UNILATERAL", "ALTERNATING"}
POSITION = {"STANDING", "BENT_OVER", "SEATED", "SUPINE", "PRONE", "SIDE_LYING", "KNEELING", "HALF_KNEELING",
            "QUADRUPED", "PLANK", "HANGING", "SUPPORT", "INVERTED", "LUNGE_STANCE"}
GRIP = {"PRONATED", "SUPINATED", "NEUTRAL", "MIXED", "ROTATING", None}
GRIP_WIDTH = {"NARROW", "SHOULDER", "WIDE", None}
STANCE = {"NARROW", "HIP", "SHOULDER", "WIDE", "SPLIT", "STAGGERED", "SINGLE_LEG", None}
LABELS = {"Ngực", "Vai trước", "Vai giữa", "Vai sau", "Vai", "Cầu vai", "Xô", "Lưng giữa", "Lưng dưới", "Tay trước",
          "Tay sau", "Cẳng tay", "Bụng", "Bụng chéo", "Cơ gập hông", "Mông", "Mông bên", "Đùi trước", "Đùi sau",
          "Bắp chân", "Háng", "Cổ", "Toàn thân", "Cơ chày trước", "Cơ răng cưa trước", "Cơ chóp xoay"}
BANNED = [r"\bkcal\b", r"\bcalo", r"calorie", r"đốt mỡ", r"giảm mỡ", r"đốt cháy", r"chữa", r"điều trị", r"trị liệu",
          r"burn(s|ing)? fat", r"fat[- ]burn", r"\bcure", r"\btreat(s|ment)?\b", r"giảm cân", r"weight loss", r"lose weight",
          r"bác sĩ khuyên", r"chứng minh khoa học", r"scientifically proven"]
KEY_RE = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")

problems = []


def err(where, msg):
    problems.append(f"{where}: {msg}")


def text_ok(where, s, field, min_len=3):
    if not isinstance(s, str) or len(s.strip()) < min_len:
        err(where, f"{field} missing/too short")
        return
    low = s.lower()
    for b in BANNED:
        if re.search(b, low):
            err(where, f"{field} contains banned claim word /{b}/: {s[:80]}")


def check_instructions(where, block, lang):
    if not isinstance(block, dict):
        err(where, f"{lang} instructions missing")
        return
    text_ok(where, block.get("setup"), f"{lang}.setup", 10)
    steps = block.get("steps")
    if not isinstance(steps, list) or not (2 <= len(steps) <= 6):
        err(where, f"{lang}.steps must be 2..6 lines")
    else:
        for s in steps:
            text_ok(where, s, f"{lang}.steps[]", 8)
    text_ok(where, block.get("breathing"), f"{lang}.breathing", 8)
    m = block.get("mistakes")
    if not isinstance(m, list) or not (1 <= len(m) <= 3):
        err(where, f"{lang}.mistakes must be 1..3 lines")
    else:
        for s in m:
            text_ok(where, s, f"{lang}.mistakes[]", 6)
    for field in ("setup", "breathing"):
        v = block.get(field)
        if isinstance(v, str) and re.match(r"^(Tư thế bắt đầu|Hơi thở|Setup|Breathing|Lỗi thường gặp|Common mistake)\s*:", v):
            err(where, f"{lang}.{field} must not repeat the section prefix")


def check_taxonomy(where, e, require_all=True):
    if e.get("pattern") not in PATTERNS:
        err(where, f"pattern {e.get('pattern')!r} invalid")
    eq = e.get("equipment")
    if not isinstance(eq, list) or not eq or any(x not in EQUIPMENT for x in eq) or len(set(eq)) != len(eq):
        err(where, f"equipment {eq!r} invalid")
    if e.get("laterality") not in LATERALITY:
        err(where, f"laterality {e.get('laterality')!r} invalid")
    if e.get("position") not in POSITION:
        err(where, f"position {e.get('position')!r} invalid")
    if e.get("grip") not in GRIP:
        err(where, f"grip {e.get('grip')!r} invalid")
    if e.get("gripWidth") not in GRIP_WIDTH:
        err(where, f"gripWidth {e.get('gripWidth')!r} invalid")
    if e.get("stance") not in STANCE:
        err(where, f"stance {e.get('stance')!r} invalid")
    inc = e.get("incline")
    if inc is not None and (not isinstance(inc, int) or not -45 <= inc <= 90):
        err(where, f"incline {inc!r} invalid")
    fam = e.get("family")
    if fam is not None:
        if not isinstance(fam, str) or not KEY_RE.match(fam):
            err(where, f"family {fam!r} invalid")
        for f in ("variantVi", "variantEn"):
            v = e.get(f)
            if not isinstance(v, str) or not (1 <= len(v) <= 24):
                err(where, f"{f} required (1..24 chars) when family is set, got {v!r}")
    else:
        if e.get("variantVi") or e.get("variantEn"):
            err(where, "variant labels without family")
    al = e.get("aliases", [])
    if not isinstance(al, list) or any(not isinstance(a, str) or not a.strip() for a in al):
        err(where, "aliases must be a list of strings")


def check_muscles(where, e, group):
    ms = e.get("muscles")
    if not isinstance(ms, list) or not ms:
        err(where, "muscles missing")
        return
    labels = []
    for m in ms:
        if not (isinstance(m, list) and len(m) == 2 and m[0] in LABELS and isinstance(m[1], int)):
            err(where, f"bad muscle entry {m!r} (label must be one of the allowed labels)")
            return
        labels.append(m[0])
    if len(set(labels)) != len(labels):
        err(where, f"duplicate muscle labels {labels}")
    if len(ms) > 5:
        err(where, "at most 1 primary + 4 secondary muscles")
    show = e.get("showInvolvement")
    if show not in (True, False):
        err(where, "showInvolvement must be true/false")
    pct = [m[1] for m in ms]
    if show:
        if sum(pct) != 100 or any(p <= 0 for p in pct):
            err(where, f"involvement must be >0 and sum to 100, got {pct}")
        elif any(p > pct[0] for p in pct[1:]):
            err(where, f"primary muscle must have the largest share, got {pct}")
    else:
        if any(p != 0 for p in pct):
            err(where, "showInvolvement=false needs all percents 0")
        if group not in ("CARDIO", "STRETCHING", "FUNCTIONAL") and e.get("pattern") not in ("CARRY", "OLYMPIC", "PLYOMETRIC", "CARDIO", "MOBILITY"):
            err(where, "showInvolvement=false is only for cardio/mobility/olympic/carries/plyometrics")


def check_new_exercise(where, e, existing_vi, existing_en):
    for f in ("key", "nameVi", "nameEn", "group", "mechanic", "level"):
        if not e.get(f):
            err(where, f"{f} missing")
    key = e.get("key", "")
    if not KEY_RE.match(key or ""):
        err(where, f"key {key!r} must be kebab-case a-z0-9")
    nv = e.get("nameVi", "")
    if not (3 <= len(nv) <= 60):
        err(where, f"nameVi length {len(nv)} not in 3..60")
    if nv.strip().lower() in existing_vi:
        err(where, f"nameVi {nv!r} collides with an existing exercise")
    ne = e.get("nameEn", "")
    if ne.strip().lower() in existing_en:
        err(where, f"nameEn {ne!r} collides with an existing exercise")
    if e.get("group") not in GROUPS:
        err(where, "group invalid")
    if e.get("mechanic") not in MECH:
        err(where, "mechanic invalid")
    if e.get("level") not in LEVEL:
        err(where, "level invalid")
    if e.get("source") not in ("fedb", "fitviet"):
        err(where, "source must be fedb or fitviet")
    if e.get("source") == "fedb" and not e.get("fedb"):
        err(where, "fedb source needs the list of merged fedb names in 'fedb'")
    text_ok(where, e.get("equipmentVi"), "equipmentVi", 2)
    check_taxonomy(where, e)
    check_muscles(where, e, e.get("group"))
    for f, lo, hi in (("sets", 1, 8), ("reps", 1, 100)):
        v = e.get(f)
        if not (isinstance(v, list) and len(v) == 2 and all(isinstance(x, int) for x in v) and lo <= v[0] <= v[1] <= hi):
            err(where, f"{f} {v!r} invalid")
    r = e.get("rest")
    if not isinstance(r, int) or not 10 <= r <= 300:
        err(where, f"rest {r!r} invalid")
    if not isinstance(e.get("plan"), bool):
        err(where, "plan must be true/false")
    check_instructions(where, e.get("vi"), "vi")
    check_instructions(where, e.get("en"), "en")


def unflatten(lines, setup, breathing, mistake):
    """The asset's flat instruction lines back into the authoring block (None when the template is broken)."""
    if not lines or not lines[0].startswith(setup):
        return None
    block = {"setup": lines[0][len(setup):], "steps": [], "breathing": None, "mistakes": []}
    for line in lines[1:]:
        if line.startswith(breathing):
            block["breathing"] = line[len(breathing):]
        elif line.startswith(mistake):
            block["mistakes"].append(line[len(mistake):])
        elif block["breathing"] is None:
            block["steps"].append(line)
        else:
            return None
    return block


def check_catalog(data):
    rows = data["overlay"] + data["exercises"]
    keys, vis, owners = {}, {}, {}
    for r in rows:
        where = f"row {r.get('key')}"
        k = r.get("key", "")
        if not KEY_RE.match(k):
            err(where, "key must be kebab-case")
        if k in keys:
            err(where, "duplicate key")
        keys[k] = r
        nv = r.get("nameVi", "")
        if not (3 <= len(nv) <= 60):
            err(where, f"nameVi length {len(nv)} not in 3..60")
        if nv.strip().lower() in vis:
            err(where, f"nameVi {nv!r} also used by {vis[nv.strip().lower()]}")
        vis[nv.strip().lower()] = k
        for f, allowed in (("group", GROUPS), ("mechanic", MECH), ("level", LEVEL)):
            if r.get(f) not in allowed:
                err(where, f"{f} invalid")
        check_taxonomy(where, r)
        check_muscles(where, r, r.get("group"))
        check_instructions(where, unflatten(r.get("vi", []), "Tư thế bắt đầu: ", "Hơi thở: ", "Lỗi thường gặp: "), "vi")
        check_instructions(where, unflatten(r.get("en", []), "Setup: ", "Breathing: ", "Common mistake: "), "en")
        for a in r.get("aliases", []) or []:
            t = " ".join(sorted(re.sub(r"[^a-z0-9]+", " ", a.lower().replace("'", "")).split()))
            if owners.get(t, k) != k:
                err(where, f"alias {a!r} also on {owners[t]}")
            owners[t] = k
    for r in rows:
        for n in r.get("formerVi", []) or []:
            if n.strip().lower() in vis:
                err(f"row {r['key']}", f"former name {n!r} is the current name of {vis[n.strip().lower()]}")
        fam = r.get("family")
        if fam and (fam not in keys or keys[fam].get("family") != fam):
            err(f"row {r['key']}", f"family {fam} has no base row")
    print(f"{len(rows)} catalog rows ({len(data['overlay'])} overlay, {len(data['exercises'])} JSON-only), "
          f"{sum(1 for r in rows if r.get('formerVi'))} renamed")


def main():
    mode = sys.argv[1]
    data = json.load(open(sys.argv[2], encoding="utf-8"))
    if mode == "catalog":
        check_catalog(data)
    elif mode == "new":
        chunk = json.load(open(sys.argv[3], encoding="utf-8"))
        existing = json.load(open(sys.argv[4], encoding="utf-8"))
        existing_vi = {x["nameVi"].strip().lower() for x in existing}
        existing_en = {x["nameEn"].strip().lower() for x in existing}
        existing_keys = {x["key"] for x in existing}
        exercises = data.get("exercises", [])
        keys = {}
        vis, ens = set(), set()
        for e in exercises:
            where = f"exercise {e.get('key')}"
            check_new_exercise(where, e, existing_vi, existing_en)
            k = e.get("key")
            if k in keys or k in existing_keys:
                err(where, "duplicate key (or collides with existing key)")
            keys[k] = e
            v = (e.get("nameVi") or "").strip().lower()
            if v in vis:
                err(where, "duplicate nameVi in this file")
            vis.add(v)
            n = (e.get("nameEn") or "").strip().lower()
            if n in ens:
                err(where, "duplicate nameEn in this file")
            ens.add(n)
        # family bases: a family key must be the key of its base, which is in this file or existing
        fam_keys = {e["family"] for e in exercises if e.get("family")}
        for fk in fam_keys:
            if fk not in keys and fk not in existing_keys:
                err(f"family {fk}", "family key must equal the key of its base exercise (new or existing)")
            if fk in keys and keys[fk].get("family") != fk:
                err(f"family {fk}", "the base exercise itself must have family == its own key")
        for b in data.get("familyBases", []):
            if b.get("key") not in existing_keys:
                err("familyBases", f"{b.get('key')} is not an existing key")
            for f in ("variantVi", "variantEn"):
                if not b.get(f):
                    err("familyBases", f"{b.get('key')}: {f} missing")
        # decisions cover the chunk exactly once
        want = {c["fedbIndex"] for c in chunk}
        got = {}
        for d in data.get("decisions", []):
            i = d.get("fedbIndex")
            where = f"decision fedb#{i}"
            if i not in want:
                err(where, "not in this chunk")
                continue
            if i in got:
                err(where, "decided twice")
            got[i] = d
            a = d.get("action")
            if a == "new":
                if d.get("key") not in keys:
                    err(where, "action new needs key of an exercise in this file")
            elif a == "duplicate_existing":
                if d.get("existingKey") not in existing_keys:
                    err(where, "duplicate_existing needs existingKey")
            elif a == "merged":
                if d.get("key") not in keys:
                    err(where, "merged needs key of the exercise in this file it was merged into")
            elif a == "drop":
                text_ok(where, d.get("reason"), "reason", 8)
            else:
                err(where, f"action {a!r} invalid")
        for i in want - set(got):
            err(f"decision fedb#{i}", "missing")
        for k, e in keys.items():
            if e.get("source") == "fedb" and not any(d.get("key") == k for d in got.values()):
                err(f"exercise {k}", "source fedb but no decision points at it")
        fitviet = [e for e in exercises if e.get("source") == "fitviet"]
        if len(fitviet) > 15 and want:
            err("file", f"{len(fitviet)} fitviet-original exercises, max 15")
        print(f"{len(exercises)} exercises ({len(fitviet)} original), {len(got)} decisions, "
              f"{sum(1 for d in got.values() if d.get('action') == 'drop')} drops, "
              f"{sum(1 for d in got.values() if d.get('action') == 'duplicate_existing')} duplicates of existing")
    elif mode == "overlay":
        existing = json.load(open(sys.argv[3], encoding="utf-8"))
        lo, hi = int(sys.argv[4]), int(sys.argv[5])
        want = {x["key"]: x for x in existing if lo <= x["idx"] <= hi}
        got = {}
        for e in data.get("overlay", []):
            k = e.get("key")
            where = f"overlay {k}"
            if k not in want:
                err(where, "not an existing key in this range")
                continue
            if k in got:
                err(where, "twice")
            got[k] = e
            x = want[k]
            if e.get("family") != x.get("family"):
                err(where, f"family must stay as registered: {x.get('family')!r}")
            if e.get("mechanic") not in MECH:
                err(where, "mechanic invalid")
            if e.get("level") not in LEVEL:
                err(where, "level invalid")
            if e.get("group") not in GROUPS:
                err(where, "group invalid")
            check_taxonomy(where, e)
            check_muscles(where, e, e.get("group"))
            check_instructions(where, e.get("vi"), "vi")
            check_instructions(where, e.get("en"), "en")
        for k in set(want) - set(got):
            err(f"overlay {k}", "missing")
        print(f"{len(got)} overlay entries")
    for p in problems:
        print("PROBLEM", p)
    print(f"{len(problems)} problems")
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
