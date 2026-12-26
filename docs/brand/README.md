# FitViet brand assets

Not shipped in the APK.

| File | Use |
| --- | --- |
| `fitviet-play-store-512.png` | Play Store app icon (512×512, full-bleed square; Play applies its own mask) |
| `fitviet-feature-graphic-1024x500.png` | Play Store feature graphic draft (mark + Bricolage Grotesque wordmark) |
| `fitviet-mark.svg`, `fitviet-mark-transparent.png` | The "Folded F" mark alone, transparent, for feature graphics and docs |
| `fitviet-icon-full-bleed.svg`, `fitviet-adaptive-canvas-1024.png` | The whole 108dp adaptive canvas (background + mark) |

## Regenerating

The launcher icon has one source of truth: `generate_launcher_icon.py`. It writes
`app/src/main/res/drawable/ic_launcher_{foreground,background,monochrome}.xml` and re-renders every
PNG here plus `docs/ui/w4-icons/final-icon-sheet.png`. Edit the geometry in the script, never the XML.

```
python docs/brand/generate_launcher_icon.py
python docs/brand/render_app_icons.py      # preview sheet of ui/icons/FitVietIcons.kt
python docs/brand/launcher_concepts.py out # the six launcher concepts that were explored
```

Rendering needs Python `playwright` with a local Chrome (`channel="chrome"`).
