import json,sys
lid=sys.argv[1]
p=f'/workspace/work/moalem2/codes/L/{lid}.json'
d=json.load(open(p))
b=open(f'/workspace/work/moalem2/codes/tmp_goals811/{lid}.md').read().strip()+'\n'
# check consecutive tables separated
lines=b.split('\n')
for i in range(1,len(lines)):
    pass
d={'body':b,'codes':d['codes'],'mindmap':d['mindmap']}
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
long=[l for l in lines if not l.startswith('|') and len(l)>220]
print('long',[l[:50] for l in long])
