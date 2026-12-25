"""Paints boxes and draws them without the game. The same painter and rules as Operator's Armory: 4 texture pixels per unit, a base color with
grain and a bevel, never one texture stretched over different faces. Models stand on y = 0, centered on x and z, with the front to +z."""
import math
import zlib

import numpy as np

PPU = 4
OUTLINE = (17, 17, 22, 255)
# color, grain, edge strength, pattern
M = {
    "gauze": ((236, 232, 220), 3, .7, "weave"), "gauze2": ((206, 200, 184), 3, .5, "weave"), "core": ((168, 160, 142), 3, .3, ""), "white": ((238, 238, 234), 2, .6, ""), "text": ((232, 230, 222), 2, .4, "text"),
    "green": ((46, 134, 88), 4, .8, ""), "green2": ((30, 98, 64), 4, .8, ""), "olive": ((98, 108, 62), 5, 1.0, "weave"), "olive2": ((70, 78, 44), 4, .8, ""), "tan": ((186, 160, 116), 4, .8, "weave"), "tan2": ((146, 122, 84), 4, .8, "weave"),
    "steel": ((160, 167, 178), 6, 1.0, ""), "steel2": ((112, 118, 130), 5, 1.0, ""), "foil": ((196, 202, 210), 4, .8, "foil"), "dark": ((52, 54, 64), 3, .8, ""), "black": ((26, 27, 33), 2, .5, ""), "pad": ((70, 74, 86), 4, .8, "weave"),
    "red": ((204, 52, 44), 4, .8, ""), "red2": ((150, 34, 32), 4, .8, ""), "orange": ((240, 128, 42), 5, .9, ""), "amber": ((226, 116, 30), 3, .9, "amber"), "blue": ((52, 104, 190), 4, .8, ""), "blue2": ((34, 70, 140), 4, .8, ""),
    "sky": ((112, 176, 222), 3, .7, ""), "water": ((150, 204, 232), 3, .9, "amber"), "yellow": ((246, 200, 62), 4, .8, ""), "purple": ((134, 76, 190), 4, .8, ""), "lime": ((166, 226, 54), 3, .5, ""), "peach": ((250, 168, 92), 4, .7, ""), "leaf": ((94, 156, 60), 4, .6, ""),
    "bark": ((122, 84, 50), 6, .8, "wood"), "bark2": ((94, 62, 36), 5, .7, "wood"), "wood": ((204, 170, 116), 4, .6, "wood"), "cloth": ((198, 186, 158), 5, .8, "weave"), "cloth2": ((158, 144, 114), 5, .8, "weave"),
    "ration": ((160, 140, 98), 5, .9, ""), "ration2": ((124, 106, 72), 5, .9, "crimp"), "cracker": ((222, 180, 108), 5, 1.0, "holes"), "cracker2": ((186, 136, 72), 5, .8, ""), "paper": ((228, 218, 194), 4, .5, ""), "choc": ((104, 62, 40), 4, 1.3, ""), "choc2": ((74, 42, 28), 3, .8, ""),
    "brown": ((140, 90, 52), 4, .8, ""), "brown2": ((98, 60, 34), 4, .8, ""), "bread": ((206, 148, 82), 6, .8, ""), "crumb": ((240, 214, 164), 6, .5, ""), "cheese": ((248, 200, 84), 4, .8, ""), "cheese2": ((222, 160, 48), 4, .8, ""), "meat": ((212, 118, 104), 6, .6, ""), "salami": ((156, 50, 44), 9, .6, ""),
    "pink": ((236, 112, 150), 4, .8, ""), "pickle": ((120, 150, 58), 5, .8, "amber"), "jam": ((172, 30, 52), 4, .9, "amber"), "nut": ((196, 134, 70), 4, .9, "amber"), "tea": ((178, 98, 36), 3, .9, "amber"), "sport": ((60, 190, 214), 3, .9, "amber"), "navy": ((36, 48, 92), 4, .8, ""), "teal": ((38, 138, 142), 4, .8, ""), "cream": ((246, 236, 208), 3, .6, ""),
    "paint": ((52, 98, 76), 5, 1.0, ""), "paint2": ((36, 70, 56), 4, .9, ""), "cream": ((230, 216, 178), 4, .8, ""), "brass": ((212, 164, 70), 6, 1.1, ""), "brass2": ((150, 108, 44), 5, 1.0, ""), "copper": ((198, 112, 66), 6, 1.1, ""), "copper2": ((144, 74, 44), 5, .9, ""),
    "iron": ((66, 68, 76), 5, 1.0, ""), "iron2": ((44, 46, 53), 4, .9, ""), "rust": ((140, 82, 52), 9, .8, ""), "brick": ((158, 78, 56), 5, .5, "brick"), "brick1": ((172, 88, 62), 7, 1.0, ""), "walnut": ((116, 72, 44), 5, .8, "wood"), "walnut2": ((82, 50, 32), 4, .8, "wood"), "plank": ((164, 120, 74), 5, .8, "wood"),
    "leather": ((132, 78, 46), 5, .9, ""), "wool": ((150, 48, 44), 5, .7, "weave"), "wool2": ((58, 78, 112), 5, .7, "weave"), "glow": ((255, 222, 140), 2, .3, ""), "hot": ((255, 140, 50), 6, .4, ""), "led": ((120, 240, 150), 2, .3, ""), "ledr": ((255, 92, 72), 2, .3, ""), "screen": ((24, 54, 48), 2, .5, ""),
    "glass": ((168, 210, 214), 3, .9, "amber"), "stone": ((150, 146, 138), 7, .8, ""), "stone3": ((136, 132, 125), 7, .7, ""), "stone2": ((112, 109, 104), 6, .8, ""), "sack": ((190, 162, 112), 6, .6, "weave"), "coal": ((38, 38, 44), 9, .8, ""), "soil": ((78, 54, 38), 8, .5, ""), "straw": ((214, 178, 92), 9, .5, "wood"), "map": ((226, 208, 160), 4, .5, ""), "sheet": ((226, 224, 214), 3, .6, "weave"), "board": ((30, 112, 74), 3, .7, ""), "hazard": ((240, 190, 40), 3, .6, "hazard"),
    "stew": ((158, 88, 46), 6, .6, ""), "carrot": ((236, 134, 50), 4, .5, ""), "gold": ((246, 192, 62), 5, 1.2, ""), "gold2": ((186, 128, 34), 5, 1.0, ""), "silver": ((206, 212, 222), 5, 1.2, ""), "silver2": ((146, 153, 168), 5, 1.0, ""), "pearl": ((244, 236, 226), 3, .8, ""), "gem": ((60, 196, 226), 5, 1.3, "amber"), "gem2": ((28, 138, 190), 5, 1.2, "amber"),
    "crystal": ((196, 228, 244), 4, 1.1, "amber"), "crystal2": ((130, 178, 214), 4, 1.0, "amber"), "note": ((134, 158, 112), 4, .8, ""), "note2": ((88, 112, 74), 4, .7, ""), "ivory": ((238, 224, 190), 4, .9, ""), "ivory2": ((198, 176, 132), 4, .8, ""), "fur": ((176, 122, 72), 8, .6, "weave"), "fur2": ((222, 184, 134), 6, .5, "weave"),
    "china": ((240, 242, 246), 2, .9, ""), "lcd": ((120, 200, 235), 3, .3, ""), "lcd2": ((158, 178, 138), 3, .4, ""), "star": ((84, 74, 96), 9, .9, ""), "star2": ((150, 96, 220), 6, .8, "amber"), "crimp": ((60, 150, 96), 4, .8, "crimp"), "crimp_foil": ((196, 202, 210), 4, .8, "crimp"),
}
FACES = {"up": ((0, 1, 0), (1, 0, 0), (0, 0, -1)), "down": ((0, -1, 0), (1, 0, 0), (0, 0, 1)), "north": ((0, 0, -1), (-1, 0, 0), (0, 1, 0)), "south": ((0, 0, 1), (1, 0, 0), (0, 1, 0)),
         "east": ((1, 0, 0), (0, 0, -1), (0, 1, 0)), "west": ((-1, 0, 0), (0, 0, 1), (0, 1, 0))}
GLOW = {"glow", "hot", "led", "ledr", "lcd"}  # these give light
_painted = {}


# what the stations look like in the dark of the shed: aged metal, no toy colors
AGED = {"brick": (112, 64, 50), "brass": (142, 108, 56), "brass2": (98, 74, 40), "copper": (128, 74, 48), "copper2": (92, 54, 38), "cream": (158, 148, 122), "white": (178, 176, 166), "red": (124, 42, 34), "red2": (88, 32, 28), "yellow": (168, 130, 44), "orange": (156, 84, 36), "blue": (48, 70, 104), "blue2": (36, 50, 76),
        "paint": (50, 66, 54), "paint2": (36, 48, 41), "plank": (118, 90, 60), "sky": (104, 130, 140), "leaf": (70, 104, 48), "lime": (104, 136, 56), "straw": (150, 124, 70), "sheet": (160, 156, 144), "wool": (96, 42, 38), "glow": (255, 190, 104), "hot": (255, 122, 40), "led": (96, 200, 120), "ledr": (214, 62, 48), "green": (48, 88, 62), "purple": (88, 60, 110)}
DIRT = {1: (.7, .92), 2: (.77, .5), 3: (.83, .2)}  # brightness and grime of each tier


def blotches(w, h, rng, cell):
    """Soft spots from 0 to 1."""
    g = rng.random((h // cell + 2, w // cell + 2)); y, x = np.arange(h) / cell, np.arange(w) / cell; i, j = y.astype(int), x.astype(int); v, u = (y - i)[:, None], (x - j)[None]
    v, u = v * v * (3 - 2 * v), u * u * (3 - 2 * u)
    return (g[i][:, j] * (1 - v) + g[i + 1][:, j] * v) * (1 - u) + (g[i][:, j + 1] * (1 - v) + g[i + 1][:, j + 1] * v) * u


def aged(m, tier, w, h):
    """The clean face with its color aged, then soot, rust and drips laid over it: all over at tier 1, only in the corners at tier 3."""
    a = paint(m, w, h).astype(float); a += np.array(AGED.get(m, M[m][0]), float) - np.array(M[m][0], float)
    if m in GLOW:
        return np.clip(a, 0, 255).astype(np.uint8)
    bright, grime = DIRT[tier]; rng = np.random.default_rng(zlib.crc32(f"{m}{w}x{h}dirt".encode())); gray = a.mean(2, keepdims=True); a = (gray + (a - gray) * .86) * bright
    n = .6 * blotches(w, h, rng, 9) + .4 * blotches(w, h, rng, 3); low = np.linspace(0, 1, h)[:, None] ** 2
    soot = np.clip((n + .35 * low - .62 + .3 * grime) * 2.2, 0, 1) * (.25 + .55 * grime); a = a * (1 - soot[..., None]) + np.array((26, 22, 18)) * soot[..., None]
    drip = np.clip(blotches(w, 1, rng, 2)[0][None] * 1.5 - 1.02, 0, 1) * np.clip(1.1 - np.abs(np.linspace(-.3, 1, h))[:, None], 0, 1) * grime * 1.3
    rust = np.clip(blotches(w, h, rng, 5) * 1.8 - 1.42 + .24 * grime, 0, 1) * grime if m in ("paint", "paint2", "iron", "iron2", "steel", "steel2", "yellow", "red", "red2", "brass", "brass2", "copper", "blue", "blue2", "white", "cream") else 0 * drip
    for k, color in ((drip, (52, 36, 24)), (rust, (112, 58, 30))):
        k = np.clip(k, 0, .85)[..., None]; a = a * (1 - k) + np.array(color) * k
    return np.clip(a, 0, 255).astype(np.uint8)


def paint(m, w, h):
    """One face, h rows by w columns, RGB. The first row is the top edge."""
    if (m, w, h) in _painted:
        return _painted[m, w, h]
    if "@" in m:
        name, tier = m.split("@"); _painted[m, w, h] = aged(name, int(tier), w, h)
        return _painted[m, w, h]
    base, grain, edge, pattern = M[m]
    rng = np.random.default_rng(zlib.crc32(f"{m}{w}x{h}".encode()))
    lum = rng.integers(-grain, grain + 1, (h, w)).astype(float)
    Y, X = np.mgrid[0:h, 0:w]
    if pattern == "wood":
        n, k = (h, w) if w >= h else (w, h)
        rows = np.repeat(rng.integers(-15, 12, (n, 1)), k, 1) + 7 * np.sin(np.arange(k) / 9.0 + rng.random((n, 1)) * 2)
        lum += rows if w >= h else rows.T
    if pattern == "weave":
        lum += np.where((Y + X // 2) % 2 == 0, 5, -5)
    if pattern == "brick":  # courses of 4 rows, half a brick apart
        lum += np.where((Y % 4 == 3) | ((X + (Y // 4 % 2) * 5) % 10 == 9), -46, rng.integers(-9, 10, (h // 4 + 1, w // 10 + 2))[Y // 4, (X + (Y // 4 % 2) * 5) // 10])
    if pattern == "hazard":
        lum += np.where((X + Y) % 12 < 6, 0, -190)
    if pattern == "foil":
        lum += np.where((X + Y) % 9 < 2, 20, 0) - np.where((X * 2 + Y) % 13 < 2, 14, 0)
    if pattern == "crimp":
        lum += np.where(X % 3 == 0, -24, 8)
    if pattern == "amber":  # see-through plastic: light down one side
        lum += np.where((X > w * .16) & (X < w * .3), 34, 0) - np.where(X > w * .8, 18, 0)
    if pattern == "holes" and w > 8 and h > 8:
        lum[(Y % 6 == 3) & (X % 6 == 3)] -= 80
    if edge and w > 3 and h > 3:
        lum[0, :] += 34 * edge; lum[1:-1, 0] += 14 * edge; lum[-1, :] -= 26 * edge; lum[1:-1, -1] -= 14 * edge
    elif edge and h > 2:
        lum[0, :] += 24 * edge; lum[-1, :] -= 16 * edge
    out = np.clip(np.array(base) + lum[..., None], 0, 255)
    if pattern == "text" and w > 6 and h > 5:  # lines of print, too small to read
        for y in range(2, h - 2, 3):
            x = 2
            while x < w - 2:
                n = int(rng.integers(2, 6)); out[y, x:min(x + n, w - 2)] = (96, 98, 108); x += n + 1
    _painted[m, w, h] = out.astype(np.uint8)
    return _painted[m, w, h]


def box(x0, x1, y0, y1, z0, z1, m, rot=None):
    """rot = (axis, degrees, point)."""
    return dict(a=(x0, y0, z0), b=(x1, y1, z1), m=m, rot=rot)


def round_y(r, y0, y1, m, x=0., z=0.):
    """An upright eight-sided can."""
    k = r * .4142
    return [box(x - r, x + r, y0, y1, z - k, z + k, m), box(x - k, x + k, y0, y1, z - r, z + r, m), *(box(x - r, x + r, y0, y1, z - k, z + k, m, ("y", d, (x, 0, z))) for d in (45, -45))]


def round_x(r, x0, x1, m, y=0., z=0.):
    """The same lying along x."""
    k = r * .4142
    return [box(x0, x1, y - r, y + r, z - k, z + k, m), box(x0, x1, y - k, y + k, z - r, z + r, m), *(box(x0, x1, y - r, y + r, z - k, z + k, m, ("x", d, (0, y, z))) for d in (45, -45))]


def round_z(r, z0, z1, m, x=0., y=0.):
    """Lying along z."""
    k = r * .4142
    return [box(x - r, x + r, y - k, y + k, z0, z1, m), box(x - k, x + k, y - r, y + r, z0, z1, m), *(box(x - r, x + r, y - k, y + k, z0, z1, m, ("z", d, (x, y, 0))) for d in (45, -45))]


def c(x, y, z, w, h, d, m, rot=None):
    """A box by the middle of its foot: x, y, z, then width, height, depth."""
    return box(x - w / 2, x + w / 2, y, y + h, z - d / 2, z + d / 2, m, rot)


def cross(x, y, z, r, m="white", t=.12):
    """A plus on a face to +z."""
    return [box(x - r, x + r, y - r / 3, y + r / 3, z - .1, z + t, m), box(x - r / 3, x + r / 3, y - r, y + r, z - .1, z + t + .01, m)]


def grown(boxes):
    """Every later box a hair larger than the one before, so that no two faces share a plane."""
    return [dict(x, a=tuple(v - .0035 * (i % 24) for v in x["a"]), b=tuple(v + .0035 * (i % 24) for v in x["b"])) for i, x in enumerate(boxes)]


def size(x, face):
    _, u, v = FACES[face]
    s = [c - a for a, c in zip(x["a"], x["b"])]
    return tuple(max(1, round(sum(abs(k) * q for k, q in zip(d, s)) * PPU)) for d in (u, v))


def quads(x):
    a, c = np.array(x["a"], float), np.array(x["b"], float)
    m, p = np.eye(3), np.zeros(3)
    if x["rot"]:
        axis, deg, at = x["rot"]; q = [0, 0, 0]; q["xyz".index(axis)] = deg; m, p = rotation(*q), np.array(at, float)
    for f, (n, u, v) in FACES.items():
        n, u, v = np.array(n, float), np.array(u, float), np.array(v, float)
        k = n - u - v
        o, U, W, n = m @ (np.where(k > 0, c, a) - p) + p, m @ (u * (c - a)), m @ (v * (c - a)), m @ n
        if x.get("at"):  # stands somewhere in a larger scene
            q, d = x["at"]; o, U, W, n = q @ o + d, q @ U, q @ W, q @ n / np.linalg.norm(q @ n)
        yield o, U, W, n, f


def corners(boxes):
    return np.array([c for x in boxes for o, u, v, _, _ in quads(x) for c in (o, o + u, o + v, o + u + v)])


def rotation(rx, ry, rz):
    """What the game does with a display rotation: X, then Y, then Z, applied right to left."""
    def m(a, d):
        c, s = math.cos(math.radians(d)), math.sin(math.radians(d)); i, j = [(1, 2), (2, 0), (0, 1)][a]
        q = np.eye(3); q[i, i], q[i, j], q[j, i], q[j, j] = c, -s, s, c
        return q
    return m(0, rx) @ m(1, ry) @ m(2, rz)


LIGHT = np.array([-.35, .8, .55]) / np.linalg.norm([-.35, .8, .55])


def render(boxes, V, scale, wh, center, light=1.):
    """What is seen from +z after turning the world by V."""
    W, H = wh
    img, zb = np.zeros((H, W, 4), np.uint8), np.full((H, W), -1e9)
    for x in grown(boxes):
        for o, U, Vv, n, f in quads(x):
            nn = V @ n
            if nn[2] <= 1e-6:
                continue
            p, u, v = V @ (o - np.array(center)), V @ U, V @ Vv
            px, py, ux, uy, vx, vy = W / 2 + p[0] * scale, H / 2 - p[1] * scale, u[0] * scale, -u[1] * scale, v[0] * scale, -v[1] * scale
            det = ux * vy - uy * vx
            if abs(det) < 1e-9:
                continue
            xs, ys = (px, px + ux, px + vx, px + ux + vx), (py, py + uy, py + vy, py + uy + vy)
            x0, x1, y0, y1 = max(0, int(min(xs))), min(W, int(max(xs)) + 2), max(0, int(min(ys))), min(H, int(max(ys)) + 2)
            if x0 >= x1 or y0 >= y1:
                continue
            X, Y = np.arange(x0, x1) + .5 - px, (np.arange(y0, y1) + .5 - py)[:, None]
            s, t = (X * vy - Y * vx) / det, (Y * ux - X * uy) / det
            z = p[2] + s * u[2] + t * v[2]
            k = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (z > zb[y0:y1, x0:x1])
            if not k.any():
                continue
            w, h = size(x, f)
            c = paint(x["m"], w, h)[np.clip(((1 - t[k]) * h).astype(int), 0, h - 1), np.clip((s[k] * w).astype(int), 0, w - 1)].astype(float) * (1.05 if x["m"].split("@")[0] in GLOW else light * (.66 + .48 * max(0, float(nn @ LIGHT))))
            img[y0:y1, x0:x1, :3][k] = np.clip(c, 0, 255); img[y0:y1, x0:x1, 3][k] = 255; zb[y0:y1, x0:x1][k] = z[k]
    return img


def spread(m):
    q = m.copy()
    q[1:] |= m[:-1]; q[:-1] |= m[1:]; q[:, 1:] |= m[:, :-1]; q[:, :-1] |= m[:, 1:]
    return q


def icon(boxes, turn, px, k=8):
    """A slot picture of px by px pixels with a dark outline."""
    V = rotation(*turn); p = corners(boxes) @ V.T
    lo, hi = p.min(0), p.max(0); mid = V.T @ ((lo + hi) / 2)
    a = render(boxes, V, (px - 2.5) / (hi - lo)[:2].max() * k, (px * k, px * k), mid).astype(float).reshape(px, k, px, k, 4)
    on = a[..., 3] > 0; cnt = np.maximum(on.sum((1, 3)), 1); full = on.mean((1, 3)) >= .4
    out = np.zeros((px, px, 4), np.uint8)
    out[..., :3] = np.clip((a[..., :3] * on[..., None]).sum((1, 3)) / cnt[..., None] * 1.14 + 5, 0, 255); out[..., 3] = full * 255
    out[~full] = 0
    out[spread(full) & ~full] = OUTLINE
    return out
