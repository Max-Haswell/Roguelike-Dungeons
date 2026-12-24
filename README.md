# Roguelike Dungeons (1.7.10)

Порт мода *Roguelike Dungeons* на Minecraft **1.7.10 / Forge 10.13.4.1614** (сборка по конвенциям
GTNewHorizons). Мод добавляет в мир процедурно генерируемые многоуровневые подземелья: башню на поверхности,
несколько уровней с комнатами, коридорами, секретными комнатами, спавнерами и сундуками с лутом.

## Сборка

Нужен JDK 8+ и интернет (зависимости тянутся из Maven GTNH).

```bash
./gradlew build          # jar в build/libs
./gradlew runClient      # тестовый клиент
./gradlew runServer      # тестовый сервер
./gradlew spotlessApply  # форматирование (Spotless/Checkstyle из GTNH-конвенции)
```

Версия мода подставляется в сгенерированный класс `greymerk.roguelike.RLDTags` во время сборки, поэтому
«голый» `javac` по исходникам без Gradle не сработает.

## Конфигурация

Файл: `config/roguelike_dungeons/roguelike.cfg` (создаётся при первом запуске).

| Ключ | По умолчанию | Описание |
|------|--------------|----------|
| `doNaturalSpawn` | `true` | Включает естественную генерацию подземелий |
| `spawnFrequency` | `10` | Частота генерации (больше — чаще) |
| `levelRange` | `80` | Радиус уровня подземелья в блоках |
| `levelMaxRooms` | `30` | Максимум комнат на уровень (минимум 2) |
| `levelScatter` | `10` | «Разброс» расположения комнат (минимум 1) |
| `upperLimit` / `lowerLimit` | `100` / `60` | Вертикальный диапазон поиска поверхности |
| `doNoveltySpawn` | `true` | Разрешает тематические (novelty) подземелья по биомам |
| `dimensionWL` / `dimensionBL` | `0` / — | Белый/чёрный списки измерений |
| `generous` | `true` | Больше лута |
| `looting` | `0.085` | Шанс дропа экипировки мобов |
| `rogueSpawners` | `true` | Спавнеры с экипированными мобами |
| `preciousBlocks` | `true` | Драгоценные блоки в постройках |
| `deferDungeonGeneration` | `true` | Строить подземелье в тике сервера, а не во время populate чанка |

Команды (требуют уровень оператора 2): `/roguelike dungeon <x> <z> [setting]`, `/roguelike dungeon here|nearby [n]`,
`/roguelike settings reload|list`, `/roguelike config reload`, `/roguelike give <novelty>`, `/roguelike dim`,
`/roguelike citadel <x> <z>`.

## Кастомные подземелья

Каталог `config/roguelike_dungeons/settings` создаётся автоматически. Каждый `*.json` в нём — отдельное
подземелье (или переопределение), формат описан в [docs/settings.md](docs/settings.md).

## Релизы

Текущий релиз: [v3](https://github.com/Max-Haswell/Roguelike-Dungeons/releases/tag/v3).

Версия мода берётся из имени git-тега: на теге GitHub Actions выполняет `assemble` и создаёт релиз.
В релиз попадает ровно один файл — игровой jar `Roguelike.Dungeons-<тег>.jar`; `-dev.jar` и `-sources.jar`
собираются локально, но не публикуются (sources вообще не собирается: `noPublishedSources = true`).
Порядок выпуска:

```bash
git commit -am "..."                  # изменения
git push origin <ветка>               # ветка
git tag -a v4 -m "Roguelike Dungeons v4"
git push origin refs/tags/v4          # запускает workflow "Release tagged build"
```

* Схема нумерации — сквозной счётчик релизов: `v1`, `v2`, `v3`, … (каждый следующий релиз = +1,
  без `major.minor`). Суффиксы `-snapshot`/`-pre` помечают релиз как предрелиз.
* Текст заметок берётся из `.changelogs/<тег>.md`, иначе GitHub генерирует его сам. Формат заметок:
  сразу таблица изменений (`#` / описание / коммит), без заголовка и вводной строки → «Установка» по шагам.
  Больше в тело релиза ничего не добавляем: ни пояснений про артефакты сборки, ни известных ограничений,
  ни ссылок на `ANALYSIS.md` (ограничения живут в `ANALYSIS.md` и README). Подробный разбор правок в релиз **не выносим** (описание растягивается),
  он живёт в `ANALYSIS.md`; строки таблицы — одна короткая формулировка на коммит.
  Заголовок в тексте не дублируется — имя релиза задаётся полем title. Образец — `.changelogs/v3.md`.
* Workflow свой (`.github/workflows/release-tags.yml`), а не переиспользуемый из GTNH: он сам выбирает, что
  приложить к релизу. Публикации в Maven/Modrinth/CurseForge в нём нет — при необходимости добавим.
* `acceptableRemoteVersions = "*"`, зависимостей и API-пакета нет — строка версии свободна, другие моды на неё не опираются.

## Тесты

```bash
./gradlew test        # headless-тесты, отчёт в build/reports/tests/test/index.html
```

`src/test` содержит headless-стенд: `InMemoryWorldEditor` хранит мир в `HashMap` и повторяет семантику
`WorldEditor` (высота постройки, `fillAir`/`replaceSolid`, сундуки и спавнеры с tile entity). На нём работают
smoke-тесты генераторов (`LevelGeneratorSmokeTest`), формы (`RectHollow`/`RectSolid`), лут и сундуки, MST и
фабрика комнат.

Часть тестов требует инициализированных реестров Minecraft (реальные `Blocks`/`Items`). В 1.7.10 они создаются
в `net.minecraft.init.Bootstrap` во время запуска Forge, поэтому в обычной JUnit-JVM такие тесты помечаются
skipped (`MinecraftTest.requireMinecraft()`), а не падают. Чистая логика (`Coord`, `Cardinal`, формы-итераторы,
парсер конфига, MST, фабрика комнат) проверяется всегда.

CI (`.github/workflows/build-and-test.yml`) собирает мод и гоняет тесты на каждый пуш в любую ветку; итог и
падения публикуются аннотациями check-run.

## Известные ограничения

* Генерация подземелья — тяжёлая синхронная операция. С `deferDungeonGeneration` она выполняется по одному
  подземелью за тик (вне populate чанка), что убирает каскадную генерацию чанков, но не делает её бесплатной.
* Автотестов нет; изменения в генераторах проверяются в игре (`/roguelike dungeon nearby`).
