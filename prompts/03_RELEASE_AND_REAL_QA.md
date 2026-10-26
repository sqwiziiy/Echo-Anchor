# CODEX TASK 03 — Довести Echo Anchor 2.0 до релиза, а не до «BUILD SUCCESSFUL»

Работай **в существующем проекте** `/home/mentality/Scripts/EchoAnchor.jar/`, в том же Git/рабочем контексте, исходя из выполненных Stage 01–02 и `prompts/DESIGN_BIBLE.md`. Не начинай заново, не стирай пользовательские изменения. Твоя цель — **готовый и честно проверенный релиз для Minecraft 26.3 Fabric**.

## 1. Аудит перед тестами

- Проверь `git diff`, архитектуру, импорты client/server, Mixins, зависимости и ресурсы. **Никакого registry-freeze / bootstrap хака.** Полный внешний Fabric API, без bundled copies модулей, создающих конфликты. Лимиты на память/частицы/сети.
- Убери `TODO`, debug logs, грубые временные fallback assets, obsolete config, тестовый автозапуск из production. Исправь ошибки, а не скрывай логирование.
- Убедись, что cleanup работает в случае GUI close, world change, death, logout, reconnect, unloaded chunk, server restart, player collision, occupied anchor point, world border.
- Никакой старой ошибки: `Registry is already frozen`; никакого rejoin bypass кулдауна.

## 2. Прогони реальные тесты

**Обязательно:**

```bash
./gradlew --no-daemon clean test build
```

- Unit tests на state machine (запись, rewind, cooldown, death rescue, collisions, разные игроки, сохранение cooldown после restart).
- Верификация итогового JAR: `unzip -t`, `jar tf`, `fabric.mod.json`, assets, recipe, lang, textures, OGG, sound registry, icon, proper version metadata, никаких лишних bundled Fabric API.
- Dedicated server 26.3 + соответствующий loader + **полный Fabric API**, без Forge/NeoForge. Загрузи реальный **production JAR**, не dev classes. Зафиксируй команды, список модов, рецепты и результат загрузки, краши/ошибки.
- **Клиент Minecraft 26.3**: если GUI доступен, запусти настоящий тест-клиент с обычным Fabric API и модом, зайди в мир, проверь `/give @s echo_anchor:echo_anchor`, крафт, инвентарь, запись 16 s, перемотку >1 s, видимые эффекты, звук, HUD, escape после unsafe rewind, auto rescue. По возможности проверь совместимость с Sodium, Iris, Lithium, ModernFix (не меняя реальный пользовательский профиль Prism).
- Если GUI недоступен, **НЕ называй клиент проверенным**; подготовь инструкции для ручного тестирования + команды сбора логов, отметь это как release blocker или обоснованное ограничение.
- Если есть возможность, два test-клиента: один видит чужое эхо/эффекты. Игровую механику с server-authoritative состоянием проверь под лагом/повторными пакетами.

## 3. Обязательные сценарии ручного QA

| Тест | Ожидаемое поведение |
|---|---|
| ПКМ, бежать 15 блоков, ПКМ | игрок **движется назад 1.5–2.5 с**, не мгновенно телепортируется |
| Нажатие на кулдауне | никаких дополнительных rewind, ясная индикация |
| Rejoin сразу после rewind | cooldown сохранился |
| Restart server сразу после rewind | cooldown сохранился по заранее принятой модели времени |
| Убрать/поставить блок на пути | не застрять в блоках, fallback/cancel |
| Лава и падение | нет free death loops / teleport into lava |
| Dimension switch | состояние и эффекты очищаются корректно |
| Fatal damage во время записи | защита один раз, корректная позиция и здоровье |
| Два игрока | независимые буферы и эффекты, без рассинхрона |
| Клиент с Iris/Sodium | нет загрузочного краша, UI/FX корректны |
| Отключить FX | gameplay работает, HUD остаётся читаемым |
| Dedicated server | никакого client-only class loading |
| Русский/английский | правильные локализации |

## 4. Разбор реальных проблем

Для каждого провалившегося теста: зафиксировать воспроизводимые условия, stack trace, root cause, исправление, отдельный regression test, повторный прогон. Скопировать причину **в `docs/QA_BUGS_FIXED.md`**, не просто «исправлено». Не выдавать возможное решение за проверенное. Не выпускать JAR с критическим крашем или сломанной основной механикой.

## 5. Итоговые deliverables

Создай в `dist/`:
- `EchoAnchor-2.0.0+mc26.3-fabric.jar` — реальный production build, максимум один утверждённый релизный JAR для версии;
- `README_INSTALL.txt` — что установить: Fabric Loader, Fabric API, Java25, мод, как выдать предмет и проверить;
- `SHA256SUMS.txt` — хэши готовых JAR;
- `CHANGELOG.md` — отличие от 1.0.1;
- `TEST_REPORT.md` — честная матрица unit/server/client/compat (PASS/FAIL/NOT TESTED), фактические команды, версии, логи и непроверенные моменты;
- `KNOWN_ISSUES.md` — реальные оставшиеся вопросы и workaround.

Обнови README и docs, очисти временные файлы в `dist/`, не удаляя пользовательские артефакты без предупреждения. В финальном ответе покажи точный абсолютный путь и размер JAR, результаты тестов и ограничения. Если клиент реально не проверен, так и напиши — файл всё равно можно передать на ручную проверку, но нельзя утверждать, что релиз полностью протестирован.

**Начинай прямо сейчас с проверки текущего кода и `./gradlew clean test build`, затем переходи к production smoke.**
