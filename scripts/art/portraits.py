"""The five traders as busts, built from boxes and painted like everything else."""
import numpy as np

import art
from art import box, c, corners, render, rotation, round_x, round_y, round_z

SKIN = {"skin1": (214, 164, 128), "skin1d": (182, 130, 98), "skin2": (150, 100, 70), "skin2d": (120, 76, 52), "skin3": (232, 190, 160), "skin3d": (204, 156, 128), "skin4": (190, 140, 104), "skin4d": (158, 112, 82), "skin5": (112, 72, 50), "skin5d": (88, 54, 38),
        "eye": (240, 238, 230), "iris": (46, 40, 40), "gray": (146, 142, 136), "gray2": (112, 108, 104), "hair": (54, 38, 30), "hair2": (40, 28, 22), "silverhair": (214, 212, 210), "silverhair2": (180, 178, 180), "plum": (74, 44, 78), "plum2": (54, 32, 60), "lip": (150, 74, 66)}
art.M.update({k: (v, 3, .45, "") for k, v in SKIN.items()})
VIEW = (8, -24, 0)
BACK = {"peddler": (74, 58, 44), "technician": (40, 62, 64), "pawnbroker": (72, 40, 38), "quartermaster": (56, 60, 40), "collector": (46, 40, 62), "importer": (38, 52, 76)}


def head(s, d, brow, iris="iris", lid=0.):
    """A plain face to +z: 9 wide, 10 high, its chin at y = 9."""
    e = [c(0, 6.6, -.4, 4.4, 3.4, 4.4, d), c(0, 9, 0, 9, 10, 8, s), c(0, 8.7, .3, 6.6, 1.2, 7.6, s)] + [c(x, 13, 0, .8, 2.6, 1.8, d) for x in (-4.8, 4.8)]
    e += [q for x in (-2.1, 2.1) for q in (c(x, 13.4, 3.98, 2, 1.5, .1, "eye"), c(x + .15, 13.4, 4.02, 1, 1.5, .1, iris), c(x, 14.9 - lid, 4, 2.4, .5 + lid, .4, d), c(x, 15.5, 4.05, 2.7, .7, .4, brow))]
    return e + [c(0, 11.8, 4.2, 1.5, 2.6, 1.1, d), c(0, 11.7, 4.4, 2, 1, 1.2, s), c(0, 10.3, 4, 3, .55, .2, "lip")]


def body(m, m2, w=17):
    return [c(0, 0, -.4, w, 5.4, 7.4, m), c(0, 5, -.4, w - 3, 1.5, 6.6, m), c(0, 6.3, -.4, 8.4, .8, 5.6, m2)]


def peddler():
    e = body("brown2", "brown") + head("skin1", "skin1d", "gray2")
    e += [c(0, 7, 1.4, 10.4, 5.4, 6.6, "gray"), c(0, 5.6, 2.2, 7.4, 3, 5.6, "gray"), c(0, 11.1, 4.3, 5.6, 1.1, 1.1, "gray2"), c(0, 10.2, 4.5, 2.6, .6, .6, "lip")] + [c(x, 10, .6, 1, 5, 5, "gray") for x in (-4.7, 4.7)]
    e += [c(0, 16.6, 0, 10, 1.8, 9, "wool2"), c(0, 18.2, 0, 9.4, 2, 8.4, "wool"), c(0, 20, 0, 7.4, 1.4, 6.6, "wool"), *round_y(1.3, 21.2, 23, "cream", 0, 0)]
    e += [c(0, 4.9, .6, 11.6, 2.4, 8, "tan"), c(-3, .4, 4.4, 2.8, 5, 1, "tan2")] + [c(x, 0, 3.4, 1.8, 5.6, .8, "leather") for x in (-6, 6)] + [c(-6, 2.4, 3.9, 2.2, 1, .5, "brass"), c(6, 2.4, 3.9, 2.2, 1, .5, "brass"), c(3.4, .8, 3.3, 2.8, 2.4, .4, "blue2")]
    return e + [c(7.6, 3.4, -3.8, 3, 8, 3, "walnut"), c(-7.6, 4, -3.8, 3.4, 5, 3, "olive"), *round_y(1, 9, 12.4, "copper", 7.6, -3.8)]


def technician():
    e = body("teal", "dark") + head("skin5", "skin5d", "hair2")
    e += [c(0, 18.4, -.2, 9.6, 1.4, 8.6, "hair"), c(0, 14.6, -3, 9.8, 4.6, 3, "hair"), c(0, 19.6, -1, 7, 1.4, 5.6, "hair2"), *round_y(2, 19.8, 23, "hair", 0, -2.4), c(0, 20.2, -2.4, 4.4, .7, 4.4, "orange")]
    e += [q for x in (-2.1, 2.1) for q in (*round_z(1.7, 3.9, 4.6, "orange", x, 14.1), *round_z(1.25, 4.5, 4.75, "lcd", x, 14.1))] + [c(0, 13.9, 4.2, 1, .6, .5, "orange"), c(-4.6, 13.9, 1.4, .5, .7, 6, "orange"), c(4.6, 13.9, 1.4, .5, .7, 6, "orange")]
    e += [*round_x(1.7, 4.7, 5.8, "dark", y=14, z=-.6), *round_x(1.1, 5.7, 6.1, "orange", y=14, z=-.6), c(0, 19.4, .8, 10.4, .8, 1.4, "dark"), c(5.4, 14.6, .8, .8, 5.4, 1.2, "dark"), c(-5.4, 14.6, .8, .8, 5.4, 1.2, "dark"), c(5.2, 11, 2.8, .6, .6, 4.6, "steel2"), c(4, 11, 5.2, 2.4, .7, .7, "steel2")]
    e += [c(x, 0, 3.4, 2.2, 6, .6, "tan2") for x in (-4.4, 4.4)] + [c(0, 0, 3.5, 8.6, 3, .6, "tan2"), c(-1.6, .8, 4, 3.2, 2, .4, "tan"), c(-2.4, 1.6, 4.2, .6, 3.2, .5, "red"), c(-1.3, 1.6, 4.2, .6, 2.6, .5, "yellow"), c(2.6, .8, 4, 1.4, 1.6, .5, "led")]
    return e


def pawnbroker():
    e = body("red2", "white", 18) + head("skin3", "skin3d", "hair")
    e += [c(x, 13, -2, 1.2, 4, 5, "hair") for x in (-4.5, 4.5)] + [c(0, 12.6, -3.6, 9.4, 4.4, 1.6, "hair"), c(0, 8.2, .8, 7.4, 1.6, 7, "skin3"), c(0, 18.7, -.4, 7, .8, 6, "skin3")]
    e += [c(0, 11, 4.5, 4.4, 1, .9, "hair")] + [box(*sorted((s * 1.8, s * 4)), 11, 11.9, 4, 5, "hair", ("z", s * 16, (s * 1.8, 11.4, 0))) for s in (-1, 1)]
    e += [*round_z(1.75, 3.9, 4.5, "gold", 2.1, 14.1), *round_z(1.2, 4.4, 4.7, "crystal", 2.1, 14.1), c(3.9, 8.4, 4, .3, 5, .3, "gold"), c(-2.1, 14.6, 4.1, 2.4, .6, .5, "skin3d")]
    e += [c(0, 0, 3.2, 5, 6.4, .6, "white"), *(c(s * 4.4, 0, 3.4, 4.6, 6.2, .7, "navy") for s in (-1, 1)), *(box(*sorted((s * 1.4, s * 3.4)), .4, 6.2, 3.8, 4.5, "gold2", ("z", s * -14, (s * 2.4, 3, 0))) for s in (-1, 1))]
    e += [c(-1.5, 5.4, 3.9, 2.4, 1.8, .9, "gold2"), c(1.5, 5.4, 3.9, 2.4, 1.8, .9, "gold2"), c(0, 5.7, 4.2, 1.1, 1.2, .9, "gold")] + [c(0, y, 3.7, .7, .7, .5, "gold") for y in (.8, 2.6)] + [c(4.4 + i * .8, 2.4 - abs(i) * .25, 4.1, .7, .5, .4, "gold") for i in range(-3, 4)]
    return e


def quartermaster():
    e = body("olive", "olive2", 19) + head("skin4", "skin4d", "hair2", lid=.35)
    e += [c(0, 8.7, .4, 8.4, 2.4, 7.8, "skin4"), c(0, 15.8, 4.1, 5, .5, .4, "skin4d"), c(-3.4, 11, 4, .4, 3.4, .2, "lip"), c(0, 9.4, 4.05, 6, .5, .1, "skin4d")] + [c(x, 14, -1.6, 1, 3, 5, "hair") for x in (-4.4, 4.4)] + [c(0, 13, -3.8, 9.2, 4, 1, "hair")]
    e += [c(0, 16.7, 0, 9.9, 2.2, 8.9, "olive2"), c(0, 18.6, -.2, 10.8, 2.2, 9.6, "olive"), c(0, 20.6, -.6, 9, .8, 8, "olive2"), c(0, 16.6, 5.4, 8.4, .7, 3.6, "black"), c(0, 17.3, 4.6, 10, .5, .5, "gold2")]
    e += [*round_z(1.1, 4.5, 5.1, "gold", 0, 19.6), *round_z(.5, 5, 5.4, "red", 0, 19.6)]
    e += [box(*sorted((s * 1, s * 4.6)), 3.4, 7, 2.8, 3.8, "olive2", ("z", s * 22, (s * 2.6, 5, 0))) for s in (-1, 1)] + [c(0, 0, 3.2, 3, 5.4, .3, "tan"), c(0, 0, 3.4, 1.1, 5, .3, "black")]
    e += [c(s * 7.6, 5.2, -.4, 4, .8, 5, "olive2") for s in (-1, 1)] + [c(s * 8.4, 5.9, -.4, .6, .4, 4, "gold") for s in (-1, 1)] + [c(s * 5.8, .6, 3.5, 3.4, 3, .5, "olive2") for s in (-1, 1)]
    return e + [c(5 + i * 1.1, 4, 3.6, 1, 1, .4, m) for i, m in enumerate(("red", "yellow", "blue"))] + [c(-5.8, 4, 3.6, 3, .9, .4, "tan2")]


def collector():
    e = body("plum", "plum2", 16) + head("skin2", "skin2d", "silverhair2", "gem2", .2)
    e += [c(0, 18.6, -.3, 9.8, 1.8, 8.8, "silverhair"), c(-1.6, 20.2, 0, 6.6, 1.2, 7, "silverhair"), c(-3.6, 17.4, 3.9, 3, 1.8, 1.2, "silverhair"), c(0, 9, -3.4, 10.4, 10, 2.8, "silverhair2")] + [c(s * 5, 8, -1.6, 1.2, 10.6, 4.4, "silverhair") for s in (-1, 1)]
    e += [c(s * 5.1, 10.6, 1, .7, 1.8, .7, "gem") for s in (-1, 1)] + [c(s * 5.1, 12.2, 1, .8, .6, .8, "gold") for s in (-1, 1)] + [c(0, 10.25, 4.15, 2.8, .7, .2, "red2")]
    e += [c(0, 6, -3.2, 13, 6.6, 1.2, "plum2")] + [box(*sorted((s * 5.2, s * 6.4)), 5.6, 11.4, -3.6, 1.6, "plum2", ("z", s * -8, (s * 5.8, 6, 0))) for s in (-1, 1)] + [box(*sorted((s * 5, s * 6.6)), 11.2, 11.8, -3.7, 1.7, "gold2", ("z", s * -8, (s * 5.8, 6, 0))) for s in (-1, 1)]
    e += [c(0, 0, 3.2, 4.4, 6, .5, "cream"), *(c(s * 3.4, 0, 3.4, 1, 6, .6, "gold2") for s in (-1, 1)), *round_z(1.5, 3.8, 4.5, "gold", 0, 5), *round_z(.95, 4.4, 5, "gem", 0, 5)] + [c(0, y, 3.6, .7, .7, .4, "pearl") for y in (.4, 1.9)]
    return e


def importer():
    e = body("navy", "white", 16) + head("skin1", "skin1d", "hair2")
    e += [c(0, 18.4, -.3, 9.8, 1.8, 8.8, "hair"), c(0, 17.2, 3.9, 9.4, 1.4, .6, "hair"), c(0, 12, -3.4, 10, 7, 2.6, "hair")] + [c(x, 12, -.6, 1.2, 6.6, 6, "hair") for x in (-4.9, 4.9)]
    # thin spectacles, an open work jacket and the depot keys
    e += [q for x in (-2.1, 2.1) for q in (c(x, 15, 4.3, 3, .3, .2, "gold2"), c(x, 13, 4.3, 3, .3, .2, "gold2"), c(x - 1.4, 13, 4.3, .3, 2.2, .2, "gold2"), c(x + 1.4, 13, 4.3, .3, 2.2, .2, "gold2"))] + [c(0, 14.4, 4.4, 1.2, .3, .2, "gold2")]
    e += [c(0, 0, 3.2, 4, 6.4, .5, "cream"), *(c(s * 3.6, 0, 3.4, 3.4, 6.2, .7, "teal") for s in (-1, 1))]
    return e + [*round_z(.9, 3.8, 4.4, "brass", 4.6, 4.2), c(4.4, 1.6, 4, .5, 2.2, .3, "brass"), c(5.2, 2, 4, .5, 1.8, .3, "steel")]


BUSTS = {f.__name__: f() for f in (peddler, technician, pawnbroker, quartermaster, collector, importer)}


def picture(n, px=64, k=6):
    """The bust, cut off at the lower edge, before a plain ground in its own color that is lighter behind the head."""
    V = rotation(*VIEW); p = corners(BUSTS[n]) @ V.T; side = px * k; scale = side / 25.5
    a = render(BUSTS[n], V, scale, (side, side), V.T @ np.array([p[:, 0].mean() * .3, 11.6, 0])).astype(float).reshape(px, k, px, k, 4)
    on = a[..., 3] > 0; cnt = np.maximum(on.sum((1, 3)), 1); full = on.mean((1, 3)) >= .45
    Y, X = np.mgrid[0:px, 0:px]; glow = np.clip(1.35 - np.hypot(X - px / 2, Y - px * .42) / (px * .62), .55, 1.35)
    out = np.zeros((px, px, 4)); out[..., :3] = np.array(BACK[n])[None, None] * glow[..., None]; out[..., 3] = 255
    out[..., :3][full] = np.clip((a[..., :3] * on[..., None]).sum((1, 3)) / cnt[..., None] * 1.12 + 4, 0, 255)[full]
    edge = art.spread(full) & ~full; out[..., :3][edge] = (20, 18, 22)
    return out.astype(np.uint8)


def pictures():
    return {n: picture(n) for n in BUSTS}


if __name__ == "__main__":
    import sys

    from PIL import Image
    s = Image.new("RGB", (5 * 330, 420), (40, 40, 46))
    for i, a in enumerate(pictures().values()):
        q = Image.fromarray(a); s.paste(q.resize((320, 320), 0), (i * 330 + 5, 5)); s.paste(q.resize((32, 32), Image.BOX).resize((64, 64), 0), (i * 330 + 5, 340)); s.paste(q, (i * 330 + 90, 340))
    s.save(sys.argv[1])
