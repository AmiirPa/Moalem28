import json,sys
def save(lid,body,codes,mm):
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'
    json.dump({"body":body.strip()+"\n","codes":codes,"mindmap":mm},open(p,'w'),ensure_ascii=False,indent=1)
    for l in body.split('\n'):
        if not l.startswith('|') and len(l)>230: print('LONG',len(l),l[:60])
    print('boxes',sum(1 for i,l in enumerate(body.split('\n')) if l.startswith('>') and (i==0 or not body.split('\n')[i-1].startswith('>'))))
