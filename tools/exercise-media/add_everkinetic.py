# P1-7 (2026-12-26): adds Everkinetic drawings for exercises added after the first media pass, without
# re-running the whole wger pipeline. Reads mapping.E_EXPANSION, merges into the shipped credits file and
# prints the EXERCISE_PHOTOS lines to paste into ui/exercise/ExerciseMedia.kt.
#
# usage:
#   python -I add_everkinetic.py list   <repo>                 -> prints the PNG URLs still to download
#   python -I add_everkinetic.py build  <repo> <png_dir> <out_webp_dir>
#       png_dir holds <id>-relaxation.png / <id>-tension.png downloaded from
#       https://raw.githubusercontent.com/everkinetic/data/main/dist/png/ (keep it outside the repo).
#       Writes the WebPs into out_webp_dir (copy them to app/src/main/res/drawable-nodpi/), updates
#       app/src/main/assets/credits/exercise_media.json in place and prints the Kotlin map lines.
import sys as _sys
_sys.exit('RETIRED (r2-motion-wire): the app no longer ships exercise drawings; every exercise visual is drawn by '
          'the motion engine (app/src/main/java/com/fitviet/app/ui/exercise/motion). This tool is kept for reference '
          'only and must not write into app/ again.')

import json, os, re, sys, io
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mapping import E, E_EXPANSION
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')
mode, repo = sys.argv[1], sys.argv[2]
CREDITS = os.path.join(repo, 'app/src/main/assets/credits/exercise_media.json')
CHANGES = 'Cropped to the figure, scaled, placed on a white 800x533 canvas and converted to lossy WebP.'
RAW = 'https://raw.githubusercontent.com/everkinetic/data/main/dist/png/%s-%s.png'
BLOB = 'https://github.com/everkinetic/data/blob/main/dist/png/%s-%s.png'

# English names come from the seed sources: SeedData.kt (ExerciseEntity blocks) and the expansion files (ex(...) calls).
seed_dir = os.path.join(repo, 'app/src/main/java/com/fitviet/app/data/local/seed')
names = {}
for fn in os.listdir(seed_dir):
    src = open(os.path.join(seed_dir, fn), encoding='utf-8').read()
    names.update(re.findall(r'nameVi = SeedExerciseNames\.(\w+),\s*nameEn = "([^"]+)"', src))
    names.update(re.findall(r'ex\(\s*SeedExerciseNames\.(\w+),\s*"([^"]+)"', src))

phases = ('relaxation', 'tension')
if mode == 'list':
    for ek in sorted({v[0] for v in E_EXPANSION.values()}):
        for ph in phases:
            print(RAW % (ek, ph))
    sys.exit(0)

png_dir, out_dir = sys.argv[3], sys.argv[4]
os.makedirs(out_dir, exist_ok=True)
from PIL import Image, ImageOps
from line_art_webp import save_line_art
W, H, PAD = 800, 533, 16
def load(path):
    im = Image.open(path); im.seek(0)
    im = ImageOps.exif_transpose(im).convert('RGBA')
    im = Image.alpha_composite(Image.new('RGBA', im.size, (255, 255, 255, 255)), im).convert('RGB')
    box = ImageOps.invert(im.convert('L')).point(lambda p: 255 if p > 12 else 0).getbbox()
    return im.crop(box) if box else im

credits = json.load(open(CREDITS, encoding='utf-8'))
by_file = {f['file']: f for f in credits['files']}
shipped_before = {v[0] for v in E.values()}
kt = []
for const, (ek, match) in E_EXPANSION.items():
    files = ['ek_%s_%s' % (ek, ph) for ph in phases]
    if ek not in shipped_before and not all(os.path.exists(os.path.join(out_dir, f + '.webp')) for f in files):
        # Same conversion as convert.py: one shared scale factor so both frames keep their relative size.
        ims = [load(os.path.join(png_dir, '%s-%s.png' % (ek, ph))) for ph in phases]
        s = min(min(min((W - 2 * PAD) / im.width, (H - 2 * PAD) / im.height) for im in ims), 2.0)
        for f, im in zip(files, ims):
            im = im.resize((max(1, round(im.width * s)), max(1, round(im.height * s))), Image.LANCZOS)
            canvas = Image.new('RGB', (W, H), (255, 255, 255))
            canvas.paste(im, ((W - im.width) // 2, H - PAD - im.height))
            save_line_art(canvas, os.path.join(out_dir, f + '.webp'))
    for f, ph in zip(files, phases):
        entry = by_file.get(f + '.webp')
        if entry is None:
            entry = by_file[f + '.webp'] = dict(file=f + '.webp', exercises=[], author='Greg Priday (Everkinetic)',
                authorUrl='https://github.com/everkinetic/data', license='CC BY-SA 4.0',
                licenseUrl='https://creativecommons.org/licenses/by-sa/4.0/', provider='Everkinetic (github.com/everkinetic/data)',
                source=BLOB % (ek, ph), originalUrl=RAW % (ek, ph), modified=True, changes=CHANGES)
            credits['files'].append(entry)
        if names[const] not in entry['exercises']:
            entry['exercises'].append(names[const])
    kt.append('    SeedExerciseNames.%s to listOf(%s),' % (const, ', '.join('R.drawable.' + f for f in files)))
# Same text-mode write as gen.py (platform newlines, no trailing newline) so the diff stays minimal.
json.dump(credits, open(CREDITS, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('\n'.join(kt))
print('mapped %d exercises, credits now list %d files' % (len(kt), len(credits['files'])), file=sys.stderr)
