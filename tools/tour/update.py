"""The update from 3.1, for somebody with a lot of data: python update.py <new apk>
Builds 3.1 from its tag next to the new one, so that both have the same key. Fills it with 195 days, purchases, budgets, a flight, an experiment, an own day
and another theme, notes every row, every setting and the numbers on ten pages, installs the new version over it, and compares."""
import sys,os,json,sqlite3,subprocess,re,time
from phone import *
NEW=sys.argv[1]; O="out"; os.makedirs(O,exist_ok=True); DB="/data/data/%s/databases/"%P; bad=[]
def check(n,ok,more=""): print(("ok   " if ok else "BAD  ")+n,more,flush=True); ok or bad.append(n)
def text(a,v): pref("ui."+a,None if v is None else '\\n<string name="ui.%s">%s</string>\\n'%(a,v))
def stop(): sh("shell","am","force-stop",P); time.sleep(1)
def clock(s): sh("shell","date",s)
OLD=sys.argv[2] if len(sys.argv)>2 else None
if not OLD:
    top=os.path.abspath("../.."); subprocess.run("git fetch -q --depth 1 origin tag v3.1 && git worktree add -f /tmp/old v3.1 && cd /tmp/old && gradle -q :app:assembleDebug --console=plain",shell=True,cwd=top,check=True); OLD="/tmp/old/app/build/outputs/apk/debug/app-debug.apk"
print("3.1 is built",flush=True)
def rows(name,f):
    """Every row of a database, read from a copy."""
    for x in ("","-wal","-shm"):
        os.path.exists(f+x) and os.remove(f+x)
    for x in ("","-wal"): sh("pull",DB+name+x,f+x)
    c=sqlite3.connect(f); o={t:dict((str(r[0]),r[-1]) for r in c.execute("SELECT * FROM "+t)) for t in ("days","tx","docs")}; c.execute("PRAGMA wal_checkpoint(TRUNCATE)"); c.close(); return o
def settings():
    s=sh("shell","cat","/data/data/%s/shared_prefs/app.xml"%P); return dict((m[1],m[0]) for m in re.finditer(r'<(?:string|int|long|boolean|float) name="([^"]+)"[^>]*?(?:/>|>[^<]*</string>)',s))
PAGES=["page:Records","page:Streaks","page:Studies","page:Goals","page:Plan the month","page:Money ahead","page:Moonshot","page:Profile","line:HEALTH","line:FIN"]
def numbers(tag):
    o={}
    for p in PAGES:
        start(5,"'%s'"%p); s=set()
        for i in range(7): s|={w for w in words() if re.search(r"\d",w)}; i==0 and shot(os.path.join(O,"%s-%s.png"%(tag,re.sub(r"\W+","-",p)))); down(1)
        o[p]=s
    return o
sh("root"); time.sleep(2); sh("shell","settings","put","global","auto_time","0")
# 1. 3.1, used for half a year
sh("uninstall",P); clock("061220002027.00"); print(sh("install",OLD,t=200)[-9:]); sh("shell","pm","grant",P,"android.permission.POST_NOTIFICATIONS"); start(12); hit("English",2); begin(); start(4)
start(4,"page:Settings"); down(6); hit("ample data",20,10); start(10,"home"); time.sleep(8); stop()
rows("demo.db","t.db"); c=sqlite3.connect("t.db"); day,j=c.execute("SELECT date,json FROM days ORDER BY date DESC LIMIT 1").fetchone(); own=json.loads(j); own["note"]="Ziua mea, ăâîșț. \"Mine\" & nothing else."; own["steps"]=12345; c.execute("UPDATE days SET json=? WHERE date=?",(json.dumps(own,ensure_ascii=False),day)); c.commit(); c.close()
uid=sh("shell","stat","-c","%u:%g",DB+"life.db").strip(); sh("shell","rm","-f",DB+"life.db-wal",DB+"life.db-shm"); sh("push","t.db",DB+"life.db"); sh("shell","chown",uid,DB+"life.db"); sh("shell","restorecon",DB+"life.db")
sh("shell","sed -i 's/name=.demo. value=.true./name=\"demo\" value=\"false\"/' "+X1); text("scheme","Classic"); text("edition","ACE"); text("langlog","1")
start(12,"home"); time.sleep(6); shot(os.path.join(O,"old-home.png")); a=numbers("old"); start(3,"home"); stop(); d1=rows("life.db","a.db"); s1=settings(); print({k:len(v) for k,v in d1.items()},len(s1),"settings",flush=True)
check("3.1 has data",len(d1["days"])>150 and len(d1["tx"])>50); check("a flight is running","conquests" in str(d1["docs"].keys()).lower() or any("conquest" in v.lower() for v in d1["docs"].values())); print("docs:",sorted(d1["docs"])[:60])
# 2. the new one over it
r=sh("install","-r",NEW,t=200); check("it installs over 3.1","Success" in r,r[-80:]); start(14,"home"); time.sleep(6); check("it starts",bool(sh("shell","pidof",P).strip())); w=words(); print("first screen:",w[:25]); shot(os.path.join(O,"new-first.png"))
check("no setup again",not any("Language" in x or "What are you here for" in x for x in w))
b=numbers("new"); start(3,"home"); shot(os.path.join(O,"new-home.png")); stop(); d2=rows("life.db","b.db"); s2=settings()
# 3. compare
for t in ("days","tx","docs"):
    gone=[k for k in d1[t] if k not in d2[t]]; new=[k for k in d2[t] if k not in d1[t]]; ch=[k for k in d1[t] if k in d2[t] and json.loads(d1[t][k])!=json.loads(d2[t][k])] if t!="docs" else [k for k in d1[t] if k in d2[t] and d1[t][k]!=d2[t][k]]
    check("%s: %d rows, none gone, none changed"%(t,len(d1[t])),not gone and not ch,"gone %s new %s changed %s"%(gone[:5],new[:5],ch[:8]))
    if t=="docs": [print("   ",k,"\n      was",d1[t][k][:300],"\n      is ",d2[t][k][:300]) for k in ch[:6]]
check("the own day is whole",json.loads(d2["days"][str(day)]).get("note")==own["note"] and json.loads(d2["days"][str(day)]).get("steps")==12345)
gone=[k for k in s1 if k not in s2]; ch=[k for k in s1 if k in s2 and s1[k]!=s2[k]]; print("settings gone",gone,"changed",ch); check("settings kept: theme, version, language",all(s1.get(k)==s2.get(k) for k in ("ui.scheme","ui.edition","ui.lang","ui.coin")))
for p in PAGES:
    miss=sorted(a[p]-b[p]); print("%s: %d numbers in 3.1, %d of them not on the new page: %s"%(p,len(a[p]),len(miss),miss[:14]))
check("no crash","FATAL" not in sh("logcat","-d","-b","crash")); print("RESULT","all good" if not bad else "BAD: "+"; ".join(bad)); [os.path.exists(x) and os.remove(x) for x in ("t.db","a.db","b.db")]
