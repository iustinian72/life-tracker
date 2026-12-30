"""Random taps, swipes and turns in every edition, with real days and with the sample: python monkey.py <apk>"""
import sys, atexit
import phone, re
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize((330,697))); print(n)
    if len(pics)==6: flush()
def flush():
    if not pics: return
    c=Image.new("RGB",(336*len(pics),697),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"M{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
atexit.register(flush)
def page(n,w=3): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def db(q): return sh("shell","sqlite3 /data/data/"+P+"/databases/life.db \""+q+"\"").strip()
def date(s): sh("shell","am","force-stop",P); sh("shell","date",s)
def crashes(): return [l for l in sh("logcat","-d","-b","crash").split("\n") if l.strip()]
def anr(): return [l for l in sh("logcat","-d","-s","ActivityManager:E").split("\n") if "ANR in" in l]
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); date("030120002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4); sh("logcat","-c"); seed=11
sh("shell","settings","put","system","accelerometer_rotation","0")
def tag(k,v): pref("ui."+k,'\\n<string name="ui.%s">%s</string>\\n'%(k,v))
for ed in ("Ace","Core","Lite","Pico"):
    tag("lang","en"); tag("edition",ed.upper())
    for sample in (False,True):
        tag("lang","en"); start(5,"home")
        if sample: start(2,"page:Settings"); down(5); hit("ample data",6,8)
        for r in range(2):
            seed+=1; out=sh("shell","monkey -p "+P+" -s "+str(seed)+" --throttle 60 --pct-syskeys 0 --pct-appswitch 2 --pct-touch 62 --pct-motion 22 --pct-rotation 2 --pct-anyevent 0 --ignore-security-exceptions 1500",t=240)
            bad=[l for l in out.split("\n") if "CRASH" in l or "ANR" in l or "Exception" in l]; print(ed,"sample" if sample else "own",seed,"events",out.count("Events injected"),bad[:4]); sh("shell","settings","put","system","user_rotation","0")
        start(3,"home"); snap(ed)
        if sample: tag("lang","en"); start(4,"home"); sh("shell","input","tap","540","150"); time.sleep(4)
flush(); c=crashes(); print("crash",len(c)); print("\n".join(c[:60])); print("anr",len(anr())); print("\n".join(l[:220] for l in sh("logcat","-d","-s","ActivityManager:E").split("\n") if "ANR in" in l or "Reason" in l or "Load" in l)[:3000])
for f in sh("shell","ls -t /data/anr").split()[:6]:
    x=sh("shell","cat /data/anr/"+f); i=x.find('"main" prio'); print("==",f,re.search(r"Subject: .*",x)[0][:200] if "Subject:" in x else ""); print("\n".join(l[:170] for l in x[i:i+6000].split("\n")[:45]))
