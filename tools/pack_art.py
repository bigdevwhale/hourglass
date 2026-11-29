"""Packs art/raw/*.png into the app's assets as webp: events and people 320 px, medals 280 px (corners cut round), the desk 1080 px wide.

    python tools/pack_art.py
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RAW = ROOT / "art" / "raw"
OUT = ROOT / "app" / "src" / "main" / "assets" / "art"


def save(img, rel, q=86):
    dst = OUT / f"{rel}.webp"
    dst.parent.mkdir(parents=True, exist_ok=True)
    img.save(dst, "WEBP", quality=q, method=6)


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
        elif name == "bg_desk":
            w, h = im.size
            save(im.resize((1080, int(h * 1080 / w)), Image.LANCZOS), "bg", 80)
    print("packed", len(list(OUT.rglob("*.webp"))))


if __name__ == "__main__":
    main()
