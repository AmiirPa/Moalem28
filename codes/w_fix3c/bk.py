import sys,shutil,os
for lid in sys.argv[1:]:
    src=f'/workspace/work/moalem2/codes/L/{lid}.json'; dst=f'/workspace/work/moalem2/reports/orig/fix3_{lid}.json'
    if os.path.exists(src) and not os.path.exists(dst): shutil.copy(src,dst); print('backed',lid)
    else: print('exists/skip',lid)
