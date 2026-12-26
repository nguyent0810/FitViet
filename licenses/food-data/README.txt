FitViet food dataset (app/src/main/assets/foods/vn_foods.json)
==============================================================

Nutrient values
---------------
Source: U.S. Department of Agriculture, Agricultural Research Service.
FoodData Central, SR Legacy data set (April 2018 release). https://fdc.nal.usda.gov/

FoodData Central data are in the public domain and published under CC0 1.0 Universal
(https://creativecommons.org/publicdomain/zero/1.0/). No permission is needed to use them.
USDA asks for the citation above as a courtesy. USDA does not endorse FitViet.

Only SR Legacy records are used (no Branded Foods records). Each ingredient in the dataset
keeps its FDC id ("fdcId") so every number can be traced back to its USDA record.

Dish recipes and portions
-------------------------
The list of dishes, the ingredient grams per portion and the portion sizes were written for
FitViet (tools/food-data/foods.py). Dish nutrient values are calculated from those recipes and
the USDA values above. They are estimates for typical home or street portions.

Not used
--------
The Vietnamese National Institute of Nutrition food composition table and the ASEAN Food
Composition Database are not used: neither has an open licence.
