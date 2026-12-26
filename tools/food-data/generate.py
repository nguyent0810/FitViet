# -*- coding: utf-8 -*-
"""Builds app/src/main/assets/foods/vn_foods.json from foods.py + ingredients.py and USDA
FoodData Central SR Legacy nutrient values.

Usage (from the repo root):
  python tools/food-data/generate.py
      Rebuilds the JSON from the committed cache tools/food-data/fdc_cache.json (no network).
  python tools/food-data/generate.py --sr-csv <dir with SR Legacy food.csv + food_nutrient.csv>
      Refreshes fdc_cache.json from the bulk SR Legacy CSV download first, then rebuilds.
      Download: https://fdc.nal.usda.gov/download-datasets (SR Legacy, CSV, April 2018 release).

Output is deterministic: same inputs, same bytes.
"""
import argparse
import csv
import json
import os
import re
import sys
import unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from foods import BASIC, DISHES  # noqa: E402
from ingredients import INGREDIENTS  # noqa: E402

REPO = os.path.abspath(os.path.join(HERE, "..", ".."))
DEFAULT_CACHE = os.path.join(HERE, "fdc_cache.json")
DEFAULT_OUT = os.path.join(REPO, "app", "src", "main", "assets", "foods", "vn_foods.json")

# FDC nutrient ids (SR Legacy): energy kcal, protein, carbohydrate by difference, total fat,
# total dietary fiber, ethyl alcohol.
NUTRIENTS = {"1008": "kcal", "1003": "protein", "1005": "carb", "1004": "fat", "1079": "fiber", "1018": "alcohol"}
DATASET_VERSION = 1
SKIP_IN_DESCRIPTION = {"water", "salt"}


def normalize(text):
    """Same rule as the app's VietnameseText.normalize: strip accents, đ->d, lowercase."""
    decomposed = unicodedata.normalize("NFD", text)
    stripped = "".join(c for c in decomposed if unicodedata.category(c) != "Mn")
    stripped = stripped.replace("đ", "d").replace("Đ", "D").lower()
    return re.sub(r"\s+", " ", stripped).strip()


def slugify(text):
    return re.sub(r"[^a-z0-9]+", "-", normalize(text)).strip("-")


def refresh_cache(sr_dir, cache_path):
    wanted = {str(v[2]) for v in INGREDIENTS.values()}
    cache = {}
    with open(os.path.join(sr_dir, "food.csv"), encoding="utf-8") as f:
        for row in csv.DictReader(f):
            if row["fdc_id"] in wanted:
                cache[row["fdc_id"]] = {"description": row["description"], "dataType": row["data_type"],
                                        **{k: 0.0 for k in NUTRIENTS.values()}}
    with open(os.path.join(sr_dir, "food_nutrient.csv"), encoding="utf-8") as f:
        for row in csv.DictReader(f):
            key = NUTRIENTS.get(row["nutrient_id"])
            if key and row["fdc_id"] in cache:
                cache[row["fdc_id"]][key] = float(row["amount"])
    missing = wanted - set(cache)
    if missing:
        sys.exit(f"FDC ids not found in SR Legacy CSV: {sorted(missing)}")
    for rec in cache.values():
        if rec["dataType"] != "sr_legacy_food":
            sys.exit(f"Not an SR Legacy record: {rec}")
    with open(cache_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump({k: cache[k] for k in sorted(cache, key=int)}, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print(f"cache: {len(cache)} FDC records -> {cache_path}")


def per_gram(cache, key):
    """Nutrients per gram of ingredient `key` in its weighed state."""
    _, _, fdc_id, factor, _ = INGREDIENTS[key]
    rec = cache[str(fdc_id)]
    return {n: rec[n] / 100.0 / factor for n in NUTRIENTS.values()}


def build_entry(cache, name_vi, name_en, category, serving_name, lines, tags, is_dish):
    totals = {n: 0.0 for n in NUTRIENTS.values()}
    grams_total = 0.0
    ingredients = []
    for key, grams in lines:
        if key not in INGREDIENTS:
            sys.exit(f"{name_vi}: unknown ingredient '{key}'")
        g = per_gram(cache, key)
        for n in totals:
            totals[n] += g[n] * grams
        grams_total += grams
        vi, _, fdc_id, _, _ = INGREDIENTS[key]
        ingredients.append({"name": vi, "grams": grams, "fdcId": fdc_id})
    per100 = {n: totals[n] * 100.0 / grams_total for n in totals}
    kcal_serving = totals["kcal"]

    all_tags = list(tags)
    if is_dish and "món Việt" not in all_tags:
        all_tags.insert(0, "món Việt")
    if per100["kcal"] > 0 and per100["protein"] * 4 / per100["kcal"] >= 0.30 and per100["protein"] >= 8:
        all_tags.append("giàu đạm")

    if is_dish:
        names = []
        for key, grams in sorted(lines, key=lambda kg: -kg[1]):
            if key in SKIP_IN_DESCRIPTION:
                continue
            vi = INGREDIENTS[key][0]
            if vi not in names:
                names.append(vi)
        description = "Gồm: " + ", ".join(names[:6]) + "."
    else:
        description = f"Khẩu phần: {serving_name} ({grams_total:g} g)."

    return {
        "id": slugify(name_vi),
        "nameVi": name_vi,
        "nameEn": name_en,
        "category": category,
        "descriptionVi": description,
        "servingName": serving_name,
        "servingGrams": round(grams_total, 1),
        "per100g": {
            "kcal": int(round(per100["kcal"])),
            "protein": round(per100["protein"], 1),
            "carb": round(per100["carb"], 1),
            "fat": round(per100["fat"], 1),
            "fiber": round(per100["fiber"], 1),
            "alcohol": round(per100["alcohol"], 1),
        },
        "kcalPerServing": int(round(kcal_serving)),
        "ingredients": ingredients,
        "tags": sorted(set(all_tags), key=all_tags.index),
    }


def validate(entries):
    problems = []
    seen_ids, seen_names = set(), set()
    for e in entries:
        if e["id"] in seen_ids:
            problems.append(f"duplicate id {e['id']}")
        seen_ids.add(e["id"])
        nn = normalize(e["nameVi"])
        if nn in seen_names:
            problems.append(f"duplicate normalized name {nn}")
        seen_names.add(nn)
        if e["servingGrams"] <= 0:
            problems.append(f"{e['id']}: serving <= 0")
        p = e["per100g"]
        atwater = 4 * p["protein"] + 4 * p["carb"] + 9 * p["fat"] + 7 * p["alcohol"]
        if abs(p["kcal"] - atwater) > max(0.15 * atwater, 8):
            problems.append(f"{e['id']}: kcal {p['kcal']} vs 4P+4C+9F {atwater:.0f}")
    return problems


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--sr-csv", help="directory with SR Legacy food.csv and food_nutrient.csv")
    ap.add_argument("--cache", default=DEFAULT_CACHE)
    ap.add_argument("--out", default=DEFAULT_OUT)
    args = ap.parse_args()

    if args.sr_csv:
        refresh_cache(args.sr_csv, args.cache)
    with open(args.cache, encoding="utf-8") as f:
        cache = json.load(f)

    entries = []
    for name_vi, name_en, cat, serving, grams, key, tags in BASIC:
        entries.append(build_entry(cache, name_vi, name_en, cat, serving, [(key, grams)], tags, is_dish=False))
    for name_vi, name_en, cat, serving, lines, tags in DISHES:
        entries.append(build_entry(cache, name_vi, name_en, cat, serving, lines, tags, is_dish=True))

    problems = validate(entries)
    if problems:
        print("\n".join(problems))
        sys.exit(1)

    doc = {
        "version": DATASET_VERSION,
        "source": "Nutrient values computed from USDA FoodData Central (SR Legacy), public domain (CC0). "
                  "Dish recipes and portions written for FitViet.",
        "foods": entries,
    }
    os.makedirs(os.path.dirname(args.out), exist_ok=True)
    # One food per line: small file, readable diffs.
    head = json.dumps({k: v for k, v in doc.items() if k != "foods"}, ensure_ascii=False)[:-1]
    lines = [json.dumps(e, ensure_ascii=False, separators=(",", ":")) for e in entries]
    with open(args.out, "w", encoding="utf-8", newline="\n") as f:
        f.write(head + ',\n "foods": [\n  ' + ",\n  ".join(lines) + "\n ]\n}\n")
    print(f"{len(entries)} foods ({len(BASIC)} basic, {len(DISHES)} dishes) -> {args.out}")


if __name__ == "__main__":
    main()
