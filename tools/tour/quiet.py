"""The build that can't read notifications: installs over the usual one and back, keeps the data, opens the money pages: python quiet.py <usual apk>"""
import sys, os
import phone
from phone import *
D=sys.argv[1]; Q=os.path.join(os.environ["RUNNER_TEMP"],"quiet.apk"); bad=[]
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def db(q): return sh("shell","sqlite3 /data/data/"+P+"/databases/life.db \""+q+"\"").strip()
def check(n,ok): print(("ok   " if ok else "BAD  ")+n); ok or bad.append(n)
def alive(): return bool(sh("shell","pidof",P).strip()) and "FATAL" not in sh("logcat","-d","-b","crash")
sh("root"); time.sleep(2); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","010120002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit("English",2)
for _ in range(9):
    if any(x.startswith("Slide to") for x in words()): break
    hit("Next",1.1)
b=[b for t,b in nodes() if t.startswith("Slide to")][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4)
page("Bank statement"); check("the usual build offers the switch",any("Notice my purchases" in w for w in words())); hit("Notice my purchases",3); sh("shell","input","keyevent","4"); time.sleep(1)
sh("shell","am","force-stop",P); own=sh("shell","stat","-c","%U","/data/data/"+P+"/databases/life.db").strip()
for i in range(1,5): sh("shell","sqlite3 /data/data/"+P+"/databases/life.db \"INSERT OR REPLACE INTO days(date,json) VALUES(%d,'{\\\"mood\\\":7,\\\"steps\\\":9000}');\""%(20818+i))
sh("shell","chown %s:%s /data/data/%s/databases/*"%(own,own,P)); was=db("SELECT * FROM days ORDER BY date;"); check("there are days to keep",was.count("9000")==4)
for name,apk in (("quiet",Q),("usual",D)):
    r=sh("install","-r",apk,t=150); check(name+" installs over the other","Success" in r); has="PaymentListener" in sh("shell","dumpsys","package",P); check(name+": reads notifications "+str(has),has==(name=="usual")); start(8); check(name+" starts",alive())
    page("Bank statement"); shot("out/"+name+".png"); w=words(); check(name+": the right card",any(("can't read notifications" if name=="quiet" else "Notice my purchases") in x for x in w)); check(name+": statements still there",any("Bring in a statement" in x for x in w))
    for n in ("Money ahead","Plan the month","Settings","Guide","Backup"): page(n,3); check(name+" "+n,alive())
    sh("shell","am","force-stop",P); check(name+": data kept",db("SELECT * FROM days ORDER BY date;")==was)
print("RESULT",("%d BAD"%len(bad)) if bad else "all fine",bad); sys.exit(1 if bad else 0)
