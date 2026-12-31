"""cards_webp.py OUT_DIR [quality]  - puts the rendered card pictures into the app: assets/cards/KEY.webp"""
import sys,os,glob
from PIL import Image
A=os.path.dirname(os.path.abspath(__file__))+'/../../android-app/app/src/main/assets/cards/'; os.makedirs(A,exist_ok=True); q=int(sys.argv[2]) if len(sys.argv)>2 else 74; n=0
for f in sorted(glob.glob(sys.argv[1]+'/*.png')): p=A+os.path.basename(f)[:-3]+'webp'; Image.open(f).convert('RGB').save(p,'WEBP',quality=q,method=6); n+=os.path.getsize(p); print(os.path.basename(p),os.path.getsize(p))
print(n,'bytes')
