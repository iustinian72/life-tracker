"""What's new, as it opens after an update from 3.1, in both languages: python news.py <apk>"""
import sys, os
from phone import *
D=sys.argv[1]; os.makedirs("out/raw",exist_ok=True)
def raw(n): shot("out/raw/"+n+".png"); print(n,flush=True)
def text(k,v): pref(k,'\\n<string name="%s">%s</string>\\n'%(k,v))
sh("root"); time.sleep(2); sh("uninstall",P); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); sh("shell","settings","put","global","animator_duration_scale","0"); start(9); hit('English',2); begin(); start(4)
for l in ("en","ro"):
    text("ui.lang",l); text("ui.news","3.1"); sh("shell","am","start","-n",P+"/.AppActivity"); time.sleep(8); raw("news_"+l); down(1); raw("news2_"+l); print(words()[:12])
    print("go",hit("Let's go",5) if l=="en" else hit("Hai",5,exact=True)); raw("after_"+l)
print("crash",[x for x in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in x][:4])
