"""The app's own icon on the home screen, in the list and after changing it: python logo.py <apk>"""
import sys, atexit
import phone
from phone import *
from PIL import Image
D=sys.argv[1]; pics=[]; k=[0]
def snap(n):
    shot("t.png"); pics.append(Image.open("t.png").convert("RGB").resize((396,836))); print(n)
    if len(pics)==4: flush()
def flush():
    if not pics: return
    c=Image.new("RGB",(402*len(pics),836),(255,0,255)); [c.paste(i,(402*j,0)) for j,i in enumerate(pics)]; c.save(f"M{k[0]}.png"); print("sheet",k[0]); k[0]+=1; pics.clear()
atexit.register(flush)
def page(n,w=3): sh("shell","am start -n "+P+"/.AppActivity --es go 'page:"+n+"'"); time.sleep(w)
def entry(): return sh("shell","cmd package resolve-activity --brief -c android.intent.category.LAUNCHER "+P).strip().split("\n")[-1]
def drawer(): sh("shell","input","keyevent","3"); time.sleep(4); sh("shell","input swipe 540 2000 540 500 250"); time.sleep(4)
sh("root"); time.sleep(2); sh("uninstall",P); print(sh("install",D,t=150)[-9:]); begin(); start(5)
print("entry",entry()); page("App icon",4); snap("list"); drawer(); snap("drawer, new"); page("App icon",3); print("old one", hit("Spectrum",2)); snap("old chosen"); drawer(); time.sleep(6); print("entry",entry()); snap("drawer, old")
page("App icon",4); print("back", hit("On the Moon",2)); drawer(); time.sleep(6); print("entry",entry()); snap("drawer, back"); page("Changelog",3); snap("news")
flush(); print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Caused" in l][:8])
