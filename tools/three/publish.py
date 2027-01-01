"""Gets the finished models ready for a release: publish.py BUILD OUT

Copies every object that assets/three/objects.json lists, the person, and the photos they wear from BUILD
(models NAME.msh.br, photos photos/NAME.webp) to OUT, and writes their sizes, checksums and photos into
objects.json. The files in OUT are then uploaded to the release that its "base" names."""
import sys,os,json,hashlib,shutil,struct
A=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../android-app/app/src/main/assets/three/objects.json'); build,out=sys.argv[1:3]; os.makedirs(out,exist_ok=True)
J=json.load(open(A,encoding='utf-8')); used=set()
def note(o,path):
    b=open(path,'rb').read(); o['size']=len(b); o['sha256']=hashlib.sha256(b).hexdigest(); shutil.copy(path,out)
for o in J['objects']+[J['person']]:
    k=o['key']; b=open(f'{build}/{k}.msh','rb').read(); n=struct.unpack('<I',b[4:8])[0]; o['photos']=sorted({v[0] for v in json.loads(b[8:8+n])['photos'].values()}|({'tribes'} if 'judah' in o.get('marks',()) else set())); used|=set(o['photos']); note(o,f'{build}/{k}.msh.br')
J['photos']={k:{} for k in sorted(used)}
for k,o in J['photos'].items(): note(o,f'{build}/photos/{k}.webp')
dump=lambda x:json.dumps(x,ensure_ascii=False,separators=(',',':'))
with open(A,'w',encoding='utf-8',newline='\n') as f: f.write('{"base":'+dump(J['base'])+',\n"person":'+dump(J['person'])+',\n"photos":{\n'+',\n'.join(dump(k)+':'+dump(v) for k,v in J['photos'].items())+'},\n"objects":[\n'+',\n'.join(dump(o) for o in J['objects'])+'\n]}\n')
print(len(J['objects']),'objects,',len(used),'photos,',round(sum(o['size'] for o in [*J['objects'],J['person'],*J['photos'].values()])/1e6,1),'MB in all')
