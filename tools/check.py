"""Checks everything that tools/ makes for the app: check.py RELEASE [BUILD]

RELEASE holds the files of the GitHub release (models, photos), BUILD the packed models before compression.
Looked at are: the texts in every language, the verses (they must be in the Bible database), the pictures, the makers and
licences of the photos, sizes and checksums, and, with BUILD and numpy, the size of the models against the Bible's cubits.
Ends with an error if anything is wrong.
"""
import hashlib,json,os,re,sqlite3,sys
sys.dont_write_bytecode=True
HERE=os.path.dirname(os.path.abspath(__file__)); ROOT=os.path.dirname(HERE); A=os.path.join(ROOT,'android-app/app/src/main/assets'); release=sys.argv[1]
bad=[]; said=[]
def err(*x): bad.append(' '.join(str(y) for y in x))
def js(*p): return json.load(open(os.path.join(A,*p),encoding='utf-8'))
DB=sqlite3.connect(os.path.join(ROOT,'data-pipeline/out/bible-core.db')); VERSES={x for x, in DB.execute('select id from verse')}; PLACES={x for x, in DB.execute('select key from atlas_place')}
def ref(where,r):
    m=re.fullmatch(r'(\d+)\.(\d+)\.(\d+)(?:-(\d+))?',r)
    if not m: return err(where,'cannot read',r)
    b,c,v,w=(int(x) if x else None for x in m.groups())
    if w is not None and w<=v: err(where,'ends before it starts',r)
    for i in range(v,(w or v)+1):
        if b*1000000+c*1000+i not in VERSES: err(where,'no such verse',r)
def words(folder,name,keys,fields,may=()):
    """Every language has every text, with the same number of steps, and none is left in English."""
    langs=[l for l in 'en te hi ta es'.split() if os.path.exists(os.path.join(A,folder,f'{name}-{l}.json'))]; en=js(folder,f'{name}-en.json')
    script=dict(te='\u0c00-\u0c7f',hi='\u0900-\u097f',ta='\u0b80-\u0bff')
    for l in langs:
        T=js(folder,f'{name}-{l}.json')
        if set(T)!=set(keys): err(name,l,'keys differ',sorted(set(T)^set(keys))[:9])
        for k in keys:
            t=T.get(k,{})
            for f in fields:
                x=t.get(f,''); y=en[k].get(f,'')
                if not y and f not in may: err(name,k,f,'is empty')
                if bool(x)!=bool(y): err(name,l,k,f,'is not there in one of the languages')
                if isinstance(y,list) and len(x)!=len(y): err(name,l,k,f,'has',len(x),'not',len(y))
                for a,b in zip(x,y) if isinstance(y,list) else [(x,y)]:
                    if a!=a.strip() or '  ' in a: err(name,l,k,f,'has spare spaces')
                    if a.count('“')!=a.count('”') or a.count('(')!=a.count(')'): err(name,l,k,f,'has an open quotation mark or bracket')
                    if l in script and b and not re.search(f'[{script[l]}]',a): err(name,l,k,f,'is not in its script')
                    if l=='es' and len(b)>40 and a==b: err(name,l,k,f,'is English')
    said.append(f'{name}: {len(keys)} in {", ".join(langs)}'); return en
def file(name,o):
    p=os.path.join(release,name)
    if not os.path.exists(p): return err('not in the release:',name)
    b=open(p,'rb').read()
    if len(b)!=o['size'] or hashlib.sha256(b).hexdigest()!=o['sha256']: err('size or checksum differ:',name)
def credit(where,o):
    if not o.get('by'): err(where,'has no maker')
    if not re.fullmatch(r'CC0|Public domain|CC BY(-SA)? \d\.\d( [a-z]{2}| igo)?',o['licence'].removesuffix(' (cropped)')): err(where,'has the licence',o['licence'])
    if not o['licence'].startswith('Public domain') and not o.get('licenceUrl','').startswith('https://creativecommons.org/'): err(where,'has no licence page')
    if not o['page'].startswith('https://'): err(where,'has no page')
O=js('three','objects.json'); keys=[o['key'] for o in O['objects']]; en=words('three','objects',keys,('name','short','measure','about','unsure','steps'),may=('steps',))
if len(set(keys))!=len(keys): err('an object is there twice')
for o in O['objects']+[O['person']]:
    file(o['key']+'.msh.br',o)
    for p in o['photos']:
        if p not in O['photos']: err(o['key'],'wears a photo that is not there:',p)
for o in O['objects']:
    k=o['key']
    if not os.path.exists(os.path.join(A,'three',k+'.webp')): err(k,'has no picture')
    if en[k]['steps'] and len(o['steps'])!=len(en[k]['steps']) or not en[k]['steps'] and len(o['steps'])>1: err(k,'has',len(o['steps']),'steps but',len(en[k]['steps']),'texts')
    for r in o['refs']+[r for s in o['steps'] for r in s]: ref(k,r)
for p,o in O['photos'].items(): file(p+'.webp',o)
F=js('finds','finds.json')['finds']; words('finds','finds',[o['key'] for o in F],('name','short','date','found','kept','about'))
for o in F:
    file(f"find-{o['key']}.webp",o); credit(o['key'],o)
    if not os.path.exists(os.path.join(A,'finds',o['key']+'.webp')): err(o['key'],'has no picture')
    for r in o['refs']: ref(o['key'],r)
    for x in o['objects']:
        if x not in keys: err(o['key'],'names an object that is not there:',x)
E=js('finds','evidence.json')['evidence']; EN=js('finds','evidence-en.json'); words('finds','evidence',[o['key'] for o in E],list(EN[E[0]['key']]),may=('quote','mind'))
for o in E:
    for r in o['refs']: ref(o['key'],r)
    if o['find'] and o['find'] not in [f['key'] for f in F]: err(o['key'],'names a find that is not there')
    if o['model'] and o['model'] not in keys: err(o['key'],'names an object that is not there')
P=js('places','places.json')['places']
for o in P:
    file(f"place-{o['key']}.webp",o); credit(o['key'],o)
    if o['key'] not in PLACES: err(o['key'],'is not a place on the maps')
    if not os.path.exists(os.path.join(A,'places',o['key']+'.webp')): err(o['key'],'has no picture')
    if o['year'] and not 1990<=int(o['year'])<=2026: err(o['key'],'is a photo of',o['year'])
G=js('plants','plants.json')['photos']; GUIDE={l:json.load(open(os.path.join(ROOT,f'data-pipeline/content/intro/{l}/guide-1.json'),encoding='utf-8')) for l in 'en te hi ta es'.split()}
for o in G:
    file(f"plant-{o['key']}.webp",o); credit(o['key'],o)
    if not os.path.exists(os.path.join(A,'plants',o['key']+'.webp')): err(o['key'],'has no picture')
    for l,g in GUIDE.items():
        if o['article'] not in g or o['section']>=len(g[o['article']]['sections']): err(o['key'],l,'names a part of an article that is not there')
        if not o['say'].get(l): err(o['key'],l,'has no words')
        elif l in 'te hi ta'.split() and re.search('[A-Za-z]',o['say'][l]): err(o['key'],l,'is not in its script')
said.append(f'photos of plants: {len(G)}')
said.append(f'place photos: {len(P)} of {len(PLACES)} places')
if len(sys.argv)>2:
    # What the Bible gives in cubits of 45 cm: (model, step, material or None, axis 0 1 2 = across, up, deep, cubits, allowed difference in metres)
    sys.path.insert(0,os.path.join(HERE,'three')); import numpy as np; from measure import corners
    C=.45
    WANT=[('ark',0,'wood',0,2.5,.03),('ark',0,'wood',2,1.5,.03),('table',0,'wood',0,2,.01),('table',0,'wood',2,1,.01),('table',0,'wood',1,1.5,.01),('incense',0,'wood',0,1,.02),('incense',1,'gold',1,2,.02),
     ('altar',0,'wood',0,5,.08),('altar',0,'wood',2,5,.08),('noah',3,'timber',0,300,.3),('noah',3,'timber',2,50,.1),('noah',(3,4),'timber',1,30,.3),('sea',1,'bronze',0,10,.03),('sea',1,'bronze',1,5,.08),
     ('tabernacle',6,'linen',2,100,.4),('tabernacle',6,'linen',0,50,.4),('tabernacle',1,'yarn',0,10,.05),('tabernacle',0,'gold',2,30,.3),('tabernacle',0,'gold',1,10,.15),
     ('temple',3,'cedar',0,20,.01),('temple',3,'cedar',2,60,.01),('temple',3,'cedar',1,30,.01),('temple',6,'bronze',1,23,.03),('temple',4,'goldfeather',0,20,.05),
     # the feet of both cherubim reach from end to end of the mercy seat; their robes are as far apart where the ark stands in the tent and in the Temple; and the oxen under the sea there
     ('ark',6,'gold',0,2.5,.03),('ark',6,'goldcloth',0,2.195,.02),('tabernacle',5,'goldcloth',0,2.195,.02),('temple',5,'goldcloth',0,2.195,.02),('sea',0,'bronze',0,11.66,.02),('temple',7,'bronze',0,11.66,.02),('breastpiece',0,'fineyarn',0,.5,.01),('breastpiece',0,'fineyarn',2,.5,.01),
     # the Temple of God that Herod built, by Mishnah Middot 2-5: the front of the house 100 wide, within it 20 wide, 61 deep (40, the two curtains, 20) and 40 high;
     # the altar 32 square and 10 high, with its ramp 62 from end to end; the court 187 by 135 with walls of five; the women's court 135 square
     ('herod',1,'whitestone',0,100,.02),('herod',4,'gold',0,20,.02),('herod',4,'gold',2,61,.02),('herod',4,'gold',1,40,.1),('herod',5,'whitewash',0,62,.02),('herod',5,'whitewash',2,32,.02),('herod',5,'whitewash',1,10,.02),
     ('herod',6,'pavement',0,145,.02),('herod',6,'pavement',2,197,.02),('herod',7,'pavement',0,135,.02),('herod',7,'pavement',2,135,.02),
     # the tent in the middle of the camp is the same one
     ('camp',0,'linen',2,100,.4),('camp',0,'linen',0,50,.4),('camp',0,'gold',2,30,.3),('camp',0,'gold',1,10,.15)]
    M={}
    for k,step,mat,ax,cubits,off in WANT:
        if k not in M: M[k]=corners(os.path.join(sys.argv[2],k+'.msh'))[1]
        L=[x for x in M[k] if x[1] in(step if isinstance(step,tuple) else(step,)) and x[0]==mat and (x[2]!='near' or k=='noah')]; size=float(np.max([x[4][ax] for x in L])-np.min([x[3][ax] for x in L]))
        if abs(size-cubits*C)>off: err(k,mat,'measures',round(size,3),'m, but',cubits,'cubits are',round(cubits*C,3),'m')
    said.append(f'{len(WANT)} measurements of {len(M)} models against the Bible')
print('\n'.join(said)); print('\n'.join('WRONG: '+x for x in bad) if bad else 'all right'); sys.exit(bool(bad))
