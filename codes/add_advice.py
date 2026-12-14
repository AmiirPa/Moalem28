"""Adds/replaces the top-level key "advice" in content.json from codes/advice.json (built by advice_build.py).
Backs up content.json to reports/orig/ first. Touches no other key."""
import json, shutil, time, os
P='Moalem28/app/src/main/assets/content.json'
bk=f'reports/orig/content_pre_advice_{time.strftime("%Y%m%d_%H%M%S")}.json'
shutil.copy(P,bk)
c=json.load(open(P))
adv=json.load(open('codes/advice.json'))
ids={b['id'] for b in c['books']}
for s in adv:
    for b in s['blocks']:
        bad=[x for x in b['books'] if x not in ids]
        assert not bad,(s['id'],bad)
c['advice']=adv
json.dump(c,open(P,'w'),ensure_ascii=False,indent=1)
print('advice sections',len(adv),'backup',bk)
