package ru.vsu.chuprikov.tank.json;

import ru.vsu.chuprikov.tank.model.Obstacle;
import ru.vsu.chuprikov.tank.model.ObstacleType;
import ru.vsu.chuprikov.tank.model.Position;

/** Снимок препятствия для JSON. */
public record ObstacleSnapshot(
        String id,
        Position position,
        ObstacleType type
) {
    public static ObstacleSnapshot from(Obstacle o) {
        return new ObstacleSnapshot(o.id(), o.position(), o.type());
    }
}