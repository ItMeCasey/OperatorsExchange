"""What the traders sell of the game itself, and what is in their free kits.
A line is: level, then item*count:price:stock. ALWAYS is sold everywhere; ALONE only without Operator's Armory, whose gear is made of these materials and is better than these weapons."""
ALWAYS = {
    "peddler": {1: "bread*8:40:4 torch*16:30:4 cooked_beef*8:90:2 white_bed:60:1 ladder*16:40:2", 2: "golden_carrot*8:160:2 bucket:80:2 fishing_rod:60:1 oak_boat:50:1", 3: "saddle:400:1 name_tag:350:2 cake:120:1"},
    "technician": {1: "lantern*4:60:2 compass:90:1 clock:120:1 rail*16:160:2", 2: "redstone_lamp*4:140:2 hopper:180:2 powered_rail*8:320:2 spyglass:200:1", 3: "daylight_detector*2:160:1 sculk_sensor:500:1 ender_chest:1200:1"},
    "pawnbroker": {1: "painting*2:50:2 item_frame*4:60:2 flower_pot*2:20:2", 2: "jukebox:350:1 experience_bottle*8:480:2 golden_apple:450:2", 3: "totem_of_undying:5000:1"},
    "quartermaster": {1: "baked_potato*8:60:4 campfire:40:2 flint_and_steel:60:1", 2: "shield:180:1 firework_rocket*8:160:2", 3: "recovery_compass:1500:1"},
    "collector": {1: "music_disc_cat:500:1 music_disc_strad:700:1 sponge*2:600:1", 2: "music_disc_pigstep:1500:1 heart_of_the_sea:2800:1", 3: "dragon_head:6000:1 elytra:16000:1"}}
ALONE = {
    "peddler": {1: "leather_helmet:60:1 leather_chestplate:100:1 leather_leggings:90:1 leather_boots:50:1 leather*4:60:2", 2: "string*8:50:2 white_wool*8:80:2", 3: "slime_ball*4:120:2"},
    "technician": {1: "redstone*16:80:4 copper_ingot*8:90:2 iron_pickaxe:180:1", 2: "iron_ingot*8:240:4 quartz*8:120:2 glowstone_dust*8:120:2", 3: "obsidian*4:240:2 diamond_pickaxe:1900:1"},
    "pawnbroker": {1: "stone_sword:30:1 iron_sword:170:1 iron_axe:200:1", 2: "gold_ingot*4:240:2 amethyst_shard*8:120:1", 3: "diamond:600:3 ender_pearl*4:400:2 diamond_sword:1500:1"},
    "quartermaster": {1: "bow:120:1 arrow*16:60:4 chainmail_helmet:180:1 chainmail_chestplate:300:1 chainmail_leggings:260:1 chainmail_boots:150:1", 2: "crossbow:220:1 spectral_arrow*8:120:2 iron_helmet:280:1 iron_chestplate:450:1 iron_leggings:400:1 iron_boots:230:1 gunpowder*8:160:2",
                      3: "diamond_helmet:3000:1 diamond_chestplate:4800:1 diamond_leggings:4200:1 diamond_boots:2400:1 tnt*4:400:2"},
    "collector": {3: "netherite_scrap:3500:1"}}

# trader -> pools of (chance, how many, lines of (weight, name, least, most)). The first pool is the weapon and always comes.
# gun: is a whole gun, worn, with a few rounds in it: name/wear/round/count
KITS = {
    "peddler": [(1, 1, [(3, "stone_sword", 1, 1), (2, "stone_axe", 1, 1)]), (.85, 1, [(1, "bread", 4, 8)]), (.6, 1, [(1, "torch", 8, 16)]), (.5, 2, [(1, f"leather_{i}", 1, 1) for i in ("helmet", "chestplate", "leggings", "boots")])],
    "technician": [(1, 1, [(1, "stone_sword", 1, 1), (1, "stone_axe", 1, 1)]), (.6, 1, [(1, "stone_pickaxe", 1, 1)]), (.7, 1, [(1, "bread", 2, 5)]), (.5, 1, [(1, "lantern", 1, 2)]), (.3, 1, [(1, "flint_and_steel", 1, 1)])],
    "pawnbroker": [(1, 1, [(4, "stone_sword", 1, 1), (1, "iron_sword", 1, 1)]), (.5, 1, [(1, "leather_chestplate", 1, 1)]), (.6, 1, [(1, "baked_potato", 3, 6)])],
    "quartermaster": [(1, 1, [(1, "stone_sword", 1, 1)]), (.5, 1, [(1, "bow", 1, 1)]), (.7, 1, [(1, "arrow", 8, 16)]), (.3, 1, [(1, "shield", 1, 1)]), (.4, 1, [(1, "chainmail_helmet", 1, 1), (1, "chainmail_boots", 1, 1)]), (.7, 1, [(1, "baked_potato", 3, 6)])],
    "collector": [(1, 1, [(1, "iron_sword", 1, 1)]), (.5, 1, [(1, "golden_carrot", 3, 6)]), (.4, 1, [(1, "leather_boots", 1, 1)])]}
ARMORY_KITS = {
    "peddler": [(1, 1, [(3, "oa:knife_push", 1, 1), (2, "oa:knife_combat", 1, 1), (2, "oa:crowbar", 1, 1)]), (.8, 1, [(1, "bread", 4, 8)]), (.6, 1, [(1, "oa:sling_bag", 1, 1)]), (.7, 2, [(1, f"oa:{i}", 1, 1) for i in "beanie field_cap balaclava combat_shirt combat_trousers combat_boots tactical_gloves".split()]), (.25, 1, [(1, "oa:headlamp", 1, 1)])],
    "technician": [(1, 1, [(2, "gun:m9c/.7/9_fmj/8", 1, 1), (3, "oa:baton", 1, 1)]), (.6, 1, [(1, "oa:round_9_fmj", 8, 20)]), (.3, 1, [(1, "oa:m9c_magazine", 1, 1)]), (.4, 1, [(2, "oa:headlamp", 1, 1), (1, "oa:pistol_light", 1, 1)]), (.5, 1, [(1, "bread", 2, 5)])],
    "pawnbroker": [(1, 1, [(3, "gun:m9c/.8/9_fmj/8", 1, 1), (1, "gun:r6/.75/357_fmj/5", 1, 1), (2, "oa:machete", 1, 1), (2, "oa:crowbar", 1, 1)]), (.5, 1, [(3, "oa:round_9_fmj", 8, 16), (1, "oa:round_357_fmj", 5, 10)]), (.3, 1, [(1, "oa:combat_boots", 1, 1)])],
    "quartermaster": [(1, 1, [(5, "gun:m9c/.6/9_fmj/12", 1, 1), (1, "gun:m9k/.8/9_fmj/15", 1, 1), (1, "gun:g12/.8/12_buck/4", 1, 1), (3, "oa:knife_combat", 1, 1)]), (.7, 1, [(3, "oa:round_9_fmj", 15, 30), (1, "oa:round_12_buck", 4, 10)]), (.45, 1, [(1, "oa:soft_vest", 1, 1)]), (.35, 1, [(1, "oa:bump_helmet", 1, 1)]),
                      (.35, 1, [(1, "oa:light_rig", 1, 1), (1, "oa:magazine_pouch", 1, 1)])],
    "importer": [(1, 1, [(1, "gun:lm92/.75/58x21_fmj/12", 1, 1), (2, "oa:knife_combat", 1, 1)]), (.7, 1, [(1, "oa:round_58x21_fmj", 10, 20)]), (.4, 1, [(1, "oa:lm92_magazine", 1, 1)]), (.3, 1, [(1, "oa:field_cap", 1, 1)])],
    "collector": [(1, 1, [(1, "oa:knife_karambit", 1, 1), (1, "oa:tomahawk", 1, 1)]), (.5, 1, [(1, "golden_carrot", 3, 6)]), (.4, 1, [(1, "oa:ballistic_glasses", 1, 1), (1, "oa:shemagh", 1, 1)])]}


def goods(levels):
    out = []
    for level, names in levels.items():
        for one in names.split():
            what, price, stock = one.split(":"); item, _, n = what.partition("*")
            out.append({"id": item, "item": f"minecraft:{item}"} | ({"count": int(n)} if n else {}) | {"level": level, "stock": int(stock), "price": int(price)})
    return out


# a trader who is only there with Operator's Armory has nothing but the kit for it
assert set(ALWAYS) == set(ALONE) == set(KITS) <= set(ARMORY_KITS)
