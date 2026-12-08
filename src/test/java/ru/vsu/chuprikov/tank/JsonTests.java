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

    @Test
    void restore_preservesRandomSequence() throws Exception {
        Battlefield field = new Battlefield(10, 10);
        field.addTank(new LightTank("A", new Position(0, 0), Direction.RIGHT));
        field.addTank(new MediumTank("B", new Position(1, 0), Direction.LEFT));

        BattleService original = new BattleService(field, 42L);

        original.fire("A");

        File file = tempDir.resolve("random-battle.json").toFile();
        BattleSerializer serializer = new BattleSerializer();
        serializer.save(field, original, file);

        BattleSnapshot snapshot = serializer.load(file);
        BattleService restored = BattleService.fromSnapshot(snapshot);

        original.fire("A");
        restored.fire("A");

        int originalHealth = original.battlefield()
                .tankById("B").orElseThrow().health();

        int restoredHealth = restored.battlefield()
                .tankById("B").orElseThrow().health();

        assertEquals(originalHealth, restoredHealth);
        assertEquals(
                original.battlefield().tankById("A").orElseThrow().ammunition(),
                restored.battlefield().tankById("A").orElseThrow().ammunition()
        );
        assertEquals(original.turn(), restored.turn());
    }

    @Test
    void restore_preservesExactTankState() throws Exception {
        Battlefield field = new Battlefield(10, 10);

        LightTank a = new LightTank(
                "A", new Position(2, 3), Direction.DOWN
        );
        LightTank b = new LightTank(
                "B", new Position(8, 8), Direction.LEFT
        );

        a.spendAmmo();
        a.spendAmmo();
        b.takeDamage(100);

        field.addTank(a);
        field.addTank(b);

        BattleService service = new BattleService(field, 42L);

        File file = tempDir.resolve("battle.json").toFile();
        BattleSerializer serializer = new BattleSerializer();
        serializer.save(field, service, file);

        BattleSnapshot snapshot = serializer.load(file);
        BattleService restored = BattleService.fromSnapshot(snapshot);

        Tank restoredA = restored.battlefield().tankById("A").orElseThrow();
        Tank restoredB = restored.battlefield().tankById("B").orElseThrow();

        assertEquals(new Position(2, 3), restoredA.position());
        assertEquals(Direction.DOWN, restoredA.turretDirection());
        assertEquals(8, restoredA.ammunition());

        assertEquals(0, restoredB.health());
        assertTrue(restoredB.isDestroyed());

        assertEquals(2, restored.battlefield().allTanks().size());
        assertEquals(1, restored.battlefield().aliveTanks().size());
    }
}