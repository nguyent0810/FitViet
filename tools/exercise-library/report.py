import json,sys,collections,glob
repo,out_dir,fedb_path=sys.argv[1],sys.argv[2],sys.argv[3]
c=json.load(open(f'{repo}/app/src/main/assets/exercises/catalog.json',encoding='utf-8'))
fedb=json.load(open(fedb_path,encoding='utf-8'))
rows=c['overlay']+c['exercises']
base=[r for r in rows if not r.get('family') or r['family']==r['key']]
var=[r for r in rows if r.get('family') and r['family']!=r['key']]
fams=collections.Counter(r['family'] for r in rows if r.get('family'))
P=lambda k: collections.Counter(r[k] for r in rows)
print(f"TOTAL {len(rows)} (existing {len(c['overlay'])}, new {len(c['exercises'])}: fedb {sum(1 for r in c['exercises'] if r['source']=='fedb')}, original {sum(1 for r in c['exercises'] if r['source']=='fitviet')})")
print(f"BASE {len(base)} VARIANTS {len(var)} FAMILIES {len(fams)}")
print("## by pattern"); [print(f"| {k} | {v} |") for k,v in P('pattern').most_common()]
print("## by group"); [print(f"| {k} | {v} |") for k,v in P('group').most_common()]
print("## by primary muscle"); [print(f"| {k} | {v} |") for k,v in collections.Counter(r['muscles'][0][0] for r in rows).most_common()]
print("## by main equipment"); [print(f"| {k} | {v} |") for k,v in collections.Counter(r['equipment'][0] for r in rows).most_common()]
print("## by level"); [print(f"| {k} | {v} |") for k,v in P('level').most_common()]
# decisions
dec=[]
for p in sorted(glob.glob(f'{out_dir}/*.json')):
    if 'overlay_' in p: continue
    d=json.load(open(p,encoding='utf-8'))
    for x in d['decisions']: x['chunk']=d.get('chunk'); dec.append(x)
a=collections.Counter(x['action'] for x in dec)
print("## decisions",dict(a), "fedb total",len(fedb))
print("## drops")
for x in sorted([x for x in dec if x['action']=='drop'],key=lambda x:fedb[x['fedbIndex']]['name']):
    print(f"| {fedb[x['fedbIndex']]['name']} | {fedb[x['fedbIndex']]['category']} | {x['reason']} |")
