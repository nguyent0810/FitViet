"""Builds app/src/main/assets/exercises/catalog.json from the authoring slices (R2 library expansion).

Inputs (an authoring directory, see docs/research/2026-12-27-exercise-library-expansion.md):
  <in>/existing_full.json   the 295 Kotlin seed exercises with their stable keys and registered families
  <out>/overlay_*.json      taxonomy + structured vi/en instructions for the Kotlin seeds
  <out>/<chunk>.json        new exercises written from the free-exercise-db text + decisions per fedb item
  fixes.json (next to this script)  hand corrections applied after the merge:
      drop / familyBases / patch   as before (patch: any field of a new exercise or an overlay)
      add        complete new exercises in the authoring format (same validation as authored ones)
      rename     {key: {"nameVi": new name, "formerVi": [older names]}}: a controlled rename. The name
                 the source data had is added to formerVi automatically; formerVi is written to the
                 asset so DatabaseSeeder can find (and rename) rows an older version seeded.
      nameEn     {key: new English name} for Kotlin seeds (keep SeedData in step, ExerciseCatalogTest checks)
      dropAliases {key: [aliases]} removed after the free-exercise-db aliases are collected

Usage: python -I build_catalog.py <authoring in dir> <authoring out dir> <repo root> [--report report.json]
Prints every reconciliation problem; exits 1 if any remains (nothing is written then).
"""
import glob
import json
import os
import re
import sys
import unicodedata

PREFIX_VI = {"setup": "Tư thế bắt đầu: ", "breathing": "Hơi thở: ", "mistake": "Lỗi thường gặp: "}
PREFIX_EN = {"setup": "Setup: ", "breathing": "Breathing: ", "mistake": "Common mistake: "}
TAXONOMY = ["group", "mechanic", "level", "pattern", "laterality", "equipment", "position", "grip", "gripWidth",
            "stance", "incline", "family", "variantVi", "variantEn", "aliases", "muscles", "showInvolvement"]


def flatten(block, prefixes):
    lines = [prefixes["setup"] + block["setup"].strip()]
    lines += [s.strip() for s in block["steps"]]
    lines.append(prefixes["breathing"] + block["breathing"].strip())
    lines += [prefixes["mistake"] + m.strip() for m in block["mistakes"]]
    return lines


def tokens(name):
    s = unicodedata.normalize("NFD", name)
    s = "".join(c for c in s if unicodedata.category(c) != "Mn").replace("đ", "d").replace("Đ", "D").lower()
    s = re.sub(r"[^a-z0-9]+", " ", s.replace("'", "")).strip()
    out = set()
    for w in s.split():
        if len(w) > 3 and w.endswith("s") and not w.endswith("ss") and w not in ("biceps", "triceps"):
            w = w[:-1]
        if w not in ("the", "a", "with", "and", "of", "on"):
            out.add(w)
    return " ".join(sorted(out))


def main():
    in_dir, out_dir, repo = sys.argv[1], sys.argv[2], sys.argv[3]
    report_path = sys.argv[sys.argv.index("--report") + 1] if "--report" in sys.argv else None
    here = os.path.dirname(os.path.abspath(__file__))
    fixes_path = os.path.join(here, "fixes.json")
    fixes = json.load(open(fixes_path, encoding="utf-8")) if os.path.exists(fixes_path) else {}
    problems = []

    existing = json.load(open(os.path.join(in_dir, "existing_full.json"), encoding="utf-8"))
    ex_by_key = {x["key"]: x for x in existing}

    overlay = {}
    for path in sorted(glob.glob(os.path.join(out_dir, "overlay_*.json"))):
        for e in json.load(open(path, encoding="utf-8"))["overlay"]:
            overlay[e["key"]] = e
    for k in ex_by_key:
        if k not in overlay:
            problems.append(f"overlay missing for existing {k}")

    exercises, decisions, family_bases = [], [], []
    for path in sorted(glob.glob(os.path.join(out_dir, "*.json"))):
        if os.path.basename(path).startswith("overlay_"):
            continue
        data = json.load(open(path, encoding="utf-8"))
        chunk = data.get("chunk", os.path.basename(path))
        for e in data["exercises"]:
            e["_chunk"] = chunk
            exercises.append(e)
        for d in data["decisions"]:
            d["_chunk"] = chunk
            decisions.append(d)
        family_bases += data.get("familyBases", [])

    for e in fixes.get("add", []):
        e = json.loads(json.dumps(e))
        e["_chunk"] = "fixes"
        exercises.append(e)

    # ---- hand fixes: drop / patch new exercises, patch overlays ----
    drop_keys = {d["key"]: d["reason"] for d in fixes.get("drop", [])}
    exercises = [e for e in exercises if e["key"] not in drop_keys]
    for d in decisions:
        if d.get("key") in drop_keys and d["action"] in ("new", "merged"):
            d["action"] = "drop"
            d["reason"] = drop_keys[d["key"]]
    for b in fixes.get("familyBases", []):
        family_bases.append(b)

    # ---- existing standalones turned into family bases (first claim wins) ----
    new_by_key = {e["key"]: e for e in exercises}
    for b in family_bases:
        o = overlay.get(b["key"]) or new_by_key.get(b["key"])
        if o is None:
            problems.append(f"familyBases: unknown existing key {b['key']}")
            continue
        if o.get("family") is None:
            o["family"] = b["key"]
            o["variantVi"] = b["variantVi"]
            o["variantEn"] = b["variantEn"]
        elif o["family"] != b["key"]:
            problems.append(f"familyBases: {b['key']} already in family {o['family']}")

    for key, patch in fixes.get("patch", {}).items():
        target = overlay.get(key) or next((e for e in exercises if e["key"] == key), None)
        if target is None:
            problems.append(f"fix patch for unknown key {key}")
            continue
        for field, value in patch.items():
            if field in ("vi", "en") and isinstance(value, dict):
                target[field].update(value)
            else:
                target[field] = value

    # ---- controlled renames (identity stays the key; the old names are kept as formerVi) ----
    former_vi = {}
    for key, r in fixes.get("rename", {}).items():
        target = ex_by_key.get(key) or next((e for e in exercises if e["key"] == key), None)
        if target is None:
            problems.append(f"rename of unknown key {key}")
            continue
        names = [target["nameVi"]] + [n for n in r.get("formerVi", []) if n != target["nameVi"]]
        if r["nameVi"] in names:
            problems.append(f"rename {key}: new name equals a former name")
        if key in ex_by_key:
            ex_by_key[key] = dict(ex_by_key[key], nameVi=r["nameVi"])
        else:
            target["nameVi"] = r["nameVi"]
        former_vi[key] = names
    for key, name in fixes.get("nameEn", {}).items():
        if key not in ex_by_key:
            problems.append(f"nameEn fix for unknown Kotlin seed {key} (patch nameEn of new exercises instead)")
            continue
        ex_by_key[key] = dict(ex_by_key[key], nameEn=name)

    # ---- aliases from duplicates of existing exercises ----
    for d in decisions:
        if d["action"] == "duplicate_existing" and d.get("aliasEn"):
            o = overlay.get(d["existingKey"])
            if o is not None:
                o.setdefault("aliases", [])
                if d["aliasEn"] not in o["aliases"]:
                    o["aliases"].append(d["aliasEn"])

    for key, drop in fixes.get("dropAliases", {}).items():
        target = overlay.get(key) or next((e for e in exercises if e["key"] == key), None)
        if target is None:
            problems.append(f"dropAliases for unknown key {key}")
            continue
        target["aliases"] = [a for a in target.get("aliases", []) or [] if a not in drop]

    # ---- global uniqueness ----
    all_rows = [("existing", k, ex_by_key[k]["nameVi"], ex_by_key[k]["nameEn"]) for k in ex_by_key] + \
               [("new", e["key"], e["nameVi"], e["nameEn"]) for e in exercises]
    seen_key, seen_vi, seen_en = {}, {}, {}
    for kind, key, vi, en in all_rows:
        for seen, value, label in ((seen_key, key, "key"), (seen_vi, vi.strip().lower(), "nameVi"), (seen_en, en.strip().lower(), "nameEn")):
            if value in seen:
                problems.append(f"duplicate {label} {value!r}: {seen[value]} and {key}")
            else:
                seen[value] = key

    # ---- aliases: drop the ones that read as another exercise's own name ----
    name_tokens = {tokens(en): key for _, key, _, en in all_rows}
    removed_aliases = []

    def clean_aliases(key, entry, own_en):
        out = []
        for a in entry.get("aliases", []) or []:
            t = tokens(a)
            owner = name_tokens.get(t)
            if owner is not None and owner != key:
                removed_aliases.append(f"{key}: {a!r} (is {owner})")
                continue
            if t == tokens(own_en) or a in out:
                continue
            out.append(a)
        entry["aliases"] = out

    for key, o in overlay.items():
        clean_aliases(key, o, ex_by_key[key]["nameEn"])
    for e in exercises:
        clean_aliases(e["key"], e, e["nameEn"])

    # an alias must point at one exercise only, or import matching depends on file order
    alias_owner = {}
    for key, entry in list(overlay.items()) + [(e["key"], e) for e in exercises]:
        for a in entry.get("aliases", []):
            t = tokens(a)
            if alias_owner.get(t, key) != key:
                problems.append(f"alias {a!r} on both {alias_owner[t]} and {key}")
            alias_owner[t] = key
    # a former name may never be (or become) another exercise's current name
    current_vi = {vi.strip().lower(): key for _, key, vi, _ in
                  [("existing", k, ex_by_key[k]["nameVi"], "") for k in ex_by_key] + [("new", e["key"], e["nameVi"], "") for e in exercises]}
    for key, names in former_vi.items():
        for n in names:
            owner = current_vi.get(n.strip().lower())
            if owner is not None:
                problems.append(f"former name {n!r} of {key} is the current name of {owner}")

    # ---- families ----
    members = {}
    for key, o in overlay.items():
        if o.get("family"):
            members.setdefault(o["family"], []).append((key, o))
    for e in exercises:
        if e.get("family"):
            members.setdefault(e["family"], []).append((e["key"], e))
    all_keys = set(ex_by_key) | {e["key"] for e in exercises}
    for fam, ms in members.items():
        if fam not in all_keys:
            problems.append(f"family {fam}: base exercise does not exist ({[m[0] for m in ms]})")
            continue
        if fam not in {m[0] for m in ms}:
            problems.append(f"family {fam}: base is not a member (members {[m[0] for m in ms]})")
        if len(ms) < 2:
            problems.append(f"family {fam}: only one member")
        for lang in ("variantVi", "variantEn"):
            labels = {}
            for key, m in ms:
                lab = (m.get(lang) or "").strip().lower()
                if not lab:
                    problems.append(f"family {fam}: {key} has no {lang}")
                elif lab in labels:
                    problems.append(f"family {fam}: {lang} {m.get(lang)!r} used by {labels[lab]} and {key}")
                else:
                    labels[lab] = key

    if problems:
        for p in problems:
            print("PROBLEM", p)
        print(f"{len(problems)} problems")
        sys.exit(1)

    # ---- write ----
    out_overlay = []
    for key, o in overlay.items():
        row = {"nameVi": ex_by_key[key]["nameVi"], "key": key}
        row.update({f: o.get(f) for f in TAXONOMY})
        row["plan"] = True
        if key in former_vi:
            row["formerVi"] = former_vi[key]
        row["vi"] = flatten(o["vi"], PREFIX_VI)
        row["en"] = flatten(o["en"], PREFIX_EN)
        out_overlay.append(row)
    out_ex = []
    for e in exercises:
        row = {f: e[f] for f in ("key", "nameVi", "nameEn", "equipmentVi", "sets", "reps", "rest")}
        row.update({f: e.get(f) for f in TAXONOMY})
        row["plan"] = bool(e.get("plan"))
        row["source"] = e["source"]
        if e["key"] in former_vi:
            row["formerVi"] = former_vi[e["key"]]
        row["vi"] = flatten(e["vi"], PREFIX_VI)
        row["en"] = flatten(e["en"], PREFIX_EN)
        out_ex.append(row)
    catalog = {
        "version": 1,
        "about": "FitViet exercise catalog. Exercise selection, classification and muscles partly compiled from the text of "
                 "free-exercise-db (https://github.com/yuhonas/free-exercise-db, Unlicense, based on wrkout/exercises.json); "
                 "every instruction was written for FitViet; no images from that dataset are used.",
        "overlay": out_overlay,
        "exercises": out_ex,
    }
    target = os.path.join(repo, "app", "src", "main", "assets", "exercises", "catalog.json")
    os.makedirs(os.path.dirname(target), exist_ok=True)
    with open(target, "w", encoding="utf-8", newline="\n") as f:
        json.dump(catalog, f, ensure_ascii=False, separators=(",", ":"))
        f.write("\n")
    print(f"wrote {target}: {len(out_overlay)} overlay, {len(out_ex)} new, {os.path.getsize(target)} bytes")
    if report_path:
        report = {
            "decisions": decisions,
            "removedAliases": removed_aliases,
            "families": {fam: [m[0] for m in ms] for fam, ms in members.items()},
            "handDrops": drop_keys,
        }
        json.dump(report, open(report_path, "w", encoding="utf-8"), ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main()
