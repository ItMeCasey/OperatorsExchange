"""Loot and money: name -> boxes. The front looks to +z."""
import math

from art import box, c, round_x, round_y, round_z
from stats import ITEMS

UPRIGHT, STEEP, LEANING, FLAT = (30, -35, 0), (52, -35, 0), (18, -30, -45), (62, -25, 0)
KEY = {"w": "white", "k": "black", "r": "red", "g": "paint", "G": "paint2", "b": "brass", "c": "cream", "s": "steel", "S": "steel2", "y": "yellow", "o": "orange", "u": "blue", "l": "leaf", "d": "dark", "n": "walnut", "B": "brass2", "t": "copper", "p": "peach", "a": "gold", "A": "gold2", "i": "silver", "I": "silver2", "e": "gem", "N": "navy", "P": "pink", "h": "fur2", "O": "olive2", "v": "note2", "m": "lcd2", "T": "teal"}


def art(rows, x, y, z, px, deep=.2, flat=False):
    """A small picture facing +z with its middle at x, y; lying flat, y is the height and z the middle."""
    h, w, out = len(rows), max(map(len, rows)), []
    for r, row in enumerate(rows):
        k = 0
        while k < len(row):
            e = k
            while e < len(row) and row[e] == row[k]: e += 1
            if row[k] != ".":
                a, b = x + (k - w / 2) * px, x + (e - w / 2) * px
                out.append(box(a, b, y - .1, y + deep, z + (r - h / 2) * px, z + (r + 1 - h / 2) * px, KEY[row[k]]) if flat else box(a, b, y + (h / 2 - r - 1) * px, y + (h / 2 - r) * px, z - .1, z + deep, KEY[row[k]]))
            k = e
    return out


def ring(r, wide, y0, y1, m, n=8, x=0., z=0.):
    """An open ring lying flat."""
    k = r * .4142 * 2 + .1
    return [box(x - k / 2, x + k / 2, y0, y1, z + r - wide, z + r, m, ("y", i * 45, (x, 0, z))) for i in range(n)]


def ring_z(r, wide, z0, z1, m, x=0., y=0.):
    k = r * .4142 * 2 + .1
    return [box(x - k / 2, x + k / 2, y + r - wide, y + r, z0, z1, m, ("z", i * 45, (x, y, 0))) for i in range(8)]


def ring_x(r, wide, x0, x1, m, y=0., z=0.):
    k = r * .4142 * 2 + .1
    return [box(x0, x1, y + r - wide, y + r, z - k / 2, z + k / 2, m, ("x", i * 45, (0, y, z))) for i in range(8)]



def pages(w, d, h, cover, back, y=0.):
    """A closed book lying flat, the spine on the left."""
    return [c(0, y, 0, w, .5, d, back), c(.2, y + .4, 0, w - .6, h - .8, d - .6, "paper"), c(0, y + h - .5, 0, w, .5, d, cover), box(-w / 2 - .1, -w / 2 + .5, y, y + h, -d / 2, d / 2, back)]


def screen_lines(x, y, z, w, m, rows, gap=.8):
    return [box(x - w / 2, x - w / 2 + w * k, y - i * gap, y - i * gap + .35, z - .1, z + .15, m) for i, k in enumerate(rows)]


def necklace(r, m, m2, bead=.9, drop=None):
    """Lying open in a ring, as round beads."""
    e = []
    for i in range(18):
        a = math.radians(i * 20 + 10); x, z = r * math.sin(a), r * .85 * math.cos(a); s = bead * (1.15 if abs(math.sin(a)) < .6 and z > 0 else .9)
        e.append(c(x, 0, z, s, s, s, m if i % 2 else m2, ("y", (i * 20 + 10) % 90 - 45, (x, 0, z))))
    return e + (drop or [])


# money
def coin():
    e = []
    for i, (x, z) in enumerate(((0, 0), (.3, -.2), (-.2, .2))):
        e += round_y(3, i * .9, i * .9 + .8, "brass" if i % 2 == 0 else "brass2", x, z)
    return e + round_y(2.3, 2.5, 2.75, "brass2", -.2, .2) + [c(-.2, 2.7, .2, .7, .3, 3, "brass"), c(-.2, 2.7, .2, 2.4, .3, .7, "brass")] + [*round_z(2.4, 2.8, 3.5, "brass", 4, 2.4), *round_z(1.8, 3.4, 3.65, "brass2", 4, 2.4), box(3.7, 4.3, 1.4, 3.4, 3.6, 3.85, "brass")]


def paper_money(y, m="note", turn=0):
    r = ("y", turn, (0, 0, 0)) if turn else None
    return [box(-5.6, 5.6, y, y + .35, -2.8, 2.8, m, r)]


def note():
    e = [*paper_money(0), c(0, .25, 0, 10.2, .2, 4.6, "note2"), c(0, .35, 0, 9.6, .2, 4, "note")] + round_y(1.4, .4, .75, "cream") + [c(0, .6, 0, .5, .3, 1.8, "note2"), c(0, .6, 0, 1.5, .3, .5, "note2")]
    return e + [c(x, .4, z, 1.1, .25, .7, "cream") for x in (-4, 4) for z in (-1.4, 1.4)] + [c(s * 2.7, .4, 0, .9, .25, 2.2, "note2") for s in (-1, 1)]


def banded(y=0., x=0., z=0.):
    """A strap of notes."""
    e = [c(x, y, z, 10.4, 1.5, 4.8, "note"), c(x, y + .5, z, 10.5, .25, 4.9, "note2"), c(x, y + 1, z, 10.5, .2, 4.9, "cream"), c(x, y + 1.45, z, 9.4, .2, 3.8, "note2"), c(x, y + 1.55, z, 8.8, .2, 3.2, "note")]
    return e + [c(x + s * 3.4, y + 1.6, z, 1, .25, 1.6, "note2") for s in (-1, 1)] + [c(x, y - .05, z, 2.2, 1.95, 5, "cream"), c(x, y + 1.8, z, 1.2, .2, 1.6, "red")]


def notes():
    return banded()


def bundle():
    e = [q for i in range(3) for k in (-1, 1) for q in banded(i * 1.95, 0, k * 2.6)]
    return e + [c(s * 3.9, -.1, 0, .8, 6.1, 10.5, "sack") for s in (-1, 1)]


# household
def matches():
    e = [c(0, 0, 0, 7, 2.4, 4.6, "red"), c(0, .3, .7, 6.4, 1.8, 5.2, "paper"), c(0, 2.3, 0, 5.4, .2, 3, "yellow"), c(0, .5, 0, 7.1, 1.4, 3.4, "brown2")] + art(["..r..", ".rrr.", ".ror.", ".ror.", "..r.."], 0, 2.4, 0, .5, .2, True)
    return e + [box(-2.6 + i * 1.1, -2.2 + i * 1.1, 1.4, 1.8, 2.6, 6 + (i % 3) * .5, "wood") for i in range(5)] + [box(-2.7 + i * 1.1, -2.1 + i * 1.1, 1.3, 1.9, 5.8 + (i % 3) * .5, 6.7 + (i % 3) * .5, "red") for i in range(5)]


def mug():
    e = round_y(3, 0, 6.6, "teal") + round_y(3.05, 1.2, 1.8, "cream") + round_y(3.05, 4.8, 5.4, "cream") + round_y(3.1, 6.4, 7, "cream") + round_y(2.5, 6.8, 7.05, "choc2")
    return e + [box(2.8, 5, 5, 5.9, -.6, .6, "teal"), box(4.3, 5.2, 1.6, 5.8, -.6, .6, "teal"), box(2.8, 5, 1.3, 2.2, -.6, .6, "teal")] + [c(1.4, 7, .6, .9, .4, .9, "cream")]


def playing_cards():
    e = [c(-1.6, 0, 0, 5, 7.4, 1.9, "red"), c(-1.6, .4, 0, 4.2, 6.6, 2, "white"), c(-1.6, 1, 0, 3.4, 5.4, 2.1, "red2"), c(-1.6, 7.2, 0, 4.4, .7, 1.4, "white")] + art(["..w..", ".www.", "wwwww", ".www.", "..w.."], -1.6, 3.7, 1.05, .5)
    e += [box(1.6, 5.8, .2, 6.4, 1.2, 1.5, "white", ("z", -14, (3, 0, 1))), box(1.2, 5.4, .1, 6.3, 1.6, 1.9, "white", ("z", 2, (3, 0, 1)))]
    return e + art([".r.r.", "rrrrr", "rrrrr", ".rrr.", "..r.."], 3.4, 3.3, 1.95, .5) + [box(1.6, 2.2, 5.2, 5.9, 1.8, 2, "red"), box(4.4, 5, .6, 1.3, 1.8, 2, "red")]


def batteries():
    e = []
    for x, z, m in ((-2.5, 0, "black"), (0, .5, "black"), (2.5, 0, "black")):
        e += round_y(1.15, 0, 5, m, x, z) + round_y(1.17, 4.9, 6.9, "copper", x, z) + round_y(1, 6.8, 7.1, "steel", x, z) + round_y(.45, 7, 7.8, "steel", x, z) + [c(x, 5.5, z + 1.1, .9, .3, .25, "white"), c(x, 5.2, z + 1.1, .3, .9, .25, "white")]
    return e + [c(0, 2, 0, 7.6, 1.6, 3, "yellow"), c(0, 2.3, 1.5, 4, 1, .3, "dark")]


def toothpaste():
    e = [box(-5, 2.4, 0, 2.2, -1.6, 1.6, "white"), box(-5.8, -4.8, .1, 2.9, -2, 2, "sky"), box(-4.4, 1.8, .6, 1.6, -1.65, 1.65, "blue"), box(-3.8, .6, 2.1, 2.35, -.9, .9, "blue"), box(-3.4, -1, 2.2, 2.5, -.3, .3, "white")]
    return e + round_x(.8, 2.3, 3.2, "white", 1.1) + round_x(1.1, 3.1, 4.8, "red", 1.1) + [box(.8, 1.5, 2.1, 2.4, -1.2, 1.2, "red")]


def toilet_paper():
    e = ring(3.6, 2.4, 0, 6, "white") + ring(1.5, .35, -.05, 6.05, "sack") + [box(3.2, 3.75, -.2, 5.9, -1, 3.6, "white"), box(3.3, 3.85, -.1, .15, -1, 3.6, "gauze2")]
    return e + [box(3.5, 3.86, 1.2 + i * 1.5, 1.5 + i * 1.5, -.6 + (i % 2), .3 + (i % 2), "sky") for i in range(3)]


def paperback():
    e = pages(7, 9.6, 2.2, "orange", "red2") + [c(.2, 2.05, -2.8, 5.4, .25, 1.2, "cream"), c(.2, 2.05, -1, 3.6, .25, .7, "cream")]
    return e + art(["..y..", ".yyy.", "..y..", "kkkkk", ".kkk."], .2, 2.05, 2.1, .75, .25, True) + [box(1.6, 2.6, .9, 1.2, 4.4, 5.9, "teal")]


def rubber_duck():
    e = [c(0, .4, 0, 7.4, 3.2, 5.2, "yellow"), c(0, 0, 0, 6, 1, 4.2, "cheese2"), c(-.2, 1, 0, 6, 2.2, 6, "yellow"), box(-4.8, -3, 2.8, 4.8, -1.2, 1.2, "yellow", ("z", -20, (-3, 3, 0))), c(-.6, 1.7, 3, 3.2, 1.5, .5, "cheese2"), c(-.6, 1.7, -3, 3.2, 1.5, .5, "cheese2")]
    return e + [c(2, 3.4, 0, 4, 3.8, 4, "yellow"), c(2, 3.8, 0, 3.2, 3, 4.6, "yellow"), c(2, 7, 0, 2.6, .5, 2.6, "yellow"), box(3.8, 5.6, 4.4, 5, -1.1, 1.1, "orange"), box(3.8, 5.3, 4.9, 5.4, -.9, .9, "orange")] + [q for s in (-1, 1) for q in (c(3, 5.4, s * 2.25, .9, 1.1, .3, "black"), c(3.2, 6, s * 2.35, .4, .4, .25, "white"))]


def wallet():
    e = [c(0, 0, 0, 8, .8, 6, "leather"), c(0, .7, -.3, 7.4, 1, 5, "brown2"), c(.6, 1, -.6, 7, .4, 5.4, "note"), c(.2, 1.3, -.4, 7, .3, 5.2, "note2"), c(0, 1.5, .2, 8, .8, 5.6, "leather", ("x", -5, (0, 1.5, 3)))]
    return e + [box(-3.6, 3.6, 2.4, 2.62, 2.3, 2.55, "tan"), box(2.6, 4.4, .9, 2.3, -.8, .8, "brown2"), c(3.4, 2.2, 0, 1, .5, 1, "brass"), box(-3, .4, 1.1, 1.5, -4.2, -2, "blue"), box(-2.4, 1, 1.4, 1.7, -3.8, -2, "red")]


def toy_car():
    e = [c(0, .9, 0, 9.4, 2, 4.2, "red"), c(0, 1.2, 0, 9.8, 1.2, 3.8, "red"), c(-.4, 2.8, 0, 5, 1.9, 3.6, "red"), c(-.4, 3, 0, 5.1, 1.3, 3.2, "sky"), c(-.4, 3, 0, 4.2, 1.3, 3.7, "sky"), c(-.4, 2.9, 0, .5, 1.6, 3.75, "red"), c(-.4, 4.6, 0, 4.6, .3, 3.4, "white")]
    for x in (-2.9, 2.9):
        for s in (-1, 1): e += round_z(1.25, *sorted((s * 1.6, s * 2.4)), "black", x, 1.2) + round_z(.6, *sorted((s * 2.3, s * 2.5)), "steel", x, 1.2)
    return e + [c(4.8, 1.7, s * 1.3, .4, .7, .8, "yellow") for s in (-1, 1)] + [c(-4.8, 1.7, s * 1.3, .4, .7, .8, "red2") for s in (-1, 1)] + [c(0, 4.7, 0, 4.7, .25, .8, "blue"), c(3.6, 2.85, 0, 2.2, .15, .8, "white")]


def cigarettes():
    e = [c(0, 0, 0, 5.2, 7, 2.2, "white"), c(0, 1.8, 0, 5.3, 3.2, 2.3, "navy"), c(0, 1.4, 0, 5.3, .3, 2.32, "gold"), c(0, 5.1, 0, 5.3, .3, 2.32, "gold"), c(-.9, 6.8, 0, 3.4, .7, 2, "foil")] + art(["..a..", ".aaa.", "aaaaa", ".aaa.", "..a.."], 0, 3.4, 1.15, .45)
    return e + [q for x, h in ((-2, 8.6), (-1.1, 9.4), (-.2, 8.2)) for q in (c(x, 6.6, .3, .7, h - 6.6, .7, "cracker"), c(x, h, .3, .68, .25, .68, "brown"))]


def sunglasses():
    e = [box(-.9, .9, 2.6, 3.2, -.3, .3, "black")]
    for s in (-1, 1):
        a, b = sorted((s * .7, s * 4.8)); e += [box(a, b, .4, 3.6, -.35, .35, "black"), box(a + .4, b - .4, .7, 3.1, -.45, .45, "amber"), box(a + .7, a + 1.3, 1.9, 2.8, .4, .55, "peach")]
        a, b = sorted((s * 4.4, s * 5)); e += [box(a, b, 2.5, 3.4, -6, .3, "black"), box(a, b, 1.2, 2.9, -7, -5.7, "black"), box(*sorted((s * 4.95, s * 5.1)), 2.7, 3.2, -1.6, -.4, "gold")]
    return e


def alarm_clock():
    e = round_z(3.6, -1.5, 1.4, "red", 0, 4.4) + round_z(3.1, 1.3, 1.6, "white", 0, 4.4) + [box(-.2, .2, 6.5, 7.2, 1.5, 1.8, "black", ("z", a, (0, 4.4, 0))) for a in range(0, 360, 30)] + [box(-.22, .22, 4.4, 6.2, 1.6, 1.95, "black", ("z", 50, (0, 4.4, 0))), box(-.18, .18, 4.4, 7, 1.6, 2, "black", ("z", -45, (0, 4.4, 0))), *round_z(.4, 1.6, 2.1, "red2", 0, 4.4)]
    for s in (-1, 1):
        e += round_y(1.5, 7.9, 9.3, "brass", s * 2.4) + round_y(.9, 9.2, 9.8, "brass", s * 2.4) + [c(s * 2.2, 7, 0, .6, 1.2, .6, "steel2"), box(s * 2.4 - .5, s * 2.4 + .5, -.2, 1.8, -.6, .6, "steel2", ("z", s * 20, (s * 2.4, 1.6, 0)))]
    return e + [c(0, 7.8, 0, .5, 2, .5, "steel2"), c(0, 9.2, 0, 1.6, .7, .8, "steel")]


def teddy_bear():
    e = [c(0, 1, 0, 5, 4.6, 3.8, "fur"), c(0, 1.5, .4, 3.4, 3.4, 3.7, "fur2"), c(0, 5.4, 0, 5.6, 4.4, 4.4, "fur"), c(0, 5.8, 2.2, 2.6, 2, 1.2, "fur2"), c(0, 7, 2.8, 1, .7, .4, "black")]
    for s in (-1, 1):
        e += [c(s * 2.4, 9.2, 0, 1.9, 1.7, 1.2, "fur"), c(s * 2.4, 9.4, .5, 1.1, 1.1, .5, "fur2"), c(s * 1.3, 7.7, 2.2, .6, .7, .3, "black"), box(s * 3.1 - .9, s * 3.1 + .9, 2, 5.4, -1, 1, "fur", ("z", s * 24, (s * 2.4, 5, 0))), c(s * 1.8, 0, 1.6, 2, 2, 4, "fur"), c(s * 1.8, .4, 3.6, 1.3, 1.3, .3, "fur2")]
    return e + [c(0, 5, 1.9, 1, .9, .8, "red2"), c(-1.2, 4.8, 2, 1.6, 1.3, .5, "red"), c(1.2, 4.8, 2, 1.6, 1.3, .5, "red"), c(-1.4, 2.4, 2.2, 1, 1, .25, "tan")]


def umbrella():
    e = [*round_y(.35, 2, 12.6, "steel2"), *round_y(.3, 12.5, 13.8, "steel"), box(-.6, .6, 0, 3, -.6, .6, "walnut"), box(-.6, 2.8, -1, .2, -.6, .6, "walnut"), box(1.7, 2.8, -.8, 1.4, -.6, .6, "walnut")]
    for r, y0, y1, m in ((6.6, 7, 8.1, "red"), (5.9, 8, 9.2, "red"), (4.8, 9.1, 10.3, "red"), (3.4, 10.2, 11.3, "red"), (1.8, 11.2, 12.2, "red2")): e += round_y(r, y0, y1, m)
    return e + [box(-.5, .5, y0 - .02, y1 + .03, r - .6, r + .15, "white", ("y", a, (0, 0, 0))) for r, y0, y1 in ((6.6, 7, 8.1), (5.9, 8, 9.2), (4.8, 9.1, 10.3), (3.4, 10.2, 11.3)) for a in range(0, 360, 90)] + [box(-.35, .35, 6.3, 7.2, 6, 6.6, "steel", ("y", a, (0, 0, 0))) for a in range(0, 360, 45)]


def snow_globe():
    e = round_y(3.2, 0, 1.6, "walnut") + round_y(3.4, 0, .6, "walnut2") + round_y(2.8, 1.5, 2.2, "gold") + round_y(2.7, 2.1, 2.8, "white")
    e += [c(-.7, 2.6, 0, 2.2, 1.8, 2, "red2"), c(-.7, 4.3, 0, 2.7, .5, 2.4, "white"), c(-.7, 4.7, 0, 1.6, .5, 2.4, "white"), c(-.7, 2.7, 1, .6, 1.1, .2, "glow"), c(1.3, 2.7, .3, 1.6, 1, 1.6, "green2"), c(1.3, 3.6, .3, 1.1, 1, 1.1, "green"), c(1.3, 4.5, .3, .6, .8, .6, "white")]
    e += [box(x - .17, x + .17, 2.4, 6.6, z - .17, z + .17, "water") for x, z in ((2.7, 1.1), (-2.7, 1.1), (1.1, 2.7), (-1.1, 2.7), (2.7, -1.1), (-2.7, -1.1), (1.1, -2.7), (-1.1, -2.7))]
    return e + round_y(2.7, 6.5, 7.3, "water") + round_y(1.9, 7.2, 8, "water") + round_y(1, 7.9, 8.3, "white") + [c(x, y, z, .35, .35, .35, "white") for x, y, z in ((0, 5.6, 1.5), (1.6, 5.8, 1), (-1.7, 5.7, 1.3), (.8, 4.9, 1.9), (-2, 3.9, 1.6))]


def perfume():
    e = [c(0, 0, 0, 5.4, 5.4, 2.8, "crystal"), c(0, .6, 0, 4.4, 3.6, 2.9, "pink"), c(0, 5.3, 0, 3.4, .7, 2.2, "crystal"), *round_y(.8, 5.9, 7, "gold"), c(0, 6.9, 0, 2.4, 2, 2, "gold"), c(0, 8.8, 0, 1.8, .4, 1.4, "gold2")]
    return e + [c(0, 1.4, 1.4, 2.6, 1.9, .3, "cream"), c(0, 2.3, 1.55, 1.6, .3, .25, "gold2"), c(0, 1.8, 1.55, 1, .25, .25, "gold2"), c(-1.9, 1, 1.42, .4, 3, .15, "white")]


def steel_lighter():
    e = [c(0, 0, 0, 4, 5, 1.8, "silver"), c(0, .6, .8, 2.8, 3.6, .35, "silver2"), c(.4, 4.9, 0, 2.6, 1.5, 1.4, "steel2"), *round_z(.55, -.5, .5, "iron", -1, 6), box(1.7, 2.3, 4.6, 5.2, -.8, .8, "steel2"), box(2, 6.4, 5, 7.4, -.9, .9, "silver", ("z", 14, (2, 5, 0)))]
    return e + [c(.4, 6.3, 0, .5, .8, .5, "white"), c(.4, 7, 0, 1, 1.6, 1, "hot"), c(.4, 8.4, 0, .5, .9, .5, "yellow")] + art(["i...i", ".i.i.", "..i..", ".i.i.", "i...i"], 0, 2.4, 1, .45)


# electronics
def calculator():
    e = [c(0, 0, 0, 5.6, 1, 8.8, "dark"), c(0, .9, .2, 5, .2, 8, "pad"), c(0, 1, -2.8, 4.4, .3, 1.8, "lcd2"), c(.8, 1.2, -2.8, 2, .2, .9, "black"), c(1.2, 1, -4, 1.8, .25, .5, "copper")]
    return e + [c(-1.8 + i * 1.2, 1, -.9 + j * 1.2, .9, .5, .85, "orange" if i == 3 else "cream" if j else "steel2") for i in range(4) for j in range(4)]


def flip_phone():
    e = [c(0, 0, 0, 4.6, 1.1, 7, "blue2"), c(0, 1, .4, 3.8, .2, 5.4, "dark"), *round_x(.7, -2.2, 2.2, "steel2", 1.2, -3.6)] + [c(-1.2 + i * 1.2, 1.1, -.6 + j * 1, .9, .3, .7, "sky") for i in range(3) for j in range(4)] + [c(0, 1.1, -1.7, 1.6, .35, .8, "steel")]
    lid = ("x", -22, (0, 1.2, -3.6)); return e + [box(-2.3, 2.3, 1.4, 8.4, -4.2, -3.2, "blue2", lid), box(-1.8, 1.8, 2.6, 7.4, -3.3, -3.05, "black", lid), box(-1.6, 1.6, 3.1, 6.9, -3.15, -2.95, "lcd", lid), box(-1.6, 1.6, 6, 6.5, -3.05, -2.9, "white", lid), box(-1, 1, 7.7, 8, -3.3, -3.1, "steel", lid), box(1.4, 2, 8.2, 9.8, -4, -3.4, "black", lid)]


def earphones():
    e = [c(0, 0, 0, 6, 2.2, 5, "white"), c(0, 2, 0, 5.2, .5, 4.2, "gauze2"), c(0, 2.1, 0, 4.4, .45, 3.4, "dark"), box(-3, 3, 2.2, 6.4, -3.2, -2.2, "white", ("x", -18, (0, 2.2, -2.4))), box(-2.3, 2.3, 2.9, 5.8, -2.3, -2.1, "gauze2", ("x", -18, (0, 2.2, -2.4))), c(0, .9, 2.5, .6, .5, .25, "led")]
    return e + [q for s in (-1, 1) for q in (c(s * 1.2, 2.3, .4, .8, 2.6, .8, "white"), *round_y(.9, 4.4, 5.6, "white", s * 1.2, .4), c(s * 1.2, 4.6, 1.2, .8, .8, .6, "black"))]


def memory_stick():
    e = [box(-4.4, 1.6, 0, 1.6, -1.6, 1.6, "red"), box(-4.4, -3.6, .3, 1.3, -1.7, 1.7, "red2"), box(1.5, 4.6, .2, 1.4, -1.2, 1.2, "steel"), *(box(3.2, 3.9, 1.3, 1.5, z - .3, z + .3, "black") for z in (-.55, .55)), box(-3, .4, 1.5, 1.75, -1, 1, "white"), box(-2.6, -.6, 1.7, 1.9, -.5, -.2, "dark"), box(-2.6, -1.2, 1.7, 1.9, .2, .5, "dark"), box(.8, 1.2, 1.5, 1.8, -.2, .2, "led")]
    return e + [box(-5.2, -4.3, .5, 1.1, -.8, -.4, "steel2"), box(-5.2, -4.3, .5, 1.1, .4, .8, "steel2"), box(-5.6, -5.1, .5, 1.1, -.8, .8, "steel2")]


def cassette_player():
    e = [c(0, 0, 0, 6, 8, 2, "blue"), c(0, .5, .3, 5.2, 7, 1.8, "steel2"), c(-.4, 2, 1.1, 4, 3.4, .3, "black"), c(-.4, 2.3, 1.25, 3.4, 2.2, .25, "orange"), *(q for s in (-1, 1) for q in round_z(.6, 1.3, 1.6, "white", -.4 + s, 3.5)), c(-.4, 6.2, 1.15, 3.6, .6, .3, "white")]
    e += [c(-1.6 + i * 1.2, 7.9, 0, .9, .6, 1.2, "orange" if i == 1 else "black") for i in range(3)] + [c(2.4, 7.8, 0, .7, 1.6, .7, "black"), c(2.4, 9.2, 0, .3, 2.4, .3, "black")]
    return e + [box(-3.6, -2.9, 8.4, 11.6, -.4, .4, "steel2"), box(-3.6, 5.6, 11.4, 12, -.4, .4, "steel2"), box(4.9, 5.6, 7.4, 11.6, -.4, .4, "steel2"), *round_x(1.5, 4.4, 5.4, "orange", 6.8), *round_x(1.5, -3.9, -3.1, "orange", 8), box(2.2, 2.6, 11, 11.3, -.15, .15, "black")]


def speaker():
    e = round_x(2.8, -5, 5, "teal", 3) + [q for s in (-1, 1) for q in round_x(3, *sorted((s * 4.2, s * 5.4)), "black", 3)] + [q for s in (-1, 1) for q in round_x(1.8, *sorted((s * 5.3, s * 5.6)), "steel2", 3)] + [q for s in (-1, 1) for q in round_x(.8, *sorted((s * 5.5, s * 5.8)), "black", 3)]
    return e + [c(0, 2, 2.7, 3, 1.8, .4, "black"), c(0, 2.5, 2.85, 2, .7, .3, "white"), *(c(x, 5.7, 0, 1, .4, 1, "white" if x else "orange") for x in (-1.6, 0, 1.6)), c(0, -.2, 0, 5, .6, 3, "black"), box(3.4, 4, 5.4, 7.2, -.3, .3, "orange"), box(-4, 4, 7, 7.5, -.4, .4, "orange"), box(-4, -3.4, 5.4, 7.2, -.3, .3, "orange")]


def memory_module():
    e = [c(0, .8, 0, 12, 4, .5, "board"), *(c(-5.3 + i * .82, 0, 0, .55, 1.1, .55, "brass") for i in range(14) if i != 6)]
    return e + [c(-4.2 + i * 2.1, 1.7, 0, 1.6, 2.2, 1.2, "black") for i in range(5)] + [c(-4.2 + i * 2.1, 3.1, .55, .9, .3, .2, "steel2") for i in range(5)] + [c(s * 5.9, 2.4, 0, .5, .9, .7, "dark") for s in (-1, 1)] + [c(0, 4.7, 0, 11.6, .2, .6, "lime")]


def smartphone():
    e = [c(0, 0, 0, 5.6, 10.6, .9, "black"), c(0, .1, 0, 5.8, 10.4, .6, "steel2"), c(0, .6, .4, 5, 9.4, .25, "lcd"), c(0, 9.4, .5, 1.6, .4, .3, "black"), box(2.8, 3, 6, 7.8, -.2, .2, "steel")] + [c(-1.6 + i * 1.6, 3.2 + j * 1.6, .55, 1.1, 1.1, .25, ("orange", "white", "lime", "red", "yellow", "purple")[i + j * 3]) for i in range(3) for j in range(2)]
    return e + [c(0, 7.4, .55, 3.4, .9, .25, "white"), c(0, 1, .55, 4.4, 1.4, .22, "blue"), *(c(-1.4 + i * 1.4, 1.3, .65, .8, .8, .25, "white") for i in range(3))]


def hard_drive():
    e = [c(0, 0, 0, 7.6, 2, 10, "steel2"), c(0, 1.9, 0, 7, .4, 9.4, "steel"), *round_y(2.7, 2.2, 2.55, "silver", 0, -1.4), *round_y(2.2, 2.45, 2.7, "steel2", 0, -1.4), *round_y(.8, 2.6, 2.95, "steel", 0, -1.4), c(-.6, 2.2, 3, 4.6, .3, 2.2, "white"), c(-.9, 2.4, 2.6, 3.4, .2, .35, "dark"), c(-1.4, 2.4, 3.3, 2.2, .2, .35, "dark"), c(2.6, 2.2, 3, 1.2, .35, 2.2, "blue")]
    return e + [q for x in (-3, 3) for z in (-4.2, 4.2) for q in (c(x, 2.2, z, .8, .3, .8, "iron"),)] + [c(0, .3, 5, 6, 1.1, .5, "black"), *(c(-2 + i * .6, .6, 5.2, .3, .5, .3, "brass") for i in range(8))]


def game_handheld():
    e = [c(0, 0, 0, 11.4, 5.4, 1.4, "purple"), c(0, .4, 0, 11.8, 4.6, 1.2, "purple"), c(0, .8, .65, 5.8, 4, .25, "black"), c(0, 1.1, .8, 5.2, 3.4, .2, "lcd")]
    e += [c(-4.4, 2.3, .7, 1.8, .6, .5, "black"), c(-4.4, 1.7, .7, .6, 1.8, .5, "black"), *round_z(.55, .6, 1.2, "red", 4.9, 3.2), *round_z(.55, .6, 1.2, "yellow", 3.8, 2.2), c(-4.4, .7, .7, 1, .3, .3, "dark"), *(c(4 + i * .5, .7, .7, .25, .8, .2, "dark") for i in range(4)), *(c(s * 4.4, 5.2, 0, 2.4, .5, 1, "steel2") for s in (-1, 1))]
    return e + art(["....w...", "...www..", "..w.w...", "ll....ll", "llllllll"], 0, 2.6, .95, .55, .1)


def photo_camera():
    e = [c(0, 0, 0, 9, 5.6, 3, "black"), c(0, 4.6, 0, 9.1, 1.4, 3.1, "silver"), c(0, 0, 0, 9.1, .6, 3.1, "silver"), c(0, 5.9, 0, 3.4, 1.4, 2.6, "silver"), c(0, 6.2, 1.2, 1.8, .8, .3, "glass")]
    e += round_z(2.4, 1.4, 2.4, "silver2", 0, 2.8) + round_z(2.1, 2.3, 4.6, "dark", 0, 2.8) + round_z(2.25, 3.2, 3.7, "steel2", 0, 2.8) + round_z(1.6, 4.5, 4.75, "blue2", 0, 2.8) + round_z(.8, 4.7, 4.85, "sky", 0, 2.8)
    return e + round_y(.8, 5.9, 6.7, "steel2", 3.4) + round_y(.55, 5.9, 6.9, "red", 2) + round_y(.9, 5.9, 6.5, "black", -3.2) + [c(-3.2, 3.6, 1.5, 1.3, .7, .3, "glow")] + [box(s * 4.8 - .3, s * 4.8 + .3, 3.8, 5, -.6, .6, "steel2") for s in (-1, 1)] + [box(-5.2, -4.7, -1.2, 4.2, -.7, .7, "leather"), box(4.7, 5.2, -1.2, 4.2, -.7, .7, "leather")]


def processor():
    e = [c(0, .6, 0, 8, .7, 8, "board"), c(0, 1.2, 0, 6.2, .9, 6.2, "silver2"), c(0, 1.9, 0, 5.4, .4, 5.4, "silver"), c(-.6, 2.25, -1, 3, .15, .5, "steel2"), c(-.9, 2.25, .1, 2.4, .15, .4, "steel2"), c(-1.2, 2.25, 1, 1.8, .15, .4, "steel2"), c(-3.4, 1.2, 3.4, .7, .25, .7, "gold")]
    return e + [c(-3.4 + i * .97, 0, z, .4, .7, .4, "gold") for i in range(8) for z in (-3.4, 3.4)] + [c(x, 0, -2.4 + i * .97, .4, .7, .4, "gold") for i in range(6) for x in (-3.4, 3.4)]


def laptop():
    e = [c(0, 0, 0, 11, .9, 7.6, "steel2"), c(0, .8, -.7, 9.8, .2, 4.2, "dark"), c(0, .8, 2.6, 3.2, .2, 1.8, "steel")] + [c(-4.2 + i * .93, .9, -2.2 + j * 1, .72, .25, .75, "black") for i in range(10) for j in range(4)] + round_x(.4, -4.4, 4.4, "dark", .9, -3.8)
    lid = ("x", -16, (0, .9, -3.8)); return e + [box(-5.5, 5.5, .9, 8.6, -4.3, -3.7, "steel2", lid), box(-5.1, 5.1, 1.4, 8.2, -3.75, -3.55, "black", lid), box(-4.8, 4.8, 1.8, 7.8, -3.6, -3.45, "navy", lid)] + [box(-4.4, -4.4 + w, 7 - i * .8, 7.35 - i * .8, -3.5, -3.35, m, lid) for i, (w, m) in enumerate(((4, "led"), (6, "white"), (3, "led"), (5, "white"), (2, "ledr"), (4.4, "led")))] + [box(2, 4.4, 2.4, 5, -3.5, -3.35, "lcd", lid)]


def graphics_card():
    e = [c(0, .6, 0, 13, 5.6, .6, "board"), c(.3, 1, 1.1, 12, 5, 2, "dark"), c(.3, 1.2, 2.1, 11.4, 4.6, .3, "black"), c(.3, 5.9, 1.2, 12, .4, 2, "red"), c(-6.6, .2, .8, .4, 6.6, 2.8, "steel"), *(c(-6.8, 1.4 + i * 1.6, .9, .4, 1, 1.6, "black") for i in range(3)), *(c(-3.6 + i * .62, 0, 0, .4, .8, .7, "gold") for i in range(9))]
    for x in (-2.8, 3.2):
        e += round_z(2.1, 2.3, 2.6, "pad", x, 3.5) + [box(x - .35, x + .35, 3.5, 5.4, 2.5, 2.85, "steel2", ("z", a, (x, 3.5, 0))) for a in range(0, 360, 45)] + round_z(.7, 2.6, 3, "red", x, 3.5)
    return e + [c(5.4, 6.1, .4, 1.6, .6, 1, "black"), box(.05, .45, 1.4, 5.6, 2.3, 2.6, "red", ("z", 16, (.2, 3.5, 0)))]


# valuables
def old_coin():
    return round_z(3.8, -.4, .4, "silver", 0, 3.8) + round_z(3.2, .3, .5, "silver2", 0, 3.8) + ring_z(3.82, .5, -.5, .62, "silver", 0, 3.8) + art(["..iiii...", ".iiiiii..", "iiiiiii..", "iiiiiIii.", "iiiiiiiii", "iiiiiii..", ".iiiiiii.", ".iiiii...", ".iiiii...", "iiiiiiii."], -.1, 3.8, .5, .44, .3) + art(["..I", "...", "...", "II.", "I.."], -.6, 4.6, .8, .44, .12)


def silver_spoons():
    e = []
    for x, a, z in ((-1.7, 14, 0), (0, 0, .5), (1.7, -14, 1)):
        r = ("z", a, (x * .4, 0, z)); X = x * .4; e += [box(X - .4, X + .4, 0, 8, z - .25, z + .25, "silver", r), box(X - .75, X + .75, 0, 1.6, z - .3, z + .3, "silver2", r), box(X - 1.2, X + 1.2, 8.3, 11.4, z - .35, z + .35, "silver", r), box(X - .85, X + .85, 7.8, 12, z - .35, z + .35, "silver", r), box(X - .7, X + .7, 8.8, 11.2, z + .3, z + .45, "silver2", r)]
    return e + [c(0, 3, .5, 3.6, 1.3, 2.2, "wool2"), c(0, 3.2, 1.7, 1, .9, .4, "blue2")]


def gold_ring():
    return ring_z(3.1, .85, -.7, .7, "gold", 0, 3.1) + ring_z(3.12, .3, -.3, .3, "gold2", 0, 3.1) + [c(0, 5.9, 0, 2, .9, 1.7, "gold2"), *(c(x, 6.4, z, .4, 1.1, .4, "gold") for x in (-.9, .9) for z in (-.7, .7)), c(0, 6.6, 0, 1.7, 1, 1.5, "gem"), c(0, 7.5, 0, 1.1, .5, 1, "crystal")]


def candlestick():
    e = round_y(3, 0, .8, "silver2") + round_y(2.4, .7, 1.4, "silver") + round_y(.7, 1.3, 5.4, "silver") + round_y(1.2, 2.6, 3.4, "silver2") + round_y(1.1, 5.2, 6, "silver")
    e += [box(-4, 4, 5.6, 6.3, -.45, .45, "silver")]
    for x, y in ((-3.8, 6.2), (0, 7), (3.8, 6.2)):
        e += [*round_y(.4, 5.6, y, "silver", x), *round_y(1.2, y, y + .5, "silver2", x), *round_y(.8, y + .4, y + 1.2, "silver", x), *round_y(.55, y + 1.1, y + 4.4 - abs(x) * .3, "cream", x), c(x, y + 4.4 - abs(x) * .3, 0, .2, .6, .2, "black")]
    return e + [c(.6, 9.6, .5, .4, 1.2, .3, "cream")]


def watch(body, face, strap, mark, dial=None):
    e = round_z(2.8, -.6, .8, body, 0, 6) + round_z(2.3, .7, .95, face, 0, 6) + ring_z(2.85, .5, .6, 1.15, body, 0, 6) + [box(-.17, .17, 7.5, 8.1, .9, 1.1, mark, ("z", a, (0, 6, 0))) for a in range(0, 360, 30)]
    e += [box(-.18, .18, 6, 7.3, .95, 1.2, mark, ("z", -60, (0, 6, 0))), box(-.14, .14, 6, 7.9, .95, 1.25, mark, ("z", 25, (0, 6, 0))), *round_z(.3, .95, 1.35, "red", 0, 6), box(2.7, 3.4, 5.6, 6.4, -.3, .5, body)]
    return e + strap + (dial or [])


def wristwatch():
    s = [box(-1.5, 1.5, 8.4, 12.4, -.4, .3, "leather"), box(-1.5, 1.5, -.6, 3.6, -.4, .3, "leather"), box(-1.7, 1.7, 8.2, 8.8, -.5, .5, "steel2"), box(-1.7, 1.7, 3.2, 3.8, -.5, .5, "steel2"), *(box(-.2, .2, .2 + i * .9, .6 + i * .9, .2, .4, "black") for i in range(3)), box(-1.9, 1.9, 12, 13, -.6, .6, "steel"), box(-1.2, 1.2, 12.2, 12.8, .2, .7, "leather")]
    return watch("steel", "navy", s, "white")


def gold_watch():
    s = [box(-1.7 + .12 * i, 1.7 - .12 * i, *((8.3 + i * .95, 9.1 + i * .95) if k else (2.9 - i * .95, 3.7 - i * .95)), -.4, .4, "gold" if i % 2 == 0 else "gold2") for k in (0, 1) for i in range(5)] + [box(-.4, .4, *((8.3 + i * .95, 9.2 + i * .95) if k else (2.8 - i * .95, 3.7 - i * .95)), -.3, .55, "gold2" if i % 2 == 0 else "gold") for k in (0, 1) for i in range(5)]
    return watch("gold", "white", s, "black", [box(-.3, .3, 8.5, 9, .9, 1.4, "gem", ("z", a, (0, 6, 0))) for a in (45, 135, 225, 315)] + [c(0, 4.6, .95, .9, .6, .25, "gold2")])


def pearl_necklace():
    return necklace(4.6, "pearl", "white", 1.3, [c(0, -.05, -4, 1.2, 1, .8, "gold"), c(0, 0, 5.3, 1.7, 1.6, 1.7, "pearl"), c(0, .3, 4.5, .8, .8, .7, "gold")])


def gold_chain():
    return necklace(4.8, "gold", "gold2", 1.15, [c(0, 0, 5.4, 2.6, .8, 2.6, "gold2"), c(0, .7, 5.4, 1.9, .3, 1.9, "gold"), c(0, .9, 5.4, .8, .3, .8, "red"), c(0, .2, 4, .9, .7, .7, "gold")])


def porcelain_vase():
    e = round_y(1.8, 0, .8, "blue") + round_y(2.2, .7, 2.2, "china") + round_y(3.2, 2.1, 6, "china") + round_y(3.24, 2.5, 2.9, "blue") + round_y(3.24, 5.2, 5.6, "blue") + round_y(2.4, 5.9, 7.2, "china") + round_y(1.4, 7.1, 9.2, "china") + round_y(1.45, 7.9, 8.3, "blue") + round_y(2.1, 9.1, 9.8, "china") + round_y(2.15, 9.5, 9.9, "gold") + round_y(1.5, 9.8, 9.95, "dark")
    return e + art(["..u..", "uu.uu", "..y..", "uu.uu", "..u.."], 0, 4.05, 3.2, .4) + [q for a in (45, -45) for q in (box(-.7, .7, 3.6, 4.4, 3.1, 3.4, "sky", ("y", a, (0, 0, 0))),)]


def music_box():
    e = [c(0, 0, 0, 8, 3.4, 6, "walnut"), c(0, -.2, 0, 8.6, .7, 6.6, "gold2"), c(0, 1, 0, 8.1, 1.2, 4, "gold"), c(0, 1.2, 0, 6, .9, 6.1, "gold"), c(0, 3.3, 0, 7.4, .25, 5.4, "red2"), box(-4, 4, 3.4, 8.4, -3.6, -2.8, "walnut", ("x", -10, (0, 3.4, -3))), box(-3.3, 3.3, 4.2, 7.8, -2.9, -2.65, "crystal", ("x", -10, (0, 3.4, -3)))]
    e += [*round_y(1.2, 3.4, 3.9, "gold"), c(0, 3.8, 0, .4, 1.6, .4, "peach"), c(0, 5, 0, 2.6, .5, 2.6, "pink"), c(0, 5.3, 0, 1.7, .5, 1.7, "white"), c(0, 5.7, 0, .9, 1.2, .8, "pink"), c(0, 6.9, 0, .9, 1, .9, "peach"), c(0, 7.6, -.1, 1, .6, 1, "brown2"), box(.3, .7, 6.4, 8.6, -.2, .2, "peach", ("z", -24, (.4, 6.4, 0))), box(-.7, -.3, 6.4, 8.6, -.2, .2, "peach", ("z", 24, (-.4, 6.4, 0)))]
    return e + [*round_x(.4, 4, 5.4, "gold2", 1.8), box(5, 5.5, 1.6, 3.4, -.3, .3, "gold2"), c(5.6, 3, 0, 1, .9, .9, "gold")]


def bar(m, m2, x=0., y=0., z=0.):
    return [c(x, y, z, 9.6, .9, 4.8, m2), c(x, y + .8, z, 9, .9, 4.2, m), c(x, y + 1.6, z, 8.4, .8, 3.6, m), c(x, y + 2.3, z, 6.4, .2, 2.2, m2), c(x, y + 2.4, z, 5.8, .15, 1.6, m)]


def silver_bar():
    return bar("silver", "silver2") + [c(-1.4 + i * 1.4, 2.5, 0, .8, .15, .9, "silver2") for i in range(3)]


def gold_bar():
    return bar("gold", "gold2") + [c(-1.4 + i * 1.4, 2.5, 0, .8, .15, .9, "gold2") for i in range(3)]


def oil_painting():
    e = [c(0, 0, 0, 11, 9, .8, "gold2"), c(0, 1, .2, 9, 7, .8, "dark"), box(-5.5, 5.5, 0, 1.2, -.3, .9, "gold"), box(-5.5, 5.5, 7.8, 9, -.3, .9, "gold"), box(-5.5, -4.3, 0, 9, -.3, .85, "gold"), box(4.3, 5.5, 0, 9, -.3, .85, "gold")] + [c(x, y, .4, 1.7, 1.7, 1.2, "gold2") for x in (-4.8, 4.8) for y in (-.2, 7.5)]
    e += [box(-4.3, 4.3, 4.6, 7.8, .5, .65, "peach"), box(-4.3, 4.3, 6.3, 7.8, .55, .7, "sky"), box(-4.3, 4.3, 1.2, 4.7, .5, .66, "green2"), box(-4.3, 4.3, 1.2, 2.6, .55, .7, "teal"), *round_z(.8, .6, .75, "yellow", 2.2, 5.6)]
    return e + [box(-4.3, -1, 3.6, 5.2, .6, .74, "green"), box(-3.6, -1.8, 5, 5.9, .6, .74, "green"), box(.2, 1.6, 3.5, 4.8, .65, .8, "cream"), box(0, 1.8, 4.7, 5.2, .65, .82, "red2"), box(1.6, 2.4, 1.6, 2, .65, .78, "yellow"), box(.9, 1.5, 1.8, 2.1, .65, .78, "white")]


def gemstone():
    e = round_y(3.4, 3.4, 4.6, "gem") + round_y(2.7, 4.5, 5.4, "gem") + round_y(1.9, 5.3, 5.8, "crystal") + round_y(2.7, 2.4, 3.5, "gem2") + round_y(1.9, 1.4, 2.5, "gem2") + round_y(1.1, .6, 1.5, "gem2") + round_y(.4, 0, .7, "gem2")
    return e + [c(-1.6, 4.7, 2.5, 1.2, .4, .4, "white"), c(2.6, 6.2, 1, .3, 1.5, .3, "white"), c(2.6, 6.8, 1, 1.5, .3, .3, "white")]


# military
def unit_patch():
    e = [box(-3.8, 3.8, 3, 9, -.3, .4, "olive"), box(-3, 3, 1.4, 3.2, -.3, .4, "olive"), box(-1.8, 1.8, .2, 1.6, -.3, .4, "olive"), box(-3.3, 3.3, 3.2, 8.5, .3, .55, "olive2"), box(-2.5, 2.5, 1.9, 3.4, .3, .55, "olive2"), box(-1.3, 1.3, .8, 2, .3, .55, "olive2"), box(-3.3, 3.3, 7, 8.5, .5, .65, "red2")]
    return e + art(["....y....", "...yyy...", "yyyyyyyyy", "..yyyyy..", ".yy...yy.", ".y.....y."], 0, 4.6, .6, .55) + [box(-2 + i * 1.6, -1.2 + i * 1.6, 7.4, 8.1, .6, .75, "cream") for i in range(3)]


def dog_tags():
    e = []
    for x, a, z in ((-1.3, 10, 0), (1.3, -8, .7)):
        r = ("z", a, (x, 8, z)); e += [box(x - 1.7, x + 1.7, .8, 6.8, z - .2, z + .2, "steel", r), box(x - 1.1, x + 1.1, .2, 7.4, z - .2, z + .2, "steel", r), box(x - 1.9, x + 1.9, 1.4, 6.2, z - .15, z + .15, "black", r), box(x - .35, x + .35, 6.3, 6.9, z + .1, z + .3, "black", r)] + [box(x - 1.1, x - 1.1 + w, 5 - i * .9, 5.35 - i * .9, z + .15, z + .32, "steel2", r) for i, w in enumerate((2.2, 1.6, 2, 1.2))]
    at = [(0, 7.6), (-.9, 8.4), (-1.8, 9.2), (-2.5, 10.1), (-2.6, 11.1), (-2, 12), (-1, 12.5), (0, 12.6), (1, 12.5), (2, 12), (2.6, 11.1), (2.5, 10.1), (1.8, 9.2), (.9, 8.4)]
    return e + [c(x, y, .3, .7, .7, .7, "steel" if i % 2 else "steel2") for i, (x, y) in enumerate(at)]


def id_card():
    e = [c(0, 0, 0, 10, 6.6, .4, "cream"), c(0, 5.2, .1, 10.1, 1.5, .4, "olive2"), c(-.6, 5.6, .3, 6, .5, .15, "cream"), c(-3, 1, .2, 2.9, 3.6, .3, "sky"), c(-3, 1, .3, 2.1, 1.1, .3, "olive"), c(-3, 2.1, .3, 1.2, 1.4, .3, "peach"), c(-3, 3.3, .3, 1.5, .7, .3, "brown2")]
    return e + screen_lines(1.8, 4, .25, 5, "dark", (.9, .6, .75)) + [c(3.4, .8, .2, 1.6, 1.3, .25, "gold"), c(0, .7, .2, 2.6, .3, .2, "red"), c(0, 6.4, 0, 2.2, 1, .3, "steel2"), c(0, 7.3, 0, 1.2, 2.6, .3, "black")]


def marked_map():
    e = [box(-6 + i * 4, -2 + i * 4, 0, .4, -4.5, 4.5, "map" if i != 1 else "tan", ("z", (6, -6, 6)[i], (-4 + i * 4, .2, 0))) for i in range(3)] + [c(x, .3, z, w, .35, d, m) for x, z, w, d, m in ((-4, -2.4, 3, 2, "leaf"), (3.8, 2.4, 3, 2.6, "leaf"), (-3.6, 2.6, 2.4, 1.4, "sky"), (1.8, -3, 2.4, .4, "brown"), (0, .4, .4, 4.4, "brown"))]
    X = ("y", 45, (3.4, 0, -1.6)); e += [c(3.4, .5, -1.6, 3, .35, .7, "red", X), c(3.4, .5, -1.6, .7, .36, 3, "red", X)]
    return e + [c(-4.6 + i * 1.3, .5, 1 - i * .5, .7, .3, .35, "red") for i in range(5)] + [box(-1.5, 3.8, .7, 1.3, 2.6, 3.2, "red2", ("y", 24, (0, 0, 3))), box(3.7, 4.5, .75, 1.25, 2.65, 3.15, "black", ("y", 24, (0, 0, 3)))]


def code_book():
    e = pages(7.4, 9.6, 2.4, "black", "iron2") + [c(.2, 2.25, -2.6, 5, .25, 2, "cream"), c(.2, 2.4, -2.9, 3.6, .2, .4, "red"), c(.2, 2.4, -2.1, 2.6, .2, .4, "dark"), c(2.4, -.1, 0, .9, 2.8, 9.7, "red")]
    return e + [c(-2 + i * 1.3, 2.25, .6 + j * 1.2, .8, .25, .7, "steel2" if (i + j) % 3 else "gold") for i in range(3) for j in range(3)] + [c(3.9, .8, 0, .7, 1, 1.6, "brass")]


def service_medal():
    e = [box(-2, 2, 6.4, 11, -.2, .3, "red"), box(-1.3, -.7, 6.4, 11, -.25, .4, "white"), box(.7, 1.3, 6.4, 11, -.25, .4, "white"), box(-.3, .3, 6.4, 11, -.25, .4, "blue"), box(-2.4, 2.4, 10.8, 11.8, -.4, .6, "gold2"), box(-1.6, 1.6, 5.6, 6.6, -.25, .35, "red2"), *ring_z(.7, .3, -.2, .3, "gold2", 0, 5.4)]
    return e + round_z(2, -.3, .4, "gold2", 0, 2.4) + [box(-.65, .65, 2.4, 5.1, -.2, .5, "gold", ("z", a, (0, 2.4, 0))) for a in range(0, 360, 72)] + round_z(1.1, .4, .75, "red", 0, 2.4) + round_z(.6, .7, .95, "gold", 0, 2.4)


def film_canister():
    e = round_y(2, 0, 5.2, "black", -1.6) + round_y(2.2, 5, 6, "steel2", -1.6) + round_y(2.05, 1.4, 3.8, "yellow", -1.6) + [c(-1.6, 2, 2, 1.6, 1.1, .3, "black")]
    return e + [box(1, 5.6, 0, 3.4, .4, .7, "brown2"), box(.2, 1.2, 0, 3.4, .2, .7, "brown2"), *(box(1.2 + i * .8, 1.6 + i * .8, y, y + .4, .65, .8, "paper") for i in range(6) for y in (.2, 2.8)), *(box(1.3 + i * 1.5, 2.4 + i * 1.5, .9, 2.5, .65, .78, m) for i, m in enumerate(("sky", "tan", "leaf")))]


def aerial_photos():
    e = []
    for x, z, a, y in ((-.8, -.8, 14, 0), (.6, .4, -9, .35), (0, 0, 3, .7)):
        r = ("y", a, (x, 0, z)); e += [c(x, y, z, 9, .3, 7.4, "white", r), c(x, y + .25, z, 8, .12, 6.4, "stone2", r)]
    r = ("y", 3, (0, 0, 0)); return e + [c(-2.2, 1, -1.4, 2.4, .2, 1.6, "stone", r), c(1.6, 1, -1.8, 1.6, .2, 2, "sheet", r), c(0, 1, .6, 7.8, .16, .7, "stone3", r), c(2.4, 1, 1.4, .7, .16, 2.4, "stone3", r), c(-2, 1, 1.8, 2, .2, 1, "sheet", r)] + ring(1.7, .35, 1.05, 1.35, "red", 8, 1.6, -1.7) + [c(-3.6, .9, -3.2, 1.6, .7, .5, "steel2")]


def sealed_orders():
    e = [c(0, 0, 0, 9.4, .4, 7, "tan"), c(.2, .3, 0, 9, .5, 6.6, "white"), c(0, .7, 0, 9.4, .4, 7, "tan"), box(-4.7, 4.7, 1, 1.25, -3.5, -.2, "tan2"), box(-3.2, 3.2, 1, 1.3, -.4, .9, "tan2"), box(-1.6, 1.6, 1, 1.35, .7, 1.9, "tan2")]
    return e + round_y(1.3, 1.2, 1.7, "red2", 0, 1.2) + round_y(.8, 1.6, 1.9, "red", 0, 1.2) + [c(-2.6, 1.05, 2.6, 3, .2, .5, "red"), c(3, 1.05, 2.4, 2, .2, 1, "red"), c(3, 1.2, 2.4, 1.3, .15, .4, "tan")]


def key_card():
    e = [c(0, 0, 0, 6, 9.2, .5, "white"), c(0, 6.6, .05, 6.05, 2.7, .5, "red"), c(0, 7.4, .3, 3.8, .7, .2, "white"), c(-1.4, 3.8, .2, 1.8, 1.6, .3, "gold"), c(-1.4, 4.5, .35, 1.9, .2, .2, "gold2"), c(-1.4, 3.8, .35, .2, 1.6, .2, "gold2"), c(0, .8, .05, 6.05, 1, .5, "black")]
    return e + screen_lines(0, 3, .25, 4.4, "dark", (.8, .5), .7) + art(["r.r", ".r.", "r.r"], 1.6, 4.6, .25, .5) + [c(0, 9, 0, 1.4, .8, .4, "steel2"), c(0, 9.6, 0, 1, 3, .4, "red2")]


def encrypted_drive():
    e = [c(0, 0, 0, 6.8, 2, 9.4, "dark"), c(0, .3, 0, 7.2, 1.4, 9.8, "iron"), *(c(s * 3.2, -.1, z, 1.3, 2.3, 1.3, "orange") for s in (-1, 1) for z in (-4.4, 4.4)), c(0, 1.9, -2.6, 4.8, .3, 1.9, "screen")]
    e += [c(-1.6 + i * .8, 2.1, -2.6, .5, .2, .9, "led") for i in range(5)] + [c(-1.3 + i * 1.3, 1.9, -.4 + j * 1.2, .95, .5, .85, "steel2") for i in range(3) for j in range(3)] + [c(0, 1.9, 3.6, 2, .4, .9, "red")]
    return e + [c(0, .5, 5.2, 2.2, .9, 1, "steel"), c(0, .5, 5.8, 1.3, .7, 1.6, "black")]


def flight_recorder():
    e = [c(0, .6, 0, 9.6, 4.6, 5.6, "orange"), c(0, .3, 0, 10.2, .6, 6.2, "iron"), c(-2.4, 5, 0, 4, .5, 5, "orange"), c(0, 2, 0, 9.7, .9, 5.7, "white"), c(0, 2.2, 0, 9.75, .45, 5.75, "black")] + round_x(2.3, 4.6, 6.4, "orange", 3) + round_x(1.6, 6.3, 6.8, "steel2", 3)
    return e + [box(-4.2, -3.6, 5, 7, -.4, .4, "iron2"), box(-.9, -.3, 5, 7, -.4, .4, "iron2"), box(-4.2, -.3, 6.8, 7.5, -.5, .5, "iron2"), *(c(x, y, 2.8, .6, .6, .4, "steel") for x in (-4.2, 4.2) for y in (1, 4.3)), c(2.4, 3.2, 2.7, 3, 1.4, .4, "cream"), c(2.4, 3.9, 2.85, 2.2, .3, .3, "dark"), c(2.4, 3.5, 2.85, 1.5, .3, .3, "dark"), c(2.6, 5.1, .4, 1.4, .5, 1.4, "iron"), c(2.6, 5.5, .4, .6, .4, .6, "ledr"), c(-4.4, 3.4, 1.4, 1.2, 1.4, 3, "rust")]


def sealed_case():
    e = [c(0, 0, 0, 11, 7.4, 3.2, "iron"), c(0, .4, 0, 11.4, 6.6, 2.6, "steel2"), c(0, .5, 0, 10, 6.4, 3.4, "iron2"), c(0, 3.4, 0, 11.5, .6, 3.5, "black"), *(c(s * 5, y, 0, 1.6, 1.6, 3.7, "steel") for s in (-1, 1) for y in (-.1, 5.9))]
    e += [box(-2.2, -1.5, 7.2, 9.2, -.5, .5, "black"), box(1.5, 2.2, 7.2, 9.2, -.5, .5, "black"), box(-2.2, 2.2, 8.8, 9.7, -.6, .6, "black"), *(c(x, 2.9, 1.7, 1.5, 1.7, .6, "brass") for x in (-3, 3)), c(0, 2.7, 1.7, 2.4, 1.9, .5, "dark"), *(c(-.7 + i * .7, 3.2, 2, .5, 1, .3, "white") for i in range(3))]
    return e + [c(0, 5.2, 1.7, 5.6, .9, .3, "hazard"), c(0, .9, 1.7, 1.2, .5, .3, "ledr")]


# the collection
def golden_duck():
    swap = {"yellow": "gold", "cheese2": "gold2", "orange": "gold2", "black": "gem", "white": "crystal"}
    return [dict(x, m=swap[x["m"]], a=(x["a"][0], x["a"][1] + 2.2, x["a"][2]), b=(x["b"][0], x["b"][1] + 2.2, x["b"][2]), rot=x["rot"] and (x["rot"][0], x["rot"][1], (x["rot"][2][0], x["rot"][2][1] + 2.2, x["rot"][2][2]))) for x in rubber_duck()] + [c(0, 0, 0, 9, 1.6, 7, "walnut"), c(0, 1.5, 0, 8, .8, 6, "walnut2"), c(0, .4, 3.5, 3.4, .8, .3, "gold"), c(2, 9.4, 0, 2.6, .5, 2.6, "red"), *(c(2 + x, 9.8, z, .6, .9, .6, "gold") for x in (-1, 1) for z in (-1, 1))]


def tin_robot():
    e = [c(0, 3.4, 0, 5.4, 5, 3.6, "red"), c(0, 4.2, 1.8, 3.6, 2.8, .3, "silver2"), *round_z(.7, 2, 2.4, "yellow", -.9, 5.8), *round_z(.7, 2, 2.4, "sky", .9, 5.8), c(0, 4.5, 2, 2.6, .5, .4, "black"), c(0, 8.3, 0, 1.8, .8, 1.8, "silver2"), c(0, 8.9, 0, 4.4, 3.4, 3.4, "silver"), *(c(s * 1, 10.4, 1.7, 1.1, 1.1, .4, "glow") for s in (-1, 1)), c(0, 9.4, 1.7, 2.6, .6, .3, "black"), *(c(-.8 + i * .8, 9.4, 1.8, .3, .6, .3, "silver") for i in range(3)), c(0, 12.2, 0, .5, 1.4, .5, "silver2"), c(0, 13.4, 0, 1.1, 1, 1.1, "red")]
    for s in (-1, 1): e += [c(s * 2.5, 9.9, 0, .7, 1.4, 1.4, "red2"), c(s * 1.5, 0, .3, 2, 1, 3.4, "red2"), c(s * 1.5, .9, 0, 1.4, 2.7, 1.4, "silver2"), *round_x(1, *sorted((s * 2.6, s * 3.6)), "silver2", 7.2), box(s * 3.4 - .6, s * 3.4 + .6, 3.6, 7.2, -.6, .6, "silver"), c(s * 3.8, 2.4, 0, .5, 1.5, 1.4, "red2"), c(s * 3, 2.4, 0, .5, 1.5, 1.4, "red2")]
    return e + [*round_z(.35, -3, -1.6, "brass", 0, 6), box(-1.2, 1.2, 5.4, 6.6, -3.2, -2.8, "brass")]


def chess_king():
    e = round_y(3, 0, 1, "ivory2") + round_y(2.5, .9, 1.8, "ivory") + round_y(1.8, 1.7, 2.6, "ivory") + round_y(1.3, 2.5, 7.4, "ivory") + round_y(1.5, 4.4, 4.8, "ivory2") + round_y(2.1, 7.2, 7.9, "ivory2") + round_y(1.5, 7.8, 8.4, "ivory") + round_y(1.7, 8.3, 9.4, "ivory") + round_y(2.2, 9.3, 10.6, "ivory") + round_y(2.25, 9.6, 9.9, "gold") + round_y(1.4, 10.5, 11.1, "ivory2")
    return e + [c(0, 11, 0, .7, 2.6, .6, "gold"), c(0, 11.9, 0, 2, .7, .6, "gold"), *(q for a in (0, 45) for q in (box(-2.45, 2.45, 10.2, 10.8, -.4, .4, "ivory", ("y", a, (0, 0, 0))), box(-.4, .4, 10.2, 10.8, -2.45, 2.45, "ivory", ("y", a, (0, 0, 0)))))]


def ship_in_bottle():
    e = [c(s * 3.2, 0, 0, 1, 1.8, 5, "walnut") for s in (-1, 1)] + [c(0, .3, 0, 7, .8, 1.2, "walnut2")]
    # the glass is only a few ribs, so that the ship can be seen
    e += [box(-5, 4, 5 + y - .13, 5 + y + .13, z - .13, z + .13, "crystal") for z, y in ((-3.4, 1.4), (-1.4, 3.4), (1.4, 3.4), (3.4, -1.4), (-3.4, -1.4))]
    e += [q for x in (-5.2, 3.8) for q in ring_x(3.6, .35, x, x + .3, "crystal2", 5)] + round_x(1.6, 4, 4.8, "crystal2", 5) + round_x(1.1, 4.7, 6.8, "crystal", 5) + round_x(.85, 6.6, 7.9, "cracker2", 5) + round_x(1.35, 6.2, 6.8, "crystal2", 5)
    e += [c(-.6, 1.5, 0, 8.6, .8, 4, "blue"), c(-.6, 2.2, 0, 8, .4, 3, "sky"), c(-.6, 2.5, 0, 5, 1, 1.8, "walnut"), c(-.4, 3.4, 0, 6.4, .5, 2, "red2"), c(-3, 3.8, 0, 1.4, .8, 1.9, "walnut"), box(2.6, 4, 3.7, 4.1, -.2, .2, "walnut2")]
    return e + [q for x, h, w in ((-1.9, 7.1, 1.5), (.9, 7.7, 1.9)) for q in (c(x, 3.8, 0, .35, h - 3.8, .35, "walnut2"), box(x - w / 2 - .1, x + w / 2 + .1, 4.3, 5.7, .3, .6, "white"), box(x - w / 2 + .2, x + w / 2 - .2, 5.9, h - .5, .3, .6, "white"))] + [c(1.4, 7.6, 0, 1, .5, .15, "red")]


def brass_globe():
    e = round_y(3, 0, .9, "walnut2") + round_y(2.4, .8, 1.5, "walnut") + round_y(.6, 1.4, 3, "brass") + round_y(1.7, 3.2, 4, "blue") + round_y(2.9, 3.9, 5.2, "blue") + round_y(3.5, 5.1, 8.2, "blue") + round_y(2.9, 8.1, 9.4, "blue") + round_y(1.7, 9.3, 10.1, "cream")
    e += [box(-2.6, -.4, 6.4, 8, 3.3, 3.65, "leaf"), box(-1.9, -.7, 5.4, 6.5, 3.3, 3.65, "leaf"), box(.6, 2.4, 5.4, 6.6, 3.1, 3.6, "leaf"), box(1, 1.8, 7.2, 8, 3.2, 3.6, "tan"), box(3.2, 3.65, 5.6, 7.8, -1.6, 1.2, "leaf"), box(-1.6, .6, 8.4, 9.2, 2.6, 3.05, "tan"), box(-.4, .8, 4.2, 4.9, 2.6, 3.05, "leaf")]
    return e + [box(-4.4, -3.8, 3.4, 10, -.4, .4, "brass"), box(-4.2, -.6, 2.6, 3.3, -.4, .4, "brass"), box(-4.2, -.4, 10, 10.6, -.4, .4, "brass"), box(-4.3, -3.4, 2.9, 3.9, -.35, .35, "brass2"), box(-4.3, -3.4, 9.5, 10.3, -.35, .35, "brass2"), c(0, 9.9, 0, .8, 1.2, .8, "brass"), *round_y(3.62, 6.5, 6.8, "brass")]


def crystal_skull():
    e = [c(0, 4, -.4, 6.4, 5, 6.8, "crystal"), c(0, 4.6, -.2, 7, 3.4, 5.4, "crystal"), c(0, 8.8, -.6, 5, .8, 5, "crystal"), c(0, 2, .6, 4.6, 2.4, 4.2, "crystal"), c(0, .2, .9, 4, 2, 3.4, "crystal2")]
    e += [c(s * 1.5, 4.8, 2.9, 1.9, 1.8, .5, "blue2") for s in (-1, 1)] + [c(s * 1.5, 5.2, 3, .9, .9, .5, "gem") for s in (-1, 1)] + [c(0, 3.6, 2.9, .9, 1.2, .5, "blue2"), c(0, 1.8, 2.5, 3.6, .5, .4, "blue2")] + [c(-1.4 + i * .7, 2.2, 2.6, .5, .8, .35, "white") for i in range(5)] + [c(-1.4 + i * .7, 1.2, 2.5, .5, .7, .35, "white") for i in range(5)]
    return e + [c(s * 2.9, 3.4, 1.6, 1, 1, 2.4, "crystal2") for s in (-1, 1)] + [c(-1.8, 8.2, 2.4, 1.6, .5, .5, "white")]


def toy_locomotive():
    e = [c(0, 1.2, 0, 11, .8, 3.6, "red2"), *round_x(1.7, -1.6, 4.6, "green", 3.7), *(q for x in (-.6, 1.6, 3.8) for q in round_x(1.78, x, x + .4, "gold", 3.7)), *round_x(1.4, 4.5, 5, "black", 3.7), *round_x(.6, 4.9, 5.3, "gold", 3.7), c(-3.4, 1.9, 0, 3.8, 4.6, 3.8, "green"), c(-3.4, 4, 0, 2.2, 1.7, 3.9, "sky"), c(-3.4, 6.4, 0, 4.8, .6, 4.6, "red"), *round_y(.7, 5.2, 7, "black", 3.4), *round_y(1.1, 6.9, 7.6, "gold", 3.4), *round_y(.8, 5.2, 6.2, "gold", .9)]
    for s in (-1, 1):
        for x, r in ((-3.6, 1.5), (-.4, 1.5), (2.4, 1), (4.4, 1)): e += round_z(r, *sorted((s * 1.7, s * 2.3)), "red", x, r) + round_z(r * .4, *sorted((s * 2.2, s * 2.5)), "gold", x, r)
        e.append(box(-3.8, 0, 1.3, 1.7, *sorted((s * 2.45, s * 2.7)), "steel"))
    return e + [box(5.2, 6.4, .3, 1.4, -1.7, 1.7, "red"), box(5.8, 7, 0, .8, -1.2, 1.2, "red2"), c(5, 5.1, 0, .8, 1, 1, "gold"), c(5.4, 5.3, 0, .3, .6, .6, "glow")]


def star_stone():
    r = lambda a, x, y, z: ("z", a, (x, y, z)); s = lambda a, x, y, z: ("y", a, (x, y, z))
    e = [c(0, .2, 0, 6.6, 4.4, 5.6, "star", s(20, 0, 0, 0)), c(-1.8, 0, .6, 4.6, 3.2, 5, "star", s(-25, -1.8, 0, .6)), c(1.9, .1, .2, 4.2, 3.6, 4.6, "star", r(12, 1.9, 0, .2)), c(.2, 3.8, -.4, 4.4, 2, 3.8, "star", s(-15, 0, 0, 0)), c(-.6, 5.4, -.4, 2.4, 1.2, 2.4, "star", s(35, 0, 0, 0))]
    e += [c(x, y, z, w, w * .8, .5, "iron2") for x, y, z, w in ((-2.8, 1.6, 3.1, 1.2), (1, .7, 3.1, 1), (2.9, 2.4, 2.4, .9), (-.4, 4.6, 1.7, .8))]
    for x, y, z, h, a in ((1.3, 2.6, 2.2, 4.4, -28), (.3, 2.4, 2.6, 5.4, -6), (-.8, 2.2, 2.5, 3.6, 20), (2.4, 2.4, 1.7, 3, -48)):
        e += [box(x - .6, x + .6, y, y + h, z - .6, z + .6, "star2", r(a, x, y, z)), box(x - .35, x + .35, y + h, y + h + .7, z - .35, z + .35, "crystal", r(a, x, y, z))]
    return e


MONEY = {n: f() for n, f in dict(coin=coin, note=note, notes=notes, bundle=bundle).items()}
MODELS = MONEY | {n: globals()[n]() for n in ITEMS}
TURNS = dict.fromkeys(("note", "matches", "paperback", "code_book", "marked_map", "aerial_photos", "sealed_orders", "pearl_necklace", "gold_chain", "calculator", "hard_drive", "encrypted_drive", "wallet", "processor"), FLAT) | {"umbrella": (14, -30, -18), "silver_spoons": (18, -30, -30), "sunglasses": (34, -35, 0), "memory_stick": (44, -35, 0), "notes": (40, -35, 0), "memory_module": (18, -28, 0)}
