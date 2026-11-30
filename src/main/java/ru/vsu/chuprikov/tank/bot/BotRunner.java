package ru.vsu.chuprikov.tank.bot;

import ru.vsu.chuprikov.tank.event.BattleEvent;
import ru.vsu.chuprikov.tank.exception.InvalidMoveException;
import ru.vsu.chuprikov.tank.service.BattleService;

import java.util.List;

/** Исполняет {@link Action} бота через {@link BattleService}. */
public class BotRunner {

    private final BattleService service;

    public BotRunner(BattleService service) {
        this.service = service;
    }

    /**
     * Делает один ход бота.
     *
     * @return события, порождённые ходом
     * @throws InvalidMoveException если ход недопустим
     */
    public List<BattleEvent> step(TankStrategy strategy, BattleView view)
            throws InvalidMoveException {
        Action action = strategy.decide(view);
        return switch (action) {
            case Action.Move m -> service.moveTank(view.self().id(), m.delta());
            case Action.Rotate r -> service.rotateTankTurret(view.self().id(), r.direction());
            case Action.Fire f -> service.fire(view.self().id());
        };
    }
}