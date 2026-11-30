# CLAUDE.md

Плагин **Mercurial Port** (репозиторий `Narzaru/MercurialPort`, артефакт `mercurial-port`) —
инструменты Mercurial для JetBrains IDE (используется в Rider).

## Сборка и проверка

```bash
./gradlew compileKotlin     # быстрая проверка компиляции
./gradlew test              # юнит-тесты (нужна сеть: junit и test-framework не в репозитории)
./gradlew buildPlugin       # артефакт build/distributions/mercurial-port-<version>.zip
./gradlew runIde            # запуск IDE с плагином
```

Версия задаётся в `gradle.properties`, целевая платформа — `intellijIdea("2025.3")` в
`build.gradle.kts`, версия Gradle-плагина платформы — в `settings.gradle.kts`.

Сборка для установки — через скрипт:

```powershell
.\build-plugin.ps1 -Version 1.0.8  # версия явно
.\build-plugin.ps1 -SkipBump       # та же версия, если она уже поднята
.\build-plugin.ps1                 # patch +1 и buildPlugin
```

Версия в `gradle.properties` держится **на единицу больше залитой на GitHub** — это номер
готовящегося релиза, того, что сейчас в `[Unreleased]` в CHANGELOG.

Сборка после правок делается **в фоне** и **первым делом**: как только код компилируется,
запускается сборка, а CHANGELOG и этот файл правятся уже пока она идёт.

`compileKotlin` артефакт **не** обновляет: если правки проверяются в установленном плагине, нужен
`buildPlugin`.

Установка для проверки: `Settings → Plugins → ⚙ → Install Plugin from Disk…` → zip из
`build/distributions`, затем перезапуск IDE.

Ошибки времени выполнения — в `%LOCALAPPDATA%\JetBrains\Rider<версия>\log\idea.log`.

## Структура

Корень пакетов — `com.narzaru.mercurial`.

| Пакет | Содержимое |
|---|---|
| `hg` | Запуск `hg`, разбор и декодирование вывода, пути, настройки плагина |
| `changes` | Тул-окно **Hg Changes** — дерево изменений, ревью-отметки, TODO-режим |
| `diff` | Дифф-вкладки плагина (`HgDiffTabManager`) |
| `history` | Тул-окно **Hg File History** — `hg log -f` по файлу |
| `review` | Движок «как в Upsource»: файлы, стороны и показываемые ханки для набора ревизий (`ReviewChanges`) |
| `export` | Действия «Hg Export» в меню Tools |
| `status` | Статусы файлов вне тул-окна — буква состояния в заголовке вкладки редактора |
| `model` | Модели данных: строка списка `HgChangeRow` — файл `HgFileItem` или TODO `HgTodoItem`, статус `HgFileStatus`, `HgDiffStat`, режимы |

Регистрация тул-окон, страницы настроек и действий — `src/main/resources/META-INF/plugin.xml`.

Панели (`HgChangesPanel`, `HgFileHistoryPanel`) отвечают только за UI и оркестровку. Всё, что можно
проверить без запущенной IDE, вынесено отдельно и покрыто тестами в `src/test/kotlin`:

- разбор вывода `hg` — `HgStatusParser`, `HgDiffStatParser` (± и хэш диффа файла),
  `HgLogParser`, `HgOutputDecoder`, заголовок `diff --git` — `HgGitHeader`;
- пути — `HgPaths`;
- ревью-отметки — `ReviewState` (ключ: ветка + путь + хэш диффа, отложенные отметки до прихода
  хэша), `ReviewMarks` (хранение по веткам с LRU, за интерфейсом `ReviewMarksStore`, который
  реализует `ChangesSettings`), `DiffStatsPlan.diffHashes`; неотслеживаемый файл (`?`) в `hg diff`
  не попадает, его хэш — хэш содержимого с диска, а `+N` — число строк, посчитанные за одно чтение
  (`HgContentHash` → `HgContentStat`, префикс `c:`, признак `HgFileItem.isCountedFromContent`, выбор файлов —
  `DiffStatsPlan.isHashedByContent`, частичный пересчёт без запуска `hg` — `PartialStatsPlan`);
- состояние окна изменений — `PathFilter`, `ChangesSettings`, `StatusTextFormatter`, `BranchScope`,
  `BranchRevisions`, revset выбранных ревизий — `SelectionRevsets`, отказ от слишком больших веток
  (по числу ревизий, без лишнего запуска `hg`) — `BranchSizeGuard`, выбор строки открытого файла —
  `OpenedFileRow`, ключи файлов — `FileKeys`, LRU хранимого — `RecentKeys`, `RevisionOverrides`;
- поле ветки — `BranchReloadPlan` (когда перезагружать при вводе), `BranchChoices` (когда заново
  спрашивать список), `BranchSuggestions` (фильтр и порядок подсказок), `HgOpenBranches` (`default`
  и открытые ветки, не влитые в него);
- реакция на изменения файлов — `FileChangeCoordinator` (события → команды, панель их исполняет);
  пересчёт ± — `StatsScheduler` (что и когда считать) и `DiffStatsLoader` (запуск `hg diff`);
- пул command server — `HgServerPool` (очередь ожидания по приходу, аренда, остановка),
  `HgServerWait`;
- окно истории — `HistoryFollowPlan` (следование за редактором), `HistoryRenameTrail`,
  `HistoryDiffSelection`;
- сборка диффа — `HgPatchApplier`, `FragmentScope`;
- стороны диффа для сравнения — `DiffSidesReader` (из каких ревизий собираются стороны), сам запрос
  и его кэши — `ChangesDiffSource`;
- дифф файла по F4 — `ShowHgDiffPlan`, `CaretTransfer`;
- движок «как в Upsource» (пакет `review`) — набор файлов `ReviewFileSet`, граф ревизий
  `ReviewLog`, разметка строк по шагам и скрытие ханков `ReviewAttribution`/`ReviewHunks`,
  сравнение строк как в Upsource 2020.1 (сначала без пробелов, затем отличия в пробелах отдельно) —
  `ReviewLineDiff`; встраивание в `Changesets` — `ChangesetsReview` (набор ревизий со слияниями,
  строки списка, ± и хэш из показанных ханков), выбор движка в настройках — `ChangesetsDiffControls`;
- настройки, по которым живёт страница — `HgSettings`.

Сверка движка `review` с настоящим Upsource не входит в обычный прогон: тест
`ReviewChangesValidation` запускается только при заданной переменной `UPSOURCE_LIKE_VALIDATE`
(JSON с путём к клону и ревизиями ревью) и пишет результаты для внешнего скрипта сравнения. Данные
компании — код, пути, номера ревью — в репозиторий не попадают: тесты только синтетические.
- дерево и отрисовка — `ChangesTreeBuilder`, `UnreviewedDirs`, `ChangesTreeRenderers`, `TextFitter`.

Новую логику имеет смысл добавлять туда же, а не в панель: внутри Swing-компонента её не вызвать
из теста.

## Стиль

- **Всё в коде — по-английски**: идентификаторы, строки интерфейса (подписи и подсказки действий,
  диалоги, статусы, страница настроек), CHANGELOG. Русский остаётся только в переписке и в этом
  файле.
- **Комментарии в коде не пишутся.** Ни поясняющие, ни KDoc, ни заголовки секций. Если строку
  нельзя понять без комментария — переписывается строка (имя, выделенная функция), а не
  добавляется комментарий.
- CHANGELOG ведётся в разделе `[Unreleased]` (`Added` / `Changed`), короткими записями по сути:
  без примеров, цифр и имён файлов из отладки.
