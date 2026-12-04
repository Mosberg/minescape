package dev.mosberg.minescape.minescape.content;

/** Loader-neutral registration contract for all MineScape blocks, items, and gear. */
public interface IContentRegistrar {
    void registerOreVein(String name, float strength, int requiredMiningLevel);

    void registerFunctionalBlock(String name, float strength, int lightLevel);

    void registerFarmingPatch(String name, float strength);

    void registerAgilityObstacle(String name, String obstacleType);

    void registerSimpleItem(String name, int maxStackSize);

    void registerCoins(String name);

    void registerBones(String name, int prayerXp);

    void registerFood(String name, int nutrition, float saturation, float healHp);

    void registerScimitar(String name, int tierIndex, float attackDamage, float attackSpeed, int requiredAttackLevel);

    void registerPickaxe(String name, int tierIndex, float attackDamage, float attackSpeed);

    void registerRuneArmor(String name, String slotName);

    void registerSpellbook(String name);

    void registerFireStaff(String name);

    // Fletching items
    void registerBow(String name, int maxStackSize, int requiredFletchingLevel);
    void registerArrow(String name, int maxStackSize, int requiredFletchingLevel);
}
