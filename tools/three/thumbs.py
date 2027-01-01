"""Draws the small pictures of the list, assets/three/KEY.webp: thumbs.py [key ...]  (all of them without a name)

Uses sheet.py, so the emulator with the debug app and THREE_BUILD are needed."""
import sys,json,io,os
import sheet
from PIL import Image
L=json.load(open(sheet.A+'objects.json',encoding='utf-8'))['objects']; want=sys.argv[1:] or [o['key'] for o in L]; SIZE=192
ZOOM=dict(bronzealtar=.95,pillars=.98,ogbed=1.1,elijah=1.15,joseph=1.02,passover=1.0,booth=1.0,tent=.92,well=1.0,net=1.2,olivepress=1.1,tassels=.93,highpriest=1.02,spear=1.0,gifts=1.08,basin=1.08,potter=1.06,manna=1.02,mill=1.02,plough=1.02,trumpets=1.1,basket=1.2,chest=1.12,scales=1.15,noah=1.05,boat=1.25,shofar=1.25,sling=1.25,tabernacle=1.35,scroll=1.05,ark=1.25,altar=1.3,serpent=1.0,cross=1.0,lampstand=1.12,lyre=1.15,oillamp=1.05,coins=1.0,thorns=1.1,laver=1.2,alabaster=1.1,manger=1.4,camp=1.45,march=1.35,goliath=1.0,throne=1.6,stands=1.02,cherubim=1.08,veil=1.08,armour=1.0,house=1.2,bethesda=1.1,siloam=1.08,tunnel=1.02,upperroom=1.1,lebanon=1.05,ship=1.2,newjerusalem=1.15,ezekiel=1.1); VIEW=dict(tabernacle='opened=1',tomb='',temple='')
sheet.push(set(want)); n=0
for o in L:
    k=o['key']
    if k not in want: continue
    sheet.draw(k,'_t',480,yaw=o['yaw'],pitch=o['pitch'],zoom=ZOOM.get(k,1.4 if o['group']=='gems' else 1.3),**dict(x.split('=') for x in VIEW.get(k,'').split())); sheet.adb('pull',f'{sheet.D}/{k}_t.png',sheet.B+'_t.png')
    im=Image.open(sheet.B+'_t.png').convert('RGB').resize((SIZE,SIZE),Image.LANCZOS); b=io.BytesIO(); im.save(b,'WEBP',quality=62,method=6); open(sheet.A+k+'.webp','wb').write(b.getvalue()); n+=len(b.getvalue())
print(len(want),'pictures,',n,'bytes')
