import sys,json; sys.path.insert(0,'.')
from h import K
CODES={6:K('g_ict_6',6,("تماشاگر تنها پشت پنجره","تماشاگرِ تنها پشت پنجره"),("کیوسک می‌چرخد تا Esc","کیوسکِ نمایشگاه بی‌وقفه می‌چرخد تا کسی Esc")),
7:K('g_ict_6',7,("طول خود رقص","طولِ خودِ رقص"),("مکث پیش از رقص","مکثِ پیش از رقص"),("ماندن پیش از رفتن","ماندن روی صحنه پیش از رفتن"))}
MM=json.load(open('../L/g_ict_6.json'))['mindmap']
for b in MM['c']:
    if b['t']=='امکانات':
        for l in b['c']:
            if l['t']=='Rehearse Timings': l['t']='Rehearse Timings: تمرین زمان‌بندی'
    if b['t']=='نمایش خودکار':
        for l in b['c']:
            if l['t']=='Rehearse Timings': l['t']='زمان‌بندی ذخیره‌شده'
