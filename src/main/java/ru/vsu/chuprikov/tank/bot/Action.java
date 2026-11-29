package ru.vsu.chuprikov.tank.bot;

import ru.vsu.chuprikov.tank.model.Direction;
import ru.vsu.chuprikov.tank.model.Position;

/** Намерение бота на ход (не событие). */
public sealed interface Action permits Action.Move, Action.Rotate, Action.Fire {
    record Move(Position delta) implements Action {}
    record Rotate(Direction direction) implements Action {}
    record Fire() implements Action {}
}