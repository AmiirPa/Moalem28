import json,sys
for lid in sys.argv[1:]:
    b=json.load(open(f'../L/{lid}.json'))['body']
    print('=====',lid,len(b))
    for l in b.split('\n'):
        if l.startswith('#'): print(l)
