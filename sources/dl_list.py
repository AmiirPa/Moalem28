import re,json
M={'math':{1:5103,2:5541,5:3821,6:4694},'science':{1:14140,2:14117,3:13101,4:14129,5:6664,6:799},
'farsi':{1:12086,2:5106,3:5110,4:13096,5:13098,6:13100},'quran':{0:10195,1:5104,2:5502,3:5116,4:798,5:1952,6:5124}}
out=[]
for sub,d in M.items():
    for g,i in d.items():
        s=open('/tmp/bp/%d.html'%i,encoding='utf8').read()
        t=re.search(r'<h1[^>]*>(.*?)</h1>',s,re.S).group(1).strip()
        pdfs=list(dict.fromkeys(re.findall(r'href="([^"]+\.pdf)"',s,re.I)))
        out.append(dict(sub=sub,grade=g,id=i,title=t,pdfs=pdfs))
json.dump(out,open('dl.json','w'),ensure_ascii=False,indent=1)
for o in out: print(o['sub'],o['grade'],o['id'],len(o['pdfs']))
