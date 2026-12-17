import re,json,difflib
src=open('ws.txt').read()
parts=re.split(r'\n=+\s*اصل\s+([^=\n]+?)\s*=+\s*\n',src)
bodies=parts[2::2]; assert len(bodies)==177
fa='۰۱۲۳۴۵۶۷۸۹'; tofa=lambda n:''.join(fa[int(d)] for d in str(n))
letters='الف ب ج د ه و ز ح ط ی'.split()
def clean(t):
    t=re.split(r'\n?=+[^=\n]+=+',t)[0]
    t=re.split(r"\n\*?\s*'*اصل سابق",t)[0]
    t=re.sub(r'<ref[^>]*>.*?</ref>','',t,flags=re.S); t=re.sub(r'<ref[^>]*/>','',t); t=re.sub(r'<[^>]+>','',t)
    t=re.sub(r'\{\{[^{}]*\|([^{}|]*)\}\}',r'\1',t); t=re.sub(r'\{\{[^{}]*\}\}','',t)
    t=re.sub(r'\[\[(?:[^\]|]*\|)?([^\]]*)\]\]',r'\1',t)
    t=t.replace("'''",'').replace("''",'').replace('\u200f','')
    out=[]; c1=0; c2=0
    for line in t.split('\n'):
        s=line.strip()
        if not s: continue
        m=re.match(r'^(#+)\s*(.*)$',s)
        if m:
            lvl=len(m.group(1)); s=m.group(2).strip()
            if lvl==1: c1+=1; c2=0; s=f'{tofa(c1)}- {s}'
            else: c2+=1; s=f'{letters[c2-1]}) {s}'
        elif s.startswith('*'):
            s=s.lstrip('* ').strip()
        out.append(s)
    t=' '.join(out); t=t.replace('|','/')
    t=re.sub(r'^\(الحاقی[^)]*\)\s*','',t)
    return re.sub(r'\s+',' ',t).strip()
ws={i+1:clean(b) for i,b in enumerate(bodies)}
rc=json.load(open('const_articles.json'))
sh=open('/workspace/work/moalem2/sources/docs/ghanoon_asasi_shora_gc.txt').read()
def N(s):
    s=s.replace('ي','ی').replace('ك','ک').replace('ة','ه').replace('أ','ا').replace('ؤ','و').replace('إ','ا')
    s=s.replace('لا','ال')
    return re.sub(r'[\s\u200c\u200f\u200e\u202a-\u202e‌]','',s)
shl=sh.split('\n'); keep=[]; skip=False
for L in shl:
    t=L.strip('\u202b\u202c\u200f\u200e \t')
    if 'اصل سابق' in t: skip=True
    if skip and (not t or t.startswith('اصل ')): skip=False
    if not skip: keep.append(L)
SH=N('\n'.join(keep))
fixes=[]
def tok(s): return s.split(' ')
for n in range(1,178):
    if str(n) not in rc: continue
    r=re.split(r'اصل ?سابق',rc[str(n)])[0]
    a=tok(ws[n]); b=tok(r)
    sm=difflib.SequenceMatcher(None,[N(x) for x in a],[N(x) for x in b],autojunk=False)
    new=list(a); blocks=[]
    for op,i1,i2,j1,j2 in sm.get_opcodes():
        if op!='equal' and not ((op=='replace') and (i2-i1)==(j2-j1)):
            prev=N(''.join(a[max(0,i1-2):i1])); nxt=N(''.join(a[i2:i2+2]))
            ca=prev+N(''.join(a[i1:i2]))+nxt; cb=prev+N(''.join(b[j1:j2]))+nxt
            if re.search(r'[0-9۰-۹]',''.join(b[j1:j2])+''.join(a[i1:i2])) or 'اصل' in ''.join(b[j1:j2]): continue
            if (cb in SH) and (ca not in SH):
                blocks.append((i1,i2,b[j1:j2])); fixes.append((n,' '.join(a[i1:i2]),' '.join(b[j1:j2])))
            continue
        if op=='replace' and (i2-i1)==(j2-j1):
            for k in range(i2-i1):
                wa,wb=a[i1+k],b[j1+k]
                if difflib.SequenceMatcher(None,N(wa),N(wb)).ratio()<0.5 or re.search(r'[0-9۰-۹]',wa+wb): continue
                prev=N(''.join(a[max(0,i1+k-2):i1+k])); nxt=N(''.join(a[i1+k+1:i1+k+3]))
                ina=(prev+N(wa)+nxt) in SH
                inb=(prev+N(wb)+nxt) in SH
                if inb and not ina:
                    new[i1+k]=wb; fixes.append((n,wa,wb))
    for i1,i2,rep in sorted(blocks,reverse=True): new[i1:i2]=rep
    ws[n]=' '.join(new)
print(len(fixes)); 
for f in fixes: print(f)
MAN={'مسوولیت‌های':'مسئولیت‌های','الموُمنون':'المؤمنون','الموُمنات':'المؤمنات','جنگٌلها':'جنگلها','نگبهان':'نگهبان','فقه‌های':'فقهای','ریییس':'رئیس','موافت‌نامه‌ها':'موافقت‌نامه‌ها','مسئوولیت':'مسئولیت','مسوولیتهای':'مسئولیتهای','باربر':'برابر','مشتکل':'متشکل','کریمیه':'کریمه','مسوولیت':'مسئولیت','مسوول':'مسئول','موُسسات':'مؤسسات','موُاخذه':'مؤاخذه'}
for n in ws:
    ws[n]=' '.join(MAN.get(w.rstrip('،.:؛'),None) and w.replace(w.rstrip('،.:؛'),MAN[w.rstrip('،.:؛')]) or w for w in ws[n].split(' '))
json.dump(ws,open('const_final.json','w'),ensure_ascii=False,indent=0)
