package ru.vsu.chuprikov.tank.bot;

/** Стратегия управления танком (паттерн «Стратегия»). */
public interface TankStrategy {
    /** Решает, что делать на текущем ходу. */
    Action decide(BattleView view);
}