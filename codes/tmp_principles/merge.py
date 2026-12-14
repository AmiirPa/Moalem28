import json,sys
for lid in sys.argv[1:]:
    p=f'L/{lid}.json'; d=json.load(open(p))
    b=open(f'tmp_principles/{lid}.md').read().strip()+'\n'
    # check consecutive tables separated
    lines=b.split('\n')
    d['body']=b
    json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
