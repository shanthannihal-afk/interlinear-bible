"""python tools/law/same.py - do all languages have the same laws in the same order?"""
import os,sys
sys.stdout.reconfigure(encoding='utf-8'); H=os.path.dirname(os.path.abspath(__file__))
def read(l):
    out=[]
    for x in open(f'{H}/{l}.txt',encoding='utf-8').read().split('\n'):
        if not x.strip(): continue
        out.append(('#',x[1:].split('|')[0].strip(),x.split('|')[1].strip()) if x[0]=='#' else (x[0],'',(x.split('|',1)[1] if l=='en' else x[1:]).strip()))
    return out
E=read('en')
for l in 'te hi ta es'.split():
    if not os.path.exists(f'{H}/{l}.txt'): continue
    L=read(l); print(l,len(L),'of',len(E),'lines')
    for i,(a,b) in enumerate(zip(E,L)):
        if a[:2]!=b[:2]: print('  differs at',i,a,b); break
