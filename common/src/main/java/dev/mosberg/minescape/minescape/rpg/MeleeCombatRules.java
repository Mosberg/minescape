package dev.mosberg.minescape.minescape.rpg;

public final class MeleeCombatRules {
    public static final int ATTACK_COOLDOWN_TICKS = CombatCalculator.COMBAT_TICK_MS / 50;

    public record XpAward(int attack, int strength, int hitpoints) {}

    private MeleeCombatRules() {}

    public static XpAward xpForAttack(boolean hit) {
        return hit ? new XpAward(4, 4, 2) : new XpAward(2, 0, 0);
    }

    public static int npcDefenceLevel(double maxHealth) {
        if (!Double.isFinite(maxHealth) || maxHealth <= 0.0) {
            return 1;
        }
        return Math.clamp((int) Math.ceil(maxHealth / 2.0), 1, 99);
    }
}
