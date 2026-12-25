# Scripting

Both ModJS and KubeJS are optional. ModJS startup and server scripts get the global `OperatorsExchange`. With KubeJS installed the mod writes
`kubejs/startup_scripts/oe.js` once, which puts the same object in `global.OperatorsExchange`. There is no KubeJS build for 26.3 yet, so that
half is compiled and unit tested only.

## Events

`OperatorsExchange.on(name, function (e) { ... })`, with `e.name()`, `e.player()`, `e.trader()`, `e.item()`, `e.count()` and `e.money()`.

| Name | When | trader | item, count | money |
|---|---|---|---|---|
| `sell` | a lot was sold | trader id | what was sold | paid to the player |
| `buy` | something was bought | trader id | what was bought | price |
| `swap` | something was swapped | trader id | what was received | 0 |
| `kit` | a free kit was ordered | trader id | count: stacks | 0 |
| `level_up` | a trader's level rose | trader id | | the new level |
| `delivery` | an order is all in its crate | | count: stacks | 0 |
| `open` | a container was searched for the first time | kind of container | count: things in it | 0 |
| `found` | a thing came to light in a search | kind of container | what was found | 0 |
| `pickup` | a thing lying in the world was taken | | what was taken | 0 |

## Reads

`traders()`, `goods(trader)`, `swaps(trader)`, `value(item)`, `account(player, trader)`, `money(player)`, `radioWorks()`.

## Changes

ModJS drops a script's listeners and changes when that kind of script is loaded again. A KubeJS server script starts with
`global.OperatorsExchange.clear()`, or its listeners stack on every `/reload`.

```js
OperatorsExchange.addGood('oe:peddler', 'melon', 'minecraft:melon', 4, 20, 1, 2)   // trader, id, item, count, price, level, stock
OperatorsExchange.addSwap('oe:peddler', 'melons', {'oe:matches': 2}, 'minecraft:melon', 1, 1, 1)
OperatorsExchange.setValue('minecraft:melon', 'household', 3, 'common')
OperatorsExchange.remove('oe:peddler', 'apple')
OperatorsExchange.data('trader', 'mypack:smuggler', '{ ... }')   // value, trader, goods, swap or market, as in a data pack
```

A good or swap a script adds under an id the trader already has replaces it.

## Data packs

Everything above is also plain data under `data/<namespace>/oe/`, and loot is ordinary loot tables under `data/oe/loot_table/`.
