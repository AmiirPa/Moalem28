import json,sys
lid=sys.argv[1]; body=open(f'{lid}.md').read().strip()+'\n'
p=f'/workspace/work/moalem2/codes/L/{lid}.json'
d=json.load(open(p)); d['body']=body
# check tables separation
lines=body.split('\n')
for i in range(1,len(lines)):
    pass
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
