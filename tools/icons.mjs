// Draws the 28 app icons (7 designs, 4 colourings), their launcher entries and IconSet.kt. Run: node tools/icons.mjs [preview.html]
import fs from 'node:fs'
const root = new URL('../app/src/main/', import.meta.url), res = new URL('res/', root)
const R = ['#FF5C6C', '#FF9A3D', '#F7C52B', '#35CE7C', '#2DB9F5', '#5B7CFF', '#B064FF']
const f = n => +n.toFixed(2), rad = a => a * Math.PI / 180, C = 54
const pt = (r, a) => [f(C + r * Math.cos(rad(a))), f(C + r * Math.sin(rad(a)))]
const dot = (x, y, r) => `M${f(x - r)},${f(y)}a${r},${r} 0 1,1 ${2 * r},0a${r},${r} 0 1,1 ${-2 * r},0z`
const arc = (r, a, sweep) => { const [x, y] = pt(r, a), [u, v] = pt(r, a + sweep); return `M${x},${y}A${r},${r} 0 ${sweep > 180 ? 1 : 0},1 ${u},${v}` }
const ell = (cx, cy, rx, ry, rot) => { const c = Math.cos(rad(rot)) * rx, s = Math.sin(rad(rot)) * rx; return `M${f(cx - c)},${f(cy - s)}A${rx},${ry} ${rot} 1,1 ${f(cx + c)},${f(cy + s)}A${rx},${ry} ${rot} 1,1 ${f(cx - c)},${f(cy - s)}z` }
const box = (x, y, w, h, r) => `M${x + r},${y}h${w - 2 * r}a${r},${r} 0 0,1 ${r},${r}v${h - 2 * r}a${r},${r} 0 0,1 ${-r},${r}h${2 * r - w}a${r},${r} 0 0,1 ${-r},${-r}v${2 * r - h}a${r},${r} 0 0,1 ${r},${-r}z`
// each shape: d, s = stroke width (0 = filled), k = which colour, g = runs through the whole palette
const designs = { // b: outlined with the background or hole colour
  lines: ['Lines', ['M30,68 L44,68 L58,54 L78,54', 'M30,58 L40,58 L54,44 L78,44', 'M30,48 L36,48 L50,34 L78,34', 'M34,78 L48,78 L62,64 L78,64'].map((d, i) => ({ d, s: 6, k: [6, 3, 0, 5][i] })).concat({ d: dot(54, 49, 7), s: 0, k: 'hole', b: 1 })],
  rings: ['Rings', [[27, 300], [18, 225], [9, 160]].map(([r, a], i) => ({ d: arc(r, -90, a), s: 6.5, k: [0, 3, 5][i] }))],
  orbit: ['Orbit', [{ d: dot(C, C, 28), s: 2.6, k: 5 }, { d: dot(C, C, 16), s: 2.6, k: 3 }, { d: dot(C, C, 7), s: 0, k: 'core' }, { d: dot(...pt(28, -48), 7), s: 0, k: 0, b: 'bg' }, { d: dot(...pt(28, 150), 4.8), s: 0, k: 4, b: 'bg' }, { d: dot(...pt(16, 75), 5), s: 0, k: 2, b: 'bg' }]],
  bars: ['Bars', [18, 29, 23, 38, 48].map((h, i) => ({ d: box(29.5 + i * 10.3, 78 - h, 7.8, h, 3.9), s: 0, k: [0, 1, 3, 4, 6][i] }))],
  pulse: ['Pulse', [{ d: 'M25,57 L39,57 L46,38 L57,75 L66,49 L70,57 L83,57', s: 6, g: 1, k: 0 }]],
  grid: ['Grid', [...Array(9)].map((_, i) => ({ d: box(30 + i % 3 * 17, 30 + (i / 3 | 0) * 17, 14, 14, 4.5), s: 0, k: [0, 1, 2, 1, 3, 4, 3, 5, 6][i] }))],
  seeds: ['Seeds', [...Array(20)].map((_, i) => { const [x, y] = pt(6.4 * Math.sqrt(i + .35), i * 137.508); return { d: dot(x, y, f(2.8 + i * .09)), s: 0, k: i % 7, ring: i } })],
}
// background, then the colours in turn; core and hole fall back to the first colour and the background
const looks = {
  lines: [['#14161A', R, '#FFFFFF', '#14161A'], ['#F3F2ED', ['#17181A']], ['#0B8A4D', ['#FFFFFF']], ['#2B1B3D', ['#FF7A59', '#FFD9C7']]],
  rings: [['#FFFFFF', R], ['#000000', ['#FFFFFF', '#B8B8B8', '#7A7A7A']], ['#EBE1FD', ['#7A3BE8']], ['#0C2B33', ['#1FC7B4', '#F7B538']]],
  orbit: [['#0B1030', R, '#FFFFFF'], ['#3A3D42', ['#E9E9E6']], ['#062A4A', ['#5CE1FF']], ['#FFF1E8', ['#F23D7F', '#3569F0'], '#3569F0']],
  bars: [['#FFF6E4', R], ['#1B1B1D', ['#6B6B70', '#8A8A8F', '#A9A9AD', '#D0D0D3', '#FFFFFF']], ['#DE3B45', ['#FFFFFF']], ['#E3ECFF', ['#1D3B8B', '#FF7F2E']]],
  pulse: [['#101014', R], ['#FFFFFF', ['#111111']], ['#16240B', ['#B9F227']], ['#3A0F2B', ['#FF5F6D', '#FFC371']]],
  grid: [['#1B1F2A', R], ['#ECEBE7', ['#1D1D1F', '#4A4A4D', '#77777B', '#A3A3A7', '#1D1D1F', '#4A4A4D', '#77777B']], ['#FFEFDB', ['#D46E00']], ['#22183F', ['#57E0A3', '#B79CFF']]],
  seeds: [['#FFFFFF', R], ['#2A2A2C', ['#F5F5F5']], ['#D62E8D', ['#FFFFFF']], ['#FBF0DC', ['#007781', '#F0702F']]],
}
const kinds = [['rainbow', 'Spectrum'], ['mono', 'Monochrome'], ['accent', 'Accent'], ['duo', 'Duotone']]
const xml = '<?xml version="1.0" encoding="utf-8"?>\n', w = (p, s) => fs.writeFileSync(new URL(p, res), s)
for (const dir of ['drawable', 'mipmap-anydpi-v26']) for (const n of fs.readdirSync(new URL(dir + '/', res))) if (/^i_/.test(n)) fs.unlinkSync(new URL(dir + '/' + n, res))
const alias = [], rows = [], cols = [], prev = []
// the first design is the one the app comes with
const order = ['pulse', ...Object.keys(designs).filter(k => k !== 'pulse')]
for (const [id, [label, shapes]] of order.map(k => [k, designs[k]])) kinds.forEach(([kind, kl], v) => {
  const [bg, pal, core, hole] = looks[id][v], name = `i_${id}_${kind}`, n = pal.length; let svg = '', vec = ''
  shapes.forEach((s, i) => {
    const c = s.k === 'core' ? core ?? pal[0] : s.k === 'hole' ? (v ? pal[1] ?? pal[0] : core) : n === 7 ? pal[s.k] : pal[(s.ring === undefined ? i : s.ring < 8 ? 1 : 0) % n], a = s.s ? 'stroke' : 'fill', join = `stroke-linecap="round" stroke-linejoin="round"`
    if (s.g && n > 1) {
      const st = pal.map((x, j) => [f(j / (n - 1)), x])
      vec += `    <path android:strokeWidth="${s.s}" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="${s.d}"><aapt:attr name="android:strokeColor"><gradient android:type="linear" android:startX="25" android:startY="54" android:endX="83" android:endY="54">${st.map(([o, x]) => `<item android:offset="${o}" android:color="${x}" />`).join('')}</gradient></aapt:attr></path>\n`
      svg += `<defs><linearGradient id="${name}" gradientUnits="userSpaceOnUse" x1="25" x2="83" y1="54" y2="54">${st.map(([o, x]) => `<stop offset="${o}" stop-color="${x}"/>`).join('')}</linearGradient></defs><path d="${s.d}" fill="none" stroke="url(#${name})" stroke-width="${s.s}" ${join}/>`
    } else {
      const rim = s.b ? [s.b === 'bg' ? bg : hole ?? bg, 2.5] : null
      vec += `    <path android:${a}Color="${c}"${s.s ? ` android:strokeWidth="${s.s}" android:strokeLineCap="round" android:strokeLineJoin="round"` : rim ? ` android:strokeColor="${rim[0]}" android:strokeWidth="${rim[1]}"` : ''} android:pathData="${s.d}" />\n`
      svg += `<path d="${s.d}" ${s.s ? `fill="none" stroke="${c}" stroke-width="${s.s}" ${join}` : `fill="${c}"${rim ? ` stroke="${rim[0]}" stroke-width="${rim[1]}"` : ''}`}/>`
    }
  })
  w(`drawable/${name}.xml`, `${xml}<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n${vec}</vector>\n`)
  w(`mipmap-anydpi-v26/${name}.xml`, `${xml}<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n    <background android:drawable="@color/${name}" />\n    <foreground android:drawable="@drawable/${name}" />\n    <monochrome android:drawable="@drawable/${name}" />\n</adaptive-icon>\n`)
  // the first entry keeps the old component name, so an icon already on the home screen survives the update
  const first = !alias.length, comp = first ? '.MainActivity' : `.icon.${label}${kl}`
  cols.push(`    <color name="${name}">${bg}</color>`)
  alias.push(`        <activity-alias android:name="${comp}" android:targetActivity=".AppActivity" android:exported="true" android:enabled="${first}" android:icon="@mipmap/${name}" android:roundIcon="@mipmap/${name}" android:label="Life Tracker">
            <intent-filter><action android:name="android.intent.action.MAIN" /><category android:name="android.intent.category.LAUNCHER" /></intent-filter>
            <meta-data android:name="android.app.shortcuts" android:resource="@xml/shortcuts" />
        </activity-alias>`)
  // until 1.11.3 this look had its own entry. It stays, switched off, for phones where it is the one in use
  if (first) alias.push(alias[0].replace('".MainActivity"', `".icon.${label}${kl}"`).replace('android:enabled="true"', 'android:enabled="false"'))
  rows.push(`    Ico("${comp}", "${label}", "${kl}", R.drawable.${name}, Color(0xFF${bg.slice(1)})),`)
  prev.push(`<svg viewBox="18 18 72 72" width="130"><circle cx="54" cy="54" r="36" fill="${bg}"/>${svg}</svg>${v === 3 ? '<br>' : ''}`)
})
w('values/icons.xml', `${xml}<resources>\n${cols.join('\n')}\n</resources>\n`)
const mf = new URL('AndroidManifest.xml', root), m = fs.readFileSync(mf, 'utf8')
if (!m.includes('<!-- icons:start -->')) throw new Error('no icon markers in the manifest')
fs.writeFileSync(mf, m.replace(/<!-- icons:start -->[\s\S]*<!-- icons:end -->/, `<!-- icons:start -->\n${alias.join('\n')}\n        <!-- icons:end -->`))
fs.writeFileSync(new URL('java/com/lifetracker/app/ui/IconSet.kt', root), `package com.lifetracker.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.lifetracker.app.R

/** One launcher icon. Written by tools/icons.mjs, so change it there. */
class Ico(val alias: String, val design: String, val look: String, @DrawableRes val art: Int, val bg: Color)
val ICONS = listOf(
${rows.join('\n')}
)
`)
if (process.argv[2]) fs.writeFileSync(process.argv[2], `<body style="background:#cfd6d3;margin:20px">${prev.join('')}`)
console.log(rows.length, 'icons')
