package dev.mosberg.minescape.minescape.rpg;

/**
 * OSRS-style combat calculation engine.
 * <p>
 * Implements accuracy vs defence roll, hit chance, and max hit calculation
 * based on the formulas documented in {@code OSRS and RS3 Comprehensive Analysis.md}.
 * All methods are loader-neutral pure functions of skill levels and equipment bonuses.
 */
public final class CombatCalculator {

    /** OSRS combat tick in milliseconds (600 ms = 0.6 s server tick). */
    public static final int COMBAT_TICK_MS = 600;

    /** Stance bonuses: Accurate +3 Attack, Aggressive +3 Strength, Controlled +1 to both, Defensive +0. */
    public enum Stance {
        ACCURATE(3, 0, 0),
        AGGRESSIVE(0, 3, 0),
        CONTROLLED(1, 1, 0),
        DEFENSIVE(0, 0, 0);

        public final int attackBonus;
        public final int strengthBonus;
        public final int defenceBonus;

        Stance(int attackBonus, int strengthBonus, int defenceBonus) {
            this.attackBonus = attackBonus;
            this.strengthBonus = strengthBonus;
            this.defenceBonus = defenceBonus;
        }
    }

    private CombatCalculator() {}

    /**
     * Compute the effective attack level for a combat style.
     *
     * @param level         boosted visible skill level
     * @param prayerMultiplier prayer multiplier (e.g. 1.05 for +5%)
     * @param stance        combat stance
     * @param styleBonus    stance bonus for this style (0, 1, or 3)
     * @return effective attack level
     */
    public static int effectiveAttackLevel(int level, double prayerMultiplier, Stance stance, int styleBonus) {
        return (int) Math.floor(level * prayerMultiplier) + stance.attackBonus + styleBonus + 8;
    }

    /**
     * Compute the effective defence level against melee or ranged.
     *
     * @param defenceLevel  boosted visible Defence level
     * @param prayerMultiplier prayer multiplier
     * @param stance        combat stance
     * @return effective defence level
     */
    public static int effectiveDefenceLevel(int defenceLevel, double prayerMultiplier, Stance stance) {
        return (int) Math.floor(defenceLevel * prayerMultiplier) + stance.defenceBonus + 8;
    }

    /**
     * Compute the effective defence level against magic.
     * For players: 30% of Defence + 70% of Magic. For NPCs: Magic level only.
     *
     * @param defenceLevel defender's Defence level
     * @param magicLevel   defender's Magic level
     * @param isPlayer     true if defender is a player
     * @return effective magic defence level
     */
    public static int effectiveMagicDefenceLevel(int defenceLevel, int magicLevel, boolean isPlayer) {
        if (isPlayer) {
            return (int) Math.floor(0.3 * defenceLevel + 0.7 * magicLevel);
        }
        return magicLevel;
    }

    /**
     * Compute the maximum attack roll for melee or ranged.
     *
     * @param effectiveLevel effective attack level
     * @param attackBonus    equipment attack bonus for the style
     * @return maximum attack roll
     */
    public static int maxAttackRoll(int effectiveLevel, int attackBonus) {
        return effectiveLevel * (attackBonus + 64);
    }

    /**
     * Compute the defence roll for melee or ranged.
     *
     * @param effectiveLevel effective defence level
     * @param defenceBonus   equipment defence bonus for the style
     * @return defence roll
     */
    public static int defenceRoll(int effectiveLevel, int defenceBonus) {
        return effectiveLevel * (defenceBonus + 64);
    }

    /**
     * Compute the hit chance from attack roll and defence roll.
     *
     * @param attackRoll  attacker's attack roll
     * @param defenceRoll target's defence roll
     * @return hit chance as a value between 0.0 and 1.0
     */
    public static double hitChance(int attackRoll, int defenceRoll) {
        if (attackRoll < 0 || defenceRoll < 0) {
            throw new IllegalArgumentException("Combat rolls must be non-negative");
        }
        if (attackRoll > defenceRoll) {
            return 1.0 - (double) (defenceRoll + 2) / (2.0 * (attackRoll + 1));
        } else {
            return (double) attackRoll / (2.0 * (defenceRoll + 1));
        }
    }

    /**
     * Roll whether an attack hits based on hit chance.
     *
     * @param hitChance hit chance between 0.0 and 1.0
     * @param random    source of randomness
     * @return true if the attack hits
     */
    public static boolean rollHit(double hitChance, java.util.Random random) {
        return random.nextDouble() < hitChance;
    }

    /**
     * Compute the base maximum hit from effective Strength level and strength bonus.
     *
     * @param strengthLevel effective Strength level
     * @param strengthBonus equipment strength bonus
     * @return base maximum hit (before special attack / prayer / set modifiers)
         */
    public static int baseMaxHit(int effectiveStrengthLevel, int strengthBonus) {
        return Math.max(0, (int) Math.floor(0.5 + effectiveStrengthLevel * (strengthBonus + 64) / 640.0));
    }

    /**
     * Compute the base maximum hit from effective Ranged level and ranged strength bonus.
     *
     * @param effectiveRangedLevel effective Ranged level
     * @param rangedStrength       equipment ranged strength bonus
     * @return base maximum hit (before modifiers)
     */
    public static int baseRangedMaxHit(int effectiveRangedLevel, int rangedStrength) {
        return Math.max(0, (int) Math.floor(0.5 + effectiveRangedLevel * (rangedStrength + 64) / 640.0));
    }

    /**
     * Apply special attack multiplier to a max hit.
     *
     * @param maxHit           current max hit
     * @param specialMultiplier special attack multiplier (e.g. 1.15 for Dragon scimitar)
     * @return modified max hit
     */
    public static int applySpecialAttack(int maxHit, double specialMultiplier) {
        return (int) Math.floor(maxHit * specialMultiplier);
    }

    /**
     * Apply PvP protection prayer damage reduction (×0.6).
     *
     * @param maxHit current max hit
     * @return max hit after PvP protection
     */
    public static int applyPvpProtection(int maxHit) {
        return (int) Math.floor(maxHit * 0.6);
    }

    /**
     * Roll damage uniformly from 0 to maxHit (inclusive). On a successful accuracy roll,
     * a roll of 0 is converted to 1 (OSRS edge case).
     *
     * @param maxHit  maximum possible damage
     * @param random  source of randomness
     * @param hit     whether the accuracy roll succeeded
     * @return damage dealt (0 if miss, 1-maxHit if hit)
     */
    public static int rollDamage(int maxHit, java.util.Random random, boolean hit) {
        if (maxHit < 0) {
            throw new IllegalArgumentException("Maximum hit must be non-negative");
        }
        if (!hit) {
            return 0;
        }
        return (int) Math.max(1L, random.nextLong((long) maxHit + 1));
    }

    /**
     * Combat style enum for determining which attack roll and defence roll to use.
     */
    public enum CombatStyle {
        MELEE_STAB("stab"),
        MELEE_SLASH("slash"),
        MELEE_CRUSH("crush"),
        RANGED("ranged"),
        MAGIC("magic");

        public final String damageType;

        CombatStyle(String damageType) {
            this.damageType = damageType;
        }
    }
}
