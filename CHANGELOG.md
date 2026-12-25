# Changelog

Версия, изменения. Тексты для игроков здесь черновые, пока автор их не одобрит.

## 0.2.26 (25.12.2026)

* Уведомление поверх открытого окна команды стоит внизу и не закрывает вкладки.
* Значки «что открывает союз» не задевают длинное название команды.
* В ленте у событий без значка нет пустого тёмного квадрата.
* EN: A notice over the open team window sits at the bottom and no longer covers the tabs. The icons of what an alliance opens keep clear of a long team name. Feed events without an icon no longer show an empty dark square.

## 0.2.25 (25.12.2026)

* Союз показывает, что открывает: у каждой команды в «Союзниках» и «Других командах» три значка (сундуки, двери, стройка), зелёные открыты, закрытые перечёркнуты. Над списком такие же для вашей земли. Берутся из прав земли, нужен RYSClaims 0.2.18.
* «Скрывать мои координаты» действует и на карту RYSMap 0.2.30.
* Пишешь в канал команды, а в сети никого: сообщение ложится в ленту, и товарищ при входе видит число таких сообщений. Хранятся последние 20 за неделю.
* Администратор меняет лидера команды: кнопка «Лидер» в «Командах сервера». Прежний лидер становится офицером, запись остаётся в ленте команды и в логе сервера.
* У «С нуля» в приглашении есть подсказка, а уведомления, пришедшие за открытым окном, больше не вытесняют друг друга.
* Сменился UUID у игрока (`/rys player move`): место в команде, роль, заявки, метка гибели и личные настройки переходят на новый. Команда, союзы и земля остаются на месте. Если при замене уходит его прежняя команда из одного, её метки, записи и дела достаются команде, с которой он переезжает.
* Нужен RYSCore 1.34.1.
* EN: An alliance shows what it opens: every team under "Allies" and "Other teams" has three icons (chests, doors, building), green means open, crossed out means closed. The same icons above the list show your own land. They come from the land rights and need RYSClaims 0.2.18. "Hide my coordinates" now covers the RYSMap 0.2.30 map. If you write to the team channel while nobody else is online, the message goes to the feed, and teammates see how many are waiting when they join; the last 20 from the past week are kept. Admins can change a team's leader with the "Leader" button in the server teams window: the old leader becomes an officer, and the change stays in the team feed and the server log. "Keep separate" in an invite has a tooltip, and notices that arrive behind an open window no longer push each other out. When a player's UUID changes (`/rys player move`), their place in the team, role, requests, death mark and personal settings move to the new one; the team, its alliances and land stay as they are. If a one-player team of theirs is replaced, its marks, notes and tasks go to the team they move with. Requires RYSCore 1.34.1.

## 0.2.24 (25.12.2026)

* Вернуть можно любую свою распущенную команду, а не только последнюю: в окне без команды у каждой своя карточка с числом участников и кнопкой «Вернуть», в подсказке срок. Раньше новая команда на одного после выхода из неё закрывала дорогу к прежней.
* После отмены слияния у принявшей команды не остаётся дом той, что вливалась.
* Односторонние союзы, оставшиеся от возврата команды из архива, снимаются при запуске мира: бывший союзник больше не ходит по чужим правам, а союз можно предложить заново.
* EN: You can restore any team you disbanded, not just the last one: without a team, the window shows a card for each with its member count and a "Restore" button, and the tooltip says how long it stays available. Before, a new solo team you had left blocked the way back to the old one. After a merge is undone, the team that took the other in no longer keeps its home. One-sided alliances left by restoring a team are removed when the world starts, so the alliance can be offered again.

## 0.2.23 (24.12.2026)

* Вступаешь по заявке, и твой прогресс квестов переходит с тобой, как и по приглашению. Раньше заявка молча работала как «С нуля».
* Роль пропавшего лидера получает тот, кто сам играет: сейчас в сети или заходил в тот же срок. Раньше она могла достаться другому пропавшему. Гостю она не достаётся.
* Длинное сообщение в канал команды или союза больше не выкидывает с сервера.
* «Вернуть команду» предлагает ту, что распущена последней.
* Возвращённая команда заключает союзы заново: раньше она считала бывших союзников своими, а они её нет.
* Администратор: если все участники распущенной команды уже в других, «Вернуть» так и говорит, а запись остаётся в архиве.
* Слияние нельзя отменить, когда из одной из команд уже все вышли: её земля и казна достались бы никому.
* Угол карточки команды выбирается в одном месте, в окне «Расположение на экране». В настройках команды строка, которая его открывает. Выбранный раньше угол остаётся.
* EN: Joining by request brings your quest progress along, the same as accepting an invite. The role of an absent leader goes to someone who plays: online now or seen within the same time, never to a guest. A long message in the team or ally channel no longer disconnects you. "Restore team" offers the team disbanded last. A restored team makes its alliances anew. For admins: if every member of a disbanded team is already in another one, "Restore" says so and the record stays in the archive. A merge can't be undone once everyone from one of the teams has left. The corner of the team card is chosen in one place, the "HUD layout" window; a line in the team settings opens it, and the corner you chose before stays.

## 0.2.22 (24.12.2026)

* Кнопка приглашения и клавиша «Без переноса» теперь «С нуля». Подсказка в окне команды говорит, что это значит: твой прогресс квестов не добавится к прогрессу команды.
* Лента: пропущенные события отмечены чертой «новое · 8» вместо отдельного блока с пересказом. Подпись источника стоит только у событий не от самой команды и только когда показаны все.
* Окно команды: подсказка про колесо и пинг под значком «i» в шапке. Окно без команды: нижняя строка убрана, про приглашение в чате говорит значок «i» у «Вступить в открытую».
* Нужно ядро RYSCore 1.31.1.
* EN: The feed marks what you missed with a "new · 8" line instead of a separate recap block. The source label stands only on events that are not from the team itself and only while all sources are shown. How to open the window and ping is under the "i" in the header, how to use a chat invite is under the "i" next to "Join an open team". "Keep separate" has a tooltip in the team window. Requires RYSCore 1.31.1.

## 0.2.21 (24.12.2026)

* Источники в ленте названы по-русски: «Квесты», «База», «Рецепты», «Команда». Кнопка у события и метки «В путь», как на карте; место на экране подписано «Место».
* Настройки понятнее: «Смена пропавшего лидера», «Свои видны в мире», «Пинг виден: 5 с». В приглашении клавиши написаны один раз, на кнопках.
* EN: The button next to an event or a mark is now "Route", as on the map. Clearer settings: "Replace an absent leader", "Teammates shown in the world", "Ping stays for". An invite names its keys once, on the buttons.

## 0.2.20 (24.12.2026)

* Окно администратора закрывается клавишей инвентаря (E), как и клавишей Esc. В окне команды E и Esc сначала закрывают список приглашения или меню участника, а потом само окно. Нужно ядро RYSCore 1.29.0.
* EN: The inventory key (E) now closes the admin window, just like Esc. In the team window E and Esc first close the invite list or a member's menu, then the window. Requires RYSCore 1.29.0.

## 0.2.19 (05.12.2026)

* Ядро RYSCore 1.23.0 (теперь нужно оно или новее). Для других модов: команда сообщает, кто из участников в сети (`TeamsApi.onlineMembers`, `anyOnline`), и присылает событие создания команды (`onCreated`): когда игрок создаёт команду, сервер заводит общую, команды переносятся из FTB Teams или лидер восстанавливает распущенную. Для игрока: окно «Расположение HUD» в колесе и окне «Клавиши», где карточку команды и виджеты других модов можно поставить в любой угол.
* EN: RYSCore 1.23.0 (now required). For other mods: a team reports which members are online (`TeamsApi.onlineMembers`, `anyOnline`) and sends a team-created event (`onCreated`) when a player creates a team, the server sets up the shared team, teams are imported from FTB Teams or a leader restores a disbanded team. For players: a "HUD layout" window in the wheel and the Keys window puts the team card and other mods' widgets into any corner.

## 0.2.18 (02.12.2026)

* Ядро RYSCore больше не вложено в jar мода: теперь это отдельный обязательный мод-библиотека. Положите jar RYSCore (1.18.0 или новее) в `mods` рядом с модом; без него NeoForge при запуске сообщит, что не хватает RYSCore. Больше ничего не менялось.
* EN: The core library is now a separate required mod: RYSCore is no longer bundled in this jar. Put RYSCore (1.18.0 or newer) into `mods` next to this mod; without it NeoForge stops at launch and names the missing mod. Nothing else changed.

## 0.2.17 (24.11.2026)

* Ядро RYSCore 1.18.0: в теме Vanilla Refined подсказки светлые, в цвет окна, вместо почти чёрных с фиолетовой рамкой; у переключателей с вариантами («Тема», «Размер интерфейса») выбранный вариант стоит с равным отступом со всех сторон на любом масштабе.
* EN: RYSCore 1.18.0: tooltips in the Vanilla Refined theme are light, in the window's colours, instead of near-black with a purple border; the selected option of a segmented switch ("Theme", "Interface size") sits with an equal inset on all sides at any scale.

## 0.2.16 (24.11.2026)

* Ядро RYSCore 1.17.3: поля ввода в теме Vanilla Refined рисуются в кегле подписей, а не крупным шрифтом игры; курсор виден на чёрном поле.
* EN: RYSCore 1.17.3: text fields in the Vanilla Refined theme use the size of the labels instead of the game's large font; the caret shows on the black field.

## 0.2.15 (24.11.2026)

* Иконка мода (витраж «Роза») в списке модов игры; файл иконки для страницы CurseForge лежит в `docs/icon-400.png`.
* EN: Mod icon (stained-glass "Rose") shown in the in-game mod list; a 400x400 icon for the CurseForge page is in `docs/icon-400.png`.

## 0.2.14 (23.11.2026)

* Ядро RYSCore 1.17.2: цифры клавиш у секторов колеса плашками, вкладки колец «Моё | Оператор» больше не наезжают на цифру «1».
* EN: RYSCore 1.17.2: wheel sector keys drawn as key caps, ring tabs no longer overlap the "1".

## 0.2.13 (23.11.2026)

* Ядро RYSCore 1.17.1 (подписи клавиш и кнопок мыши по языку игры).
* Отчёт переезда с FTB Teams идёт ключами языка с английским запасом (`rysteams.migrate.*`, en и ru).
* Метка источника в ленте команды «Scope» теперь «RYSIndex».
* Логи и сообщения об ошибках по-английски. Убраны 9 неиспользуемых ключей языка.
* EN: RYSCore 1.17.1. The FTB Teams migration report uses lang keys with an English fallback. The feed source label "Scope" is now "RYSIndex". Logs and exceptions are in English. 9 unused lang keys removed.

## 0.2.12 (20.11.2026)

* Окно команды больше без клавиши по умолчанию (G делят Curios и ещё семь модов сборки). Окно открывается с панели семьи и из колеса, клавишу можно назначить в управлении. Подсказки на карточке команды и в окне называют клавишу, только если она назначена.
* Ядро 1.17.0: у тех, кто уже играл, прежние умолчания G, V и U оставались в `options.txt`, и снятие клавиш 0.2.7 до них не доходило. Теперь ядро один раз снимает их, если там всё ещё прежнее умолчание; своё назначение игрока не трогается.
* Уведомления семьи (ядро 1.17.0) больше не ложатся на миникарту: по умолчанию справа под ней, выезжают сверху.
* RU: окно команды теперь без клавиши по умолчанию, открывается с панели семьи и из колеса (Ё). Клавишу можно назначить в Управлении.
* EN: The team window no longer has a default key; open it from the family panel or the wheel. Bind a key in Controls if you like.

## 0.2.11 (20.11.2026)

* Ядро 1.16.0 внутри jar: колесо действий с подменю сбоку и подписями в середине. Пинги открываются наведением только в режиме колеса «по зажатию», в режиме «по нажатию» по клику.
* Короткое имя «Пинг» (EN «Ping») для тесного сектора колеса.

## 0.2.10 (19.11.2026)

* Ядро 1.15.5 внутри jar, в jar лежат LICENSE и NOTICE (код под MPL-2.0). Поведение мода не менялось.

## 0.2.9 (19.11.2026)

Отзыв автора о карте 19.11.

* Пинги в меню правой кнопки карты лежат в подменю «Пинг ›» (`MapApi.PING_GROUP`, ядро 1.15.4) с короткими подписями: «Сюда», «Опасно», «Ресурс», «Помогите».
* «Метка команды здесь» стоит рядом с «Точка здесь» и «Метка на 10 минут».

## 0.2.8 (черновик)

Ночные проверки 19.11 (`_shared/_audit/night-tests-2026-11-19.md`, ошибка 5).

- Ядро 1.15.1: у приглашения в команду отсчёт срока («4:57») стоит в шапке карточки справа от имени и больше не ложится на плашку N кнопки «Отказать».
- Сценарий `duo`: перед снимком приглашения карточки уведомлений не чистятся, иначе Y ядра не на что отвечать.

Черновик для игроков:
- RU: у приглашения в команду время до конца видно в шапке карточки, оно больше не наезжает на кнопку «Отказать».
- EN: The team invite shows its time left in the card's header; it no longer overlaps the Decline button.

## 0.2.7 (черновик)

Разбор логики 19.11 (`_shared/_audit/logic-review-2026-11-19.md`, раздел 5, RYSTeams).

- Пинг (V) и «С нуля» (U) больше без клавиши по умолчанию: V делят десять модов сборки, U четыре. Клавиша снята, назначить в Управлении. Пинг есть в колесе семьи (`rysteams:ping`, сектор открывает список видов: сюда, опасно, ресурс, помогите, метка) и на карте; «С нуля» остаётся кнопкой на приглашении. Подсказки на экране называют клавишу пинга, только если она назначена.
- Y больше не зовёт в команду игрока под прицелом, когда отвечать не на что: Y жмут ради других модов (способности Cataclysm), глядя на соседа, и приглашение уходило случайно. Пригласить можно в окне команды; на карточке игрока (Alt) плашки «Пригласить · Y» нет. Y и N по-прежнему отвечают на приглашение.
- Своя плитка «Команда» на панели семьи (`DockButton` `rysteams_team`, значок команды, клавиша окна G, вторая строка: команда и число игроков). Раньше команда приходила только кнопкой FTB Library через `/rysteams_open`, и без FTB Library её на панели не было. Кнопка FTB Library (`sidebar_buttons/team.json`) осталась для сборок, где панель семьи не стоит: при панели семьи она скрыта. Окно команды теперь есть и в колесе, в «Окнах».
- Сеть: лобби (все команды и все игроки в сети) ходит отдельным пакетом `lobby`, а не в каждом состоянии. На вход и выход игрока остальным уходит только строка `lobby_delta` (+игрок, −игрок), вошедшему лобби целиком; раньше каждый вход и выход слал всем полное состояние со всеми командами и игроками. Целиком всем лобби уходит, только когда меняется список команд или состав (создание, вступление, уход, роспуск). Сетевой формат изменился: сервер и клиент обновлять вместе.
- Быстрее проверки прав: `TeamsApi.can` ищет право по готовой таблице, а не перебором с копией списка и строчными буквами на каждый вызов; `TeamsApi.allies` отдаёт неизменяемый вид без копии. Их зовут проверки привата на каждое действие.
- События контракта для других модов (смена роли, союза, имени) сверяются только по изменённым командам и их союзникам, полный обход раз в минуту (раньше все команды каждую секунду).
- Ядро 1.15.0. Один пинг и один вид: пинг клавишей, из колеса и с карты идёт одним пакетом RYSTeams, в мире его рисует карта из общего списка пингов ядра (`world.Labels.ping`: кольцо, срок жизни как у пинга команды, общий лимит и отсечка подписей). Свой источник слоя пинги больше не отдаёт, `TeamHud` при карте в мире не рисует; без RYSMap пинг рисует RYSTeams, как раньше.

Черновик для игроков:
- RU: пинг и «С нуля» больше без клавиш по умолчанию (V и U заняты другими модами). Пинг в колесе семьи (Ё) и на карте; клавишу можно назначить в Управлении.
- EN: Ping and Fresh start no longer have default keys (V and U are taken by other mods). Ping is in the family wheel and on the map; bind a key in Controls if you like.
- RU: Y больше не приглашает игрока, на которого вы смотрите: пригласить можно в окне команды.
- EN: Y no longer invites the player you look at: invite from the team window.
- RU: у команды своя плитка на панели семьи слева от инвентаря.
- EN: The team has its own tile on the family panel left of the inventory.

## 0.2.6 (черновик)

- Команда на карте RYSMap (план карты, Т2). Слой «Команда»: пинги участников и союзников (поставленные клавишей V тоже), постоянные метки команды и участники, у которых задано «чем занят» (голова со статусом, только на большой карте). Клик по метке открывает панель: кто поставил, место, «Вести путь», «Убрать»; имя и место метки правятся из окна карты тем, у кого есть право на метки, и автором метки. Поиск карты находит метки по имени.
- Подписи в мире: пока стоит RYSMap, подписи пингов, меток и цели из ленты рисует карта (источник ядра `world.Labels`), свои подписи RYSTeams не рисует, чтобы не было двух на одном месте. Без RYSMap всё как раньше.
- Меню карты по правой кнопке: «Пинг: сюда / опасно / ресурс / помогите» (первый пункт заменяет пинг карты, id `rysmap:ping`) и «Метка команды здесь». Пинг и метка с карты ставятся в выбранное место, в том числе в другом измерении.
- «Кто видит» у метки команды: «Команда» или «Команда и союз». Открытая союзу метка видна союзникам на карте и в мире (только для чтения, цветом и именем своей команды) и находится поиском. Меняется в окне карты.
- Сервер: действия `ping` и `mark_add` принимают место и измерение (только существующее), новое действие `mark_edit` (имя и место; права как у удаления, метку гибели не правят).

Черновик для игроков:
- RU: команда на карте. Пинги, метки команды и статусы участников видны на карте, пинг и метку можно поставить с карты правой кнопкой, метку можно переименовать или передвинуть прямо на карте.
- EN: Your team on the map. Pings, team marks and members' statuses show on the map; right-click the map to ping or to set a team mark; a mark can be renamed or moved right on the map.

## 0.2.5 (черновик)

- Ядро 1.14.0. Клавиши «Принять» и «Отказать» (Y и N) переехали в ядро и отвечают на запросы всех модов семьи: приглашение в команду, запрос телепорта, вопросы окна «Сервер». В настройках управления они теперь в разделе «Семья RYS», свои клавиши RYSTeams `key.rysteams.accept` и `key.rysteams.decline` убраны. Кто переназначал Y или N, назначает заново там.
- Приглашение отвечает кнопками ядра «Принять Y» и «Отказать N» на уведомлении; «С нуля» остаётся на U. Если отвечать не на что, Y как раньше зовёт в команду игрока под прицелом.

Черновик для игроков:
- RU: клавиши «Принять» и «Отказать» (Y и N) теперь общие для всех модов RYS: настройки управления, раздел «Семья RYS». Если вы их переназначали, назначьте заново.
- EN: Accept and Decline keys (Y and N) are now shared by all RYS mods: Controls, "RYS family" section. If you had rebound them, rebind them there.

## 0.2.4 (черновик)

- Ядро 1.13.1: частичный перенос команд (файл одной команды FTB не прочитался) больше не отмечается сделанным. При следующем запуске сервера шаг `teams` идёт снова и добирает команды из починенных файлов, перенесённые не задваиваются; оператору строка в лог и в `world/rys/migrate-report.txt`.
- Союзники FTB переносятся. Команды, которые доверяли игрокам друг друга (ранг `ally`), становятся союзниками. Если доверяла только одна, вторая получает от неё предложение союза: союз в RYSTeams взаимный и дал бы права на её землю без её согласия. Союзник без команды остаётся строкой отчёта.

Черновик для игроков:
- RU: союзники из FTB Teams переезжают: взаимные союзники становятся союзниками, одностороннее доверие приходит предложением союза.
- EN: FTB Teams allies move over: mutual allies become allies, one-sided trust arrives as an alliance offer.

## 0.2.3 (черновик)

- Переезд команд с FTB Teams стал шагом `teams` общего переезда ядра (RYSCore 1.11, `migrate.Migrations`). В сборке с флагом `config/ryscore/migrate.json` он идёт сам при первом запуске сервера; без флага командой `/rys migrate run teams`, `/rysteams import ftb` или кнопкой на экране администратора. Копию файлов, отметку «сделано» и отчёт `[rys-migrate]` делает ядро.
- Своё не затирается. Команда, которая уже есть в RYSTeams, остаётся как есть, даже если в FTB у неё другой состав (разница пишется в отчёт). Игрок, который уже состоит в команде RYSTeams, там и остаётся, в переносимую команду он не попадает (конфликт в отчёте). Команда FTB, все игроки которой уже в командах RYSTeams, не создаётся. Повтор ничего не меняет.
- Файлы FTB читаются читателем ядра `migrate.Snbt`, свой читатель убран. Битый файл одной команды не мешает остальным: перенос отмечается «частично».
- Хранилище пишется на диск сразу после переноса, до отметки ядра.

Черновик для игроков:
- RU: команды FTB Teams переезжают в RYSTeams сами при первом запуске сервера после обновления. Команды, которые уже есть, и игроки, уже состоящие в командах, не трогаются.
- EN: FTB Teams teams move into RYSTeams by themselves on the server's first start after the update. Teams that already exist and players who are already in a team are left as they are.

## 0.2.2

- Новые методы `TeamsApi` ядра 1.11: имя, цвет, роль, союзы, лидер, список команд; права чужих модов в таблице прав команды; события смены роли, союза, имени.

## 0.2.1

- Право тратить казну команды.
