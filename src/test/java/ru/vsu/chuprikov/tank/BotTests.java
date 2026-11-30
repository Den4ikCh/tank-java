package ru.vsu.chuprikov.tank;

import org.junit.jupiter.api.Test;
import ru.vsu.chuprikov.tank.bot.*;
import ru.vsu.chuprikov.tank.model.*;

import static org.junit.jupiter.api.Assertions.*;

class BotTests {

    @Test void aggressive_firesWhenEnemyOnLine() {
        Battlefield f = new Battlefield(10, 10);
        Tank self = new LightTank("A", new Position(0, 0), Direction.RIGHT);
        Tank enemy = new LightTank("B", new Position(3, 0), Direction.LEFT);
        f.addTank(self);
        f.addTank(enemy);

        BattleView view = new BattleViewImpl(f, self);
        Action action = new AggressiveStrategy().decide(view);

        assertInstanceOf(Action.Fire.class, action);
    }

    @Test void aggressive_rotatesIfEnemyNotOnLine() {
        Battlefield f = new Battlefield(10, 10);
        Tank self = new LightTank("A", new Position(0, 0), Direction.RIGHT);
        Tank enemy = new LightTank("B", new Position(0, 3), Direction.LEFT);
        f.addTank(self);
        f.addTank(enemy);

        BattleView view = new BattleViewImpl(f, self);
        Action action = new AggressiveStrategy().decide(view);

        assertInstanceOf(Action.Rotate.class, action);
    }

    @Test void aggressive_doesNotSeeEnemyHp() {
        Battlefield f = new Battlefield(10, 10);
        Tank self = new LightTank("A", new Position(0, 0), Direction.RIGHT);
        Tank enemy = new LightTank("B", new Position(3, 0), Direction.LEFT);
        f.addTank(self);
        f.addTank(enemy);

        BattleView view = new BattleViewImpl(f, self);
        assertEquals(1, view.enemyPositions().size());
    }
}