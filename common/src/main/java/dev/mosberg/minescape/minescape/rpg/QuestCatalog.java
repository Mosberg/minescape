package dev.mosberg.minescape.minescape.rpg;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class QuestCatalog {
    public record Quest(
            String id,
            String name,
            String targetBlockId,
            int targetCount,
            Skill rewardSkill,
            int rewardXp) {
    }

    private static final List<Quest> QUESTS = List.of(
            new Quest("a_copper_beginning", "A Copper Beginning", "minescape:copper_ore_vein", 3, Skill.MINING, 60));
    private static final Map<String, Quest> QUESTS_BY_ID = Map.of(QUESTS.getFirst().id(), QUESTS.getFirst());

    private QuestCatalog() {
    }

    public static List<Quest> quests() {
        return QUESTS;
    }

    public static Optional<Quest> find(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(QUESTS_BY_ID.get(id));
    }
}
