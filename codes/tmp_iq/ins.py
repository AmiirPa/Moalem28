import json,sys
lid=sys.argv[1]
p=f'/workspace/work/moalem2/codes/L/{lid}.json'
d=json.load(open(p))
body=open(f'/workspace/work/moalem2/codes/tmp_iq/{lid}.md').read().strip()+'\n'
d={'body':body,'codes':d['codes'],'mindmap':d['mindmap']}
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
