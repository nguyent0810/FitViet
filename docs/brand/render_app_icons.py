"""Renders a preview sheet of the in-app icon set straight from ui/icons/FitVietIcons.kt.

    python docs/brand/render_app_icons.py [out.png]

Parses the Kotlin file's SVG path strings (stroke/tone/solid layers, shared `const val`s and the
level-bar helper) and draws every icon at 24 and 48 px on the dark and light app surfaces through
headless Chrome (Python `playwright`, channel="chrome").
"""
from __future__ import annotations

import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "app/src/main/java/com/fitviet/app/ui/icons/FitVietIcons.kt"
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "docs/ui/w4-icons/app-icon-set.png"

STROKE = 1.75
TONE = 0.3


def _string_expr(expr: str, consts: dict[str, str]) -> str:
    expr = expr.strip()
    if expr in consts:
        return consts[expr]
    return "".join(re.findall(r'"([^"]*)"', expr))


def parse() -> list[tuple[str, list[tuple[str, str, float]]]]:
    text = SRC.read_text(encoding="utf-8")
    consts = {m.group(1): m.group(2) for m in re.finditer(r'private const val (\w+) = "([^"]*)"', text)}
    bars = re.findall(r'"(M[\d.]+ [\d.]+h1[aA][^"]*)"', text)
    icons = []
    for m in re.finditer(r"val (\w+): ImageVector by lazy \{", text):
        name = m.group(1)
        depth, i = 1, m.end()
        while depth:
            depth += {"{": 1, "}": -1}.get(text[i], 0)
            i += 1
        body = text[m.end():i - 1]
        layers: list[tuple[str, str, float]] = []
        lv = re.search(r'levelBars\("\w+", (\d)\)', body)
        if lv:
            active = int(lv.group(1))
            layers = [("solid", d, 1.0 if k < active else 0.25) for k, d in enumerate(bars)]
        for call in re.finditer(r"\b(stroke|tone|solid)\(", body):
            depth, j = 1, call.end()
            while depth:
                depth += {"(": 1, ")": -1}.get(body[j], 0)
                j += 1
            arg = body[call.end():j - 1]
            kind = call.group(1)
            layers.append((kind, _string_expr(arg, consts), TONE if kind == "tone" else 1.0))
        if layers:
            icons.append((name, layers))
    return icons


def svg(layers, size: int, color: str) -> str:
    parts = []
    for kind, d, alpha in layers:
        if kind == "stroke":
            parts.append(f'<path d="{d}" fill="none" stroke="{color}" stroke-width="{STROKE}" stroke-linecap="round" stroke-linejoin="round"/>')
        else:
            parts.append(f'<path d="{d}" fill="{color}" fill-opacity="{alpha}"/>')
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 24 24">{"".join(parts)}</svg>'


def main() -> None:
    from playwright.sync_api import sync_playwright

    icons = parse()
    cells = []
    for name, layers in icons:
        cells.append(
            f'<div class="c"><div class="d">{svg(layers, 48, "#B7F542")}{svg(layers, 24, "#E8EDE0")}</div>'
            f'<div class="l">{svg(layers, 48, "#4A6A00")}{svg(layers, 24, "#2A2F22")}</div><div class="n">{name}</div></div>'
        )
    html = f"""<html><body style="margin:0;background:#20241B;font-family:Segoe UI">
    <style>.g{{display:grid;grid-template-columns:repeat(8,1fr);gap:8px;padding:14px}} .c{{display:flex;flex-direction:column;align-items:center}}
    .d,.l{{display:flex;gap:10px;align-items:center;justify-content:center;width:100%;padding:8px 0}} .d{{background:#0C0E08;border-radius:10px 10px 0 0}}
    .l{{background:#F4F6EF;border-radius:0 0 10px 10px}} .n{{color:#C9D1BC;font-size:11px;margin-top:4px}}
    h3{{color:#E8EDE0;margin:14px 14px 0;font-weight:600}}</style>
    <h3>FitVietIcons — {len(icons)} icons · 24dp grid · {STROKE}dp stroke · duotone selected states</h3>
    <div class="g">{''.join(cells)}</div></body></html>"""
    with sync_playwright() as p:
        browser = p.chromium.launch(channel="chrome")
        page = browser.new_page(viewport={"width": 1000, "height": 600})
        page.set_content(html)
        page.screenshot(path=str(OUT), full_page=True)
        browser.close()
    print(f"rendered {len(icons)} icons to {OUT}")


if __name__ == "__main__":
    main()
