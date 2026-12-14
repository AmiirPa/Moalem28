import json,sys
for lid in sys.argv[1:]:
    p=f'L/{lid}.json'; d=json.load(open(p))
    d['body']=open(f'tmp_psy58/{lid}.md').read().strip()+'\n'
    json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
