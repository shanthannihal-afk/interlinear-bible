"""Puts the words of words1.py, words2.py … into the app's lists (assets/three/objects.json, objects-en.json, objects-te.json):
words.py BUILD. Hindi, Tamil and Spanish come from ../words/{hi,ta,es}1.py and 2.py.
Checks that every object has as many steps in each language as its model."""
import sys,os,json,struct,glob,re
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__))); from names import FRUIT
MARKS=dict(camp=[(k,n) for n,t in ((0,'tabernacle cloud'),(2,'judah'),(3,'reuben'),(4,'ephraim'),(5,'dan'),(2,'issachar zebulun'),(3,'simeon gad'),(4,'manasseh benjamin'),(5,'asher naphtali'),(1,'priests kohath gershon merari levi')) for k in t.split()],
  march=[(k,n) for n,t in ((0,'ark cloud'),(1,'judah'),(3,'reuben'),(5,'ephraim'),(6,'dan'),(4,'kohath'),(2,'gershon merari'),(1,'issachar zebulun'),(3,'simeon gad'),(5,'manasseh benjamin'),(6,'asher naphtali')) for k in t.split()],
  fruit=[(k,i+1) for i,k in enumerate(FRUIT)],figtree=[(k,i) for i,k in enumerate(('figwinter','figpassover','figjune','figsummer','figleaves','figwithered'))])
H=os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0,H); A=H+'/../../android-app/app/src/main/assets/three/'; build=sys.argv[1]; bad=[]
L=json.load(open(A+'objects.json',encoding='utf-8')); TRIBES=json.load(open(A+'tribes.json',encoding='utf-8'))['marks']; T={k:json.load(open(f'{A}objects-{k}.json',encoding='utf-8')) for k in('en','te')}
for f in sorted(glob.glob(H+'/words[0-9]*.py')):
    W=__import__(os.path.basename(f)[:-3]).W
    for k,(o,*texts) in W.items():
        b=open(f'{build}/{k}.msh','rb').read(8); h=json.loads(open(f'{build}/{k}.msh','rb').read(8+struct.unpack('<I',b[4:])[0])[8:]); n=h['steps']
        old=next((x for x in L['objects'] if x['key']==k),None); new=dict(key=k,**o,size=(old or {}).get('size',0),sha256=(old or {}).get('sha256',''))
        if o.get('marks'):   # where the model has something with a name, and the step that brings it; the first are shown first
            m=json.load(open(f'{build}/{k}.marks.json')); new['marks']={x:[*m[x][:3],n,*m[x][3:]] for x,n in MARKS[k]}; bad+=[(k,x,'has no mark') for x in m.keys()^new['marks'].keys()]+[(k,x,'has no words') for x in m if x not in TRIBES]
        if old: L['objects'][L['objects'].index(old)]=new
        else: L['objects'].append(new)
        if len(o['steps'])!=n: bad.append((k,'verses',len(o['steps']),'model',n))
        for r in o['refs']+sum(o['steps'],[]):
            if not re.fullmatch(r'\d+\.\d+\.\d+(-\d+)?',r): bad.append((k,r))
        for lang,t in zip(('en','te'),texts):
            if len(t['steps'])!=n and not(n==1 and not t['steps']): bad.append((k,lang,len(t['steps']),'model',n))
            T[lang][k]=t
FIELDS=('name','short','measure','about','unsure','steps'); sys.path.insert(0,H+'/../words')
for lang in ('hi','ta','es'):
    if not os.path.exists(f'{H}/../words/{lang}1.py'): continue
    W={k:dict(zip(FIELDS,t,strict=True)) for n in (1,2,3,4,5,6,7) for k,t in __import__(f'{lang}{n}').O.items()}; T[lang]={k:W[k] for k in T['en'] if k in W}
    bad+=[(k,lang,'missing') for k in T['en'] if k not in W]+[(k,lang,'unknown') for k in W if k not in T['en']]+[(k,lang,len(t['steps']),'English',len(T['en'][k]['steps'])) for k,t in T[lang].items() if len(t['steps'])!=len(T['en'][k]['steps'])]
dump=lambda x:json.dumps(x,ensure_ascii=False,separators=(',',':'))
json.dump(L,open(A+'objects.json','w',encoding='utf-8',newline='\n'),ensure_ascii=False)
for k,t in T.items(): open(f'{A}objects-{k}.json','w',encoding='utf-8',newline='\n').write('{'+',\n'.join(dump(a)+':'+dump(b) for a,b in t.items())+'}\n')
print(len(L['objects']),'objects','PROBLEMS' if bad else 'all steps agree',bad)
