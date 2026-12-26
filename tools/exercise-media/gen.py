# usage: gen.py <scratch_dir>  -> writes gen_media_map.kt, exercise_media.json, report.md into scratch dir
import json, sys, io, collections
S = sys.argv[1]
sel = json.load(open(S + '/selected.json', encoding='utf-8'))
idx = json.load(open(S + '/wger_index.json', encoding='utf-8'))
LIC = {
 'CC-BY-SA 3': ('CC BY-SA 3.0', 'Creative Commons Attribution-ShareAlike 3.0 Unported', 'https://creativecommons.org/licenses/by-sa/3.0/'),
 'CC-BY-SA 4': ('CC BY-SA 4.0', 'Creative Commons Attribution-ShareAlike 4.0 International', 'https://creativecommons.org/licenses/by-sa/4.0/'),
 'CC BY-SA 4.0': ('CC BY-SA 4.0', 'Creative Commons Attribution-ShareAlike 4.0 International', 'https://creativecommons.org/licenses/by-sa/4.0/'),
 'CC-BY 4': ('CC BY 4.0', 'Creative Commons Attribution 4.0 International', 'https://creativecommons.org/licenses/by/4.0/'),
 'CC0': ('CC0 1.0', 'Creative Commons Zero 1.0 Universal (public domain dedication)', 'https://creativecommons.org/publicdomain/zero/1.0/'),
}
CHANGES = 'Cropped to the figure, scaled, placed on a white 800x533 canvas and converted to lossy WebP.'
files = collections.OrderedDict()
kt = []
for o in sel:
    if not o['images']: continue
    ids = ', '.join('R.drawable.' + i['file'] for i in o['images'])
    kt.append('    SeedExerciseNames.%s to listOf(%s),' % (o['const'], ids))
    for i in o['images']:
        f = files.get(i['file'])
        if f is None:
            short, name, url = LIC[i['license_name']]
            author = i['author'] or 'Everkinetic'
            note = '' if i['author'] else 'Author field is empty on wger.de; the drawing belongs to the Everkinetic series uploaded alongside it.'
            f = files[i['file']] = dict(file=i['file'] + '.webp', exercises=[], author=author, authorUrl=i['author_url'] or None,
                license=short, licenseUrl=url, provider='wger.de' if o['source'] == 'wger' else 'Everkinetic (github.com/everkinetic/data)',
                source=i['source'], originalUrl=i['url'], modified=True, changes=CHANGES)
            if note: f['note'] = note
        f['exercises'].append(o['nameEn'])
lics = {}
for f in files.values():
    for k, v in LIC.items():
        if v[0] == f['license']: lics[v[0]] = dict(name=v[1], url=v[2])
doc = dict(version=1, generated='2026-12-26', licenses=lics, files=list(files.values()))
json.dump(doc, open(S + '/exercise_media.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
open(S + '/gen_media_map.kt', 'w', encoding='utf-8').write('\n'.join(kt) + '\n')

# ---- report
mapped = [o for o in sel if o['images']]; unmapped = [o for o in sel if not o['images']]
r = io.StringIO()
w = lambda s='': r.write(s + '\n')
w('# Exercise media: licensed sources mapping (2026-12-26)')
w()
w('Replaces the 310 free-exercise-db photos (images not public domain, see `2026-12-26-free-sources.md`).')
w()
w('## Policy')
w()
w('- Sources: wger.de public API (`/api/v2/exerciseinfo/`, `/exerciseimage/`, `/video/`, `/license/`, fetched 2026-12-26) and, where wger has no usable image, the same Everkinetic artwork from github.com/everkinetic/data (repo LICENSE.md: CC BY-SA 4.0; artwork by Greg Priday, everkinetic.com).')
w('- Accepted licences: CC0, CC BY, CC BY-SA (any version). wger reported only CC BY-SA 3.0/4.0 and CC0 for images.')
w('- **Provenance filter (stricter than the licence field):** only images credited to Everkinetic (or the Everkinetic series uploaded without an author name) and wger.de\'s own drawings are used. Rejected, although wger lists them with a CC licence:')
w('  - all AI-generated images (`is_ai_generated`),')
w('  - 6 images credited "yuhonas/free-exercise-db" and marked CC0 on wger: they are the same non-public-domain photos being removed,')
w('  - images whose `license_derivative_source_url` points at commercial sites (workoutguru.fit, fitnessvolt.com, simplyfitness.com, docteur-fitness.com),')
w('  - all other user uploads. A visual check found many of them copied from commercial or stock sources (HOIST © notice, Healthwise ©, Physiotools ©, weighttraining.guide watermark, stock vector art, a brand logo), so the CC licence claimed for user uploads cannot be relied on without per-file verification.')
w('- Exercises without an accepted image show the app\'s existing no-photo placeholder (the media box placeholder and the initial-letter thumbnail).')
w('- Every shipped file is modified (crop, scale, canvas, WebP), recorded as `modified: true` with the change description in `app/src/main/assets/credits/exercise_media.json`.')
w()
w('## Counts')
w()
src = collections.Counter(o['source'] for o in mapped)
w('- App exercises: %d' % len(sel))
w('- With licensed images: **%d** (%d from wger.de, %d from everkinetic/data); exact movement match %d, close variant %d' % (
    len(mapped), src['wger'], src['everkinetic'], sum(o['match'] == 'exact' for o in mapped), sum(o['match'] == 'variant' for o in mapped)))
w('- Without image (placeholder): **%d**' % len(unmapped))
w('- Image files shipped: %d (some files are shared by two or three exercises)' % len(files))
w('- Exercises with a wger video candidate (for a later wave, not shipped): %d' % sum(1 for o in sel if o['videos']))
w()
w('## Mapped exercises')
w()
w('| App exercise (EN / VI) | Source exercise | Match | Images used | Licence | Author |')
w('|---|---|---|---|---|---|')
for o in mapped:
    if o['source'] == 'wger':
        se = '[wger %d](https://wger.de/en/exercise/%d/view/) %s' % (o['wger_id'], o['wger_id'], idx[str(o['wger_id'])]['name'])
    else:
        se = 'Everkinetic %s' % o['everkinetic_id']
    ims = ', '.join('[%s](%s)' % (i['file'], i['url']) for i in o['images'])
    lic = sorted({LIC[i['license_name']][0] for i in o['images']})
    au = sorted({i['author'] or 'Everkinetic (series, author field empty)' for i in o['images']})
    w('| %s / %s | %s | %s | %s | %s | %s |' % (o['nameEn'], o['nameVi'], se, o['match'], ims, ', '.join(lic), ', '.join(au)))
w()
w('## Unmapped exercises (placeholder shown)')
w()
w('| App exercise (EN / VI) | Muscle group | Note |')
w('|---|---|---|')
for o in unmapped:
    w('| %s / %s | %s | %s |' % (o['nameEn'], o['nameVi'], o['group'], 'wger video exists' if o['videos'] else ''))
w()
w('## Video candidates (wger.de, CC BY-SA 4.0) for a later wave')
w()
w('Not shipped. Every wger video is CC BY-SA 4.0. Uploader-provided, so the same provenance check as for images is needed before use.')
w()
w('| App exercise | wger exercise | Video | Author | Duration (s) | Size (MB) |')
w('|---|---|---|---|---|---|')
for o in sel:
    for v in o['videos']:
        w('| %s | %d %s | [%d](%s) | %s | %s | %.1f |' % (o['nameEn'], v['exercise'], idx[str(v['exercise'])]['name'], v['id'], v['url'], v['author'] or '(empty)', v['duration'], v['size'] / 1e6))
open(S + '/report.md', 'w', encoding='utf-8').write(r.getvalue())
print(len(mapped), len(unmapped), len(files))
