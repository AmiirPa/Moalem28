import json,sys
def save(lid, body, codes=None, mindmap=None):
    p=f'/workspace/work/moalem2/codes/L/{lid}.json'
    try: d=json.load(open(p))
    except FileNotFoundError: d={}
    d['body']=body.strip()+'\n'
    if 'codes' not in d or codes is not None and not d.get('codes'): d['codes']=codes
    if 'mindmap' not in d or mindmap is not None and not d.get('mindmap'): d['mindmap']=mindmap
    json.dump(d,open(p,'w'),ensure_ascii=False,indent=1)
