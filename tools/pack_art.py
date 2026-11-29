"""Packs art/raw/*.png into the app's assets as webp: events and people 320 px, medals 280 px (corners cut round), the desk 1080 px wide.

    python tools/pack_art.py
"""
from pathlib import Path
import json
import sys
from PIL import Image, ImageDraw
import numpy as np

GLASS = sys.argv[1] if len(sys.argv) > 1 else "glass_b"

ROOT = Path(__file__).resolve().parent.parent
RAW = ROOT / "art" / "raw"
OUT = ROOT / "app" / "src" / "main" / "assets" / "art"


def save(img, rel, q=86):
    dst = OUT / f"{rel}.webp"
    dst.parent.mkdir(parents=True, exist_ok=True)
    img.save(dst, "WEBP", quality=q, method=6)


def glass(im):
    """The hourglass frame with the background and the inside of the glass cut out, and the glass profile:
    for each row of the glass, its left and right edge (fractions of the image), so the app can pour sand by volume."""
    W = 720
    im = im.resize((W, int(im.height * W / im.width)), Image.LANCZOS)
    a = np.asarray(im).astype(int)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    magenta = (r > 170) & (b > 170) & (g < 110)
    green = (g > 170) & (r < 120) & (b < 120)
    # soften: semi-green fringe pixels get partial alpha and lose the green cast
    spill = (g > np.maximum(r, b) + 30) & ~green
    out = np.dstack([r, g, b, np.full_like(r, 255)])
    out[..., 1] = np.where(spill, np.maximum(r, b), g)
    out[..., 3] = np.where(green | magenta, 0, np.where(spill, 140, 255))
    frame = Image.fromarray(out.astype(np.uint8), "RGBA")
    save(frame, "glass_frame", 90)
    h = a.shape[0]
    rows = []
    for y in range(h):
        xs = np.nonzero(magenta[y])[0]
        if len(xs) >= 1:
            rows.append([round(y / h, 5), round(xs.min() / W, 5), round((xs.max() + 1) / W, 5)])
    # the neck: the narrowest row in the middle third
    mid = [i for i, rw in enumerate(rows) if 0.3 < (rw[0] - rows[0][0]) / (rows[-1][0] - rows[0][0]) < 0.7]
    neck = min(mid, key=lambda i: rows[i][2] - rows[i][1])
    (OUT / "glass.json").write_text(json.dumps({"aspect": W / h, "neck": neck, "rows": rows}))
    print("glass rows", len(rows), "neck", neck, rows[neck])


def main():
    for p in sorted(RAW.glob("*.png")):
        im = Image.open(p).convert("RGB")
        name = p.stem
        if name.startswith("ev_"):
            save(im.resize((320, 320), Image.LANCZOS), "ev/" + name[3:])
        elif name.startswith("person_"):
            save(im.resize((320, 320), Image.LANCZOS), "person/" + name[7:])
        elif name.startswith("medal_"):
            # crop to the coin: the medal fills the image, trim the thin margin
            w, h = im.size
            m = int(w * 0.02)
            im = im.crop((m, m, w - m, h - m)).resize((280, 280), Image.LANCZOS)
            save(im, "medal/" + name[6:])
        elif name == GLASS:
            glass(im)
        elif name.startswith("tex_"):
            save(im.resize((512, 512), Image.LANCZOS), "tex/" + name[4:], 84)
        elif name == "bg_desk":
            w, h = im.size
            save(im.resize((1080, int(h * 1080 / w)), Image.LANCZOS), "bg", 80)
    print("packed", len(list(OUT.rglob("*.webp"))))


if __name__ == "__main__":
    main()
