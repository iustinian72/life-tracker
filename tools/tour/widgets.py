"""Every widget on the page Widgets, with sample data: python widgets.py <apk>"""
import sys, os
from phone import *
D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True)
def raw(n): shot("out/raw/"+n+".png"); print(n,flush=True)
def text(k,v): pref("ui."+k,'\\n<string name="ui.%s">%s</string>\\n'%(k,v))
def page(n,w=4): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2); begin(); start(4)
page("Settings"); down(5); hit("ample data",16,8); text("langlog","1"); start(8)
for n,(s,l) in enumerate((("Night","en"),("Peach","ro"))):
    text("scheme",s); text("lang",l); start(8); page("Widgets",5); raw("w%d_00"%n); last=None
    for i in range(1,int(os.environ.get("MAX","14"))):
        down(1); time.sleep(.6); raw("w%d_%02d"%(n,i)); w=words()
        if w==last: break
        last=w
print("crash",[x for x in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in x][:4])
