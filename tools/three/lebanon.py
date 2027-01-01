"""The House of the Forest of Lebanon, 1 Kings 7:2-5; 10:16-17, 21: a hundred cubits long, fifty wide and thirty high; four rows of cedar pillars, forty-five beams,
fifteen in a row, three rows of windows facing each other, doorways with square frames, and five hundred shields of gold. The near wall is cut low to look in."""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from masonry import *
new(); random.seed(7); R_=random.Random(7); C=CUBIT; X,Y,H=50*C,25*C,30*C; T=1.35; G=.35; LOW=1.7
# ---- 0: walls of cut stone, with three rows of windows and doorways with square frames
put(step=0,mat='limestone',rise=True); box(2*X+1.6,2*Y+1.6,G-.02,(0,0,0),.06,2,'limestone'); FL=Stones('whitestone',3,4,.008,(1.5,1.5,.08),.015); m,r=int((2*X-2*T)/1.5),int((2*Y-2*T)/1.5)
for i in range(m):
    for j in range(r): FL.at(Matrix.Translation((-X+T+(2*X-2*T)*(i+.5)/m,-Y+T+(2*Y-2*T)*(j+.5)/r,G-.03))@Matrix.Diagonal(((2*X-2*T)/m/1.5*.992,(2*Y-2*T)/r/1.5*.992,1,1)))
FL.lay(); S=Stones('limestone',5,5,.018,(1.9,T,.75),.035); TI=[6.0,8.25,10.5]; WH=1.5
wins=lambda L,n:[(L*(i+.5)/n-.62,L*(i+.5)/n+.62,z,z+WH) for i in range(n) for z in TI]
ashlar(S,turned(-X,Y-T/2,0,G),2*X,H,wins(2*X,14)); ashlar(S,turned(-X,-Y+T/2,0,G),2*X,LOW,[(2*X*.25-1.4,2*X*.25+1.4,0,9),(2*X*.75-1.4,2*X*.75+1.4,0,9)])
DW=[(Y-T-1.5,Y-T+1.5,0,5.25)]
ashlar(S,turned(-X+T/2,-Y+T,pi/2,G),2*Y-2*T,H,DW); ashlar(S,turned(X-T/2,-Y+T,pi/2,G),2*Y-2*T,H,DW); S.lay()
def frame(w,h,t,d,M):                                                                # a square frame of cedar
    for o in(box(t,d,h+t,(-w/2-t/2,0,0),.03,2,'cedar'),box(t,d,h+t,(w/2+t/2,0,0),.03,2,'cedar'),box(w+.02,d,t,(0,0,h),.03,2,'cedar')): o.data.transform(M)
for s in(-1,1): frame(2.5,5.0,.25,T+.25,turned(s*(X-T/2),0,pi/2,G))
fr=join([box(.13,T+.06,WH,(s*.56,0,0),.015,1,'cedar') for s in(-1,1)]+[box(1.25,T+.06,.13,(0,0,z),.015,1,'cedar') for z in(0,WH-.13)]+[box(.05,.10,WH,(x,0,0),0,1,'cedar') for x in(-.22,0,.22)]+[box(1.1,.10,.05,(0,0,z),0,1,'cedar') for z in(.5,1.0)])
again(fr,[Matrix.Translation((-X+(a+b)/2,Y-T/2,G+z)) for a,b,z,_ in wins(2*X,14)])
# ---- 1: four rows of cedar pillars
put(step=1,mat='cedar',rise=True); XS=[-X+T+1.35+i*(2*X-2*T-2.7)/14 for i in range(15)]; YS=[-Y+T+1.55+k*(2*Y-2*T-3.1)/3 for k in range(4)]; PH=H-1.7
pl=join([lathe([(0,0),(.66,0),(.66,.22),(.55,.30),(.50,.34),(0,.34)],24,mat='cedar',n=0)]+[lathe([(.47,.34),(.45,1.2),(.42,PH*.5),(.37,PH-1.15),(.41,PH-1.10),(.41,PH-.98),(.37,PH-.94),(.45,PH-.60),(.68,PH-.34),(.70,PH-.26),(0,PH-.26)],24,mat='cedar',n=0,sharp=30),box(1.45,1.45,.27,(0,0,PH-.27),.03,1,'cedar')]); again(pl,[Matrix.Translation((x,y,G)) for x in XS for y in YS])
for y in YS: bar([(XS[0]-1.2,y,G+PH+.24),(0,y,G+PH+.24),(XS[-1]+1.2,y,G+PH+.24)],.55,.48,'cedar')
# ---- 2: forty-five beams, fifteen in a row
put(step=2,mat='wood',rise=True); w=YS[1]-YS[0]; bm_=box(.50,w-.06,.55,(0,0,0),.04,2,'wood'); again(bm_,[Matrix.Translation((x,(YS[k]+YS[k+1])/2,G+PH+.48)) for k in range(3) for x in XS])
# ---- 3: the roof of cedar, left open in front to look in
put(step=3,mat='cedar',rise=True); ZR=G+PH+1.03; n=46; d=(2*X-.3)/n; yb=YS[1]+.3
pk=box(d-.03,Y-yb,.14,(0,(Y+yb)/2-.0,0),.01,1,'cedar'); again(pk,[Matrix.Translation((-X+.15+d*(i+.5),0,ZR)) for i in range(n)])
for s in(-1,1): box(.55,2*Y-.2,.55,(s*(X-.35),0,ZR+.13),.04,1,'limestone') if 0 else None
box(2*X,.60,.62,(0,Y-.32,ZR+.13),.04,1,'limestone')
# ---- 4: two hundred large shields and three hundred small shields of gold
put(step=4,mat='gold',rise=False)
def shield(w,h,k):
    f=lambda u,v:(lambda x,z:Vector((x*w/2*(1-.10*abs(z)**4),-.11*k*(1-x*x)-.02,z*h/2*(1-.12*abs(x)**4))))(2*u-1,2*v-1); o=cloth(f,5,6,0,'gold'); E=[f(0,i/5) for i in range(5)]+[f(i/4,1) for i in range(4)]+[f(1,1-i/5) for i in range(5)]+[f(1-i/4,0) for i in range(4)]; return join([o,tube(E,.030*k,4,'gold',closed=True),lathe([(0,.10*k),(.07*k,.085*k),(.13*k,.03*k),(.15*k,0)],12,mat='gold',n=2)]) if 0 else join([o,tube(E,.030*k,4,'gold',closed=True)])
big=shield(.62,1.18,1.); PB=[]
for z in(2.1,3.6): PB+=[Matrix.Translation((-X+T+.55+i*(2*X-2*T-1.1)/49,Y-T-.06,G+z)) for i in range(50)]
for s in(-1,1): PB+=[turned(s*(X-T-.06),y,-s*pi/2,G+z) for z in(6.4,7.9,9.4) for y in[-Y+T+.8+j*(2*Y-2*T-1.6)/16 for j in range(17)]][:50]
again(big,PB); sm=shield(.48,.48,.8); PS=[]
for x in XS:
    for y in YS: PS+=[Matrix.Translation((x,y,G+z))@Matrix.Rotation(a,4,'Z')@Matrix.Translation((0,-.47,0)) for z,a in((3.0,0),(3.0,pi/2),(3.0,-pi/2),(4.0,0),(4.0,pi/2))]
again(sm,PS); print('SHIELDS',len(PB),len(PS)); save('lebanon')
