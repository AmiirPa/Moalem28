import re
def split_line(x,lim=210):
    if x.startswith('|') or len(x)<=lim: return [x]
    pre=''
    if x.startswith('- '): pre='- '; body=x[2:]
    elif re.match(r'^\d+\. ',x): pre=re.match(r'^\d+\. ',x).group(0); body=x[len(pre):]
    elif x.startswith('> '): pre='> '; body=x[2:]
    else: body=x
    parts=re.split(r'(?<=؛) |(?<=\.) ',body)
    out=[];cur=''
    for p in parts:
        if cur and len(cur)+len(p)+1>lim:
            out.append(cur.rstrip('؛ ').rstrip()); cur=p
        else: cur=(cur+' '+p).strip()
    if cur: out.append(cur.rstrip('؛ ').rstrip())
    res=[]
    for i,o in enumerate(out):
        if i==0: res.append((pre if pre else '')+o)
        else: res.append(('> ' if pre=='> ' else '- ')+o)
    return res
def fix(b):
    L=[]
    for x in b.split('\n'): L+=split_line(x)
    # blank line around tables
    out=[]
    for i,x in enumerate(L):
        ist=x.startswith('|')
        if ist and out and out[-1].strip() and not out[-1].startswith('|'): out.append('')
        if not ist and x.strip() and out and out[-1].startswith('|'): out.append('')
        out.append(x)
    return re.sub(r'\n{3,}','\n\n','\n'.join(out)).strip()+'\n'
def longlines(b): return [x for x in b.split('\n') if not x.startswith('|') and len(x)>220]
