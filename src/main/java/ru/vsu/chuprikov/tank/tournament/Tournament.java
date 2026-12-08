
package ru.vsu.chuprikov.tank.tournament;

import ru.vsu.chuprikov.tank.bot.*;
import ru.vsu.chuprikov.tank.exception.InvalidMoveException;
import ru.vsu.chuprikov.tank.model.*;
import ru.vsu.chuprikov.tank.model.Tank;
import ru.vsu.chuprikov.tank.service.BattleService;

import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

/** Турнир: параллельный прогон партий между стратегиями. */
public class Tournament {

    private final int width;
    private final int height;
    private final long baseSeed;
    private final int parallelism;

    /** По умолчанию использует доступное количество процессоров. */
    public Tournament(int width, int height, long baseSeed) {
        this(width, height, baseSeed,
                Runtime.getRuntime().availableProcessors());
    }

    /** Позволяет явно задать количество потоков. */
    public Tournament(int width, int height, long baseSeed, int parallelism) {
        if (parallelism < 1) {
            throw new IllegalArgumentException(
                    "Количество потоков должно быть положительным");
        }

        this.width = width;
        this.height = height;
        this.baseSeed = baseSeed;
        this.parallelism = parallelism;
    }

    /**
     * Запускает партии параллельно.
     * Seed назначается до запуска задач, поэтому результат воспроизводим.
     */
    public TournamentResult run(List<TankStrategy> strategies, int gamesPerPair) {
        List<Callable<GameRecord>> tasks = new ArrayList<>();
        int gameIndex = 0;

        for (int i = 0; i < strategies.size(); i++) {
            for (int j = i + 1; j < strategies.size(); j++) {
                for (int g = 0; g < gamesPerPair; g++) {
                    TankStrategy a = strategies.get(i);
                    TankStrategy b = strategies.get(j);
                    long seed = baseSeed + gameIndex++;

                    tasks.add(() -> playGame(a, b, seed));
                }
            }
        }

        List<GameRecord> records = new ArrayList<>();

        int threadCount = Math.min(parallelism, Math.max(1, tasks.size()));

        try (ExecutorService executor =
                     Executors.newFixedThreadPool(threadCount)) {

            // invokeAll возвращает Future в порядке исходного списка задач.
            List<Future<GameRecord>> futures = executor.invokeAll(tasks);

            for (Future<GameRecord> future : futures) {
                records.add(future.get());
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Турнир был прерван", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(
                    "Ошибка при выполнении партии турнира", e.getCause());
        }

        return aggregate(records);
    }

    /** Одна независимая партия: A против B. */
    private GameRecord playGame(TankStrategy a, TankStrategy b, long seed) {
        Battlefield field = new Battlefield(width, height);
        Tank tankA = new MediumTank("A", new Position(0, 0), Direction.RIGHT);
        Tank tankB = new MediumTank("B",
                new Position(width - 1, height - 1), Direction.LEFT);

        field.addTank(tankA);
        field.addTank(tankB);

        BattleService service = new BattleService(field, seed);
        BotRunner runner = new BotRunner(service);

        int turns = 0;
        int maxTurns = 200;
        String winner = null;

        while (!service.isGameOver() && turns < maxTurns) {
            try {
                runner.step(a, new BattleViewImpl(field, tankA));
                turns++;
            } catch (InvalidMoveException | IllegalStateException e) {
                winner = name(b);
                break;
            }

            if (service.isGameOver()) break;

            try {
                runner.step(b, new BattleViewImpl(field, tankB));
                turns++;
            } catch (InvalidMoveException | IllegalStateException e) {
                winner = name(a);
                break;
            }
        }

        if (winner == null) {
            String winnerId = service.winnerId().orElse(null);

            if ("A".equals(winnerId)) winner = name(a);
            if ("B".equals(winnerId)) winner = name(b);
        }

        return new GameRecord(name(a), name(b), winner, turns);
    }

    /** Агрегация результатов через Stream API. */
    private TournamentResult aggregate(List<GameRecord> records) {
        Set<String> names = records.stream()
                .flatMap(r -> java.util.stream.Stream.of(
                        r.strategyA(), r.strategyB()))
                .collect(Collectors.toSet());

        Map<String, TournamentResult.StrategyStats> stats = names.stream()
                .collect(Collectors.toMap(
                        name -> name,
                        name -> {
                            int wins = (int) records.stream()
                                    .filter(r -> name.equals(r.winner()))
                                    .count();

                            int losses = (int) records.stream()
                                    .filter(r -> r.winner() != null
                                            && !name.equals(r.winner())
                                            && (name.equals(r.strategyA())
                                            || name.equals(r.strategyB())))
                                    .count();

                            int draws = (int) records.stream()
                                    .filter(r -> r.winner() == null
                                            && (name.equals(r.strategyA())
                                            || name.equals(r.strategyB())))
                                    .count();

                            double avgTurns = records.stream()
                                    .filter(r -> name.equals(r.strategyA())
                                            || name.equals(r.strategyB()))
                                    .mapToInt(GameRecord::turns)
                                    .average()
                                    .orElse(0);

                            return new TournamentResult.StrategyStats(
                                    name, wins, losses, draws, avgTurns);
                        }
                ));

        return new TournamentResult(stats, records.size());
    }

    private String name(TankStrategy strategy) {
        return strategy.getClass().getSimpleName();
    }

    private record GameRecord(
            String strategyA,
            String strategyB,
            String winner,
            int turns
    ) {}
}
