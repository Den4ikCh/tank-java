package ru.vsu.chuprikov.tank;

import org.junit.jupiter.api.Test;
import ru.vsu.chuprikov.tank.bot.*;
import ru.vsu.chuprikov.tank.model.Position;
import ru.vsu.chuprikov.tank.tournament.Tournament;
import ru.vsu.chuprikov.tank.tournament.TournamentResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TournamentTests {

    @Test void tournament_sameSeed_sameResult() {
        List<TankStrategy> strategies = List.of(
                new AggressiveStrategy(),
                new DefensiveStrategy()
        );

        TournamentResult r1 = new Tournament(10, 10, 42L).run(strategies, 10);
        TournamentResult r2 = new Tournament(10, 10, 42L).run(strategies, 10);

        assertEquals(r1.totalGames(), r2.totalGames());
        assertEquals(r1.stats().get("AggressiveStrategy").wins(),
                r2.stats().get("AggressiveStrategy").wins());
    }

    @Test void tournament_playsAllPairs() {
        List<TankStrategy> strategies = List.of(
                new AggressiveStrategy(),
                new DefensiveStrategy(),
                new SniperStrategy()
        );

        TournamentResult r = new Tournament(10, 10, 42L).run(strategies, 5);

        assertEquals(15, r.totalGames());
    }

    @Test void tournament_statsHaveAllStrategies() {
        List<TankStrategy> strategies = List.of(
                new AggressiveStrategy(),
                new DefensiveStrategy()
        );

        TournamentResult r = new Tournament(10, 10, 42L).run(strategies, 5);

        assertTrue(r.stats().containsKey("AggressiveStrategy"));
        assertTrue(r.stats().containsKey("DefensiveStrategy"));
    }

    @Test
    void tournament_invalidMoveGivesOpponentWin() {
        TankStrategy invalid = new InvalidStrategy();
        TournamentResult result = new Tournament(10, 10, 42L)
                .run(List.of(invalid, new AggressiveStrategy()), 1);

        System.out.println("Стратегии: " + result.stats().keySet());

        assertEquals(1, result.stats().get("AggressiveStrategy").wins());
        assertEquals(1, result.stats().get(invalid.getClass().getSimpleName()).losses());
    }

    private static class InvalidStrategy implements TankStrategy {
        @Override
        public Action decide(BattleView view) {
            return new Action.Move(new Position(-1, 0));
        }
    }

    @Test
    void tournament_parallelAndSequentialGiveSameResult() {
        List<TankStrategy> strategies = List.of(
                new AggressiveStrategy(),
                new DefensiveStrategy(),
                new SniperStrategy()
        );

        TournamentResult sequential =
                new Tournament(10, 10, 42L, 1).run(strategies, 10);

        TournamentResult parallel =
                new Tournament(10, 10, 42L, 4).run(strategies, 10);

        assertEquals(sequential.totalGames(), parallel.totalGames());
        assertEquals(sequential.stats(), parallel.stats());
    }

}