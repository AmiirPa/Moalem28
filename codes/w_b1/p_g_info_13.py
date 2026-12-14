import sys,json; sys.path.insert(0,'.')
from h import K
CODES={6:K('g_info_13',6,("مزدک از خانه برخاست","مزدک که از خانه برخاست"))}
MM=json.load(open('../L/g_info_13.json'))['mindmap']
a,b=MM['c'][0],MM['c'][1]
assert a['t']=='واژه ملت' and b['t']=='داعیه جهانی'
MM['c']=[{'t':'ملت و داعیه جهانی','e':a['e'],'c':a['c']+b['c']}]+MM['c'][2:]
