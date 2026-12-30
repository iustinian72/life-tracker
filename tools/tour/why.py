"""What makes Home heavy: the same scroll with one thing after the other switched off: python why.py <apk>. They go to out/raw, and tools/readme_images.py frames them."""
import sys, os
from phone import *
D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True)
def raw(n): shot("out/raw/"+n+".png"); print(n)
def page(n,w=3.5): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def text(k,v): pref("ui."+k,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def edition(e): text("edition",e); start(6)
def theme(s,dark=False): text("scheme",s); text("theme","dark" if dark else "light"); start(6)
def tab(i,w=3): sh("shell","input","tap",str(155+192*i),"2140"); time.sleep(w)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(3); text("langlog","1"); start(5); page("Settings"); down(5); hit("ample data",7,8); start(5)
import re
theme("Seasons")
def cold(): 
    sh("shell","am","force-stop",P); time.sleep(1.5); o=sh("shell","am","start","-W","-n",P+"/.AppActivity"); m=re.search(r"TotalTime: (\d+)",o); time.sleep(4); return int(m[1]) if m else None
print("cold start ms",[cold() for _ in range(5)])
def frames(what,f):
    sh("shell","dumpsys","gfxinfo",P,"reset"); f(); o=sh("shell","dumpsys","gfxinfo",P); g=lambda k:(re.search(k+r": (\d+)",o) or [0,"?"])[1]; print("frames",what,"all",g("Total frames rendered"),"slow",g("Janky frames"),"half under",g("50th percentile"),"nine of ten under",g("90th percentile"))
def scroll():
    for _ in range(6): sh("shell","input","swipe","540","1750","540","500","220"); time.sleep(.25)
    for _ in range(6): sh("shell","input","swipe","540","600","540","1850","220"); time.sleep(.25)
def run(n,**k):
    for a,b in k.items(): text(a,b)
    start(6,"home"); frames(n,scroll); frames(n+" again",scroll)
    start(3,"home"); frames(n+" standing still",lambda: time.sleep(4))
    for a in k: text(a,None)
run("all"); run("no seasons effects",fx="0"); run("lighter motion",motion="light"); run("calm",motion="calm"); run("classic look",scheme="Classic")
for part in ("map","tools","money","tsar","doors"): run("without "+part,homeOff=part)
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l][:6])
