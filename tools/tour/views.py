"""Home in every theme that has a view of its own, and the list to choose from: python views.py <apk>"""
import sys, os
from phone import *
D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True)
def raw(n): shot("out/raw/"+n+".png"); print(n,flush=True)
def text(k,v): pref("ui."+k,'\\n<string name="ui.%s">%s</string>\\n'%(k,v))
sh("root"); time.sleep(2); sh("uninstall",P); sh("shell","settings","put","global","auto_time","0"); sh("shell","date","061220002027.00"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2)
begin(); start(4); start(2,"page:Settings"); down(5); hit("ample data",7,8); text("langlog","1")
start(8,"page:Look"); down(3); raw("pick1"); down(1); raw("pick2"); down(1); raw("pick3"); down(1); raw("pick4")
for s in ("Night","Vaporwave","Blueprint","Deep sea","Terminal","Sorbet","Matcha","Afterglow","Ember","Neon","Aurora","Rosewood","Peach","Sky","Graphite","Papercut","Oscilloscope","Ledger","Observatory","Nordic","Espresso","High contrast","Eclipse","Thunder","First snow","Cherry night","Neon city","Handheld","Lagoon","Lock in","Newsprint"):
    text("scheme",s); start(8,"home"); raw("v_"+s.replace(" ",""))
    if s in ("Peach","Neon city"): down(1); raw("v2_"+s.replace(" ","")); start(7,"page:Look"); down(9); raw("end_"+s.replace(" ",""))
text("theme","dark"); text("scheme","Lagoon"); start(8,"home"); raw("v_Lagoon_dark"); text("scheme","Newsprint"); start(8,"home"); raw("v_Newsprint_dark"); text("theme","light")
text("scheme","Peach"); text("ourmoon","1"); start(7,"home"); raw("v_Peach_moon")
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l][:4])
