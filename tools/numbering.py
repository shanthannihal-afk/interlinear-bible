"""Finds verses that stand under another verse's number: compares every verse of a Bible
with the verses around it in another Bible of the same language.

    python -X utf8 tools/numbering.py es,es-vbl en-gnv,en-kjv te,te-otcv …

"en" is the BSB, "te/hi/ta/es" the main Bible of that language, anything else the key of an
extra Bible. Reads data-pipeline/out, with the corrections the phone makes to downloads.
A run of several verses with the same shift is a real one (data-pipeline/src/renumber.mjs
puts it right); single verses are mostly refrains, lists and freer translations."""
import re, sys, math, collections, sqlite3, os, json
O=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','data-pipeline','out','').replace('\\','/')
def load(k):
    if k=='en': return dict(sqlite3.connect(f'file:{O}bible-core.db?mode=ro',uri=True).execute('select id,text_en from verse where text_en is not null'))
    f=f'{O}text-{k}.db' if '-' in k else f'{O}pack-{k}.db'
    d=dict(sqlite3.connect(f'file:{f}?mode=ro',uri=True).execute('select verse_id,text from verse_text'))
    if '-' in k:
        row=sqlite3.connect(f'file:{f}?mode=ro',uri=True).execute('select json from fix').fetchone()
        if row:
            x=json.loads(row[0]); drop=set(x['drop']); n={}
            for i,t in d.items():
                if i not in drop: n[i+next((by for a,z,by in x['moves'] if a<=i<=z),0)]=t
            d={**n,**{int(i):t for i,t in x['texts'].items()}}
    return d
def words(s): return [w[:5] for w in re.findall(r'[^\s.,;:!?"“”‘’«»()\[\]¿¡—–…।]+',s.lower()) if len(w)>2]
core=set(load('en')); allcore={r[0] for r in sqlite3.connect(f'file:{O}bible-core.db?mode=ro',uri=True).execute('select id from verse')}
def run(a,b):
    A=load(a); B=load(b); R=sorted(B); pos={k:i for i,k in enumerate(R)}; T=[collections.Counter(words(B[k])) for k in R]
    df=collections.Counter(w for t in T for w in t); N=len(T); I={w:math.log(N/(1+c)) for w,c in df.items()}
    norm=[math.sqrt(sum((I[w]*c)**2 for w,c in t.items())) or 1 for t in T]; import bisect; out=[]
    hidden=[k for k in A if k not in allcore]
    for k in sorted(A):
        i=bisect.bisect_left(R,k); q=collections.Counter(words(A[k])); n=math.sqrt(sum((I.get(w,0)*c)**2 for w,c in q.items())) or 1
        def sim(j): return sum(I.get(w,0)**2*c*T[j][w] for w,c in q.items() if w in T[j])/n/norm[j]
        c=[(sim(j),j) for j in range(max(0,i-6),min(N,i+7)) if R[j]//10**6==k//10**6]
        if not c: continue
        s,j=max(c); own=sim(pos[k]) if k in pos else 0
        if R[j]!=k and s>0.22 and s>own+0.18: out.append((k,R[j],s,own))
    runs=[]
    for k,r,s,o in out:
        if runs and runs[-1][0]//1000==k//1000 and runs[-1][3]==r-k and k-runs[-1][1]<=4: runs[-1][1]=k; runs[-1][4]+=1
        else: runs.append([k,k,r,r-k,1,s,o])
    f=lambda k: f'{k//10**6}.{k//1000%1000}.{k%1000}'
    print('==',a,'against',b,len(A),'verses; outside the list:',[f(k) for k in hidden]); 
    ones=[r for r in runs if r[4]==1]
    for r in runs:
        if r[4]>1: print('  ',f(r[0]),'-',r[1]%1000,'n',r[4],'->',f(r[2]))
    print('   single:',', '.join(f'{f(r[0])}->{f(r[2])}({r[5]:.2f}/{r[6]:.2f})' for r in ones if r[5]>0.4)[:1500])
for p in sys.argv[1:]: run(*p.split(','))
