import json,sys
def depth(n):
    return 1+max([depth(c) for c in n.get('c',[])] or [0])
def labels(n,acc):
    assert n['t'].strip(), 'empty label'
    acc.append(n['t']); [labels(c,acc) for c in n.get('c',[])]
for lid in sys.argv[1:]:
    d=json.load(open(f'/workspace/work/moalem2/codes/L/{lid}.json'))
    b=d['body']; assert b and '### جمع‌بندی در یک نگاه' in b and '\n|' in b
    lines=b.split('\n')
    for i in range(1,len(lines)):
        if lines[i].startswith('|') and lines[i-1].startswith('|'): pass
    long=[l for l in lines if not l.startswith(('|','>')) and len(l)>260]
    assert 3<=len(d['codes'])<=6
    for c in d['codes']:
        for k in ['title','code','explain','kind','keys','emoji']: assert c.get(k), (lid,k)
        for cue,t in c['keys']: assert cue in c['code'], (lid,cue)
    m=d['mindmap']; assert depth(m)<=4; acc=[]; labels(m,acc)
    assert len(acc)==len(set(acc)), [x for x in acc if acc.count(x)>1]
    assert 3<=len(m['c'])<=7
    print(lid,'OK',len(b),'long paras:',len(long), [l[:40] for l in long])
