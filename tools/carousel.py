"""Promo carousel for posts: 1080x1350 slides in the app's look (walnut, brass, Prata + Alegreya Sans), real screens.

    python tools/carousel.py        # → docs/promo/carousel-1..5.png (screens from app/build/art/screens-ru)
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SCR = ROOT / "app/build/art/screens-ru"
OUT = ROOT / "docs/promo"
FONT = ROOT / "app/src/main/res/font"
W, H = 1080, 1350
BG_TOP, BG_BOT = (42, 31, 24), (14, 9, 6)
INK, MUTED, BRASS, BRASS_LIGHT, SAND = (240, 230, 210), (190, 172, 145), (184, 147, 90), (230, 203, 146), (221, 185, 122)


def font(name, size):
    return ImageFont.truetype(str(FONT / name), size)


def background():
    im = Image.new("RGB", (W, H))
    d = ImageDraw.Draw(im)
    for y in range(H):
        k = y / H
        d.line([(0, y), (W, y)], fill=tuple(int(a + (b - a) * k) for a, b in zip(BG_TOP, BG_BOT)))
    # a warm lamp glow from the upper left
    glow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(glow).ellipse([-300, -380, 700, 520], fill=110)
    glow = glow.filter(ImageFilter.GaussianBlur(160))
    im = Image.composite(Image.new("RGB", (W, H), (120, 82, 40)), im, glow.point(lambda v: v * 0.55))
    return im


def wrap(d, text, f, width):
    lines, cur = [], ""
    for word in text.split():
        t = (cur + " " + word).strip()
        if d.textlength(t, font=f) <= width:
            cur = t
        else:
            lines.append(cur); cur = word
    lines.append(cur)
    return lines


def text_block(im, title, sub, y, title_size=68):
    d = ImageDraw.Draw(im)
    ft, fs = font("prata.ttf", title_size), font("sans_regular.ttf", 38)
    for line in wrap(d, title, ft, W - 140):
        d.text((W / 2, y), line, font=ft, fill=INK, anchor="ma"); y += int(title_size * 1.22)
    if sub:
        y += 14
        for line in wrap(d, sub, fs, W - 180):
            d.text((W / 2, y), line, font=fs, fill=MUTED, anchor="ma"); y += 50
    return y


def phone(im, shot, top, height, crop=None):
    """A screen with rounded corners, a thin brass rim and a soft shadow."""
    s = Image.open(SCR / f"{shot}.png").convert("RGB")
    if crop:
        w0, h0 = s.size
        s = s.crop((int(crop[0] * w0), int(crop[1] * h0), int(crop[2] * w0), int(crop[3] * h0)))
    k = min(height / s.height, (W - 120) / s.width)
    s = s.resize((int(s.width * k), int(s.height * k)), Image.LANCZOS)
    x = (W - s.width) // 2
    r = 38
    mask = Image.new("L", s.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, s.width - 1, s.height - 1], r, fill=255)
    shadow = Image.new("L", (W, H), 0)
    ImageDraw.Draw(shadow).rounded_rectangle([x + 6, top + 22, x + s.width + 6, top + s.height + 22], r, fill=150)
    shadow = shadow.filter(ImageFilter.GaussianBlur(26))
    im.paste(Image.new("RGB", (W, H), (0, 0, 0)), (0, 0), shadow)
    im.paste(s, (x, top), mask)
    ImageDraw.Draw(im).rounded_rectangle([x - 2, top - 2, x + s.width + 1, top + s.height + 1], r + 2, outline=BRASS, width=3)


def dots(im, n, i):
    d = ImageDraw.Draw(im)
    gap, rad = 26, 7
    x0 = W / 2 - gap * (n - 1) / 2
    for k in range(n):
        c = BRASS_LIGHT if k == i else (90, 74, 56)
        d.ellipse([x0 + k * gap - rad, H - 56 - rad, x0 + k * gap + rad, H - 56 + rad], fill=c)


def brand(im):
    d = ImageDraw.Draw(im)
    d.text((W / 2, 64), "ПЕСОЧНЫЕ ЧАСЫ", font=font("sans_medium.ttf", 30), fill=BRASS_LIGHT, anchor="ma")


SLIDES = [
    # cover: the hourglass itself, cropped from the home screen
    dict(title="Сколько лет дают ваши привычки?", sub="Игра о том, как обычные привычки меняют продолжительность жизни",
         shot="01-home", crop=(0.04, 0.07, 0.96, 0.70), cover=True),
    dict(title="Расскажите о себе", sub="Возраст, страна, питание и привычки. Часы покажут, сколько в среднем живут такие, как вы",
         shot="04-verdict", crop=(0.0, 0.17, 1.0, 0.62)),
    dict(title="Каждые пять лет – выбор", sub="Бросить курить, завести собаку, перестать работать по ночам",
         shot="19-play-dog", crop=(0.0, 0.56, 1.0, 0.99)),
    dict(title="Ваш близнец ничего не меняет", sub="Он живёт с той же судьбой. Однажды игра сообщит, что его не стало",
         shot="11-twin", crop=(0.02, 0.27, 0.98, 0.68)),
    dict(title="Песочные часы", sub="Каждая прожитая жизнь встаёт на полку. Бесплатно, без рекламы и аккаунта",
         shot="13-shelf", crop=(0.0, 0.10, 1.0, 0.78)),
]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for i, sl in enumerate(SLIDES):
        im = background()
        if sl["title"] != "Песочные часы": brand(im)
        if sl.get("cover"):
            y = text_block(im, sl["title"], sl["sub"], 150, 80)
            s = Image.open(SCR / f"{sl['shot']}.png").convert("RGB")
            w0, h0 = s.size
            c = sl["crop"]
            s = s.crop((int(c[0] * w0), int(c[1] * h0), int(c[2] * w0), int(c[3] * h0)))
            hh = H - y - 150
            s = s.resize((int(s.width * hh / s.height), hh), Image.LANCZOS)
            # melt the crop's edges into the background
            m = Image.new("L", s.size, 0)
            ImageDraw.Draw(m).rectangle([50, 30, s.width - 50, s.height - 30], fill=255)
            m = m.filter(ImageFilter.GaussianBlur(40))
            im.paste(s, ((W - s.width) // 2, y + 40), m)
        else:
            y = text_block(im, sl["title"], sl["sub"], 140)
            top = y + 40
            phone(im, sl["shot"], top, H - top - 110, sl.get("crop"))
        dots(im, len(SLIDES), i)
        im.save(OUT / f"carousel-{i + 1}.png", optimize=True)
    print("ok", OUT)


if __name__ == "__main__":
    main()
