"""What Operator's Armory's things cost, and who sells them at which level. A gun costs what its parts cost together."""
AMMO = {"9": (80, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 hot:1.8 ap:2.5"), "556": (140, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 match:2.2 ap:2.5"), "762": (130, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5"),
        "762x51": (200, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 match:2.2 ap:2.5"), "357": (110, "fmj light:1.2 shot:1.4 jhp:1.7 hot:1.8 ap:2.5"), "58": (150, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5"), "58x21": (95, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5"), "12": (90, "bird buck:1.35 buck4:1.35 slug:2 flechette:2.9 apslug:3.3"),
        "45": (95, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5"), "46": (100, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5"), "9x39": (150, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5"), "338": (380, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5"), "127": (600, "fmj jhp:1.7 subsonic:1.7 tracer:1.5 ap:2.5")}
PRICES = """
iw4_lower 420 iw4_upper 330 iw4_handle 40 iw4_barrel_short 260 iw4_barrel_rifle 290 iw4_barrel_long 320 iw4_gas_block 45 iw4_handguard_slotted 110 iw4_handguard_quad 140 iw4_handguard_long 170 iw4_tube 50
iw4_stock_adjustable 110 iw4_stock_fixed 90 iw4_stock_precision 220 iw4_stock_skeleton 160 iw4_grip 40 iw4_magazine 100 iw4_magazine_short 75 iw4_drum 280 iw4_brake 70
zk47_receiver 650 zk47_barrel 350 zk47_gas_tube 50 zk47_handguard_wood 60 zk47_handguard_rail 130 zk47_cover 40 zk47_cover_rail 90 zk47_stock_wood 80 zk47_stock_folding 120 zk47_grip 35 zk47_magazine 100 zk47_drum 280 zk47_brake 60
m9c_frame 220 m9c_slide 210 m9c_barrel 110 m9c_magazine 60 m9c_magazine_long 90
r6_frame 320 r6_cylinder 160 r6_cylinder_heavy 200 r6_barrel_short 120 r6_barrel_medium 140 r6_barrel_long 170 r6_grip_wood 50 r6_grip_rubber 40
g12_receiver 900 g12_barrel_short 260 g12_barrel_long 300 g12_pump_wood 60 g12_pump_poly 70 g12_pump_rail 130 g12_tube_standard 90 g12_tube_extended 150 g12_stock_adapter 50 g12_stock_wood 90 g12_stock_poly 100 g12_shell_carrier 80 g12_top_rail 90
m9k_receiver 920 m9k_barrel_short 240 m9k_barrel_long 280 m9k_barrel_silent 480 m9k_handguard_poly 80 m9k_handguard_slotted 110 m9k_handguard_quad 140 m9k_magazine 90 m9k_magazine_short 65 m9k_stock_adapter 50 m9k_stock_folding 110 m9k_stock_pdw 150
ap30_action 1500 ap30_barrel_short 620 ap30_barrel_long 820 ap30_bolt 320 ap30_chassis 700 ap30_chassis_walnut 560 ap30_magazine 150 ap30_magazine_short 110 ap30_stock 260 ap30_stock_adapter 60
iw10_lower 620 iw10_upper 520 iw10_barrel_short 420 iw10_barrel_long 520 iw10_handguard_slotted 160 iw10_handguard_quad 190 iw10_magazine 130 iw10_magazine_short 95
iw60_receiver 2100 iw60_barrel_short 620 iw60_barrel_long 760 iw60_cover 260 iw60_cover_rail 320 iw60_handguard_poly 140 iw60_handguard_rail 190 iw60_box 200 iw60_box_large 340
lm95_receiver 780 lm95_barrel_short 260 lm95_barrel_standard 300 lm95_barrel_long 340 lm95_handguard_poly 80 lm95_handguard_rail 140 lm95_carry_handle 50 lm95_rail_handle 90 lm95_magazine 110 lm95_drum 290
dh2_receiver 720 dh2_rear_sight 50 dh2_top_rail 80 dh2_barrel_short 270 dh2_barrel_standard 300 dh2_handguard_poly 90 dh2_handguard_rail 150 dh2_stock_folding 120 dh2_stock_adapter 60
lm92_frame 240 lm92_slide 230 lm92_barrel 120 lm92_magazine 75
mg51_receiver 2300 mg51_barrel_short 680 mg51_barrel_long 820 mg51_box 230 mg51_box_large 380
sg8_receiver 1400 sg8_handguard_poly 80 sg8_handguard_rail 150 sg8_magazine 90 sg8_drum 320
k9_receiver 800 k9_barrel_short 220 k9_barrel_long 320
reflex_sight 280 linear_comp 140 hand_stop 80 zk47_magazine_long 140 lm92_magazine_long 110
steel_helmet 150 flak_vest 520 bastion_helmet 2200 ballistic_mask 450 gas_mask 200 gunner_rig 650 marksman_rig 650 scout_armored_rig 1000 siege_armored_rig 2700
head_strap 60 nvg_monocular 900 grenade_ir_flare 110 laser_ir 420 pistol_laser_ir 360 weapon_light_ir 220
nvg_quad 4200 thermal_clip 3800 thermal_goggle 4600 thermal_scope 5200 fused_goggles 9000 envg_goggles 11000
flare_gun 450 grenade_parachute_flare 180 grenade_road_flare 70 ir_patch 40 ir_strobe 160 night_clip 2600 rangefinder 1400 thermal_poncho 2200
dh7_lower 850 lm9_receiver 950 longmen_carrier 840 longmen_helmet 960 radio_pack 500
sr338_action 2600 sr338_chassis 900 sr338_magazine 200 ap50_action 3800 ap50_chassis 1100 ap50_magazine 260 vs9_receiver 1600 vs9_barrel 500 vs9_magazine 140 iw7_lower 1100 k46_receiver 1100 k46_magazine 110 m45_frame 380 m45_magazine 80 hmg12_receiver 4500 hmg12_box 450
ear_plugs 30 headset_top 1600
plate_level5_light 1900 side_plates_level5 1200 assault_helmet 2400 juggernaut_vest 4800 juggernaut_trousers 2000 smuggler_rig 900
rear_sight 60 front_sight 60 micro_dot 320 tube_dot 380 holo_sight 450 magnifier 420 prism_scope 600 scope 650 long_scope 1000
laser 300 laser_yellow 320 laser_green 340 laser_cyan 360 laser_blue 360 laser_purple 380 pistol_laser 260 pistol_laser_yellow 280 pistol_laser_green 300 pistol_laser_cyan 320 pistol_laser_blue 320 pistol_laser_purple 340 pistol_light 150 weapon_light 180 pistol_combo 380
compensator 110 flash_hider 90 suppressor 650 suppressor_compact 520 suppressor_shotgun 700 choke_breacher 140 foregrip 90 angled_grip 90 stubby_grip 80 bipod 200 rail_section_short 30 rail_section_long 50
soft_vest 350 assault_vest 900 plate_carrier 700 plate_poly 300 plate_steel 260 plate_ceramic 470 plate_ceramic_heavy 1050 side_plates_steel 180 side_plates_ceramic 320 neck_guard 120 shoulder_pads 140 groin_guard 120 thigh_guards 130 knee_guards 90
bump_helmet 250 ballistic_helmet 800 heavy_helmet 1560 visor 350 face_shield 400 neck_flap 110 ear_protection 220 headlamp 80 night_vision 1700 ballistic_glasses 90 ballistic_goggles 140 magazine_pouch 180 grenade_pouch 150 shell_pouch 150
light_rig 300 shell_rig 450 assault_rig 600 patrol_armored_rig 1300 breacher_armored_rig 1800 sling_bag 150 day_pack 350 assault_pack 700 field_rucksack 1300
balaclava 40 beanie 40 boonie_hat 50 field_cap 40 shemagh 50 combat_boots 120 combat_shirt 100 combat_trousers 100 field_jacket 150 tactical_gloves 70
knife_push 90 knife_combat 130 knife_karambit 160 baton 110 crowbar 100 machete 120 entrenching_shovel 130 tomahawk 170 sledgehammer 220 cleaning_kit 60 armor_repair_kit 140 ammo_box 120 paper_target 30 steel_target 90 gunsmith_workbench 500
grenade_mini 110 grenade_frag 170 grenade_heavy 200 grenade_impact 190 grenade_flash 120
"""
words = PRICES.split()
PRICE = {i: int(n) for i, n in zip(words[::2], words[1::2])}
assert len(PRICE) * 2 == len(words)
PRICE |= {f"grenade_smoke_{c}": 90 for c in "white red orange yellow green blue purple".split()}
for caliber, (base, kinds) in AMMO.items():
    for k in kinds.split():
        name, _, times = k.partition(":"); PRICE[f"box_{caliber}_{name}"] = round(base * float(times or 1) / 5) * 5
# not for sale and not bought: they are kept for good, or come for free. Loose rounds are worth less than a coin.
NEVER = {"secure_pouch", "secure_case", "secure_container", "guide_book"}

# trader -> level -> lines of (how many in stock, names). gun: is a build from Armory's gun_builds.json
STOCK = {
    "peddler": {1: [(2, "beanie field_cap balaclava combat_shirt combat_trousers tactical_gloves"), (1, "combat_boots"), (2, "sling_bag headlamp"), (1, "steel_helmet"), (3, "ear_plugs gun:strap_ear_plugs")], 2: [(2, "boonie_hat shemagh ballistic_glasses knee_guards"), (1, "field_jacket day_pack gas_mask")], 3: [(1, "ballistic_goggles thigh_guards")]},
    "technician": {1: [(3, "rear_sight front_sight"), (1, "weapon_light pistol_light laser pistol_laser"), (3, "rail_section_short rail_section_long"), (1, "head_strap")],
                   2: [(1, "nvg_monocular laser_ir pistol_laser_ir weapon_light_ir"),
                       (3, "rangefinder night_clip thermal_poncho"),
                       (1, "reflex_sight micro_dot tube_dot holo_sight laser_yellow laser_green pistol_laser_yellow pistol_laser_green ear_protection gun:strap_ear_protection magnifier")],
                   3: [(1, "prism_scope scope long_scope laser_cyan laser_blue laser_purple pistol_laser_cyan pistol_laser_blue pistol_laser_purple pistol_combo night_vision headset_top gun:strap_headset_top")],
                   4: [(1, "nvg_quad thermal_clip thermal_goggle thermal_scope fused_goggles envg_goggles")]},
    "pawnbroker": {1: [(1, "knife_push knife_combat baton crowbar machete gun:m9c m9c_frame m9c_slide m9c_barrel")], 2: [(1, "knife_karambit tomahawk entrenching_shovel sledgehammer gun:r6 r6_frame r6_cylinder r6_barrel_short r6_barrel_medium r6_barrel_long r6_grip_wood r6_grip_rubber m9c_magazine_long")],
                   3: [(1, "r6_cylinder_heavy m9k_barrel_silent suppressor_compact suppressor ap30_chassis_walnut")]},
    "quartermaster": {
        1: [(4, "box_9_fmj box_556_fmj box_762_fmj box_12_bird box_12_buck box_357_fmj"), (3, "m9c_magazine iw4_magazine zk47_magazine m9k_magazine iw4_magazine_short m9k_magazine_short"), (2, "cleaning_kit magazine_pouch shell_pouch"), (1, "bump_helmet soft_vest light_rig ammo_box foregrip angled_grip stubby_grip"), (2, "paper_target")],
        2: [(2, "box_9_jhp box_9_subsonic box_9_tracer box_9_hot box_556_jhp box_556_subsonic box_556_tracer box_762_jhp box_762_subsonic box_762_tracer box_357_light box_357_shot box_357_jhp box_357_hot box_12_buck4 box_12_slug box_762x51_fmj"),
            (3, "grenade_smoke_white grenade_smoke_red grenade_smoke_green grenade_flash grenade_mini grenade_ir_flare grenade_parachute_flare grenade_road_flare flare_gun ir_patch ir_strobe"), (1, "gun:iw4_irons gun:zk47 gun:m9k gun:g12"), (2, "iw10_magazine iw10_magazine_short ap30_magazine_short grenade_pouch plate_steel armor_repair_kit"),
            (1, "iw4_barrel_rifle iw4_barrel_long iw4_handguard_quad iw4_handguard_long iw4_stock_fixed iw4_stock_skeleton zk47_handguard_rail zk47_cover_rail zk47_stock_folding m9k_barrel_long m9k_handguard_slotted m9k_handguard_quad m9k_stock_pdw g12_tube_extended g12_barrel_long g12_pump_rail g12_top_rail g12_shell_carrier compensator flash_hider choke_breacher bipod linear_comp hand_stop zk47_magazine_long"),
            (1, "gun:sg8 gun:k9 sg8_magazine sg8_handguard_rail k9_barrel_long"),
            (1, "plate_carrier ballistic_helmet neck_guard shoulder_pads groin_guard neck_flap side_plates_steel assault_rig shell_rig gunner_rig marksman_rig scout_armored_rig flak_vest assault_pack steel_target gunsmith_workbench")],
        3: [(2, "box_9_ap box_556_match box_556_ap box_762_ap box_357_ap box_12_flechette box_12_apslug box_762x51_jhp box_762x51_subsonic box_762x51_tracer box_762x51_match box_762x51_ap"), (3, "grenade_frag grenade_impact grenade_heavy grenade_smoke_blue grenade_smoke_purple"),
            (1, "gun:iw10 gun:ap30 gun:iw60 gun:mg51"), (1, "sg8_drum mg51_box mg51_box_large mg51_barrel_long"), (1, "iw4_drum zk47_drum iw60_box iw60_box_large ap30_magazine iw4_stock_precision suppressor_shotgun iw10_barrel_short iw10_handguard_quad ap30_barrel_short iw60_barrel_short iw60_cover_rail iw60_handguard_rail"),
            (2, "plate_poly plate_ceramic"), (1, "plate_ceramic_heavy side_plates_ceramic assault_vest heavy_helmet visor face_shield patrol_armored_rig breacher_armored_rig siege_armored_rig bastion_helmet ballistic_mask field_rucksack radio_pack")],
        4: [(2, " ".join(f"box_{c}_{k}" for c in ("45", "46", "9x39", "338", "127") for k in ("fmj", "jhp", "subsonic", "tracer", "ap"))), (2, "sr338_magazine ap50_magazine vs9_magazine k46_magazine m45_magazine hmg12_box"),
            (1, "gun:sr338 gun:ap50 gun:vs9 gun:iw7 gun:k46 gun:m45 gun:hmg12 sr338_action sr338_chassis ap50_action ap50_chassis vs9_receiver vs9_barrel iw7_lower k46_receiver m45_frame hmg12_receiver"),
            (1, "plate_level5_light side_plates_level5 assault_helmet juggernaut_vest juggernaut_trousers smuggler_rig")]},
    "collector": {
        1: [(1, "knife_karambit ballistic_glasses flare_gun")],
        2: [(1, "ap30_chassis_walnut suppressor_compact rangefinder nvg_monocular")],
        3: [(1, "iw4_drum zk47_drum sg8_drum mg51_box_large thermal_poncho night_clip")],
        4: [(1, "nvg_quad thermal_scope fused_goggles envg_goggles juggernaut_vest assault_helmet gun:sr338 gun:ap50")],
    },
    # the arms from east Asia, with what they need: the DH-2 takes 5.56 and the IW-4's magazines
    "importer": {
        1: [(4, "box_58x21_fmj box_58_fmj box_556_fmj"), (3, "lm92_magazine lm95_magazine iw4_magazine"), (1, "gun:lm92 lm92_frame lm92_slide lm92_barrel lm95_carry_handle lm95_handguard_poly dh2_rear_sight dh2_handguard_poly")],
        2: [(2, "box_58_jhp box_58_subsonic box_58_tracer box_58x21_jhp box_58x21_subsonic box_58x21_tracer"),
            (1, "lm92_magazine_long gun:lm95 gun:dh2 lm95_receiver lm95_barrel_standard lm95_barrel_short dh2_receiver dh2_barrel_standard dh2_barrel_short dh2_stock_folding")],
        3: [(2, "box_58_ap box_58x21_ap box_556_ap"), (1, "lm95_barrel_long lm95_handguard_rail lm95_rail_handle lm95_drum dh2_top_rail dh2_handguard_rail dh2_stock_adapter"), (1, "gun:dh7 gun:lm9 dh7_lower lm9_receiver longmen_carrier longmen_helmet")]}}
# what a trader pays for gear, as a part of its price
PAYS = {"peddler": .25, "technician": .4, "pawnbroker": .4, "quartermaster": .4, "importer": .4}
