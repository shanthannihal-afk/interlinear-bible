"""Makes the photo tiles that the materials wear: tiles.py PHOTOS_DIR OUT_DIR [name ...]

PHOTOS_DIR holds NAME-c.jpg (colour), NAME-n.jpg (normals, y up) and NAME-r.jpg (roughness). OUT_DIR gets
one KEY.webp for each tile, 1024 x 2048: the colour above; below it, in red and green the slope of the surface,
in blue how much rougher or smoother than usual it is. photos.json here keeps the mean colour of each,
which pack.py writes into the models, so that a tile can take any tint. Sources: photos.json."""
import sys,os,json
import numpy as np
from PIL import Image
HERE=os.path.dirname(os.path.abspath(__file__)); N=1024
# key: source, quarter turns, grey, quality
T=dict(gold=('Metal048C',0,1,82),bronze=('Metal007',0,1,82),iron=('Metal062C',0,1,80),wood=('Wood049',1,0,82),cedar=('Wood026',1,0,82),timber=('Wood060',1,0,80),bark=('Bark012',0,0,74),
  linen=('rough_linen',0,1,78),wool=('caban',0,1,78),goathair=('Fabric030',0,1,76),leather=('brown_leather',0,1,80),stone=('sandstone_cracks',0,0,78),limestone=('Travertine009',0,0,82),darkstone=('Rock020',0,0,76),marble=('Marble012',0,1,82),
  alabaster=('Travertine003',0,0,84),clay=('Clay002',0,1,82),plaster=('clay_plaster',0,1,80),bread=('Ground026',0,0,76),earth=('Ground025',0,0,72),straw=('thatch_roof_angled',0,1,72),
  flaws=('Ice003',0,1,84),shards=('Ice004',0,1,84),garden=('Ice002',0,1,84),onyx=('Onyx013',0,0,84),agate=('Onyx005',0,0,84),sardonyx=('Onyx010',0,0,84))
# Photos of real stones from Wikimedia Commons, in PHOTOS_DIR/../stones: the part that is used (left, top, right, bottom) and the quality.
# Their edges are blended so that they repeat; their light is evened out. Makers and licences: photos.json.
ST=dict(lapis=((300,60,780,540),86),turquoise=((30,560,330,860),84),jasper=((120,180,860,920),84),carnelian=((280,250,620,590),84),amethyst=((300,420,740,860),84),emerald=((585,330,905,650),86),peridot=((170,230,650,710),84),chrysoprase=((300,110,800,610),82),amber=((230,900,550,1220),84),chalcedony=((140,480,460,800),84))
FROM=dict(carnelian='carnelian3')
def seamless(im):
    from PIL import ImageFilter
    im=im.resize((N,N),Image.LANCZOS); a=np.asarray(im,np.float32)/255; low=np.asarray(im.filter(ImageFilter.GaussianBlur(N/5)),np.float32)/255; m=a.reshape(-1,3).mean(0); a=np.clip(a/np.maximum(low,.02)*m,0,1)
    b=np.roll(a,(N//2,N//2),(0,1)); t=np.abs(np.linspace(-1,1,N)); e=np.clip((1-t)/.45,0,1); e=e*e*(3-2*e); w=np.minimum.outer(e,e)[...,None]          # the middle of one over the edges of the other
    m=a.reshape(-1,3).mean(0); return np.clip(m+((a-m)*w+(b-m)*(1-w))/np.sqrt(w*w+(1-w)**2),0,1)
def stone(src,out,key):
    box,q=ST[key]; a=seamless(Image.open(f'{src}/../stones/{FROM.get(key,key)}.jpg').convert('RGB').crop(box)); half=np.full((N,N,3),.5,np.float32)
    Image.fromarray((np.concatenate([a,half])*255+.5).astype(np.uint8)).save(f'{out}/{key}.webp',quality=q,method=6); return [round(float(x),5) for x in (a.reshape(-1,3)**2.2).mean(0)]
def load(d,n,k,mode='RGB'):
    p=f'{d}/{n}-{k}.jpg'; return Image.open(p).convert(mode).resize((N,N),Image.LANCZOS) if os.path.exists(p) else None
def make(src,out,key):
    n,turn,grey,q=T[key]; c=load(src,n,'c'); nm=load(src,n,'n'); r=load(src,n,'r','L')
    a=np.asarray(c,np.float32)/255; lin=a**2.2
    if grey: g=(lin@np.array([.3,.6,.1],np.float32)); g=g/g.mean()*.35; lin=np.repeat(np.clip(g,0,1)[...,None],3,2)
    s=np.asarray(nm,np.float32)/127.5-1 if nm else np.dstack([np.zeros((N,N)),np.zeros((N,N)),np.ones((N,N))]); z=np.maximum(s[...,2],.25); sx,sy=-s[...,0]/z,s[...,1]/z       # slopes to the right and down the picture
    for _ in range(turn): lin=np.rot90(lin,1,(0,1)); sx,sy=np.rot90(sy),-np.rot90(sx)
    ro=np.asarray(r,np.float32)/255 if r else np.full((N,N),.5,np.float32); 
    for _ in range(turn): ro=np.rot90(ro)
    low=np.dstack([np.clip(sx*.5+.5,0,1),np.clip(sy*.5+.5,0,1),np.clip(ro-ro.mean()+.5,0,1)]); top=np.clip(lin,0,1)**(1/2.2)
    Image.fromarray((np.concatenate([top,low])*255+.5).astype(np.uint8)).save(f'{out}/{key}.webp',quality=q,method=6); return [round(float(x),5) for x in lin.reshape(-1,3).mean(0)]
if __name__=='__main__':
    from concurrent.futures import ThreadPoolExecutor
    src,out=sys.argv[1:3]; P=HERE+'/photos.json'; J=json.load(open(P,encoding='utf-8')) if os.path.exists(P) else {}
    for k,v in J.items():
        if v.get('turn') is not None: T[k]=(v['source'],v['turn'],v['grey'],v['quality'])
    keys=sys.argv[3:] or list(T)+list(ST); C=json.load(open(src+'/../stones/credits.json',encoding='utf-8'))
    with ThreadPoolExecutor(3) as ex: M=list(ex.map(lambda k:(stone if k in ST else make)(src,out,k),keys))
    for k,m in zip(keys,M):
        if k in ST: c=C[FROM.get(k,k)]; v=dict(source=c['title'],by=c['by'].split(' --')[0].split(' from ')[0],licence=c['lic'],page=c['page'])
        else: n,t,g,q=T[k]; v=dict(source=n,turn=t,grey=g,quality=q,by='ambientCG' if n[0].isupper() else 'Poly Haven',licence='CC0',page='https://ambientcg.com/a/'+n if n[0].isupper() else 'https://polyhaven.com/a/'+n)
        J[k]=dict(v,mean=m,size=os.path.getsize(f'{out}/{k}.webp'))
    json.dump(J,open(P,'w',encoding='utf-8',newline='\n'),ensure_ascii=False,indent=1); print({k:J[k]['size']//1024 for k in keys},'KB; all',sum(v['size'] for v in J.values())//1024)
