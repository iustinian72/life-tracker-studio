"""Adds lines "English => Română" to the phone app's ro.json, sorted, without touching what is there.  python tools/ro_add.py lines.txt <phone folder>"""
import json,sys,re,pathlib
p=pathlib.Path(sys.argv[2])/'app/src/main/assets/ro.json'; raw=p.read_text('utf8'); ro=json.loads(raw); n=0
for l in open(sys.argv[1],encoding='utf8'):
    if ' => ' not in l: continue
    a,b=l.rstrip('\n').split(' => ',1)
    if sorted(re.findall(r'\{\d+\}',a))!=sorted(re.findall(r'\{\d+\}',b)): print('gaps differ:',l)
    if a not in ro: ro[a]=b; n+=1
p.write_text(json.dumps(dict(sorted(ro.items())),ensure_ascii=False,separators=(',',':'))+('\n' if raw.endswith('\n') else ''),'utf8',newline=''); print(n,'added')
