"""Cuts the two impacts of the battles, the usual one and the critical one, from the sheet of their author.

uv run --with pillow,numpy python docs/sprites/impactos.py <sheet> <folder to look at them>
"""
import sys; from PIL import Image; import numpy as np
SHEET, LOOK = sys.argv[1:3]
OUT = 'app/src/main/res/drawable-nodpi/'
# The middle of each one, half its side and how many pixels of the sheet are one dot
IMPACTS = {'impact_usual': (337, 506, 99, 3), 'impact_critical': (1007, 452, 246, 3)}
sheet = np.asarray(Image.open(SHEET).convert('RGB')).astype(float)
for name, (x, y, half, dot) in IMPACTS.items():
    # Under them is the frame of the sheet
    sheet[684:] = sheet[600, 30]
    cut = sheet[y - half:y + half, x - half:x + half]
    # One color for each dot: the middle of its pixels, for the edges to stay sharp
    side = cut.shape[0] // dot
    small = np.median(cut[:side * dot, :side * dot].reshape(side, dot, side, dot, 3).transpose(0, 2, 1, 3, 4).reshape(side, side, dot * dot, 3), axis=2)
    # The paper is dark and blue, and what shines is warm
    warm = small[..., 0] - small[..., 2] * 0.55
    light = small.max(axis=2)
    alpha = np.clip((warm - 40) / 60, 0, 1) * np.clip((light - 85) / 75, 0, 1)
    alpha = np.maximum(alpha, np.clip((light - 190) / 30, 0, 1))
    alpha = np.where(alpha < 0.12, 0, np.round(alpha * 5) / 5)
    # What is lightly seen has the paper in it
    paper = np.array([24, 20, 34.])
    color = np.where(alpha[..., None] > 0, (small - paper * (1 - alpha[..., None])) / np.maximum(alpha[..., None], 0.2), 0)
    image = Image.fromarray(np.dstack([np.clip(color, 0, 255), alpha * 255]).astype(np.uint8), 'RGBA')
    image.save(f'{OUT}{name}.webp', lossless=True)
    seen = Image.new('RGBA', image.size, (70, 110, 90, 255)); seen.alpha_composite(image)
    seen.resize((side * 4, side * 4), 0).save(f'{LOOK}/{name}.png')
    print(name, image.size)
