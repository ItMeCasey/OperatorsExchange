"""What loot lies in during a raid: kind -> its boxes shut and open. They face +z, stand on y = 0 and stay inside one block; the jacket hangs on a wall at z = -8.
Aged like the other blocks. What the open ones show is only a hint of a filling, not what is in them."""
from art import box, c, round_x, round_y, round_z
from items import art


def lifted(y, z, lean=-4):
    """Turns a box of a shut lid into where it is when the lid stands up on its hinge at y, z."""
    turn = ("x", lean, (0, y, z)); return lambda x0, x1, y0, y1, z0, z1, m: box(x0, x1, y + z0 - z, y + z1 - z, z - (y1 - y), z - (y0 - y), m, turn)


def same(*a):
    return box(*a)


def pair(make):
    return make(False), make(True)


def feet(w, d, m="black", h=.6, r=1.2):
    return [c(x, 0, z, r, h, r, m) for x in (-w, w) for z in (-d, d)]


def latch(x, y, z, open_, m="steel"):
    """A clasp on the front: the plate, and its tongue up or hanging down."""
    return [c(x, y - 1.1, z + .1, 1.4, 1.2, .4, m)] + ([box(x - .45, x + .45, y - 2, y - .7, z + .2, z + .55, "brass")] if open_ else [box(x - .5, x + .5, y - .8, y + .9, z + .2, z + .6, "brass")])


def toolbox(o):
    """A red steel toolbox with a tray of tools."""
    lid = lifted(6.6, -3.6) if o else same
    e = feet(5.6, 2.7) + [c(0, .5, 0, 13, .6, 7.4, "iron")]
    e += [box(-6.4, 6.4, 1, 6.4, s * 3.5 - .25, s * 3.5 + .25, "red") for s in (-1, 1)] + [box(s * 6.3 - .25, s * 6.3 + .25, 1, 6.4, -3.6, 3.6, "red") for s in (-1, 1)] + [box(-6.2, 6.2, .9, 1.3, -3.4, 3.4, "iron2")]
    e += [box(-6.6, 6.6, 5.9, 6.6, s * 3.6 - .25, s * 3.6 + .25, "iron") for s in (-1, 1)] + [box(s * 6.45 - .25, s * 6.45 + .25, 5.9, 6.6, -3.8, 3.8, "iron") for s in (-1, 1)]
    e += [box(x - .4, x + .4, 1, 6.2, 3.6, 3.95, "red2") for x in (-6.1, 6.1)] + [box(-2.2, 2.2, 2.6, 4.2, 3.6, 3.9, "steel"), box(-1.8, 1.8, 2.9, 3.2, 3.8, 4, "black"), box(-1.8, 1, 3.5, 3.8, 3.8, 4, "black")]
    e += [q for s in (-1, 1) for y in (2, 5) for q in (c(s * 6.75, y, -2.4, .4, .7, .7, "steel2"), c(s * 6.75, y, 2.4, .4, .7, .7, "steel2"))]
    e += [lid(-6.5, 6.5, 6.6, 7.5, -3.8, 3.8, "red"), lid(-5.9, 5.9, 7.5, 8.4, -2.8, 2.8, "red"), lid(-5.3, 5.3, 8.4, 8.8, -1.8, 1.8, "red2")] + [lid(*sorted((s * 6.2, s * 6.75)), 6.6, 7.7, -3.9, 3.9, "iron") for s in (-1, 1)]
    e += [lid(x - .5, x + .5, 8.5, 10, -.5, .5, "steel2") for x in (-3.2, 3.2)] + [lid(-3.8, 3.8, 9.7, 10.8, -.65, .65, "black")] + [lid(x - .2, x + .2, 9.6, 10.9, -.75, .75, "iron") for x in (-2, -.7, .7, 2)]
    e += [q for x in (-4.4, 4.4) for q in latch(x, 6.4, 3.7, o)]
    if o:
        e += [box(-6, 6, 4.4, 4.8, -3.2, 3.2, "iron2"), box(-.2, .2, 4.7, 6, -3.2, 3.2, "iron")] + [c(-3, 4.8, 1.7, 5, .8, .9, "steel"), c(-5.2, 4.8, 1.7, 1.2, 1, 1.8, "steel2"), c(-3, 4.8, -.4, 4.6, .8, .5, "steel"), c(-1.4, 4.7, -.4, 1.8, 1.1, 1.1, "orange")]
        e += round_x(.55, -5.5, -3, "yellow", y=5.4, z=-2.2) + round_x(.22, -3.1, -.6, "steel", y=5.4, z=-2.2) + [c(3, 4.8, -1.8, 4.6, .9, 1.8, "steel2", ("y", 12, (3, 0, -1.8)))] + round_y(1, 4.8, 6, "blue", 1.9, 1.4) + round_y(.8, 4.8, 5.8, "copper", 4.4, 1.5)
    return e


def supply_crate(o):
    """A gray-green polymer transport case with ribs and corner guards."""
    lid = lifted(9, -5) if o else same
    e = [c(x, 0, 0, 2.2, 1, 9.4, "black") for x in (-5, 5)]
    e += [box(-7, 7, .9, 1.7, -5, 5, "olive2")] + [box(-7, 7, 1.2, 8.9, s * 4.8 - .3, s * 4.8 + .3, "olive2") for s in (-1, 1)] + [box(s * 6.8 - .3, s * 6.8 + .3, 1.2, 8.9, -5, 5, "olive2") for s in (-1, 1)]
    e += [box(x - .5, x + .5, 1.4, 8.4, *sorted((s * 4.9, s * 5.5)), "paint2") for x in (-4.6, -1.6, 1.6, 4.6) for s in (-1, 1)] + [box(*sorted((s * 6.9, s * 7.35)), 1.4, 8.4, z - .5, z + .5, "paint2") for z in (-3, 3) for s in (-1, 1)]
    e += [c(x, 1, z, 1.7, 1.8, 1.7, "iron") for x in (-6.6, 6.6) for z in (-4.7, 4.7)] + [box(-7.3, 7.3, 8.2, 9, s * 5 - .35, s * 5 + .35, "iron") for s in (-1, 1)] + [box(s * 7.1 - .35, s * 7.1 + .35, 8.2, 9, -5.3, 5.3, "iron") for s in (-1, 1)]
    e += [box(-3.6, -.5, 3.4, 5.8, 5.4, 5.7, "paper"), box(-3.2, -1, 4.9, 5.3, 5.6, 5.8, "red2"), box(-3.2, -1.6, 4.2, 4.45, 5.6, 5.8, "black"), box(.8, 3.7, 3.6, 5.6, 5.4, 5.62, "hazard")]
    for s in (-1, 1):
        e += [box(*sorted((s * 7.1, s * 7.7)), 5.8, 6.6, z - .4, z + .4, "iron") for z in (-1.8, 1.8)] + [box(*sorted((s * 7.4, s * 7.95)), 4.6, 5.4, -2, 2, "black")] + [box(*sorted((s * 7.4, s * 7.95)), 5, 6.4, z - .3, z + .3, "black") for z in (-1.8, 1.8)]
    e += [lid(-7.5, 7.5, 9, 10.3, -5.45, 5.45, "olive2"), lid(-6.4, 6.4, 10.3, 11, -4.4, 4.4, "olive2")] + [lid(x - .6, x + .6, 9.4, 11.4, -5.2, 5.2, "paint2") for x in (-4.6, 0, 4.6)] + [lid(x - .9, x + .9, 8.9, 10.6, z - .9, z + .9, "iron") for x in (-6.7, 6.7) for z in (-4.7, 4.7)]
    e += [lid(-3.6, -1, 10.95, 11.15, -1.8, 1.8, "white")] + [q for x in (-3.1, 3.1) for q in latch(x, 8.8, 5.3, o)]
    if o:
        e += [box(-6.4, 6.4, 1.6, 5.6, -4.4, 4.4, "pad")] + [c(-3.4, 5.5, -.6, 4.6, 2, 6.2, "tan"), c(-3.4, 6.9, -.6, 4.8, .3, 1.2, "tan2"), c(-3.4, 5.4, 1.6, 4.8, 2.2, .5, "black"), c(2.6, 5.5, -2, 5.6, 1.6, 3, "olive"), c(2.6, 6, -2, 5.8, .6, 3.2, "olive2")] + round_y(1.4, 5.5, 8, "steel2", 1.4, 2) + round_y(1.45, 6, 7.3, "red2", 1.4, 2) + [c(4.6, 5.5, 2, 2, 2.4, 2.6, "paper")]
    return e


def weapon_crate(o):
    """A long low wooden case with rope handles; open, a rifle lies in its rack."""
    lid = lifted(6.6, -3.9) if o else same
    e = [c(x, 0, 0, 1.6, .9, 8, "walnut2") for x in (-5.6, 5.6)] + [box(-7.6, 7.6, .8, 1.4, -4, 4, "walnut")]
    e += [box(-7.7, 7.7, y, y + 2.5, s * 3.9 - .3, s * 3.9 + .3, m) for s in (-1, 1) for y, m in ((1.3, "paint"), (3.95, "paint"))] + [box(s * 7.5 - .3, s * 7.5 + .3, 1.3, 6.5, -4, 4, "paint") for s in (-1, 1)]
    e += [c(x, .9, z, 1.4, 5.7, .8, "paint2") for x in (-5.6, 5.6) for z in (-4.2, 4.2)] + [q for s in (-1, 1) for z in (-3.7, 3.7) for q in (box(s * 7.5 - .5, s * 7.5 + .5, 1, 2.4, z - .7, z + .7, "iron"), box(s * 7.5 - .5, s * 7.5 + .5, 5.2, 6.6, z - .7, z + .7, "iron"))]
    e += art(["yyy.yyy.yyy", "..y.y.....y", "..y.yyy.yyy", "..y.y.y.y..", "..y.yyy.yyy"], 0, 3.6, 4.18, .36, .12)
    for s in (-1, 1):
        e += [box(*sorted((s * 7.6, s * 7.98)), 4.2, 4.9, z - .3, z + .3, "straw") for z in (-1.6, 1.6)] + [box(*sorted((s * 7.6, s * 7.98)), 3.2, 3.8, -1.8, 1.8, "straw")] + [box(*sorted((s * 7.6, s * 7.98)), 3.4, 4.6, z - .25, z + .25, "straw") for z in (-1.6, 1.6)]
    e += [lid(-7.8, 7.8, 6.6, 7.5, -4.2 + i * 2.8, -4.2 + i * 2.8 + 2.7, "paint") for i in range(3)] + [lid(x - .7, x + .7, 7.4, 8.1, -4.2, 4.2, "paint2") for x in (-5.6, 5.6)] + [lid(x - .2, x + .2, 8, 8.25, z - .2, z + .2, "steel") for x in (-5.6, 5.6) for z in (-3, 0, 3)]
    e += [lid(-2.4, 2.4, 7.4, 7.6, -1.5, 1.5, "paper"), lid(-1.8, 1.8, 7.5, 7.7, -.7, -.3, "red2"), lid(-1.8, .8, 7.5, 7.7, .3, .6, "black")] + [q for x in (-3, 3) for q in latch(x, 6.4, 4.1, o)]
    if o:
        e += [box(-7.1, 7.1, 1.3, 4, -3.5, 3.5, "straw"), c(-4.6, 3.6, 0, 1, 1.6, 6.6, "walnut"), c(3.8, 3.6, 0, 1, 1.6, 6.6, "walnut")]
        # a rifle on its side, and two magazines
        e += [c(.2, 4.6, -1.6, 5, .9, 1.9, "iron"), c(4.7, 4.75, -1.8, 4.6, .55, .55, "steel2"), c(3.6, 4.65, -1.8, 3, .8, 1.3, "black"), c(-4.2, 4.65, -1.4, 4, .8, 1.7, "black"), c(-6.3, 4.65, -1.1, .6, .85, 2.4, "black"), c(-.4, 4.65, .3, 1.5, .8, 2.4, "steel2"), c(-2, 4.65, -.1, 1.1, .8, 1.5, "black"), c(.2, 5.4, -1.9, 3.6, .3, .7, "steel2")]
        e += [c(1.6 + i * 2.1, 3.9, 2, 1.5, .9, 2.6, "steel2", ("y", 8 - 12 * i, (1.6 + i * 2.1, 0, 2))) for i in (0, 1)] + [c(-5.8, 3.9, 2.1, 1.6, 1, 1.6, "olive2")]
    return e


def ammo_box(o):
    """A steel ammunition can."""
    lid = (lambda *a: box(*a[:6], a[6], ("z", -98, (4.9, 8, 0)))) if o else same
    e = [c(0, 0, 0, 9.6, .6, 5.2, "iron2"), box(-4.6, 4.6, .5, 1, -2.4, 2.4, "olive2")]
    e += [box(-4.7, 4.7, .5, 7.8, s * 2.45 - .25, s * 2.45 + .25, "olive2") for s in (-1, 1)] + [box(s * 4.6 - .25, s * 4.6 + .25, .5, 7.8, -2.6, 2.6, "olive2") for s in (-1, 1)]
    e += [box(-3.9, 3.9, 1.4, 6.6, *sorted((s * 2.6, s * 2.85)), "paint2") for s in (-1, 1)] + [box(-4.9, 4.9, 7.1, 7.9, s * 2.6 - .25, s * 2.6 + .25, "iron") for s in (-1, 1)] + [box(s * 4.8 - .25, s * 4.8 + .25, 7.1, 7.9, -2.8, 2.8, "iron") for s in (-1, 1)]
    e += art(["yyy.yyy.yyy", "y...y...y..", "yyy.yyy.yyy", "..y...y.y.y", "yyy.yyy.yyy"], 0, 4.8, 2.84, .5, .1) + [box(-2.9, 1.8, 2.3, 2.7, 2.8, 2.95, "yellow"), box(2.4, 2.9, 2.2, 2.8, 2.8, 2.95, "red")]
    e += [box(-5.4, -4.7, 4.6, 8, -.9, .9, "steel2"), box(-5.6, -5.2, 5.2, 7.2, -.6, .6, "steel")] + round_z(.35, -1.3, 1.3, "steel", -5.3, 5)
    e += [lid(-4.9, 4.9, 7.9, 8.8, -2.8, 2.8, "olive2"), lid(-4.2, 4.2, 8.8, 9.2, -2.2, 2.2, "olive2")] + [lid(x - .3, x + .3, 9.1, 10.2, -.4, .4, "steel2") for x in (-2.2, 2.2)] + [lid(-2.5, 2.5, 9.9, 10.5, -.4, .4, "steel2")]
    if o:
        e += [box(-4.3, 4.3, .9, 5.6, -2.2, 2.2, "iron2")] + [q for i in range(7) for k in (-1.1, 1.1) for q in (*round_y(.5, 5.2, 7, "brass", -3.6 + i * 1.2, k), c(-3.6 + i * 1.2, 7, k, .5, .7, .5, "copper"))]
    return e


def medical_case(o):
    """A white hard case with a green cross. Open, dressings and bottles are strapped in."""
    lid = lifted(5.6, -4) if o else same
    e = feet(5.4, 3, h=.5) + [box(-6.6, 6.6, .4, 1, -4, 4, "white")] + [box(-6.7, 6.7, .4, 5.4, s * 3.9 - .3, s * 3.9 + .3, "white") for s in (-1, 1)] + [box(s * 6.5 - .3, s * 6.5 + .3, .4, 5.4, -4, 4, "white") for s in (-1, 1)]
    e += [box(-6.95, 6.95, 4.9, 5.6, s * 4 - .3, s * 4 + .3, "steel2") for s in (-1, 1)] + [box(s * 6.7 - .3, s * 6.7 + .3, 4.9, 5.6, -4.3, 4.3, "steel2") for s in (-1, 1)] + [c(x, .3, z, 1.2, 5, 1.2, "steel2") for x in (-6.4, 6.4) for z in (-3.8, 3.8)]
    e += [box(-5.6, 5.6, 1.4, 2, 4.1, 4.35, "green")] + [box(x - .3, x + .3, 3.2, 4.4, 4.2, 4.9, "black") for x in (-1.9, 1.9)] + [box(-2.2, 2.2, 3, 3.7, 4.6, 5.2, "black")]
    e += [lid(-6.9, 6.9, 5.6, 7, -4.3, 4.3, "white"), lid(-6.1, 6.1, 7, 7.5, -3.5, 3.5, "white"), lid(-7, 7, 5.7, 6.1, -4.4, 4.4, "steel2"), lid(-.9, .9, 7.45, 7.7, -2.7, 2.7, "green"), lid(-2.7, 2.7, 7.45, 7.7, -.9, .9, "green")] + [lid(x - .7, x + .7, 5.6, 7.2, z - .7, z + .7, "steel2") for x in (-6.4, 6.4) for z in (-3.8, 3.8)]
    e += [q for x in (-4.2, 4.2) for q in latch(x, 5.5, 4.2, o)]
    if o:
        e += [box(-6.1, 6.1, .9, 3.4, -3.5, 3.5, "green2"), box(-6, 6, 3.9, 4.3, -.3, .3, "black")]
        e += round_z(1.1, -3, -.5, "gauze", -4.6, 4.4) + round_z(1.1, -3, -.5, "gauze", -2.1, 4.4) + [c(2.6, 3.4, -1.9, 5.4, 1.4, 2.4, "gauze2"), c(2.6, 4.75, -1.9, 1.6, .1, .5, "green")] + round_y(.9, 3.4, 5.6, "amber", -4.7, 1.9) + round_y(.6, 5.5, 6.2, "white", -4.7, 1.9) + round_y(.9, 3.4, 5.2, "water", -2.5, 1.9) + round_y(.65, 5.1, 5.8, "blue", -2.5, 1.9)
        e += round_x(.42, -.6, 3, "crystal", y=4, z=1.2) + round_x(.55, 2.9, 3.4, "orange", y=4, z=1.2) + [c(3.4, 3.4, 2.4, 4, 1, 1.4, "red2")]
    return e


def safe(o):
    """A small steel safe with a dial and a wheel; its door swings out to the right."""
    e = feet(5.4, 4.6, "iron2", .9, 2) + [box(-7, 7, .8, 2, -7, 5.4, "iron"), box(-7, 7, 12.9, 14, -7, 5.4, "iron"), box(-7, 7, .9, 13.9, -7, -6, "iron")] + [box(s * 6.4 - .6, s * 6.4 + .6, 1, 13.9, -7, 5.4, "iron") for s in (-1, 1)]
    e += [box(-7.2, 7.2, y, y + .6, -7.1, 5.6, "iron2") for y in (.8, 13.6)] + [box(s * 7 - .25, s * 7 + .25, 2.4, 12.6, -5.6, 4, "iron2") for s in (-1, 1)] + [box(-6.9, 6.9, 13.95, 14.3, -6, 4.4, "paint2")]
    if o:
        # the door is drawn narrower than it is, or it would reach far into the next block
        door = lambda x0, x1, y0, y1, z0, z1, m: box(5.8 + (x0 - 5.8) * .62, 5.8 + (x1 - 5.8) * .62, y0, y1, z0, z1, m, ("y", 96, (5.8, 0, 5.2)))
        e += [box(-5.8, 5.8, 1.9, 13, -6.1, -5.8, "iron2"), box(-5.8, 5.8, 7, 7.5, -6, 4.2, "steel2")]
        e += [c(-3.6 + i * 2.6, 2, -2.6, 2.2, .9 + .5 * (i % 2), 4, "note", ("y", 6 - 7 * i, (-3.6 + i * 2.6, 0, -2.6))) for i in range(3)] + [c(-3.6 + i * 2.6, 2.3, -2.6, 2.35, .35, 1, "paper", ("y", 6 - 7 * i, (-3.6 + i * 2.6, 0, -2.6))) for i in range(3)]
        e += [c(3.9, 2, -1, 2.6, 1.6, 4.4, "gold"), c(3.9, 3.6, -1, 2.2, .3, 4, "gold2"), c(-2.6, 7.5, -2, 5, .6, 6, "leather", ("y", 9, (-2.6, 0, -2))), c(-2.6, 8.1, -2, 4.6, .4, 5.6, "paper", ("y", 9, (-2.6, 0, -2))), c(3, 7.5, -2, 3.6, 2.2, 3.4, "walnut"), c(3, 9.3, -2, 3.8, .6, 3.6, "walnut2"), c(3, 8.6, -.2, .8, .9, .3, "brass")]
    else:
        door = same
    e += [door(-5.7, 5.7, 2.1, 12.8, 4.2, 5.7, "steel2"), door(-5, 5, 2.8, 12.1, 5.7, 6, "iron")] + [door(a, b, y0, y1, 5.6, 6.2, "steel2") for a, b, y0, y1 in ((-5.4, 5.4, 11.9, 12.5), (-5.4, 5.4, 2.4, 3), (-5.4, -4.8, 2.4, 12.5), (4.8, 5.4, 2.4, 12.5))]
    if o:
        return e + [door(-4.6, 4.6, 4, 11, 3.9, 4.3, "iron2")] + [door(-6.6, -5.6, y, y + 1, 4.6, 5.3, "steel") for y in (3.6, 7, 10.4)]
    e += [q for y in (3.4, 10.4) for q in round_y(.6, y, y + 1.8, "steel", 6, 5.6)]
    e += round_z(1.7, 5.9, 6.5, "brass2", -2.2, 9.2) + round_z(1.3, 6.4, 7, "cream", -2.2, 9.2) + round_z(.7, 6.9, 7.6, "steel2", -2.2, 9.2) + [box(-2.3, -2.1, 9.8, 10.5, 6.9, 7.1, "red2")]
    e += round_z(.7, 5.9, 7.2, "steel2", 1.8, 6.6) + [box(1.8 - 2.3, 1.8 + 2.3, 6.35, 6.85, 6.9, 7.4, "steel", ("z", a, (1.8, 6.6, 0))) for a in (0, 60, 120)] + [c(-2.2, 4.4, 6.05, 3.4, 1.4, .3, "brass"), c(-2.2, 4.9, 6.15, 2.6, .3, .3, "brass2")]
    return e


def duffel_bag(o):
    """A canvas kit bag with straps; open, its zip gapes over folded clothes."""
    e = [box(-6.6, 6.6, 0, 1.2, -3, 3, "olive2"), box(-7, 7, .7, 4.9, -3.6, 3.6, "olive"), box(-6.7, 6.7, 1.4, 4.2, -4, 4, "olive")]
    if o:
        e += [box(-6.6, 6.6, 4.8, 5.8, s * 2.9 - .6, s * 2.9 + .6, "olive") for s in (-1, 1)] + [box(-6.3, 6.3, 5.6, 6, s * 2.45 - .2, s * 2.45 + .2, "brass2") for s in (-1, 1)] + [box(*sorted((s * 5.6, s * 6.8)), 4.8, 6, -2.8, 2.8, "olive") for s in (-1, 1)]
        e += [c(-3.6, 4.7, 0, 3.6, 1.1, 4, "sky"), c(-3.6, 5.6, 0, 3.4, .3, 1, "white"), c(.2, 4.7, -.4, 3.4, 1.4, 3.6, "tan"), c(.2, 4.6, 1.7, 3, .9, .9, "tan2"), c(3.9, 4.7, .3, 3, 1, 3.8, "navy")] + round_x(.7, 2.6, 5.4, "white", y=6, z=-1)
    else:
        e += [box(-6.7, 6.7, 4.7, 6.1, -3, 3, "olive"), box(-6.2, 6.2, 6, 6.8, -2, 2, "olive"), box(-6, 6, 6.7, 7.05, -.35, .35, "brass2"), c(5.2, 6.9, 0, 1.4, .35, .5, "brass")]
    e += [box(*sorted((s * 6.8, s * 7.5)), .9, 5, -2.9, 2.9, "olive2") for s in (-1, 1)] + [box(*sorted((s * 7.3, s * 7.9)), 2, 4, -1, 1, "black") for s in (-1, 1)]
    top = 5.9 if o else 6.2
    for x in (-3.4, 3.4):
        e += [box(x - .55, x + .55, .2, 4.9, *sorted((s * 3.9, s * 4.25)), "black") for s in (-1, 1)] + ([box(x - .55, x + .55, 4.7, top, *sorted((s * 3.3, s * 3.9)), "black") for s in (-1, 1)])
    if o:
        e += [box(-3.9, 3.9, 1.9, 2.5, 4.1, 4.7, "black")] + [box(x - .5, x + .5, 2, 4.6, 4.1, 4.6, "black") for x in (-3.4, 3.4)] + [box(-3.9, 3.9, 6.6, 7.2, -3.9, -3.4, "black")] + [box(x - .5, x + .5, 5.4, 7.1, -3.9, -3.4, "black") for x in (-3.4, 3.4)]
    else:
        e += [box(x - .55, x + .55, 6, 8.8, s * 1.1 - .25, s * 1.1 + .25, "black", ("x", s * -12, (0, 6, s * 1.1))) for x in (-3.4, 3.4) for s in (-1, 1)] + [box(-3.9, 3.9, 8.2, 8.9, -.8, .8, "black")] + [box(-1.4, 1.4, 8, 9.1, -1, 1, "leather")]
    return e + [box(-1.9, 1.9, 1.6, 3.9, 4, 4.4, "olive2"), box(-1.9, 1.9, 3.6, 4.2, 4.1, 4.55, "olive2"), c(0, 3.1, 4.5, .7, .7, .3, "brass"), box(-6, -4.4, 2.1, 3.7, 4, 4.2, "paper"), box(-5.8, -4.6, 2.9, 3.2, 4.15, 4.28, "black")]


def suitcase(o):
    """A leather travel case with belts and stickers, lying flat."""
    lid = lifted(4.4, -5) if o else same
    e = [box(-7, 7, 0, .7, -5, 5, "brown2")] + [box(-7.1, 7.1, .1, 4.3, s * 4.9 - .3, s * 4.9 + .3, "leather") for s in (-1, 1)] + [box(s * 6.9 - .3, s * 6.9 + .3, .1, 4.3, -5, 5, "leather") for s in (-1, 1)]
    e += [c(x, 0, z, 1.7, 2, 1.7, "brown2") for x in (-6.4, 6.4) for z in (-4.4, 4.4)] + [box(-7.2, 7.2, 3.9, 4.4, s * 5 - .3, s * 5 + .3, "brass2") for s in (-1, 1)] + [box(s * 7 - .3, s * 7 + .3, 3.9, 4.4, -5.2, 5.2, "brass2") for s in (-1, 1)]
    e += [box(x - .7, x + .7, .2, 4.2, 5.1, 5.45, "brown2") for x in (-3.9, 3.9)] + [c(x, 2.4, 5.5, 1.8, 1.4, .3, "brass") for x in (-3.9, 3.9)] + [box(x - .4, x + .4, 2, 3.4, 5.1, 6.1, "brass2") for x in (-1.9, 1.9)] + [box(-2.4, 2.4, 1.8, 2.7, 5.7, 6.5, "brown2")]
    e += [lid(-7.2, 7.2, 4.4, 6.6, -5.2, 5.2, "leather"), lid(-6.6, 6.6, 6.6, 7.1, -4.6, 4.6, "leather")] + [lid(x - .9, x + .9, 4.4, 6.9, z - .9, z + .9, "brown2") for x in (-6.4, 6.4) for z in (-4.4, 4.4)] + [lid(x - .7, x + .7, 7, 7.4, -4.9, 5.3, "brown2") for x in (-3.9, 3.9)]
    e += [lid(-2.2, 1, 7.05, 7.3, -3.2, -.8, "sky"), lid(-1.8, .6, 7.2, 7.4, -2.8, -2.2, "white"), lid(.4, 2.6, 7.05, 7.25, 1, 3.2, "red"), lid(.9, 2.1, 7.15, 7.35, 1.6, 2.6, "yellow")]
    if o:
        e += [box(-6.6, 6.6, .5, 2.9, -4.6, 4.6, "cloth"), c(-3.5, 2.8, -.5, 5.4, 1.2, 6.6, "white"), c(-3.5, 3.9, 1.6, 2.6, .3, 1.6, "sheet"), c(-3.5, 3.8, -.6, .6, .35, 4.6, "navy"), c(3, 2.8, -2, 5.8, 1.1, 4, "blue"), c(3, 3.8, -2, 5.6, .3, .8, "blue2"), c(2, 2.8, 2.3, 3.4, .9, 2.6, "brown"), c(5, 2.8, 2.4, 1.8, 1.2, 3, "red2")] + [lid(-6.4, 6.4, 4.2, 4.5, -4.4, 4.4, "cloth")] + [lid(x - .3, x + .3, 4.05, 4.3, -4.4, 4.4, "brown2") for x in (-3, 3)]
    return e


def briefcase(o):
    """A black attache case, lying flat, with combination locks."""
    lid = lifted(2.9, -4.3) if o else same
    e = [box(-6.4, 6.4, 0, .6, -4.3, 4.3, "black")] + [box(-6.5, 6.5, .1, 2.8, s * 4.2 - .25, s * 4.2 + .25, "pad") for s in (-1, 1)] + [box(s * 6.35 - .25, s * 6.35 + .25, .1, 2.8, -4.3, 4.3, "pad") for s in (-1, 1)]
    e += [box(-6.65, 6.65, 2.5, 2.9, s * 4.3 - .25, s * 4.3 + .25, "steel") for s in (-1, 1)] + [box(s * 6.45 - .25, s * 6.45 + .25, 2.5, 2.9, -4.5, 4.5, "steel") for s in (-1, 1)] + [c(x, 0, z, 1.2, 2.7, 1.2, "steel2") for x in (-6.1, 6.1) for z in (-4, 4)]
    e += [c(x, 1.2, 4.5, 2, 1.3, .4, "brass") for x in (-3.9, 3.9)] + [c(x + k * .5, 1.5, 4.65, .36, .5, .3, "black") for x in (-3.9, 3.9) for k in (-1, 0, 1)] + [box(x - .35, x + .35, 1, 2, 4.4, 5.6, "steel2") for x in (-1.8, 1.8)] + [box(-2.2, 2.2, .9, 1.8, 5.2, 6, "black")]
    e += [lid(-6.6, 6.6, 2.9, 4.7, -4.5, 4.5, "pad"), lid(-6, 6, 4.7, 5.1, -3.9, 3.9, "pad"), lid(-6.7, 6.7, 2.95, 3.3, -4.6, 4.6, "steel")] + [lid(x - .7, x + .7, 3, 4.9, z - .7, z + .7, "steel2") for x in (-6.1, 6.1) for z in (-4, 4)]
    if o:
        e += [box(-6, 6, .5, 1.6, -3.9, 3.9, "wool2"), c(-3, 1.6, -.2, 5, .5, 6.4, "paper", ("y", 5, (-3, 0, 0))), c(-3, 2, .3, 4.8, .3, 6, "white", ("y", -6, (-3, 0, 0)))] + [c(-3, 2.25, -1.8 + i * 1.1, 3.4, .12, .3, "black", ("y", -6, (-3, 0, 0))) for i in range(5)]
        e += [c(2.9, 1.6, -1.4, 4.4, 1.2, 3.6, "note"), c(2.9, 1.9, -1.4, 4.5, .7, .9, "paper"), c(2.9, 1.6, 2.2, 4, .7, 2, "leather"), *round_x(.28, 1.4, 4.4, "gold", y=2.7, z=3.3)] + [lid(-5.8, 5.8, 2.7, 3, -3.8, 3.8, "wool2"), lid(-4.6, 4.6, 2.5, 2.8, -.6, 3, "leather")]
    return e


def cash_register(o):
    """An old shop till with rows of keys and a price window; open, the drawer is out."""
    e = feet(5.4, 4.4, "black", .5) + [box(-6.6, 6.6, .4, 1, -6.4, 4.4, "walnut2"), box(-6.6, 6.6, 4, 4.8, -6.4, 4.4, "walnut"), box(-6.6, 6.6, .9, 4.1, -6.4, -5.8, "walnut")] + [box(s * 6.3 - .4, s * 6.3 + .4, .9, 4.1, -6.4, 4.4, "walnut") for s in (-1, 1)]
    z = 3 if o else 0
    e += [box(-5.9, 5.9, 1.1, 3.9, 4 + z, 4.8 + z, "walnut2"), box(-5.4, 5.4, 1.5, 3.5, 4.7 + z, 5 + z, "brass2"), c(0, 2, 5 + z, 1.6, 1.1, .3, "brass")] + round_z(.35, 4.9 + z, 5.4 + z, "black", 0, 2.5)
    if o:
        e += [box(-5.8, 5.8, 1.1, 1.5, -2, 7, "iron2")] + [box(s * 5.7 - .2, s * 5.7 + .2, 1.1, 3.3, -2, 7, "walnut2") for s in (-1, 1)] + [box(x - .15, x + .15, 1.4, 3, 1, 7, "walnut2") for x in (-2.9, 0, 2.9)] + [c(x, 1.5, 5.9, 2.2, .8, 1.8, m) for x, m in ((-4.3, "note"), (-1.45, "note2"), (1.45, "gold2"), (4.3, "copper2"))]
    # the body, the sloped keyboard and the window
    e += [box(-6, 6, 4.7, 9, -6, -.4, "iron"), box(-6.2, 6.2, 8.8, 9.5, -6.2, -.2, "brass2"), box(-6, 6, 4.7, 5.6, -.6, 4, "iron")]
    r = ("x", 34, (0, 5.5, 4)); e += [box(-5.8, 5.8, 5.1, 5.7, -1.4, 4, "iron2", r)] + [box(-4.7 + i * 1.55, -3.6 + i * 1.55, 5.6, 6.15, -.9 + k * 1.35, .15 + k * 1.35, ("cream", "cream", "cream", "cream", "cream", "red", "green")[i], r) for i in range(7) for k in range(3)] + [box(s * 5.8 - .25, s * 5.8 + .25, 5, 6.1, -1.5, 4.1, "brass2", r) for s in (-1, 1)]
    e += [box(-4.4, 4.4, 9.4, 12.6, -5, -2, "iron"), box(-4.8, 4.8, 12.4, 13.1, -5.3, -1.7, "brass2"), box(-3.8, 3.8, 9.9, 12.1, -2.1, -1.8, "black")] + art(["nnn...n..n", "n.n...n.nn", "n.n...n..n", "n.n...n..n", "nnn.n.n..n"], 0, 11, -1.76, .4, .1)
    e += round_x(.5, 6, 6.9, "steel2", y=7, z=-3) + [box(6.6, 7.1, 6.6, 9.8, -3.4, -2.6, "steel2", ("x", -20, (0, 7, -3)))] + round_x(.7, 6.4, 7.6, "red2", y=9.7, z=-2.1)
    e += [box(-4.9, -1.9, 9.4, 9.9, -1.8, -.8, "white"), box(-4.7, -2.1, 9.8, 11.2, -1.55, -1.35, "white", ("x", 14, (0, 9.8, -1.4)))] if o else [box(-4.9, -1.9, 9.4, 9.9, -1.8, -.8, "white")]
    return e


def jacket(o):
    """A work jacket on a hook board. Searched, it hangs open with its pockets turned out."""
    e = [box(-5, 5, 12.6, 14.4, -8, -7.3, "walnut"), box(-5.2, 5.2, 14.2, 14.7, -8, -7.1, "walnut2")] + [q for x in (-3.8, 0, 3.8) for q in (box(x - .3, x + .3, 12.4, 13.8, -7.4, -7, "brass2"), box(x - .3, x + .3, 12.2, 12.8, -7.1, -5.6, "brass2"), box(x - .3, x + .3, 12.6, 13.4, -5.9, -5.4, "brass2"))]
    e += [box(-.5, .5, 11.4, 12.9, -6.6, -6.1, "black"), box(-4, 4, 10.4, 11.5, -7, -4.6, "navy"), box(-1.9, 1.9, 10.9, 12, -7.1, -6.3, "navy"), box(-4.6, 4.6, 2.2, 10.7, -7.2, -5.7, "navy")]
    for s in (-1, 1):
        a = ("z", s * 7, (s * 4.4, 10.6, 0)); e += [box(*sorted((s * 4.1, s * 6.3)), 3.2, 10.9, -7.1, -4.7, "navy", a), box(*sorted((s * 4, s * 6.45)), 2.6, 3.7, -7.2, -4.6, "orange", a), box(*sorted((s * 4.05, s * 6.4)), 6.4, 7.2, -7.15, -4.65, "yellow", a)]
        k = 1.2 if o else 0; b = ("y", s * 16, (s * 4.5, 0, -5)) if o else None
        e += [box(*sorted((s * (.15 + k), s * 4.6)), 2, 10.5, -5.8, -4.6, "navy", b), box(*sorted((s * (.15 + k), s * 4.65)), 6, 6.9, -5.7, -4.45, "yellow", b), box(*sorted((s * (.3 + k), s * 2.1)), 9.6, 11.8, -5.4, -4.2, "blue2", ("z", s * 16, (s * 1.2, 10.5, 0)))]
        e += [box(*sorted((s * 1.9, s * 4.3)), 3, 5.2, -4.7, -4.2, "blue2", b), box(*sorted((s * 1.8, s * 4.4)), 4.8, 5.6, -4.75, -4, "blue2", b)] + ([box(*sorted((s * 2.2, s * 4)), 1.6, 4.9, -4.3, -3.5, "gauze2", ("x", -10, (0, 4.9, -4)))] if o else [])
        e += [box(*sorted((s * 2, s * 4)), 7.6, 9, -4.7, -4.3, "blue2", b)]
    if o:
        return e + [box(-2.6, 2.6, 2.4, 10.4, -5.9, -5.5, "tan2"), box(.6, 2.2, 6.6, 8.8, -5.55, -5.3, "tan")]
    return e + [box(-.3, .3, 2.1, 10.2, -4.7, -4.35, "steel2"), c(0, 9.4, -4.25, .8, .9, .3, "steel"), box(-3.7, -2.3, 9, 9.35, -4.4, -4.15, "white")]


def stash(o):
    """A barrel sunk into the ground under dirt and leaves, with a lid of planks."""
    leaf = lambda x, y, z, w, m, a: box(x - w, x + w, y, y + .35, z - w * .6, z + w * .6, m, ("y", a, (x, 0, z)))
    e = [box(-7.6, 7.6, 0, .7, -6.8, 6.8, "soil"), box(-6.8, 6.8, 0, .72, -7.6, 7.6, "soil"), box(-6.4, 6.4, .6, 1.4, -5.8, 5.8, "soil"), box(-5.6, 5.6, .6, 1.42, -6.5, 6.5, "soil")]
    rim = round_y(4.9, 1.2, 2.1, "rust")
    leaves = [leaf(x, y, z, w, m, a) for x, y, z, w, m, a in ((-6.2, 1.3, 3.6, 1.3, "leaf", 20), (-5.6, 1.35, -4.4, 1.2, "bark", -35), (5.9, 1.3, 4.2, 1.2, "straw", 50), (6.4, .7, -3, 1.1, "leaf", 10), (-.8, .75, 6.9, .9, "leaf", 75), (2.6, .8, -6.8, 1, "bark", 30), (-6.9, .7, -.6, .8, "straw", -15), (4, .7, 6.8, .9, "leaf", -40), (-4, .72, 6.4, .8, "bark", 15))]
    stones = [c(-6.4, .6, 1.2, 1.7, 1.1, 1.4, "stone2", ("y", 25, (-6.4, 0, 1.2))), c(6.2, .6, .8, 1.4, .9, 1.6, "stone", ("y", -18, (6.2, 0, .8))), c(1.2, .5, 7, 1.5, .8, 1, "stone2", ("y", 40, (1.2, 0, 7)))]
    if not o:
        planks = [box(-4.6 + i * 1.86, -2.85 + i * 1.86, 2, 2.7, -d, d, ("bark", "plank", "bark", "plank", "bark")[i]) for i, d in enumerate((3.3, 4.5, 4.9, 4.5, 3.3))]
        return e + rim + planks + [box(-4, 4, 2.6, 3.1, -2.2, -1.3, "bark2"), box(-4, 4, 2.6, 3.1, 1.6, 2.5, "bark2"), c(0, 2.6, .1, 1.8, .7, .5, "iron")] + leaves + stones + [leaf(x, y, z, w, m, a) for x, y, z, w, m, a in ((-2, 2.75, .2, 1.5, "leaf", 35), (2.3, 2.8, -.3, 1.4, "bark", -20), (.4, 3.1, 2.2, 1.3, "leaf", 80), (-1.6, 3.1, -2.4, 1.3, "straw", 10), (3.2, 2.72, 3, 1, "leaf", -50), (2, 3.05, -3.1, 1.1, "leaf", 60))]
    ring = [box(-4.9 if s < 0 else 4.2, -4.2 if s < 0 else 4.9, 1.2, 2.3, -2.05, 2.05, "rust") for s in (-1, 1)] + [box(-2.05, 2.05, 1.2, 2.3, s * 4.55 - .35, s * 4.55 + .35, "rust") for s in (-1, 1)] + [box(4.2, 4.9, 1.2, 2.3, -2, 2, "rust", ("y", a, (0, 0, 0))) for a in (45, 135, -45, -135)]
    lean = ("x", 62, (0, 1.4, -5)); lid = [box(-4.6 + i * 1.86, -2.85 + i * 1.86, 1.4, 2.1, -5 - d - 1, -5 + d - 1, ("bark", "plank", "bark", "plank", "bark")[i], ("x", 74, (0, 1.4, -5.4))) for i, d in enumerate((2.6, 3.2, 3.4, 3.2, 2.6))]
    return e + ring + lid + [box(-4, 4, 1.3, 1.6, -4, 4, "sack"), c(-1.6, 1.5, .6, 3, 1, 2.6, "tan2", ("y", 20, (-1.6, 0, .6))), c(1.9, 1.5, -1, 2.2, .9, 3, "paint2", ("y", -14, (1.9, 0, -1)))] + round_y(1, 1.5, 2.8, "steel2", 1.4, 2.2) + leaves + stones


KINDS = {"toolbox": "Toolbox", "supply_crate": "Supply Crate", "weapon_crate": "Weapon Crate", "ammo_box": "Ammo Can", "medical_case": "Medical Case", "safe": "Safe", "duffel_bag": "Duffel Bag", "suitcase": "Suitcase", "briefcase": "Briefcase", "cash_register": "Cash Register", "jacket": "Jacket", "stash": "Buried Stash"}
aged = lambda boxes, t: [dict(x, m=f"{x['m']}@{t}") for x in boxes]
MODELS = {f"{k}{s}": aged(b, 2) for k in KINDS for s, b in zip(("", "_open"), pair(globals()[k]))}
if __name__ == "__main__":
    import sys

    from sheet import sheet
    names = sys.argv[2:] or list(KINDS); view = (24, -32, 0)
    sheet([(MODELS[f"{k}{s}"], view) for k in names for s in ("", "_open")], 440, 4, sys.argv[1], back=(74, 76, 84, 255))
