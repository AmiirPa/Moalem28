import json,sys,re
lid=sys.argv[1]; pat=sys.argv[2]
d=json.load(open(f'/workspace/work/moalem2/codes/L/{lid}.json'))
for i,l in enumerate(d['body'].split('\n')):
    if re.search(pat,l): print(f'{lid} L{i}: {l}')
s=json.dumps(d['codes'],ensure_ascii=False)+json.dumps(d['mindmap'],ensure_ascii=False)
for m in re.finditer(pat,s): print('  [codes/mm]',s[max(0,m.start()-150):m.end()+150])
