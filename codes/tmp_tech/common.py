import json
def save(lid, body, codes, mm):
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'
    json.dump({"body":body.strip()+"\n","codes":codes,"mindmap":mm},open(p,'w'),ensure_ascii=False,indent=1)
def C(title,code,explain,kind,keys,emoji):
    return {"title":title,"code":code,"explain":explain,"kind":kind,"keys":keys,"emoji":emoji}
def N(t,e=None,c=None):
    d={"t":t}
    if e: d["e"]=e
    if c: d["c"]=[x if isinstance(x,dict) else {"t":x} for x in c]
    return d
