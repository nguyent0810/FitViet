import json, sys, io, re
sys.path.insert(0, sys.argv[3])
from mapping import M, E
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')
d = sys.argv[1]
imgs = json.load(open(d + '/exerciseimage.json', encoding='utf-8'))['results']
vids = json.load(open(d + '/video.json', encoding='utf-8'))['results']
lic = {l['id']: l for l in json.load(open(d + '/license.json', encoding='utf-8'))['results']}
app = json.load(open(sys.argv[2] + '/app_exercises.json', encoding='utf-8'))
ACCEPT = {1, 2, 3, 4}
UUID = re.compile(r'^[0-9a-f]{8}-')
def ok(i):
    a = (i['license_author'] + i['license_author_url'] + i['license_derivative_source_url']).lower()
    return (i['license'] in ACCEPT and not i['is_ai_generated'] and 'free-exercise' not in a and 'yuhonas' not in a
            and not i['license_derivative_source_url'] and not i['image'].lower().endswith('.gif')
            and trusted(i))
TRUSTED_AUTHORS = {'Everkinetic', 'wger.de'}
def trusted(i):
    # Provenance policy: only the Everkinetic illustration set (released by its creator under CC BY-SA 3.0)
    # and wger's own drawings. Other user uploads carry a CC licence on wger but many are visibly copied
    # from commercial sites (watermarks, (c) notices), so their licence claim can't be relied on.
    fn = i['image'].rsplit('/', 1)[-1]
    return i['license_author'] in TRUSTED_AUTHORS or (i['license'] == 1 and not i['license_author'] and not UUID.match(fn))
rejected = []
def pick(exids):
    for ex in exids:
        c = [i for i in imgs if i['exercise'] == ex]
        good = [i for i in c if ok(i)]
        rejected.extend((ex, i['id'], 'ai' if i['is_ai_generated'] else 'policy') for i in c if not ok(i))
        if not good: continue
        def key(i):
            fn = i['image'].rsplit('/', 1)[-1]
            return i['license_author'] or ('Everkinetic-series' if i['license'] == 1 and not UUID.match(fn) else 'anon-%d' % i['id'])
        groups = {}
        for i in good: groups.setdefault(key(i), []).append(i)
        g = groups.get('Everkinetic') or groups.get('Everkinetic-series')
        if groups.get('Everkinetic') and groups.get('Everkinetic-series'):
            g = groups['Everkinetic'] + groups['Everkinetic-series']
        if g:
            g = sorted(g, key=lambda i: i['image'].rsplit('/', 1)[-1])
        else:
            g = max(groups.values(), key=len)
            g = sorted(g, key=lambda i: (not i['is_main'], i['id']))
        return ex, g[:2]
    return None, []
out = []
for e in app:
    ims, match, vex = M.get(e['const'], ([], None, []))
    ex, chosen = pick(ims)
    vlist = [v for v in vids if v['exercise'] in vex]
    source = 'wger'
    if e['const'] in E and (E[e['const']][2] or not chosen):
        ek, ematch, _ = E[e['const']]
        ex, match, source = None, ematch, 'everkinetic'
        chosen = [dict(ek=ek, phase=ph) for ph in ('relaxation', 'tension')]
    out.append(dict(e, wger_id=ex, match=((match if source == 'everkinetic' or ex == ims[0] else 'variant') if chosen else None),
        source=source if chosen else None, everkinetic_id=(chosen[0]['ek'] if source == 'everkinetic' else None),
        images=[dict(id='ek-%s-%s' % (i['ek'], i['phase']), url='https://raw.githubusercontent.com/everkinetic/data/main/dist/png/%s-%s.png' % (i['ek'], i['phase']),
                     license=None, license_name='CC BY-SA 4.0', license_url='https://creativecommons.org/licenses/by-sa/4.0/',
                     author='Greg Priday (Everkinetic)', author_url='https://github.com/everkinetic/data',
                     source='https://github.com/everkinetic/data/blob/main/dist/png/%s-%s.png' % (i['ek'], i['phase']),
                     file='ek_%s_%s' % (i['ek'], i['phase'])) for i in chosen] if source == 'everkinetic' else [dict(id=i['id'], url=i['image'], license=i['license'], license_name=lic[i['license']]['short_name'].strip(),
                     license_url=lic[i['license']]['url'], author=i['license_author'], author_url=i['license_author_url'],
                     source='https://wger.de/en/exercise/%d/view/' % i['exercise'], file='wger_%d' % i['id']) for i in chosen],
        videos=[dict(id=v['id'], exercise=v['exercise'], url=v['video'], license=lic[v['license']]['short_name'].strip(),
                     author=v['license_author'], duration=v['duration'], size=v['size']) for v in vlist]))
json.dump(out, open(sys.argv[2] + '/selected.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
json.dump(rejected, open(sys.argv[2] + '/rejected.json', 'w'), indent=0)
n = sum(1 for o in out if o['images']); print('mapped', n, 'unmapped', len(out) - n,
  'unique images', len({i['id'] for o in out for i in o['images']}), 'with videos', sum(1 for o in out if o['videos']))
for o in out:
    if [x for x in M.get(o['const'], ([],))[0]] and not o['images']: print('mapped but no image ok:', o['const'])
