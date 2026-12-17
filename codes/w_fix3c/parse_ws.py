import re,json,difflib
exec(open('parse_const.py').read().split('lines=c.split')[0].split("c=open")[0])  # nothing
src=open('ws.txt').read()
parts=re.split(r'\n=+\s*اصل\s+([^=\n]+?)\s*=+\n',src)
from parse_const_helpers import ordw
