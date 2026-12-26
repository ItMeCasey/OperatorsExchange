# Operator's Exchange

Loot to find, money to carry, and five traders to sell to, swap with and buy gear from.

- Mod id: `oe`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

Loot, money and five traders to sell it to, swap it with and buy gear from.

## What it does
Players find loot in the world, sell it for Draks, swap some of it for gear, and spend the Draks with five traders who get better the more they are dealt with. It is the economy of the extraction shooter pack beside Operator's Armory and Operator's Theater, and also works in a normal survival world.

The one thing it must do well: finding something always feels worth carrying home, and nothing can be made out of nothing.

Mod id `oe`, repository `OperatorsExchange`, public, MIT. Loot is not a mod of its own; it is part of this one.

## Content
- **67 loot items** in five kinds: household, electronics, valuables, military and collection. Values, rarity, weight and places are in `LOOT.md`.
- **Money, called Draks (symbol Đ):** coin (1), note (10), band (100), bundle (1,000). Items that are found, carried and lost like anything else. Ten of one become one of the next by using them in the hand (a crafting grid has only nine places); one becomes ten in the grid, or in the hand while sneaking. Traders take any mix and give change.
- **Trader Radio** block, on and off.
- **Delivery Crate**, closed, open and empty. It comes with an order and cannot be crafted.
- **Collector's Shelf**, 2 x 2 blocks, with a place for each of the eight collection pieces.
- **Railway Telephone**, for the hideout only. The model is made (in `Loot-Assets`) and comes in with the hideout of Operator's Theater.
- **Trading screen:** the five traders with drawn portraits, level and standing on the left, stock and swaps in the middle, own things on the right, money and the total at the bottom.
- **Five traders:** Peddler, Technician, Pawnbroker, Quartermaster, Collector. Each pays full value only for the kind they want.

## How it plays
**Reaching the traders**
- The radio is crafted from iron, copper, redstone, a note block and glass. Used, it opens the trading screen.
- A server setting: automatic, always on, always off. Automatic is on until Operator's Theater has a hideout and says that it is turned on; then the telephone there takes over. While off it cannot be crafted, is not in the recipe book and does not open.
- In Theater's hideout the telephone opens the same screen in the hideout, and orders are in the crate there at once.

**Orders**
- What is bought or swapped by radio arrives 5 minutes later (a setting) in a crate beside that radio. Never in the inventory, never at once.
- Only the buyer can open the crate. Nobody can break it, explosions and pistons do nothing, and it is gone once empty. More orders to the same radio go into the same crate.
- If the radio is gone or no place beside it is free, the order waits for the buyer's next radio. Time is the world's own: it passes while the buyer is offline and while the chunk is not loaded, but not while the server is off or pauses because nobody is on it.

**Never in a raid**
- In a raid nobody can buy, sell, swap or collect. The server checks at every trade, not only when the screen opens. Operator's Theater says who is in a raid; a dimension tag does the same for other mods' maps.

**Selling**
- Only from the inventory. Each trader pays a part of an item's value by kind. Every sale lowers that player's price for that item with that trader: 2% common, 4% uncommon, 8% rare, 12% epic, never below half, back up 5% every real hour.
- Gear brings 25% to 40% of its price, less if worn, and its price falls faster: 10% for every one sold, down to a tenth. Rounds in a gun or magazine are paid for like rounds in a box. Casey kept these shares on 2026-12-25, knowing that gear made of mined iron brings Draks.

**Buying**
- Traders always sell some goods of the game itself: food, light, tools, rails, records and rare finds, each trader their own kind at three levels. Without Operator's Armory they also sell weapons, armor and materials of the game. They never buy any of it.
- Traders sell nearly everything of the mods that are installed: Operator's Armory now, Operator's Infirmary and hideout parts once they exist. Swaps for things of a mod that is not there are hidden.
- What Armory makes its gear of is not sold while Armory is there, so nothing they buy can be made of bought goods. A test follows every recipe to prove it.
- Prices: plain box of rounds 80 to 200, special 200 to 500, grenades 90 to 200, small parts 60 to 300, sights and suppressors 300 to 1,000, handguns 500 to 900, submachine gun, shotgun and rifles 1,400 to 2,800, long rifle and machine gun 3,500 to 5,000, armor 250 to 1,600, rigs and packs 150 to 1,800, night vision 1,700.
- Secure containers, the collection and loot are never for sale.
- Each player has their own stock. It refills completely every 4 real hours.

**Levels**
- Standing with each trader grows by the Draks bought or sold there and by the value of loot swapped. Level 2 at 4,000, level 3 at 20,000. It never falls, also not on death.
- Each level opens more stock. Swaps with loot worth under 200 need level 1, under 600 level 2, the rest level 3.
- The Collector answers once the player is level 2 with the Pawnbroker, or, when Theater's hideout is on, once the Signal Room is at tier 2.

**Free kits**
- Every trader who answers gives each player a free kit every 4 real hours (a setting; 0 turns kits off). It is the way back in for who lost everything. It comes in the crate like an order, and counts for no standing.
- It is of the lowest tier and not always complete, drawn from a loot table that suits the trader. There is always a weapon in it, if only a knife. A gun in a kit is worn and has a few rounds in it. Without Operator's Armory it holds things of the game: a stone sword, bread, leather armor.
- No trader buys or swaps what came in a kit, also not the parts of a gun that was taken apart. Melee weapons of Armory from a kit do not wear out, because mending two of them would make one without the mark. The gaps left bring a few Draks: loose rounds from a kit put into a bought magazine, and the little that an anvil adds when a kit weapon mends a bought one.

**Finding loot in a normal world**
- 1 to 3 pieces, or a little money, in the chests of villages, mineshafts, strongholds, ships, mansions, bastions, cities and so on; the better the building the rarer. Pillagers and other illagers sometimes drop some. No other monsters. A setting turns it off.

**Containers in raids**
- Twelve that stand on their own: toolbox, supply crate, weapon crate, ammo can, medical case, safe, duffel bag, suitcase, briefcase, cash register, jacket on a hook and buried stash. Shut and open; they stay open once searched. Eight kinds of furniture on Operator's Theater's maps can be searched too: filing cabinets, lockers, drawers, wardrobes, fridges, electrical cabinets, trash and car trunks. Only those Theater drew for this raid open. Where Operator's Armory has locked the inventory, a search is shown on its gear screen, beside what the player wears.
- In a Raid world of Operator's Theater nothing of vanilla's is sold or in a kit, and vanilla chests and illagers carry no loot. Until the Safehouse's telephone exists each player is given a radio once. Every other world is as without Theater.
- A sixth trader, Lin Wen, is there only with Operator's Armory and sells the arms from east Asia (LM-95, DH-2, LM-92, their parts, magazines and rounds). Lin ran the freight office at the Varga rail depot for an import firm, stayed when the line closed, and sells what is still in bonded storage. The new ammunition also turns up in searched containers.
- Operator's Theater's skills change prices (cheaper to buy, better paid), never so far that something bought sells for more than it cost, and its statistics are told of money earned and spent.
- Traders have four levels. A level also takes a task (`level_needs` in the trader's data). Tasks are Exchange's own, in `scripts/tasks.json`: open ones are on the trade screen, where they are handed in; no quest mod is used. They need Armory and Theater. A task can give items, one of a choice, Draks, standing, XP and Theater skill experience, can come again after `repeat_hours`, and can ask for kills with particular weapons. Each trader also has a daily and a weekly pool (`rotation`): a player gets 2 and 1 of them, anew at the server's local midnight and each Monday. With a Theater that has insurance, the Peddler sells it for a tenth of an item's value and hands returned gear over. `/oe standing add` gives standing. In a raid what is found in containers and lying around carries Theater's found-in-raid mark.
- Used, a container opens at once, but what is in it is hidden and comes to light one after another, the rarer the slower. It goes on only while somebody has it open, more people are not faster, and what was found stays there for everybody. It can be heard. A setting scales the time, 0 is at once.
- The contents fit the kind and the place, with Operator's Armory's gear by kind: gun parts and sometimes a worn gun in weapon crates, rounds and magazines in ammo cans, rigs and armor in supply crates. Medical cases hold military and household things until Operator's Infirmary exists. Only things come out; nothing goes in.
- Loose loot lies on floors and tables as a model at its real size, does not move or vanish, and is taken by using it.
- Trading stays closed in raids; containers work there.
- For map makers the containers are in the creative tab. Used with empty hands while sneaking, by an operator in creative mode, a small screen sets which place it counts as and after how many minutes it is filled again. They are not part of normal world generation, and no player can break them.

**The shelf**
- The first of each piece counts for its owner: every trader pays 2%, 4%, 4% and 8% more with 2, 4, 6 and 8 pieces, prices recover half again as fast from 6, and it is lit with all 8. A piece taken down takes its bonus along. While pieces are on it, only the owner can take them or break the shelf, and explosions do nothing to it.

**Data:** items, values, traders, stock, prices, levels, swaps and loot places are datapack JSON. A server can scale all prices with one setting.

## First iteration
The full trading loop on NeoForge 26.3: all loot and money, radio, crate, trading screen with portraits, selling with drift, buying and stock, levels, swaps, shelf, chest loot and illager drops, the raid check, and Operator's Armory's gear when it is installed. Then the loot containers and loose loot for raids. A price for every piece of Armory gear, with a test that nothing bought, swapped or made from bought things can be sold at a profit. Unit tests and a headless self test, including a try at every kind of trade in a raid.

## Later
- Recipe viewers and scripting (before the first release, after Casey has played).
- The telephone and stock for the hideout, once Theater has it, and the stock of Operator's Infirmary (`oi`), once it exists.
- The hideout's places for parts (workshop, garage, rail yard, construction, power station, clinic, farm) added to this mod's list of places.
- Setting loot down in the world as 3D models, once Operator's Armory can do it. Sizes and positions for every item are ready.
- Theater's van extract paid in Draks, and this mod's items in Theater's loot tables. Both are changes in Theater.
- Sounds, picked by Casey. 26.4 and other loaders together with Armory and Theater.

## Dependencies
- Required: Barely Core.
- Optional: Operator's Armory, Operator's Theater, and later Operator's Infirmary.
- Optional: BEI, JEI, REI, EMI, SMWTI, Jade, ModJS, KubeJS.
- No Arc Effects, no Kitted.

## Look
- Loot and money: the bright, detailed models made in `Loot-Assets`. Blocks in the aged colors of the hideout: dark green steel, worn brass, walnut.
- Five drawn pixel portraits in the same muted colors.
- The screen uses Barely Core's screens and glyphs. Names and numbers only, no hint texts.

## Compatibility (required for the first release)
- BEI, JEI, REI, EMI: what each trader buys, sells and swaps, money crafting, where loot is found.
- SMWTI or Jade: whose crate it is and when an order lands, pieces on the shelf.
- ModJS first: prices, stock and swaps, events for buying, selling, swapping, levels and deliveries. Then a KubeJS bridge. All of it is datapack JSON as well.
- The mod runs the same without any of them, and a test proves it.

## Questions asked
- Q: Public or private repository? A: Public.
- Q: Name? A: Operator's Exchange.
- Q: Should loot be its own mod? A: No, part of the traders mod.
- Q: Which Minecraft version? A: 26.3 only for now.
- Q: What does it build on? A: Nothing more than Barely Core.
- Q: Guide book? A: No.
- Q: How do players reach the traders? A: Hideout only, plus an optional radio for people not playing Theater.
- Q: Can the radio be used in a raid? A: No, and never an instant delivery there.
- Q: What do traders sell for money? A: Nearly everything.
- Q: What do they sell when no other mod is installed? A: Goods of the game (2026-12-25; before that, nothing).
- Q: How does who lost everything get back in? A: Every trader gives a free kit, "lowest tier and not always everything you need" (2026-12-25).
- Q: Is the hideout a mod of its own? A: No, it is part of Operator's Theater (2026-12-25).
- Q: Do traders get better? A: Three levels.
- Q: Stock? A: Limited for each player, refills.
- Q: Pace? A: Level 2 at 4,000, level 3 at 20,000, refill every 4 real hours.
- Q: Prices? A: As proposed, a plain rifle around 1,400.
- Q: Money? A: Paper notes and coins as items.
- Q: Do prices change? A: They drift down as more of one item is sold.
- Q: Where is loot found without Theater? A: Chests and human mobs.
- Q: Radio recipe? A: Iron and redstone, first days.
- Q: How long does an order take? A: 5 minutes.
- Q: Who can open the crate? A: Only the buyer.
- Q: How do traders look? A: Pixel portraits.
- Q: First version? A: The full trading loop.
- Q: Which mod has the loot containers? A: This one (2026-12-25).
- Q: How does searching work? A: Item by item.
- Q: What is in them? A: Loot, and Operator's Armory's gear by kind.
- Q: How does loose loot look? A: The 3D model lying there.
- Q: Containers outside of raids? A: Creative blocks for map makers.

## Compatibility (required for the first release)

- [ ] BEI, JEI, REI, EMI (whatever this Minecraft version and loader has), or "adds no items, blocks, fluids or recipes"
- [ ] SMWTI or Jade, or "adds no blocks or entities"
- [ ] ModJS global, then the KubeJS bridge and datapack JSON
