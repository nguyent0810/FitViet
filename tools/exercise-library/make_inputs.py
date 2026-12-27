import json,re,sys,os,collections
SP=sys.argv[1]
fedb=json.load(open(os.path.join(SP,'fedb-data','exercises.json'),encoding='utf-8'))
ex=json.load(open(os.path.join(SP,'lib','existing.json'),encoding='utf-8'))
def slug(s): return re.sub(r'[^a-z0-9]+','-',s.lower().replace("'","")).strip('-')
for x in ex: x['key']=slug(x['nameEn'])
keys=collections.Counter(x['key'] for x in ex); assert all(v==1 for v in keys.values()), [k for k,v in keys.items() if v>1]
byidx={x['idx']:x for x in ex}
# family registry: base idx -> member idxs (existing only)
FAM={1:[81,117,118,119,120,121,124,156,157,158,165,89],122:[123,3,129,160,161,125,164],14:[127,128,162,163,198,280],
186:[284],126:[85,91,282,283],2:[92,93,94,95,101,180],4:[103,181,189],96:[102],97:[98,182,185],100:[183,184],
5:[143,144,207,208,210,215,225],12:[145,212,213,214],223:[23],6:[150,171,140],149:[216,233],15:[226,227],
19:[16,18,20,232],17:[21,24],11:[219],147:[148,218],152:[153,220,221,222],154:[228,236],139:[174,235],
130:[131,175,274,275,276,277],7:[135,136,167],8:[170,142,134],132:[169],133:[179,168,177],137:[138,176],
9:[68,73,75,76,78,79,190,196],69:[74,191,77],72:[193,195],10:[80,201,202,204,200],86:[83,199],82:[88],
13:[107,114,115,239,241],112:[237,249],26:[27,28,29,25],35:[37],44:[45,254],46:[51,257],50:[54],290:[288,289],57:[67]}
seen=set()
for b,ms in FAM.items():
    for i in [b]+ms:
        assert i not in seen,i; seen.add(i)
        byidx[i]['family']=byidx[b]['key']
out=[{k:x.get(k) for k in ['idx','key','nameVi','nameEn','group','mech','level','equipment','primary','secondary','inv','family','sets','reps','rest','instructions']} for x in ex]
os.makedirs(os.path.join(SP,'lib','in'),exist_ok=True)
json.dump(out,open(os.path.join(SP,'lib','in','existing_full.json'),'w',encoding='utf-8'),ensure_ascii=False,indent=1)
# compact list for new-chunk agents
with open(os.path.join(SP,'lib','in','existing_index.txt'),'w',encoding='utf-8') as f:
    f.write('# key | nameVi | nameEn | group | equipment | family(base key or -)\n')
    for x in ex: f.write(f"{x['key']} | {x['nameVi']} | {x['nameEn']} | {x['group']} | {x['equipment']} | {x.get('family') or '-'}\n")
# chunks
def chunk(x):
    c=x['category']
    if c=='stretching': return 'stretching'
    if c in('cardio','plyometrics'): return 'plyo_cardio'
    if c in('olympic weightlifting','strongman'): return 'oly_strongman'
    m=x['primaryMuscles'][0]
    return {'chest':'chest','neck':'chest','shoulders':'shoulders','triceps':'triceps','biceps':'biceps_forearms','forearms':'biceps_forearms',
     'lats':'back','middle back':'back','lower back':'back','traps':'back','quadriceps':'quads_calves','calves':'quads_calves',
     'hamstrings':'posterior','glutes':'posterior','adductors':'posterior','abductors':'posterior','abdominals':'abs'}[m]
ch=collections.defaultdict(list)
enmap={x['nameEn'].lower():x['key'] for x in ex}
for i,x in enumerate(fedb):
    y={k:x[k] for k in ['name','force','level','mechanic','equipment','primaryMuscles','secondaryMuscles','instructions','category']}
    y['fedbIndex']=i
    if x['name'].lower() in enmap: y['exactExistingKey']=enmap[x['name'].lower()]
    ch[chunk(x)].append(y)
for k,v in ch.items():
    json.dump(v,open(os.path.join(SP,'lib','in',f'chunk_{k}.json'),'w',encoding='utf-8'),ensure_ascii=False,indent=1)
    print(k,len(v),sum(1 for y in v if 'exactExistingKey' in y))
