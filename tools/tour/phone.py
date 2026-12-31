"""Drives the test phone by the words on its screen."""
import subprocess, sys, time, re, xml.etree.ElementTree as X
import os
ADB=[os.environ.get("ADB","adb")]
def sh(*a,t=40):
    """What the phone answers, or nothing when it is too busy to answer in time."""
    try: return subprocess.run(ADB+list(a),capture_output=True,text=True,encoding="utf8",errors="replace",timeout=t,stdin=subprocess.DEVNULL).stdout
    except subprocess.TimeoutExpired: print("slow:",*a[:3]); return ""
def nodes():
    for _ in range(4):
        sh("shell","uiautomator","dump","/data/local/tmp/u.xml"); s=sh("shell","cat","/data/local/tmp/u.xml")
        try: r=X.fromstring(s[s.index("<?xml"):]); break
        except Exception: time.sleep(1)
    else: return []
    o=[]
    for n in r.iter("node"):
        t=n.get("text") or n.get("content-desc"); b=list(map(int,re.findall(r"\d+",n.get("bounds"))))
        if t: o.append((t,b))
    return o
def words(): return [t for t,_ in nodes()]
def tap(w,wait=1.5,scroll=0,last=False):
    for k in range(scroll+1):
        m=[(t,b) for t,b in nodes() if t==w] or [(t,b) for t,b in nodes() if w.lower() in t.lower()]
        if m: b=m[-1 if last else 0][1]; sh("shell","input","tap",str((b[0]+b[2])//2),str((b[1]+b[3])//2)); time.sleep(wait); return True
        sh("shell","input","swipe","540","1700","540","700","300"); time.sleep(.8)
    print("NOT THERE:",w,"| on screen:",words()[:25]); return False
def shot(p):
    """A picture of the screen. Asks again when the phone hands over nothing, then takes it from the emulator itself, and says why."""
    why=""
    for _ in range(3):
        try: r=subprocess.run(ADB+["exec-out","screencap","-p"],capture_output=True,timeout=40)
        except subprocess.TimeoutExpired: why="too slow"; continue
        if r.stdout[:4]==b"\x89PNG": open(p,"wb").write(r.stdout); return True
        why=(r.stderr+r.stdout[:200]).decode("utf8","replace").strip() or "nothing came"; time.sleep(2)
    d=os.path.abspath("emu"); os.makedirs(d,exist_ok=True); sh("emu","screenrecord","screenshot",d); time.sleep(1); l=sorted((os.path.join(d,x) for x in os.listdir(d)),key=os.path.getmtime)
    if l: os.replace(l[-1],p); print("picture from the emulator:",why[:200]); return True
    print("NO PICTURE",os.path.basename(p),why[:300]); return False

LOW=2270; P="com.lifetracker.app"; X1="/data/data/"+P+"/shared_prefs/app.xml"
def at(b,w=1.5): sh("shell","input","tap",str((b[0]+b[2])//2),str((b[1]+b[3])//2)); time.sleep(w)
def hit(w,wait=1.6,n=1,exact=False):
    for _ in range(n):
        l=nodes(); m=[b for t,b in l if t==w and 60<b[1] and b[3]<LOW] or [b for t,b in l if (t==w if exact else w.lower() in t.lower()) and 60<b[1] and b[3]<LOW]
        if m: at(m[0],wait); return True
        sh("shell","input","swipe","540","1650","540","850","250"); time.sleep(.6)
    print("no",w,words()[:14]); return False
def start(w=7,go=None):
    sh("shell","am","start","-n",P+"/.AppActivity",*(["--es","go",go] if go else [])); time.sleep(w)
    for _ in range(8):
        b=[b for t,b in nodes() if t in ("Great","Next")]
        if not b: break
        at(b[0],1.5)
def down(n=1):
    for _ in range(n): sh("shell","input","swipe","540","1750","540","650","260"); time.sleep(.6)
def pref(k,v=None):
    """Sets a preference while the app is closed. None takes it away."""
    sh("shell","am","force-stop",P); sh("shell","sed -i -e '/name=.%s./d' %s %s"%(k,"" if v is None else "-e 's|</map>|%s</map>|'"%v,X1))
def begin(wait=5):
    """Through the setup: Next until it says Start, in either language."""
    for _ in range(6):
        w=words()
        if any(t in ("Start","Începe") for t in w): break
        hit("Următoarea" if "Următoarea" in w else "Next",1.2,exact=True)
    return hit("Start" if "Start" in words() else "Începe",wait,exact=True)
