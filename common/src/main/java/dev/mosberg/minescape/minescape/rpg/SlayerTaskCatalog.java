package dev.mosberg.minescape.minescape.rpg;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class SlayerTaskCatalog {
    public record Task(
        String id,
        String targetEntityId,
        String entityTranslationKey,
        int requiredSlayerLevel,
        int killCount,
        int xpPerKill
    ) {}

    private static final List<Task> TASKS = List.of(
        new Task("zombie", "minecraft:zombie", "entity.minecraft.zombie", 1, 10, 20),
        new Task("skeleton", "minecraft:skeleton", "entity.minecraft.skeleton", 1, 10, 20),
        new Task("spider", "minecraft:spider", "entity.minecraft.spider", 1, 10, 16),
        new Task("creeper", "minecraft:creeper", "entity.minecraft.creeper", 5, 8, 20),
        new Task("enderman", "minecraft:enderman", "entity.minecraft.enderman", 15, 5, 40)
    );
    private static final Map<String, Task> TASKS_BY_ID = Map.of(
        "zombie", TASKS.get(0),
        "skeleton", TASKS.get(1),
        "spider", TASKS.get(2),
        "creeper", TASKS.get(3),
        "enderman", TASKS.get(4)
    );
    private static final Map<String, Task> TASKS_BY_ENTITY = Map.of(
        "minecraft:zombie", TASKS.get(0),
        "minecraft:skeleton", TASKS.get(1),
        "minecraft:spider", TASKS.get(2),
        "minecraft:creeper", TASKS.get(3),
        "minecraft:enderman", TASKS.get(4)
    );

    private SlayerTaskCatalog() {}

    public static List<Task> tasks() {
        return TASKS;
    }

    public static Optional<Task> find(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(TASKS_BY_ID.get(id));
    }

    public static Optional<Task> forEntity(String entityId) {
        return entityId == null ? Optional.empty() : Optional.ofNullable(TASKS_BY_ENTITY.get(entityId));
    }
}
