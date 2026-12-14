import json,sys
def depth(n):
    return 1+max([depth(c) for c in n.get('c',[])] or [0])
def labels(n):
    yield n['t']
    for c in n.get('c',[]): yield from labels(c)
def val(lid):
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'
    d=json.load(open(p))
    b=d['body']; assert b.strip() and '### جمع‌بندی در یک نگاه' in b and '\n| ' in b
    assert 3<=len(d['codes'])<=6
    for c in d['codes']:
        for k in ['title','code','explain','kind','keys','emoji']: assert c.get(k), (k,c['title'])
        for cue,term in c['keys']: assert cue in c['code'], (c['title'],cue)
    m=d['mindmap']; assert depth(m)<=4
    L=list(labels(m)); assert all(x.strip() for x in L); assert len(L)==len(set(L)), [x for x in L if L.count(x)>1]
    assert 3<=len(m['c'])<=7
    for br in m['c']: assert br.get('e') and 2<=len(br.get('c',[]))<=5,(br['t'])
    for x in L: assert len(x.split())<=5 and x[-1] not in '.،؛:', x
    boxes=sum(1 for l in b.split('\n') if l.startswith('>'))
    long=[l for l in b.split('\n') if not l.startswith('|') and len(l)>260]
    print(lid,'OK len',len(b),'boxes',boxes,'long lines',len(long))
    for l in long: print('  LONG:',l[:80])
val(sys.argv[1])
