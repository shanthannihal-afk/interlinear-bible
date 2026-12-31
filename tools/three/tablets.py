# The two tablets of the covenant, Exodus 31:18, 32:15-16, 34:1, 34:28: written on both sides. The words are those of Exodus 20:2-17, in the letters of Old Hebrew.
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import json
new(); W,H,T=.31,.45,.055; ten=json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'texts.json'),encoding='utf-8'))['ten']
words=' · '.join(ten).split(' '); N=sum(len(w)+.55 for w in words); parts=[[]]; n=0
for w in words:
    if n>N/4 and len(parts)<4: parts.append([]); n=0
    parts[-1].append(w); n+=len(w)+.55
def lines(ws,rows):
    tot=sum(len(w)+.55 for w in ws); out=[[]]; n=0
    for w in ws:
        if n+len(w)*.5>tot/rows*len(out) and len(out)<rows: out.append([])
        out[-1].append(w); n+=len(w)+.55
    return [' '.join(l) for l in out]
def slab(seed):
    n=7; out=[]; o=box(W,T,H,(0,0,0),.012,4,'limestone'); fine(o,3); fine(o,1); rough(o,.0016,.045,seed); return rough(o,.0006,.010,seed+3)
for i,s in enumerate((-1,1)):
    M=Matrix.Translation((s*.185,0,0))@Matrix.Rotation(-s*radians(13),4,'Z')@Matrix.Rotation(radians(-7),4,'X')
    put(step=0); o=slab(i+1); o.data.transform(M)
    for face in(0,1):
        put(step=1); L=lines(parts[(1-i)*2+face],16); q=[]      # the first tablet stands on the right, as Hebrew is read
        for k,l in enumerate(L):
            z=H-.045-k*(H-.085)/15; q.append(write(l,.0152,lambda x,y:Vector((x,-T/2-.0011,z+y)),W-.046,'cutink',.12))
        o=join(q); o.data.transform(M@Matrix.Rotation(pi*face,4,'Z'))
save('tablets')
