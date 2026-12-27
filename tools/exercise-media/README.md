> **Retired (r2-motion-wire, 2026-12-27).** The app no longer ships these drawings: every exercise visual is drawn at
> runtime by the motion engine (`app/src/main/java/com/fitviet/app/ui/exercise/motion`, design doc
> `docs/research/2026-12-27-exercise-motion-system.md` §10). The scripts that wrote into `app/` (`add_everkinetic.py`,
> `generated/to_webp.py`, `reencode.py`) now exit immediately; the rest are kept for reference.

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

### File format

Every drawing is an 800x533 **8-level lossless WebP** (grey levels snapped, near-white to white, near-black to
black), written by `line_art_webp.save_line_art`, which `convert.py`, `add_everkinetic.py` and
`generated/to_webp.py` all call. It replaced lossy q70-72 WebP on 2026-12-27 (6.88 MB -> 4.58 MB for 578 files,
no visible change in either theme: `docs/perf/webp-compare/`). To re-encode files added some other way, or to
check that everything shipped is in this format:

```sh
python -I tools/exercise-media/reencode.py "$(pwd)"           # re-encode in place (idempotent)
python -I tools/exercise-media/reencode.py "$(pwd)" --check   # exit 1 if any file is not in this format
```

### Adding drawings for new exercises (P1-7)

Exercises added after the first pass are mapped in `mapping.E_EXPANSION` (const -> Everkinetic id, match) and
applied incrementally, without re-running the wger steps:

```sh
python -I $T/add_everkinetic.py list "$(pwd)" > $W/ek_urls.txt     # PNGs to download into $W/ekpng
python -I $T/add_everkinetic.py build "$(pwd)" $W/ekpng $W/ekwebp > $W/kt_lines.txt
# copy $W/ekwebp/*.webp to app/src/main/res/drawable-nodpi/ and paste kt_lines.txt into EXERCISE_PHOTOS
```

`build` converts like `convert.py`, adds/extends the entries in `assets/credits/exercise_media.json` and reuses
files already shipped. Some Everkinetic ids have no PNG in the repository (0003, 0084, 0283); skip those.

### Exercises without a licensed drawing

FitViet draws those itself: see `generated/README.md` (parametric figure posed per exercise, rendered in headless
Chrome, converted to the same 800x533 WebP format, credited as "Own work (FitViet)").
