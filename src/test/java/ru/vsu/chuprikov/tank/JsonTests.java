package ru.vsu.chuprikov.tank;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.vsu.chuprikov.tank.json.BattleReplay;
import ru.vsu.chuprikov.tank.json.BattleSerializer;
import ru.vsu.chuprikov.tank.json.BattleSnapshot;
import ru.vsu.chuprikov.tank.model.*;
import ru.vsu.chuprikov.tank.service.BattleService;

import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class JsonTests {

    @TempDir Path tempDir;

    @Test void save_createsFile() throws Exception {
        Battlefield f = new Battlefield(10, 10);
        f.addTank(new LightTank("A", new Position(0, 0), Direction.RIGHT));
        f.addTank(new LightTank("B", new Position(9, 9), Direction.LEFT));
        BattleService s = new BattleService(f, 42L);
        s.fire("A");

        File file = tempDir.resolve("battle.json").toFile();
        new BattleSerializer().save(f, s, file);

        assertTrue(file.exists());
        assertTrue(file.length() > 0);
    }

    @Test void save_load_roundTrip() throws Exception {
        Battlefield f = new Battlefield(10, 10);
        f.addTank(new LightTank("A", new Position(0, 0), Direction.RIGHT));
        f.addTank(new LightTank("B", new Position(9, 9), Direction.LEFT));
        BattleService s = new BattleService(f, 42L);
        s.fire("A");
        s.moveTank("A", new Position(1, 0));

        File file = tempDir.resolve("battle.json").toFile();
        BattleSerializer serializer = new BattleSerializer();
        serializer.save(f, s, file);

        BattleSnapshot snapshot = serializer.load(file);

        assertEquals(10, snapshot.width());
        assertEquals(10, snapshot.height());
        assertEquals(2, snapshot.tanks().size());
        assertEquals(42L, snapshot.seed());
        assertEquals(s.turn(), snapshot.turn());
        assertEquals(s.events().size(), snapshot.events().size());
    }

    @Test void replay_fromJournal_givesSamePosition() throws Exception {
        Battlefield f = new Battlefield(10, 10);
        f.addTank(new LightTank("A", new Position(0, 0), Direction.RIGHT));
        f.addTank(new LightTank("B", new Position(9, 0), Direction.LEFT));
        BattleService s = new BattleService(f, 42L);
        s.moveTank("A", new Position(1, 0));
        s.rotateTankTurret("A", Direction.DOWN);
        s.fire("A");

        File file = tempDir.resolve("battle.json").toFile();
        BattleSerializer serializer = new BattleSerializer();
        serializer.save(f, s, file);
        BattleSnapshot snapshot = serializer.load(file);

        BattleService replayed = new BattleReplay().replay(snapshot);

        assertEquals(
                f.tankById("A").orElseThrow().position(),
                replayed.battlefield().tankById("A").orElseThrow().position()
        );
        assertEquals(
                f.tankById("A").orElseThrow().turretDirection(),
                replayed.battlefield().tankById("A").orElseThrow().turretDirection()
        );
    }
}