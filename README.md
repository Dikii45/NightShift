# Ночная смена (NightShift)

Уютная пиксельная игра про ночного кассира с сюжетом на 13 ночей. Сделана на [libGDX](https://libgdx.com/),
выходит на [Яндекс Играх](https://yandex.ru/games/).

## Модули

- `core` — вся игра: магазин, сюжет, рисование, звуки.
- `lwjgl3` — версия для Windows: удобно проверять игру.
- `web` — версия для браузера (Яндекс Игры). Java переводится в JavaScript через
  [gdx-teavm](https://github.com/xpenatan/gdx-teavm). Связь с Yandex Games SDK — `web/webapp/yandex.js`.

## Команды

- `./gradlew :lwjgl3:run` — запустить на компьютере.
- `./gradlew :lwjgl3:packageWinX64` — собрать exe для Windows (`lwjgl3/build/construo/dist`).
- `./gradlew :web:gdx_teavm_web_js_run` — собрать веб-версию и открыть её на http://localhost:8080.
- `./gradlew :web:yandexZip` — архив для загрузки в Яндекс Игры: `web/build/yandex/NightShift-yandex.zip`.
- `./gradlew :lwjgl3:bakeSounds` — заново сделать звуки из `Sounds.synth` в `assets/sfx` (после правки звуков).
- `./gradlew :core:test` — тесты: концовки, сохранения и 40 случайных прохождений сюжета от начала до конца.
  Отчёт: `core/build/reports/tests/test/index.html`.
- `run-web.bat` — двойной щелчок: собрать веб-версию и открыть её в браузере.

## Автопроверка

При каждом пуше GitHub (`.github/workflows/build.yml`) сам гоняет тесты, собирает версию для Windows и веб-версию.
Архив для Яндекс Игр после каждой сборки лежит на GitHub: Actions → сборка → Artifacts → `NightShift-yandex`.

Для друзей-тестеров та же веб-версия сама выкладывается на itch.io (страница-черновик, видна только по секретной ссылке),
если в репозитории (Settings → Secrets and variables → Actions) есть секрет `BUTLER_API_KEY` (ключ с itch.io/user/settings/api-keys)
и переменная `ITCH_GAME` (например `dikii45/nightshift`).

## Документы

- `docs/STORY_MAP.html` — схема сюжета: ночи, выборы, концовки.
- `docs/STORY.md` — исходный сценарий.
- `assets/README.txt` — откуда музыка и шрифт и по каким лицензиям.
