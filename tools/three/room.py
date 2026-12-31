"""Makes the light of the room that shines on the models (and mirrors in their metal): room.py -- out.png

Six pictures under each other of everything around (256 x 128, y up), each more blurred, for rougher
and rougher surfaces (0, .2, .4, .6, .8, 1). Light c is stored as the square root of c / (1 + c)."""
import bpy,sys,numpy as np
W,H=256,128; R=(0,.2,.4,.6,.8,1)
def dirs(w,h):
    u,v=np.meshgrid((np.arange(w)+.5)/w*2*np.pi-np.pi,(.5-(np.arange(h)+.5)/h)*np.pi); return np.stack([np.sin(u)*np.cos(v),np.sin(v),np.cos(u)*np.cos(v)],-1)
soft=lambda a,b,x: (lambda t:t*t*(3-2*t))(np.clip((x-a)/(b-a),0,1))
def lamp(D,to,w,h,c,edge=.05):
    """A soft box of light w by h wide (as seen from the middle), its centre in the direction to."""
    f=np.array(to,float); f/=np.linalg.norm(f); s=np.cross([0,1,0],f); s/=np.linalg.norm(s); u=np.cross(f,s); z=D@f; x=D@s/np.maximum(z,1e-3); y=D@u/np.maximum(z,1e-3)
    return (soft(w+edge,w-edge,np.abs(x))*soft(h+edge,h-edge,np.abs(y))*(z>0))[...,None]*np.array(c,float)
def room(D):
    y=D[...,1:2]; wall=np.array([.50,.44,.36]); floor=np.array([.46,.40,.32]); top=np.array([.78,.74,.68])
    c=wall*(.34+.42*soft(-.25,.55,y)); c=np.where(y<0,floor*(.62+.42*soft(0,-.7,y)),c); c=c+(top-c)*soft(.55,.95,y)*.8
    c=c*(1-.55*np.exp(-((y+.02)/.085)**2))                                       # a dark band at the horizon gives metal its shape
    c=c+lamp(D,(-1.0,.95,1.0),.62,.42,(5.2,4.8,4.2))+lamp(D,(1.25,.42,.55),.20,.85,(2.6,2.7,3.0))+lamp(D,(.15,1.0,-.35),.9,.35,(1.7,1.65,1.55))+lamp(D,(-1.2,.25,-.6),.18,.7,(1.6,1.45,1.2))+lamp(D,(.35,.25,1.3),.10,.55,(1.1,1.05,1.0),.08)
    return c
src=dirs(192,96); L=room(src).reshape(-1,3); S=src.reshape(-1,3); area=np.sqrt(np.maximum(0,1-S[:,1]**2)); out=[]
for r in R:
    if r==0: out.append(room(dirs(W,H))); continue
    small=dirs(128,64) if r<.35 else dirs(64,32); D=small.reshape(-1,3); a2=max(1e-3,r**4); res=[]
    for k in range(0,len(D),256):
        nl=D[k:k+256]@S.T; nh2=(1+nl)/2; d=a2/((nh2*(a2-1)+1)**2)*np.maximum(nl,0)*area; res.append(d@L/d.sum(1,keepdims=True))
    e=np.concatenate(res).reshape(*small.shape); h,w=e.shape[:2]; x=(np.arange(W)+.5)/W*w-.5; y=np.clip((np.arange(H)+.5)/H*h-.5,0,h-1); x0=np.floor(x).astype(int); fx=(x-x0)[None,:,None]; y0=np.minimum(y.astype(int),h-2); fy=(y-y0)[:,None,None]
    g=lambda j,i:e[j][:,i%w]; out.append((g(y0,x0)*(1-fx)+g(y0,x0+1)*fx)*(1-fy)+(g(y0+1,x0)*(1-fx)+g(y0+1,x0+1)*fx)*fy)
c=np.concatenate(out); c=np.sqrt(c/(1+c)); im=bpy.data.images.new('room',W,H*len(R)); im.colorspace_settings.name='Non-Color'; p=np.ones((H*len(R),W,4),np.float32); p[...,:3]=c[::-1]; im.pixels.foreach_set(p.ravel()); im.filepath_raw=sys.argv[-1]; im.file_format='PNG'; im.save(); print('ROOM',c.max())
