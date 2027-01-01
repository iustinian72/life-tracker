"""Real pictures of the everyday pages with sample data: first day, a full year, Romanian, large text, less motion.
python everyday.py <apk>   On the PC: ADB and ANDROID_SERIAL choose the phone, and more words choose the parts."""
import sys,os,json,sqlite3,time
from phone import *
D=sys.argv[1]; O="out"; PARTS=sys.argv[2:] or ["new","demo","pages"]+(["show"] if os.environ.get("PAGES")=="rest" else []); os.makedirs(O,exist_ok=True); DB="/data/data/%s/databases/"%P; DAY="0612"; T=os.path.join(O,"demo.db")
PAGES=[("money","line:FIN"),("habits","line:HABITS"),("area","line:HEALTH"),("trends","tap:Trends"),("you","tap:You"),("edit-habits","page:Habits"),("goals","page:Goals"),("journal","page:Journal"),("note","page:Journal+")]
if os.environ.get("PAGES")=="rest": PAGES=[("settings","page:Settings"),("recaps","page:Recaps"),("widgets","page:Widgets"),("look","page:Look"),("reminders","page:Reminders"),("backup","page:Backup"),("records","page:Records"),("focus","page:Focus")]
def go(w,g):
    """Opens a page by its address, or from the bar at the bottom. A plus: the note of today behind the journal."""
    if g.startswith("tap:"):
        start(2,"home"); ro={"Trends":"Tendințe","You":"Tu"}; b=[b for x,b in nodes() if x in (g[4:],ro[g[4:]]) and b[1]>1900]
        b and at(b[0],w)
    else: start(w,g.rstrip("+"))
    if g.endswith("+"): hit("Write about today",3) or hit("Continue today",3) or hit("Scrie despre",3) or hit("Continuă",3)
def clock(hm): sh("shell","date",DAY+hm+"2027.00")
def text(a,v): pref("ui."+a,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(a,v))
def raw(n): shot(os.path.join(O,n+".png")); print(n,"|",", ".join(words())[:500],flush=True)
def ready(*w,go=None,t=14):
    """Opens the app and waits until one of the words is on screen."""
    for i in range(t):
        l=words()
        if any(any(x in y for y in l) for x in w): return True
        if i%4==0: sh("shell","am start -n "+P+"/.AppActivity"+(" --es go '%s'"%go if go else ""))
        time.sleep(2)
    print("NEVER CAME",w,words()[:12]); return False
def up(): sh("shell","input","swipe","540","700","540","1900","200"); time.sleep(.8)
def home(hm,w=3): sh("shell","am","force-stop",P); clock(hm); ready("km to the","km până","flight hour",go="home"); time.sleep(w)
def day(f):
    """Changes the last day of the sample data while the app is closed."""
    sh("shell","am","force-stop",P); [os.path.exists(T+x) and os.remove(T+x) for x in ("","-wal","-shm")]
    for x in ("","-wal"): sh("pull",DB+"demo.db"+x,T+x)
    c=sqlite3.connect(T); k,j=c.execute("SELECT date,json FROM days ORDER BY CAST(date AS INTEGER) DESC LIMIT 1").fetchone(); o=json.loads(j)
    if not os.path.exists(T+".full"): open(T+".full","w").write(j)
    o=f(json.loads(open(T+".full").read())); c.execute("UPDATE days SET json=? WHERE date=?",(json.dumps(o),k)); c.commit(); c.execute("PRAGMA wal_checkpoint(TRUNCATE)"); c.close()
    own=sh("shell","stat","-c","%u:%g",DB+"demo.db").strip(); sh("shell","rm","-f",DB+"demo.db-wal",DB+"demo.db-shm"); sh("push",T,DB+"demo.db"); sh("shell","chown",own,DB+"demo.db"); sh("shell","restorecon",DB+"demo.db"); return o
def less(*keep): return lambda o:{k:v for k,v in o.items() if k in keep}
def without(*gone): return lambda o:{k:v for k,v in o.items() if k not in gone}
sh("root"); time.sleep(1.5); sh("shell","settings","put","global","hide_error_dialogs","1"); sh("shell","settings","put","global","auto_time","0")
for p in PARTS:
    if p=="new":
        if os.path.exists(T+".full"): os.remove(T+".full")
        sh("uninstall",P); clock("2015"); print(sh("install",D,t=150)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); ready("English"); time.sleep(2); raw("setup-1"); hit("English",2); hit("Next",2,exact=True); raw("setup-2"); hit("Show four more",1); down(1); raw("setup-2-more"); hit("Choose myself",1); up(); raw("setup-2-own"); hit("Show the sets",1); hit("Next",2,exact=True); raw("setup-3"); begin(); ready("Log today"); time.sleep(3); raw("first-day"); down(1); raw("first-day-below"); up(); [ (go(3,g),raw(n+"-first-day")) for n,g in PAGES ]
    if p=="install": print(sh("install","-r",D,t=150)[-9:])
    if p=="demo":
        clock("2145"); sh("shell","am start -n "+P+"/.AppActivity --es go 'page:Settings'"); time.sleep(4); down(6); hit("ample data",18,10); text("edition","ACE"); text("langlog","1"); home("2145",9)
        for i in range(12):
            try: print(json.dumps(day(lambda o:o))[:200]); break
            except Exception as e: print("sample data not ready",e); start(8,"home")
    if p=="evening":
        day(lambda o:o); home("2145"); hit("Lights off",2); raw("tonight-sheet"); b=[b for t,b in nodes() if "Press and hold" in t]
        if b: x,y=(b[0][0]+b[0][2])//2,(b[0][1]+b[0][3])//2; sh("shell","input","swipe",str(x),str(y),str(x),str(y),"1900"); time.sleep(3); raw("after-hold")
        home("2145"); raw("evening")
    if p=="day": day(without("mood","soc","partner","water")); home("1410"); raw("day"); [ (down(1),raw("day-scrolled-%d"%i)) for i in range(1,5) ]
    if p=="morning": day(less("bed","wake")); home("0720"); raw("morning")
    if p=="ro": text("lang","ro"); text("langlog","1"); day(without("mood","soc","partner","water")); home("1410"); raw("romanian"); down(1); raw("romanian-scrolled"); down(1); raw("romanian-scrolled-2"); text("lang","en"); text("langlog","1")
    if p=="big": sh("shell","settings","put","system","font_scale","1.6"); home("1410"); raw("large-text"); [ (down(1),raw("large-text-%d"%i)) for i in range(1,4) ]; sh("shell","settings","put","system","font_scale","1.0")
    if p=="loading":
        sh("shell","am","force-stop",P); sh("shell","am","start","-n",P+"/.AppActivity")
        for i in range(26): shot(os.path.join(O,"loading-%d.png"%i))
        print("loading taken",flush=True)
    if p=="spin":
        from PIL import Image, ImageChops
        home("1410",7); shot(os.path.join(O,"spin-0.png")); sh("shell","input","swipe","180","600","460","600","80")
        for k in range(1,7): shot(os.path.join(O,"spin-%d.png"%k)); time.sleep(.3)
        im=[Image.open(os.path.join(O,"spin-%d.png"%k)).convert("RGB").crop((30,330,480,760)) for k in range(7)]
        print("spin, pixels that changed from one picture to the next:",[sum(1 for q in ImageChops.difference(a,b).convert("L").tobytes() if q>20) for a,b in zip(im,im[1:])],flush=True)
    if p=="log":
        home("1410",1); start(3,"log"); raw("log-1"); [ (down(1),raw("log-%d"%k)) for k in range(2,8) ]; hit("In a few taps",2) if False else None
    if p=="show":
        # the end of a day, one picture after the other, and a message on the lock screen
        home("2145",1); start(4,"log"); raw("log-end-0")
        was=[]; # down to the very end: a word like "Done" also stands at a ticked row
        for _ in range(60):
            now=words()
            if now==was: break
            was=now; down(1)
        raw("log-end"); l=[b for t,b in nodes() if t=="Done"]; l and at(max(l,key=lambda b:b[1]),0)
        for i in range(12): shot(os.path.join(O,"finale-%02d.png"%i))
        time.sleep(3); raw("finale-end"); sh("shell","am","force-stop",P)
        sh("shell","am","broadcast","-a","com.lifetracker.app.TRY","-n",P+"/.ReminderReceiver"); time.sleep(3); sh("shell","cmd","statusbar","expand-notifications"); time.sleep(2); shot(os.path.join(O,"message.png")); print(sh("shell","dumpsys notification --noredact | grep -A12 lifetracker | head -40")); sh("shell","cmd","statusbar","collapse")
    if p=="pages":
        home("1410",1)
        for n,g in PAGES: go(4,g); raw(n); [ (down(1),raw("%s-%d"%(n,i))) for i in range(1,5) ]
        text("lang","ro"); text("langlog","1"); home("1410",1); [ (go(4,g),raw(n+"-romanian")) for n,g in PAGES ]; text("lang","en"); text("langlog","1")
        sh("shell","settings","put","system","font_scale","1.6"); home("1410",1); [ (go(4,g),raw(n+"-large-text")) for n,g in PAGES ]; sh("shell","settings","put","system","font_scale","1.0")
        text("motion","calm"); home("1410",1); [ (go(3,g),raw(n+"-less-motion")) for n,g in PAGES ]; text("motion",None)
print("crash",[l for l in sh("logcat","-d","-b","crash").split("\n") if "lifetracker" in l or "FATAL" in l or "Exception" in l][:8])

for x in ("","-wal","-shm",".full"): os.path.exists(T+x) and os.remove(T+x)
