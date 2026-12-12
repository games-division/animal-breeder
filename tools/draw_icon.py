"""
Draw the Animal Breeder icon: the Breeder trough as Minecraft-style isometric voxels (its real shape, 16 px long and
10 wide), with original plank and feed textures, and pixel love hearts floating above. All original art.
Usage: uv run --with pillow python -I tools/draw_icon.py <feed.png> <out_dir> [scene]
(scene: on a patch of grass under a sky gradient)
"""
import random
import sys
from PIL import Image, ImageDraw

S = 7  # half the width of a voxel's top diamond, in px
feed_tex = Image.open(sys.argv[1]).convert("RGB")
out_dir = sys.argv[2]
rnd = random.Random(5)

# Original plank texture (16x16): warm spruce-ish browns, planks 4 px tall with dark seams and grain.
PLANK = [(122, 86, 52), (112, 78, 46), (131, 94, 58), (104, 72, 42)]
plank = Image.new("RGB", (16, 16))
for y in range(16):
    for x in range(16):
        c = PLANK[(x // 5 + y // 4 + rnd.randrange(2)) % 4]
        if y % 4 == 3:
            c = (78, 54, 32)  # seam between planks
        elif rnd.random() < 0.12:
            c = tuple(int(v * 0.88) for v in c)  # grain
        if (x + 7 * (y // 4)) % 16 == 0 and y % 4 != 3:
            c = (88, 61, 36)  # plank ends
        plank.putpixel((x, y), c)

# The Breeder's shape (px), as in its block model: floor, long sides, closed ends; feed filling it to 8 px.
vox = {}
def box(x0, y0, z0, x1, y1, z1, kind):
    for x in range(x0, x1):
        for y in range(y0, y1):
            for z in range(z0, z1):
                vox[(x, y, z)] = kind
box(1, 0, 3, 15, 2, 13, "wood")      # floor
box(1, 2, 3, 15, 9, 5, "wood")       # long side (back)
box(1, 2, 11, 15, 9, 13, "wood")     # long side (front)
box(1, 2, 5, 3, 9, 11, "wood")       # end
box(13, 2, 5, 15, 9, 11, "wood")     # end
box(3, 2, 5, 13, 8, 11, "feed")      # feed, nearly full
SCENE = len(sys.argv) > 3 and sys.argv[3] == "scene"
if SCENE:
    # Shift the trough up onto a patch of grass (3 px of dirt with a grass top), a little bigger than it.
    vox = {(x, y + 3, z): k for (x, y, z), k in vox.items()}
    for x in range(-3, 19):
        for z in range(-1, 17):
            for y in range(0, 3):
                vox[(x, y, z)] = "grass" if y == 2 else "dirt"

GRASS = [(96, 152, 60), (86, 140, 52), (106, 164, 68), (78, 128, 48)]
DIRT = [(134, 96, 67), (121, 85, 58), (145, 106, 75), (108, 76, 52)]

def colour(kind, x, y, z, face):
    if kind in ("grass", "dirt"):
        r = random.Random(x * 73856093 ^ y * 19349663 ^ z * 83492791)
        pal = GRASS if (kind == "grass" and face == "top") else DIRT
        if kind == "grass" and face != "top":
            pal = GRASS if r.random() < 0.5 else DIRT  # grass hanging over the top edge of the dirt
        c = r.choice(pal)
        shade = {"top": 1.0, "left": 0.78, "right": 0.62}[face]
        return tuple(int(v * shade) for v in c)
    if kind == "feed":
        c = feed_tex.getpixel((x % 16, z % 16))
    elif face == "top":
        c = plank.getpixel((x % 16, z % 16))
    elif face == "right":  # +x face: grain runs along z
        c = plank.getpixel((z % 16, (15 - y) % 16))
    else:  # +z face
        c = plank.getpixel((x % 16, (15 - y) % 16))
    shade = {"top": 1.0, "left": 0.78, "right": 0.62}[face]
    return tuple(int(v * shade) for v in c)

W = H = 256
def render(bg):
    img = Image.new("RGBA", (W, H), bg)
    d = ImageDraw.Draw(img)
    ox, oy = (W // 2 + 4, 132) if SCENE else (W // 2 + 4, 150)
    def pt(x, y, z):
        # x to the lower right, z to the lower left, y up
        return (ox + (x - z) * S, oy + (x + z) * S // 2 - y * S)
    for (x, y, z) in sorted(vox, key=lambda v: (v[0] + v[2], v[1])):
        k = vox[(x, y, z)]
        if (x, y + 1, z) not in vox:
            d.polygon([pt(x, y + 1, z), pt(x + 1, y + 1, z), pt(x + 1, y + 1, z + 1), pt(x, y + 1, z + 1)], fill=colour(k, x, y, z, "top"))
        if (x, y, z + 1) not in vox:
            d.polygon([pt(x, y + 1, z + 1), pt(x + 1, y + 1, z + 1), pt(x + 1, y, z + 1), pt(x, y, z + 1)], fill=colour(k, x, y, z, "left"))
        if (x + 1, y, z) not in vox:
            d.polygon([pt(x + 1, y + 1, z), pt(x + 1, y + 1, z + 1), pt(x + 1, y, z + 1), pt(x + 1, y, z)], fill=colour(k, x, y, z, "right"))
    # Pixel love hearts (original 9x8 sprite), floating up from the trough, biggest in the middle.
    HEART = ["..##.##..", ".#oo#oo#.", "#ohoooo o#".replace(" ", ""), "#ooooooo#", ".#ooooo#.", "..#ooo#..", "...#o#...", "....#...."]
    HEART[2] = "#ohoooo" + "o#"
    def heart(cx, cy, px):
        cols = {"#": (92, 16, 24, 255), "o": (214, 38, 52, 255), "h": (255, 190, 196, 255)}
        for r, line in enumerate(HEART):
            for c, ch in enumerate(line):
                if ch in cols:
                    x0, y0 = cx + (c - 4) * px, cy + (r - 4) * px
                    d.rectangle([x0, y0, x0 + px - 1, y0 + px - 1], fill=cols[ch])
    heart(128, 44, 6)
    heart(78, 72, 4)
    heart(176, 66, 4)
    heart(104, 22, 3)
    return img

if SCENE:
    # Sky: a soft vertical gradient, light at the horizon.
    sky = Image.new("RGBA", (W, H))
    for yy in range(H):
        t = yy / H
        sky.paste((int(92 + 80 * t), int(156 + 60 * t), int(214 + 25 * t), 255), (0, yy, W, yy + 1))
    img = render((0, 0, 0, 0))
    sky.alpha_composite(img)
    sky.save(f"{out_dir}/icon-scene.png")
else:
    render((0, 0, 0, 0)).save(f"{out_dir}/icon-transparent.png")
    bg = render((24, 38, 40, 255))
    bg.save(f"{out_dir}/icon-dark.png")
print("ok")
