
package ru.vsu.chuprikov.tank.demo;

import ru.vsu.chuprikov.tank.bot.*;
import ru.vsu.chuprikov.tank.event.BattleEvent;
import ru.vsu.chuprikov.tank.exception.InvalidMoveException;
import ru.vsu.chuprikov.tank.model.*;
import ru.vsu.chuprikov.tank.service.BattleService;
import ru.vsu.chuprikov.tank.tournament.Tournament;
import ru.vsu.chuprikov.tank.tournament.TournamentResult;
import ru.vsu.chuprikov.tank.view.ConsoleRenderer;

import java.util.List;

public class Demo {

    public static void main(String[] args) throws InvalidMoveException {
        demonstrateManualBattle();
        demonstrateBots();
        demonstrateTournament();
    }

    /** Демонстрация основной механики ручного боя. */
    private static void demonstrateManualBattle() throws InvalidMoveException {
        System.out.println("\n========== РУЧНОЙ БОЙ ==========");

        Battlefield field = new Battlefield(8, 8);
        field.addObstacle(new Obstacle(
                "O1", new Position(5, 5), ObstacleType.WATER));
        field.addObstacle(new Obstacle(
                "O2", new Position(2, 2), ObstacleType.WALL));

        Tank t1 = new HeavyTank(
                "T1", new Position(0, 0), Direction.RIGHT);
        Tank t2 = new LightTank(
                "T2", new Position(7, 0), Direction.LEFT);

        field.addTank(t1);
        field.addTank(t2);

        BattleService battle = new BattleService(field, 42L);
        ConsoleRenderer renderer = new ConsoleRenderer();

        System.out.println("Начальное состояние:");
        System.out.print(renderer.renderField(field));

        System.out.println("\n--- Движение T1 ---");
        System.out.print(renderer.renderEvents(
                battle.moveTank("T1", new Position(1, 0))));

        System.out.println("\n--- Поворот башни T1 ---");
        System.out.print(renderer.renderEvents(
                battle.rotateTankTurret("T1", Direction.DOWN)));

        System.out.println("\n--- Стрельба T1 ---");
        while (!battle.isGameOver()) {
            try {
                List<BattleEvent> events = battle.fire("T1");
                System.out.print(renderer.renderEvents(events));
            } catch (IllegalStateException e) {
                System.out.println("Стрельба невозможна: " + e.getMessage());
                break;
            }
        }

        System.out.println("\nИтоговое состояние:");
        System.out.print(renderer.renderField(field));
        System.out.println("Игра окончена: " + battle.isGameOver());
        System.out.println("Победитель: "
                + battle.winnerId().orElse("нет"));

        try {
            battle.moveTank("T1", new Position(100, 0));
        } catch (InvalidMoveException e) {
            System.out.println("Проверка недопустимого хода: "
                    + e.getMessage());
        }
    }

    /** Демонстрация принятия решений ботами. */
    private static void demonstrateBots() throws InvalidMoveException {
        System.out.println("\n========== БОТЫ ==========");

        Battlefield field = new Battlefield(8, 8);

        Tank tankA = new MediumTank(
                "BOT-A", new Position(0, 0), Direction.RIGHT);
        Tank tankB = new MediumTank(
                "BOT-B", new Position(7, 7), Direction.LEFT);

        field.addTank(tankA);
        field.addTank(tankB);

        ConsoleRenderer renderer = new ConsoleRenderer();
        System.out.println("Начальное состояние:");
        System.out.print(renderer.renderField(field));

        BattleService battle = new BattleService(field, 42L);
        BotRunner runner = new BotRunner(battle);

        TankStrategy strategyA = new AggressiveStrategy();
        TankStrategy strategyB = new DefensiveStrategy();

        int maxTurns = 30;

        for (int i = 0; i < maxTurns && !battle.isGameOver(); i++) {
            runBotTurn(runner, strategyA,
                    new BattleViewImpl(field, tankA), "BOT-A");

            if (battle.isGameOver()) {
                break;
            }

            runBotTurn(runner, strategyB,
                    new BattleViewImpl(field, tankB), "BOT-B");
        }

        System.out.println("\nИтоговое состояние:");
        System.out.print(renderer.renderField(field));

        System.out.println("\nРезультат боя ботов:");
        System.out.println("Ходов: " + battle.turn());
        System.out.println("Игра окончена: " + battle.isGameOver());
        System.out.println("Победитель: "
                + battle.winnerId().orElse("ничья или лимит ходов"));
    }

    private static void runBotTurn(
            BotRunner runner,
            TankStrategy strategy,
            BattleView view,
            String tankId
    ) {
        try {
            List<BattleEvent> events = runner.step(strategy, view);
            System.out.println(tankId + " — "
                    + strategy.getClass().getSimpleName()
                    + ": " + events);
        } catch (InvalidMoveException | IllegalStateException e) {
            System.out.println(tankId + " не смог выполнить ход: "
                    + e.getMessage());
        }
    }

    /** Демонстрация турнира стратегий. */
    private static void demonstrateTournament() {
        System.out.println("\n========== ТУРНИР ==========");

        List<TankStrategy> strategies = List.of(
                new AggressiveStrategy(),
                new DefensiveStrategy(),
                new SniperStrategy()
        );

        Tournament tournament = new Tournament(8, 8, 42L);
        TournamentResult result = tournament.run(strategies, 10);

        System.out.println("Всего партий: " + result.totalGames());
        System.out.println("\nСтатистика:");

        result.stats().values().stream()
                .sorted((a, b) -> Integer.compare(b.wins(), a.wins()))
                .forEach(stats -> System.out.printf(
                        "%s: победы=%d, поражения=%d, ничьи=%d, среднее число ходов=%.1f%n",
                        stats.name(),
                        stats.wins(),
                        stats.losses(),
                        stats.draws(),
                        stats.avgTurns()
                ));
    }
}
