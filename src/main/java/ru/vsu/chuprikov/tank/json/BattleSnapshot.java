package ru.vsu.chuprikov.tank.json;

import ru.vsu.chuprikov.tank.event.BattleEvent;

import java.util.List;

/** Полный снимок состояния боя для JSON. */
public record BattleSnapshot(
        int width,
        int height,
        List<TankSnapshot> tanks,
        List<ObstacleSnapshot> obstacles,
        int turn,
        long seed,
        List<BattleEvent> events
) {}