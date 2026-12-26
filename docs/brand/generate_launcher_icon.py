"""Generates the FitViet launcher icon ("Folded F") from one geometry definition.

Writes the adaptive-icon layers into app/src/main/res/drawable and renders brand PNGs into docs/brand
(Play Store 512 icon, transparent mark, feature-graphic lockup) plus a preview sheet into
docs/ui/w4-icons. Rendering goes through headless Chrome (Python `playwright`, channel="chrome"),
which draws the exact same path data as the VectorDrawables.

    python docs/brand/generate_launcher_icon.py

Canvas: the 108x108 adaptive-icon viewport. Everything in the foreground stays inside the 66dp
safe-zone circle (radius 33 around 54,54) that no launcher mask ever cuts.
"""
from __future__ import annotations

import pathlib
from dataclasses import dataclass, field

ROOT = pathlib.Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res/drawable"
BRAND = ROOT / "docs/brand"
SHEET_DIR = ROOT / "docs/ui/w4-icons"
FONT = ROOT / "app/src/main/res/font/bricolage_grotesque_variable.ttf"

# ---------------------------------------------------------------------------------------------
# Geometry. The mark is an upright "F" folded out of one lime ribbon: the top arm folds over the
# stem along a 45-degree crease (the stem sits in the arm's shadow, a deeper lime), and the middle
# arm slides out from behind the stem. Mark box: x 37..76, y 28..80, then shifted/scaled in a group.
# ---------------------------------------------------------------------------------------------
STEM = "M37,28 L50,28 L50,77 A3,3 0 0 1 47,80 L40,80 A3,3 0 0 1 37,77 Z"
TOP_ARM = "M37,28 L73,28 A3,3 0 0 1 76,31 L76,37.5 A3,3 0 0 1 73,40.5 L49.5,40.5 Z"
MID_ARM = "M50,49.5 L65,49.5 A3,3 0 0 1 68,52.5 L68,56.5 A3,3 0 0 1 65,59.5 L50,59.5 Z"
# Soft shadow the folded arm casts on the stem just below the crease.
CREASE_SHADOW = "M37,28 L50,41 L50,50 L37,50 Z"
# Shadow on the middle arm where it slides out from behind the stem.
MID_SHADOW = "M50,49.5 L54,49.5 L54,59.5 L50,59.5 Z"
# A hairline highlight along the top arm's upper edge (catches light; visible at large sizes).
TOP_HIGHLIGHT = "M38.2,28 L73,28 A3,3 0 0 1 75.6,29.5 L75.6,30 L39.2,30 Z"

# Monochrome (themed icon) layer: one colour, so the crease becomes a 2-unit gap instead of a tone
# change, and the middle arm is detached by the same gap.
MONO_STEM = "M37,30.8 L50,43.8 L50,77 A3,3 0 0 1 47,80 L40,80 A3,3 0 0 1 37,77 Z"
MONO_MID = "M52,49.5 L65,49.5 A3,3 0 0 1 68,52.5 L68,56.5 A3,3 0 0 1 65,59.5 L52,59.5 Z"

# Group transform: centre the mark optically (an F is open on the right, so its box sits a little
# right of centre) and keep it well inside the safe zone.
SCALE = 0.94
TX, TY = -2.0, 0.0
PIVOT = 54.0

LIME_TOP, LIME_BOTTOM = "#D2FF6E", "#A9E536"
STEM_TOP, STEM_BOTTOM = "#6B9C18", "#9AD332"
BG_TL, BG_BR = "#1D2414", "#070904"
GLOW = "#B7F542"


@dataclass
class Linear:
    x1: float
    y1: float
    x2: float
    y2: float
    stops: list[tuple[float, str, float]] = field(default_factory=list)  # offset, #RRGGBB, alpha


@dataclass
class Radial:
    cx: float
    cy: float
    r: float
    stops: list[tuple[float, str, float]] = field(default_factory=list)


@dataclass
class Shape:
    d: str
    fill: str | Linear | Radial
    alpha: float = 1.0


def lime(y1: float, y2: float) -> Linear:
    return Linear(54, y1, 54, y2, [(0, LIME_TOP, 1), (1, LIME_BOTTOM, 1)])


FOREGROUND = [
    Shape(STEM, Linear(54, 34, 54, 80, [(0, STEM_TOP, 1), (1, STEM_BOTTOM, 1)])),
    Shape(CREASE_SHADOW, Linear(54, 36, 54, 50, [(0, "#1E2C06", 0.32), (1, "#1E2C06", 0)])),
    Shape(MID_ARM, lime(28, 80)),
    Shape(MID_SHADOW, Linear(50, 54, 54, 54, [(0, "#3C5A0C", 0.38), (1, "#3C5A0C", 0)])),
    Shape(TOP_ARM, lime(28, 80)),
    Shape(TOP_HIGHLIGHT, "#FFFFFF", 0.28),
]
BACKGROUND = [
    Shape("M0,0h108v108h-108z", Linear(0, 0, 108, 108, [(0, BG_TL, 1), (1, BG_BR, 1)])),
    Shape("M0,0h108v108h-108z", Radial(54, 44, 52, [(0, GLOW, 0.17), (0.55, GLOW, 0.05), (1, GLOW, 0)])),
]
MONOCHROME = [Shape(MONO_STEM, "#FFFFFF"), Shape(TOP_ARM, "#FFFFFF"), Shape(MONO_MID, "#FFFFFF")]


# ---------------------------------------------------------------------------------------------
# VectorDrawable output
# ---------------------------------------------------------------------------------------------
def _argb(color: str, alpha: float) -> str:
    return f"#{round(alpha * 255):02X}{color.lstrip('#').upper()}"


def _vd_shape(s: Shape, indent: str) -> str:
    alpha = f'\n{indent}    android:fillAlpha="{s.alpha}"' if s.alpha != 1.0 else ""
    if isinstance(s.fill, str):
        return f'{indent}<path\n{indent}    android:fillColor="{s.fill}"{alpha}\n{indent}    android:pathData="{s.d}" />\n'
    g = s.fill
    items = "".join(
        f'{indent}            <item android:color="{_argb(c, a)}" android:offset="{o}" />\n' for o, c, a in g.stops
    )
    if isinstance(g, Linear):
        attrs = (f'android:type="linear" android:startX="{g.x1}" android:startY="{g.y1}" '
                 f'android:endX="{g.x2}" android:endY="{g.y2}"')
    else:
        attrs = f'android:type="radial" android:centerX="{g.cx}" android:centerY="{g.cy}" android:gradientRadius="{g.r}"'
    return (f'{indent}<path android:pathData="{s.d}"{alpha}>\n'
            f'{indent}    <aapt:attr name="android:fillColor">\n'
            f'{indent}        <gradient {attrs}>\n{items}{indent}        </gradient>\n'
            f'{indent}    </aapt:attr>\n{indent}</path>\n')


def vector_drawable(shapes: list[Shape], comment: str, grouped: bool, crop: tuple[float, float] | None = None) -> str:
    """[crop] = (origin, size): a square window of the 108 canvas, for the in-app brand mark."""
    needs_aapt = any(not isinstance(s.fill, str) for s in shapes)
    ns = '\n    xmlns:aapt="http://schemas.android.com/aapt"' if needs_aapt else ""
    side = crop[1] if crop else 108
    side_txt = f"{side:g}"
    head = (f'<?xml version="1.0" encoding="utf-8"?>\n<!-- {comment}\n     Generated by docs/brand/generate_launcher_icon.py; edit the script, not this file. -->\n'
            f'<vector xmlns:android="http://schemas.android.com/apk/res/android"{ns}\n'
            f'    android:width="{side_txt}dp"\n    android:height="{side_txt}dp"\n'
            f'    android:viewportWidth="{side_txt}"\n    android:viewportHeight="{side_txt}">\n')
    if grouped:
        body = "".join(_vd_shape(s, "        ") for s in shapes)
        body = (f'    <group\n        android:pivotX="{PIVOT}"\n        android:pivotY="{PIVOT}"\n'
                f'        android:scaleX="{SCALE}"\n        android:scaleY="{SCALE}"\n'
                f'        android:translateX="{TX}"\n        android:translateY="{TY}">\n{body}    </group>\n')
    else:
        body = "".join(_vd_shape(s, "    ") for s in shapes)
    if crop:
        shifted = "".join("    " + line if line.strip() else line for line in body.splitlines(keepends=True))
        body = f'    <group\n        android:translateX="-{crop[0]:g}"\n        android:translateY="-{crop[0]:g}">\n{shifted}    </group>\n'
    return head + body + "</vector>\n"


# ---------------------------------------------------------------------------------------------
# SVG output (for rendering)
# ---------------------------------------------------------------------------------------------
_gid = [0]


def _svg_shapes(shapes: list[Shape], color_override: str | None = None) -> str:
    defs, out = [], []
    for s in shapes:
        op = f' fill-opacity="{s.alpha}"' if s.alpha != 1.0 else ""
        if color_override is not None:
            out.append(f'<path d="{s.d}" fill="{color_override}"/>')
            continue
        if isinstance(s.fill, str):
            out.append(f'<path d="{s.d}" fill="{s.fill}"{op}/>')
            continue
        _gid[0] += 1
        gid = f"g{_gid[0]}"
        stops = "".join(f'<stop offset="{o}" stop-color="{c}" stop-opacity="{a}"/>' for o, c, a in s.fill.stops)
        g = s.fill
        if isinstance(g, Linear):
            defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{g.x1}" y1="{g.y1}" x2="{g.x2}" y2="{g.y2}">{stops}</linearGradient>')
        else:
            defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{g.cx}" cy="{g.cy}" r="{g.r}">{stops}</radialGradient>')
        out.append(f'<path d="{s.d}" fill="url(#{gid})"{op}/>')
    return f'<defs>{"".join(defs)}</defs>{"".join(out)}'


def _group(inner: str) -> str:
    # Same transform as the VectorDrawable group: translate, then scale about the pivot.
    return (f'<g transform="translate({TX},{TY}) translate({PIVOT},{PIVOT}) scale({SCALE}) translate({-PIVOT},{-PIVOT})">'
            f'{inner}</g>')


SQUIRCLE = "M54,18 C81,18 90,27 90,54 C90,81 81,90 54,90 C27,90 18,81 18,54 C18,27 27,18 54,18 Z"
MASKS = {
    "circle": '<circle cx="54" cy="54" r="36"/>',
    "squircle": f'<path d="{SQUIRCLE}"/>',
    "rounded": '<rect x="18" y="18" width="72" height="72" rx="16"/>',
    "teardrop": '<path d="M54,18 H90 V54 A36,36 0 1 1 54,18 Z"/>',
}


def icon_svg(size: int, mask: str | None = "squircle", mono: tuple[str, str] | None = None,
             viewbox: str = "18 18 72 72") -> str:
    if mono:
        layers = f'<rect width="108" height="108" fill="{mono[0]}"/>' + _group(_svg_shapes(MONOCHROME, mono[1]))
    else:
        layers = _svg_shapes(BACKGROUND) + _group(_svg_shapes(FOREGROUND))
    _gid[0] += 1
    cid = f"c{_gid[0]}"
    clip = f'<clipPath id="{cid}">{MASKS[mask]}</clipPath>' if mask else ""
    g_open = f'<g clip-path="url(#{cid})">' if mask else "<g>"
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="{viewbox}">'
            f"{clip}{g_open}{layers}</g></svg>")


def mark_svg(size: int) -> str:
    """Transparent mark only, cropped to the mark's box (feature graphics, docs)."""
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{round(size * 56 / 43)}" viewBox="35 26 43 56">'
            f"{_svg_shapes(FOREGROUND)}</svg>")


def safe_zone_svg(size: int) -> str:
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108">'
            f"{_svg_shapes(BACKGROUND)}{_group(_svg_shapes(FOREGROUND))}"
            '<circle cx="54" cy="54" r="33" fill="none" stroke="#FF3B6B" stroke-width="0.4" stroke-dasharray="1.5 1"/>'
            '<rect x="18" y="18" width="72" height="72" fill="none" stroke="#FFFFFF55" stroke-width="0.3"/></svg>')


# The mark alone, cropped to the 52-unit square around it (the F fills ~94% of its height), for the
# share cards, About, badge/recap images and the widget header. Same geometry as the launcher.
MARK_CROP = (28.0, 52.0)


def write_vectors() -> None:
    RES.mkdir(parents=True, exist_ok=True)
    (RES / "ic_launcher_foreground.xml").write_text(vector_drawable(
        FOREGROUND, 'FitViet launcher mark "Folded F": an upright F folded from one lime ribbon. The top arm\n'
        '     folds over the stem on a 45-degree crease (stem in its shadow), the middle arm slides out from\n'
        '     behind the stem. Kept inside the 66dp safe zone. Also used by the splash screen and About.',
        grouped=True), encoding="utf-8")
    (RES / "ic_launcher_background.xml").write_text(vector_drawable(
        BACKGROUND, "Launcher background: near-black olive diagonal gradient with a soft lime glow behind the mark.",
        grouped=False), encoding="utf-8")
    (RES / "ic_launcher_monochrome.xml").write_text(vector_drawable(
        MONOCHROME, "Themed-icon layer (Android 13+): the Folded F in one colour; the crease is a gap instead of a\n"
        "     tone change. The system tints it, so only the shape matters.",
        grouped=True), encoding="utf-8")
    (RES / "ic_brand_mark.xml").write_text(vector_drawable(
        FOREGROUND, 'The "Folded F" brand mark in its lime colours, cropped tight (no launcher safe zone). For\n'
        '     in-app brand spots: share cards, badge and recap images, About.',
        grouped=True, crop=MARK_CROP), encoding="utf-8")
    (RES / "ic_brand_mark_mono.xml").write_text(vector_drawable(
        MONOCHROME, 'The "Folded F" brand mark in one colour (tint it), cropped tight. For the widget header.',
        grouped=True, crop=MARK_CROP), encoding="utf-8")


def main() -> None:
    from playwright.sync_api import sync_playwright

    write_vectors()

    BRAND.mkdir(parents=True, exist_ok=True)
    SHEET_DIR.mkdir(parents=True, exist_ok=True)
    (BRAND / "fitviet-mark.svg").write_text(mark_svg(430), encoding="utf-8")
    (BRAND / "fitviet-icon-full-bleed.svg").write_text(icon_svg(512, mask=None), encoding="utf-8")

    import base64
    font_url = "data:font/ttf;base64," + base64.b64encode(FONT.read_bytes()).decode()
    feature = f"""<html><head><style>@font-face{{font-family:Bricolage;src:url('{font_url}')}}
      body{{margin:0}} .fg{{width:1024px;height:500px;display:flex;align-items:center;gap:44px;padding-left:120px;box-sizing:border-box;
      background:radial-gradient(circle at 22% 45%, rgba(183,245,66,.16), rgba(183,245,66,0) 45%), linear-gradient(135deg,{BG_TL},{BG_BR});}}
      .wm{{font-family:Bricolage;font-weight:800;font-size:132px;letter-spacing:-5px;color:#F4F7EC;line-height:1}}
      .wm span{{color:#B7F542}} .tag{{font-family:Bricolage;font-weight:500;font-size:30px;color:#A9B39A;margin-top:14px;letter-spacing:-.5px}}</style></head>
      <body><div class="fg">{mark_svg(170)}<div><div class="wm">Fit<span>Viet</span></div>
      <div class="tag">Tập luyện &amp; dinh dưỡng cho người Việt</div></div></div></body></html>"""

    def cell(title: str, svg: str) -> str:
        return f'<div class="cell">{svg}<div class="t">{title}</div></div>'

    masks = "".join(cell(m, icon_svg(96, m)) for m in MASKS)
    small = "".join(cell(f"{m} 48", icon_svg(48, m)) for m in ("circle", "squircle", "rounded")) + cell("24", icon_svg(24, "circle"))
    mono = (cell("themed light", icon_svg(96, "circle", ("#DCE6C4", "#36461A")))
            + cell("themed dark", icon_svg(96, "circle", ("#2A3120", "#CDE79B")))
            + cell("themed 48", icon_svg(48, "circle", ("#E4DCF2", "#4A3B6B"))))
    sheet = f"""<html><body style="margin:0;background:#2E322B;font-family:Segoe UI;color:#DDE3D2">
      <style>.row{{display:flex;gap:22px;align-items:flex-end;padding:16px 22px}} .cell{{display:flex;flex-direction:column;align-items:center;gap:6px}}
      .t{{font-size:12px;opacity:.75}} h3{{margin:14px 22px 0;font-weight:600;font-size:15px}}</style>
      <h3>FitViet launcher icon: Folded F (final)</h3>
      <div class="row">{cell("safe zone (66dp circle)", safe_zone_svg(260))}{cell("512 squircle", icon_svg(260, "squircle"))}
      <div class="cell" style="background:#F2F4EE;padding:24px;border-radius:12px">{mark_svg(110)}<div class="t" style="color:#333">mark on light</div></div></div>
      <h3>Adaptive masks</h3><div class="row">{masks}</div>
      <h3>Small sizes</h3><div class="row">{small}</div>
      <h3>Themed (monochrome) icons</h3><div class="row">{mono}</div></body></html>"""

    with sync_playwright() as p:
        browser = p.chromium.launch(channel="chrome")
        page = browser.new_page(viewport={"width": 512, "height": 512})
        page.set_content(f'<html><body style="margin:0">{icon_svg(512, mask=None)}</body></html>')
        page.screenshot(path=str(BRAND / "fitviet-play-store-512.png"))
        page.set_viewport_size({"width": 1024, "height": 1024})
        page.set_content(f'<html><body style="margin:0;background:transparent">{icon_svg(1024, mask=None, viewbox="0 0 108 108")}</body></html>')
        page.screenshot(path=str(BRAND / "fitviet-adaptive-canvas-1024.png"))
        page.set_viewport_size({"width": 860, "height": 1120})
        page.set_content(f'<html><body style="margin:0;background:transparent">{mark_svg(860)}</body></html>')
        page.screenshot(path=str(BRAND / "fitviet-mark-transparent.png"), omit_background=True)
        page.set_viewport_size({"width": 1024, "height": 500})
        page.set_content(feature)
        page.wait_for_timeout(300)
        page.screenshot(path=str(BRAND / "fitviet-feature-graphic-1024x500.png"))
        page.set_viewport_size({"width": 900, "height": 400})
        page.set_content(sheet)
        page.screenshot(path=str(SHEET_DIR / "final-icon-sheet.png"), full_page=True)
        browser.close()
    print("wrote launcher layers, brand PNGs and the final icon sheet")


if __name__ == "__main__":
    import sys
    # --vectors-only: rewrite the VectorDrawables without the playwright PNG renders.
    write_vectors() if "--vectors-only" in sys.argv else main()
