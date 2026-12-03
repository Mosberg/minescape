package dev.mosberg.minescape.minescape.rpg;

import java.util.Map;
import java.util.Optional;

public final class MeleeWeaponRules {
    public record Profile(
        int requiredAttackLevel,
        int attackBonus,
        int strengthBonus,
        CombatCalculator.CombatStyle combatStyle
    ) {}

    private static final Map<String, Profile> PROFILES = Map.ofEntries(
        Map.entry("minescape:bronze_scimitar", new Profile(1, 14, 3, CombatCalculator.CombatStyle.MELEE_SLASH)),
        Map.entry("minescape:iron_scimitar", new Profile(1, 21, 8, CombatCalculator.CombatStyle.MELEE_SLASH)),
        Map.entry("minescape:steel_scimitar", new Profile(5, 27, 13, CombatCalculator.CombatStyle.MELEE_SLASH)),
        Map.entry("minescape:mithril_scimitar", new Profile(20, 35, 18, CombatCalculator.CombatStyle.MELEE_SLASH)),
        Map.entry("minescape:adamant_scimitar", new Profile(30, 45, 25, CombatCalculator.CombatStyle.MELEE_SLASH)),
        Map.entry("minescape:rune_scimitar", new Profile(40, 58, 33, CombatCalculator.CombatStyle.MELEE_SLASH)),
        Map.entry("minescape:dragon_scimitar", new Profile(60, 67, 40, CombatCalculator.CombatStyle.MELEE_SLASH)),
        Map.entry("minescape:abyssal_whip", new Profile(70, 70, 42, CombatCalculator.CombatStyle.MELEE_SLASH))
    );

    private MeleeWeaponRules() {}

    public static Optional<Profile> profileFor(String itemId) {
        return Optional.ofNullable(PROFILES.get(itemId));
    }
}
