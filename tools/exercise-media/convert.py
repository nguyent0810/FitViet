# usage: convert.py <selected.json> <src_dir> <out_dir>
# Each exercise's frames are trimmed of white border, scaled by ONE shared factor (so start/end frames
# keep their relative size), bottom-aligned on a white 800x533 (3:2) canvas and saved as 8-level lossless WebP (line_art_webp.py).
import sys, os, json, glob
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from line_art_webp import save_line_art
from PIL import Image, ImageOps
sel, src, out = sys.argv[1], sys.argv[2], sys.argv[3]
os.makedirs(out, exist_ok=True)
W, H, PAD = 800, 533, 16
files = {os.path.basename(f).rsplit('.', 1)[0]: f for f in glob.glob(os.path.join(src, '*'))}
def load(name):
    im = Image.open(files[name]); im.seek(0)
    im = ImageOps.exif_transpose(im).convert('RGBA')
    im = Image.alpha_composite(Image.new('RGBA', im.size, (255, 255, 255, 255)), im).convert('RGB')
    box = ImageOps.invert(im.convert('L')).point(lambda p: 255 if p > 12 else 0).getbbox()
    return im.crop(box) if box else im
done = set()
for o in json.load(open(sel, encoding='utf-8')):
    names = [i['file'] for i in o['images'] if i['file'] not in done]
    if not names: continue
    ims = [load(n) for n in names]
    s = min(min((W - 2 * PAD) / im.width, (H - 2 * PAD) / im.height) for im in ims)
    s = min(s, 2.0)
    for n, im in zip(names, ims):
        im = im.resize((max(1, round(im.width * s)), max(1, round(im.height * s))), Image.LANCZOS)
        canvas = Image.new('RGB', (W, H), (255, 255, 255))
        canvas.paste(im, ((W - im.width) // 2, H - PAD - im.height))
        save_line_art(canvas, os.path.join(out, n + '.webp'))
        done.add(n)
print(len(done))
