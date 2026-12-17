import re,json,difflib
src=open('ws.txt').read()
parts=re.split(r'\n=+\s*اصل\s+([^=\n]+?)\s*=+\s*\n',src)
bodies=parts[2::2]
assert len(bodies)==177
fa='۰۱۲۳۴۵۶۷۸۹'
def clean(t):
    t=re.split(r'\n=+[^=\n]+=+\s*\n',t)[0]          # stop at next heading (فصل)
    t=re.sub(r'<ref[^>]*>.*?</ref>','',t,flags=re.S); t=re.sub(r'<ref[^>]*/>','',t)
    t=re.sub(r'<[^>]+>','',t)
    t=re.sub(r'\{\{[^{}]*\|([^{}|]*)\}\}',r'\1',t); t=re.sub(r'\{\{[^{}]*\}\}','',t)
    t=re.sub(r'\[\[(?:[^\]|]*\|)?([^\]]*)\]\]',r'\1',t)
    t=t.replace("'''",'').replace("''",'')
    out=[]; n=0
    for line in t.split('\n'):
        s=line.strip()
        if not s: continue
        if s.startswith(('#','*',':')):
            s=s.lstrip('#*: ').strip()
        out.append(s)
    t=' '.join(out)
    t=t.replace('|','/')
    t=re.sub(r'\s+',' ',t).strip()
    return t
arts={i+1:clean(b) for i,b in enumerate(bodies)}
rc=json.load(open('const_articles.json'))
def norm(s): return re.sub(r'[\s\u200c‌،؛:.\-"«»()]','',s).replace('ي','ی').replace('ك','ک')
bad=[]
for n in range(1,178):
    r=rc.get(str(n))
    if not r: continue
    r=re.split(r'اصل ?سابق',r)[0]
    a,b=norm(arts[n]),norm(r)
    ratio=difflib.SequenceMatcher(None,a,b,autojunk=False).ratio()
    if ratio<0.93: bad.append((n,round(ratio,3)))
print('low-sim',bad)
json.dump(arts,open('const_ws.json','w'),ensure_ascii=False,indent=0)
for k in [2,3,110,144,175,176,177]: print(k,len(arts[k]),arts[k][:250],'...',arts[k][-150:]);print()
