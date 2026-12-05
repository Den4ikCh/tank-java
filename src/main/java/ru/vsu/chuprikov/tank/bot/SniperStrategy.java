package ru.vsu.chuprikov.tank.bot;

import ru.vsu.chuprikov.tank.model.Direction;
import ru.vsu.chuprikov.tank.model.Position;
import ru.vsu.chuprikov.tank.model.Tank;

import java.util.Comparator;
import java.util.List;

/** Снайпер: стреляет с максимальной дистанции, не сближается. */
public class SniperStrategy implements TankStrategy {

    @Override
    public Action decide(BattleView view) {
        Tank self = view.self();

        // 1. Враг на линии огня — стреляем
        List<Position> line = view.lineOfFire(self.position(), self.turretDirection());
        if (!line.isEmpty() && view.enemyPositions().contains(line.getLast())) {
            return new Action.Fire();
        }

        // 2. Ближайший враг
        Position enemy = view.enemyPositions().stream()
                .min(Comparator.comparingInt(p -> p.manhattanTo(self.position())))
                .orElse(null);
        if (enemy == null) return new Action.Fire();

        // 3. Повернуть башню к врагу
        Direction toEnemy = self.position().directionTo(enemy);
        if (toEnemy != null && toEnemy != self.turretDirection()) {
            return new Action.Rotate(toEnemy);
        }

        // 4. Ехать в сторону врага, но держать дистанцию (не ближе 3 клеток)
        if (self.position().manhattanTo(enemy) > 3) {
            Position delta = stepToward(self.position(), enemy);
            if (view.isFree(self.position().move(delta.x(), delta.y()))) {
                return new Action.Move(delta);
            }
        }

        // 5. Дистанция норм — стрелять
        return new Action.Fire();
    }

    private Position stepToward(Position from, Position to) {
        int dx = Integer.signum(to.x() - from.x());
        int dy = Integer.signum(to.y() - from.y());
        if (dx != 0) return new Position(dx, 0);
        return new Position(0, dy);
    }
}