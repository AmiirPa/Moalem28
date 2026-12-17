import json,sys,os,shutil
def walk(o,old,new,cnt):
    if isinstance(o,str):
        c=o.count(old); cnt[0]+=c; return o.replace(old,new)
    if isinstance(o,list): return [walk(x,old,new,cnt) for x in o]
    if isinstance(o,dict): return {k:walk(v,old,new,cnt) for k,v in o.items()}
    return o
def rep(lid,pairs,expect_all=True):
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'
    b=f'/workspace/work/moalem2/reports/orig/fix3_{lid}.json'
    if not os.path.exists(b): shutil.copy(p,b)
    d=json.load(open(p))
    for old,new in pairs:
        cnt=[0]; d=walk(d,old,new,cnt)
        print(lid,'replaced',cnt[0],'×',old[:50])
        if cnt[0]==0 and expect_all: raise SystemExit(f'NOT FOUND in {lid}: {old}')
    json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
