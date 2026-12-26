import re, json, sys
root = sys.argv[1]
seed = open(root + '/app/src/main/java/com/fitviet/app/data/local/seed/SeedData.kt', encoding='utf-8').read()
media = open(root + '/app/src/main/java/com/fitviet/app/ui/exercise/ExerciseMedia.kt', encoding='utf-8').read()
consts = dict(re.findall(r'const val (\w+) = "([^"]+)"', seed))
ents = re.findall(r'nameVi = SeedExerciseNames\.(\w+),\s*nameEn = "([^"]+)",.*?muscleGroupCode = MuscleGroup\.(\w+)', seed, re.S)
photos = dict(re.findall(r'SeedExerciseNames\.(\w+) to listOf\(R\.drawable\.(\w+)_0', media))
out = []
for c, en, mg in ents:
    out.append(dict(const=c, nameVi=consts[c], nameEn=en, group=mg, fedb=photos.get(c)))
print(len(ents), len(photos), file=sys.stderr)
json.dump(out, open(sys.argv[2], 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
