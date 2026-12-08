package ru.vsu.chuprikov.tank.service;

import ru.vsu.chuprikov.tank.event.*;
import ru.vsu.chuprikov.tank.exception.InvalidMoveException;
import ru.vsu.chuprikov.tank.json.BattleReplay;
import ru.vsu.chuprikov.tank.json.BattleSnapshot;
import ru.vsu.chuprikov.tank.model.Battlefield;
import ru.vsu.chuprikov.tank.model.Direction;
import ru.vsu.chuprikov.tank.model.Position;
import ru.vsu.chuprikov.tank.model.Tank;

import java.util.*;

public class BattleService {
    private final Battlefield battlefield;
    private final Random random;
    private final long seed;
    private final List<BattleEvent> events;
    private int turn;

    public BattleService(Battlefield battlefield, long seed) {
        this.battlefield = Objects.requireNonNull(battlefield, "battlefield");
        this.random = new Random(seed);
        this.seed = seed;
        this.events = new ArrayList<>();
        this.turn = 0;
    }

    /** Возвращает копию журнала событий (наружу не утекает). */
    public List<BattleEvent> events() {
        return List.copyOf(events);
    }

    public long seed() {
        return seed;
    }

    public int turn() {
        return turn;
    }

    public Battlefield battlefield() {
        return battlefield;
    }

    /**
     * Перемещает танк на сдвиг {@code delta}.
     *
     * <p>Скорость ограничена манхэттен-расстоянием: {@code |dx| + |dy| ≤ speed}.
     * Проверки уничтожения, нулевого сдвига и скорости — в {@link Tank#move}.
     *
     * @param tankId id танка
     * @param delta  сдвиг по координатам
     * @return события, порождённые ходом (только новые)
     * @throws IllegalArgumentException если танк с таким id не найден
     * @throws InvalidMoveException     если ход недопустим (занята клетка, уничтожен, скорость)
     */
    public List<BattleEvent> moveTank(String tankId, Position delta) throws InvalidMoveException {
        Tank tank = battlefield.tankById(tankId)
                .orElseThrow(() -> new IllegalArgumentException("Танк с id " + tankId + " не найден"));
        Position from = tank.position();
        Position target = from.move(delta.x(), delta.y());
        if (!battlefield.isFree(target)) {
            throw new InvalidMoveException("Клетка " + target + " занята или вне поля");
        }

        tank.move(delta);

        int before = events.size();
        turn++;
        events.add(new TankMoved(turn, tankId, from, tank.position()));
        return List.copyOf(events.subList(before, events.size()));
    }

    /**
     * Поворачивает башню танка в новое направление.
     *
     * @param tankId id танка
     * @param newDir новое направление башни
     * @return события, порождённые поворотом
     * @throws IllegalArgumentException если танк не найден
     * @throws IllegalStateException    если танк уничтожен
     */
    public List<BattleEvent> rotateTankTurret(String tankId, Direction newDir) {
        Tank tank = battlefield.tankById(tankId)
                .orElseThrow(() -> new IllegalArgumentException("Танк с id " + tankId + " не найден"));
        if (tank.isDestroyed()) {
            throw new IllegalStateException("Танк " + tankId + " уничтожен");
        }
        Direction previousDirection = tank.turretDirection();

        tank.rotateTurret(newDir);

        int before = events.size();
        turn++;
        events.add(new TankRotated(turn, tankId, previousDirection, newDir));

        return List.copyOf(events.subList(before, events.size()));
    }

    /**
     * Выстрел танка в направлении башни ({@code turretDirection}). Мгновенный: снаряд летит
     * до первого препятствия или танка. Урон может быть критическим
     * (20% шанс, ×2) — источник случайности {@link #random}, задан зерном.
     *
     * @param tankId id стреляющего танка
     * @return события выстрела (только новые)
     * @throws IllegalArgumentException если танк не найден
     * @throws IllegalStateException    если танк уничтожен или нет боезапаса
     */
    public List<BattleEvent> fire(String tankId) {
        Tank shooter = battlefield.tankById(tankId)
                .orElseThrow(() -> new IllegalArgumentException("Танк с id " + tankId + " не найден"));
        if (shooter.isDestroyed()) {
            throw new IllegalStateException("Танк " + tankId + " уничтожен");
        }

        int before = events.size();

        shooter.spendAmmo();
        turn++;

        String shellId = "S" + turn;
        events.add(new ShellFired(turn, tankId, shellId));

        List<Position> line = battlefield.lineOfFire(shooter.position(), shooter.turretDirection());
        if (!line.isEmpty()) {
            Position last = line.getLast();
            battlefield.tankAt(last).ifPresent(target -> {
                int damage = shooter.shotDamage();
                if (random.nextDouble() < 0.2) {
                    damage *= 2;
                }
                int hpBefore = target.health();
                target.takeDamage(damage);
                int dealt = hpBefore - target.health();
                events.add(new TankDamaged(turn, target.id(), dealt, target.health()));
                if (target.isDestroyed()) {
                    events.add(new TankDestroyed(turn, target.id()));
                }
            });
        }

        if (isGameOver()) {
            events.add(new GameOver(turn, winnerId().orElse("")));
        }
        return List.copyOf(events.subList(before, events.size()));
    }

    /** Игра окончена, если живых танков ≤ 1. */
    public boolean isGameOver() {
        return battlefield.aliveTanks().size() <= 1;
    }

    /** id победителя, если игра окончена. */
    public Optional<String> winnerId() {
        List<Tank> alive = battlefield.aliveTanks();
        return alive.size() == 1 ? Optional.of(alive.getFirst().id()) : Optional.empty();
    }

    /**
     * Восстанавливает сервис из снимка для продолжения партии.
     */
    public static BattleService fromSnapshot(BattleSnapshot snap) {
        Battlefield field = new BattleReplay().restoreField(snap);
        BattleService service = new BattleService(field, snap.seed());

        service.turn = snap.turn();
        service.events.addAll(snap.events());

        long randomCalls = snap.events().stream()
                .filter(e -> e instanceof TankDamaged)
                .count();

        for (long i = 0; i < randomCalls; i++) {
            service.random.nextDouble();
        }

        return service;
    }
}
