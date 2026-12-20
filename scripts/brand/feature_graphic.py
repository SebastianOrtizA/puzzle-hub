"""Draws the 1024x500 store feature graphic: the tile-T glyph, the word Tinta (Inter) and the four game boards.

Colours are the light tokens in design/tokens/tokens.json (paper, ink, board accents). Needs Pillow.
Usage: python -I scripts/brand/feature_graphic.py <out.png>
"""
import sys
from PIL import Image, ImageDraw, ImageFont

W, H, S = 1024, 500, 3  # canvas and supersampling
PAPER = (247, 246, 242); CONTAINER = (228, 225, 216); INK = (47, 75, 143); DARK = (28, 27, 24)
AMBER = (242, 183, 102); WHITE = (255, 255, 255); HIDDEN = (205, 201, 189); LINE = (185, 181, 170)
SUDOKU = (47, 75, 143); MINES = (15, 107, 92); MERGE = (143, 82, 0); SWITCHES = (107, 61, 143)
FONT = "core/designsystem/src/main/res/font/inter.ttf"

img = Image.new("RGB", (W * S, H * S), PAPER)
d = ImageDraw.Draw(img)


def rr(box, r, fill, outline=None, width=0):
    d.rounded_rectangle([v * S for v in box], r * S, fill=fill, outline=outline, width=width * S)


def blend(c, bg, a):
    return tuple(int(c[i] * a + bg[i] * (1 - a)) for i in range(3))


# Glyph: a T built from the 3x3 game grid, amber tile at the stem, as in the launcher icon.
gx, gy, cell, pitch = 60, 163, 52, 61
for j in range(3):
    for i in range(3):
        on = j == 0 or i == 1
        col = INK if on else blend(INK, PAPER, 0.28)
        if (i, j) == (1, 2):
            col = (214, 140, 30)  # amber, darkened a little to hold on paper
        rr((gx + i * pitch, gy + j * pitch, gx + i * pitch + cell, gy + j * pitch + cell), 11, col)

# Wordmark.
font = ImageFont.truetype(FONT, 128 * S)
try:
    font.set_variation_by_axes([620])
except Exception:
    pass
d.text((266 * S, 252 * S), "Tinta", font=font, fill=INK, anchor="lm")

# Four board cards, 2x2.
cw, gap, ox, oy = 138, 16, 676, 104


def card(x, y):
    rr((x, y, x + cw, y + cw), 22, CONTAINER)
    rr((x + 12, y + 12, x + cw - 12, y + cw - 12), 14, WHITE)
    return x + 22, y + 22, cw - 44  # inner area


def sudoku(x, y):
    ax, ay, n = card(x, y); cs = n / 9
    for k in range(10):
        w = 2.2 if k % 3 == 0 else 0.9
        col = DARK if k % 3 == 0 else LINE
        d.line([ax * S, (ay + k * cs) * S, (ax + n) * S, (ay + k * cs) * S], fill=col, width=int(w * S))
        d.line([(ax + k * cs) * S, ay * S, (ax + k * cs) * S, (ay + n) * S], fill=col, width=int(w * S))
    for (i, j, c) in [(0, 0, DARK), (3, 0, SUDOKU), (4, 1, DARK), (2, 2, DARK), (7, 2, SUDOKU), (0, 3, DARK), (5, 3, SUDOKU), (4, 4, DARK),
                      (8, 4, DARK), (1, 5, SUDOKU), (6, 5, DARK), (3, 6, DARK), (8, 6, SUDOKU), (2, 7, DARK), (5, 8, DARK)]:
        cx, cy, r = ax + (i + 0.5) * cs, ay + (j + 0.5) * cs, cs * 0.2
        d.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], fill=c)


def mines(x, y):
    ax, ay, n = card(x, y); k = 6; cs = n / k
    opened = {(2, 1), (3, 1), (1, 2), (2, 2), (3, 2), (4, 2), (1, 3), (2, 3), (3, 3), (4, 3), (2, 4), (3, 4), (2, 5), (3, 5)}
    nums = {(1, 2), (4, 2), (1, 3), (4, 3), (2, 1), (3, 1)}
    for j in range(k):
        for i in range(k):
            x0, y0 = ax + i * cs + 1, ay + j * cs + 1
            col = (236, 234, 227) if (i, j) in opened else HIDDEN
            rr((x0, y0, x0 + cs - 2, y0 + cs - 2), 2.5, col)
            if (i, j) in nums:
                cx, cy, r = x0 + cs / 2, y0 + cs / 2, cs * 0.17
                d.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], fill=MINES)
    fx, fy = ax + 5 * cs + cs * 0.3, ay + 3 * cs + cs * 0.25
    d.polygon([(fx * S, fy * S), (fx * S, (fy + cs * 0.5) * S), ((fx + cs * 0.4) * S, (fy + cs * 0.25) * S)], fill=(163, 95, 0))


def merge(x, y):
    ax, ay, n = card(x, y); k = 4; cs = n / k
    ramp = [[(236, 230, 222), (236, 230, 222), (236, 230, 222), (236, 230, 222)],
            [(236, 230, 222), (214, 190, 160), (236, 230, 222), (236, 230, 222)],
            [(201, 170, 130), (214, 190, 160), (236, 230, 222), (236, 230, 222)],
            [(176, 130, 70), (186, 148, 96), (196, 160, 112), (214, 190, 160)]]
    for j in range(k):
        for i in range(k):
            x0, y0 = ax + i * cs + 1.5, ay + j * cs + 1.5
            rr((x0, y0, x0 + cs - 3, y0 + cs - 3), 4, ramp[j][i])


def switches(x, y):
    ax, ay, n = card(x, y); k = 5; cs = n / k
    on = {(2, 0), (1, 1), (2, 1), (3, 1), (0, 2), (1, 2), (3, 2), (4, 2), (1, 3), (2, 3), (3, 3), (2, 4)}
    for j in range(k):
        for i in range(k):
            x0, y0 = ax + i * cs + 1.5, ay + j * cs + 1.5
            lit = (i, j) in on
            rr((x0, y0, x0 + cs - 3, y0 + cs - 3), 3.5, SWITCHES if lit else (236, 234, 227))
            if lit:
                cx, cy, r = x0 + (cs - 3) / 2, y0 + (cs - 3) / 2, cs * 0.14
                d.ellipse([(cx - r) * S, (cy - r) * S, (cx + r) * S, (cy + r) * S], fill=WHITE)


sudoku(ox, oy); mines(ox + cw + gap, oy); merge(ox, oy + cw + gap); switches(ox + cw + gap, oy + cw + gap)
img.resize((W, H), Image.LANCZOS).save(sys.argv[1], optimize=True)
print("ok", W, H)
