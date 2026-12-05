package ru.vsu.chuprikov.tank.json;

import ru.vsu.chuprikov.tank.model.Direction;
import ru.vsu.chuprikov.tank.model.Position;
import ru.vsu.chuprikov.tank.model.Tank;

/** Снимок танка для JSON. Простой record, Jackson сериализует из коробки. */
public record TankSnapshot(
        String id,
        String type,          // "LightTank", "MediumTank", "HeavyTank"
        Position position,
        Direction turretDirection,
        int health,
        int maxHealth,
        int armor,
        int ammunition,
        int speed
) {
    public static TankSnapshot from(Tank t) {
        return new TankSnapshot(
                t.id(),
                t.getClass().getSimpleName(),
                t.position(),
                t.turretDirection(),
                t.health(),
                t.maxHealth(),
                t.armor(),
                t.ammunition(),
                t.speed()
        );
    }
}