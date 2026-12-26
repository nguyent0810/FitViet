import json, sys, collections, io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
d = sys.argv[1]
info = json.load(open(d + '/exerciseinfo.json', encoding='utf-8'))['results']
imgs = json.load(open(d + '/exerciseimage.json', encoding='utf-8'))['results']
vids = json.load(open(d + '/video.json', encoding='utf-8'))['results']
print('image licenses', collections.Counter((i['license'], i['is_ai_generated']) for i in imgs))
print('video licenses', collections.Counter(v['license'] for v in vids))
byex = collections.defaultdict(list)
for i in imgs: byex[i['exercise']].append(i)
vbyex = collections.defaultdict(list)
for v in vids: vbyex[v['exercise']].append(v)
idx = {}
for e in info:
    en = [t for t in e['translations'] if t['language'] == 2]
    name = en[0]['name'] if en else (e['translations'][0]['name'] if e['translations'] else '?')
    aliases = [a['alias'] for t in en for a in t.get('aliases', [])]
    idx[e['id']] = dict(id=e['id'], name=name, aliases=aliases, cat=e['category']['name'],
        equip=[q['name'] for q in e['equipment']], nimg=len(byex[e['id']]), nvid=len(vbyex[e['id']]),
        has_en=bool(en))
json.dump(idx, open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False)
rows = sorted([v for v in idx.values() if v['nimg'] or v['nvid']], key=lambda v: (v['cat'], v['name']))
for v in rows:
    print(f"{v['id']}|{v['cat']}|{v['name']}|{','.join(v['equip'])}|i{v['nimg']}v{v['nvid']}" + (f"|aka {'; '.join(v['aliases'])}" if v['aliases'] else ''))
print(len(rows))
