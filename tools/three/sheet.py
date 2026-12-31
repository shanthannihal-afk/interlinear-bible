"""python sheet.py out.jpg "ark yaw=28;ark opened=1 pitch=40" [size=700] [cols=2]  - draws packed models on the emulator

Uses the debug app's SheetActivity, the shaders in the project and the models in THREE_BUILD."""
import subprocess,os,sys,time
sys.stdout.reconfigure(encoding='utf-8',errors='replace')
from PIL import Image,ImageDraw
ADB=os.path.expandvars(r'%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe'); PKG='org.hebrewgreekbible.app'; D=f'/sdcard/Android/data/{PKG}/files'; HERE=os.path.dirname(os.path.abspath(__file__)); A=HERE+'/../../android-app/app/src/main/assets/three/'; B=os.environ['THREE_BUILD']+'/'
def adb(*a,t=60): return subprocess.run([ADB,'-s',os.environ.get('SHEET_DEVICE','emulator-5556'),*a],capture_output=True,timeout=t).stdout.decode('utf-8','replace')
def push(names):
    adb('shell','mkdir','-p',D); L=[A+f for f in os.listdir(A) if f.split('.')[0]=='room' or not f.endswith('.webp')]+[B+n+'.msh.br' for n in names]+[B+'photos/'+f for f in os.listdir(B+'photos')]; adb('push',*L,D+'/')
def draw(key,tag='',size=700,turns=1,**kw):
    adb('logcat','-c'); a=['shell','am','start','-W','-n',f'{PKG}/org.openinterlinear.bible.three.SheetActivity','--ei','size',str(size),'--ei','turns',str(turns),'--es','keys',key]
    if tag: a+=['--es','tag',tag]
    for k,v in kw.items(): a+=['--ef',k,str(v)]
    adb(*a)
    for _ in range(140):
        l=adb('logcat','-d','-v','raw','-s','Sheet:*','AndroidRuntime:E')
        if 'done' in l or 'failed' in l or 'FATAL' in l: break
        time.sleep(.3)
    print('\n'.join(x for x in l.splitlines() if x and '-----' not in x and x!='done')[-1800:])
if __name__=='__main__':
    kw=dict(x.split('=') for x in sys.argv[3:]); size=int(kw.pop('size',700)); cols=int(kw.pop('cols',2)); L=[x.split() for x in sys.argv[2].split(';')]; push({x[0] for x in L}); rows=(len(L)+cols-1)//cols; W=Image.new('RGB',(cols*size,rows*size),'white')
    for i,(k,*o) in enumerate(L):
        draw(k,f'_{i}',size,**kw,**dict(x.split('=') for x in o)); adb('pull',f'{D}/{k}_{i}.png',B+'_s.png'); W.paste(Image.open(B+'_s.png').convert('RGB'),((i%cols)*size,(i//cols)*size))
    W.save(sys.argv[1],quality=90)
