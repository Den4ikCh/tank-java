# Танки (вариант 24)

Пошаговая механика танкового боя на сетке.

## Модель
- `Position` — координата (record)
- `Direction` — 4 направления с dx/dy
- `Entity` → `Tank` (LightTank, HeavyTank), `Obstacle`
- `ObstacleType` — WALL / COVER / WATER
- `Battlefield` — сетка, проверка границ, линия огня
- `BattleEvent` (sealed) — 6 событий боя
- `BattleService` — правила: движение, поворот, выстрел, конец игры

## Архитектура
- **Механика не печатает** — `BattleService` возвращает `List<BattleEvent>`.
- **Вывод отдельно** — `ConsoleRenderer`.
- **Воспроизводимость** — `Random` с зерном в конструкторе `BattleService`.

## Запуск
`mvn compile exec:java`

## Тесты
`mvn test`

## Управление
`Demo` — полный бой: движение, выстрел, урон, уничтожение, GameOver.

## 3 аттестация

- **Боты** (`ru.vsu.chuprikov.tank.bot`): паттерн «Стратегия» — `TankStrategy` + `AggressiveStrategy`, `DefensiveStrategy`, `SniperStrategy`. Бот видит только `BattleView` (read-only), не видит HP/патроны врагов.
- **Турнир** (`ru.vsu.chuprikov.tank.tournament`): `Tournament` — прогон партий между стратегиями, статистика через Stream API.
- **JSON** (`ru.vsu.chuprikov.tank.json`): `BattleSerializer` — save/load состояния (Jackson), `BattleSnapshot` — DTO.
- **Повтор из журнала**: `BattleReplay` — проигрывает `List<BattleEvent>` с начального состояния, конечная позиция совпадает.
- **Продолжить партию**: `BattleService.fromSnapshot(snapshot)` — восстановить и играть дальше.