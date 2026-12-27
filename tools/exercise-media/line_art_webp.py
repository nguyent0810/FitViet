# Shared WebP encoder for every exercise drawing in app/src/main/res/drawable-nodpi (used by convert.py,
# add_everkinetic.py and generated/to_webp.py; reencode.py applies it to the files already shipped).
#
# The drawings are black line art on white paper, re-inked per theme in the app (IllustrationTint), so only
# the grey level matters. They are stored as LOSSLESS WebP of a grey image snapped to 8 evenly spaced levels
# (near-white -> white, near-black -> black). With <= 256 colours libwebp uses its palette transform, so this
# is ~1/3 smaller than lossy q70-72 and has no ringing or blotches around the strokes; 8 levels are enough for
# the 1-2 px anti-aliased edges (see docs/perf/webp-compare/). Lossless WebP decodes on every supported API
# (minSdk 26); the files have no alpha. The mapping is idempotent: re-encoding a shipped file changes nothing.
from PIL import Image

LEVELS, WHITE, BLACK = 8, 236, 16

def _level(v):
    if v >= WHITE: return 255
    if v <= BLACK: return 0
    return round(round(v * (LEVELS - 1) / 255) * 255 / (LEVELS - 1))

LUT = [_level(v) for v in range(256)]

def snap(im):
    """The grey image the WebP will hold: luminance snapped to LEVELS levels."""
    return im.convert('L').point(LUT)

def save_line_art(im, path):
    snap(im).convert('RGB').save(path, 'WEBP', lossless=True, quality=100, method=6)
