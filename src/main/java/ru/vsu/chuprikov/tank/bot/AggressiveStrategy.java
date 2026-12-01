package ru.vsu.chuprikov.tank.bot;

import ru.vsu.chuprikov.tank.model.Direction;
import ru.vsu.chuprikov.tank.model.Position;
import ru.vsu.chuprikov.tank.model.Tank;

import java.util.Comparator;
import java.util.List;

/** Агрессивная: едет к ближайшему врагу, стреляет при первой возможности. */
public class AggressiveStrategy implements TankStrategy {

    @Override
    public Action decide(BattleView view) {
        Tank self = view.self();

        // 1. Если враг на линии огня — стреляем
        List<Position> line = view.lineOfFire(self.position(), self.turretDirection());
        if (!line.isEmpty()) {
            Position last = line.getLast();
            if (view.enemyPositions().contains(last)) {
                return new Action.Fire();
            }
        }

        // 2. Иначе — ближайший враг
        Position enemy = view.enemyPositions().stream()
                .min(Comparator.comparingInt(p -> p.manhattanTo(self.position())))
                .orElse(null);
        if (enemy == null) {
            return new Action.Fire();
        }

        // 3. Повернуть башню в сторону врага
        Direction toEnemy = self.position().directionTo(enemy);
        if (toEnemy != null && toEnemy != self.turretDirection()) {
            return new Action.Rotate(toEnemy);
        }

        // 4. Ехать в сторону врага
        Position delta = stepToward(self.position(), enemy);
        if (view.isFree(self.position().move(delta.x(), delta.y()))) {
            return new Action.Move(delta);
        }

        // 5. Иначе — стрелять
        return new Action.Fire();
    }

    private Position stepToward(Position from, Position to) {
        int dx = Integer.signum(to.x() - from.x());
        int dy = Integer.signum(to.y() - from.y());
        if (dx != 0 && dy != 0) {
            if (to.x() != from.x()) return new Position(dx, 0);
            return new Position(0, dy);
        }
        return new Position(dx, dy);
    }
}