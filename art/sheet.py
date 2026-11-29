import sys, glob, os
from PIL import Image
d, out = sys.argv[1], sys.argv[2]
keys = sys.argv[3:]
fs = [f for f in sorted(glob.glob(d + '/*.png')) if any(os.path.basename(f).startswith(k) for k in keys)]
ims = [Image.open(f).convert('RGB') for f in fs]
h = 900; ims = [i.resize((int(i.width * h / i.height), h)) for i in ims]
s = Image.new('RGB', (sum(i.width for i in ims) + 10 * (len(ims) - 1), h), 'white'); x = 0
for i in ims: s.paste(i, (x, 0)); x += i.width + 10
s.save(out)
