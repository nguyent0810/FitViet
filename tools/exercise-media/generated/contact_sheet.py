# usage: python -I contact_sheet.py <out.png> <cols> [--w=400] <file-or-id> ...
# Lays rendered frames (out/png/<ID>_1.png, _2.png) and/or reference images (any image path) on a grid at
# 400x267 per cell with a label, for visual review next to the Everkinetic drawings.
import os, sys
from PIL import Image, ImageDraw
here = os.path.dirname(os.path.abspath(__file__))
out, cols, items = sys.argv[1], int(sys.argv[2]), sys.argv[3:]
cw = 400
if items and items[0].startswith('--w='): cw, items = int(items[0][4:]), items[1:]
files = []
for it in items:
    if os.path.exists(it): files.append(it)
    else: files += [os.path.join(here, 'out', 'png', f'{it}_{k}.png') for k in (1, 2)]
w, h, lab = cw, round(cw * 533 / 800), 14
rows = (len(files) + cols - 1) // cols
sheet = Image.new('RGB', (cols * w, rows * (h + lab)), 'white')
d = ImageDraw.Draw(sheet)
for i, f in enumerate(files):
    x, y = (i % cols) * w, (i // cols) * (h + lab)
    if os.path.exists(f):
        im = Image.open(f).convert('RGB').resize((w, h), Image.LANCZOS)
        sheet.paste(im, (x, y + lab))
    d.text((x + 4, y + 1), os.path.basename(f).rsplit('.', 1)[0][:60], fill=(200, 0, 0))
    d.rectangle([x, y + lab, x + w - 1, y + lab + h - 1], outline=(190, 190, 190))
sheet.convert('L').save(out, optimize=True)
print(out, len(files))
