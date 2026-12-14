import json, os
def save(lid, body, codes=None, mindmap=None):
    p = f'/workspace/work/moalem2/codes/L/{lid}.json'
    d = {}
    if os.path.exists(p):
        d = json.load(open(p))
    d['body'] = body.strip() + '\n'
    if 'codes' not in d or not d.get('codes'):
        d['codes'] = codes
    if 'mindmap' not in d or not d.get('mindmap'):
        d['mindmap'] = mindmap
    # check consecutive tables separated by blank line
    lines = d['body'].split('\n')
    for i in range(1, len(lines)):
        a, b = lines[i-1], lines[i]
        if a.startswith('|') and b.startswith('|'):
            if a.count('|') != b.count('|'):
                print('WARN col mismatch', lid, i, a[:40], '//', b[:40])
    json.dump(d, open(p, 'w'), ensure_ascii=False, indent=1)
    print('saved', p, len(d['body']))
