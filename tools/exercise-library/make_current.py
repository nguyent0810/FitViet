import json,glob,os,sys
SP=sys.argv[1]
ex=json.load(open(f'{SP}/lib/in/existing_full.json',encoding='utf-8'))
ov={}
for p in glob.glob(f'{SP}/lib/out/overlay_*.json'):
    for e in json.load(open(p,encoding='utf-8'))['overlay']: ov[e['key']]=e
rows=[]
for x in ex:
    o=ov.get(x['key'],{})
    rows.append({'key':x['key'],'nameVi':x['nameVi'],'nameEn':x['nameEn'],'group':o.get('group',x['group']),'pattern':o.get('pattern'),'equipment':o.get('equipment'),'family':o.get('family',x.get('family')),'variantVi':o.get('variantVi'),'variantEn':o.get('variantEn'),'aliases':o.get('aliases',[])})
fb=set()
for p in glob.glob(f'{SP}/lib/out/*.json'):
    if 'overlay_' in p: continue
    d=json.load(open(p,encoding='utf-8'))
    for b in d.get('familyBases',[]):
        for r in rows:
            if r['key']==b['key'] and not r['family']: r['family']=b['key']; r['variantVi']=b['variantVi']; r['variantEn']=b['variantEn']
    for e in d['exercises']:
        rows.append({k:e.get(k) for k in ['key','nameVi','nameEn','group','pattern','equipment','family','variantVi','variantEn','aliases']})
json.dump(rows,open(f'{SP}/lib/in/current_all.json','w',encoding='utf-8'),ensure_ascii=False,indent=0)
with open(f'{SP}/lib/in/current_index.txt','w',encoding='utf-8') as f:
    f.write('# key | nameVi | nameEn | group | pattern | equipment | family | variantVi/variantEn | aliases\n')
    for r in sorted(rows,key=lambda r:(r['group'] or '',r['pattern'] or '',r['key'])):
        f.write(f"{r['key']} | {r['nameVi']} | {r['nameEn']} | {r['group']} | {r['pattern']} | {','.join(r['equipment'] or [])} | {r['family'] or '-'} | {r['variantVi'] or ''}/{r['variantEn'] or ''} | {'; '.join(r['aliases'] or [])}\n")
print(len(rows))
