import json
P='Moalem28/app/src/main/assets/content.json'
c=json.load(open(P))
F=['title','author','translator','editor','publisher','imprint','city','first_year','latest_edition','isbn','pages','original_title','original_year','scope','note','verified']
upd={}
for f in ['books-1','books-2']:
    d=json.load(open(f'/workspace/work/tips_scratch/books/{f}.json'))
    for b in d['books']: upd[b['id']]=b
miss=json.load(open('/workspace/work/tips_scratch/books/books-2.json'))['missing']
ids={b['id'] for b in c['books']}
n=0
for b in c['books']:
    u=upd.get(b['id'])
    if not u: continue
    for k in F:
        v=u.get(k)
        if v not in (None,''): b[k]=v
    n+=1
added=0
for m in miss:
    if m['id'] in ids: continue
    b={k:m.get(k,'') for k in F}
    b['id']=m['id']; b['verified']=bool(m.get('verified'))
    b['note']=('منبع اعلام‌شده برای: '+m.get('for','')+'\n'+(m.get('note') or '')).strip()
    c['books'].append(b); added+=1
for b in c['books']:
    for k in F:
        if k!='verified' and not isinstance(b.get(k,''),str): b[k]=str(b[k])
json.dump(c,open(P,'w'),ensure_ascii=False,indent=1)
print('updated',n,'added',added,'total',len(c['books']),'not updated',[b['id'] for b in c['books'] if b['id'] not in upd and b['id'] not in {m['id'] for m in miss}])
