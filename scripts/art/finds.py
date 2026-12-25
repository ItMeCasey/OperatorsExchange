"""What a search in a raid turns up. kind -> how many slots, how many things of its own kind, how many that fit the place it is in, how likely money is, and how it sounds.
FREE stand on their own and are blocks of this mod; the rest is furniture that already belongs to a map."""
import gear
from stats import ITEMS, RARITY

#            slots own     place   money  sound
KINDS = {
    "toolbox": (9, (1, 3), (0, 1), .1, "metal"), "supply_crate": (18, (2, 4), (0, 2), .05, "wood"), "weapon_crate": (18, (1, 2), (0, 1), 0, "wood"), "ammo_box": (9, (0, 1), (0, 0), 0, "metal"),
    "medical_case": (9, (1, 3), (0, 1), .05, "metal"), "safe": (9, (1, 2), (0, 1), 1, "metal"), "duffel_bag": (18, (1, 3), (1, 2), .25, "cloth"), "suitcase": (18, (2, 4), (0, 1), .2, "cloth"),
    "briefcase": (9, (1, 3), (0, 1), .4, "cloth"), "cash_register": (9, (0, 1), (0, 0), 1, "metal"), "jacket": (4, (0, 2), (0, 0), .45, "cloth"), "stash": (18, (1, 3), (1, 3), .4, "wood"),
    "filing_cabinet": (9, (0, 2), (0, 1), .05, "metal"), "locker": (9, (1, 2), (0, 1), .2, "metal"), "drawers": (9, (0, 2), (0, 2), .15, "wood"), "wardrobe": (18, (1, 3), (0, 1), .1, "wood"),
    "fridge": (9, (0, 2), (0, 0), .02, "metal"), "electrical_cabinet": (9, (1, 2), (0, 0), 0, "metal"), "trash": (9, (0, 2), (0, 1), .1, "metal"), "trunk": (18, (1, 3), (0, 2), .2, "metal")}
FREE = "toolbox supply_crate weapon_crate ammo_box medical_case safe duffel_bag suitcase briefcase cash_register jacket stash".split()
OWN = {
    "toolbox": "batteries steel_lighter cigarettes matches cassette_player speaker memory_module film_canister processor",
    "supply_crate": "toilet_paper toothpaste batteries matches cigarettes playing_cards umbrella marked_map aerial_photos sealed_case",
    "weapon_crate": "unit_patch dog_tags marked_map code_book service_medal encrypted_drive",
    "ammo_box": "unit_patch dog_tags cigarettes steel_lighter",
    "medical_case": "toothpaste toilet_paper perfume sunglasses id_card dog_tags film_canister service_medal",
    "safe": "old_coin gold_ring wristwatch pearl_necklace gold_chain silver_bar sealed_orders key_card encrypted_drive gemstone gold_watch gold_bar",
    "duffel_bag": "cigarettes wallet sunglasses steel_lighter earphones umbrella smartphone game_handheld photo_camera id_card",
    "suitcase": "toothpaste paperback playing_cards sunglasses perfume alarm_clock teddy_bear wallet wristwatch photo_camera laptop pearl_necklace",
    "briefcase": "calculator flip_phone smartphone memory_stick hard_drive laptop marked_map code_book sealed_orders key_card gold_watch",
    "cash_register": "old_coin calculator batteries cigarettes",
    "jacket": "wallet cigarettes matches steel_lighter flip_phone earphones id_card sunglasses gold_ring wristwatch key_card",
    "stash": "cigarettes steel_lighter old_coin wallet gold_ring silver_spoons marked_map film_canister dog_tags gold_chain silver_bar encrypted_drive gold_bar",
    "filing_cabinet": "calculator paperback memory_stick marked_map code_book film_canister aerial_photos sealed_orders id_card",
    "locker": "wallet cigarettes sunglasses earphones dog_tags id_card unit_patch smartphone service_medal cassette_player",
    "drawers": "matches batteries playing_cards paperback wallet old_coin gold_ring wristwatch perfume silver_spoons pearl_necklace music_box",
    "wardrobe": "umbrella sunglasses teddy_bear perfume wallet wristwatch gold_chain toy_car",
    "fridge": "mug batteries matches cigarettes",
    "electrical_cabinet": "batteries memory_module processor hard_drive speaker graphics_card",
    "trash": "matches cigarettes batteries toilet_paper playing_cards mug wallet flip_phone",
    "trunk": "umbrella batteries cigarettes toy_car speaker cassette_player photo_camera marked_map flight_recorder"}

# Operator's Armory: kind -> how many, and lines of (weight, names). gun: is a whole gun, worn. round: loose rounds, box: boxes of them.
SMALL = "rear_sight front_sight iw4_grip iw4_gas_block iw4_handle iw4_tube zk47_grip zk47_cover zk47_gas_tube r6_grip_rubber foregrip angled_grip stubby_grip rail_section_short rail_section_long flash_hider compensator"
LARGE = "iw4_upper iw4_barrel_rifle iw4_barrel_long iw4_handguard_quad iw4_handguard_long iw4_stock_skeleton iw4_stock_precision zk47_barrel zk47_handguard_rail zk47_stock_folding m9k_barrel_long m9k_handguard_quad m9k_stock_pdw g12_barrel_long g12_tube_extended g12_pump_rail ap30_barrel_short iw10_upper iw10_barrel_short iw60_barrel_short bipod"
MAGAZINES = "m9c_magazine m9c_magazine_long iw4_magazine iw4_magazine_short zk47_magazine m9k_magazine iw10_magazine ap30_magazine_short iw4_drum zk47_drum iw60_box"
OPTICS = "micro_dot tube_dot holo_sight magnifier prism_scope scope long_scope"
LIGHTS = "laser laser_green pistol_laser pistol_light weapon_light pistol_combo headlamp"
CLOTHES = "beanie balaclava boonie_hat field_cap shemagh combat_boots combat_shirt combat_trousers field_jacket tactical_gloves"
ARMOR = "soft_vest assault_vest plate_carrier plate_steel plate_poly plate_ceramic plate_ceramic_heavy side_plates_steel side_plates_ceramic neck_guard shoulder_pads groin_guard thigh_guards knee_guards bump_helmet ballistic_helmet heavy_helmet visor face_shield"
RIGS = "magazine_pouch grenade_pouch shell_pouch light_rig shell_rig assault_rig patrol_armored_rig breacher_armored_rig sling_bag day_pack assault_pack field_rucksack"
MELEE = "knife_push knife_combat knife_karambit baton crowbar machete entrenching_shovel tomahawk sledgehammer"
GRENADES = "grenade_mini grenade_frag grenade_heavy grenade_impact grenade_flash grenade_smoke_white grenade_smoke_red grenade_smoke_green"
KITS = "cleaning_kit armor_repair_kit"
GUNS = "gun:m9c gun:r6 gun:zk47 gun:iw4_irons gun:m9k gun:g12 gun:iw10 gun:ap30 gun:iw60"
ROUNDS, BOXES = (" ".join(f"{w}:{n[4:]}" for n in gear.PRICE if n.startswith("box_")) for w in ("round", "box"))
ARMORY = {
    "toolbox": ((0, 2), [(5, SMALL), (2, KITS), (1, LIGHTS)]), "supply_crate": ((1, 3), [(4, RIGS), (4, ARMOR), (3, CLOTHES), (1, KITS)]), "weapon_crate": ((2, 4), [(4, LARGE), (3, SMALL), (3, MAGAZINES), (2, OPTICS), (1, LIGHTS), (.7, GUNS)]),
    "ammo_box": ((2, 5), [(6, ROUNDS), (2, BOXES), (3, MAGAZINES), (1, GRENADES)]), "medical_case": ((0, 0), []), "safe": ((0, 1), [(3, OPTICS), (1, "gun:m9c gun:r6"), (2, BOXES)]),
    "duffel_bag": ((0, 2), [(4, CLOTHES), (2, MELEE), (2, ROUNDS), (1, MAGAZINES), (1, RIGS)]), "suitcase": ((0, 1), [(1, CLOTHES)]), "briefcase": ((0, 0), []), "cash_register": ((0, 0), []),
    "jacket": ((0, 1), [(3, ROUNDS), (1, "knife_push"), (1, "m9c_magazine tactical_gloves")]), "stash": ((1, 3), [(4, ROUNDS), (2, BOXES), (2, GRENADES), (2, MELEE), (2, MAGAZINES), (1, OPTICS), (1, GUNS)]),
    "filing_cabinet": ((0, 0), []), "locker": ((0, 2), [(5, CLOTHES), (2, ARMOR), (2, RIGS), (1, MELEE), (2, ROUNDS)]), "drawers": ((0, 1), [(3, ROUNDS), (1, "gun:m9c gun:r6"), (2, LIGHTS), (2, "m9c_magazine")]), "wardrobe": ((0, 2), [(6, CLOTHES), (1, RIGS), (1, "soft_vest")]),
    "fridge": ((0, 0), []), "electrical_cabinet": ((0, 1), [(1, LIGHTS)]), "trash": ((0, 0), []), "trunk": ((0, 2), [(3, MELEE), (2, KITS), (2, ROUNDS), (1, GUNS), (2, RIGS)])}
WEAR = (.35, .55, .75)
MONEY = {"safe": [("note", 3, 12, 3), ("notes", 1, 3, 2)], "cash_register": [("coin", 8, 40, 3), ("note", 1, 8, 3)]}  # the rest has what the place has
assert set(KINDS) == set(OWN) == set(ARMORY) and all(i in ITEMS for names in OWN.values() for i in names.split())


def own(kind):
    return {i: RARITY[ITEMS[i]["rarity"]] for i in OWN[kind].split()}


def price(name, build):
    if name.startswith("gun:"):
        parts = lambda tree: gear.PRICE[tree["part"].split(":")[1]] + sum(parts(q) for q in tree.get("parts", {}).values()); return parts(build(name[4:]))
    return gear.PRICE["box_" + name[6:]] / 5 if name.startswith("round:") else gear.PRICE["box_" + name[4:]] if name.startswith("box:") else gear.PRICE[name]


def armory(kind, build):
    """Name -> weight: within its line, the dearer a thing is the rarer."""
    out = {}
    for w, names in ARMORY[kind][1]:
        rare = {i: price(i, build) ** -.8 for i in names.split()}; total = sum(rare.values())
        for i, r in rare.items(): out[i] = out.get(i, 0) + w * r / total
    return {i: max(1, round(w * 1000)) for i, w in out.items()}
