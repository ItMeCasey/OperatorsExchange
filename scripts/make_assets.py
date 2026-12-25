"""python scripts/make_assets.py : models, textures, slot pictures, block states, language, loot tables, prices and trades.
With --check it writes nothing and says what is out of date. Prices of Operator's Armory's gear are compared with its folder when it lies beside this one."""
import os
import io
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "scripts/art"))
import blocks  # noqa: E402
import containers  # noqa: E402
import finds  # noqa: E402
import gear  # noqa: E402
import placed  # noqa: E402
import placing  # noqa: E402
import plain  # noqa: E402
import portraits  # noqa: E402
from art import FACES, GLOW, corners, grown, paint, rotation, size  # noqa: E402
from items import MODELS, TURNS, UPRIGHT  # noqa: E402
from stats import BARTER, DRIFT, ITEMS, MONEY, SHELF, TRADERS, cost, places  # noqa: E402

ID, OUT, ARMORY = "oe", ROOT / "version-26.3/src/main/resources", Path(os.environ.get("OE_ARMORY", ROOT.parent / "OperatorsArmory"))
files = {}


def write(path, value):
    if isinstance(value, np.ndarray):
        f = io.BytesIO(); Image.fromarray(value).save(f, "PNG"); value = f.getvalue()
    files[path] = value if isinstance(value, bytes) else (json.dumps(value, indent=1, ensure_ascii=False) + "\n").encode()


def pack(sizes):
    side = 256
    while True:
        spots, x, y, row = {}, 0, 0, 0
        for key in sorted(sizes, key=lambda k: (-sizes[k][1], -sizes[k][0], str(k))):
            w, h = sizes[key]
            if x + w > side:
                x, y, row = 0, y + row, 0
            spots[key] = (x, y); x += w; row = max(row, h)
        if y + row <= side:
            return side, spots
        side *= 2


def n3(v):
    return [round(float(q), 3) for q in v]


def slot(p, turn):
    q = p @ rotation(*turn).T; a, b = q.min(0), q.max(0); k = min(4., 15 / (b - a)[:2].max())
    return {"rotation": list(turn), "translation": n3([*(-(a + b)[:2] / 2 * k), 0]), "scale": [round(k, 3)] * 3}


def at(p, rot, scale, shift=(0, 0, 0)):
    mid = (p.min(0) + p.max(0)) / 2; return {"rotation": list(rot), "translation": n3(-(rotation(*rot) @ (mid * scale)) + np.array(shift)), "scale": [round(scale, 3)] * 3}


def dust(n):
    for look, names in {"dark_oak_planks": ("shelf", "crate", "weapon_crate", "cash_register"), "blue_wool": ("jacket",), "green_wool": ("duffel_bag",), "brown_wool": ("suitcase",), "dirt": ("stash",)}.items():
        if n.startswith(names): return f"minecraft:block/{look}"
    return "minecraft:block/iron_block"


def export(models, texture, folder, seam_of, display):
    boxes = {n: grown(e) for n, e in models.items()}
    side, spots = pack({(x["m"], *size(x, f)): size(x, f) for e in boxes.values() for x in e for f in FACES}); sheet = np.zeros((side, side, 4), np.uint8)
    for (m, w, h), (x, y) in spots.items():
        sheet[y:y + h, x:x + w, :3] = paint(m, w, h); sheet[y:y + h, x:x + w, 3] = 255
    write(f"assets/{ID}/textures/{texture}.png", sheet); unit = 16 / side
    for n, e in boxes.items():
        p = corners(models[n]); seam = seam_of(n, p); elements = []
        for x in e:
            q = {"from": n3(np.array(x["a"]) + seam), "to": n3(np.array(x["b"]) + seam)}
            assert min(q["from"]) >= -16 and max(q["to"]) <= 32 and all(a < b for a, b in zip(q["from"], q["to"])), (n, q)
            if x["rot"]:
                q["rotation"] = {"origin": n3(np.array(x["rot"][2]) + seam), "axis": x["rot"][0], "angle": x["rot"][1]}
            if x["m"].split("@")[0] in GLOW:
                q["light_emission"] = 15
            q["faces"] = {}
            for f in FACES:
                w, h = size(x, f); u, v = spots[x["m"], w, h]; q["faces"][f] = {"uv": [round(k * unit, 5) for k in (u, v, u + w, v + h)], "texture": "#all"}
            elements.append(q)
        write(f"assets/{ID}/models/{folder}/{n}.json", {"textures": {"all": f"{ID}:{texture}", "particle": dust(n) if folder == "block" else f"{ID}:{texture}"},
                                                       "display": display(n, p + seam - 8), "elements": elements})


def item_display(n, p):
    tall = (p.max(0) - p.min(0)).max(); hand = min(.5, 6.2 / tall)
    return {"gui": slot(p, TURNS.get(n, UPRIGHT)), "ground": at(p, (0, 0, 0), hand * .85, (0, 2.5, 0)), "fixed": at(p, (0, 180, 0), min(1.1, 13 / tall)), "thirdperson_righthand": at(p, (0, 0, 0), hand, (0, 2.6, 1)), "firstperson_righthand": at(p, (0, -30, 0), hand * 1.25, (0, 3.4, 0))}


def block_display(n, p):
    k = min(.375, 9 / (p.max(0) - p.min(0)).max())
    return {"gui": slot(p, blocks.STAND), "ground": at(p, (0, 0, 0), k * .8, (0, 3, 0)), "fixed": at(p, (0, 180, 0), k * 1.4), "thirdperson_righthand": at(p, (60, 0, 0), k, (0, 2.5, 1)), "firstperson_righthand": at(p, (0, -30, 0), k, (0, 3, 0))}


SHRINK, SIDE = .985, np.array([16., 0, 8])  # the shelf reaches one block to the right of its lower left one, and may not touch the edge of what a model can be


def scaled(e, k):
    return [dict(x, a=tuple(v * k for v in x["a"]), b=tuple(v * k for v in x["b"]), rot=x["rot"] and (*x["rot"][:2], tuple(v * k for v in x["rot"][2]))) for x in e]


def variants(states):
    turn = {"south": 0, "west": 90, "north": 180, "east": 270}
    return {"variants": {",".join(filter(None, (f"facing={f}", s))): {"model": f"{ID}:block/{m}"} | ({"y": y} if y else {}) for s, m in states.items() for f, y in turn.items()}}


def art():
    export(MODELS, "item/loot", "item", lambda n, p: np.round(8 - (p.min(0) + p.max(0)) / 2, 2), item_display)
    for n in MODELS: write(f"assets/{ID}/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"{ID}:item/{n}"}})
    used = {n: scaled(e, SHRINK) if n.startswith("shelf") else e for n, e in blocks.MODELS.items() if not n.startswith("telephone")}
    export(used, "block/traders", "block", lambda n, p: SIDE if n.startswith("shelf") else np.array([8., 0, 8]), block_display)
    write(f"assets/{ID}/models/block/shelf_rest.json", {"textures": {"particle": "minecraft:block/dark_oak_planks"}})
    write(f"assets/{ID}/blockstates/radio.json", variants({"lit=true": "radio", "lit=false": "radio_off"}))
    write(f"assets/{ID}/blockstates/crate.json", variants({"lid=closed": "crate", "lid=open": "crate_open", "lid=empty": "crate_empty"}))
    write(f"assets/{ID}/blockstates/shelf.json", variants({f"lit={v},part={k}": "shelf_rest" if k else "shelf_lit" if v == "true" else "shelf" for v in ("true", "false") for k in range(4)}))
    export(containers.MODELS, "block/containers", "block", lambda n, p: np.array([8., 0, 8]), block_display)
    for n in finds.FREE: write(f"assets/{ID}/blockstates/{n}.json", variants({"open=false": n, "open=true": f"{n}_open"}))
    for n in ("radio", "shelf", *finds.FREE): write(f"assets/{ID}/items/{n}.json", {"model": {"type": "minecraft:model", "model": f"{ID}:block/{n}"}})
    for n, picture in portraits.pictures().items(): write(f"assets/{ID}/textures/gui/trader/{n}.png", picture)


# which chests of the normal world count as which places, and how likely something of this mod is in them
CHESTS = {"house": "village/village_plains_house village/village_desert_house village/village_savanna_house village/village_snowy_house village/village_taiga_house igloo_chest underwater_ruin_small underwater_ruin_big spawn_bonus_chest",
          "shop": "village/village_armorer village/village_butcher village/village_cartographer village/village_fisher village/village_fletcher village/village_mason village/village_shepherd village/village_tannery village/village_temple village/village_toolsmith village/village_weaponsmith shipwreck_supply",
          "office": "stronghold_library shipwreck_map", "checkpoint": "abandoned_mineshaft simple_dungeon", "crash_site": "ruined_portal", "barracks": "pillager_outpost bastion_other bastion_hoglin_stable bastion_bridge trial_chambers/reward",
          "bank": "desert_pyramid jungle_temple shipwreck_treasure buried_treasure", "bunker": "stronghold_corridor stronghold_crossing nether_bridge bastion_treasure", "server_room": "ancient_city end_city_treasure", "manor": "woodland_mansion", "industrial": "", "outdoors": ""}
CASH = {"house": (2, 12, 0), "shop": (4, 18, 1), "office": (5, 20, 1), "checkpoint": (5, 20, 1), "crash_site": (3, 15, 1), "barracks": (5, 25, 2), "bank": (10, 40, 5), "bunker": (8, 30, 4), "server_room": (8, 30, 5), "manor": (10, 40, 6), "industrial": (3, 15, 1), "outdoors": (2, 12, 1)}


def when(*terms):
    return {"condition": {"type": "minecraft:all_of", "terms": [{"type": f"{ID}:loot_enabled"}, *terms]}}


def chance(k):
    return {"type": "minecraft:random_chance", "chance": k}


def some(lo, hi):
    return {"type": "minecraft:set_count", "count": between(lo, hi)}


def between(lo, hi):
    return {"type": "minecraft:uniform", "min": lo, "max": hi}


def count(item, lo, hi, weight=1):
    return {"type": "minecraft:item", "name": f"{ID}:{item}", "weight": weight, "modifier": some(lo, hi)}


def loot():
    for p, q in places().items():
        write(f"data/{ID}/loot_table/places/{p}.json", {"type": "minecraft:chest", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{ID}:{i}", "weight": max(1, round(w * 1000))} for i, w in q["finds"].items()]}], "random_sequence": f"{ID}:places/{p}"})
        lo, hi, notes = CASH[p]
        write(f"data/{ID}/loot_table/money/{p}.json", {"type": "minecraft:chest", "pools": [{"rolls": 1, "entries": [count("coin", lo, hi, 3)] + ([count("note", 1, notes, 2)] if notes else [])}], "random_sequence": f"{ID}:money/{p}"})
    assert set(CHESTS) == set(places()) == set(CASH)
    for p, names in CHESTS.items():
        for c in names.split():
            write(f"data/{ID}/loot_table/extra/{c}.json", {"type": "minecraft:chest", "pools": [
                {"rolls": {"type": "minecraft:uniform", "min": 1, "max": 3}, **when(chance(.65)), "entries": [{"type": "minecraft:loot_table", "value": f"{ID}:places/{p}"}]},
                {"rolls": 1, **when(chance(.35)), "entries": [{"type": "minecraft:loot_table", "value": f"{ID}:money/{p}"}]}], "random_sequence": f"{ID}:extra/{c}"})
    write(f"data/{ID}/loot_table/drops/illager.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, **when({"type": "minecraft:killed_by_player"}, chance(.3)), "entries": [
        {"type": "minecraft:loot_table", "value": f"{ID}:places/barracks", "weight": 2}, {"type": "minecraft:loot_table", "value": f"{ID}:money/barracks", "weight": 3}]}], "random_sequence": f"{ID}:drops/illager"})
    write(f"data/{ID}/loot_table/blocks/radio.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": f"{ID}:radio"}]}], "random_sequence": f"{ID}:blocks/radio"})
    write(f"data/{ID}/loot_table/blocks/shelf.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "condition": {"type": "minecraft:all_of", "terms": [{"type": "minecraft:survives_explosion"}, {"type": "minecraft:match_block", "blocks": f"{ID}:shelf", "state": {"part": "0"}}]},
        "entries": [{"type": "minecraft:item", "name": f"{ID}:shelf"}]}], "random_sequence": f"{ID}:blocks/shelf"})


def searches():
    """For every kind: what is its own, what Operator's Armory adds, and for safes and tills how much money. For every place: what lies around there."""
    def table(path, pools, **more): write(f"data/{ID}/loot_table/{path}.json", more | {"type": "minecraft:chest", "pools": pools, "random_sequence": f"{ID}:{path}"})
    for kind, (_, own, _, _, _) in finds.KINDS.items():
        table(f"container/{kind}", [{"rolls": between(*own), "entries": [{"type": "minecraft:item", "name": f"{ID}:{i}", "weight": w} for i, w in finds.own(kind).items()]}])
        rolls, entries = finds.ARMORY[kind][0], []
        for name, weight in finds.armory(kind, gun).items():
            what, _, rest = name.rpartition(":"); one = {"type": "minecraft:item", "name": f"oa:{rest}", "weight": weight}
            if what == "round": entries.append(one | {"name": f"oa:round_{rest}", "modifier": some(8, 30)})
            elif what == "box": entries.append(one | {"name": f"oa:box_{rest}"})
            elif what == "gun": entries += [{"type": "minecraft:item", "name": gun(rest)["part"], "weight": max(1, round(weight / len(finds.WEAR))), "modifier": {"type": "minecraft:set_components", "components": {"oa:parts": gun(rest)["parts"], "oa:state": {"wear": v}}}} for v in finds.WEAR]
            else: entries.append(one)
        if entries: table(f"container/armory/{kind}", [{"rolls": between(*rolls), "entries": entries}], **{"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "oa"}]})
    for kind, lines in finds.MONEY.items(): table(f"container/money/{kind}", [{"rolls": between(1, 2), "entries": [count(*q) for q in lines]}])
    for p in places(): table(f"loose/{p}", [{"rolls": 1, "entries": [{"type": "minecraft:loot_table", "value": f"{ID}:places/{p}", "weight": 5}, {"type": "minecraft:loot_table", "value": f"{ID}:money/{p}", "weight": 1}]}])


def kits():
    """A free kit from every trader: the weapon always, the rest by chance."""
    def one(weight, name, lo, hi):
        kind, _, rest = name.partition(":"); entry = {"type": "minecraft:item", "weight": weight}
        if kind == "gun":
            build, wear, shot, n = rest.split("/"); b = gun(build)
            return entry | {"name": b["part"], "modifier": {"type": "minecraft:set_components", "components": {"oa:parts": b["parts"], "oa:state": {"wear": float(wear), "rounds": [{"round": f"oa:round_{shot}", "count": int(n)}]}}}}
        assert kind != "oa" or rest in gear.PRICE or rest.replace("round_", "box_") in gear.PRICE, name
        return entry | {"name": name if rest else f"minecraft:{name}"} | ({"modifier": some(lo, hi)} if hi > 1 else {})
    for folder, all_of, more in (("", plain.KITS, {}), ("armory/", plain.ARMORY_KITS, {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "oa"}]})):
        for n, pools in all_of.items():
            assert pools[0][0] == 1, n
            write(f"data/{ID}/loot_table/kit/{folder}{n}.json", more | {"type": "minecraft:chest", "pools": [{"rolls": rolls} | ({"condition": chance(k)} if k < 1 else {}) | {"entries": [one(*q) for q in lines]} for k, rolls, lines in pools], "random_sequence": f"{ID}:kit/{folder}{n}"})


def outline(kind):
    """The room a container takes up, shut, in sixteenths of a block and seen with its front to the north."""
    p = corners(containers.MODELS[kind]); a, b = p.min(0), p.max(0); return [round(float(np.clip(v, 0, 16)), 2) for v in (8 - b[0], a[1], 8 - b[2], 8 - a[0], b[1], 8 - a[2])]


def gun(build):
    f = ARMORY / "common/src/main/resources/data/oa/gun_builds.json"
    if not f.exists():
        return None
    builds = json.loads(f.read_text())
    return (builds["builds"] | builds.get("armor", {}))[build]


def trade():
    word = lambda s: s.lower()
    for k in dict.fromkeys(x["group"] for x in ITEMS.values()):
        write(f"data/{ID}/{ID}/value/{word(k)}.json", {"kind": word(k), "items": {f"{ID}:{i}": {"value": x["value"], "rarity": x["rarity"]} for i, x in ITEMS.items() if x["group"] == k}})
    write(f"data/{ID}/{ID}/value/armory_gear.json", {"kind": "gear", "items": {f"oa:{i}": {"value": v, "rarity": "gear"} | ({"full": 128} if i.startswith("box_") else {}) for i, v in gear.PRICE.items()}})
    for k, (n, t) in enumerate(TRADERS.items()):
        pays = {word(q): v for q, v in t["pays"].items()} | ({"gear": gear.PAYS[n]} if n in gear.PAYS else {})
        write(f"data/{ID}/{ID}/trader/{n}.json", {"order": k, "wants": word(t["wants"]), "pays": pays} | ({"needs": {"trader": f"{ID}:pawnbroker", "level": 2}} if n == "collector" else {}) | ({} if n in plain.ALWAYS else {"with": "oa"}) | {"level_needs": {str(level): f"{n}_{4 * (level - 1)}" for level in (2, 3, 4)}} | ({"insurance": 0.1} if n == "peddler" else {}))
        goods = []
        for level, lines in gear.STOCK[n].items():
            for stock, names in lines:
                for i in names.split():
                    if i.startswith("gun:"):
                        b = gun(i[4:])
                        if b is None: sys.exit("the guns for sale need Operator's Armory's folder beside this one")
                        goods.append({"id": i[4:] + "_gun", "item": b["part"], "components": {"oa:parts": b["parts"]}, "level": level, "stock": stock})
                    else:
                        goods.append({"id": i, "item": f"oa:{i}", "level": level, "stock": stock})
        assert len({g["id"] for g in goods}) == len(goods), n
        if goods: write(f"data/{ID}/{ID}/goods/{n}_armory.json", {"trader": f"{ID}:{n}", "goods": goods})
        if n in plain.ALWAYS:
            write(f"data/{ID}/{ID}/goods/{n}.json", {"trader": f"{ID}:{n}", "goods": plain.goods(plain.ALWAYS[n])})
            write(f"data/{ID}/{ID}/goods/{n}_alone.json", {"trader": f"{ID}:{n}", "without": "oa", "goods": plain.goods(plain.ALONE[n])})
        swaps = [(cost(g), *(r.split("*") + ["1"])[:2]) for w, g, r in BARTER if w == n]
        if swaps:
            write(f"data/{ID}/{ID}/swap/{n}.json", {"trader": f"{ID}:{n}", "swaps": [{"id": f"{r.split(':')[1]}_swap", "give": {f"{ID}:{i}": c for i, c in g.items()}, "item": r, "count": int(c), "level": 1 + sum(sum(ITEMS[i]["value"] * k for i, k in g.items()) >= v for v in (200, 600)), "stock": 2} for g, r, c in swaps]})
    write(f"data/{ID}/{ID}/market/market.json", {"rarities": {r: {"per_sale": v, "lowest": DRIFT["lowest"]} for r, v in DRIFT["per_sale"].items()} | {"gear": {"per_sale": .1, "lowest": .1}}, "back_per_hour": DRIFT["back_per_hour"], "levels": [4000, 20000, 60000],
        "shelf": [{"have": s["have"], "pays": s["pays"], "back": s.get("back", 1.)} for s in SHELF["steps"]]})
    # read from the jar, before there are datapacks
    write(f"data/{ID}/oe_items.json", {"money": {n: {"value": m["value"], "stack": m["stack"]} for n, m in MONEY.items()}, "loot": {i: {"rarity": x["rarity"], "stack": x["stack"]} for i, x in ITEMS.items()}, "chests": [c for v in CHESTS.values() for c in v.split()],
        "shelf": {i: {"foot": n3((v * SHRINK + SIDE) / 16), "scale": round(k * SHRINK, 4), "low": n3(foot(i)) } for i, (v, k) in blocks.spots().items()},
        "finds": {k: {"slots": slots, "place": list(place), "money": money, "sound": sound} | ({"shape": outline(k)} if k in finds.FREE else {}) for k, (slots, _, place, money, sound) in finds.KINDS.items()}, "places": list(places()),
        "rests": {i: {q: r[q] for q in ("scale", "rotation", "offset", "size")} for i, r in placing.all_placed(MODELS, placed.PLACED).items()}})


def foot(i):
    """The middle of the piece's underside in its item model, in blocks."""
    p = corners(MODELS[i]); a, b = p.min(0), p.max(0); seam = np.round(8 - (a + b) / 2, 2); return (np.array([(a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2]) + seam) / 16


def rest():
    write(f"assets/{ID}/lang/en_us.json", {"itemGroup.oe": "Operator's Exchange"} | {f"item.{ID}.{n}": x["title"] for n, x in (MONEY | ITEMS).items()} | {f"block.{ID}.radio": "Trader Radio", f"block.{ID}.shelf": "Collector's Shelf", f"block.{ID}.crate": "Delivery Crate", f"entity.{ID}.find": "Find", f"entity.{ID}.searched": "Furniture"} | {f"block.{ID}.{k}": v for k, v in containers.KINDS.items()} | {f"find.{ID}.{k}": containers.KINDS.get(k) or k.replace("_", " ").title() for k in finds.KINDS} | {f"place.{ID}.{k}": k.replace("_", " ").title() for k in places()}
          | {f"trader.{ID}.{n}": t["title"] for n, t in TRADERS.items()} | json.loads((ROOT / "scripts/texts.json").read_text(encoding="utf-8")))
    write(f"data/{ID}/recipe/radio.json", {"type": f"{ID}:radio", "category": "misc", "show_notification": False, "key": {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "R": "minecraft:redstone", "N": "minecraft:note_block", "G": "minecraft:glass_pane"}, "pattern": ["  C", "INI", "GRI"], "result": {"id": f"{ID}:radio"}})
    for big, small in zip(list(MONEY)[1:], MONEY): write(f"data/{ID}/recipe/{small}_from_{big}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [f"{ID}:{big}"], "result": {"id": f"{ID}:{small}", "count": 10}})
    write(f"data/{ID}/recipe/shelf.json", {"type": "minecraft:crafting_shaped", "category": "misc", "key": {"P": "#minecraft:planks", "W": "#minecraft:wool", "L": "minecraft:lantern"}, "pattern": ["PLP", "WWW", "PPP"], "result": {"id": f"{ID}:shelf"}})
    for name, need in [(f"{small}_from_{big}", f"{ID}:{big}") for big, small in zip(list(MONEY)[1:], MONEY)] + [("shelf", [f"{ID}:{i}" for i in blocks.spots()])]:
        write(f"data/{ID}/advancement/recipes/misc/{name}.json", {"parent": "minecraft:recipes/root", "criteria": {"has": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": need}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipes": f"{ID}:{name}"}}}, "requirements": [["has_the_recipe", "has"]], "rewards": {"recipes": [f"{ID}:{name}"]}})
    write("data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{ID}:radio"]}); write("data/minecraft/tags/block/mineable/axe.json", {"values": [f"{ID}:shelf"]})
    for n, tasks in json.loads((ROOT / "scripts/tasks.json").read_text(encoding="utf-8")).items():
        # raids, their enemies and most of what is asked for are Operator's Theater's and Armory's
        write(f"data/{ID}/{ID}/task/{n}.json", {"trader": f"{ID}:{n}", "with": ["oa", "ot"], "tasks": tasks})
    for t in ("wither_immune", "dragon_immune"): write(f"data/minecraft/tags/block/{t}.json", {"values": [f"{ID}:{b}" for b in ("crate", "shelf", *finds.FREE)]})
    write(f"data/{ID}/tags/dimension_type/no_trading.json", {"values": []})


def compare():
    """Every thing of Armory has a price, or is meant to have none."""
    if (folder := ARMORY / "version-26.3/src/main/resources/assets/oa/items").exists():
        there = {f.stem for f in folder.glob("*.json")}; known = set(gear.PRICE) | gear.NEVER
        missing = {i for i in there - known if not i.startswith("round_")}; gone = known - there
        if missing or gone: sys.exit(f"Armory has without a price here: {sorted(missing)}; priced here but gone: {sorted(gone)}")
    for n, levels in gear.STOCK.items():
        for lines in levels.values():
            for _, names in lines: assert all(i.startswith("gun:") or i in gear.PRICE for i in names.split()), n


def profits():
    """Nothing that is bought, swapped or made from bought things may bring more than it cost, not even with a full shelf."""
    best = max(gear.PAYS.values()) * (1 + max(s["pays"] for s in SHELF["steps"])); bad = [] if best < 1 else ["buying and selling"]
    for t, give, get in BARTER:
        item, _, n = get.partition("*")
        if item.startswith("oa:"):
            paid = sum(ITEMS[i]["value"] * c for i, c in cost(give).items()); got = gear.PRICE[item[3:]] * int(n or 1)
            if got * best > paid: bad.append(f"{give} for {get}: {got * best:.0f} for {paid}")
    for f in (ARMORY / "version-26.3/src/main/resources/data/oa/recipe").rglob("*.json"):
        r = json.loads(f.read_text()); out = r.get("result", {}); made = gear.PRICE.get(out.get("id", "").removeprefix("oa:"), 0) * out.get("count", 1) * best
        inside = [(q.get("item"), q.get("count", 1)) for q in r.get("ingredients", []) if isinstance(q, dict)]
        if inside and all(isinstance(i, str) and gear.PRICE.get(i.removeprefix("oa:")) for i, _ in inside) and sum(gear.PRICE[i.removeprefix("oa:")] * c for i, c in inside) < made: bad.append(f.stem)
    if bad: sys.exit("A profit out of nothing: " + "; ".join(bad))


def main():
    compare(); profits(); art(); loot(); searches(); kits(); trade(); rest(); stale = []
    for path, value in files.items():
        f = OUT / path
        if not f.exists() or f.read_bytes().replace(b"\r\n", b"\n") != value.replace(b"\r\n", b"\n"):
            stale.append(path)
            if "--check" not in sys.argv: f.parent.mkdir(parents=True, exist_ok=True); f.write_bytes(value)
    old = [f for f in OUT.rglob("*") if f.is_file() and f.relative_to(OUT).as_posix() not in files and f.relative_to(OUT).parts[0] in ("assets", "data")]
    if "--check" not in sys.argv:
        for f in old: f.unlink()
    print(len(files), "files,", len(stale), "out of date," if "--check" in sys.argv else "written,", len(old), "too many")
    sys.exit(bool("--check" in sys.argv and (stale or old)))


if __name__ == "__main__":
    main()
