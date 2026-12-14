"""Merge notes/*.json and exams/out/*.json into app assets notes.json and past.json."""
import json, glob, os, re
W=os.environ.get('MOALEM_W','/workspace/work'); A=os.environ.get('MOALEM_ASSETS',os.path.join(os.path.dirname(__file__),'..','app','src','main','assets'))

def _ok_q(q):
    o=q.get('options') if isinstance(q,dict) else None
    a=q.get('answer') if isinstance(q,dict) else None
    return bool(q.get('q')) and isinstance(o,list) and len(o)==4 and isinstance(a,int) and 0<=a<4

def _clean_q(q):
    return {k:q[k] for k in ('q','options','answer','explain','img') if q.get(k) not in (None,'')}

def load_extras(sid):
    """Optional notes/extras/<sid>.json: {"lessons": {lid: {codes, mindmap, questions}}, "questions": {lid: [...]}}."""
    p=f'{W}/notes/extras/{sid}.json'
    if not os.path.exists(p): return {}
    try: d=json.load(open(p))
    except Exception as e: print('bad extras',p,e); return {}
    out={lid:dict(v) for lid,v in (d.get('lessons') or {}).items() if isinstance(v,dict)}
    for lid,qs in (d.get('questions') or {}).items():
        if isinstance(qs,list): out.setdefault(lid,{}).setdefault('questions',[]); out[lid]['questions']=list(out[lid].get('questions') or [])+qs
    return out

def lesson_out(sid,i,l,X):
    lid=l.get('id',f'{sid}_{i}')
    o={'id':lid,'title':l['title'],'body':l['body'].replace('\ufffd','')}
    e=X.get(lid,{})
    codes=[c for c in (list(l.get('codes') or [])+list(e.get('codes') or [])) if isinstance(c,dict) and c.get('code')]
    if codes: o['codes']=[{k:c[k] for k in ('title','code','explain','kind','keys','story','emoji','color') if k in c} for c in codes]
    mm=e.get('mindmap') or l.get('mindmap')
    if isinstance(mm,dict) and (mm.get('t') or mm.get('c')): o['mindmap']=mm
    qs=[_clean_q(q) for q in (list(l.get('questions') or [])+list(e.get('questions') or [])) if _ok_q(q)]
    if qs: o['questions']=qs
    return o
order=json.load(open(f'{W}/notes/_subjects_brief.json')).keys()
notes=[]
for sid in order:
    p=f'{W}/notes/{sid}.json'
    if not os.path.exists(p): print('missing notes',sid); continue
    d=json.load(open(p)); d['subjectId']=sid
    X=load_extras(sid)
    d['lessons']=[lesson_out(sid,i,l,X) for i,l in enumerate(d.get('lessons',[]))]
    notes.append({k:d.get(k,'') for k in ('subjectId','title','summary')}|{'lessons':d['lessons']})
fa='۰۱۲۳۴۵۶۷۸۹'
def en(s): return ''.join(str(fa.index(c)) if c in fa else c for s2 in [s] for c in s2)
past=[]
REC=json.load(open(f'{W}/exams/recovered.json')) if os.path.exists(f'{W}/exams/recovered.json') else {}
GROUP=[('استثنایی','آموزگار استثنایی'),('آموزگار','آموزگار ابتدایی'),('ابتدایی','آموزگار ابتدایی'),('مربی','مربی امور تربیتی'),('تربیتی','مربی امور تربیتی'),('مشاور','مشاور'),('دبیر','دبیری و هنرآموز'),('هنرآموز','دبیری و هنرآموز'),('کیفیت','کیفیت‌بخشی'),('سبک','سبک زندگی'),('سلامت','سلامت')]
for p in sorted(glob.glob(f'{W}/exams/out/*.json')):
    try: d=json.load(open(p))
    except Exception as e: print('bad',p,e); continue
    qs=[]
    for q in d.get('questions',[]):
        o=q.get('options',[])
        if len(o)!=4 or not q.get('q'): continue
        a=q.get('answer',-1); a=a if isinstance(a,int) and 0<=a<4 else -1
        qs.append(dict(n=int(q.get('n',len(qs)+1)),section=q.get('section',''),subjectId=q.get('subjectId',''),q=q['q'],options=o,answer=a,**({'explain':q['explain']} if q.get('explain') else {}),**({'img':q['img']} if q.get('img') else {}),**({'lessonId':q['lessonId']} if q.get('lessonId') else {})))
    rid=os.path.basename(p)[:-5]; R=REC.get(rid,{})
    have={x['n'] for x in qs}
    for x in R.get('add',[]):
        if x['n'] not in have: qs.append(dict(x))
    for x in qs:
        pi=R.get('passage',{}).get(str(x['n']))
        if pi: x['pimg']=pi
    qs.sort(key=lambda x:x['n'])
    if not qs: continue
    y=en(str(d.get('year',''))); m=re.findall(r'1[34]\d\d',y); yr=int(m[0]) if m else 0
    ex=d.get('exam','')
    g=next((v for k,v in GROUP if k in ex),'سایر')
    past.append(dict(id=os.path.basename(p)[:-5],exam=ex,year=str(d.get('year','')),sortKey=yr*10+(5 if 'اسفند' in str(d.get('year','')) else 0),
        organizer=d.get('organizer',''),keyType=d.get('keyType','probable'),group=g,questions=qs))
json.dump(notes,open(f'{A}/notes.json','w'),ensure_ascii=False)
json.dump(past,open(f'{A}/past.json','w'),ensure_ascii=False)
print('notes',len(notes),sum(len(n['lessons']) for n in notes),'| past',len(past),sum(len(e['questions']) for e in past),'keyed',sum(1 for e in past for q in e['questions'] if q['answer']>=0))
