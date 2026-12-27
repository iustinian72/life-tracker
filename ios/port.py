"""Makes the iOS engine out of the Android one, so there is only one engine to maintain.
Run it after every change in app/src/main/java/.../engine:  python ios/port.py
Whatever still needs Java stops the run with the file and line."""
import io, os, re, sys, glob
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))).replace('\\', '/')
SRC = ROOT + '/app/src/main/java/com/lifetracker/app/engine/'; OUT = ROOT + '/ios/shared/src/commonMain/kotlin/com/lifetracker/app/engine/'
SKIP = set()
RULES = [
    (r'^import (java|org\.json)\S*\n', ''),
    (r'Math\.floorMod\(', 'floorMod('), (r'Math\.floorDiv\(', 'floorDiv('), (r'Math\.floor\(', 'kotlin.math.floor('), (r'Math\.round\(([^()]*)\)', r'(\1).roundToLong()'),
    (r'(?:java\.util\.)?UUID\.randomUUID\(\)\.toString\(\)', 'newUuid()'),
    (r'java\.util\.concurrent\.ConcurrentHashMap<', 'Memo<'),
    (r'String\.format\((?:java\.util\.)?Locale\.US, "%(\+?)(,?)\.(\d)f", v\)', lambda m: 'fixed(v, %s, %s, %s)' % (m[3], 'true' if m[2] else 'false', 'true' if m[1] else 'false')),
    (r'"%02d:%02d"\.format\(([^,]+), ([^)]+)\)', r'"${two(\1)}:${two(\2)}"'),
    (r'"%02d/%02d/%d"\.format\(([^,]+), ([^,]+), ([^)]+)\)', r'"${two(\1)}/${two(\2)}/${\3}"'),
    (r'\$\{"%02d"\.format\(abs\(m % 60\)\)\}', '${two(abs(m % 60))}'), (r'"CP-%02d"\.format\(([^)]*)\)', r'"CP-${two(\1)}"'),
    (r'"%d:%02d:%02d"\.format\(([^,]+), ([^,]+), ([^)]+)\)', r'"${\1}:${two(\2)}:${two(\3)}"'), (r'"%d:%02d"\.format\(([^,]+), ([^)]+)\)', r'"${\1}:${two(\2)}"'),
    (r'\.merge\(([^;{}]+?), Long::plus\)', r'.addTo(\1)'), (r'\.toSortedMap\(\)', '.inOrder()'),
    (r'"\(\.\*\?\)"', lambda m: '"([\\\\s\\\\S]*?)"'), (r', RegexOption\.DOT_MATCHES_ALL', ''), (r'\.toByteArray\(\)', '.encodeToByteArray()'),
]
CUTS = {'Track.kt': [('// ---------- phone use', '/** Which app\'s food diary'), ('private val WRITTEN', 'private val SLASH')]}
LEFT = re.compile(r'\bjava\.|\bjavax\.|\borg\.json|\bandroid\.|Locale|String\.format|"\.format\(|\bMath\.|System\.|\bThread|@Volatile|::class\.java|DateTimeFormatter|ZoneId|Instant')
os.makedirs(OUT, exist_ok=True); bad = []; n = 0
def scan(name, s):
    for k, l in enumerate(s.split('\n'), 1):
        m = LEFT.search(l.split('//')[0].replace('@Volatile', ''))
        if m and not l.strip().startswith(('*', '/**')): bad.append('%s:%d  %s' % (name, k, l[max(0, m.start() - 50):m.end() + 50]))
for p in sorted(glob.glob(SRC + '*.kt')):
    name = os.path.basename(p)
    if name in SKIP: continue
    s = io.open(p, encoding='utf8').read()
    for a, b in CUTS.get(name, []): i = s.index(a); s = s[:i] + ('' if b is None else s[s.index(b, i):])
    if name == 'Track.kt': s = s.replace('(written(s) ?:', '(writtenDate(s) ?:')
    for a, b in RULES: s = re.sub(a, b, s, flags=re.M)
    if '@Volatile' in s: s = s.replace('package com.lifetracker.app.engine\n', 'package com.lifetracker.app.engine\n\nimport kotlin.concurrent.Volatile\n', 1)
    scan(name, s); io.open(OUT + name, 'w', encoding='utf8', newline='\n').write('// Made by ios/port.py from the Android engine. Change it there.\n' + s); n += 1

# ---------- the screens ----------
UI = ROOT + '/app/src/main/java/com/lifetracker/app/ui/'; UOUT = ROOT + '/ios/shared/src/commonMain/kotlin/com/lifetracker/app/ui/'
OWN = {'IconSet.kt', 'WidgetUi.kt', 'SensorUi.kt', 'Gate.kt'}  # written for the iPhone in its own folder
URULES = [
    (r'^import (android\.|java\.|org\.json|androidx\.activity|androidx\.health|androidx\.lifecycle|com\.lifetracker\.app\.(\*|R|Reminder)$|androidx\.compose\.ui\.platform\.LocalContext$)[^\n]*\n', ''),
    (r'androidx\.activity\.compose\.BackHandler', 'BackHandler'), (r'androidx\.lifecycle\.compose\.LifecycleResumeEffect', 'LifecycleResumeEffect'), (r'android\.os\.SystemClock', 'SystemClock'), (r'androidx\.compose\.ui\.platform\.LocalConfiguration', 'com.lifetracker.app.os.LocalConfiguration'),
    (r'java\.time\.LocalTime\.now\(\)', 'hourNow()'), (r'java\.time\.LocalDate\.of', 'LocalDate.of'), (r'java\.time\.LocalDate\.parse\(n\.take\(10\)\)', '(writtenDate(n.take(10)) ?: error("no date"))'), (r'java\.util\.Random\(', 'Random('), (r'java\.io\.File', 'com.lifetracker.app.data.Copy'),
    (r'System\.currentTimeMillis\(\)', 'Native.millis()'),
    (r'System\.nanoTime\(\)', 'Native.uptime()'), (r'android\.Manifest\.permission\.POST_NOTIFICATIONS', '"notes"'), (r'android\.graphics\.Bitmap', 'Pic'), (r'String\.format\(java\.util\.Locale\.US, "%\.2f", x\)', 'fixed(x, 2, false)'), (r'"%d%02d%02d"\.format\(([^,]+), ([^,]+), ([^)]+)\)', r'"${\1}${two(\2)}${two(\3)}"'), (r'"%d%02d"\.format\(([^,]+), ([^)]+)\)', r'"${\1}${two(\2)}"'), (r'String\.format\(java\.util\.Locale\.US, "%\.2f", it\)', 'fixed(it, 2, false)'), (r'"%02d"\.format\(max\(0, v\)\)', 'two(max(0, v))'), (r'\bjava\.time\.Duration\.between\(java\.time\.LocalDateTime\.now\(\), LOCK\.date\(\)\.atStartOfDay\(\)\)\.toMillis\(\)', 'untilDay(LOCK)'),
]
# what an iPhone doesn't have (yet)
NOT_HERE = [('SimpleUi.kt', '        item { Panel { Toggle("Automatic backup"', '        if (st.folder != "") item { Panel { Toggle("Automatic backup"'), ('Intro.kt', '"15 for your home screen, in your theme."', '"Coming in a later version."'), ('MoreUi.kt', '"15 for your home screen, in your theme"', '"Coming in a later version."'),
    ('SimpleUi.kt', '"Install the new one over the old one, without uninstalling. The app also puts a copy aside before it opens your data with a new version."', '"Install the new one over the old one and never delete the app first. It also puts a copy aside before it opens your data with a new version."')]
os.makedirs(UOUT, exist_ok=True); u = 0
for p in sorted(glob.glob(UI + '*.kt')):
    name = os.path.basename(p)
    if name in OWN: continue
    s = io.open(p, encoding='utf8').read()
    for a, b in URULES + RULES: s = re.sub(a, b, s, flags=re.M)
    for f, x, y in NOT_HERE:
        if f == name: assert s.count(x) == 1, (f, x[:60]); s = s.replace(x, y)
    s = re.sub(r'^package com\.lifetracker\.app\.ui\n', 'package com.lifetracker.app.ui\n\nimport com.lifetracker.app.os.*\n', s, count=1)
    scan(name, s); io.open(UOUT + name, 'w', encoding='utf8', newline='\n').write('// Made by ios/port.py from the Android screens. Change it there.\n' + s); u += 1
import shutil
for j in ('ro.json', 'guide.json'): shutil.copy(ROOT + '/app/src/main/assets/' + j, ROOT + '/ios/App/LifeTracker/' + j)
print(n, 'engine files and', u, 'screen files,', 'nothing from Java or Android left' if not bad else '%d places need a look:\n' % len(bad) + '\n'.join(bad)); sys.exit(1 if bad else 0)
