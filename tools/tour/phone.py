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
def shot(p): open(p,"wb").write(subprocess.run(ADB+["exec-out","screencap","-p"],capture_output=True,timeout=30).stdout)

LOW=2270; P="com.lifetracker.app"; X1="/data/data/"+P+"/shared_prefs/app.xml"
def at(b,w=1.5): sh("shell","input","tap",str((b[0]+b[2])//2),str((b[1]+b[3])//2)); time.sleep(w)
def hit(w,wait=1.6,n=1,exact=False):
    for _ in range(n):
        m=[b for t,b in nodes() if (t==w if exact else w.lower() in t.lower()) and 60<b[1] and b[3]<LOW]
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
