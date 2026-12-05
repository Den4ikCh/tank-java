package ru.vsu.chuprikov.tank.tournament;

import java.util.Map;

/** Результат турнира: статистика по каждой стратегии. */
public record TournamentResult(
        Map<String, StrategyStats> stats,
        int totalGames
) {
    /** Статистика одной стратегии. */
    public record StrategyStats(
            String name,
            int wins,
            int losses,
            int draws,
            double avgTurns
    ) {}
}