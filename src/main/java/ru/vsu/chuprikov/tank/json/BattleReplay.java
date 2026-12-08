package ru.vsu.chuprikov.tank.json;

import ru.vsu.chuprikov.tank.event.*;
import ru.vsu.chuprikov.tank.exception.InvalidMoveException;
import ru.vsu.chuprikov.tank.model.*;
import ru.vsu.chuprikov.tank.service.BattleService;

import java.util.List;

/** Повтор партии из журнала событий. */
public class BattleReplay {

    /**
     * Проигрывает журнал событий с начального состояния.
     */
    public BattleService replay(BattleSnapshot snapshot) throws InvalidMoveException {
        Battlefield field = restoreInitialField(snapshot);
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

    /**
     * Восстанавливает точное сохранённое состояние для продолжения боя.
     */
    public Battlefield restoreField(BattleSnapshot snapshot) {
        Battlefield field = new Battlefield(snapshot.width(), snapshot.height());

        for (ObstacleSnapshot o : snapshot.obstacles()) {
            field.addObstacle(new Obstacle(o.id(), o.position(), o.type()));
        }

        for (TankSnapshot t : snapshot.tanks()) {
            field.addTank(createTank(t, t.position(), t.turretDirection()));
        }

        return field;
    }

    /**
     * Создаёт начальное поле для повторного проигрывания журнала.
     */
    private Battlefield restoreInitialField(BattleSnapshot snapshot) {
        Battlefield field = new Battlefield(snapshot.width(), snapshot.height());

        for (ObstacleSnapshot o : snapshot.obstacles()) {
            field.addObstacle(new Obstacle(o.id(), o.position(), o.type()));
        }

        for (TankSnapshot t : snapshot.tanks()) {
            Position start = findStartPosition(snapshot.events(), t);
            Direction direction = findStartDirection(snapshot.events(), t);
            field.addTank(createInitialTank(t, start, direction));
        }

        return field;
    }

    /**
     * Создаёт танк в начальном состоянии.
     */
    private Tank createInitialTank(TankSnapshot t, Position start, Direction direction) {
        return switch (t.type()) {
            case "LightTank" -> new LightTank(t.id(), start, direction);
            case "MediumTank" -> new MediumTank(t.id(), start, direction);
            case "HeavyTank" -> new HeavyTank(t.id(), start, direction);
            default -> throw new IllegalArgumentException("Неизвестный тип танка: " + t.type());
        };
    }

    /**
     * Создаёт танк с характеристиками из сохранения.
     */
    private Tank createTank(TankSnapshot t, Position position, Direction direction) {
        return switch (t.type()) {
            case "LightTank" ->
                    new LightTank(t.id(), position, direction, t.health(), t.ammunition());
            case "MediumTank" ->
                    new MediumTank(t.id(), position, direction, t.health(), t.ammunition());
            case "HeavyTank" ->
                    new HeavyTank(t.id(), position, direction, t.health(), t.ammunition());
            default -> throw new IllegalArgumentException("Неизвестный тип танка: " + t.type());
        };
    }

    /** Начальная позиция танка: из первого TankMoved в журнале. */
    private Position findStartPosition(List<BattleEvent> events, TankSnapshot t) {
        return events.stream()
                .filter(e -> e instanceof TankMoved m && m.tankId().equals(t.id()))
                .map(e -> ((TankMoved) e).from())
                .findFirst()
                .orElse(t.position());
    }

    /** Начальное направление башни танка. */
    private Direction findStartDirection(List<BattleEvent> events, TankSnapshot t) {
        return events.stream()
                .filter(e -> e instanceof TankRotated r && r.tankId().equals(t.id()))
                .map(e -> ((TankRotated) e).from())
                .findFirst()
                .orElse(t.turretDirection());
    }
}