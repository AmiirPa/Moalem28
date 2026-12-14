import json, sys
P='Moalem28/app/src/main/assets/content.json'
# Mode «how_to_study»: only sets the optional per-book field how_to_study from
# /workspace/work/tips_scratch/books/how_to_study.json (built by codes/how_to_study_build.py);
# touches no other field. Usage: python3 codes/merge_books.py how_to_study
if len(sys.argv) > 1 and sys.argv[1] == 'how_to_study':
    c=json.load(open(P))
    src={b['id']:b['how_to_study'] for b in json.load(open('/workspace/work/tips_scratch/books/how_to_study.json'))['books']}
    n=0
    for b in c['books']:
        if b['id'] in src and src[b['id']].strip():
            b['how_to_study']=src[b['id']]; n+=1
    json.dump(c,open(P,'w'),ensure_ascii=False,indent=1)
    print('how_to_study set', n, 'of', len(c['books']), 'missing', [b['id'] for b in c['books'] if not b.get('how_to_study')])
    sys.exit(0)
c=json.load(open(P))
F=['title','author','translator','editor','publisher','imprint','city','first_year','latest_edition','isbn','pages','original_title','original_year','scope','note','verified','how_to_study']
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
