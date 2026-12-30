"""Frames raw 1080x2280 screenshots and builds the pictures in docs/. Usage: python tools/readme_images.py FOLDER_WITH_SCREENSHOTS"""
import math, os, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont
SRC = sys.argv[1]; OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "docs")
LINES = ["#8B4DF0", "#12883D", "#276DF9", "#CC1F42", "#D46E00", "#E6399F", "#007781"]
def font(size, weight=b"Bold"):
    f = ImageFont.truetype("C:/Windows/Fonts/bahnschrift.ttf", size); f.set_variation_by_name(weight); return f
def phone(name, w):
    """One screenshot in a plain black phone body, with transparent corners."""
    s = 2; W = w * s; b = round(W * .028); im = Image.open(f"{SRC}/{name}.png").convert("RGB"); iw = W - 2 * b; ih = round(iw * im.height / im.width)
    body = Image.new("RGBA", (W, ih + 2 * b), (0, 0, 0, 0)); d = ImageDraw.Draw(body); r = round(W * .115)
    d.rounded_rectangle((0, 0, W - 1, ih + 2 * b - 1), r, fill="#4A5558"); d.rounded_rectangle((s, s, W - 1 - s, ih + 2 * b - 1 - s), r - s, fill="#0B0F10")
    m = Image.new("L", (iw, ih), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, iw - 1, ih - 1), r - b, fill=255)
    body.paste(im.resize((iw, ih), Image.LANCZOS), (b, b), m); return body.resize((w, round(body.height / s)), Image.LANCZOS)
def save(im, name):
    im.save(f"{OUT}/{name}", optimize=True); print(name, im.size, os.path.getsize(f"{OUT}/{name}") // 1024, "KB")
def row(name, shots, labels=None, w=300, gap=28):
    if not all(os.path.exists(f"{SRC}/{x}.png") for x in shots): print("skipped, no shots:", name); return
    ps = [phone(s, w) for s in shots]; top = 56 if labels else 0; im = Image.new("RGBA", (len(ps) * (w + gap) - gap, ps[0].height + top), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for i, p in enumerate(ps):
        x = i * (w + gap); im.alpha_composite(p, (x, top))
        if labels:
            f = font(26); tw = d.textlength(labels[i], font=f); c = LINES[i % 7]; d.rounded_rectangle((x + w / 2 - tw / 2 - 18, 0, x + w / 2 + tw / 2 + 18, 42), 21, fill=c); d.text((x + w / 2, 21), labels[i], font=f, fill="white", anchor="mm")
    save(im, name)
def hero():
    s = 2; W, H = 1600, 800; im = Image.new("RGB", (W * s, H * s), "#10181B"); d = ImageDraw.Draw(im)
    # seven lines that swap places on 45 degree bends, as on the app's own map
    order = [[0, 1, 2, 3, 4, 5, 6], [1, 0, 2, 4, 3, 5, 6], [1, 2, 0, 4, 5, 3, 6], [2, 1, 4, 0, 5, 6, 3], [2, 4, 1, 5, 0, 6, 3], [4, 2, 5, 1, 6, 0, 3]]; gap = 46; y0 = 470; xs = [-40, 300, 600, 900, 1200, 1640]
    for k in range(7):
        pts = []
        for j, x in enumerate(xs):
            y = y0 + order[j].index(k) * gap
            if pts: px, py = pts[-1]; dy = abs(y - py); mid = (px + x) / 2; pts += [(mid - dy / 2, py), (mid + dy / 2, y)]
            pts.append((x, y))
        q = [(a * s, b * s) for a, b in pts]
        for wd, c in ((22, "#10181B"), (13, LINES[k])):
            d.line(q, fill=c, width=wd * s, joint="curve")
        for x, y in [(xs[j], y0 + order[j].index(k) * gap) for j in (1, 2, 3, 4)]: d.ellipse([(x - 4) * s, (y - 4) * s, (x + 4) * s, (y + 4) * s], fill="white")
    im = im.resize((W, H), Image.LANCZOS).convert("RGBA"); d = ImageDraw.Draw(im)
    ic = Image.open(f"{OUT}/../tools/icon.png").convert("RGBA").resize((104, 104), Image.LANCZOS); m = Image.new("L", (416, 416), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, 415, 415), 96, fill=255); ic.putalpha(m.resize((104, 104), Image.LANCZOS)); im.alpha_composite(ic, (80, 88))
    d.text((80, 216), "Life Tracker", font=font(96), fill="white"); d.text((82, 330), "See what your good days\nhave in common.", font=font(38, b"SemiBold"), fill="#A9BDB8", spacing=10)
    for n, x, y, w in (("d_tr2", 1230, 92, 300), ("d_log2", 730, 92, 300), ("d_home", 960, 40, 340)):
        p = phone(n, w); sh = Image.new("RGBA", (W, H), (0, 0, 0, 0)); ImageDraw.Draw(sh).rounded_rectangle((x, y + 14, x + w, y + p.height + 14), 40, fill=(0, 0, 0, 150)); im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(20))); im.alpha_composite(p, (x, y)) 
    save(im.convert("RGB"), "hero.png")
hero()
row("daily.png", ["d_home2", "d_log2", "d_tr2", "d_you"], ["Home", "Log a day", "Trends", "You"])
row("editions.png", ["e_pico", "e_lite", "d_home", "h_ace"], ["Pico", "Lite", "Core", "Ace"])
row("themes.png", ["t_spring", "t_lagoon", "t_xmas", "t_borzoi", "t_hall", "t_purple"], w=230, gap=20)
row("play.png", ["g_streak", "h_w1", "g_v3", "i_w1"], ["Streaks", "Achievements", "Versus", "Wrapped"])
row("first-month.png", ["n_try", "n_past", "n_focus", "n_rem"], ["Try something", "Bring your past", "Focus rounds", "Reminders"])
row("profile.png", ["n_prof", "n_cast", "n_scene", "n_who"], ["Your profile", "55 characters", "Pixel scenes", "Your month"])
row("journal.png", ["n_shelf", "n_let", "n_rec", "g_streak"], ["Your shelf", "Letters", "Within reach", "Streaks"])
row("moonshot.png", ["w_flight", "w_tree", "w_focus", "w_sky", "w_debrief"], ["Today", "The tree", "One focus", "The sky", "Debrief"], w=250, gap=22)
row("money.png", ["m_over", "m_bud", "m_subs", "m_aff"], ["Safe to spend", "Plan the month", "Subscriptions", "Can I afford it?"])
