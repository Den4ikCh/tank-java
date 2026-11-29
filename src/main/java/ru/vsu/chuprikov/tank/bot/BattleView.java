package ru.vsu.chuprikov.tank.bot;

import ru.vsu.chuprikov.tank.model.*;

import java.util.List;

/** Read-only проекция состояния боя для бота. Не видит HP и патроны врагов. */
public interface BattleView {
    int width();

    int height();

    /** Свой танк целиком. */
    Tank self();

    /** Позиции живых врагов. */
    List<Position> enemyPositions();

    List<Obstacle> obstacles();

    /** Свободна ли клетка для танка. */
    boolean isFree(Position p);

    /** Линия огня от позиции в направлении. */
    List<Position> lineOfFire(Position from, Direction dir);
}