"""How a thing lies in the world: its real size and which way it rests. placed.py holds the table."""
import numpy as np

from art import corners, rotation

# below this many centimeters things are shown larger than they are, the smaller the more, or a ring could not be seen
TRUE_FROM, SHRINK = 30, .6
RESTS = {"up": (0, 0, 0), "back": (-90, 0, 0), "side": (0, 0, 90)}  # back: the front looks up and the top away


def shown(cm):
    return cm if cm >= TRUE_FROM else TRUE_FROM * (cm / TRUE_FROM) ** SHRINK


def read(text):
    """name, centimeters along its longest side, and how it rests: a name from RESTS or three angles."""
    out = {}
    for name, cm, *rest in (q.split() for q in text.split(",") if q.strip()):
        assert name not in out, name
        rest = rest or ["up"]; out[name] = (float(cm), RESTS[rest[0]] if rest[0] in RESTS else tuple(map(float, rest)))
    return out


def place(boxes, cm, turn):
    """Everything in blocks. Turn the model around its middle, scale it, then move it by offset: it stands on the middle of the spot."""
    p = corners(boxes); mid = (p.min(0) + p.max(0)) / 2; k = shown(cm) / 100 * 16 / (p.max(0) - p.min(0)).max(); q = (p - mid) @ rotation(*turn).T * k / 16; a, b = q.min(0), q.max(0)
    v = lambda x: [round(float(i), 4) for i in x]
    return dict(real_cm=cm, scale=round(float(k), 4), rotation=list(turn), offset=v([-(a[0] + b[0]) / 2, -a[1], -(a[2] + b[2]) / 2]), size=v(b - a))


def at(boxes, spot, x, y, z, turn=0.):
    """The boxes standing at x, y, z of a scene in units, turned around the upright axis."""
    p = corners(boxes); mid = (p.min(0) + p.max(0)) / 2; Y = rotation(0, turn, 0); m = Y @ rotation(*spot["rotation"]) * spot["scale"]
    return [dict(e, at=(m, np.array([x, y, z], float) + Y @ np.array(spot["offset"]) * 16 - m @ mid)) for e in boxes]


def all_placed(models, table):
    assert set(models) == set(table), set(models) ^ set(table)
    return {n: place(e, *table[n]) for n, e in models.items()}
