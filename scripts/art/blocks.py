"""Blocks of the traders mod: name -> boxes. They face +z and stand on y = 0. The telephone and the shelf have their back to a wall at z = -8.
Colors are aged like the hideout's stations; the pieces on the shelf keep their bright ones."""
import numpy as np

from art import box, c, corners, round_x, round_y, round_z
from items import MODELS as ITEMS
from items import art, ring_z

STAND = (24, -32, 0)


def gauge(x, y, z, r, lit):
    return round_z(r, z - .2, z + .4, "brass", x, y) + round_z(r * .78, z + .3, z + .52, "glow" if lit else "cream", x, y) + [box(x - .1, x + .1, y - .1, y + r * .68, z + .4, z + .66, "red", ("z", 38 if lit else 62, (x, y, 0)))]


def knob(x, y, z, r, m="black"):
    return round_z(r, z - .1, z + .7, m, x, y) + round_z(r * .6, z + .6, z + .95, "steel2", x, y) + [box(x - .1, x + .1, y, y + r * .85, z + .6, z + 1.02, "white", ("z", -35, (x, y, 0)))]


def handset_y(x, y, z, n=8.4, m="black"):
    """Upright, its cups to -x."""
    return [c(x + .5, y + 1, z, 1.1, n - 2, 1.5, m), c(x + .62, y + 2.6, z, 1.1, n - 5.2, 1.7, "dark")] + [q for k in (y + 1.2, y + n - 1.2) for q in (*round_x(1.25, x - .9, x + .8, m, y=k, z=z), *round_x(1.35, x - 1.2, x - .8, "brass2", y=k, z=z))]


def cord(points, m="black", w=.42):
    """Straight pieces from point to point along one axis at a time."""
    return [box(*(q for a, b in zip(p, n) for q in (min(a, b) - w / 2, max(a, b) + w / 2)), m) for p, n in zip(points, points[1:])]


def radio(on):
    """An army field radio in a steel case, with a round dial, a loudspeaker and a handset on its side."""
    e = [c(0, 0, 0, 13.4, .8, 8.4, "iron2")] + [c(x, 0, z, 1.8, 1, 1.8, "black") for x in (-5.8, 5.8) for z in (-3.4, 3.4)]
    e += [c(0, .8, -.2, 13, 9.4, 7.6, "paint"), c(0, 10, -.2, 13.6, .7, 8.2, "paint2"), c(0, .8, -.2, 13.6, .7, 8.2, "paint2"), c(0, 1.5, 3.5, 12.2, 8.5, .5, "iron2")]
    e += [c(x, .8, z, 1, 9.9, 1, "iron") for x in (-6.4, 6.4) for z in (-3.9, 3.5)] + [c(0, y, 3.8, 12.4, .4, .6, "iron") for y in (1.4, 9.7)]
    # loudspeaker
    e += ring_z(2.5, .5, 3.7, 4.3, "steel2", -3.4, 6.7) + round_z(2.1, 3.6, 3.95, "black", -3.4, 6.7) + [c(-3.4, 5 + i * .8, 4, 3.6 if 0 < i < 4 else 2.6, .34, .34, "steel2") for i in range(5)]
    # tuning window with its needle, dial and gauge
    e += [c(2.8, 7.4, 3.9, 6, 2, .4, "brass"), c(2.8, 7.7, 4.05, 5.4, 1.4, .3, "glow" if on else "screen")] + [c(.6 + i * .74, 7.8, 4.15, .16, .8 if i % 3 == 0 else .45, .26, "walnut2" if on else "steel2") for i in range(7)] + [c(3.5, 7.75, 4.2, .22, 1.3, .3, "red")]
    e += knob(1.4, 4.9, 4, 1.55) + gauge(4.7, 5.1, 3.9, 1.35, on)
    e += [q for i, x in enumerate((-5.1, -3.4, -1.7)) for q in (c(x, 2.2, 3.9, 1, 1.3, .3, "steel2"), box(x - .2, x + .2, 2.7, 3.7, 4, 4.4, "steel", ("x", 24 if on or i else -24, (0, 2.8, 4.1))))]
    e += [q for x, m in ((.6, "led" if on else "green"), (2.2, "ledr" if on else "red2")) for q in (*round_z(.55, 3.8, 4.15, "brass2", x, 2.6), *round_z(.38, 4.1, 4.5, m, x, 2.6))] + [c(4.7, 2, 3.9, 2.4, 1.1, .3, "brass"), c(4.7, 2.3, 4.05, 1.8, .24, .24, "walnut2"), c(4.7, 2.7, 4.05, 1.3, .2, .24, "walnut2")]
    # carrying handle, vents and the antenna
    e += [c(x, 10.6, .6, .7, 1.7, 1, "iron") for x in (-4.4, 1.6)] + [c(-1.4, 12, .6, 6.8, .8, 1.3, "leather"), c(-1.4, 11.9, .6, 1.2, 1, 1.5, "brass2")]
    e += round_y(1, 10.6, 11.6, "iron", 4.9, -2.4) + round_y(.62, 11.5, 13, "brass", 4.9, -2.4) + round_y(.5, 12.9, 17, "steel", 4.9, -2.4) + round_y(.4, 16.9, 20.4, "steel", 4.9, -2.4) + round_y(.62, 20.3, 21.3, "red", 4.9, -2.4)
    e += [c(-1 + i * 1.5, 3, -4, .8, 5.4, .5, "black") for i in range(-2, 4)] + [c(0, 8.6, -4.1, 9.6, .5, .5, "iron"), c(0, 2.3, -4.1, 9.6, .5, .5, "iron")]
    e += [c(-6.7, 2.4, -.4, .6, 5.6, 5, "paint2"), c(-7, 4.6, -.4, .5, 1, 1.6, "brass"), c(-6.9, 2.9, -.4, .5, .4, 4, "hazard")]
    # handset in its clip and the cord down to the socket
    e += [c(6.9, 4.4, -.2, .8, .9, 2.8, "steel2"), c(6.9, 7, -.2, .8, .9, 2.8, "steel2")] + handset_y(8, 1.7, -.2)
    return e + round_z(.5, 3.8, 4.7, "brass2", 5.9, 3.9) + cord([(5.9, 3.9, 4.8), (7.1, 3.9, 4.8), (7.1, 1, 4.8), (8.4, 1, 4.8), (8.4, 1, -.2), (8.4, 2.4, -.2)])


def telephone(used):
    """A railway line telephone: an oak board, two bells, a crank, a mouthpiece on an arm and a sloped desk."""
    e = [box(-6, 6, 0, 22, -8, -7, "walnut"), box(-5.4, 5.4, .6, 21.4, -7.1, -6.7, "walnut2")] + [box(a, b, y, y + .7, -7.9, -6.5, "brass") for a, b, y in ((-6.2, 6.2, 21.6), (-6.2, 6.2, -.0))]
    e += [q for x in (-4.9, 4.9) for y in (1.6, 20.4) for q in round_z(.45, -6.9, -6.4, "brass", x, y)]
    # bells, the clapper between them, and a lamp
    e += [q for s in (-1, 1) for q in (*round_z(2, -5.9, -5.1, "brass", s * 2.5, 18.6), *round_z(1.5, -5.2, -4.5, "brass", s * 2.5, 18.6), *round_z(.45, -6.8, -4.1, "steel2", s * 2.5, 18.6))] + [c(0, 16.6, -5.6, .4, 2.4, .4, "steel"), *round_z(.55, -6, -5, "steel", 0, 19)]
    # the case
    e += [box(-4.4, 4.4, 7.4, 16.4, -6.9, -2.6, "paint"), box(-4.8, 4.8, 16.2, 17, -7, -2.2, "paint2"), box(-4.8, 4.8, 6.9, 7.6, -7, -2.2, "paint2"), box(-3.8, 3.8, 8, 15.8, -2.7, -2.3, "iron2")] + [box(x - .35, x + .35, 7.5, 16.3, -2.8, -2.1, "paint2") for x in (-4.1, 4.1)] + [box(-3.8, 3.8, y, y + .4, -2.6, -2.1, "brass") for y in (7.9, 15.5)]
    # mouthpiece on its arm
    e += round_z(1.2, -2.5, -1.9, "brass", 0, 12) + round_z(.55, -2, .4, "iron", 0, 12) + round_z(.9, .2, .8, "brass2", 0, 12) + round_z(1.3, .7, 1.5, "black", 0, 12) + round_z(1.75, 1.4, 2.3, "black", 0, 12) + round_z(1.15, 2.2, 2.4, "dark", 0, 12)
    # signal lamps and a number plate
    e += [q for x, m in ((-2.6, "ledr" if not used else "red2"), (2.6, "led" if used else "green")) for q in (*round_z(.75, -2.4, -1.9, "brass", x, 14.1), *round_z(.5, -2, -1.5, m, x, 14.1))]
    e += [box(-2.7, 2.7, 8.6, 10, -2.4, -2, "brass")] + art(["n.n.nnn..n", "n.n...n.nn", "nnn.nnn..n", "..n.n....n", "..n.nnn..n"], 0, 9.3, -1.95, .22, .12)
    # crank on the right
    e += round_x(1.1, 4.3, 5.1, "brass", y=11, z=-4.7) + round_x(.4, 5, 6.3, "steel2", y=11, z=-4.7) + [box(5.8, 6.4, 8, 11.5, -5.1, -4.3, "steel2")] + round_x(.6, 6.3, 8, "walnut2", y=8.5, z=-4.7) + round_x(.35, 7.9, 8.2, "brass", y=8.5, z=-4.7)
    # desk with the order book
    r = ("x", 16, (0, 5, -6.8)); e += [box(-5.4, 5.4, 4.2, 5, -6.8, .4, "walnut", r), box(-5.4, 5.4, 4.8, 5.5, -.1, .5, "brass", r)] + [box(x - .4, x + .4, .9, 4.3, -6.9, -6.2, "iron") for x in (-4, 4)] + [box(x - .35, x + .35, 1, 1.6, -6.7, -3.6, "iron", ("x", -34, (0, 1.3, -6.6))) for x in (-4, 4)]
    e += [box(-4, 0, 4.95, 5.35, -5.6, -.8, "leather", r), box(-3.8, -.2, 5.3, 5.55, -5.4, -1, "paper", r)] + [box(-3.4, -.6, 5.5, 5.62, -4.9 + i, -4.65 + i, "blue", r) for i in range(4)]
    # the hook, down with the receiver on it or up without
    y = 14.6 if not used else 15.4
    e += [box(-5.6, -4.3, y, y + .5, -5, -4.4, "steel"), box(-6.2, -5.4, y, y + .5, -5.6, -5.2, "steel"), box(-6.2, -5.4, y, y + .5, -4.2, -3.8, "steel"), box(-5.8, -5.3, y, y + .5, -5.6, -3.8, "steel")] + round_x(.8, -4.7, -4.3, "brass", y=8.9, z=-4.7)
    if not used:
        # a bell-shaped receiver hanging by its ring
        x, z = -6.4, -4.7; e += round_y(.5, 14.9, 15.6, "brass", x, z) + round_y(.62, 11, 15, "black", x, z) + round_y(.95, 9.8, 11.4, "black", x, z) + round_y(1.35, 8.9, 10, "black", x, z) + round_y(1.45, 8.5, 9, "brass2", x, z)
        return e + cord([(-4.8, 8.9, -4.7), (-5, 8.9, -3.4), (-5, 7, -3.4), (-6.8, 7, -3.4), (-6.8, 7, -2.6), (-6.8, 16, -2.6), (-6.8, 16, -4.7), (-6.4, 15.6, -4.7)][:3], "wool", .4) + cord([(-5, 7, -3.4), (-6.4, 7, -3.4), (-6.4, 7, -4.7), (-6.4, 8.6, -4.7)], "wool", .4)
    # lying on the desk beside the book
    def z(q, a, b, m):
        k = q * .4142; return [box(2.6 - w, 2.6 + w, 5.05 + q - h, 5.05 + q + h, a, b, m, r) for w, h in ((q, k), (k, q), (q * .78, q * .78))]
    e += z(.5, -6.3, -5.5, "brass") + z(.65, -5.6, -2.6, "black") + z(.95, -2.8, -1.7, "black") + z(1.25, -1.8, -.9, "black") + z(1.35, -1, -.6, "brass2")
    return e + cord([(-4.8, 8.9, -4.7), (-5.1, 8.9, -4.7), (-5.1, 5.9, -4.7), (-5.1, 5.9, -6.3), (2.6, 5.9, -6.3)], "wool", .4)


def crate(open_, full=True):
    """A shipping crate of thick boards with steel straps, rope handles and a tag. Open, its lid stands up behind and the order lies in straw."""
    e = [c(x, 0, 0, 2, 1, 11, "walnut2") for x in (-5.4, 0, 5.4)] + [c(0, .9, 0, 14, .8, 10.6, "walnut")]
    for i in range(3):  # three boards high on every side
        y, m = 1.6 + i * 2.7, ("plank", "plank", "bark")[i]
        e += [box(-7, 7, y, y + 2.55, s * 5 - .4, s * 5 + .4, m) for s in (-1, 1)] + [box(s * 6.7 - .4, s * 6.7 + .4, y, y + 2.55, -4.8, 4.8, m) for s in (-1, 1)]
    e += [box(-6.4, 6.4, 1.7, 9.4, s * 4.75 - .1, s * 4.75 + .1, "bark2") for s in (-1, 1)] + [box(s * 6.4 - .1, s * 6.4 + .1, 1.7, 9.4, -4.7, 4.7, "bark2") for s in (-1, 1)]
    e += [c(x, 1, z, 1.7, 8.8, 1.7, "walnut") for x in (-6.7, 6.7) for z in (-4.9, 4.9)] + [q for x in (-6.7, 6.7) for z in (-4.9, 4.9) for y in (1.3, 8) for q in (c(x, y, z, 2, 1.4, 2, "iron"), c(x, y + .5, z, .5, .5, 2.4, "steel2"))]
    for x in (-3.9, 3.9):  # straps
        e += [box(x - .55, x + .55, 1.3, 9.6, *sorted((s * 5.3, s * 5.65)), "iron") for s in (-1, 1)] + [box(x - .2, x + .2, y, y + .4, 5.6, 5.8, "steel") for y in (2.4, 5.2)]
    e += art(["...r...", "..rrr..", ".rrrrr.", "rrrrrrr", "..rrr..", "..rrr..", ".......", "rrrrrrr"], 0, 5.5, 5.45, .72, .12)
    for s in (-1, 1):  # rope handles
        e += [box(*sorted((s * 7, s * 7.7)), 6.2, 7, z - .4, z + .4, "iron") for z in (-2.4, 2.4)] + [box(*sorted((s * 7.3, s * 7.9)), 4.4, 6.6, z - .3, z + .3, "straw") for z in (-2.2, 2.2)] + [box(*sorted((s * 7.25, s * 7.95)), 4, 4.7, -2.5, 2.5, "straw")]

    def lid(f):
        """f turns a closed lid's box into where it is."""
        q = [f(-7.6, 7.6, 9.7, 10.7, -5.9 + i * 2.97, -5.9 + i * 2.97 + 2.86, ("plank", "bark", "plank", "plank")[i]) for i in range(4)] + [f(*sorted((s * 5.6, s * 7.2)), 10.6, 11.3, -5.8, 5.8, "walnut") for s in (-1, 1)]
        q += [f(x - .55, x + .55, 10.6, 10.95, -6, 6, "iron") for x in (-3.9, 3.9)] + [f(x - .2, x + .2, 10.9, 11.1, z - .2, z + .2, "steel") for x in (-3.9, 3.9) for z in (-4, 0, 4)]
        return q + [f(x - .75, x + .75, 8.9, 10.7, 5.85, 6.25, "brass") for x in (-3.9, 3.9)]
    e += [box(x - .7, x + .7, 9, 10.2, -6.3, -5.5, "iron") for x in (-3.9, 3.9)] + [box(x - .5, x + .5, 7.6, 9, 5.6, 6, "brass2") for x in (-3.9, 3.9)]
    if not open_:
        e += lid(box)
        # an address tag tied to the lid
        return e + [box(-2, 2.6, 10.6, 10.85, .8, 3.8, "paper"), box(-1.8, 2.4, 10.8, 10.95, 1.1, 1.6, "red2"), box(-1.4, 1.8, 10.8, 10.95, 2.1, 2.35, "walnut2"), box(-1.4, .8, 10.8, 10.95, 2.9, 3.15, "walnut2"), box(-3.6, -1.7, 10.6, 10.78, 2.1, 2.4, "straw")]
    turn = ("x", -2, (0, 9.9, -5.9)); e += lid(lambda x0, x1, y0, y1, z0, z1, m: box(x0, x1, 9.9 + z0 + 5.9, 9.9 + z1 + 5.9, -5.9 - (y1 - 9.7), -5.9 - (y0 - 9.7), m, turn))
    if not full:
        return e + [box(-6.3, 6.3, 1.6, 2.6, -4.6, 4.6, "straw")] + [box(x, x + 3, 2.5, 2.9, z, z + .5, "straw", ("y", a, (x, 0, z))) for x, z, a in ((-5, 2, 20), (-1, -2, -30), (2, 2.6, 12), (3, -3, 40), (-4.6, -3, -12))]
    # straw with a wrapped parcel, a tin, a roll and a box of rounds
    e += [box(-6.3, 6.3, 1.6, 6.6, -4.6, 4.6, "straw")] + [box(x, x + w, 6.5, 7 + h, z, z + d, "straw", ("y", a, (x, 0, z))) for x, z, w, d, h, a in ((-5.6, 2.6, 4, .5, .2, 14), (-1.4, 3.5, 3.6, .4, .3, -8), (3, -3.6, 2.8, .5, .3, 20), (-6, -1, 2.4, .5, .4, -24), (.2, -.4, 3, .5, .3, 38), (4.2, 3, 1.8, .4, .5, -30))]
    e += [box(-5.4, -.6, 5.6, 8.8, -4, -.2, "tan2", ("y", 6, (-3, 0, -2))), box(-3.3, -2.7, 5.5, 8.95, -4.15, -.05, "red2", ("y", 6, (-3, 0, -2))), box(-5.55, -.45, 5.5, 8.95, -2.4, -1.8, "red2", ("y", 6, (-3, 0, -2)))]
    e += round_y(1.5, 6, 9.2, "steel2", 1.6, -2.4) + round_y(1.6, 9, 9.5, "steel", 1.6, -2.4) + round_y(1.55, 6.9, 8.4, "red", 1.6, -2.4)
    e += [box(1, 5.4, 6, 8.2, .6, 3.6, "olive2", ("y", -9, (3.2, 0, 2))), box(.9, 5.5, 7.5, 8.3, .5, 3.7, "paint2", ("y", -9, (3.2, 0, 2))), box(1.6, 4.8, 6.6, 7.3, 3.5, 3.72, "yellow", ("y", -9, (3.2, 0, 2)))]
    return e + round_x(1, -5, -.4, "white", y=7.5, z=1.9) + round_x(1.08, -3.2, -2.2, "blue", y=7.5, z=1.9) + round_y(.8, 5.8, 8.6, "amber", 5, -3) + round_y(.5, 8.5, 9.2, "black", 5, -3)


ROWS = ((3.4, 11.6, 3), (12.4, 20.4, 2), (21.2, 28.8, 3))  # bottom, top, places
PIECES = (("tin_robot", "brass_globe", "chess_king"), ("ship_in_bottle", "toy_locomotive"), ("golden_duck", "crystal_skull", "star_stone"))


def shelf(lit):
    """A glassless walnut cabinet, two blocks wide and high, with eight velvet-backed places."""
    e = [box(-15.4, 15.4, 0, 2, -7.6, 1.2, "walnut2"), box(-16, 16, 1.8, 2.6, -8, 2, "walnut"), box(-15.6, 15.6, 0, .6, -7.8, 1.6, "brass2"), box(-15, 15, 2.5, 29.5, -8, -7.2, "walnut2")]
    e += [box(*sorted((s * 14.6, s * 15.8)), 2.5, 29.6, -7.9, 1.7, "walnut") for s in (-1, 1)] + [box(*sorted((s * 14.4, s * 16)), 2.6, 29.6, 1.2, 2, "walnut2") for s in (-1, 1)] + [box(*sorted((s * 14.9, s * 15.5)), 4, 28, 1.9, 2.2, "brass") for s in (-1, 1)]
    e += [box(-15.8, 15.8, 29.4, 30.4, -8, 2, "walnut"), box(-16, 16, 30.3, 31.1, -8, 2.5, "walnut2"), box(-15.4, 15.4, 31, 31.6, -8, 2, "walnut"), box(-15.9, 15.9, 30, 30.35, 1.9, 2.3, "brass")]
    e += [box(-4, 4, 29.2, 31.4, 1.9, 2.7, "walnut"), box(-3.4, 3.4, 29.6, 31, 2.6, 2.9, "brass")] + art(["....n....", "n..nnn..n", "nn.nnn.nn", ".nnnnnnn.", ".nnnnnnn."], 0, 30.3, 2.95, .22, .12)
    for i, (y0, y1, n) in enumerate(ROWS):
        w = 29.2 / n
        e += [box(-14.7, 14.7, y0 - .9, y0, -7.3, 1.5, "walnut"), box(-14.6, 14.6, y0 - .8, y0 - .15, 1.4, 1.8, "brass2")] + [box(-14.6 + k * w - .35, -14.6 + k * w + .35, y0 - .1, y1 + .1, -7.3, 1.3, "walnut2") for k in range(1, n)]
        for k in range(n):
            x = -14.6 + (k + .5) * w; half = w / 2 - .7
            e += [box(x - half, x + half, y0 + .3, y1 - .5, -7.3, -6.9, "wool"), box(x - half + .5, x + half - .5, y0 - .05, y0 + .3, -6.4, .6, "wool"), box(x - 1.7, x + 1.7, y0 - .75, y0 - .2, 1.7, 2, "brass"), box(x - 1.2, x + 1.2, y0 - .55, y0 - .4, 1.95, 2.08, "walnut2")]
            e += [box(x - half + .4, x + half - .4, y1 - .45, y1 + .1, -1.2, .2, "brass2"), box(x - half + .8, x + half - .8, y1 - .65, y1 - .3, -1, 0, "glow" if lit else "iron")]
    return e


def spots():
    """Where each piece stands: the middle of its foot in units, and its size beside its own model."""
    out = {}
    for (y0, y1, n), names in zip(ROWS, PIECES):
        w = 29.2 / n
        for k, i in enumerate(names):
            p = corners(ITEMS[i]); s = p.max(0) - p.min(0); out[i] = (np.array([-14.6 + (k + .5) * w, y0 + .3, -2.9]), round(float(min((y1 - y0 - 1.5) / s[1], (w - 2.2) / s[0], 6.4 / s[2])), 3))
    return out


def standing(i):
    foot, k = spots()[i]; p = corners(ITEMS[i]); a, b = p.min(0), p.max(0); low = np.array([(a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2])
    return [dict(x, at=(np.eye(3) * k, foot - low * k)) for x in ITEMS[i]]


def moved(boxes, d):
    return [dict(x, a=(x["a"][0] + d, *x["a"][1:]), b=(x["b"][0] + d, *x["b"][1:]), rot=x["rot"] and (*x["rot"][:2], (x["rot"][2][0] + d, *x["rot"][2][1:]))) for x in boxes]


aged = lambda boxes, t: [dict(x, m=f"{x['m']}@{t}") for x in boxes]
MODELS = {"radio": aged(moved(radio(True), -1.2), 2), "radio_off": aged(moved(radio(False), -1.2), 2), "telephone": aged(telephone(False), 2), "telephone_in_use": aged(telephone(True), 2), "shelf": aged(shelf(False), 3), "shelf_lit": aged(shelf(True), 3), "crate": aged(crate(False), 2), "crate_open": aged(crate(True), 2), "crate_empty": aged(crate(True, False), 2)}
TITLES = {"radio": "Trader Radio", "telephone": "Railway Telephone", "shelf": "Collector's Shelf", "crate": "Delivery Crate"}
if __name__ == "__main__":
    import sys

    from sheet import sheet
    full = MODELS["shelf_lit"] + [q for i in spots() for q in standing(i)]
    views = {"all": [(MODELS["radio"], STAND), (MODELS["radio_off"], STAND), (MODELS["telephone"], STAND), (MODELS["telephone_in_use"], STAND), (MODELS["shelf"], STAND), (full, STAND), (MODELS["crate"], STAND), (MODELS["crate_open"], STAND), (MODELS["crate_empty"], STAND)],
             "crate": [(MODELS["crate_open"], (45, -25, 0)), (MODELS["crate_open"], (24, -32, 0)), (MODELS["crate"], (24, -32, 0)), (MODELS["crate_open"], (0, 0, 0)), (MODELS["crate_open"], (20, 150, 0)), (MODELS["crate"], (20, 60, 0))],
             "phone": [(MODELS["telephone_in_use"], v) for v in ((45, -20, 0), (24, -32, 0), (20, 50, 0))],
             "turned": [(MODELS["radio"], (0, 0, 0)), (MODELS["radio"], (20, 150, 0)), (MODELS["telephone"], (0, 0, 0)), (MODELS["telephone_in_use"], (20, 40, 0)), (full, (0, 0, 0)), (MODELS["shelf"], (20, 40, 0))]}
    sheet(views[sys.argv[2] if len(sys.argv) > 2 else "all"], 620, 3, sys.argv[1], back=(74, 76, 84, 255))
