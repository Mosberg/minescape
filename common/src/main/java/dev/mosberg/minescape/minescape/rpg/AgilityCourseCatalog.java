package dev.mosberg.minescape.minescape.rpg;

import java.util.List;

public final class AgilityCourseCatalog {
    public static final List<Obstacle> STARTER_COURSE = List.of(
        new Obstacle("rope", 5),
        new Obstacle("balance", 5),
        new Obstacle("wall", 15)
    );
    public static final int LAP_COMPLETION_XP = 20;

    private AgilityCourseCatalog() {
    }

    public record Obstacle(String id, int xpReward) {
    }
}
