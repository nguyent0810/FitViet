# usage: python -I to_webp.py <repo root>
# Converts the rendered frames (out/png/<CONST>_1.png = start, _2.png = end; 1600x1066) to 800x533 WebP
# (8-level lossless, ../line_art_webp.py)
# in app/src/main/res/drawable-nodpi/gen_<const>_<n>.webp, rewrites the own-work entries of
# app/src/main/assets/credits/exercise_media.json and the generated block of EXERCISE_PHOTOS in ExerciseMedia.kt.
import sys as _sys
_sys.exit('RETIRED (r2-motion-wire): the app no longer ships exercise drawings; every exercise visual is drawn by '
          'the motion engine (app/src/main/java/com/fitviet/app/ui/exercise/motion). This tool is kept for reference '
          'only and must not write into app/ again.')

import glob, json, os, re, sys
from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))
from line_art_webp import save_line_art

root = sys.argv[1]
here = os.path.dirname(os.path.abspath(__file__))
res = os.path.join(root, 'app/src/main/res/drawable-nodpi')
credits_path = os.path.join(root, 'app/src/main/assets/credits/exercise_media.json')
media_kt = os.path.join(root, 'app/src/main/java/com/fitviet/app/ui/exercise/ExerciseMedia.kt')
seed_dir = os.path.join(root, 'app/src/main/java/com/fitviet/app/data/local/seed')

OWN = 'Own work (FitViet)'
W, H = 800, 533

# English names per SeedExerciseNames constant (credits list exercises by English name, like the other entries).
src = ''.join(open(os.path.join(seed_dir, f), encoding='utf-8').read() for f in ('SeedData.kt', 'SeedExercisesExpansion.kt', 'SeedExercisesExpansionLower.kt', 'SeedExercisesCalisthenics.kt'))
names = dict(re.findall(r'nameVi = SeedExerciseNames\.(\w+),\s*nameEn = "([^"]+)"', src))
names.update(re.findall(r'ex\(\s*SeedExerciseNames\.(\w+), "([^"]+)"', src))
# W3-F skill-tree exercises live in their own constants object.
calisthenics = dict(re.findall(r'ex\(\s*CalisthenicsExerciseNames\.(\w+), "([^"]+)"', src))
names.update(calisthenics)

consts = sorted({os.path.basename(p).rsplit('_', 1)[0] for p in glob.glob(os.path.join(here, 'out/png/*_1.png'))})
missing = [c for c in consts if c not in names]
if missing: sys.exit(f'unknown constants: {missing}')

# Drop previously generated files so a removed exercise does not leave an orphan behind.
for old in glob.glob(os.path.join(res, 'gen_*.webp')): os.remove(old)
entries, kt, total = [], [], 0
for c in consts:
    files = []
    for n in (1, 2):
        im = Image.open(os.path.join(here, 'out/png', f'{c}_{n}.png')).convert('L').resize((W, H), Image.LANCZOS)
        name = f'gen_{c.lower()}_{n}'
        path = os.path.join(res, name + '.webp')
        save_line_art(im, path)
        total += os.path.getsize(path)
        files.append(name)
        entries.append({
            'file': name + '.webp', 'exercises': [names[c]],
            'author': 'FitViet (generated, own work)', 'authorUrl': None,
            'license': OWN, 'licenseUrl': '', 'provider': 'FitViet',
            'source': 'tools/exercise-media/generated', 'originalUrl': '',
            'modified': False, 'changes': '',
            'note': 'Drawn by FitViet\'s figure generator (parametric figure posed by keyframes, rendered with Canvas in headless Chrome).',
        })
    holder = 'CalisthenicsExerciseNames' if c in calisthenics else 'SeedExerciseNames'
    kt.append(f'    {holder}.{c} to listOf(R.drawable.{files[0]}, R.drawable.{files[1]}),')

credits = json.load(open(credits_path, encoding='utf-8'))
credits['licenses'][OWN] = {'name': 'FitViet (own work)', 'url': ''}
credits['files'] = [f for f in credits['files'] if f.get('license') != OWN] + entries
with open(credits_path, 'w', encoding='utf-8') as fh:
    json.dump(credits, fh, ensure_ascii=False, indent=1)
    fh.write('\n')

BEGIN = '    // BEGIN generated: FitViet\'s own drawings (tools/exercise-media/generated/to_webp.py rewrites this block).'
END = '    // END generated'
kts = open(media_kt, encoding='utf-8').read()
block = BEGIN + '\n' + '\n'.join(kt) + '\n' + END
if BEGIN in kts:
    kts = re.sub(re.escape(BEGIN) + r'.*?' + re.escape(END), lambda m: block, kts, flags=re.S)
else:
    i = kts.index('\n)\n\nfun exercisePhotosFor')
    kts = kts[:i] + '\n' + block + kts[i:]
with open(media_kt, 'w', encoding='utf-8') as fh: fh.write(kts)
print(f'{len(consts)} exercises, {2 * len(consts)} files, {total / 1024 / 1024:.2f} MiB')
