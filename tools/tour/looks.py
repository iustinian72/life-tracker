"""The theme choice and every look on Home, Trends and Finances, light and dark: python looks.py <apk>"""
import sys, os
from phone import *
D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True)
def raw(n): shot("out/raw/"+n+".png"); print(n)
def text(k,v): pref("ui."+k,'\\n<string name="ui.%s">%s</string>\\n'%(k,v))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061211002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
for _ in range(9):
    if any(x.startswith('Slide to') for x in words()): break
    hit('Next',1.1)
b=[b for t,b in nodes() if t.startswith('Slide to')][0]; y=(b[1]+b[3])//2; sh("shell","input","swipe","120",str(y),"1000",str(y),"700"); time.sleep(4); start(4); start(2,"page:Settings"); down(5); hit("ample data",7,8)
text("langlog","1") # no banner over the pictures
for d in ("light","dark"):
    text("theme",d); text("scheme","Seasons"); start(11,"page:Look"); raw("pick_"+d); down(1); raw("pick2_"+d)
    for s in ("Classic","Newsprint","Deep Water","Olive Grove","Fig"):
        text("scheme",s); start(11,"home"); raw(s.replace(" ","")+"_"+d); down(1); raw(s.replace(" ","")+"2_"+d)
text("scheme","Newsprint"); start(11,"page:Look"); raw("ink_pick"); start(10,"trends"); raw("ink_trends"); start(9,"home"); hit("Breathe",3); raw("ink_sheet"); text("theme","light")
text("scheme","Seasons")
for m,n in (("0115","jan"),("1003","oct"),("1220","dec")):
    sh("shell","am","force-stop",P); sh("shell","date",m+"11002028.00"); text("theme","light"); start(12,"page:Look"); raw("pick_"+n)
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l][:4])
