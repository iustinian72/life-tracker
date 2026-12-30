"""Every page with money in euros and forints, in English and Romanian: no "lei" may be left: python coins.py <apk>"""
import sys, re, atexit
import phone
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]; bad=[]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize((330,697)))
    if len(pics)==7: flush()
def flush():
    if not pics: return
    c=Image.new("RGB",(336*len(pics),697),(255,0,255)); [c.paste(i,(336*j,0)) for j,i in enumerate(pics)]; c.save(f"M{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
atexit.register(flush)
TABS={"Finances":("Overview","Privire generală"),"Subscriptions":("Subscriptions","Abonamente"),"Budgets":("Budgets","Bugete"),"Pots":("Pots","Pușculițe"),"Net worth":("Net worth","Avere netă")}
LEI=re.compile(r"(?<![^\W\d_])(lei|leu|RON)(?![^\W\d_])")
def look(n):
    w=[x for x in words() if LEI.search(x)]
    if w and not n.startswith("Currency"): bad.append((n,w)); print("BAD",n,w[:4])
def page(n,w=3): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def tag(a,v): pref("ui."+a,'\\n<string name="ui.%s">%s</string>\\n'%(a,v))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061211002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit("English",2)
for _ in range(9):
    w=words()
    if any(x.startswith("Slide to") for x in w): break
    if any("Start with two" in x for x in w): hit("Finances",1.2); down(1); snap("setup"); print("setup offers:",[x for x in words() if "money" in x.lower() or "euro" in x.lower() or "dollar" in x.lower()]); hit("Change",2); snap("list"); hit("Euro",1.5)
    hit("Next",1.1)
b=[b for t,b in nodes() if t.startswith("Slide to")][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4)
page("Currency"); snap("Currency"); print("chosen:",[x for x in words()[:14]]); start(2,"page:Settings"); down(5); hit("ample data",7,8)
for code,lang in (("EUR","en"),("HUF","en"),("EUR","ro")):
    tag("coin",code); tag("lang",lang); start(6,"home"); print("==",code,lang)
    look("Home"); snap("Home"); down(1); look("Home 2")
    for n in ("Finances","Subscriptions","Budgets","Pots","Net worth","Plan the month","Money ahead","Bank statement","Records","Achievements","Recaps","Currency","Ask your days"):
        if n in TABS:
            sh("shell","am start -n "+P+"/.AppActivity --es go home"); time.sleep(2); sh("shell","am start -n "+P+"/.AppActivity --es go bills"); time.sleep(3)
            if n!="Subscriptions":
                w=TABS[n][lang=="ro"]
                for q in range(5):
                    m=[b for t,b in nodes() if t==w and 300<b[1]<700 and b[2]-b[0]>40]
                    if m: at(m[0],2.5); break
                    y=[b for t,b in nodes() if t==TABS["Subscriptions"][lang=="ro"]][:1]; y=(y[0][1]+y[0][3])//2 if y else 490
                    sh("shell","input","swipe",*(["200",str(y),"900",str(y)] if q<3 else ["900",str(y),"200",str(y)]),"250"); time.sleep(.8)
                else: print("no tab",w)
        else: page(n)
        look(n); snap(n)
        for i in range(3): down(1); look(n+" "+str(i+2))
print("crash",len([l for l in sh("logcat","-d","-b","crash").split("\n") if l.strip()])); flush(); print("RESULT","all fine" if not bad else "%d BAD"%len(bad))
