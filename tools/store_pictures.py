"""The eight pictures for Google Play, 1080 x 1920, from the raw screenshots of tools/tour/stores.py.  python tools/store_pictures.py RAW_FOLDER OUT_FOLDER
Two lines swap places from picture to picture and go on in the next one, so the row in the store reads as one route. No phone frames: Google doesn't want them."""
import os, sys
from PIL import Image, ImageDraw, ImageFont
RAW, OUT = sys.argv[1], sys.argv[2]; W, H = 1080, 1920; INK = "#101014"; S = 2
SHOTS = [ # screenshot, line colour, English, Romanian: headline and one line below it
    ("answer", "#8B4DF0", ("Does it really\nhelp you?", "Test one change, then open the answer"), ("Chiar te ajută?", "Încerci o schimbare, apoi afli răspunsul")),
    ("log", "#D46E00", ("A whole day\nin a few taps", "Or in one sentence"), ("Toată ziua,\ndin câteva atingeri", "Sau într-o singură propoziție")),
    ("money", "#0E9F7E", ("What you can\nstill spend today", "Without connecting your bank"), ("Cât mai poți\ncheltui azi", "Fără să-ți conectezi banca")),
    ("trends", "#276DF9", ("What goes with\nyour good days", "Found in your own days"), ("Ce au în comun\nzilele tale bune", "Aflat din propriile tale zile")),
    ("lab2", "#E6399F", ("You try it.\nThe days decide", "The app picks when, so it's a fair test"), ("Tu încerci,\nzilele hotărăsc", "Aplicația trage la sorți când")),
    ("moon", "#FF6F4F", ("One big goal,\nin small steps", "Hold one task, and the next one opens"), ("Un obiectiv mare,\nîn pași mici", "Ții o sarcină și se deschide următoarea")),
    ("profile", "#8482DC", ("Your days\ngive you a name", "A new one every month"), ("Zilele tale\nîți dau un nume", "Altul în fiecare lună")),
    ("home", "#12A150", ("Everything is free", "No ads, no account, no subscription"), ("Totul e gratuit", "Fără reclame, fără cont, fără abonament"))]
# where a scrolled page starts, so that no half card is left at the top
FROM = {("en", "lab2"): 193, ("ro", "lab2"): 320}
def font(size, weight): f = ImageFont.truetype("C:/Windows/Fonts/bahnschrift.ttf", size); f.set_variation_by_name(weight); return f
def line(d, pts, c, w):
    d.line([(x * S, y * S) for x, y in pts], fill=c, width=w * S, joint="curve")
for lang, k in (("en", 2), ("ro", 3)):
    o = os.path.join(OUT, "play-" + lang); os.makedirs(o, exist_ok=True); row = []
    for i, shot in enumerate(SHOTS):
        head, sub = shot[k]; c = shot[1]; past = SHOTS[i - 1][1] if i else c; im = Image.new("RGB", (W * S, H * S), INK); d = ImageDraw.Draw(im)
        # the line comes in low on the left with the colour of the picture before, changes at a stop and leaves on the right at the same height
        y0, y1 = 452, 330; line(d, [(-20, y0), (90, y0)], past, 16); line(d, [(90, y0), (W - 250, y0), (W - 250 + (y0 - y1), y1), (W + 20, y1)] if i % 2 == 0 else [(90, y0), (W + 20, y0)], c, 16)
        if i % 2: d.rectangle((0, (y0 - 20) * S, 200 * S, (y0 + 20) * S), fill=INK); line(d, [(-20, y1), (40, y1), (40 + (y0 - y1), y0), (W + 20, y0)], c, 16); line(d, [(-20, y1), (30, y1)], past, 16)
        sx, sy = (90, y0) if i % 2 == 0 else (40 + (y0 - y1), y0)
        im = im.resize((W, H), Image.LANCZOS); d = ImageDraw.Draw(im)
        raw = Image.open(f"{RAW}/{lang}/{shot[0]}.png").convert("RGB"); raw = raw.crop((0, FROM.get((lang, shot[0]), 78), raw.width, raw.height)); w = 860; raw = raw.resize((w, round(w * raw.height / raw.width)), Image.LANCZOS); top = 540; raw = raw.crop((0, 0, w, H - top))
        m = Image.new("L", (w * 2, (H - top) * 2), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w * 2 - 1, (H - top) * 2 + 200), 104, fill=255); im.paste(raw, ((W - w) // 2, top), m.resize((w, H - top), Image.LANCZOS))
        size = 96
        while max(d.textlength(t, font=font(size, "Bold")) for t in head.split("\n")) > W - 180: size -= 2
        f = font(size, "Bold"); two = "\n" in head; y = 58 if two else 128; d.multiline_text((90, y), head, font=f, fill="white", spacing=26); b = d.multiline_textbbox((90, y), head, font=f, spacing=26)[3]
        g = 44
        while d.textlength(sub, font=font(g, "SemiBold")) > W - 180: g -= 1
        d.text((90, b + 22), sub, font=font(g, "SemiBold"), fill="#C9CAE0")
        im.save(f"{o}/{i + 1}-{shot[0]}.png", optimize=True); row.append(im.resize((324, 576), Image.LANCZOS)); assert os.path.getsize(f"{o}/{i + 1}-{shot[0]}.png") < 8 * 2**20
    s = Image.new("RGB", (len(row) * 324, 576)); [s.paste(x, (j * 324, 0)) for j, x in enumerate(row)]; s.save(f"{o}/../row-{lang}.png"); print(lang, len(row), "pictures")
