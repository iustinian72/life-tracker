"""The icon the app comes with: the pulse on the Moon, 28 x 28 pixels, from tools/moonicon.json. Writes the launcher layers and the one-colour version for themed icons.  python tools/moonicon.py"""
import json
from pathlib import Path
R = Path(__file__).resolve().parent.parent; g = json.loads((R / "tools/moonicon.json").read_text("utf8")); res = R / "app/src/main/res"; BG = "#0B0E18"; C = 2.5; O = 54 - 14 * C
PULSE = {"#FF5C6C", "#FF9A3D", "#F7C52B", "#35CE7C", "#2DB9F5", "#5B7CFF", "#B064FF"}; STAR = {"#7A86B8"}
n = lambda v: f"{v:.2f}".rstrip("0").rstrip(".")
def runs(ok):  # each row's neighbours become one box
    out = []
    for y, r in enumerate(g):
        x = 0
        while x < 28:
            if r[x] and ok(r[x]):
                a = x
                while x < 28 and r[x] and ok(r[x]): x += 1
                out.append((a, y, x - a))
            else: x += 1
    return "".join(f"M{n(O + a * C)},{n(O + y * C)}h{n(w * C)}v{n(C)}h{n(-w * C)}z" for a, y, w in out)
head = '<?xml version="1.0" encoding="utf-8"?>\n'; path = lambda c, d: f'    <path android:fillColor="{c}" android:pathData="{d}" />\n'
def vec(body): return f'{head}<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n{body}</vector>\n'
inks = sorted({v for r in g for v in r if v and v != BG})
moon = lambda v: v != BG and v not in PULSE and v not in STAR
# one grey Moon underneath, so no dark hairlines show between the boxes
body = path("#A8ACC4", runs(moon)) + "".join(path(c, runs(lambda v, c=c: v == c)) for c in inks if c != "#A8ACC4")
(res / "drawable/i_moon.xml").write_text(vec(body), "utf8", newline="\n"); (res / "drawable/i_moon_one.xml").write_text(vec(path("#FFFFFF", runs(lambda v: v != BG and v not in STAR))), "utf8", newline="\n")
(res / "mipmap-anydpi-v26/i_moon.xml").write_text(f'{head}<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n    <background android:drawable="@color/i_moon" />\n    <foreground android:drawable="@drawable/i_moon" />\n    <monochrome android:drawable="@drawable/i_moon_one" />\n</adaptive-icon>\n', "utf8", newline="\n")
