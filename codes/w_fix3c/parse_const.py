import re,json
c=open('constitution_rc.txt').read()
c=c.replace('\u200f','').replace('\u200e','').replace('\u202b','').replace('\u202c','')
c=re.sub(r'[ \t]+',' ',c)
ones=['','یک','دو','سه','چهار','پنج','شش','هفت','هشت','نه']
ordo={1:'اول',2:'دوم',3:'سوم',4:'چهارم',5:'پنجم',6:'ششم',7:'هفتم',8:'هشتم',9:'نهم',10:'دهم',11:'یازدهم',12:'دوازدهم',13:'سیزدهم',14:'چهاردهم',15:'پانزدهم',16:'شانزدهم',17:'هفدهم',18:'هجدهم',19:'نوزدهم'}
tens={2:'بیست',3:'سی',4:'چهل',5:'پنجاه',6:'شصت',7:'هفتاد',8:'هشتاد',9:'نود'}
def card(n):  # cardinal words for 1..99
    if n<10: return ones[n]
    t={10:'ده',11:'یازده',12:'دوازده',13:'سیزده',14:'چهارده',15:'پانزده',16:'شانزده',17:'هفده',18:'هجده',19:'نوزده'}
    if n<20: return t[n]
    a,b=divmod(n,10); return tens[a]+(' و '+ones[b] if b else '')
def ordw(n):
    if n<20 and n in ordo: 
        base=ordo[n]
    elif n<100:
        a,b=divmod(n,10)
        if b==0: base=tens[a]+('ام' if a==3 else 'م')
        else: base=tens[a]+' و '+('یکم' if b==1 else ordo[b])
    if n<100: return base
    r=n-100
    if r==0: return 'یکصدم'
    return 'یکصد و '+ordw(r)
alts=lambda n:[ordw(n), ordw(n).replace('هجدهم','هیجدهم'), ordw(n).replace('سی ام','سی‌ام')]
lines=c.split('\n')
text='\n'.join(l.strip() for l in lines)
pos=0; starts=[]
for n in range(1,178):
    best=None
    for w in set(alts(n)):
        pat=r'\nاصل ?'+re.escape(w).replace('\\ ','\\s*')+r'(?![آ-ی])\s*:?'
        m=re.compile(pat).search(text,pos)
        if m and (best is None or m.start()<best.start()): best=m
    if not best: print('MISS',n,ordw(n)); continue
    starts.append((n,best.start(),best.end())); pos=best.end()
arts={}
for i,(n,s,e) in enumerate(starts):
    end=starts[i+1][1] if i+1<len(starts) else len(text)
    t=text[e:end]
    # cut chapter headings / footer
    t=re.split(r'\n(?:فصل [^\n]{2,40}|\* آمار بازدید|#### )',t)[0]
    t=re.sub(r'\s*\n\s*',' ',t).strip()
    arts[n]=t
json.dump(arts,open('const_articles.json','w'),ensure_ascii=False,indent=0)
print(len(arts)); 
for k in [1,3,44,110,144,162,174,175,176,177]: print(k, arts.get(k,'')[:200]); print('   ...',arts.get(k,'')[-120:])
