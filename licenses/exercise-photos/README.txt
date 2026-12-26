Exercise illustrations: sources and licences
============================================

Files: app/src/main/res/drawable-nodpi/*.webp. Everkinetic drawings (wger_*, ek_*) cover 141 of the 272
seeded exercises; FitViet's own drawings (gen_*) cover the other 131.
Per-file attribution (author, licence, source page, original URL, changes made) is in
app/src/main/assets/credits/exercise_media.json and shown in the app on the
"Ghi công nội dung / Content credits" screen (nav route `credits`).
Mapping report: docs/audit/2026-12-26-exercise-media-mapping.md.

All images are line drawings from the Everkinetic exercise illustration set
(everkinetic.com, created by Greg Priday), obtained from two places:

1. wger.de (https://wger.de, public REST API /api/v2/exerciseimage/), files named
   wger_<wger image id>.webp. Licence recorded by wger for each of these images: CC BY-SA 3.0
   (Creative Commons Attribution-ShareAlike 3.0 Unported,
   https://creativecommons.org/licenses/by-sa/3.0/). Author: Everkinetic.
   One file (wger_3.webp, "Crunches-1") has an empty author field on wger; it is the first frame
   of the Everkinetic pair whose second frame is credited to Everkinetic, and is credited to
   Everkinetic with a note in the JSON.

2. github.com/everkinetic/data (dist/png/<id>-relaxation.png and <id>-tension.png), files named
   ek_<id>_relaxation.webp / ek_<id>_tension.webp, used where wger has no usable image.
   Licence: CC BY-SA 4.0 (Creative Commons Attribution-ShareAlike 4.0 International,
   https://creativecommons.org/licenses/by-sa/4.0/), per the repository's LICENSE.md.
   Author: Greg Priday (Everkinetic).

Changes made to every file (ShareAlike: the adapted files are offered under the same licence as
their source): cropped to the figure, scaled, placed on a white 800x533 canvas, converted to
lossy WebP. The start and end frames of one exercise share one scale factor.

Not used, although wger lists them with a Creative Commons licence: AI-generated images,
images credited to yuhonas/free-exercise-db (the photos that were removed), images whose
derivative-source URL points at a commercial site, and all other user uploads, because a
visual check found many of them copied from commercial or stock sources. See the mapping
report for details.

FitViet's own drawings (gen_<exercise>_1.webp / gen_<exercise>_2.webp, 262 files for 131 exercises)
-------------------------------------------------------------------------------------------------
Exercises with no licensed Everkinetic image use drawings FitViet made itself with the figure generator in
tools/exercise-media/generated (a parametric human figure posed by keyframes, rendered with Canvas in
headless Chrome). They are FitViet's own work, not adapted from any third-party image, and are credited in
exercise_media.json with licence "Own work (FitViet)" and author "FitViet (generated, own work)"; the credits
screen lists them under "Hình minh hoạ do FitViet tạo / Illustrations made by FitViet". The generator follows
the approach of doorlessai/explainer-video (MIT, commit 59c67820c7d50dedc981f2fb9fe688d1c129d707); its MIT
notice is reproduced in tools/exercise-media/generated/README.md. No code from it ships in the app.

An exercise with neither kind of image (e.g. one added later) shows the app's built-in placeholder (initial
letter and "Chưa có hình minh hoạ / No illustration yet").

Earlier versions of the app bundled photos from github.com/yuhonas/free-exercise-db. Those
photos are not public domain and have been removed. The free-exercise-db JSON data that is
still used (exercise selection and English names) is credited in
licenses/exercise-data/UNLICENSE-free-exercise-db.txt.
