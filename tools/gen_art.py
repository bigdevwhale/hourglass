"""Draws Hourglass's art with the Codex CLI image tool (pattern from tincture/caregotchi).

Codex saves images into ~/.codex/generated_images/<session>/; the run's own image is copied to art/raw/<id>.png.
Already present images are skipped. Jobs run 4 at a time. tools/pack_art.py then makes the app's webp files.

    python tools/gen_art.py                 # everything missing
    python tools/gen_art.py ev_run medal_quit   # only these
"""
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "art" / "raw"
GEN = Path.home() / ".codex" / "generated_images"

HEAD = "Use your image generation tool to create ONE image. Do nothing else (no file copying, no code).\n\n"

LOOK = ("Look: like a real antique book illustration by a skilled human engraver, not a generated picture: restrained, calm, believable; "
        "ONE main subject with a quiet empty background; nothing random added for decoration (no swirls, no rays, no flourishes, no stars or sparkles).")

# Event cards: an engraving on the card's own cream paper, so it sits on the card without a box.
VIG = HEAD + """Image: a small square vignette illustration for a card in a calm, thoughtful life-simulation game. Square 1:1.
Style: a vintage 19th-century copperplate engraving: fine dark sepia-brown ink lines with delicate cross-hatching, on plain warm cream paper (exactly #EFE5D0) that fills the whole image. A soft, sparse hand-tinted watercolour wash in at most three muted colours (faded ochre, dusty rose, grey sage) on parts of the subject only. The subject sits in the centre and fades softly into the plain cream paper towards the edges (a vignette): no frame, no border, no box, no shadow at the edges, no paper texture stains.
{look}
No text, no letters, no numbers, no signature. People, if any, have exactly two arms and two hands. Objects, food and buildings have no faces.
Subject: {s}"""

PORTRAIT = HEAD + """Image: a head-and-shoulders portrait for a character card in a calm life-simulation game. Square 1:1.
Style: a vintage 19th-century copperplate engraving portrait: fine dark sepia-brown ink lines with delicate cross-hatching, on plain warm cream paper (exactly #EFE5D0) that fills the whole image; a soft, sparse hand-tinted watercolour wash in muted colours on the face, hair and clothes. The bust is centred and fades into the plain cream paper at the shoulders (an oval vignette): no frame, no border.
Head and shoulders only: NO hands, no arms visible, nothing held. A kind, natural, believable face with a calm expression, looking slightly to the side. A real person, not a caricature.
{look}
No text, no letters, no numbers, no signature.
Person: {s}"""

MEDAL = HEAD + """Image: a single antique medal for an achievement in a calm life-simulation game, seen straight on. Square 1:1.
The round medal fills the image almost edge to edge (a thin margin), on a plain flat very dark charcoal background (exactly #16181E).
Style: a realistic old struck brass and bronze medal with a raised rim and a fine beaded border, warm worn metal with soft patina, gentle believable light from the upper left, embossed low-relief design in the centre: {s}
{look}
No text, no letters, no numbers, no ribbon. Figures, if any, have exactly two arms."""

BG = HEAD + """Image: a background for a calm mobile game screen, portrait 2:3, filling the whole image edge to edge (no frame, no border).
Scene: a dark old walnut writing desk at night, seen from the front and slightly above. An old brass desk lamp stands at the top left edge and casts a warm soft pool of light onto the upper part of the desk; the wall behind is dark with faint old wallpaper. The large CENTRE of the image (from 20% to 90% of the height) is the calm, plain, dark polished wooden desk surface with almost no detail – a big hourglass and buttons will be placed over it. At the far edges, in deep shadow: the corner of an old book, a pen. The bottom is dark.
Style: a vintage painterly illustration, flat calm shapes, gentle grain. DARK and LOW in contrast, like a room at night lit by one warm lamp: deep shadows, muted colours, no bright areas except the soft lamp glow.
Palette: dark walnut brown, charcoal, deep umber, warm brass, a little amber lamp light.
{look}
No people, no hourglass, no text, no letters, no numbers, no signature."""

EVENTS = {
    "run": "a pair of worn running shoes on a park path with a few autumn leaves, a park bench behind.",
    "promo": "an office desk at night: a desk lamp, piles of papers, an old telephone, a dark city window behind.",
    "dog": "a small scruffy stray puppy sitting on the steps by the door of an apartment building, looking up.",
    "cig": "a single cigarette with a thin curl of smoke resting on a balcony railing at night, a cigarette pack beside it.",
    "cough": "a doctor's lightbox on a wall showing a chest X-ray, a stethoscope on the desk below.",
    "love": "two coffee cups on a small round cafe table by a window in the evening, two chairs pulled close together.",
    "kids": "a wooden baby crib with a knitted blanket and a soft toy rabbit in a sunny room.",
    "abroad": "an open old suitcase with folded clothes, a passport and an envelope with foreign stamps beside a small globe.",
    "burger": "a burger and fries on a paper tray on a diner counter.",
    "gym": "a pair of iron dumbbells and a jump rope on a wooden gym floor.",
    "moto": "a classic motorcycle parked on an empty country road at sunset.",
    "bar": "two glasses of beer and a bottle on a wooden bar counter, two bar stools.",
    "quiet": "an armchair by a window in the evening, a single cup of tea on a side table, an empty second chair.",
    "checkup": "a blood pressure cuff, a clipboard and a stethoscope on a doctor's desk.",
    "burnout": "a cluttered desk late at night: a laptop, three empty coffee cups, a wall clock showing a late hour.",
    "meditate": "a round meditation cushion on a wooden floor by a window at dawn, a small potted plant.",
    "pants": "a pair of trousers hanging over a chair back and a tailor's tape measure.",
    "retire": "a bouquet of flowers and a cake on an office desk with an empty chair pushed in.",
    "grand": "a baby rattle and tiny knitted booties lying next to a pair of old reading glasses.",
    "widow": "an empty park bench under a bare tree in late autumn, a single hat left on it.",
    "wine": "a glass of red wine and a bottle on a table next to a folded magazine.",
    "phone": "a smartphone glowing on a pillow in a dark bedroom, an alarm clock on the bedside table.",
    "bike": "a city bicycle leaning against a lamppost on a quiet street in the morning.",
    "marathon": "a race number pinned to a running shirt and a finisher's medal on a ribbon lying on it.",
    "city": "a small wooden cottage at the edge of a pine forest, smoke from the chimney.",
    "sauna": "a wooden sauna bucket with a ladle and a birch whisk on a slatted bench.",
    "ikigai": "a straw hat and a basket of green bitter melons on a garden path by a traditional Okinawan house with a red tile roof.",
    "crisis": "an old wooden signpost with three blank arrows at a crossroads on an open road.",
    "relapse": "an ashtray and a crumpled cigarette pack on a rainy windowsill.",
    "winter": "running shoes by a door next to snow boots, a frosty window above.",
    "fad": "a bowl of buckwheat, a tape measure and old bathroom scales.",
    "ice": "a pair of walking poles and a loaf of bread on an icy step in winter.",
    "bench": "a wooden bench by the entrance of an old apartment building with flower beds.",
    "interview": "an old-fashioned microphone, a folded newspaper and a cup of tea on a table (no readable text).",
    "volunteer": "a dog leash and a metal bowl by the door of a kennel at an animal shelter.",
    "night": "a factory gate at night under a single lamp, a thermos on a bench.",
    "cook": "a pot of pasta, a wooden spoon, fresh tomatoes and basil on a kitchen table.",
    "calm": "a hammock between two apple trees in a quiet summer garden.",
    "pressure": "a blood pressure monitor and a pill box with seven small compartments (no letters).",
    "diabetes": "a glucose meter beside a plate of fresh vegetables.",
    "heart": "an anatomical human heart drawn like a plate in an old medical textbook.",
    "cancer": "a hospital window with a vase of flowers on the sill and a chair beside it.",
    "liver": "an anatomical human liver drawn like a plate in an old medical textbook, an empty glass beside it.",
    "copd": "anatomical human lungs drawn like a plate in an old medical textbook.",
    "knee": "a wooden walking cane leaning against the bottom of an old staircase.",
}

PEOPLE = {
    "andrey": "a tired Russian man of 42 with short hair and stubble, in a worn jacket over a sweater.",
    "hanako": "a Japanese woman of 30 in a white office blouse, black hair tied back, slightly tired eyes.",
    "jake": "an American young man of 25 in a hoodie, short beard, relaxed.",
    "marta": "a German woman of 65 with short grey hair and a knitted cardigan, a gentle quiet smile.",
    "aigul": "a Kazakh young woman of 19, a student, a long dark braid over her shoulder, bright eyes.",
    "luca": "an Italian man of 50 with a moustache and greying hair, an open-collared shirt, warm smile.",
    "olu": "a Nigerian man of 28 in a sports top, short hair, a bright friendly smile.",
}

MEDALS = {
    "hundred": "an ancient wide oak tree with a full crown.",
    "forecast": "an hourglass inside a laurel wreath.",
    "twin": "two identical human profiles facing each other.",
    "quit": "a cigarette broken in two.",
    "active": "a running human figure in mid-stride.",
    "blue": "a small island with a palm under a calm sea, the sea in faded blue enamel.",
    "joy": "a heart inside a wreath of olive leaves.",
    "underdog": "a small sprout breaking through a cracked stone.",
    "bright": "a single burning candle.",
    "grand": "a bird's nest with three fledglings.",
    "moved": "a sailing ship on waves.",
    "marathon": "a winged sandal.",
    "daily": "the sun rising over a flat horizon.",
    "ten": "a small hourglass surrounded by a ring of ten tiny hourglasses.",
}

JOBS = {"bg_desk": BG.format(look=LOOK)}
for k, s in EVENTS.items():
    JOBS["ev_" + k] = VIG.format(look=LOOK, s=s)
for k, s in PEOPLE.items():
    JOBS["person_" + k] = PORTRAIT.format(look=LOOK, s=s)
for k, s in MEDALS.items():
    JOBS["medal_" + k] = MEDAL.format(look=LOOK, s=s)

# The hourglass itself: the app pours its own sand into the glass, so the inside of the glass is flat magenta
# (cut out as a mask) and the background flat green (cut away).
GLASS = HEAD + """Image: a beautiful antique hourglass for a calm game, portrait 2:3. The hourglass stands upright, seen EXACTLY from the front at eye level, perfectly left-right symmetric, centred, filling about 92% of the image height with a small even margin.
Design: {design}
The glass is two classic smooth bulbs joined by a very narrow neck exactly in the middle of the height, the bulbs wide and rounded.
CRITICAL for the game: the glass is EMPTY – no sand at all. The WHOLE inside of the glass (both bulbs and the neck) is filled with ONE perfectly flat, uniform pure magenta colour (#FF00FF): no shading, no gradient, no reflections, no highlights, no texture inside it. The glass outline is a thin clean edge. Nothing (no posts, no frame parts) passes in front of the glass.
The background around the hourglass is ONE perfectly flat, uniform pure green (#00FF00), no shadow, no floor, no gradient.
Style: a realistic, finely painted vintage object with believable warm light from the upper left, like a real antique, not a generated picture; muted, restrained colours.
No text, no letters, no numbers, no signature."""
JOBS["glass_a"] = GLASS.format(design="two thick round caps of dark carved walnut wood with thin brass rims at the top and bottom, joined by three slim turned walnut columns with brass rings (one column on the left, one on the right, the third hidden behind the glass).")
JOBS["glass_b"] = GLASS.format(design="an ornate old brass frame: round brass caps with fine engraved bands and small ball feet at the bottom, and two slim twisted brass columns on the left and right.")

TEX = HEAD + """Image: a seamless-looking flat texture, square 1:1, seen straight on, evenly lit, filling the whole image edge to edge, no objects, no vignette, no frame, no text.
Texture: {t}"""
JOBS["tex_paper"] = TEX.format(t="old warm cream paper (around #EFE5D0) with very faint fibres and the slightest uneven tone, almost plain, no stains, no folds.")
JOBS["tex_brass"] = TEX.format(t="softly brushed warm antique brass metal with fine horizontal brushing lines and a gentle patina, mid tone around #B8935A, no scratches, no rivets.")
JOBS["tex_leather"] = TEX.format(t="smooth dark book-binding leather, deep warm brown-black (around #241C17), with a very fine natural grain, evenly lit, very low contrast.")

# The launcher icon: big simple shapes, readable at 48 px; the launcher crops to a circle or squircle,
# so the hourglass stays inside the middle 60 %.
ICON = HEAD + """Image: an app icon, square 1:1, the picture fills the whole square edge to edge (no border, no rounded corners, no text, no letters, no numbers).
Subject: {s}
Background: {bg}
Composition: the hourglass is centred, upright, seen straight from the front, and fits inside the middle 60% of the square (generous empty margin all round), so it survives a circular crop.
Style: a finely painted vintage object with warm believable light from the upper left, like a real antique, not a generated picture; big clear shapes that read at small size; muted, restrained colours; nothing else in the picture, no sparkles, no rays."""
JOBS["icon_a"] = ICON.format(
    s="an antique brass hourglass with engraved round caps and two slim twisted brass columns; the top bulb is half full of warm golden sand, a thin stream falls, and the bottom bulb holds a small pile of sand in soft layers of gold, rose and ash grey.",
    bg="a calm deep walnut-brown to near-black background with a soft warm glow behind the hourglass, as if lit by a desk lamp.")
JOBS["icon_b"] = ICON.format(
    s="a simple elegant brass hourglass, bold silhouette, clear glass, golden sand: the top bulb half full, the bottom bulb with a neat pile of sand in three soft colour layers (gold, dusty rose, ash).",
    bg="a flat deep oxblood-brown background with a very subtle vignette.")


def image_of(output):
    m = re.search(r"session id:\s*([0-9a-f-]+)", output)
    if not m:
        return None
    pngs = sorted((GEN / m.group(1)).glob("*.png"), key=lambda p: p.stat().st_mtime)
    return pngs[-1] if pngs else None


def run(name):
    dst = OUT / f"{name}.png"
    if dst.exists():
        print("skip", name, flush=True)
        return
    cmd = [shutil.which("codex.cmd") or shutil.which("codex") or "codex", "exec", "--skip-git-repo-check", "--sandbox", "read-only", "-"]
    r = None
    for _ in range(2):
        r = subprocess.run(cmd, input=JOBS[name], text=True, encoding="utf-8", errors="replace", capture_output=True, cwd=str(ROOT))
        p = image_of((r.stdout or "") + (r.stderr or ""))
        if p is not None:
            shutil.copy(p, dst)
            print("ok", name, flush=True)
            return
    print("FAIL", name, (r.stdout or "")[-300:], (r.stderr or "")[-300:], flush=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    want = sys.argv[1:]
    names = [k for k in JOBS if k in want] if want else list(JOBS)
    with ThreadPoolExecutor(4) as ex:
        list(ex.map(run, names))


if __name__ == "__main__":
    main()
