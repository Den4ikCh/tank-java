package ru.vsu.chuprikov.tank.event;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = TankMoved.class, name = "moved"),
        @JsonSubTypes.Type(value = TankRotated.class, name = "rotated"),
        @JsonSubTypes.Type(value = ShellFired.class, name = "fired"),
        @JsonSubTypes.Type(value = TankDamaged.class, name = "damaged"),
        @JsonSubTypes.Type(value = TankDestroyed.class, name = "destroyed"),
        @JsonSubTypes.Type(value = GameOver.class, name = "gameOver")
})
public sealed interface BattleEvent permits
        TankMoved, TankRotated, ShellFired, TankDamaged, TankDestroyed, GameOver {
    int turn();
}