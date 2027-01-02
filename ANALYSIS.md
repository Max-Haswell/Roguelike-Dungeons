# Анализ кодовой базы: Roguelike Dungeons (ветка `v1.7.1`)

Дата анализа: 2026-12-24. Анализируемый коммит: `978d2fb` («Load settings at server start and skip invalid dimensions early (+bump buildscript) (#11)»), ветка `arena/6051a643-roguelike-dungeons`, база `v1.7.1`.

---

## 1. TL;DR

**Что это.** Порт классического мода *Roguelike Dungeons* (автор Greymerk) на Minecraft **1.7.10 / Forge 10.13.4.1614** по конвенциям **GTNH** (RetroFuturaGradle, Java 8 + Jabel, Spotless, Checkstyle). Мод генерирует многоуровневые подземелья с башнями, комнатами, секретами, тоннелями и лутом.

**Состояние.** Код рабочий и структурно аккуратный для своего времени: чёткое разделение на `worldgen` (абстракция записи блоков), `dungeon` (генераторы уровней), `dungeon/rooms|towers|segments` (контент), `theme`, `treasure/loot`, `config`, `dungeon/settings` (data-driven настройки в JSON). Автотестов нет вообще.

**Главные риски, найденные при чтении кода:**

| # | Проблема | Где | Тип |
|---|----------|-----|-----|
| 1 | Генерация данжа пишет блоки на 40–100 блоков от текущего чанка **во время populate** → каскадная генерация чужих чанков, «обрезанные» данжи, лаг-спайки, риск `StackOverflowError` | `Dungeon.java:51-65`, `Dungeon.java:146-156`, `DungeonGenerator.java:14-21` | P0 (перф/мир) |
| 2 | Возможен **вечный цикл** при `numRooms <= 1` или `range = 0` (дефолты приходят из конфига, значения не валидируются) | `LevelGeneratorClassic.java:63-66` | P0 (зависание) |
| 3 | `catch (Exception)` при генерации уровня, после чего `oldEnd` может быть `null` → **NPE** и падение всей генерации чанка | `DungeonGenerator.java:44-53` | P0 |
| 4 | `toGenerate.generate(...)` без проверки на `null`: пустой список комнат в кастомных настройках → **NPE** | `LevelGeneratorClassic.java:87-89` | P0 |
| 5 | `rand.nextInt(extend)` при `scatter = 0` → **IllegalArgumentException** | `LevelGeneratorClassic.java:187` | P0 |
| 6 | Баг в `Coord.sub`: вычитается `other.y` из `z` | `Coord.java:73-77` | P1 (скрытый баг) |
| 7 | `Coord.equals` без `instanceof`/null-проверки → **ClassCastException/NPE** при сравнении с чужим объектом | `Coord.java:131-139` | P1 |
| 8 | «Зажим» `depth` в JSON-настройках перезаписывается исходным значением (clamp не работает) | `DungeonSettings.java:46-50` | P1 |
| 9 | `WorldEditor.setBlock` глотает `NullPointerException`; часть багов записи блоков невидима | `WorldEditor.java:45-47` | P1 |
| 10 | `EntityJoinWorld` работает и на клиенте (нет `isRemote`-проверки), маркер экипировки мобов — ванильный эффект «Mining Fatigue» (id 4) | `EntityJoinWorld.java:17-35`, `Spawner.java:107-129` | P2 |
| 11 | CI **не собирает** PR-ы в дефолтную ветку: триггеры только `master/main/release/**`, а дефолт — `v1.7.1` | `.github/workflows/build-and-test.yml` | P1 (инфра) |
| 12 | Нет тестов, нет документации на JSON-настройки, каталог `config/roguelike_dungeons/settings` не создаётся автоматически | весь репозиторий | P2 |

**Что сделано в последнем коммите.** `Roguelike.serverStart` теперь «прогревает» настройки при старте сервера, а `spawnInChunk` проверяет измерение до поиска позиции. Логика верная, но проверка `if (Dungeon.settingsResolver == null)` — мёртвая: обращение к полю само запускает статический инициализатор `Dungeon`, который присваивает его до возврата из `initResolver()`.

---

## 2. Метрики

| Метрика | Значение |
|---|---|
| Java-файлов | 296 |
| Строк Java | 28 697 |
| Файлов в репозитории | 318 |
| Классов/интерфейсов/enum (объявлений) | 304 (из них 21 интерфейс) |
| Пакетов верхнего уровня | 7 |
| Тестовых классов | 0 |
| Комментариев-заглушек (`System.err`/`printStackTrace`) | 16 |
| Лицензия | GPLv3 |

Распределение по пакетам (строк):

```
dungeon  ████████████████████████████████████████████████████ 17 531 (61%)
worldgen ████████████                                           3 989
treasure ███████████                                            3 744
theme    ████                                                   1 401
util     ███                                                      975
config   ██                                                       832
citadel  ▏                                                        105
```

Самые крупные классы (кандидаты на рефакторинг):

| Класс | Строк | Замечание |
|---|---|---|
| `dungeon/towers/HouseTower` | 719 | монолитная генерация башни |
| `treasure/loot/provider/ItemSpecialty` | 545 | таблица предметов кодом |
| `dungeon/towers/JungleTower` | 519 | дублирует паттерны `HouseTower` |
| `dungeon/rooms/DungeonsSmithy` | 498 | комната + лут + спавнеры в одном методе |
| `dungeon/rooms/DungeonMess` | 461 | то же |
| `util/CommandSpawnDungeon` | 331 | разбор аргументов + генерация + UX в одном методе |

---

## 3. Архитектура и поток генерации

```
Forge IWorldGenerator
└── Roguelike.worldGen (root/DungeonGenerator)
    └── Dungeon.spawnInChunk(chunkX, chunkZ)
        ├── Dungeon.canSpawnInChunk   ← детерминированная "сетка" по SPAWNFREQUENCY
        ├── SettingsResolver.canSpawnInDimension  ← новый early-exit (коммит #11)
        └── Dungeon.generateNear      ← до 50 попыток поиска позиции (радиус 40..100)
            ├── Dungeon.validLocation ← биом, воздух, опора, свободная площадка 9×9
            ├── SettingsResolver.getSettings ← builtin (по биому) + custom (JSON) + base
            └── Dungeon.generate
                ├── dungeon/DungeonGenerator.generate
                │   ├── для 0..depth: DungeonLevel → LevelGeneratorClassic | MST
                │   │   ├── DungeonTunnel.construct (коридоры)
                │   │   ├── IDungeonRoom.generate  (37 комнат)
                │   │   └── SegmentGenerator      (арки/двери/ловушки в тоннелях)
                │   └── Tower.generate (10 башен)
                └── LootRuleManager.process → TreasureManager → сундуки
```

Ключевые абстракции (сильная сторона проекта):

* `IWorldEditor` — единственная точка записи блоков; `WorldEditor` — реализация поверх `World`. Позволяет писать тесты/симуляции без запуска Minecraft.
* `IBlockFactory` / `MetaBlock` / `BlockJumble` — композиция «чем заполнять».
* `IShape` (`RectSolid`, `RectHollow`, `Line`, …) — геометрия построений с итераторами.
* `IDungeonRoom`, `ISegment`, `ITheme`, `ITower`, `ILevelGenerator`, `IDungeonFactory` — точки расширения контента.
* `ISettings` / `DungeonSettings` + JSON — data-driven данжи с наследованием, приоритетами и loot rules.

---

## 4. Дефекты и риски

### 4.1 P0 — падения, зависания, порча мира

#### 4.1.1 Каскадная генерация чанков (главная проблема производительности)

`DungeonGenerator` (root) — это `IWorldGenerator`; Forge вызывает его во время populate текущего чанка. Далее:

* `Dungeon.generateNear` ищет позицию в радиусе **40–100 блоков** от центра чанка (`Dungeon.java:51-65`, `Dungeon.java:216-226`);
* сам данж занимает до ~160 блоков по X/Z (range 40–80 на уровень), плюс башня;
* `Dungeon.generate` пишет блоки через `WorldEditor.setBlock` → `World.setBlock(...)` (`WorldEditor.java:30-58`).

Итог: во время populate одного чанка мод трогает десятки соседних **незагруженных** чанков. В 1.7.10 это приводит к:

1. рекурсивной генерации чанков (классический «cascading worldgen lag»), при неудачном порядке — к `StackOverflowError` из генератора;
2. «срезанным» данжам: блоки, записанные в чанк до его собственной генерации ландшафта/populate, могут быть перезаписаны террейном или фичами (деревья, руды, лава);
3. многомиллисекундным (иногда многocекундным) фризам при исследовании мира.

Комментарий в коде это косвенно признаёт: «The dimension is checked before any location, as testing one can generate its chunk» (`Dungeon.java:148`).

**Рекомендация (средний приоритет по трудозатратам, высокий по эффекту):**
* вынести фактическую запись в очередь (`ArrayDeque<GenerationTask>`), обрабатываемую в `ServerTickEvent`/`TickEvent.WorldTickEvent` порциями (бюджет, например, 2–5 мс/тик), с проверкой `world.blockExists()`/`chunkProvider.chunkExists()` перед записью;
* либо ограничить структуру радиусом в 1–2 чанка и строить «лениво»: комнаты, попадающие в уже загруженный чанк;
* как минимум — логировать (debug) случаи записи в незагруженный чанк, чтобы измерить масштаб.

#### 4.1.2 Вечный цикл при вырожденных настройках

`LevelGeneratorClassic.java:63-66`:

```java
do {
    end = this.nodes.get(rand.nextInt(this.nodes.size()));
    attempts++;
} while (end == startDungeonNode || end.getPosition().distance(start) > (16 + attempts * 2));
```

Если в графе осталась одна вершина (стартовая), условие `end == startDungeonNode` не станет ложным никогда → **поток сервера зависает навсегда**. Это достижимо:

* `LEVELMAXROOMS <= 1` в `roguelike.cfg` (значение не валидируется: `RogueConfig.java` принимает любое целое);
* `range <= 0` (тогда `Node.spawnTunnelers` вообще не создаёт туннели — `LevelGeneratorClassic.java:232-236`), `isDone()` сразу `true`;
* кастомный JSON-данж с `numRooms: 0`/`1`.

То же место есть в `LevelGeneratorMST.java:82-85` (там `nodes.size()` обычно 7, но защита всё равно нужна).

**Фикс:** `if (this.nodes.size() < 2) { end = startDungeonNode; } else { do {...} while (... && attempts < 1000); }` + валидация конфига (`LEVELMAXROOMS >= 2`, `LEVELRANGE >= 8`, `LEVELSCATTER >= 1`).

#### 4.1.3 NPE после перехваченного исключения генерации

`DungeonGenerator.java:44-53`:

```java
try {
    level.generate(generator, new Coord(start), oldEnd);
} catch (Exception e) {
    e.printStackTrace();
}
...
oldEnd = generator.getEnd();          // может быть null
x = oldEnd.getPosition().getX();      // NPE
```

Если исключение произошло до выбора `end` (например, `Tunneler` с `scatter=0`), сервер получает NPE уже вне `try`. Дальше NPE летит из `IWorldGenerator` в генерацию чанка — обычно это повторяющиеся ошибки генерации и «дыры» в мире.

**Фикс:** перехватывать исключение вокруг всего уровня, при `getEnd() == null` — прерывать данж (`break`) и (опционально) откатывать записанные блоки; логировать через Log4j с координатами.

#### 4.1.4 Пустой пул комнат → NPE

`DungeonFactory.get` возвращает `DungeonRoom.getInstance(singles.remove(0))` / `multiple.get(rand)` / `base`; при пустом `multiple` и `weightSum == 0` `WeightedRandomizer.get` возвращает `null` (`WeightedRandomizer.java:46-58`). В `LevelGeneratorClassic.java:87-89` результат сразу используется → NPE. Аналогично `SettingsResolver.getSettings` может вернуть `null`, если у кастомного данжа `weight: 0`.

**Фикс:** проверка на `null` + лог + откат к `DungeonRoom.CORNER`.

#### 4.1.5 `rand.nextInt(0)` при `scatter = 0`

`LevelGeneratorClassic.java:187`: `extend = settings.getScatter() * 2`, затем `rand.nextInt(extend)`. При `scatter = 0` — `IllegalArgumentException`, который ловится в 4.1.3 и превращается в NPE.

**Фикс:** `Math.max(1, scatter)` при чтении настройки.

### 4.2 P1 — корректность и производительность

| Место | Проблема | Комментарий |
|---|---|---|
| `Coord.java:73-77` | `sub()` вычитает `other.y` из `z` | явная опечатка; сейчас метод почти не используется, но «выстрелит» при первом использовании |
| `Coord.equals:131` | `(Coord) o` без `instanceof`/null | `contains`/`equals` с чужим объектом → CCE; ломает `List<Coord>.contains` в MST-логике |
| `Coord.hashCode:117` | `new HashCodeBuilder(...)` на каждый вызов | координаты — самые горячие объекты; лучше ручной хеш или value-класс |
| `Coord.distance` | игнорирует Y | вероятно намеренно (планировка), но неочевидно — стоит назвать `distance2D` |
| `WorldEditor.getBlock:124` и `setBlock:30` | новый `MetaBlock` на каждое чтение; в `setBlock` — два обращения к миру (`getBlock` + `isAirBlock`) | сотни тысяч аллокаций на данж; сравнение с `Blocks.chest` можно делать по `Block` |
| `WorldEditor.spiralStairStep:102` | `Cardinal.directions[origin.getY() % 4]` | при отрицательном Y — `ArrayIndexOutOfBoundsException`; лучше `Math.floorMod` |
| `WorldEditor.setBlock:45` | немой `catch (NullPointerException)` | маскирует баги и делает статистику блоков недостоверной |
| `Dungeon.getRandom:229-233` | `seed = editor.getSeed() * x * z` | при `x == 0` или `z == 0` сид = 0 (все данжи на осях одинаковы); переполнение `long`; слабое перемешивание. Лучше `new Random(seed ^ (x * 341873128712L) ^ (z * 132897987541L))` или `Random(seed + 31L*x + 17L*z)` |
| `Dungeon.validLocation:167-215` | `Arrays.asList(biomeType).contains(type)` на каждый вызов | мелочь, но в цикле из 50 попыток |
| `SettingsResolver.getSettings:186-233` | каждый вызов создаёт `SettingsCustomBase` + цепочку `DungeonSettings` (это дерево объектов с копиями `LevelSettings`, `SegmentGenerator`, `DungeonFactory`) | до 50 вызовов на один «данжевый» чанк; результат зависит только от настроек + биома — стоит кэшировать по ключу (биом/тип) |
| `Dungeon.initResolver` | вызывается из `Dungeon` static-блока **и** из `/roguelike settings reload`, **и** из `/roguelike dungeon <setting>` (`CommandSpawnDungeon.java:241`) | лишние чтения диска и перестройка дерева настроек на каждую команду |
| `Dungeon.settingsResolver` | публичное мутабельное статическое поле, переприсваивается из команды | если генерация когда-нибудь пойдёт off-thread (Chunk Pregenerator и т.п.) — состояние погони; минимум `volatile`, лучше — неизменяемый снапшот в `SettingsResolver` и явный API |
| `EntityJoinWorld.java:17` | нет `if (event.world.isRemote) return;` | экипировка считается и на клиенте: лишняя работа + обращения к конфигу на клиенте |
| `EntityJoinWorld.java:28` | маркер — `PotionEffect` id 4 (Mining Fatigue) с amplifier = уровень | любой другой моб с этим эффектом получит «бесплатную» экипировку; хрупко, зависит от ванильных id. Надёжнее — отдельный NBT-тег на entity (`entity.getEntityData()`) |
| `LevelSettings.java:51-63` | слияние настроек через сравнение с **глобальным конфигом**: `override.numRooms != RogueConfig.getInt(LEVELMAXROOMS) ? ...` | нельзя осознанно задать значение, равное дефолту конфига; читает конфиг в горячем пути. Правильно — `null`/`OptionalInt` для «не задано» |
| `DungeonSettings.java:46-50` | clamp `depth` перезаписывается: `if (depth > 5) this.depth = 5; ... this.depth = depth;` | значение 0/7 из JSON проходит насквозь (частично спасает `getNumLevels`) |
| `DungeonSettings.java:150-166` | копирующий конструктор теряет `criteria`, `towerSettings`, `name` | `getDefaultSettings()`/`new DungeonSettings(base)` возвращают объект без criteria и с дефолтной башней; сейчас совпадает с базой, но поведение хрупкое |
| `LevelGeneratorMST.java:37` | `new MinimumSpanningTree(rand, 7, 17, ...)` | размер/длина ребра захардкожены, настройки `numRooms`/`range` игнорируются |
| `LevelGeneratorMST.java:42-56` | тройной вложенный цикл `vertices × edges × points` + `used.contains(e)` по списку | O(V·E²) — мелочь для 7 вершин, но паттерн плохой |
| `DungeonTunnel` конструктор | `this.start = start` (без копии) + построение `List<Coord>` всех координат тоннеля | алиасинг и лишние аллокации; достаточно итератора |
| `Loot.getLoot()` (`Loot.java:44-52`) | создаёт 5 × `LootSettings` (~15 провайдеров каждый) на каждый данж | дешёвле держать один экземпляр (immutable) |
| `LootSettings.java:51` | `Loot.REWARD` по умолчанию — `Items.stick` | заглушка в проде: если loot-правило не переопределило, «награда» = палка |
| `ConfigurationProvider` | `Hashtable` + `Comparator`, игнорирующий значения | устаревшая структура; ключи не должны повторяться, но `TreeSet` с компаратором только по ключу «съест» дубликаты молча |
| `ConfigFile.java:21-63` | `BufferedReader`/`FileInputStream` не закрываются | утечка дескрипторов на каждый `reload(true)` |
| `ConfigFileWriter.java:19-39` | `new FileOutputStream(file, true)` + `truncate(0)` + запись | «append + truncate» вместо `new FileOutputStream(file, false)` — работает по стечению обстоятельств; при исключении файл остаётся недописанным |
| `RogueConfig` | enum + статический инициализатор с I/O (`RogueConfig.java:33`, `186-218`), каждый геттер зовёт `reload(false)` | конфиг читается/пишется при загрузке класса; `init()` перезаписывает файл (комментарии пользователя теряются); при неудачном `init` `instance == null` → каждый геттер повторяет I/O и печатает стек |
| `CommandSpawnDungeon` | `new Random()` без сида в `/roguelike dungeon nearby` (`:192`); цикл генерации N данжей в одном тике; нет tab-completion; `getCommandUsage()` = `""` | админ-команда может «повесить» сервер; результат невоспроизводим |
| `SettingsResolver.java:71-72` | каталог `config/roguelike_dungeons/settings` не создаётся, если его нет | пользователь не узнает о фиче кастомных настроек (и в репозитории нет примера JSON) |
| `SettingsResolver.getSettings` | ветка `case LOOT: break;` | намеренно? без комментария выглядит как забытый кейс |
| `Cardinal.java:14` | `public static Cardinal[] directions` — мутабельный массив | `private static final Cardinal[]` + `values()`/копия |
| `Cardinal.facing:81-99` | `NORTH → EnumFacing.SOUTH`, `EAST → EnumFacing.WEST` | инверсия по осям выглядит подозрительно (возможно, компенсация конвенции метаданных лестниц) — **требует проверки в игре** |

### 4.3 P2 — поддерживаемость

1. **Дублирование контента.** 37 классов комнат и 10 башен написаны «копипастой»: одинаковые паттерны `fill walls → floor → ceiling → spawner → chest` повторяются сотни раз. Напрашивается декларативный слой (шаблоны «комната = набор операций», как в 1.12-порте через JSON-структуры) либо хотя бы `RoomBuilder` с типовыми операциями.
2. **Смешение ответственностей.** `Dungeon` одновременно: точка входа worldgen, реестр настроек (static-синглтон), фасад генерации и «книга статистики». `LevelGenerator` (enum) содержит `generateLevelLink`. `CommandSpawnDungeon` — разбор команд + генерация + локализация строк.
3. **Логирование.** 16 мест с `System.err`/`printStackTrace` вместо Log4j (в 1.7.10 он есть). На сервере это уходит в `latest.log` без уровня/контекста и не фильтруется.
4. **Локализация.** Строки команд и лут-лор захардкожены по-английски; нет `.lang`-файлов.
5. **Документация.** README — 4 строки. Формат JSON-настроек (`name`, `inherit`, `depth`, `overrides`, `criteria`, `levels`, `loot_rules`) нигде не описан, примеров нет, хотя это самая «продаваемая» часть мода.
6. **Мёртвый код/заглушки.** `// TODO: add ender chest` (`DungeonsEnder.java:72`), `// TODO Auto-generated catch block` (`LootSettings.java:75`), закомментированная строка в `Citadel.java:20`, `getCommandUsage() → ""`.

### 4.4 P3 — инфраструктура и CI

| Проблема | Файл | Следствие |
|---|---|---|
| Триггеры сборки: `pull_request/push: branches: [master, main, release/**]` | `.github/workflows/build-and-test.yml` | дефолтная ветка — `v1.7.1`; **PR-ы в неё не собираются вообще** (проверено `gh repo view`: `defaultBranchRef = v1.7.1`) |
| `before_install: ./gradlew setupCIWorkspace.gradle` | `jitpack.yml` | неверное имя задачи (должно быть `setupCIWorkspace`); JitPack-сборка не соберётся |
| Нет unit/integration-тестов, нет `src/test` | — | регрессии ловятся только в игре; при этом `IWorldEditor` позволяет тестировать генерацию headless |
| Нет `gradle.properties`-версии мода в git-теге | `gradle.properties` | `RLDTags.VERSION` генерируется сборкой; локально без Gradle проект не компилируется (`RLDTags` отсутствует) — это ожидаемо для GTNH-шаблона, но стоит указать в README |
| `modId = Roguelike` (с заглавной) | `gradle.properties` / `@Mod` | работает, но расходится с конвенцией GTNH (lowercase) и с `mixins.<modid>.json` |

---

## 5. Быстрые победы (1–2 часа каждая)

1. **Защита от зависания**: guard на `nodes.size() < 2` + лимит попыток в обоих генераторах (`LevelGeneratorClassic`, `LevelGeneratorMST`).
2. **Валидация конфига**: `LEVELMAXROOMS ≥ 2`, `LEVELRANGE ≥ 8`, `LEVELSCATTER ≥ 1`, `UPPERLIMIT > LOWERLIMIT`; clamp в `LevelSettings`.
3. **Исправить `Coord.sub`** и сделать `equals` безопасным (`instanceof`, null).
4. **`DungeonGenerator`**: не продолжать генерацию при `getEnd() == null`.
5. **Проверки на `null`** после `getRooms().get(rand)`.
6. **`EntityJoinWorld`**: `if (event.world.isRemote) return;`.
7. **CI**: добавить `v1.7.1` в список веток `build-and-test.yml` — сразу начнёт собираться то, что сейчас не собирается.
8. **`jitpack.yml`**: `./gradlew setupCIWorkspace`.
9. **Создавать `config/roguelike_dungeons/settings`** при старте + положить туда `README.md`/пример JSON.

## 6. Среднесрочные улучшения (1–3 дня)

1. **Убрать каскадную генерацию** через очередь задач с бюджетом по времени и проверкой загруженности чанка (см. 4.1.1) — самый большой выигрыш по TPS.
2. **Кэш настроек**: `SettingsResolver` → иммутабельный снапшот, разрешённый по `(dimension, biome)`; `settingsResolver` — `volatile` либо передавать явно.
3. **Уменьшить аллокации в горячем пути**: `MetaBlock` → повторно используемый/примитивный доступ; `Coord` — сократить создания в итераторах `RectSolid`/`RectHollow`; `Chunk`-локальные кэши блоков.
4. **Логирование** через `LogManager.getLogger("Roguelike")` + уровни; убрать `printStackTrace`.
5. **Конфиг**: перейти на Forge `Configuration` (комментарии, категории, `hasChanged`) или как минимум не перезаписывать файл при каждом старте, закрывать потоки, использовать `try-with-resources`.
6. **Задокументировать JSON-настройки** и добавить 2–3 примера (маленький «novelty»-данж, кастомный лут-пул).

## 7. Стратегические задачи

1. **Тестируемость.** `IWorldEditor` уже отделяет генерацию от Minecraft. Достаточно реализации `InMemoryWorldEditor` (HashMap<Coord, Block>) + фиксированного `Random`:
   * smoke-тест: 200 сидов × 4 генератора → нет исключений, нет `null`, все блоки в пределах допустимого Y;
   * тест идемпотентности: одинаковая позиция+сид → одинаковая карта блоков (сейчас частично нарушается из-за `new Random()` и мутабельных `DungeonFactory.singles` — `DungeonFactory.get` **удаляет** элементы из `singles`, `DungeonFactory.java:79-80`);
   * тест «нет вечных циклов»: таймаут на генерацию (JUnit `@Timeout`).
2. **Детерминизм.** Убрать `new Random()` из продакшн-путей; все случайности — из переданного `Random`/сида. Сейчас `/roguelike dungeon nearby` невоспроизводим, а `DungeonFactory.singles` делает повторную генерацию с теми же настройками не идентичной.
3. **Маркер сгенерированных данжей.** Сейчас нет ни записи в `WorldSavedData`, ни проверки «здесь уже есть данж». Следствия: смена `SPAWNFREQUENCY`/`LEVELRANGE` сдвигает сетку спавна и новые данжи могут пересекаться со старыми; команда `/roguelike dungeon` перезаписывает существующие. Решение: `WorldSavedData` со списком позиций + проверка в `validLocation`, либо проверка по характерным блокам (кирпич/лестницы) в области.
4. **Документировать и стабилизировать формат JSON-настроек** как публичный API (сейчас любой рефакторинг `DungeonSettings` ломает пользовательские данжи).

---

## 8. Что проверено и чего не проверялось

**Проверено чтением кода:** поток генерации, настройки и их слияние, конфиг, лут-правила, команда, событие `EntityJoinWorld`, geometry-утилиты, CI-конфиги; точечно — соответствие найденных дефектов текущим строкам файлов.

**Не проверялось (ограничения окружения):**
* **Сборка не запускалась**: в песочнице нет JDK (`java: command not found`), нет кэша Gradle, а `settings.gradle` требует `nexus.gtnewhorizons.com`, который недоступен по политике сети. Поэтому выводы — статический анализ, а не результат компиляции/запуска.
* **Поведение в игре** (визуальная ориентация лестниц/сундуков, реальные лаг-спайки, воспроизводимость зависаний) не воспроизводилось; пункты, помеченные «требует проверки», требуют запуска `runClient`/`runServer` с GTNH-окружением.
* **История изменений** недоступна: в репозитории один коммит (импорт), поэтому оценить регрессии относительно upstream `Greymerk/minecraft-roguelike` нельзя.

## 9. Статус исправлений (обновлено)

Все дефекты, кроме отмеченных как «осознанно отложено», исправлены в этой ветке.

| Дефект | Статус | Что сделано |
|---|---|---|
| 4.1.1 каскадная генерация чанков | **исправлено** | `DungeonGenerationQueue` + `DungeonGenerator`: проверка остаётся при populate, постройка уходит в очередь и выполняется по 1 данжу за тик (`Dungeon.generateInChunk`). Отключается через `deferDungeonGeneration=false` |
| 4.1.2 вечный цикл при `numRooms`/`range` | **исправлено** | guard `nodes.size() < 2`, лимит попыток в `LevelGeneratorClassic`/`LevelGeneratorMST`, лимит шагов раскладки, клампы `MIN_NUM_ROOMS`/`MIN_RANGE`/`MIN_SCATTER` в `LevelSettings` и `RogueConfig` |
| 4.1.3 NPE после `catch` в `DungeonGenerator` | **исправлено** | проверка `oldEnd == null` + `break`, логирование, проверка `levelSettings == null` |
| 4.1.4 NPE при пустом пуле комнат | **исправлено** | проверки на `null` в обоих генераторах, фолбэк `DungeonRoom.CORNER` в `DungeonFactory.get` |
| 4.1.5 `nextInt(0)` | **исправлено** | `Math.max(1, scatter * 2)` и `MIN_SCATTER` при проверке соседей |
| `Coord.sub`, `Coord.equals`, `hashCode` | **исправлено** | корректное вычитание по Z, `instanceof`/null, дешёвый хеш |
| `WorldEditor.setBlock` (немой NPE, двойные запросы) | **исправлено** | одна выборка блока, проверка границ Y, логирование сбоев вместо проглатывания, `floorMod` в `spiralStairStep` |
| `DungeonSettings` clamp `depth`, копирующий конструктор | **исправлено** | clamp `[1, 5]`, копируются `name`/`criteria`/`towerSettings`/`overrides` |
| `LevelSettings` merge по глобальному конфигу | **исправлено** | явные флаги `numRoomsSet`/`rangeSet`/`scatterSet` + клампы |
| `EntityJoinWorld` без `isRemote` | **исправлено** | ранний выход на клиенте |
| маркер экипировки через potion id 4 | **исправлено** | NBT-маркер `RoguelikeLevel` в `ForgeData` (пишется спавнером), potion-маркер оставлен как legacy-фолбэк |
| `Dungeon.getRandom` (сид `seed*x*z`) | **исправлено** | нормальное смешивание координат с сидом мира |
| `Dungeon.settingsResolver` (static init + мёртвая проверка) | **исправлено** | ленивый `getSettingsResolver()` с `volatile`/double-checked locking, `initResolver()` только для reload |
| `DungeonFactory` мутирует список комнат | **исправлено** | курсор `nextSingle` вместо `remove(0)` |
| `WeightedRandomLoot` (`min == max`, общий NBT) | **исправлено** | безопасный размер стека, копия NBT для каждого стека |
| `ConfigFile`/`ConfigFileWriter` | **исправлено** | try-with-resources, запись в режиме перезаписи, UTF-8 |
| `RogueConfig` (I/O при каждой ошибке, без клампов) | **исправлено** | одна попытка загрузки, `mkdirs()`, null-safe геттеры, клампы значений, логгер |
| `SettingsResolver` (каталог, null-cause, `toString`) | **исправлено** | создаёт `settings/`, безопасный разбор JSON, нормальный `toString` |
| логирование `System.err`/`printStackTrace` | **исправлено** | единый логгер `util/Log` (log4j), 0 вхождений старых вызовов |
| `/roguelike dungeon nearby` (unseeded Random, без лимита) | **исправлено** | детерминированный сид, лимит 16, сообщение об усечении |
| `/roguelike dungeon <setting>` (лишний reload) | **исправлено** | используется `getSettingsResolver()` |
| CI не собирает PR в дефолтную ветку | **исправлено** | `v1.7.1` добавлена в триггеры `build-and-test.yml` |
| `jitpack.yml` неверная задача | **исправлено** | `./gradlew setupCIWorkspace` |
| нет документации по JSON | **исправлено** | `docs/settings.md` + расширенный `README.md` |
| кэш разрешённых настроек | *отложено* | требует предварительной правки мутабельности `DungeonSettings`/`DungeonFactory`; сейчас стабильно, но аллоцирует |
| `LevelGeneratorMST` хардкод 7/17 | *отложено* | изменение размера/шага меняет внешний вид MST-уровней и требует проверки в игре |
| тесты (`InMemoryWorldEditor`) | **сделано частично** | харнесс и 25 headless-тестов в `src/test`, CI гоняет их; тесты на генерацию/сундуки требуют реестров MC и в обычной JVM помечаются skipped |
| `Cardinal.facing` (инверсия направлений), `LootSettings.REWARD = stick` | *отложено* | требует проверки в игре / изменения баланса |
| нет маркера уже сгенерированных данжей (`WorldSavedData`) | *отложено* | смена `spawnFrequency`/`range` по-прежнему сдвигает сетку спавна; требует отдельного решения по совместимости с существующими мирами |

Проверка изменений: все 296 исходников проходят синтаксический разбор (`javalang`); полноценная сборка
по-прежнему невозможна в песочнице (нет JDK и доступа к Maven GTNH).

## 9. Приложение: приоритетный чек-лист

```text
[x] найдено: 5 потенциальных падений/зависаний (4.1.2–4.1.5)
[x] найдено: 2 ошибки в базовых утилитах (Coord.sub, Coord.equals)
[x] найдено: clamp-баг в DungeonSettings
[x] найдено: CI не покрывает дефолтную ветку
[x] исправлены P0/P1 (см. раздел 9)
[x] включён CI для v1.7.1
[x] валидация конфига + создание settings-каталога
[x] очередь генерации вместо каскада (проверить в игре; флаг deferDungeonGeneration)
[x] документация JSON-настроек (docs/settings.md)
[x] InMemoryWorldEditor + headless-тесты (релиз v3)
[x] третий проход: устойчивость к данным из настроек (релиз v4)
[x] четвёртый проход: имена, NBT, команды, зачарования (релиз v5)
[x] пятый проход: комнаты, башни, сегменты, цитадель (релиз v6)
[x] шестой проход: формы, метаданные блоков, сундуки, MST (релиз v7)
```

## 10. Второй проход ревью (релиз `v2`)

Повторная проверка кода после релиза `v1`: чтение «горячих» путей (генерация уровней и туннелей, настройки,
лут и сундуки, спавнеры, очередь генерации, конфиг, MST) плюс автоматические эвристики по 298 файлам
(`nextInt` с вычисляемым аргументом, индексация массивов/списков рандомом, пустые `catch`, `<= length`,
строковые сравнения через `==`, небезопасные приведения из JSON, `get(0)` на потенциально пустых списках).

| # | Место | Проблема | Статус |
|---|-------|----------|--------|
| 1 | `TreasureManager.addItem(type, level, ...)` | нет проверки на пустой список сундуков → `rand.nextInt(0)` бросал `IllegalArgumentException` при выдаче лута в подземелье | **исправлено** |
| 2 | `Treasure.generate(type, level, trapped)` | возвращал сундук, даже если блок не поставился (занятая клетка, высота, защищённый блок): `inventory == null` → NPE при первой попытке положить лут; `createChests` складывал `null` в список | **исправлено** |
| 3 | `SettingsResolver.readDungeonJsonSettings` | файл настроек без строки `name` → NPE в `readDungeonName`, который прерывал загрузку **всех** кастомных настроек (и мог уронить старт сервера) | **исправлено**: файл пропускается с ошибкой в логе |
| 4 | `LootRuleManager` | отсутствие `level` / `each` / `quantity` / `data` в JSON давало голый NPE вместо понятной ошибки | **исправлено**: `require(...)` с именем ключа |
| 5 | `SpawnerSettings.generate` | пустой список спавнов или все веса 0 → `WeightedRandomizer.get` возвращает `null` → NPE на первом спавнере уровня | **исправлено**: фолбэк на дефолтного моба |
| 6 | `Dungeon.validLocation`, `SpawnCriteria.isValid` | NPE при `editor.getBiome(...) == null` | **исправлено** |
| 7 | `DungeonGenerationQueue` | статическая очередь держала ссылку на выгруженный `World` (утечка между мирами), а его задачи не выполнялись никогда | **исправлено**: очистка по `WorldEvent.Unload` |
| 8 | `ConfigurationProvider.GetListInteger` | пустое значение (`dimensionWL =`) давало пустой список, а пустой WL означает «разрешены все измерения» | **исправлено**: фолбэк на значение по умолчанию |
| 9 | `Cardinal.facing` | NORTH→`EnumFacing.SOUTH` и т.д. — инверсия направлений (метод пока нигде не используется) | **исправлено** |
| 10 | `MetaBlock(JsonElement)` | неизвестный или не-блочный registry-id: `null` или `ClassCastException` при последующем обращении | **исправлено**: проверка `instanceof Block`, лог, замена на `stone` |
| 11 | `RectHollow.fill` | у коробки тоньше 3 блоков внутренняя полость «выворачивалась» и вырезала блоки снаружи | **исправлено**: полость вырезается только если она реально внутри |
| 12 | `MinimumSpanningTree` | `Set<Edge>` без `equals`/`hashCode` → порядок обхода по identity-hash, из-за чего порядок туннелей и сегментов менялся между запусками JVM при том же сиде | **исправлено**: `List<Edge>` в порядке Краскала |
| 13 | `Firework` | зелёный и синий компоненты брались как `nextInt(255)` — значение 255 было недостижимо | **исправлено** |
| 14 | `Enchant.DEPTHSTRIDER`/`LURE`/`LUCKOFTHESEA` | в 1.7.10 этих зачарований нет; подставлены `featherFalling`/`efficiency`/`fortune` | *оставлено* (осознанная замена) |
| 15 | `LootSettings.REWARD = stick`, кэш настроек, хардкод MST 7/17, отсутствие тестов | см. раздел 9 | *отложено* |

Проверка: синтаксический разбор всех 298 исходников (`javalang`) — 0 ошибок; полноценная компиляция и запуск
по-прежнему недоступны в песочнице (нет JDK), реальная сборка выполняется в CI на теге.

## 11. Третий проход ревью (релиз `v4`)

Проверка «на прочность» входных данных: настроек, JSON-блоков, весов и уровней сложности. Все пункты ниже —
не косметика: каждый приводит к исключению в середине генерации (подземелье остаётся недоделанным, мир — с дырами)
или к молчаливо неверному поведению.

| # | Место | Проблема | Как решено |
|---|-------|----------|------------|
| 1 | `LevelSettings.getDifficulty` | `diff` из JSON не ограничивался: значение ≥ 5 попадало в `Quality` (карты качества только для 0..4 → `null` → NPE при выдаче лута), ≥ 6 — в `rand.nextInt(6 - level)` (`IllegalArgumentException`), отрицательное — в `LootSettings`/`ItemFood` (`map.get(level)` → NPE) | сложность обрезается до 0..4 (`MAX_DIFFICULTY` + `clampDifficulty`), при загрузке пишется предупреждение |
| 2 | `ItemTool`/`ItemWeapon` | `rand.nextInt(6 - level)` — при `level ≥ 6` аргумент ≤ 0 | граница `Math.max(1, 6 - level)` |
| 3 | `Quality.get*` | те же карты без страховки: `map.get(level)` возвращал `null` для любого значения вне 0..4 | уровень обрезается внутри самих геттеров |
| 4 | `BlockLayers` | `pos.getY() % size` — для отрицательного Y индекс отрицательный (`IndexOutOfBoundsException`), пустой список слоёв — деление на ноль | `Math.floorMod` + проверка на пустой список |
| 5 | `BlockColumns`/`BlockStripes` | `Math.abs(x % size + z % size) % size`: пустой список — деление на ноль, `Math.abs(Integer.MIN_VALUE)` — всё ещё отрицательное число | `Math.floorMod` + проверка на пустой список |
| 6 | `BlockJumble` | `blocks.get(rand.nextInt(size))` на пустом списке — `IllegalArgumentException` | пустой список → блок не ставится |
| 7 | `BlockWeightedRandom` | `blocks.get(rand)` возвращает `null`, если все веса нулевые/отрицательные → NPE; отсутствие ключа `weight` — NPE при загрузке | `null` → блок не ставится, вес по умолчанию 1 |
| 8 | `WeightedRandomizer` | отрицательный вес из настроек делал `weightSum` отрицательной → `nextInt(negative)`; вес 0 бессмысленно занимал место в списке | записи с весом ≤ 0 не добавляются, `get` проверяет `weightSum <= 0` |
| 9 | `MetaBlock(JsonElement)` | запись без `name` — NPE при загрузке настроек; `meta` вне 0..15 портит четыре соседних блока в чанке, `flag` вне 0..7 не определён | понятная ошибка + `stone`, `meta` обрезается до 0..15, `flag` — до 0..7 |
| 10 | `BlockProvider.create` | неизвестный `type` → `valueOf` бросал `IllegalArgumentException` и ронял загрузку всего файла настроек | лог + фолбэк на `METABLOCK` |
| 11 | `Theme.create`, `LevelSettings` (генератор) | неизвестное имя базовой темы или генератора — то же самое, `IllegalArgumentException` на весь файл | лог + фолбэк на `OAK`/`CLASSIC` |
| 12 | `DungeonFactory`, `SecretFactory` (JSON) | отсутствие `mode`/`type`/`num` — NPE с невнятным стеком; неизвестный тип комнаты — `IllegalArgumentException` на весь файл | запись пропускается с понятной ошибкой в логе |
| 13 | `WorldEditor.getBlock`/`getTileEntity`/`isAirBlock`/`setBlockMetadata` | `y` вне 0..255 — не «воздух», а исключение внутри чанка; `meta` вне 0..15 ломал соседние блоки | проверка границ (воздух/`null`/no-op) и маска `& 0xF` |
| 14 | `WorldEditor.getSeededRandom` | вызывал `World.setRandomSeed`, который переназначает **общий** `world.rand`: результат зависел от того, что ещё успело потратить этот `Random`, и менял последовательность чужого worldgen | создаётся собственный `Random` с той же формулой — числа те же, состояние мира не трогается |
| 15 | `Treasure.createChests(types)` | пустой список типов сундуков → `rand.nextInt(0)` | фолбэк на общий тип по уровню |
| 16 | `TreasureChest.generate` | блок сундука поставлен, а `TileEntityChest` нет (чанк не до конца загружен, чужой мод) — сундук регистрировался без инвентаря | предупреждение в лог и `null` вместо регистрации |
| 17 | `LootSettings.parseProvider` | запись без `data` — NPE; `data` примитивом — `IllegalStateException` | запись пропускается с ошибкой в логе |

Тесты, закрепляющие поведение: `LootLevelTest` (границы сложности, `Quality` вне 0..4, отрицательные и нулевые веса,
`null`-записи в `WeightedRandomizer`) — чистый JVM, без блоков Minecraft.

Проверка: синтаксический разбор 299 исходников — 0 ошибок; сборка и тесты выполняются в CI.

## 12. Четвёртый проход ревью (релиз `v5`)

На этот раз проверялись не «горячие» пути генерации, а всё, что читает строки из настроек и превращает их
в объекты: темы, сегменты, турели, критерии спавна, NBT, спавнеры, лут-правила, аргументы команд. Плюс перечитан
выпуск зачарований — единственное место из списка, которое падало без всяких настроек.

| # | Место | Проблема | Как решено |
|---|-------|----------|------------|
| 1 | `Enchant.enchantItem` | `EnchantmentHelper.buildEnchantmentList` возвращает `null`, когда предмет не поддаётся зачарованию или ничего не выбрано; код сразу шёл в `enchants.size()` → NPE внутри выдачи лута (пустой `try/catch`, который просто перебрасывал NPE, ничего не исправлял) | `null`/пустой список → предмет остаётся без зачарования, бессмысленный `try/catch` убран |
| 2 | `SegmentGenerator(JsonObject)` | обязательные `arch`/`segments`: файл без них — NPE; неизвестное имя сегмента — `IllegalArgumentException` на весь файл | `arch` по умолчанию `ARCH`, неизвестные имена пропускаются с ошибкой в логе, отсутствующий `segments` = без декора |
| 3 | `SegmentGeneratorCustom` | то же для кастомных наборов сегментов | то же (через общий `EnumLookup`) |
| 4 | `TowerSettings` | неизвестное имя башни → `IllegalArgumentException` при загрузке настроек | лог + `Tower.ROGUE` |
| 5 | `DungeonSettings` (`overrides`) | неизвестный тип переопределения → `IllegalArgumentException` | лог + запись пропускается |
| 6 | `LootRuleManager` (`loot_rules.type`) | неизвестный тип сундука → `IllegalArgumentException` | лог + правило получает `type = null` (общий сундук), как и при отсутствующем ключе |
| 7 | `SpawnCriteria` | неизвестный тип биома → `IllegalArgumentException`; нулевой или отрицательный `weight` — набор молча выпадал из ротации спавна | лог + тип пропускается; вес не меньше 1 |
| 8 | `JsonNBT` | запись не-объект → `IllegalStateException`; нет `type`/`value` → NPE; неизвестный тип → `IllegalArgumentException` | все три случая: ошибка в логе, запись пропускается (пустой список для `NBTTagList`) |
| 9 | `Spawnable`, `SpawnerSettings` | запись без `name` → NPE; категория спавнера не массив → `IllegalStateException` | лог, спавнер пропускается, категория игнорируется |
| 10 | `BlockCheckers(JsonElement)` | в `checkers` меньше двух блоков → `IndexOutOfBoundsException` при загрузке | лог, недостающий блок = `air`/первый блок |
| 11 | `ItemSpecialty.getRandomItem(type, rand, quality)` | `null` вместо качества (до правки `Quality`) → NPE в `switch` | `null` → `Quality.WOOD` |
| 12 | `DungeonMess` | комната с четырьмя открытыми сторонами попадала в `default` и оставалась полностью пустой (в `switch` не было `case 4`) | `case 4` идёт по тому же пути, что и `case 3` |
| 13 | `CommandSpawnDungeon` | `/roguelike dungeon 100` (без Z) и `/roguelike citadel` (без координат) передавали `null` в `Integer.parseInt` → `NumberFormatException` мимо `catch (NumberInvalidException)` | проверка наличия аргументов и подсказка по использованию |

Дополнительно появился `util/EnumLookup` — единая точка разбора имён из настроек (лог + фолбэк или пропуск),
чтобы такие места больше не обрастали копиями `try/catch`.

Тесты: `EnumLookupTest` (известные/неизвестные/отсутствующие имена, режимы «заменить» и «пропустить») — чистый JVM.

Отдельно проверено и **не** менялось: ориентация лестниц и дверей (`MetaStair`/`Door`) — метаданные отличаются
от ванильных таблиц, но без запуска игры нельзя установить, какой из двух вариантов задуман; менять это вслепую
означает развернуть все лестницы в моде. Требует визуальной проверки в игре.

## 13. Пятый проход ревью (релиз `v6`)

Прочитаны комнаты, башни, части сегментов и цитадель — то, что раньше проверялось только косвенно. Искалось
не «что упадёт от плохого JSON», а «что ведёт себя не так, как задумано»: детерминизм генерации, копипаста
в геометрии, недостижимые проверки, обращения к необязательным частям настроек.

| # | Место | Проблема | Как решено |
|---|-------|----------|------------|
| 1 | `DungeonEniko`, `DungeonMess`, `DungeonStorage` | `Collections.shuffle(list)` без `Random` использует свежий `Random()`, засеянный `nanoTime`: при одном и том же сиде мира сундуки и мебель каждый раз раскладывались по-новому. Это ломало главное обещание генератора — «один сид = одно подземелье» | перемешивание идёт на `rand` уровня; тесты на MST/уровни уже проверяют детерминизм раскладки |
| 2 | `DungeonLab` (внешние стены) | третий `RectSolid.fill` дословно повторял второй (`x + 8, z - 7`), поэтому угловая стойка на `z + 7` не строилась никогда | продублированная строка заменена на `z + 7` |
| 3 | `DungeonFirework` (пусковая шахта) | `if (top.getY() >= 100) return;` недостижимо: `top` начинается с `y = 80` и только уменьшается. Проверка «не нашли потолок» не работала, и шахта строилась от пола комнаты | условие заменено на `top.getY() <= pos.getY()` — ровно тот случай, который проверка и подразумевала |
| 4 | `LevelSettings.generateSecretRoom` + `SegmentDoor`, `SegmentWall`, `SegmentPrisonCell`, `SegmentSewerDoor`, `SegmentBooks`, `SegmentMossyArch` | `getSecrets()` может быть `null` (например, набор со `"overrides": ["SECRETS"]` без блока `secrets`), а части сегментов вызывали `getSecrets().genRoom(...)` напрямую → NPE посреди туннеля, остаток уровня не генерировался | добавлен `generateSecretRoom(...)`, который возвращает `null`; существующие ветки `if (room != null)` уже корректно обходятся без секретной комнаты |
| 5 | `DungeonTunnel.genSegments`, `LevelGeneratorMST` | то же для `getSegments()`: `null` → NPE при декорировании туннеля | `null` означает «без декора» и просто пропускается |
| 6 | `SegmentChest` | уровень сложности брался из `Dungeon.getLevel(origin.getY())`, а не из настроек уровня: пользовательский `diff` игнорировался, и сундуки в сегментах всегда получали сложность по глубине (включая ловушки на уровне 3) | используется `level.getSettings().getDifficulty(origin)`; для настроек по умолчанию результат тот же |

Проверено и **не** менялось: геометрия комнат и башен (`RectSolid`-заливки), `CityGrounds` (координаты
`Point.getPosition()` уже возвращаются копиями), `SegmentTrap` (слоты диспенсера в допустимом диапазоне).

Проверка: синтаксический разбор 300 исходников — 0 ошибок; сборка и тесты выполняются в CI.

## 14. Шестой проход ревью (релиз `v7`)

В этот раз проверялись «кирпичи», на которых стоит вся генерация: `worldgen` (формы, метаданные блоков,
редстоун-детали), `treasure` (сундуки, инвентарь, зелья), `util/mst` и путь настроек. Искались места, где код
работает не так, как заявлено его же подписью, и арифметика, которая ломается на краях диапазона.

| # | Место | Проблема | Как решено |
|---|-------|----------|------------|
| 1 | `Treasure.createChests(..., boolean trapped)` | параметр `trapped` не использовался: тип сундука выбирался вызовом без флага, поэтому комната, попросившая ловушки-сундуки, молча получала обычные | флаг прокидывается в `generate(...)` |
| 2 | `Skull.setRotation` | для севера (база 0) со сдвигом −1 получалось `-1 % 16 == -1` (в Java остаток сохраняет знак), поворот черепа уходил в отрицательное значение и метаданные блока заворачивались в 255 | отдельный `wrapRotation(...)` на `Math.floorMod`; на него добавлены тесты |
| 3 | `Dungeon.generateNear` | при «в этой точке нет подходящих настроек» стоял `return`, а не `continue`: спавн сдавался после первой пробы, хотя следующая точка в 40–100 блоках могла попасть в разрешённый биом | `continue`, число попыток по-прежнему ограничено 50 |
| 4 | `Spawner.generate` | `(TileEntityMobSpawner) editor.getTileEntity(pos)` без `instanceof`: чужой tile entity в этой клетке давал `ClassCastException` посреди генерации комнаты | проверка типа, как в `Skull` и `Dispenser` |
| 5 | `Dispenser.add`, `Dropper.add` | номер слота не проверялся, а `setInventorySlotContents` пишет прямо в массив: слот ≥ 9 — это `ArrayIndexOutOfBoundsException`. Все текущие вызовы в диапазоне, но API обещал больше | проверка `0 <= slot < getSizeInventory()` |

Проверено и **не** менялось: итераторы `RectSolid`/`RectHollow` (оболочка ровно `total − inner`, без дублей,
проверено моделированием), `Sphere`/`Ellipsoid`/`RectPyramid` (выдают дубли координат — это лишние записи того же
блока, а не дырки; менять форму значило бы перерисовать все валуны и пирамиды), `Coord.distance` (горизонтальное
расстояние — так и задумано для планировки), `Graph`/`MinimumSpanningTree` (детерминизм обеспечен списком, а не
`HashSet`), путь настроек (`SettingsResolver` грузит зависимости по именам и корректно сообщает о циклах),
`LootSettings.REWARD = stick` (поведение апстрима, вынесено в известные ограничения, а не в баг),
`Wood.applyType` (мёртвый код, нигде не вызывается).

Проверка: 38 тестов (35 прошли, 3 скипнуты), синтаксический разбор всех исходников — 0 ошибок.

## 15. Синхронизация с апстримом: релиз `1.6.7-GTNH`

Проверка от 2026-12-28. Сравнение делалось по деревьям файлов, а не по номерам версий:

| Что сравнивалось | Команда | Результат |
|---|---|---|
| Наша база и тег апстрима | `git diff --stat 978d2fb upstream-1.6.7 -- src build.gradle dependencies.gradle repositories.gradle gradle.properties settings.gradle gradle/` | пусто — ни одного отличия в исходниках и сборке |
| Вся база против тега | `git diff --stat 978d2fb upstream-1.6.7` | отличаются только два служебных workflow-файла (`.github/workflows/label-test*.yml`), которые есть на `master`, но не попали в релизную ветку |
| Верхушка `master` апстрима | `git rev-parse upstream/master` | `978d2fb` — ровно тот коммит, от которого сделана наша ветка |

Содержимое релиза `1.6.7-GTNH` — это единственный PR (#12: «Load settings at server start and skip invalid
dimensions early», он же #11) плюс обновление buildscript. Обе части уже присутствуют:

- загрузка настроек на старте сервера — `Roguelike.serverStart(...)` вызывает `Dungeon.getSettingsResolver()`;
- проверка измерения выполняется **до** проверки биомов — `SpawnCriteria.isValid` начинается с
  `if (!this.isValidDimension(editor.getDimension())) return false;` (это и было сутью #12: раньше тест биома
  мог сгенерировать чанк в запрещённом измерении);
- версия buildscript (`gradle.properties`, wrapper, `settings.gradle`) совпадает с тегом.

Вывод: переносить нечего, наш `main` строго новее — он содержит ещё и правки проходов 1–6 (`v1`…`v7`).
При следующем релизе апстрима проверку повторить тем же `git diff` по деревьям.
