# usage: python -I reencode.py <repo root> [--check]
# Re-encodes every app/src/main/res/drawable-nodpi/*.webp with line_art_webp.save_line_art (the format all
# generators now write). Dimensions stay 800x533; grey levels are snapped to 8. --check only reports files
# that are not in that format yet (non-zero exit if any).
import sys as _sys
_sys.exit('RETIRED (r2-motion-wire): the app no longer ships exercise drawings; every exercise visual is drawn by '
          'the motion engine (app/src/main/java/com/fitviet/app/ui/exercise/motion). This tool is kept for reference '
          'only and must not write into app/ again.')

import glob, os, sys
from multiprocessing import Pool
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from line_art_webp import save_line_art, snap

def one(path):
    lossless = b'VP8L' in open(path, 'rb').read(64)
    g = Image.open(path).convert('L')
    if lossless and list(g.getdata()) == list(snap(g).getdata()):
        return path, os.path.getsize(path), os.path.getsize(path), False
    before = os.path.getsize(path)
    if '--check' in sys.argv:
        return path, before, before, True
    tmp = path + '.tmp.webp'
    save_line_art(g, tmp)
    os.replace(tmp, path)
    return path, before, os.path.getsize(path), True

if __name__ == '__main__':
    files = sorted(glob.glob(os.path.join(sys.argv[1], 'app/src/main/res/drawable-nodpi/*.webp')))
    with Pool() as p: rs = p.map(one, files)
    changed = [r for r in rs if r[3]]
    b, a = sum(r[1] for r in rs), sum(r[2] for r in rs)
    print(f'{len(files)} files, {len(changed)} {"to re-encode" if "--check" in sys.argv else "re-encoded"}, {b/1e6:.2f} MB -> {a/1e6:.2f} MB')
    if '--check' in sys.argv and changed: sys.exit(1)
