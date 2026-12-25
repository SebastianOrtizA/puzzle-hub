"""Draws the 512x512 Play Store icon from the launcher vector (tile-T on the primary colour). Needs Pillow.
Usage: python -I scripts/brand/store_icon.py <out.png>
"""
import re
import sys
from PIL import Image, ImageDraw

S, N = 4, 512
BG = (47, 75, 143); TILE = (247, 246, 242); ACCENT = (242, 183, 102)
k = N * S / 108
img = Image.new("RGB", (N * S, N * S), BG)
d = ImageDraw.Draw(img, "RGBA")


def cell(x, y, color):
    d.rounded_rectangle([x * k, y * k, (x + 13.5) * k, (y + 13.5) * k], 3 * k, fill=color)


solid = TILE + (255,); faint = TILE + (77,)
for x, y in [(30.75, 30.75), (47.25, 30.75), (63.75, 30.75), (47.25, 47.25)]:
    cell(x, y, solid)
cell(47.25, 63.75, ACCENT + (255,))
for x, y in [(30.75, 47.25), (63.75, 47.25), (30.75, 63.75), (63.75, 63.75)]:
    cell(x, y, faint)
img.resize((N, N), Image.LANCZOS).save(sys.argv[1])
