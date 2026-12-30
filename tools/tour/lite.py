"""Lite and Pico, every page a person can reach, in English and Romanian, light and dark, normal and large letters: python lite.py <apk>"""
import sys, atexit
import phone
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize((330,697))); print("pic",n)
    if len(pics)==7: flush()
def flush():
    if not pics: return
    c=Image.new("RGB",(336*len(pics),697),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"M{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
atexit.register(flush)
def page(n,w=3): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def tag(a,v): pref("ui."+a,'\\n<string name="ui.%s">%s</string>\\n'%(a,v))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061219002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit("English",2)
for _ in range(9):
    if any(x.startswith("Slide to") for x in words()): break
    hit("Next",1.1)
b=[b for t,b in nodes() if t.startswith("Slide to")][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4)
for ed in ("LITE","PICO"):
    tag("edition",ed); tag("lite","1"); start(6,"home"); snap(ed+" empty")
tag("edition","CORE"); start(6,"page:Settings"); down(5); hit("ample data",7,8)
for ed,lang,dark,size in (("LITE","en","light","1.0"),("PICO","en","light","1.0"),("LITE","ro","dark","1.0"),("PICO","ro","dark","1.0"),("LITE","en","light","1.6"),("PICO","en","light","1.6")):
    sh("shell","settings","put","system","font_scale",size); tag("edition",ed); tag("lang",lang); tag("theme",dark); start(7,"home"); print("==",ed,lang,dark,size); snap("Home")
    for i in range(2): down(1); snap("Home %d"%(i+2))
    sh("shell","am start -n "+P+"/.AppActivity --es go log"); time.sleep(3); snap("Log"); down(1); snap("Log 2"); down(1); snap("Log 3")
    if size=="1.0":
        for n in (("Settings","Goals","Habits","Journal","Backup","Guide") if ed=="LITE" else ("Settings",)): page(n); snap(n); down(1); snap(n+" 2")
        if ed=="LITE":
            start(2,"home"); hit("Rezultate" if lang=="ro" else "Results",2,exact=True); snap("Results"); down(1); snap("Results 2"); down(1); snap("Results 3"); hit("Mai mult" if lang=="ro" else "More",2,exact=True); snap("More"); hit("Bani" if lang=="ro" else "Money",2.5,exact=True); snap("Money"); down(1); snap("Money 2"); start(1,"bills"); time.sleep(2); snap("Finances")
print("crash",len([l for l in sh("logcat","-d","-b","crash").split("\n") if l.strip()])); flush()
