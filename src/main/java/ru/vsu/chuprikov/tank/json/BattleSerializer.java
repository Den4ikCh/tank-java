package ru.vsu.chuprikov.tank.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import ru.vsu.chuprikov.tank.model.*;
import ru.vsu.chuprikov.tank.service.BattleService;

import java.io.File;
import java.io.IOException;

/** Сохранение и загрузка состояния боя в JSON. */
public class BattleSerializer {

    private final ObjectMapper mapper;

    public BattleSerializer() {
        this.mapper = new ObjectMapper();
        this.mapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /** Собирает снимок текущего состояния и сохраняет в файл. */
    public void save(Battlefield field, BattleService service, File file) throws IOException {
        BattleSnapshot snapshot = new BattleSnapshot(
                field.width(),
                field.height(),
                field.aliveTanks().stream().map(TankSnapshot::from).toList(),
                field.obstacles().stream().map(ObstacleSnapshot::from).toList(),
                service.turn(),
                service.seed(),
                service.events()
        );
        mapper.writeValue(file, snapshot);
    }

    /** Читает снимок из файла. */
    public BattleSnapshot load(File file) throws IOException {
        return mapper.readValue(file, BattleSnapshot.class);
    }
}