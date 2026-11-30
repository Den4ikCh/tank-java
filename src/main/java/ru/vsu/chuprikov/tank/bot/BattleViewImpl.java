package ru.vsu.chuprikov.tank.bot;

import ru.vsu.chuprikov.tank.model.*;

import java.util.List;

/** Реализация {@link BattleView} поверх {@link Battlefield}. */
public class BattleViewImpl implements BattleView {

    private final Battlefield field;
    private final Tank self;

    public BattleViewImpl(Battlefield field, Tank self) {
        this.field = field;
        this.self = self;
    }

    @Override public int width() { return field.width(); }
    @Override public int height() { return field.height(); }
    @Override public Tank self() { return self; }

    @Override
    public List<Position> enemyPositions() {
        return field.aliveTanks().stream()
                .filter(t -> !t.id().equals(self.id()))
                .map(Tank::position)
                .toList();
    }

    @Override
    public List<Obstacle> obstacles() {
        return field.obstacles();
    }

    @Override public boolean isFree(Position p) { return field.isFree(p); }

    @Override public List<Position> lineOfFire(Position from, Direction dir) {
        return field.lineOfFire(from, dir);
    }
}