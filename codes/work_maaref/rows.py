import json,re
d=json.load(open('/workspace/work/moalem2/Moalem28/app/src/main/assets/notes.json'))
B={l['id']:l['body'] for s in d for l in s['lessons']}
fa='۰۱۲۳۴۵۶۷۸۹'
def toint(s): return int(''.join(str(fa.index(c)) for c in s))
def rows(lid):
    R={}
    for line in B[lid].split('\n'):
        if line.startswith('| ') and not line.startswith('| #'):
            cells=[c.strip() for c in line.strip().strip('|').split('|')]
            try: R[toint(cells[0])]=cells
            except: pass
    return R
def table(R,a,b,fix={}):
    out=['| # | موضوع | آیه | فهرست / پیام |']
    for n in range(a,b+1):
        c=list(R[n])
        if n in fix:
            for k,v in fix[n].items(): c[k]=v
        c[3]=c[3].replace('، ...','، و…').replace('، …','، و…').replace(' ...',' و…')
        out.append('| '+' | '.join(c)+' |')
    return '\n'.join(out)
