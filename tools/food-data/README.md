# Food dataset generator (P1-6)

Builds `app/src/main/assets/foods/vn_foods.json`: about 460 entries, basic foods a gym-goer
logs (rice, chicken breast, eggs, tofu, milk, fruit...) plus Vietnamese dishes (phở, bún, cơm,
món mặn, canh, xôi, cháo, bánh mì, cuốn, ăn vặt, chè, đồ uống, rau xào).

```sh
python tools/food-data/generate.py                        # rebuild from the committed cache
python tools/food-data/generate.py --sr-csv <SR CSV dir>  # refresh the cache from USDA first
```

Python 3.10+, standard library only. The output is deterministic.

## Files

| File | What |
| --- | --- |
| `ingredients.py` | Every ingredient, mapped to one USDA FoodData Central SR Legacy record (FDC id), with a yield factor where the recipe weighs a different state than the record |
| `foods.py` | The food list: basic foods (one ingredient, one portion) and dishes (own standard recipes, grams per portion) |
| `fdc_cache.json` | The nutrient values of the FDC records used (kcal, protein, carbohydrate, fat, fiber, alcohol per 100 g), extracted from the SR Legacy CSV. Public domain. |
| `generate.py` | Computes per-100 g values and writes the asset; fails on unknown ingredients, duplicate slugs/names or values that break the Atwater check |

## Method

1. **Dish list.** Written by hand from common Vietnamese dishes, street snacks and drinks. Dish
   names are not copyrightable.
2. **Recipes.** Each dish has a FitViet standard recipe: ingredient grams for one typical
   portion ("1 tô", "1 đĩa", "1 ổ"...). The portion weight is the sum of the ingredient grams.
   Ingredients are weighed in the state of their FDC record, so cooked meat is weighed cooked and
   broth is weighed as broth; no further cooking yield is applied to those.
3. **Nutrients.** Per-100 g values of every ingredient come from USDA FoodData Central, SR Legacy
   only (no Branded records): nutrient 1008 (energy, kcal), 1003 (protein), 1005 (carbohydrate by
   difference), 1004 (total fat), 1079 (fiber), 1018 (alcohol). Dish value per 100 g =
   sum(ingredient value x grams) / portion grams.
4. **Checks.** `generate.py` and the app's unit tests check that every entry satisfies
   kcal ≈ 4·protein + 4·carb + 9·fat (+ 7·alcohol) within ±15 %, with an 8 kcal floor for very
   low-energy foods (herbs, coffee, leafy vegetables) where the percentage is meaningless.
   Portion energies were reviewed against common knowledge (for example phở bò tái ≈ 530 kcal,
   cơm tấm sườn ≈ 700 kcal, bánh mì thịt ≈ 440 kcal, cà phê sữa đá ≈ 100 kcal).

## Assumptions (see the `note` column in `ingredients.py`)

- Fresh rice noodles (phở, bún, hủ tiếu, bánh canh, mì Quảng) all use the cooked rice noodle record.
- Dry glass noodles weigh 4.4x after soaking/cooking; dry tapioca pearls 2.5x after boiling.
- Rice paper and steamed rice sheets are modelled as rice flour (dry matter) plus the water they absorb.
- Pork belly uses the raw record; the weight lost on cooking is assumed to be offset by sauce.
- Local ingredients without a USDA record use the closest one: basa/tra as channel catfish,
  snakehead and other white fish as cod, giò lụa as pork bologna, Vietnamese baguette as French
  bread, rau ngót/mồng tơi/rau đay/lá lốt as spinach, bầu/bí xanh as summer squash, green papaya as
  papaya, Vietnamese pickles as dill pickles, phin coffee as espresso, sugarcane juice as a sugar
  solution (48 g sugar per 300 g glass).
- Shrimp paste (mắm tôm) is modelled as fish sauce; tamarind and kumquat sauces as sugar and lime juice.
- Bone broths use the home-prepared beef stock record; chicken dishes use chicken stock.

## Licences

USDA FoodData Central is public domain (CC0); see `licenses/food-data/README.txt`. The recipes,
portions and dish list in `foods.py` are FitViet's own work. The Vietnamese National Institute of
Nutrition table and the ASEAN food composition table are **not** used or copied.

## Adding a food

Add the ingredient to `ingredients.py` if needed (look the FDC id up in the SR Legacy CSV or on
fdc.nal.usda.gov; SR Legacy only), add the row to `foods.py`, run `generate.py --sr-csv ...` so the
new record lands in the cache, and commit all four files plus the regenerated JSON. Keep the
Vietnamese name unique after removing accents: the app matches seed rows by that name, so
renaming an entry creates a new row on existing installs instead of updating the old one.
