import json,sys
lid,f=sys.argv[1],sys.argv[2]
p=f'L/{lid}.json'; d=json.load(open(p))
d['body']=open(f).read().strip()+'\n'
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
