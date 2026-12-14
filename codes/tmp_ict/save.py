import json,sys
lid=sys.argv[1]
p=f'/workspace/work/moalem2/codes/L/{lid}.json'
d=json.load(open(p))
d['body']=open(f'{lid}.md').read().strip()+'\n'
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
b=d['body']
print(lid,'len',len(b),'boxes',sum(1 for i,l in enumerate(b.split('\n')) if l.startswith('>') and (i==0 or not b.split('\n')[i-1].startswith('>'))))
for l in b.split('\n'):
  if not l.startswith('|') and len(l)>230: print('LONG',len(l),l[:60])
  if l.startswith('|') and l.count('|')<3: print('BADTAB',l)
