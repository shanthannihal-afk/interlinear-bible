"""Measures packed models: measure.py BUILD ark [temple ...] -> for every part its corners in metres (y up), so that they can be compared with the Bible's cubits.

Reads the packed file itself, the same bytes that the app draws.
"""
import json,os,struct,sys
import numpy as np
def load(path):
    b=open(path,'rb').read(); assert b[:4]==b'MSH2'; n=struct.unpack('<I',b[4:8])[0]; return json.loads(b[8:8+n]),b[8+n:]
def corners(path):
    """Every placement of every chunk: material, step, part, low corner, high corner."""
    h,d=load(path); P=sum(c['points'] for c in h['chunks']); q=h['step']; X=[]
    for k in range(3):
        a=np.frombuffer(d,np.uint8,P,2*k*P).astype(np.int64)|np.frombuffer(d,np.uint8,P,(2*k+1)*P).astype(np.int64)<<8
        X.append(np.cumsum((a>>1)^-(a&1))&0xffff)
    X=np.stack(X,1)*q; at=0; out=[]
    for c in h['chunks']:
        p=X[at:at+c['points']]+np.array(c['low']); at+=c['points']
        for i in range(0,len(c['at']),12):
            M=np.array(c['at'][i:i+12]).reshape(3,4); w=p@M[:,:3].T+M[:,3]; out.append((c['mat'],c['each'][i//12] if 'each' in c else c['step'],c['part'],w.min(0),w.max(0)))
    return h,out
if __name__=='__main__':
    for name in sys.argv[2:]:
        h,L=corners(os.path.join(sys.argv[1],name+'.msh')); lo=np.min([x[3] for x in L],0); hi=np.max([x[4] for x in L],0)
        print(f"== {name}: whole {np.round(hi-lo,3)} header {np.round(np.array(h['high'])-h['low'],3)} steps {h['steps']}"); G={}
        for m,s,p,a,b in L: g=G.setdefault((s,p,m),[a,b,0]); g[0]=np.minimum(g[0],a); g[1]=np.maximum(g[1],b); g[2]+=1
        for (s,p,m),(a,b,n) in sorted(G.items(),key=lambda x:(x[0][0],str(x[0][1]),x[0][2])): print(f"  step {s} part {p} {m} x{n}: size {np.round(b-a,3)} from {np.round(a,2)}")
