"""Render FitViet launcher-icon concepts to a contact sheet (HTML -> Chrome screenshot)."""
import sys, pathlib
from playwright.sync_api import sync_playwright

OUT = pathlib.Path(sys.argv[1])
OUT.mkdir(parents=True, exist_ok=True)

DEFS = """
<defs>
  <linearGradient id="lime" x1="0" y1="0" x2="0" y2="1" gradientUnits="objectBoundingBox">
    <stop offset="0" stop-color="#CDFF66"/><stop offset="1" stop-color="#A4E234"/>
  </linearGradient>
  <linearGradient id="limeDeep" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#8FC52A"/><stop offset="1" stop-color="#6E9E1C"/>
  </linearGradient>
  <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
    <stop offset="0" stop-color="#1C2213"/><stop offset="1" stop-color="#080A05"/>
  </linearGradient>
  <radialGradient id="glow" cx="54" cy="46" r="48" gradientUnits="userSpaceOnUse">
    <stop offset="0" stop-color="#B7F542" stop-opacity="0.16"/><stop offset="1" stop-color="#B7F542" stop-opacity="0"/>
  </radialGradient>
</defs>"""

BG = '<rect width="108" height="108" fill="url(#bg)"/><rect width="108" height="108" fill="url(#glow)"/>'

# Each concept: (name, foreground svg using fill placeholders {F} main, {D} deep/second tone)
CONCEPTS = {
    "A_monogram_dot": """
<path fill="{F}" d="M40,29 H70 A3,3 0 0 1 73,32 V37 A3,3 0 0 1 70,40 H49 V50 H63 A3,3 0 0 1 66,53 V57 A3,3 0 0 1 63,60 H49 V76 A3,3 0 0 1 46,79 H40 A3,3 0 0 1 37,76 V32 A3,3 0 0 1 40,29 Z"/>
<circle fill="{F}" cx="66" cy="72.5" r="6.5"/>""",
    "B_plate_knockout": """
<path fill="{F}" fill-rule="evenodd" d="M54,24 A30,30 0 1 1 53.99,24 Z M54,27 A27,27 0 1 0 54.01,27 Z M54,28.5 A25.5,25.5 0 1 1 53.99,28.5 Z
 M45,40 H64.5 A1.5,1.5 0 0 1 66,41.5 V45 A1.5,1.5 0 0 1 64.5,46.5 H51.5 V51 H61 A1.5,1.5 0 0 1 62.5,52.5 V56 A1.5,1.5 0 0 1 61,57.5 H51.5 V66.5 A1.5,1.5 0 0 1 50,68 H45 A1.5,1.5 0 0 1 43.5,66.5 V41.5 A1.5,1.5 0 0 1 45,40 Z"/>""",
    "C_lotus_barbell": """
<path fill="{F}" d="M54,28 C62.5,38 64,55 54,67 C44,55 45.5,38 54,28 Z"/>
<path fill="{F}" d="M50.5,67.5 C40,66.5 32.5,57 32,45.5 C41.5,47.5 48.5,55 50.5,67.5 Z"/>
<path fill="{F}" d="M57.5,67.5 C68,66.5 75.5,57 76,45.5 C66.5,47.5 59.5,55 57.5,67.5 Z"/>
<rect fill="{F}" x="28" y="70.5" width="52" height="4" rx="2"/>
<rect fill="{F}" x="31" y="64" width="5" height="17" rx="2"/>
<rect fill="{F}" x="72" y="64" width="5" height="17" rx="2"/>""",
    "D_folded_ribbon": """
<path fill="{D}" d="M37,31 L49,31 L49,77 A3,3 0 0 1 46,80 L40,80 A3,3 0 0 1 37,77 Z"/>
<path fill="{F}" d="M37,31 A3,3 0 0 1 40,28 L72,28 A3,3 0 0 1 75,31 L75,37 A3,3 0 0 1 72,40 L49,40 Z"/>
<path fill="{F}" d="M49,49 L64,49 A3,3 0 0 1 67,52 L67,56 A3,3 0 0 1 64,59 L49,59 Z"/>""",
    "E_FV_check": """
<path fill="{F}" d="M34,31 H58 A3,3 0 0 1 61,34 V36 A3,3 0 0 1 58,39 H42 V74 A3,3 0 0 1 39,77 H34 A3,3 0 0 1 31,74 V34 A3,3 0 0 1 34,31 Z"/>
<path fill="none" stroke="{F}" stroke-width="8.5" stroke-linecap="round" stroke-linejoin="round" d="M48,52 L59,70 L77,36"/>""",
    "F_modular": """
<rect fill="{F}" x="35" y="29" width="12.5" height="50" rx="6.25"/>
<rect fill="{F}" x="51.5" y="29" width="23" height="12" rx="6"/>
<rect fill="{F}" x="51.5" y="48" width="16" height="12" rx="6"/>""",
}

def fg(c, F, D):
    return CONCEPTS[c].replace("{F}", F).replace("{D}", D)

SQUIRCLE = "M54,18 C81,18 90,27 90,54 C90,81 81,90 54,90 C27,90 18,81 18,54 C18,27 27,18 54,18 Z"
MASKS = {
    "circle": '<circle cx="54" cy="54" r="36"/>',
    "squircle": f'<path d="{SQUIRCLE}"/>',
    "rounded": '<rect x="18" y="18" width="72" height="72" rx="16"/>',
}

def icon_svg(c, mask, size, mono=None, full=False):
    """mono = (bg, fg) for themed preview."""
    clip = f'<clipPath id="m-{mask}">{MASKS[mask]}</clipPath>'
    if mono:
        bg = f'<rect width="108" height="108" fill="{mono[0]}"/>'
        body = fg(c, mono[1], mono[1])
    else:
        bg = BG
        body = fg(c, "url(#lime)", "url(#limeDeep)")
    vb = "0 0 108 108" if full else "18 18 72 72"
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="{vb}">{DEFS}{clip}'
            f'<g clip-path="url(#m-{mask})">{bg}{body}</g></svg>')

def safe_zone_svg(c, size):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108">{DEFS}{BG}'
            f'{fg(c, "url(#lime)", "url(#limeDeep)")}'
            '<circle cx="54" cy="54" r="33" fill="none" stroke="#ff3b6b" stroke-width="0.4" stroke-dasharray="1.5 1"/>'
            '<rect x="18" y="18" width="72" height="72" fill="none" stroke="#ffffff55" stroke-width="0.3"/></svg>')

rows = []
for c in CONCEPTS:
    cells = [safe_zone_svg(c, 220), icon_svg(c, "squircle", 220)]
    small = "".join(icon_svg(c, m, 48) for m in MASKS)
    mono = icon_svg(c, "circle", 48, ("#DCE6C4", "#36461A")) + icon_svg(c, "circle", 48, ("#2A3120", "#CDE79B"))
    tiny = icon_svg(c, "circle", 24) + icon_svg(c, "squircle", 32)
    rows.append(f'<div class="row"><div class="lbl">{c}</div>{"".join(cells)}'
                f'<div class="col"><div class="small">{small}</div><div class="small">{mono}</div><div class="small">{tiny}</div></div></div>')

html = f"""<html><body style="margin:0;background:#3a3f36;font-family:Segoe UI;color:#eee">
<style>.row{{display:flex;align-items:center;gap:16px;padding:10px 16px;border-bottom:1px solid #555}}
.lbl{{width:150px;font-size:15px}} .col{{display:flex;flex-direction:column;gap:8px}} .small{{display:flex;gap:10px;align-items:center}}</style>
{''.join(rows)}</body></html>"""
(OUT / "concepts.html").write_text(html, encoding="utf-8")

with sync_playwright() as p:
    b = p.chromium.launch(channel="chrome")
    pg = b.new_page(viewport={"width": 860, "height": 400})
    pg.set_content(html)
    pg.screenshot(path=str(OUT / "concept-contact-sheet.png"), full_page=True)
    for c in CONCEPTS:
        pg.set_content(f'<html><body style="margin:0">{icon_svg(c, "squircle", 512)}</body></html>')
        pg.set_viewport_size({"width": 512, "height": 512})
        pg.screenshot(path=str(OUT / f"concept-{c}-512.png"), omit_background=True)
        pg.set_viewport_size({"width": 860, "height": 400})
    b.close()
print("ok")
