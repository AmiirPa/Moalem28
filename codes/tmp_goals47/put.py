import json,sys
lid=sys.argv[1]; p=f'/workspace/work/moalem2/codes/L/{lid}.json'
d=json.load(open(p)); d['body']=open(f'{lid}.md').read().strip()+'\n'
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
