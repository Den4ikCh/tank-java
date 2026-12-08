package ru.vsu.chuprikov.tank.tournament;

import ru.vsu.chuprikov.tank.bot.*;
import ru.vsu.chuprikov.tank.exception.InvalidMoveException;
import ru.vsu.chuprikov.tank.model.*;
import ru.vsu.chuprikov.tank.service.BattleService;

import java.util.*;
import java.util.stream.Collectors;

/** Турнир: прогон партий между стратегиями + статистика через Stream API. */
public class Tournament {

    private final int width;
    private final int height;
    private final long baseSeed;

    public Tournament(int width, int height, long baseSeed) {
        this.width = width;
        this.height = height;
        this.baseSeed = baseSeed;
    }

    /**
     * Прогоняет {@code gamesPerPair} партий для каждой пары стратегий.
     * Каждая партия использует seed {@code baseSeed + gameIndex} — воспроизводимо.
     */
    public TournamentResult run(List<TankStrategy> strategies, int gamesPerPair) {
        List<GameRecord> records = new ArrayList<>();
        int gameIndex = 0;

        for (int i = 0; i < strategies.size(); i++) {
            for (int j = i + 1; j < strategies.size(); j++) {
                for (int g = 0; g < gamesPerPair; g++) {
                    long seed = baseSeed + gameIndex++;
                    records.add(playGame(strategies.get(i), strategies.get(j), seed));
                }
            }
        }

        return aggregate(records);
    }

    /** Одна партия: A vs B. Возвращает запись с победителем и числом ходов. */
    private GameRecord playGame(TankStrategy a, TankStrategy b, long seed) {
        Battlefield field = new Battlefield(width, height);
        Tank tankA = new MediumTank("A", new Position(0, 0), Direction.RIGHT);
        Tank tankB = new MediumTank("B", new Position(width - 1, height - 1), Direction.LEFT);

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


    /** Агрегация через Stream API. */
    private TournamentResult aggregate(List<GameRecord> records) {
        Set<String> names = records.stream()
                .flatMap(r -> java.util.stream.Stream.of(r.strategyA(), r.strategyB()))
                .collect(Collectors.toSet());

        Map<String, TournamentResult.StrategyStats> stats = names.stream()
                .collect(Collectors.toMap(
                        name -> name,
                        name -> {
                            int wins = (int) records.stream()
                                    .filter(r -> name.equals(r.winner())).count();
                            int losses = (int) records.stream()
                                    .filter(r -> r.winner() != null
                                            && !name.equals(r.winner())
                                            && (name.equals(r.strategyA()) || name.equals(r.strategyB())))
                                    .count();
                            int draws = (int) records.stream()
                                    .filter(r -> r.winner() == null
                                            && (name.equals(r.strategyA()) || name.equals(r.strategyB())))
                                    .count();
                            double avgTurns = records.stream()
                                    .filter(r -> name.equals(r.strategyA()) || name.equals(r.strategyB()))
                                    .mapToInt(GameRecord::turns)
                                    .average().orElse(0);
                            return new TournamentResult.StrategyStats(name, wins, losses, draws, avgTurns);
                        }
                ));

        return new TournamentResult(stats, records.size());
    }

    private String name(TankStrategy s) {
        return s.getClass().getSimpleName();
    }

    /** Запись об одной партии. */
    private record GameRecord(String strategyA, String strategyB, String winner, int turns) {}
}