# Формат пользовательских настроек подземелий

Каталог `config/roguelike_dungeons/settings/` создаётся модом при старте. Каждый файл `*.json` в нём
описывает одно подземелье (или переопределение стандартного). Файлы читаются при старте сервера и по
команде `/roguelike settings reload`.

Если в файле ошибка, он пропускается с сообщением в логе (`latest.log`, логгер `Roguelike`), остальные
файлы загружаются нормально.

## Верхний уровень

```json
{
  "name": "my_crypt",
  "inherit": ["crypt_base"],
  "depth": 3,
  "overrides": ["THEMES", "ROOMS"],
  "criteria": {
    "weight": 2,
    "biomes": ["Plains", "Forest"],
    "biomeTypes": ["FOREST"],
    "dimensionWL": [0],
    "dimensionBL": [-1]
  },
  "tower": { "type": "ROGUE" },
  "levels": { "all": { "numRooms": 12, "range": 50, "scatter": 10 } },
  "loot_rules": [
    {
      "level": [0, 1],
      "type": "STARTER",
      "each": true,
      "quantity": 1,
      "loot": [{ "weight": 1, "data": { "name": "minecraft:bread", "min": 1, "max": 3 } }]
    }
  ]
}
```

| Поле | Тип | Описание |
|------|-----|----------|
| `name` | string | **Обязательно.** Имя подземелья, на него ссылаются `inherit` и команда `/roguelike dungeon <x> <z> <name>` |
| `inherit` | string[] | Имена других настроек, из которых наследуются уровни, башня, лут и `depth` |
| `depth` | int | Количество уровней, 1…5 |
| `overrides` | string[] | Какие части стандартных настроек **не** подмешивать: `LOOT`, `LOOTRULES`, `SECRETS`, `ROOMS`, `THEMES`, `SEGMENTS`, `SIZE`, `GENERATORS` |
| `criteria` | object | Условия появления (см. ниже) |
| `tower` | object | `{"type": "<Tower>", "theme": {...}}` |
| `levels` | object | Ключи `all`, `0`…`4`; значение — объект уровня |
| `loot_rules` | array | Правила лута (см. ниже) |

`Tower`: `ROGUE`, `ENIKO`, `ETHO`, `PYRAMID`, `JUNGLE`, `WITCH`, `HOUSE`, `BUNKER`.

### criteria

| Поле | Описание |
|------|----------|
| `weight` | Вес при выборе между подходящими настройками (по умолчанию 1) |
| `biomes` | Список имён биомов (`biomeName`, например `Plains`) |
| `biomeTypes` | Список типов из `BiomeDictionary.Type` (`FOREST`, `SANDY`, …) |
| `dimensionWL` / `dimensionBL` | Белый/чёрный списки id измерений (дополняют глобальные из `roguelike.cfg`) |

Если не указаны ни `biomes`, ни `biomeTypes`, критерий подходит для любого биома.

## Уровень

```json
{
  "numRooms": 12,
  "range": 50,
  "scatter": 10,
  "diff": 0,
  "generator": "CLASSIC",
  "theme": { "base": "CRYPT" },
  "rooms": [
    { "mode": "random", "type": "CRYPT", "weight": 3 },
    { "mode": "single", "type": "CORNER" }
  ],
  "secrets": [{ "type": "CREEPER", "num": 2 }],
  "segments": { "arch": "ARCH", "segments": [{ "type": "DOOR", "weight": 10 }] },
  "spawners": { "ZOMBIE": [{ "name": "Zombie", "weight": 1 }] }
}
```

| Поле | Описание |
|------|----------|
| `numRooms` | Число комнат на уровень, минимум 2 |
| `range` | Радиус уровня в блоках, минимум 8 |
| `scatter` | Минимальная дистанция между комнатами, минимум 1 |
| `diff` | Фиксированная сложность 0…4; если не указано — вычисляется по Y |
| `generator` | `CLASSIC` (коридоры) или `MST` (минимальное остовное дерево) |
| `theme` | `{"base": "<Theme>"}`, опционально `primary`/`secondary` из блоков |
| `rooms` | `single` — комнаты расходуются по порядку; `random` — по весам. `type` из `DungeonRoom` |
| `secrets` | Секретные комнаты: `type` из `DungeonRoom`, `num` — количество |
| `segments` | `arch` — тип арки по умолчанию, `segments` — список `{type, weight}` из `Segment` |
| `spawners` | Ключи — `Spawner` (`ZOMBIE`, `SKELETON`, `SPIDER`, …), значения — список `{name, weight, equip?, meta?}` |

`DungeonRoom`: `BRICK`, `CREEPER`, `CRYPT`, `ENCHANT`, `ENDER`, `FIRE`, `MUSIC`, `NETHER`, `NETHERFORT`, `PIT`,
`PRISON`, `SLIME`, `SMITH`, `SPIDER`, `CAKE`, `LAB`, `CORNER`, `MESS`, `ETHO`, `ENIKO`, `BTEAM`, `OSSUARY`,
`OBSIDIAN`, `AVIDYA`, `STORAGE`, `ASHLEA`, `FIREWORK`, `BEDROOM`, `REWARD`, `LIBRARY`, `PYRAMIDTOMB`, `DARKHALL`,
`TREETHO`, `LINKER`, `LINKERTOP`, `PYRAMIDSPAWNER`, `PYRAMIDCORNER`.

`Theme`: `OAK`, `SPRUCE`, `CRYPT`, `MOSSY`, `MUDDY`, `NETHER`, `SANDSTONE`, `QUARTZ`, `BLING`, `CHECKER`,
`RAINBOW`, `SNOW`, `JUNGLE`, `BRICK`, `DARKOAK`, `ICE`, `ENIKO`, `ENIKO2`, `ENIQUARTZ`, `ENIICE`, `TOWER`, `ETHO`,
`CAVE`, `SEWER`, `ENDER`, `MINESHAFT`, `ETHOTOWER`, `PYRAMID`, `DARKHALL`, `TEMPLE`, `SANDSTONERED`, `HOUSE`,
`GREY`, `PURPUR`.

Блоки (`primary`/`secondary`/`walls`/`floor`/`pillar`) задаются объектом:

```json
{ "walls": { "name": "minecraft:stonebrick", "meta": 0 },
  "stair": { "name": "minecraft:stone_brick_stairs" },
  "pillar": { "name": "minecraft:stonebrick", "meta": 2 } }
```

`name` — registry name блока. Вместо простого блока можно указать `"type"`: `METABLOCK` (по умолчанию),
`WEIGHTED`, `CHECKERS`, `JUMBLE`, `STRIPES`, `LAYERS`, `COLUMNS` и `"data"` с описанием набора.

## loot_rules

```json
[
  {
    "level": 2,
    "type": "REWARD",
    "each": false,
    "quantity": 1,
    "loot": [
      { "weight": 10, "data": { "name": "minecraft:diamond", "min": 1, "max": 2 } },
      { "weight": 1, "data": { "name": "minecraft:golden_apple", "meta": 1 } }
    ]
  }
]
```

| Поле | Описание |
|------|----------|
| `level` | Число или массив чисел 0…4 |
| `type` | Тип сундука из `Treasure` (`ARMOUR`, `WEAPONS`, `BLOCKS`, `ENCHANTING`, `FOOD`, `ORE`, `POTIONS`, `STARTER`, `TOOLS`, `SUPPLIES`, `SMITH`, `MUSIC`, `REWARD`, `EMPTY`); если не указан — любой |
| `each` | `true` — добавить в каждый сундук указанного типа, `false` — в случайный |
| `quantity` | Сколько предметов добавить |
| `loot` | Список `{weight, data}`; `data` — `{name, meta?, min?, max?, ench?, nbt?}` |

Вместо `loot` можно задать `loot_pools` — массив объектов `{loot, type, each, quantity, level}` для разных
типов сундуков в одном правиле.
