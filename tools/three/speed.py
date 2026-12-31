"""python speed.py [KEY,KEY…] [width=1080] [height=2400] [walk=1]  - how long one picture of each model takes on a phone

Uses the debug app's SpeedActivity and the models that were downloaded in the app. SPEED_DEVICE names the phone for adb."""
import subprocess, os, sys, time
ADB = os.path.expandvars(r'%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe'); PKG = 'org.hebrewgreekbible.app'
def adb(*a): return subprocess.run([ADB, '-s', os.environ.get('SPEED_DEVICE', 'emulator-5556'), *a], capture_output=True, timeout=150).stdout.decode('utf-8', 'replace')
keys = next((a for a in sys.argv[1:] if '=' not in a), 'ark,temple,herod,tabernacle,camp,march,noah,altar,table,gem-emerald,tomb'); kw = dict(a.split('=') for a in sys.argv[1:] if '=' in a)
adb('logcat', '-c'); a = ['shell', 'am', 'start', '-W', '-n', f'{PKG}/org.openinterlinear.bible.three.SpeedActivity', '--es', 'keys', keys]
for k in ('width', 'height'):
    if k in kw: a += ['--ei', k, kw[k]]
if 'walk' in kw: a += ['--ez', 'walk', 'true']
adb(*a); seen = 0; end = time.time() + 540
while time.time() < end:
    L = [x for x in adb('logcat', '-d', '-v', 'raw', '-s', 'Speed:*', 'AndroidRuntime:E').splitlines() if x and '-----' not in x]
    for x in L[seen:]: print(x, flush=True)
    seen = len(L)
    if any(x == 'done' or 'failed' in x or 'FATAL' in x for x in L): break
    time.sleep(1)
