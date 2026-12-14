import json,sys
def depth(n):
    return 1+max([depth(c) for c in n.get('c',[])] or [0])
def labels(n):
    yield n.get('t','')
    for c in n.get('c',[]): yield from labels(c)
for lid in sys.argv[1:]:
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'
    d=json.load(open(p))
    b=d['body']; assert b.strip() and '### جمع‌بندی در یک نگاه' in b and '\n| ' in b
    long=[l for l in b.split('\n') if not l.startswith('|') and len(l)>260]
    assert 3<=len(d['codes'])<=6
    for c in d['codes']:
        for k in ['title','code','explain','kind','keys','emoji']: assert c.get(k),(lid,k)
        for cue,t in c['keys']: assert cue in c['code'],(lid,cue)
    m=d['mindmap']; assert depth(m)<=4; L=list(labels(m)); assert all(x.strip() for x in L)
    assert len(L)==len(set(L)),[x for x in L if L.count(x)>1]
    assert 3<=len(m['c'])<=7
    print(lid,'OK len',len(b),'longlines',len(long),[l[:40] for l in long])
