import json,sys
def mm(n,d=0):
    print('  '*d+('['+n.get('e','')+']' if n.get('e') else '')+n.get('t',''))
    for c in n.get('c',[]): mm(c,d+1)
for lid in [a for a in sys.argv[1:] if not a.startswith("-")]:
    d=json.load(open(f'../L/{lid}.json'))
    print('=====',lid)
    for i,c in enumerate(d['codes']):
        print(f"#{i} [{c['kind']}] {c['title']} :: {c['code']}  || cues:",' | '.join(k[0]+'→'+k[1] for k in c['keys']))
    mm(d['mindmap'])
    if '-b' in sys.argv: pass
    if '-j' in sys.argv[0:] :
        b=d['body']; i=b.find('### جمع‌بندی در یک نگاه'); print('--JAM--'); print(b[i:i+3000])
        print('--HEADS--'); print('\n'.join(l for l in b.split('\n') if l.startswith('## ') or l.startswith('### ')))
