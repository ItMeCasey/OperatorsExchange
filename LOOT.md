# Operator's Exchange: loot, money and selling

Values come from `scripts/art/stats.py`. Chosen by Casey on 2026-12-24: money is paper notes and coins, prices drift, loot is mostly for selling, some of it can be bartered, and a few pieces can be collected. Every number is a first proposal.

## Money

Money is an item. It is found, carried, spent and lost like anything else. Its name is Drak (plural Draks, symbol Đ).

| Item | Worth | Stack | Weight |
|---|---|---|---|
| Drak Coin | 1 | 64 | 0.005 kg |
| Drak Note | 10 | 64 | 0.001 kg |
| Banded Notes | 100 | 64 | 0.02 kg |
| Bundle of Notes | 1000 | 16 | 0.2 kg |

Ten coins are a note, ten notes a band, ten bands a bundle, and back again. A trader takes any mix and gives change.

## Selling

Every item has one value. Each trader pays a part of it, all of it only for the kind they want.

| Trader | Household | Electronics | Valuables | Military | Collection | |
|---|---|---|---|---|---|---|
| Peddler | 100% | 50% | 45% | 35% | 30% | Takes anything, pays well for everyday things only. |
| Technician | 35% | 100% | 40% | 50% | 30% | Wants anything with a circuit in it. |
| Pawnbroker | 40% | 50% | 100% | 40% | 75% | Weighs metal and stones, and knows a little about art. |
| Quartermaster | 30% | 55% | 40% | 100% | 30% | Buys back what the army lost, and asks no questions. |
| Collector | - | - | 85% | - | 100% | Buys only what is rare and beautiful. |

### Prices drift

Every one that is sold lowers what this trader pays for that item. Prices are kept for each player, so one player cannot spoil them for the rest.

| Rarity | Each sale lowers it by | How often it turns up beside the others |
|---|---|---|
| common | 2% | 60 |
| uncommon | 4% | 26 |
| rare | 8% | 9 |
| epic | 12% | 2 |

It never falls below 50% and climbs 5% every real hour, also while nobody is online: from the lowest price it is back in 10 hours.

Six lost wallets in a row bring 18, 18, 17, 17, 17, 16. Six laptops bring 380, 350, 319, 289, 258, 228.

## Barter

The same traders swap some loot for gear, without money.

| Trader | Give | Loot value | Get |
|---|---|---|---|
| Peddler | 3 x Pack of Cigarettes | 60 | 4 x Field Bandage (`oi:bandage`) |
| Peddler | 4 x Box of Matches, 4 x Batteries | 52 | Headlamp (`oa:headlamp`) |
| Peddler | 2 x Teddy Bear, 2 x Toy Car | 98 | 2 x Field Ration (`oi:field_ration`) |
| Peddler | 2 x Steel Lighter, 1 x Bottle of Perfume | 150 | Splint Kit (`oi:splint_kit`) |
| Technician | 3 x Memory Stick, 4 x Batteries | 201 | Beacon Green Laser (`oa:laser_green`) |
| Technician | 2 x Smartphone, 1 x Memory Module | 310 | ClearLine Holographic Sight (`oa:holo_sight`) |
| Technician | 1 x Photo Camera, 2 x Pocket Calculator | 272 | ClearLine Flip Magnifier (`oa:magnifier`) |
| Technician | 1 x Graphics Card, 1 x Processor | 1130 | Night Vision Goggles (`oa:night_vision`) |
| Pawnbroker | 2 x Gold Ring | 260 | 2 x Morphine Pen (`oi:morphine_pen`) |
| Pawnbroker | 3 x Wristwatch | 420 | ClearLine 1-6x Scope (`oa:scope`) |
| Pawnbroker | 1 x Silver Bar, 1 x Gold Chain | 670 | ClearLine 4-16x Scope (`oa:long_scope`) |
| Quartermaster | 5 x Dog Tags | 120 | Magazine Pouch (`oa:magazine_pouch`) |
| Quartermaster | 4 x Unit Patch, 4 x Soldier's ID Card | 140 | 2 x MagCore IW-4 30-Round Magazine (`oa:iw4_magazine`) |
| Quartermaster | 2 x Service Medal, 1 x Code Book | 360 | HushTech Suppressor (`oa:suppressor`) |
| Quartermaster | 2 x Marked Map, 1 x Aerial Photos | 350 | 3 x Frag Grenade (`oa:grenade_frag`) |
| Quartermaster | 1 x Sealed Orders, 1 x Security Key Card | 630 | 2 x Ceramic Plate (`oa:plate_ceramic`) |
| Quartermaster | 2 x Encrypted Drive | 1040 | Heavy Helmet (`oa:heavy_helmet`) |
| Quartermaster | 1 x Sealed Case | 1400 | 2 x Heavy Ceramic Plate (`oa:plate_ceramic_heavy`) |

## Goods of the game

Prices are for the whole stack. Traders never buy these. Operator's Armory's gear is in `scripts/art/gear.py`.

| Trader | Level | Sold | Goods |
|---|---|---|---|
| Peddler | 1 | always | 8 x Bread 40, 16 x Torch 30, 8 x Cooked Beef 90, White Bed 60, 16 x Ladder 40 |
| Peddler | 2 | always | 8 x Golden Carrot 160, Bucket 80, Fishing Rod 60, Oak Boat 50 |
| Peddler | 3 | always | Saddle 400, Name Tag 350, Cake 120 |
| Peddler | 1 | without Armory | Leather Helmet 60, Leather Chestplate 100, Leather Leggings 90, Leather Boots 50, 4 x Leather 60 |
| Peddler | 2 | without Armory | 8 x String 50, 8 x White Wool 80 |
| Peddler | 3 | without Armory | 4 x Slime Ball 120 |
| Technician | 1 | always | 4 x Lantern 60, Compass 90, Clock 120, 16 x Rail 160 |
| Technician | 2 | always | 4 x Redstone Lamp 140, Hopper 180, 8 x Powered Rail 320, Spyglass 200 |
| Technician | 3 | always | 2 x Daylight Detector 160, Sculk Sensor 500, Ender Chest 1,200 |
| Technician | 1 | without Armory | 16 x Redstone 80, 8 x Copper Ingot 90, Iron Pickaxe 180 |
| Technician | 2 | without Armory | 8 x Iron Ingot 240, 8 x Quartz 120, 8 x Glowstone Dust 120 |
| Technician | 3 | without Armory | 4 x Obsidian 240, Diamond Pickaxe 1,900 |
| Pawnbroker | 1 | always | 2 x Painting 50, 4 x Item Frame 60, 2 x Flower Pot 20 |
| Pawnbroker | 2 | always | Jukebox 350, 8 x Experience Bottle 480, Golden Apple 450 |
| Pawnbroker | 3 | always | Totem of Undying 5,000 |
| Pawnbroker | 1 | without Armory | Stone Sword 30, Iron Sword 170, Iron Axe 200 |
| Pawnbroker | 2 | without Armory | 4 x Gold Ingot 240, 8 x Amethyst Shard 120 |
| Pawnbroker | 3 | without Armory | Diamond 600, 4 x Ender Pearl 400, Diamond Sword 1,500 |
| Quartermaster | 1 | always | 8 x Baked Potato 60, Campfire 40, Flint And Steel 60 |
| Quartermaster | 2 | always | Shield 180, 8 x Firework Rocket 160 |
| Quartermaster | 3 | always | Recovery Compass 1,500 |
| Quartermaster | 1 | without Armory | Bow 120, 16 x Arrow 60, Chainmail Helmet 180, Chainmail Chestplate 300, Chainmail Leggings 260, Chainmail Boots 150 |
| Quartermaster | 2 | without Armory | Crossbow 220, 8 x Spectral Arrow 120, Iron Helmet 280, Iron Chestplate 450, Iron Leggings 400, Iron Boots 230, 8 x Gunpowder 160 |
| Quartermaster | 3 | without Armory | Diamond Helmet 3,000, Diamond Chestplate 4,800, Diamond Leggings 4,200, Diamond Boots 2,400, 4 x Tnt 400 |
| Collector | 1 | always | Music Disc Cat 500, Music Disc Strad 700, 2 x Sponge 600 |
| Collector | 2 | always | Music Disc Pigstep 1,500, Heart of the Sea 2,800 |
| Collector | 3 | always | Dragon Head 6,000, Elytra 16,000 |
| Collector | 3 | without Armory | Netherite Scrap 3,500 |

## Free kits

One from each trader every 4 real hours. The first thing in each is always there.

| Trader | With Operator's Armory | Without it |
|---|---|---|
| Peddler | Knife Push or Knife Combat or Crowbar; 80%: 4 to 8 Bread; 60%: Sling Bag; 70%: 2 of Beanie or Field Cap or Balaclava or Combat Shirt or Combat Trousers or Combat Boots or Tactical Gloves; 25%: Headlamp | Stone Sword or Stone Axe; 85%: 4 to 8 Bread; 60%: 8 to 16 Torch; 50%: 2 of Leather Helmet or Leather Chestplate or Leather Leggings or Leather Boots |
| Technician | M9C worn 70% with 8 rounds or Baton; 60%: 8 to 20 Round 9 Fmj; 30%: M9C Magazine; 40%: Headlamp or Pistol Light; 50%: 2 to 5 Bread | Stone Sword or Stone Axe; 60%: Stone Pickaxe; 70%: 2 to 5 Bread; 50%: 1 to 2 Lantern; 30%: Flint And Steel |
| Pawnbroker | M9C worn 80% with 8 rounds or R6 worn 75% with 5 rounds or Machete or Crowbar; 50%: 8 to 16 Round 9 Fmj or 5 to 10 Round 357 Fmj; 30%: Combat Boots | Stone Sword or Iron Sword; 50%: Leather Chestplate; 60%: 3 to 6 Baked Potato |
| Quartermaster | M9C worn 60% with 12 rounds or M9K worn 80% with 15 rounds or G12 worn 80% with 4 rounds or Knife Combat; 70%: 15 to 30 Round 9 Fmj or 4 to 10 Round 12 Buck; 45%: Soft Vest; 35%: Bump Helmet; 35%: Light Rig or Magazine Pouch | Stone Sword; 50%: Bow; 70%: 8 to 16 Arrow; 30%: Shield; 40%: Chainmail Helmet or Chainmail Boots; 70%: 3 to 6 Baked Potato |
| Collector | Knife Karambit or Tomahawk; 50%: 3 to 6 Golden Carrot; 40%: Ballistic Glasses or Shemagh | Iron Sword; 50%: 3 to 6 Golden Carrot; 40%: Leather Boots |

## Collector's Shelf

The eight pieces of the collection can stand on a shelf in the hideout. The first of each counts. A piece that is taken down and sold takes its bonus along. It is lit once all eight stand on it. `shelf.json` has the place and size of each.

| Pieces | What it does |
|---|---|
| 2 | Every trader pays 2% more. |
| 4 | Every trader pays 4% more. |
| 6 | Prices recover half again as fast. |
| 8 | Every trader pays 8% more, and the shelf is lit. |

## Where it is found

| Place | An average find is worth | Best find |
|---|---|---|
| Shop | 31 | Gold Chain |
| Outdoors | 36 | Star Stone |
| House | 37 | Gold Chain |
| Checkpoint | 37 | Service Medal |
| Crash Site | 43 | Star Stone |
| Barracks | 44 | Service Medal |
| Office | 45 | Laptop |
| Industrial | 47 | Tin Robot |
| Bank | 103 | Crystal Skull |
| Bunker | 143 | Crystal Skull |
| Server Room | 161 | Graphics Card |
| Manor | 184 | Crystal Skull |

## What can be searched

Nothing is drawn until somebody opens it. Each has things of its own kind, some of what fits the place it stands in, sometimes money, and gear of Operator's Armory when that is installed. The last two columns are the average of 300 in a house, without Armory's gear.

| | | Slots | Own things | From the place | Money | Armory gear | Worth | Empty |
|---|---|---|---|---|---|---|---|---|
| Toolbox | block | 9 | 1 to 3 | 0 to 1 | 10% | 0 to 2 | 109 | 0% |
| Supply Crate | block | 18 | 2 to 4 | 0 to 2 | 5% | 1 to 3 | 96 | 0% |
| Weapon Crate | block | 18 | 1 to 2 | 0 to 1 | 0% | 2 to 4 | 133 | 0% |
| Ammo Can | block | 9 | 0 to 1 | 0 | 0% | 2 to 5 | 12 | 47% |
| Medical Case | block | 9 | 1 to 3 | 0 to 1 | 5% | 0 | 85 | 0% |
| Safe | block | 9 | 1 to 2 | 0 to 1 | 100% | 0 to 1 | 495 | 0% |
| Duffel Bag | block | 18 | 1 to 3 | 1 to 2 | 25% | 0 to 2 | 133 | 0% |
| Suitcase | block | 18 | 2 to 4 | 0 to 1 | 20% | 0 to 1 | 142 | 0% |
| Briefcase | block | 9 | 1 to 3 | 0 to 1 | 40% | 0 | 198 | 0% |
| Cash Register | block | 9 | 0 to 1 | 0 | 100% | 0 | 59 | 0% |
| Jacket | block | 4 | 0 to 2 | 0 | 45% | 0 to 1 | 47 | 17% |
| Buried Stash | block | 18 | 1 to 3 | 1 to 3 | 40% | 1 to 3 | 218 | 0% |
| Filing Cabinet | furniture | 9 | 0 to 2 | 0 to 1 | 5% | 0 | 68 | 12% |
| Locker | furniture | 9 | 1 to 2 | 0 to 1 | 20% | 0 to 2 | 67 | 0% |
| Drawers | furniture | 9 | 0 to 2 | 0 to 2 | 15% | 0 to 1 | 82 | 8% |
| Wardrobe | furniture | 18 | 1 to 3 | 0 to 1 | 10% | 0 to 2 | 115 | 0% |
| Fridge | furniture | 9 | 0 to 2 | 0 | 2% | 0 | 10 | 31% |
| Electrical Cabinet | furniture | 9 | 1 to 2 | 0 | 0% | 0 to 1 | 111 | 0% |
| Trash | furniture | 9 | 0 to 2 | 0 to 1 | 10% | 0 | 33 | 13% |
| Trunk | furniture | 18 | 1 to 3 | 0 to 2 | 20% | 0 to 2 | 113 | 0% |

About one in eight weapon crates has a whole gun in it, worn by a third to three quarters. A search takes 0.6 seconds for a common thing or money, 1 for uncommon, 1.2 for gear, 1.6 for rare and 2.4 for epic.

What lies on floors and tables is one find of the place, or in one of six cases money.

## Items

### Household

| Item | Value | Rarity | Weight | Stack | Found in |
|---|---|---|---|---|---|
| Box of Matches | 4 | common | 0.02 kg | 16 | house, shop, industrial, outdoors |
| Coffee Mug | 6 | common | 0.3 kg | 8 | house, shop, industrial |
| Deck of Cards | 8 | common | 0.1 kg | 16 | house, shop |
| Batteries | 9 | common | 0.05 kg | 16 | house, shop, office, industrial, outdoors |
| Toothpaste | 7 | common | 0.1 kg | 16 | house, shop |
| Toilet Paper | 10 | common | 0.2 kg | 16 | house, shop |
| Paperback Novel | 8 | common | 0.2 kg | 8 | house, office |
| Rubber Duck | 12 | common | 0.1 kg | 8 | house, shop |
| Lost Wallet | 18 | common | 0.1 kg | 8 | house, office, bank, outdoors |
| Toy Car | 14 | common | 0.1 kg | 8 | house, shop, outdoors |
| Pack of Cigarettes | 20 | common | 0.02 kg | 16 | house, shop, barracks, industrial, outdoors |
| Sunglasses | 32 | uncommon | 0.05 kg | 8 | house, shop, outdoors |
| Alarm Clock | 28 | uncommon | 0.4 kg | 4 | house, shop |
| Teddy Bear | 35 | uncommon | 0.4 kg | 4 | house, shop |
| Umbrella | 25 | uncommon | 0.5 kg | 2 | house, shop, outdoors |
| Snow Globe | 48 | uncommon | 0.6 kg | 4 | house, shop |
| Bottle of Perfume | 60 | uncommon | 0.2 kg | 8 | house, shop |
| Steel Lighter | 45 | uncommon | 0.06 kg | 8 | house, shop, barracks, industrial |

### Electronics

| Item | Value | Rarity | Weight | Stack | Found in |
|---|---|---|---|---|---|
| Pocket Calculator | 16 | common | 0.1 kg | 8 | office, bank |
| Flip Phone | 30 | common | 0.1 kg | 8 | office, house, industrial, outdoors |
| Earphones | 22 | common | 0.05 kg | 8 | office, house |
| Memory Stick | 55 | uncommon | 0.01 kg | 16 | office, server room |
| Cassette Player | 50 | uncommon | 0.3 kg | 4 | house, industrial |
| Portable Speaker | 65 | uncommon | 0.7 kg | 2 | house, industrial |
| Memory Module | 90 | uncommon | 0.03 kg | 8 | office, server room, industrial |
| Smartphone | 110 | uncommon | 0.2 kg | 4 | office, house |
| Hard Drive | 120 | uncommon | 0.5 kg | 4 | office, server room, industrial |
| Game Handheld | 190 | rare | 0.3 kg | 2 | house |
| Photo Camera | 240 | rare | 0.8 kg | 1 | office, house, outdoors |
| Processor | 280 | rare | 0.03 kg | 8 | server room, industrial |
| Laptop | 380 | rare | 1.8 kg | 1 | office |
| Graphics Card | 850 | epic | 1.2 kg | 1 | server room, industrial |

### Valuables

| Item | Value | Rarity | Weight | Stack | Found in |
|---|---|---|---|---|---|
| Old Silver Coin | 26 | common | 0.02 kg | 16 | house, shop, manor, bank, industrial, outdoors |
| Silver Spoons | 75 | uncommon | 0.2 kg | 8 | house, manor |
| Gold Ring | 130 | uncommon | 0.01 kg | 8 | house, shop, manor, outdoors |
| Silver Candlestick | 120 | uncommon | 0.8 kg | 2 | manor |
| Wristwatch | 140 | uncommon | 0.1 kg | 4 | house, shop, manor |
| Pearl Necklace | 260 | rare | 0.05 kg | 4 | house, shop, manor |
| Gold Chain | 320 | rare | 0.08 kg | 4 | house, shop, manor |
| Porcelain Vase | 300 | rare | 1.4 kg | 1 | manor |
| Music Box | 270 | rare | 0.6 kg | 1 | house, manor |
| Silver Bar | 350 | rare | 1 kg | 4 | bank, manor |
| Small Oil Painting | 480 | rare | 1.6 kg | 1 | manor |
| Cut Gemstone | 900 | epic | 0.01 kg | 4 | bank, manor |
| Gold Watch | 1100 | epic | 0.15 kg | 1 | bank, manor |
| Gold Bar | 1800 | epic | 1 kg | 4 | bank |

### Military

| Item | Value | Rarity | Weight | Stack | Found in |
|---|---|---|---|---|---|
| Unit Patch | 15 | common | 0.02 kg | 16 | barracks, checkpoint, crash site, outdoors |
| Dog Tags | 24 | common | 0.02 kg | 16 | barracks, checkpoint, bunker, crash site, industrial, outdoors |
| Soldier's ID Card | 20 | common | 0.01 kg | 16 | barracks, checkpoint, bunker, crash site, industrial, outdoors |
| Marked Map | 70 | uncommon | 0.05 kg | 4 | barracks, checkpoint, industrial, outdoors |
| Code Book | 110 | uncommon | 0.2 kg | 4 | barracks, bunker |
| Service Medal | 125 | uncommon | 0.05 kg | 8 | barracks, checkpoint |
| Film Canister | 95 | uncommon | 0.05 kg | 8 | barracks, bunker, crash site, industrial, outdoors |
| Aerial Photos | 210 | rare | 0.1 kg | 4 | bunker, outdoors |
| Sealed Orders | 290 | rare | 0.2 kg | 4 | bunker |
| Security Key Card | 340 | rare | 0.01 kg | 4 | bunker |
| Encrypted Drive | 520 | rare | 0.2 kg | 2 | bunker, server room, industrial |
| Flight Recorder | 950 | epic | 4.5 kg | 1 | crash site, bunker, outdoors |
| Sealed Case | 1400 | epic | 3 kg | 1 | bunker |

### Collection

| Item | Value | Rarity | Weight | Stack | Found in |
|---|---|---|---|---|---|
| Golden Duck | 2200 | epic | 0.9 kg | 1 | manor, bank, bunker |
| Tin Robot | 1300 | epic | 0.7 kg | 1 | manor, bank, bunker, industrial |
| Ivory Chess King | 1200 | epic | 0.3 kg | 1 | manor, bank, bunker |
| Ship in a Bottle | 1500 | epic | 0.8 kg | 1 | manor, bank, bunker |
| Brass Globe | 1700 | epic | 2.2 kg | 1 | manor, bank, bunker |
| Crystal Skull | 2500 | epic | 1.9 kg | 1 | manor, bank, bunker |
| Toy Locomotive | 1600 | epic | 1.1 kg | 1 | manor, bank, bunker |
| Star Stone | 2000 | epic | 1.4 kg | 1 | crash site, outdoors |
