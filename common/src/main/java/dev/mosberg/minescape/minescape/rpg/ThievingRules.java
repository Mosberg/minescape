package dev.mosberg.minescape.minescape.rpg;

import java.util.Optional;

public final class ThievingRules {
    public static final int PICKPOCKET_COOLDOWN_TICKS = 40;

    public static Attempt attempt(Difficulty difficulty, int thievingLevel, int successRoll, int lootRoll) {
        if (successRoll < 0 || successRoll >= 100 || lootRoll < 0 || lootRoll >= 100) {
            throw new IllegalArgumentException("Thieving rolls must be between 0 and 99");
        }
        if (thievingLevel < difficulty.requiredLevel()) {
            return new Attempt(Outcome.LEVEL_TOO_LOW, 0, 0, 0);
        }
        int successChance = Math.min(95, difficulty.baseSuccessChance() + 2 * (thievingLevel - difficulty.requiredLevel()));
        if (successRoll >= successChance) {
            return new Attempt(Outcome.FAILURE, successChance, 0, 0);
        }
        int coinRange = difficulty.maximumCoins() - difficulty.minimumCoins() + 1;
        int coins = difficulty.minimumCoins() + lootRoll % coinRange;
        return new Attempt(Outcome.SUCCESS, successChance, difficulty.xpReward(), coins);
    }

    public static Optional<Difficulty> difficulty(String id) {
        for (Difficulty difficulty : Difficulty.values()) {
            if (difficulty.id.equals(id)) {
                return Optional.of(difficulty);
            }
        }
        return Optional.empty();
    }

    private ThievingRules() {
    }

    public enum Difficulty {
        EASY("easy", 1, 15, 1, 3, 65),
        MEDIUM("medium", 20, 25, 2, 5, 50),
        HARD("hard", 50, 40, 4, 8, 35),
        MASTER("master", 75, 60, 8, 15, 20);

        private final String id;
        private final int requiredLevel;
        private final int xpReward;
        private final int minimumCoins;
        private final int maximumCoins;
        private final int baseSuccessChance;

        Difficulty(
                String id,
                int requiredLevel,
                int xpReward,
                int minimumCoins,
                int maximumCoins,
                int baseSuccessChance) {
            this.id = id;
            this.requiredLevel = requiredLevel;
            this.xpReward = xpReward;
            this.minimumCoins = minimumCoins;
            this.maximumCoins = maximumCoins;
            this.baseSuccessChance = baseSuccessChance;
        }

        public String id() {
            return id;
        }

        public int requiredLevel() {
            return requiredLevel;
        }

        public int xpReward() {
            return xpReward;
        }

        public int minimumCoins() {
            return minimumCoins;
        }

        public int maximumCoins() {
            return maximumCoins;
        }

        public int baseSuccessChance() {
            return baseSuccessChance;
        }
    }

    public enum Outcome {
        SUCCESS,
        FAILURE,
        LEVEL_TOO_LOW
    }

    public record Attempt(Outcome outcome, int successChance, int xpReward, int coins) {
    }
}
