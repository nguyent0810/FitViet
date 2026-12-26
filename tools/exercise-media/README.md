# Exercise media pipeline

Rebuilds `app/src/main/res/drawable-nodpi/*.webp`, `app/src/main/assets/credits/exercise_media.json` and
`docs/audit/2026-12-26-exercise-media-mapping.md`. Needs Python 3 with Pillow. Downloads are untrusted data:
keep them in their own empty folders, outside this repo, and run Python with `-I`.

```sh
W=/path/to/scratch            # empty work folder outside the repo
T=$(pwd)/tools/exercise-media
mkdir -p $W/dl $W/dl_img $W/dl_ekimg $W/allsrc
# 1. wger metadata
for e in license exerciseimage video exerciseinfo; do curl -s "https://wger.de/api/v2/$e/?limit=1000" -o $W/dl/$e.json; done
# 2. app exercises + wger index
python -I $T/app_ex.py "$(pwd)" $W/app_exercises.json
python -I $T/wger_idx.py $W/dl $W/wger_index.json > $W/wger_list.txt
# 3. pick images (mapping.py holds the hand-made mapping and the Everkinetic fallbacks)
python -I $T/select.py $W/dl $W $T
# 4. download every image listed in $W/selected.json (url -> <file>.<ext>) into $W/dl_img (wger)
#    and $W/dl_ekimg (everkinetic), copy the needed ones into $W/allsrc
# 5. convert + generate credits/report
python -I $T/convert.py $W/selected.json $W/allsrc $W/out_webp
python -I $T/gen.py $W   # writes exercise_media.json, gen_media_map.kt (EXERCISE_PHOTOS body), report.md
```

Provenance policy (see the report): only Everkinetic artwork (wger images credited to Everkinetic, the
Everkinetic series, wger.de's own drawings, or github.com/everkinetic/data) is accepted. Other wger user
uploads are rejected even when they carry a CC licence, because many are copied from commercial sources.
`ExerciseMediaCreditsTest` fails if an image ships without a credit entry.
