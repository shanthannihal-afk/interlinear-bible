"""The signs on the banners of the tribes, as shapes for the models and for the app: signs.py FOLDER [picture.png]
FOLDER holds the silhouettes of animals and the olive from PhyloPic (all dedicated to the public domain, CC0 1.0), as NAME.svg:
  lion  https://images.phylopic.org/images/76a5e7ce-53fa-46ae-af9e-fabd8b863dcf  Margot Michaud
  wolf  https://images.phylopic.org/images/9f3d85eb-2731-4dcf-bf31-3253df2a7bd3  François-Louis Pelissier
  ox    https://images.phylopic.org/images/8a2d5863-cd6c-4158-a164-d62e789c2210
  wild  https://images.phylopic.org/images/938008ab-0501-4c4d-88c5-fee17189ead3  Tracy A. Heath
  hind  https://images.phylopic.org/images/61e74aaf-60f0-40a9-b9d4-44bef0b5b9f9
  snake https://images.phylopic.org/images/a1cd1814-e0b4-409c-af18-8cb2f841569c  Beth Reinke
  olive https://images.phylopic.org/images/be5ff6f2-c790-4e12-ad01-06a3a357835a  Mark Miller
The others are drawn here. Written to assets/three/signs.json: for each sign a list of shapes, each a list of rings
(inner rings are holes), each ring x, y, x, y … in thousandths of the banner's sign field, y downwards."""
import re,math,json,sys,os
from math import sin,cos,pi
H=os.path.dirname(os.path.abspath(__file__)); OUT=H+'/../../android-app/app/src/main/assets/three/signs.json'
def nums(s): return [float(x) for x in re.findall(r'[-+]?(?:\d*\.\d+|\d+\.?)(?:[eE][-+]?\d+)?',s)]
def path(d,n=6):
    """The rings of an SVG path of lines and curves."""
    out=[]; P=[]; x=y=sx=sy=0; last=None
    for c,a in re.findall(r'([MmLlHhVvCcSsZz])([^MmLlHhVvCcSsZz]*)',d):
        v=nums(a); r=c.islower(); C=c.upper()
        if C=='Z':
            if P: out.append(P); P=[]
            x,y=sx,sy; last=None; continue
        k=dict(M=2,L=2,H=1,V=1,C=6,S=4)[C]
        for i in range(0,len(v)-k+1,k):
            w=v[i:i+k]
            if C in 'ML':
                x,y=(x+w[0],y+w[1]) if r else w
                if C=='M' and i==0:
                    if P: out.append(P)
                    P=[]; sx,sy=x,y
                P.append((x,y)); last=None
            elif C in 'HV':
                if C=='H': x=x+w[0] if r else w[0]
                else: y=y+w[0] if r else w[0]
                P.append((x,y)); last=None
            else:
                q=[(w[j]+(x if r else 0),w[j+1]+(y if r else 0)) for j in range(0,k,2)]
                if C=='S': q=[(2*x-last[0],2*y-last[1]) if last else (x,y)]+q
                a0=(x,y); P=P or [a0]
                for t in range(1,n+1): t/=n; u=1-t; P.append(tuple(u**3*a0[j]+3*u*u*t*q[0][j]+3*u*t*t*q[1][j]+t**3*q[2][j] for j in (0,1)))
                x,y=q[2]; last=q[1]
    return out+([P] if P else [])
def simple(P,e):
    """The ring with only the points that matter (Douglas and Peucker)."""
    def go(a,b):
        (x0,y0),(x1,y1)=P[a],P[b]; L=math.hypot(x1-x0,y1-y0) or 1e-9; far,at=0,0
        for i in range(a+1,b):
            d=abs((P[i][0]-x0)*(y1-y0)-(P[i][1]-y0)*(x1-x0))/L if L>1e-6 else math.hypot(P[i][0]-x0,P[i][1]-y0)
            if d>far: far,at=d,i
        return go(a,at)[:-1]+go(at,b) if far>e else [P[a],P[b]]
    far=max(range(len(P)),key=lambda i:math.hypot(P[i][0]-P[0][0],P[i][1]-P[0][1])); P=P+[P[0]]; return go(0,far)[:-1]+go(far,len(P)-1)[:-1]
def fit(shapes,e=2.2,box=(1000,1000)):
    """Into the middle of the field, as large as it can be."""
    A=[p for s in shapes for r in s for p in r]; x0,x1=min(p[0] for p in A),max(p[0] for p in A); y0,y1=min(p[1] for p in A),max(p[1] for p in A); k=min(box[0]/(x1-x0),box[1]/(y1-y0)); dx,dy=(1000-k*(x1-x0))/2,(1000-k*(y1-y0))/2
    out=[]
    for s in shapes:
        R=[simple([((x-x0)*k+dx,(y-y0)*k+dy) for x,y in r],e) for r in s]; R=[r for r in R if len(r)>2 and abs(sum(a[0]*b[1]-b[0]*a[1] for a,b in zip(r,r[1:]+r[:1])))/2>120]; out.append([[round(c) for p in r for c in p] for r in R])
    return out
def svg(name,flip=False,change=None):
    s=open(f'{sys.argv[1]}/{name}.svg',encoding='utf-8').read(); L=[r for d in re.findall(r'<path[^>]*?\sd="([^"]+)"',s,re.S) for r in path(d)]
    if re.search(r'scale\([\d.]+[, ]+-',s): L=[[(x,-y) for x,y in r] for r in L]
    x0=min(p[0] for r in L for p in r); w=max(p[0] for r in L for p in r)-x0; y0=min(p[1] for r in L for p in r); L=[[((x-x0)/w,(y-y0)/w) for x,y in r] for r in L]
    if change: L=[[change(*p) for p in r] for r in L]
    if flip: L=[[(1-x,y) for x,y in r] for r in L]
    return [L]
oval=lambda x,y,a,b,t=0.,n=24: [(x+a*cos(k)*cos(t)-b*sin(k)*sin(t),y+a*cos(k)*sin(t)+b*sin(k)*cos(t)) for k in (2*pi*i/n for i in range(n))]
rect=lambda x0,y0,x1,y1: [(x0,y0),(x1,y0),(x1,y1),(x0,y1)]
def leaf(x,y,l,w,t,n=9):
    """A leaf from its stalk at x, y, l long, leaning t from upright."""
    side=lambda s:[(s*w*sin(pi*(i/n)**.8),-l*i/n) for i in range(n+1)]; return [(x+a*cos(t)-b*sin(t),y+a*sin(t)+b*cos(t)) for a,b in side(1)+side(-1)[-2:0:-1]]
def thick(P,w):
    """A line P as wide as w says at each point, from 0 to 1."""
    L=[]; R=[]
    for i,(x,y) in enumerate(P):
        a,b=P[max(0,i-1)],P[min(len(P)-1,i+1)]; d=math.hypot(b[0]-a[0],b[1]-a[1]); nx,ny=-(b[1]-a[1])/d,(b[0]-a[0])/d; k=w(i/(len(P)-1)); L.append((x+nx*k,y+ny*k)); R.append((x-nx*k,y-ny*k))
    return L+R[::-1]
def mandrake():
    root=lambda s:thick([(s*(4+46*(i/12)**1.3+10*sin(i*.9)),i*17) for i in range(13)],lambda t:(30-27*t)*(1-.15*sin(t*9)))
    return [[root(1)],[root(-1)],[oval(0,-4,36,30)]]+[[leaf(26*sin(k*.5),-22-10*cos(k*.5),196-20*abs(k),24,k*.5)] for k in range(-3,4)]+[[oval(s*x,y,19,20)] for s,x,y in ((1,128,-14),(-1,128,-14),(1,96,34),(-1,96,34))]+[[thick([(s*20,4),(s*70,-4),(s*118,-12)],lambda t:5)] for s in (1,-1)]
def city():
    def wall(x0,x1,top,foot,n): w=(x1-x0)/(2*n-1); P=[(x0,foot)]; [P.extend([(x0+2*i*w,top),(x0+(2*i+1)*w,top)]+([(x0+(2*i+1)*w,top+26),(x0+(2*i+2)*w,top+26)] if i<n-1 else [])) for i in range(n)]; return P+[(x1,foot)]
    arch=[(-38,300),(-38,214)]+[(-38*cos(a),214-38*sin(a)) for a in (pi*i/10 for i in range(11))]+[(38,300)]; 
    return [[wall(-250,-96,150,300,4)],[wall(96,250,150,300,4)],[wall(-96,96,60,300,4),arch],[wall(-215,-150,96,176,2)],[wall(150,215,96,176,2)]]
def sky():
    rays=[[[(150*cos(a-.09)-110,150*sin(a-.09)),(218*cos(a)-110,218*sin(a)),(150*cos(a+.09)-110,150*sin(a+.09))]] for a in (2*pi*i/16 for i in range(16))]
    # the moon: an outer bow, and an inner one round another middle that goes back to its beginning
    R=138; A=[(R*cos(a),R*sin(a)) for a in (radians(48+i*264/30) for i in range(31))]; d=74; r=math.hypot(A[0][0]-d,A[0][1]); f=math.atan2(A[0][1],A[0][0]-d); inner=[(d+r*cos(a),r*sin(a)) for a in (-f-(2*pi-2*f)*i/24 for i in range(1,24))]
    return [[oval(-110,0,128,128,0,40)]]+rays+[[[(x+265,y+24) for x,y in A+inner]]]
radians=math.radians
def ship():
    hull=[(-300,120),(-318,40),(-352,-6),(-330,-22),(-286,22),(-262,70),(220,70),(262,20),(306,-42),(336,-30),(300,48),(262,140),(200,186),(-210,186)]
    sail=[(-150,-250),(160,-250)]+[(160+34*sin(pi*i/10),-250+250*i/10) for i in range(1,10)]+[(160,0),(-150,0)]+[(-150+34*sin(pi*i/10),-250*i/10) for i in range(1,10)]
    return [[hull]+[oval(x,122,13,13,0,14) for x in range(-200,221,70)],[rect(-6,-330,6,70)],[sail]]+[[rect(-172,-266,182,-250)]]+[[thick([(x,150),(x-44,268)],lambda t:7+9*(t>.7))] for x in range(-180,221,80)]
def tents():
    t=lambda x,y,w,h:[[(x-w,y),(x-w*.5,y-h*.62),(x,y-h),(x+w*.5,y-h*.62),(x+w,y)],[(x-w*.17,y),(x,y-h*.62),(x+w*.17,y)]]; pole=lambda x,y,h:[rect(x-5,y-h-26,x+5,y-h+8)]
    return [t(-190,0,170,190),pole(-190,0,190),t(190,0,170,190),pole(190,0,190),t(0,150,230,262),pole(0,150,262)]
def breast():
    out=[[rect(0,0,400,400),rect(30,30,370,370)]]; X=[92,200,308]; Y=[76,159,241,324]
    return out+[[oval(x,y,38,29,0,20)] for y in Y for x in X]+[[thick([(x,2),(x+s*36,-70),(x+s*92,-150)],lambda t:11)] for x,s in ((24,-1),(376,1))]+[[oval(x,-168,34,24)] for x in (-78,478)]
def udderless(x,y): return x,(min(y,.405) if .17<x<.34 and .36<y<.50 and not x<.185 else y)
if __name__=='__main__':
    SIGNS=dict(lion=fit(svg('lion')),wolf=fit(svg('wolf',flip=True)),ox=fit(svg('ox',change=udderless)),wild=fit(svg('wild',flip=True)),hind=fit(svg('hind')),snake=fit(svg('snake')),olive=fit(svg('olive'),1.6),
        mandrake=fit(mandrake()),city=fit(city()),sky=fit(sky()),ship=fit(ship()),tents=fit(tents()),breast=fit(breast()))
    open(OUT,'w',encoding='utf-8',newline='\n').write('{'+',\n'.join(json.dumps(k)+':'+json.dumps(v,separators=(',',':')) for k,v in SIGNS.items())+'}\n'); print(os.path.getsize(OUT),'bytes',{k:sum(len(r)//2 for s in v for r in s) for k,v in SIGNS.items()})
    if len(sys.argv)>2:
        from PIL import Image,ImageDraw,ImageChops
        W=Image.new('L',(300*5,300*3),255)
        for i,(k,v) in enumerate(SIGNS.items()):
            im=Image.new('L',(300,300),255)
            for s in v:
                m=Image.new('L',(300,300),0)
                for r in s: q=Image.new('L',(300,300),0); ImageDraw.Draw(q).polygon([(20+r[j]*.26,20+r[j+1]*.26) for j in range(0,len(r),2)],fill=255); m=ImageChops.difference(m,q)
                im=ImageChops.subtract(im,m)
            W.paste(im,(300*(i%5),300*(i//5)))
        W.save(sys.argv[2])
