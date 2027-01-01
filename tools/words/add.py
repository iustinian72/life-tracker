"""Adds Romanian texts to ro.json without touching the others: python tools/words/add.py <file with {"English": "Română"}>"""
import json, sys
p = "app/src/main/assets/ro.json"; old = open(p, encoding="utf-8").read(); o = json.loads(old)
dump = lambda d: json.dumps(d, ensure_ascii=False, separators=(",", ":"))
assert dump(o) == old.rstrip("\n"), "ro.json has another form than expected, nothing written"
new = json.load(open(sys.argv[1], encoding="utf-8")); added = {k: v for k, v in new.items() if k not in o}; kept = [k for k in new if k in o and o[k] != new[k]]
o.update(added); open(p, "w", encoding="utf-8", newline="").write(dump(o) + old[len(old.rstrip("\n")):])
print(len(added), "added;", "already there with other words:", [k.encode("ascii", "replace").decode() for k in kept])
