package ru.vsu.chuprikov.tank.json;

import ru.vsu.chuprikov.tank.event.*;
import ru.vsu.chuprikov.tank.exception.InvalidMoveException;
import ru.vsu.chuprikov.tank.model.*;
import ru.vsu.chuprikov.tank.service.BattleService;

import java.util.List;

/** Повтор партии из журнала событий. */
public class BattleReplay {

    /**
     * Проигрывает журнал на новом поле с теми же танками.
     *
     * @param snapshot исходный снимок (нужен для восстановления поля и seed)
     * @return сервис с восстановленным состоянием
     */
    public BattleService replay(BattleSnapshot snapshot) throws InvalidMoveException {
        Battlefield field = restoreField(snapshot);
        BattleService service = new BattleService(field, snapshot.seed());

        for (BattleEvent e : snapshot.events()) {
            switch (e) {
                case TankMoved m -> service.moveTank(m.tankId(),
                        new Position(m.to().x() - m.from().x(), m.to().y() - m.from().y()));
                case TankRotated r -> service.rotateTankTurret(r.tankId(), r.direction());
                case ShellFired f -> service.fire(f.tankId());
                default -> { }
            }
        }
        return service;
    }

    /** Восстанавливает поле из снимка (танки + препятствия). */
    public Battlefield restoreField(BattleSnapshot snapshot) {
        Battlefield field = new Battlefield(snapshot.width(), snapshot.height());
        for (ObstacleSnapshot o : snapshot.obstacles()) {
            field.addObstacle(new Obstacle(o.id(), o.position(), o.type()));
        }
        for (TankSnapshot t : snapshot.tanks()) {
            Position start = findStartPosition(snapshot.events(), t);
            Direction dir = findStartDirection(snapshot.events(), t);
            field.addTank(createTank(t, start, dir));
        }
        return field;
    }

    /** Начальная позиция танка: из первого TankMoved в журнале. */
    private Position findStartPosition(List<BattleEvent> events, TankSnapshot t) {
        return events.stream()
                .filter(e -> e instanceof TankMoved m && m.tankId().equals(t.id()))
                .map(e -> ((TankMoved) e).from())
                .findFirst()
                .orElse(t.position());
    }

    /** Начальное направление башни танка: из первого TankRotated в журнале. */
    private Direction findStartDirection(List<BattleEvent> events, TankSnapshot t) {
        return events.stream()
                .filter(e -> e instanceof TankRotated r && r.tankId().equals(t.id()))
                .map(e -> ((TankRotated) e).direction())
                .findFirst()
                .orElse(t.turretDirection());
    }

    /** Создаёт танк в начальном состоянии (полный HP, полный боезапас). */
    private Tank createTank(TankSnapshot t, Position start, Direction dir) {
        return switch (t.type()) {
            case "LightTank" -> new LightTank(t.id(), start, dir);
            case "MediumTank" -> new MediumTank(t.id(), start, dir);
            case "HeavyTank" -> new HeavyTank(t.id(), start, dir);
            default -> throw new IllegalArgumentException(t.type());
        };
    }
}