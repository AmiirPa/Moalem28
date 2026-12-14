def C(title,emoji,kind,code,keys,explain):
    return dict(title=title,code=code,explain=explain,kind=kind,keys=[list(k) for k in keys],emoji=emoji)
def M(t,e,branches):
    # branches: list of (label, emoji, [leaf or (leaf,[subleaves])])
    def leaf(x):
        if isinstance(x,tuple): return {'t':x[0],'c':[{'t':y} for y in x[1]]}
        return {'t':x}
    return {'t':t,'e':e,'c':[{'t':b[0],'e':b[1],'c':[leaf(x) for x in b[2]]} for b in branches]}
import json,os,shutil
def O(lid,i,code=None,keys=None,explain=None):
    bk=f'/workspace/work/moalem2/reports/orig/codes_{lid}.json'
    if not os.path.exists(bk): shutil.copy(f'/workspace/work/moalem2/codes/L/{lid}.json',bk)
    c=json.load(open(f'/workspace/work/moalem2/codes/L/{lid}.json'))['codes'][i]
    if code: c['code']=code
    if keys: c['keys']=[list(k) for k in keys]
    if explain: c['explain']=explain
    return c
def K(lid,i,*pairs,code=None):
    """rename cues: pairs of (oldcue,newcue); also replaced in explain"""
    c=O(lid,i)
    if code: c['code']=code
    for o,n in pairs:
        c['keys']=[[n if k[0]==o else k[0],k[1]] for k in c['keys']]
        c['explain']=c['explain'].replace(o,n)
    return c
