import json,sys,re
def labels(n):
    yield n.get('t','')
    for c in n.get('c',[]): yield from labels(c)
ok=True
for lid in sys.argv[1:]:
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'; err=[]
    try: d=json.load(open(p))
    except Exception as e: print(lid,'BADJSON',e); ok=False; continue
    b=d.get('body','')
    if '### جمع‌بندی در یک نگاه' not in b: err.append('no jambandi')
    if '### نکات تستی کامل' not in b: err.append('no nokat')
    elif b.index('### نکات تستی کامل')>b.index('### جمع‌بندی در یک نگاه') if '### جمع‌بندی در یک نگاه' in b else False: err.append('nokat after jambandi')
    if not d.get('codes'): err.append('no codes')
    for c in d.get('codes',[]):
        for k in ['title','code','explain','kind','keys','emoji']:
            if not c.get(k): err.append(f'code missing {k}')
        for kv in c.get('keys',[]):
            if not (isinstance(kv,list) and len(kv)==2): err.append('bad key shape'); continue
            if kv[0] not in c.get('code',''): err.append(f'cue not in code: {kv[0]}')
    m=d.get('mindmap',{}); L=list(labels(m))
    dd=sorted(set(x for x in L if L.count(x)>1))
    if dd: err.append(f'dup mindmap {dd}')
    if not 3<=len(m.get('c',[]))<=7: err.append('mindmap branches %d'%len(m.get('c',[])))
    lines=b.split('\n'); prev=False; ncols=None
    for i,l in enumerate(lines):
        t=l.startswith('|')
        if t:
            if not l.rstrip().endswith('|'): err.append(f'row no end L{i}')
            n=l.rstrip().count('|')-1
            if n<2: err.append(f'one-col table L{i}')
            if not prev:
                if i>0 and lines[i-1].strip(): err.append(f'no blank before table L{i}')
                ncols=n
            elif n!=ncols: err.append(f'cell count mismatch L{i}')
        elif prev and l.strip(): err.append(f'no blank after table L{i}')
        prev=t
    if err: ok=False; print(lid,'FAIL',err[:8])
    else: print(lid,'OK len',len(b),'codes',len(d['codes']),'marks',b.count('(با منبع چک شود)'))
sys.exit(0 if ok else 1)
