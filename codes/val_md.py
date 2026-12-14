import json,sys,re
def check(txt,tag):
    errs=[]
    lines=txt.split('\n'); n=None
    for i,l in enumerate(lines):
        if l.startswith('|'):
            if re.match(r'^[\s|:\-–—=+]+$',l): continue
            cells=[c.strip() for c in l.strip().strip('|').split('|')]
            if n is None: n=len(cells)
            elif len(cells)!=n: errs.append(f'{tag}: cells {len(cells)}!={n}: {l[:60]}')
            for c in cells:
                if len(c)>120: errs.append(f'{tag}: long cell {len(c)}: {c[:50]}')
            if n<2: errs.append(f'{tag}: one-col')
        else: n=None
    return errs
if __name__=='__main__':
    a=json.load(open('codes/advice.json')); E=[]
    for s in a:
        for j,b in enumerate(s['blocks']): E+=check(b['text'],f"{s['id']}#{j}")
    print('\n'.join(E) or 'OK')
