package ru.vsu.chuprikov.tank.bot;

import ru.vsu.chuprikov.tank.model.Direction;
import ru.vsu.chuprikov.tank.model.Position;
import ru.vsu.chuprikov.tank.model.Tank;

import java.util.Comparator;
import java.util.List;

/** Оборонительная: стреляет, если враг на линии огня, иначе отходит от врага. */
public class DefensiveStrategy implements TankStrategy {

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

        // 3. Отъехать от врага
        Position away = stepAway(self.position(), enemy, view);
        if (away != null) return new Action.Move(away);

        // 4. Некуда отходить — повернуть башню к врагу
        Direction toEnemy = self.position().directionTo(enemy);
        if (toEnemy != null && toEnemy != self.turretDirection()) {
            return new Action.Rotate(toEnemy);
        }

        return new Action.Fire();
    }

    private Position stepAway(Position from, Position enemy, BattleView view) {
        int dx = -Integer.signum(enemy.x() - from.x());
        int dy = -Integer.signum(enemy.y() - from.y());
        if (dx != 0) {
            Position target = from.move(dx, 0);
            if (view.isFree(target)) return new Position(dx, 0);
        }
        if (dy != 0) {
            Position target = from.move(0, dy);
            if (view.isFree(target)) return new Position(0, dy);
        }
        return null;
    }
}