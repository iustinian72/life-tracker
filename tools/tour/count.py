"""Counts instead of looking: words and length of every page, start-up, frames, memory: python count.py <apk>. They go to out/raw, and tools/readme_images.py frames them."""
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
start(4,"home"); frames("home",scroll); start(4,"log"); frames("log",scroll); page("Profile"); frames("profile",scroll); page("Achievements"); frames("achievements",scroll)
o=sh("shell","dumpsys","meminfo",P); print("memory",re.search(r"TOTAL PSS:\s+(\d+)",o)[1] if "TOTAL PSS" in o else o[:200])
def count(n,open_):
    open_(); seen=[]; k=0; last=None
    while k<30:
        w=[x for x in words() if x.strip()]; 
        if w==last: break
        [seen.append(x) for x in w if x not in seen]; last=w; sh("shell","input","swipe","540","1750","540","450","300"); time.sleep(.7); k+=1
    print("page",n,"screens",k,"words",sum(len(x.split()) for x in seen),"numbers",sum(bool(re.fullmatch(r"[\d.,:%+-]+( ?(h|min|ml|kg|g|lei|kcal|km|days?))?",x)) for x in seen))
count("Home",lambda:start(5,"home")); count("Log",lambda:start(5,"log"))
for n in ("Profile","Goals","Habits","Trackers","Events","Journal","Streaks","Records","Recaps","Studies","Sensors","Reminders","Focus","Bring your past","Experiment Lab","Ask your days","Plan the month","Money ahead","Bank statement","Backup","Look","Guide","Connect a computer","Achievements","Widgets","Settings","Phone time","Company"): count(n,lambda:page(n,3))
for n in ("trends","finances"): pass
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l][:6])
