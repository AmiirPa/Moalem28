# usage: python3 apply.py <id> <patch.py-file>  ; patch defines CODES (dict idx->code dict) and optionally MM, DROP
import json,sys,os,shutil,runpy,subprocess
lid,pf=sys.argv[1],sys.argv[2]
p=f'../L/{lid}.json'; bk=f'/workspace/work/moalem2/reports/orig/codes_{lid}.json'
if not os.path.exists(bk): shutil.copy(p,bk)
d=json.load(open(p)); body0=d['body']
g=runpy.run_path(pf)
for i,c in g.get('CODES',{}).items():
    if i>=len(d['codes']): d['codes'].append(c)
    else: d['codes'][i]=c
if 'MM' in g: d['mindmap']=g['MM']
assert d['body']==body0
json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
r=subprocess.run(['python3','../val2.py',lid],capture_output=True,text=True,cwd='.');print(r.stdout,r.stderr)
