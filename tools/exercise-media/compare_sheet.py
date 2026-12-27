# usage: python -I compare_sheet.py <drawable-nodpi dir> <out dir> name...   (3 drawings per sheet, light + dark theme)
# Made docs/perf/webp-compare/ (2026-12-27): each drawing's densest 133x100 crop at x3, as shipped then (lossy
# q70-72) next to 8- and 6-level lossless re-encodes, re-inked with the app's ink/paper colours (IllustrationTint).
# Run on the current files it compares the shipped 8-level files with themselves and 6 levels.
import io, os, sys
from PIL import Image, ImageDraw, ImageFilter
res, out, names = sys.argv[1], sys.argv[2], sys.argv[3:]
os.makedirs(out, exist_ok=True)
def quant(g, levels, white, black):
    lut = [255 if v >= white else 0 if v <= black else round(round(v*(levels-1)/255)*255/(levels-1)) for v in range(256)]
    return g.point(lut)
def ll(g, *a):
    b = io.BytesIO(); quant(g, *a).save(b, 'WEBP', lossless=True, quality=100, method=6); return Image.open(io.BytesIO(b.getvalue())).convert('L'), len(b.getvalue())
THEMES = {'light': ((0x1B,0x21,0x10),(255,255,255)), 'dark': ((0xE4,0xEA,0xD6),(0x16,0x1B,0x0E))}
def tint(g, ink, paper):
    return Image.merge('RGB', [g.point([round(i + (p - i) * v / 255) for v in range(256)]) for i, p in zip(ink, paper)])
CW, CH, Z = 133, 100, 3
def densest(g):
    inv = g.point(lambda v: 255 - v).filter(ImageFilter.BoxBlur(50))
    px = inv.load(); best = (0, 0, 0)
    for y in range(CH//2, g.height - CH//2, 10):
        for x in range(CW//2, g.width - CW//2, 10):
            if px[x, y] > best[0]: best = (px[x, y], x, y)
    return (best[1]-CW//2, best[2]-CH//2, best[1]-CW//2+CW, best[2]-CH//2+CH)
for gi in range(0, len(names), 3):
    group = names[gi:gi+3]
    rows = []
    for n in group:
        p = os.path.join(res, n + '.webp'); g = Image.open(p).convert('L')
        v8, s8 = ll(g, 8, 236, 16); v6, s6 = ll(g, 6, 232, 20)
        rows.append((n, g, [('shipped', g, os.path.getsize(p)), ('lossless 8 grey levels', v8, s8), ('lossless 6 grey levels', v6, s6)], densest(g)))
    for th, (ink, paper) in THEMES.items():
        W = 400 + 3 * CW * Z + 40; RH = CH * Z + 30
        sh = Image.new('RGB', (W, RH * len(rows)), (128, 128, 128)); d = ImageDraw.Draw(sh)
        for ri, (n, g, vs, box) in enumerate(rows):
            y = ri * RH
            full = tint(g, ink, paper).resize((400, 267), Image.LANCZOS); sh.paste(full, (0, y + 30))
            d.rectangle([box[0]/2, y+30+box[1]/2, box[2]/2, y+30+box[3]/2], outline=(255, 0, 0))
            d.text((4, y + 4), n, fill=(0, 0, 0))
            for ci, (label, im, size) in enumerate(vs):
                x = 410 + ci * (CW * Z + 10)
                sh.paste(tint(im.crop(box), ink, paper).resize((CW*Z, CH*Z), Image.NEAREST), (x, y + 30))
                d.text((x + 4, y + 4), f'{label}  {size/1024:.1f} KiB  (crop x{Z})', fill=(0, 0, 0))
        sh.save(os.path.join(out, f'sheet{gi//3+1}_{th}.png'))
