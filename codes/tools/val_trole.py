import json,sys,re
def depth(n):
    return 1+max([depth(c) for c in n.get('c',[])] or [0])
def labels(n):
    yield n['t']
    for c in n.get('c',[]): yield from labels(c)
for lid in sys.argv[1:]:
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'
    d=json.load(open(p))
    b=d['body']; errs=[]
    if '### جمع‌بندی در یک نگاه' not in b: errs.append('no summary')
    if not re.search(r'^\|.*\|',b,re.M): errs.append('no table')
    lines=b.split('\n')
    for i in range(1,len(lines)):
        pass
    long=[l[:60] for l in lines if not l.startswith('|') and len(l)>260]
    if long: errs.append(f'long lines {len(long)}: {long[:3]}')
    boxes=len(re.findall(r'(^>.*\n?)+',b,re.M))
    for c in d['codes']:
        for k in ['title','code','explain','kind','keys','emoji']:
            if not c.get(k): errs.append('missing '+k+' '+c.get('title',''))
        for cue,_ in c['keys']:
            if cue not in c['code']: errs.append(f'cue {cue} not in {c["title"]}')
        if '"' in c['code']: errs.append('ascii quote')
    m=d['mindmap']
    if depth(m)>4: errs.append('depth')
    L=list(labels(m))
    if any(not x.strip() for x in L): errs.append('empty label')
    if len(L)!=len(set(L)): errs.append('dup labels '+str([x for x in L if L.count(x)>1]))
    if any(x.strip()[-1] in '.،؛:' for x in L): errs.append('trailing punct')
    print(lid, 'OK' if not errs else errs, 'chars',len(b),'boxes',boxes,'codes',len(d['codes']),'branches',len(m['c']))
