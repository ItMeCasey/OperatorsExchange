"""python scripts/sheet.py out.png [item ...]"""
import sys
from concurrent.futures import ProcessPoolExecutor

from PIL import Image

from art import corners, icon, render, rotation


def one(job):
    e, t, side, slots = job; V = rotation(*t); p = corners(e) @ V.T; lo, hi = p.min(0), p.max(0)
    return render(e, V, side * .93 / (hi - lo)[:2].max(), (side, side), V.T @ ((lo + hi) / 2)), [icon(e, t, k) for k in slots]


def sheet(jobs, side, n, out, gap=10, slots=(), back=(120, 126, 136, 255)):
    with ProcessPoolExecutor(6) as ex:
        found = list(ex.map(one, [(e, t, side, slots) for e, t in jobs]))
    h = side + gap + (max(slots) + 6 if slots else 0); im = Image.new("RGBA", (n * (side + gap), -(-len(found) // n) * h), back)
    for i, (big, small) in enumerate(found):
        x, y = i % n * (side + gap), i // n * h; im.alpha_composite(Image.fromarray(big), (x + 5, y + 5))
        for k, q in enumerate(small): im.alpha_composite(Image.fromarray(q), (x + 25 + 80 * k, y + side + 6 + (max(slots) - q.shape[0]) // 2))
    im.convert("RGB").save(out)


if __name__ == "__main__":
    from items import MODELS, TURNS, UPRIGHT
    sheet([(MODELS[n], TURNS.get(n, UPRIGHT)) for n in sys.argv[2:] or MODELS], 160, 11, sys.argv[1], slots=(64, 32))
