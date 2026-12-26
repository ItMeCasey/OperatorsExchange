"""The numbers: money, what loot is worth, who pays what, how prices drift, what can be bartered and what the collection does. Values are in scrip, the money of the world: one coin is 1."""
import json
from pathlib import Path

HOME = Path(__file__).resolve().parents[2]
RARITY = {"common": 60, "uncommon": 26, "rare": 9, "epic": 2}  # how often each turns up beside the others
# how rare a thing is follows from what it is worth, so that no cheap thing is rare without a reason
MONEY = {"coin": dict(title="Scrip Coin", value=1, weight=.005, stack=64), "note": dict(title="Scrip Note", value=10, weight=.001, stack=64),
         "notes": dict(title="Banded Notes", value=100, weight=.02, stack=64), "bundle": dict(title="Bundle of Notes", value=1000, weight=.2, stack=16)}

# id: title, group, rarity, value, kg, stack, where it is found
ITEMS = {}
def group(name, where, rows):
    for r in rows.strip().split("\n"):
        i, title, rarity, value, kg, stack, *more = (q.strip() for q in r.split("|"))
        ITEMS[i] = dict(title=title, group=name, rarity=rarity, value=int(value), weight=float(kg), stack=int(stack), found=more[0].split() if more else where)
group("Household", ["house", "shop"], """
matches|Box of Matches|common|4|.02|16
mug|Coffee Mug|common|6|.3|8
playing_cards|Deck of Cards|common|8|.1|16
batteries|Batteries|common|9|.05|16|house shop office
toothpaste|Toothpaste|common|7|.1|16
toilet_paper|Toilet Paper|common|10|.2|16
paperback|Paperback Novel|common|8|.2|8|house office
rubber_duck|Rubber Duck|common|12|.1|8
wallet|Lost Wallet|common|18|.1|8|house office bank
toy_car|Toy Car|common|14|.1|8
cigarettes|Pack of Cigarettes|common|20|.02|16|house shop barracks
sunglasses|Sunglasses|uncommon|32|.05|8
alarm_clock|Alarm Clock|uncommon|28|.4|4
teddy_bear|Teddy Bear|uncommon|35|.4|4
umbrella|Umbrella|uncommon|25|.5|2
snow_globe|Snow Globe|uncommon|48|.6|4
perfume|Bottle of Perfume|uncommon|60|.2|8
steel_lighter|Steel Lighter|uncommon|45|.06|8|house shop barracks""")
group("Electronics", ["office", "house"], """
calculator|Pocket Calculator|common|16|.1|8|office bank
flip_phone|Flip Phone|common|30|.1|8
earphones|Earphones|common|22|.05|8
memory_stick|Memory Stick|uncommon|55|.01|16|office server_room
cassette_player|Cassette Player|uncommon|50|.3|4|house
speaker|Portable Speaker|uncommon|65|.7|2|house
memory_module|Memory Module|uncommon|90|.03|8|office server_room
smartphone|Smartphone|uncommon|110|.2|4
hard_drive|Hard Drive|uncommon|120|.5|4|office server_room
game_handheld|Game Handheld|rare|190|.3|2|house
photo_camera|Photo Camera|rare|240|.8|1
processor|Processor|rare|280|.03|8|server_room
laptop|Laptop|rare|380|1.8|1|office
graphics_card|Graphics Card|epic|850|1.2|1|server_room""")
group("Valuables", ["house", "shop", "manor"], """
old_coin|Old Silver Coin|common|26|.02|16|house shop manor bank
silver_spoons|Silver Spoons|uncommon|75|.2|8|house manor
gold_ring|Gold Ring|uncommon|130|.01|8
candlestick|Silver Candlestick|uncommon|120|.8|2|manor
wristwatch|Wristwatch|uncommon|140|.1|4
pearl_necklace|Pearl Necklace|rare|260|.05|4
gold_chain|Gold Chain|rare|320|.08|4
porcelain_vase|Porcelain Vase|rare|300|1.4|1|manor
music_box|Music Box|rare|270|.6|1|house manor
silver_bar|Silver Bar|rare|350|1|4|bank manor
oil_painting|Small Oil Painting|rare|480|1.6|1|manor
gemstone|Cut Gemstone|epic|900|.01|4|bank manor
gold_watch|Gold Watch|epic|1100|.15|1|bank manor
gold_bar|Gold Bar|epic|1800|1|4|bank""")
group("Military", ["barracks", "checkpoint"], """
unit_patch|Unit Patch|common|15|.02|16|barracks checkpoint crash_site
dog_tags|Dog Tags|common|24|.02|16|barracks checkpoint bunker crash_site
id_card|Soldier's ID Card|common|20|.01|16|barracks checkpoint bunker crash_site
marked_map|Marked Map|uncommon|70|.05|4
code_book|Code Book|uncommon|110|.2|4|barracks bunker
service_medal|Service Medal|uncommon|125|.05|8
film_canister|Film Canister|uncommon|95|.05|8|barracks bunker crash_site
aerial_photos|Aerial Photos|rare|210|.1|4|bunker
sealed_orders|Sealed Orders|rare|290|.2|4|bunker
key_card|Security Key Card|rare|340|.01|4|bunker
encrypted_drive|Encrypted Drive|rare|520|.2|2|bunker server_room
flight_recorder|Flight Recorder|epic|950|4.5|1|crash_site bunker
sealed_case|Sealed Case|epic|1400|3|1|bunker""")
group("Collection", ["manor", "bank", "bunker"], """
golden_duck|Golden Duck|epic|2200|.9|1
tin_robot|Tin Robot|epic|1300|.7|1
chess_king|Ivory Chess King|epic|1200|.3|1
ship_in_bottle|Ship in a Bottle|epic|1500|.8|1
brass_globe|Brass Globe|epic|1700|2.2|1
crystal_skull|Crystal Skull|epic|2500|1.9|1
toy_locomotive|Toy Locomotive|epic|1600|1.1|1
star_stone|Star Stone|epic|2000|1.4|1|crash_site""")

# lying about in halls, yards and workshops, and out in the open
for place, names in {"industrial": "matches mug batteries cigarettes steel_lighter flip_phone cassette_player speaker memory_module hard_drive processor id_card marked_map film_canister dog_tags old_coin graphics_card encrypted_drive tin_robot",
                     "outdoors": "matches cigarettes batteries wallet sunglasses umbrella dog_tags unit_patch id_card flip_phone toy_car marked_map film_canister old_coin gold_ring photo_camera aerial_photos flight_recorder star_stone"}.items():
    for i in names.split(): ITEMS[i]["found"] = [*ITEMS[i]["found"], place]

# who buys: what part of the value each pays for each kind
TRADERS = {
    "peddler": dict(title="Peddler", wants="Household", does="Takes anything, pays well for everyday things only.", pays={"Household": 1.0, "Electronics": .5, "Valuables": .45, "Military": .35, "Collection": .3}),
    "technician": dict(title="Technician", wants="Electronics", does="Wants anything with a circuit in it.", pays={"Household": .35, "Electronics": 1.0, "Valuables": .4, "Military": .5, "Collection": .3}),
    "pawnbroker": dict(title="Pawnbroker", wants="Valuables", does="Weighs metal and stones, and knows a little about art.", pays={"Household": .4, "Electronics": .5, "Valuables": 1.0, "Military": .4, "Collection": .75}),
    "quartermaster": dict(title="Quartermaster", wants="Military", does="Buys back what the army lost, and asks no questions.", pays={"Household": .3, "Electronics": .55, "Valuables": .4, "Military": 1.0, "Collection": .3}),
    "collector": dict(title="Collector", wants="Collection", does="Buys only what is rare and beautiful.", pays={"Valuables": .85, "Collection": 1.0}),
    # only with Operator's Armory: Lin Wen ran the freight office at the Varga rail depot for an import firm, stayed when the line closed, and sells what is still in bonded storage
    "importer": dict(title="Lin Wen", wants="Military", does="Sells the Longmen and Daehan arms left in bonded storage at the depot.", pays={"Household": .5, "Electronics": .55, "Valuables": .55, "Military": .8, "Collection": .4})}
# every sale lowers what this trader pays this player for this item; it climbs back with real time, also while the player is away
DRIFT = dict(per_sale=dict(common=.02, uncommon=.04, rare=.08, epic=.12), lowest=.5, back_per_hour=.05)

# trader, what is given, what comes back
BARTER = [
    ("peddler", "cigarettes:3", "oi:bandage*4"), ("peddler", "matches:4 batteries:4", "oa:headlamp"), ("peddler", "teddy_bear:2 toy_car:2", "oi:field_ration*2"), ("peddler", "steel_lighter:2 perfume:1", "oi:splint_kit"),
    ("technician", "memory_stick:3 batteries:4", "oa:laser_green"), ("technician", "smartphone:2 memory_module:1", "oa:holo_sight"), ("technician", "photo_camera:1 calculator:2", "oa:magnifier"), ("technician", "graphics_card:1 processor:1", "oa:night_vision"),
    ("pawnbroker", "gold_ring:2", "oi:morphine_pen*2"), ("pawnbroker", "wristwatch:3", "oa:scope"), ("pawnbroker", "silver_bar:1 gold_chain:1", "oa:long_scope"),
    ("importer", "dog_tags:4", "oa:lm92_magazine*2"), ("importer", "unit_patch:5 id_card:3", "oa:lm95_magazine*2"),
    ("quartermaster", "dog_tags:5", "oa:magazine_pouch"), ("quartermaster", "unit_patch:4 id_card:4", "oa:iw4_magazine*2"), ("quartermaster", "service_medal:2 code_book:1", "oa:suppressor"), ("quartermaster", "marked_map:2 aerial_photos:1", "oa:grenade_frag*3"),
    ("quartermaster", "sealed_orders:1 key_card:1", "oa:plate_ceramic*2"), ("quartermaster", "encrypted_drive:2", "oa:heavy_helmet"), ("quartermaster", "sealed_case:1", "oa:plate_ceramic_heavy*2")]

# set on the shelf in the hideout: the first of each counts, and taking one down takes its bonus along
SHELF = dict(title="Collector's Shelf", steps=[
    dict(have=2, does="Every trader pays 2% more.", pays=.02), dict(have=4, does="Every trader pays 4% more.", pays=.04),
    dict(have=6, does="Prices recover half again as fast.", pays=.04, back=1.5), dict(have=8, does="Every trader pays 8% more, and the shelf is lit.", pays=.08, back=1.5)])


def cost(text):
    return {i: int(n) for i, n in (q.split(":") for q in text.split())}


def price(item, trader, sold=0, hours=0., shelf=0.):
    """What one is sold for after so many were sold before, and so many hours. None: this trader does not want it."""
    x = ITEMS[item]; share = TRADERS[trader]["pays"].get(x["group"])
    if share is None:
        return None
    now = min(1, max(DRIFT["lowest"], 1 - sold * DRIFT["per_sale"][x["rarity"]]) + hours * DRIFT["back_per_hour"])
    return max(1, round(x["value"] * share * now * (1 + shelf)))


def places():
    """Every place: how likely each find is there, and what one find is worth on average."""
    out = {}
    for p in dict.fromkeys(q for x in ITEMS.values() for q in x["found"]):
        here = {i: RARITY[x["rarity"]] * (.25 if x["group"] == "Collection" else 1) for i, x in ITEMS.items() if p in x["found"]}; total = sum(here.values())
        out[p] = dict(finds={i: round(w / total, 4) for i, w in here.items()}, worth=round(sum(w * ITEMS[i]["value"] for i, w in here.items()) / total))
    return out


def known(name):
    """Whether another set of ours has this item."""
    space, i = name.split("*")[0].split(":")
    if space == "oi":
        return (HOME.parent / f"OperatorsInfirmary/neoforge-26.3/src/main/resources/assets/oi/items/{i}.json").exists()
    if space == "ot":
        return (HOME.parent / f"OperatorsTheater/version-26.3/src/main/resources/assets/ot/items/{i}.json").exists()
    return any((HOME / "OperatorsArmory/common/src/main/resources/data/oa").glob(f"*/{i}.json"))


def check():
    bad = []
    def must(what, ok):
        bad.extend([] if ok else [what])
    span = dict(common=(1, 30), uncommon=(25, 140), rare=(180, 520), epic=(850, 2500))
    for i, x in ITEMS.items():
        lo, hi = span[x["rarity"]]; must(f"{i}: {x['value']} fits {x['rarity']}", lo <= x["value"] <= hi)
        best = max(t["pays"].get(x["group"], 0) for t in TRADERS.values()); must(f"{i}: somebody pays all of it", best == 1); must(f"{i} is not in another set", not known(f"oi:{i}") and not known(f"oa:{i}") and not (HOME / f"Hideout-Assets/out/data/hideout/item_stats/{i}.json").exists())
        must(f"{i}: selling many still pays", price(i, next(k for k, t in TRADERS.items() if t["wants"] == x["group"]), 1000) >= x["value"] * DRIFT["lowest"] - 1)
    for t, give, get in BARTER:
        must(f"{give}: known", set(cost(give)) <= set(ITEMS)); must(f"{get}: known", known(get)); must(f"{t}: known", t in TRADERS); must(f"{give}: {t} wants some of it", any(ITEMS[i]["group"] == TRADERS[t]["wants"] for i in cost(give)))
    must("a shelf for the whole collection", SHELF["steps"][-1]["have"] == sum(x["group"] == "Collection" for x in ITEMS.values()))
    v = [m["value"] for m in MONEY.values()]; must("ten of one is the next, or a hundred", all(b % a == 0 for a, b in zip(v, v[1:])))
    return bad


if __name__ == "__main__":
    print(check(), len(ITEMS)); print({p: q["worth"] for p, q in places().items()})
