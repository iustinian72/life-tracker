"""Merges ro.json during a git merge, key by key: both sides' new keys stay, and a text only one side changed keeps the change."""
import json, subprocess
p = "app/src/main/assets/ro.json"; get = lambda n: json.loads(subprocess.run(["git", "show", f":{n}:{p}"], capture_output=True, check=True).stdout.decode("utf-8"))
base, ours, theirs = get(1), get(2), get(3); out = {}
for k in list(ours) + [k for k in theirs if k not in ours]:
    if k in ours and k in theirs: out[k] = theirs[k] if ours[k] == base.get(k) else ours[k]
    elif (k in ours and (k not in base or ours[k] != base[k])) or (k in theirs and (k not in base or theirs[k] != base[k])): out[k] = ours.get(k, theirs.get(k))
open(p, "w", encoding="utf-8", newline="").write(json.dumps(out, ensure_ascii=False, separators=(",", ":")))
print(len(base), len(ours), len(theirs), "->", len(out), "both changed:", [k for k in base if k in ours and k in theirs and ours[k] != base[k] and theirs[k] != base[k] and ours[k] != theirs[k]])
