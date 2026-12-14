import json,sys,subprocess
lid=sys.argv[1]
p=f'/workspace/work/moalem2/codes/L/{lid}.json'
d=json.load(open(p))
d['body']=open(f'{lid}.md').read().strip()
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
subprocess.run(['python3','/workspace/work/moalem2/codes/val.py',lid])
