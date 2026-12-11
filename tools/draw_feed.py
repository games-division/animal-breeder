"""
Draw the trough's feed texture (16x16, original): mixed grain and seed speckles on a straw base, so a filling trough
reads as animal feed and can't be mistaken for the composter's compost.
Usage: uv run --with pillow python -I tools/draw_feed.py <out.png>
"""
import random
import sys
from PIL import Image

BASE = [(176, 138, 74), (166, 128, 66), (186, 148, 82)]
SPECKS = [((217, 180, 90), 0.20), ((232, 211, 154), 0.12), ((122, 154, 58), 0.07), ((122, 90, 46), 0.10), ((96, 70, 36), 0.05)]

rnd = random.Random(42)
img = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        c = rnd.choice(BASE)
        r = rnd.random()
        acc = 0.0
        for col, p in SPECKS:
            acc += p
            if r < acc:
                c = col
                break
        img.putpixel((x, y), c + (255,))
# a few two-pixel grains so it reads as kernels, not noise
for _ in range(10):
    x, y = rnd.randrange(15), rnd.randrange(16)
    col = rnd.choice([(229, 196, 104), (240, 222, 170)])
    img.putpixel((x, y), col + (255,))
    img.putpixel((x + 1, y), tuple(int(v * 0.85) for v in col) + (255,))
img.save(sys.argv[1])
