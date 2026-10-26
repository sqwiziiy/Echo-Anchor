# CODEX TASK 04 — бэкпорт Echo Anchor 2 с 26.3 на 1.21.11, 1.21.1, затем 1.20.1

**Начни только после стабильного Stage 03** в `/home/mentality/Scripts/EchoAnchor.jar/`. Прежде прочитай `prompts/DESIGN_BIBLE.md`, `docs/ARCHITECTURE.md`, `dist/TEST_REPORT.md`, последнюю стабильную ветку/коммит. Сохрани полноценный 26.3 build: это мастер-версия, которую **не ломаем ради старых**.

## Общий принцип

Реализовать **отдельные версии Fabric для Minecraft 1.21.11, 1.21.1 и по возможности 1.20.1**. Если старый API требует отличий, сделать тонкий platform adapter и отдельные ресурсы. **Не** делать universal JAR на все версии. Сохранить `modid echo_anchor`, основные эффекты, gameplay, записи и cooldown. Изолировать классы, несовместимые между mapping/API версиями.

Важная особенность: Minecraft **26.3 необфусцирован**, а **1.21.11 — ещё обфусцированная версия**; Fabric Loom/remapping нужны. Не копировать напрямую fully-qualified 26.3 классы, обращаясь с ними как с identically-mapped API. Изучи официальную статью https://docs.fabricmc.net/develop/porting/mappings/ и соответствующие Fabric версии.

## 0. Стабильная структура и защита релиза

- Перед портированием зафиксировать проверенный commit/tag `v2.0.0-mc26.3` (если есть Git), проверить, что исходный production JAR и `dist/TEST_REPORT.md` существуют.
- Разделить `common` (pure Java, желательно `--release 17`: bounded trajectory, state machine, cooldown policy, replay interpolation, config model, тесты) и per-version Fabric modules; не переусложнять Gradle. Можно сделать проекты `ports/1.21.11/`, `ports/1.21.1/`, `ports/1.20.1/` со своими Gradle wrappers, если это надёжнее, чем конфликтующие плагины в едином Gradle multi-project. Писать точные команды build для каждого.
- Отдельные ресурсы для несовместимых JSON форматов (models/items/recipes), общий art/audio only там, где формат совместим. `java 25` для 26.3; `java 21` для 1.21.x если подтверждено; `java 17` для 1.20.1. Не использовать классы Java25 в common.

## 1. Сначала 1.21.11 (обязательно)

- Получи совместимые Minecraft/Fabric Loader/Loom/Fabric API из официальных источников, документируй `docs/PORTING_MATRIX.md` с версиями.
- Замени API/названия классов, packet handlers, Mixin targets, renderer/particles, item registration и data files на совместимые. Не применяй workaround, который отключает чужие реестры или отключает Fabric API.
- Пересобери, протестируй `./gradlew clean test build`, dev server, production dedicated server + real JAR. Если GUI есть — реальный client + rewind, HUD, sounds, ghost.
- Файл `dist/EchoAnchor-2.0.0+mc1.21.11-fabric.jar` + `dist/tests/1.21.11.md`.

## 2. Затем 1.21.1 (обязательно после 1.21.11)

- Отдельный source set/subproject/Gradle wrapper; адаптируй item renderer/data schema, networking, registration, creative tabs. Проверяй конкретные версии и remapping.
- Поддержка основного gameplay, HUD и звука должна остаться. Не вырезай rewind, заменяя мгновенным teleport только для упрощения.
- Файл `dist/EchoAnchor-2.0.0+mc1.21.1-fabric.jar` + тест-отчёт.

## 3. Опционально 1.20.1 (бонус/«для галочки»)

- Java 17, отдельная поддерживаемая Fabric API + Loader, старые NBT/item data и другие форматы. Документируй существенные отличия.
- Если полный Decoy renderer на этой версии требует серьёзной переработки, допустим упрощённый ghost VFX; **основа (запись + реальное движение rewind + cooldown + безопасное спасение) остаётся обязательной**.
- Если технические блокеры реальны, не ломай 26.3/1.21.x и не выдавай неработающий JAR как успешный. Отчёт с точными блокерами и незавершённым статусом вместо фейкового релиза.
- Файл `dist/EchoAnchor-2.0.0+mc1.20.1-fabric.jar` **только если реально собран и tested**.

## 4. Независимая проверка ВСЕХ артефактов

- На каждую версию собственный `fabric.mod.json` с верными диапазонами Minecraft, fabricloader/java/fabric-api — 26.3-JAR не должен считаться совместимым с 1.21.11.
- Выдать self-contained gameplay без bundled Fabric API и с отдельным нормальным dependency; не встраивать несовместимые API версии в JAR.
- Прогнать для каждого JAR: build/tests, `unzip -t`, server with full API, client if available, item texture, OGG, recipe, sounds, basic use/replay/rescue. Проверить отдельные worlds, не reuse уровни между версиями без резервной копии.
- Автоматическая матрица состояния, например:

| Версия | Build | Dev server | Production server | Client | Effects | Notes |
|---|---|---|---|---|---|---|
| 26.3 | ... | ... | ... | ... | ... | ... |
| 1.21.11 | ... | ... | ... | ... | ... | ... |
| 1.21.1 | ... | ... | ... | ... | ... | ... |
| 1.20.1 | ... | ... | ... | ... | ... | ... |

- В `dist/README_INSTALL.txt` укажи, какой файл ставить на какую версию, что нужен Fabric API, какой JDK; `dist/SHA256SUMS.txt` с sha256 каждого готового JAR.

**Не прекращай работу после первого compile fail.** Ищи официальные API/examples и чини. При непоправимом ограничении продолжи на следующей версии только если это не вредит общей кодовой базе. На выходе перечисли **только действительно созданные и проверенные JAR**, проблемам дай ясный статус. Не редактировать установленную пользовательскую Prism-сборку.
