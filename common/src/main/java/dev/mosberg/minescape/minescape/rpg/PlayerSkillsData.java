package dev.mosberg.minescape.minescape.rpg;

import dev.mosberg.minescape.minescape.Constants;

import java.util.Arrays;
import java.util.Optional;

/**
 * Per-player RuneScape state: skill XP, Prayer points, active Prayer, GP pouch, and Lodestone anchor.
 */
public final class PlayerSkillsData {
    private static final long MAX_COINS = Long.MAX_VALUE / 2;

    private final int[] xp = new int[Skill.values().length];
    private int prayerPoints = 1;
    private PrayerType activePrayer = PrayerType.NONE;
    private long coins = 25L;
    private boolean hasLodestone;
    private int lodestoneX;
    private int lodestoneY;
    private int lodestoneZ;
    private String lodestoneDimension = "minecraft:overworld";
    private String slayerTaskId = "";
    private int slayerTaskRemaining;

    public PlayerSkillsData() {
        for (Skill skill : Skill.values()) {
            xp[skill.ordinal()] = skill.startingXp();
        }
    }

    public int getXp(Skill skill) {
        return xp[skill.ordinal()];
    }

    public void setXp(Skill skill, int amount) {
        xp[skill.ordinal()] = Math.clamp(amount, skill.startingXp(), XpTable.MAX_XP);
        if (skill == Skill.PRAYER && prayerPoints > getLevel(Skill.PRAYER)) {
            prayerPoints = getLevel(Skill.PRAYER);
        }
    }

    public int getLevel(Skill skill) {
        return XpTable.levelForXp(getXp(skill));
    }

    public LevelUpResult addXp(Skill skill, int amount) {
        if (amount <= 0) {
            int lvl = getLevel(skill);
            return new LevelUpResult(skill, lvl, lvl, 0);
        }
        int oldLevel = getLevel(skill);
        int oldXp = getXp(skill);
        long updated = Math.min(XpTable.MAX_XP, (long) oldXp + amount);
        xp[skill.ordinal()] = (int) updated;
        int newLevel = getLevel(skill);
        if (skill == Skill.PRAYER && newLevel > oldLevel) {
            prayerPoints = Math.min(newLevel, prayerPoints + (newLevel - oldLevel));
        }
        return new LevelUpResult(skill, oldLevel, newLevel, (int) (updated - oldXp));
    }

    public int getTotalLevel() {
        int total = 0;
        for (Skill skill : Skill.values()) {
            total += getLevel(skill);
        }
        return total;
    }

    public int getCombatLevel() {
        return XpTable.combatLevel(
            getLevel(Skill.ATTACK),
            getLevel(Skill.STRENGTH),
            getLevel(Skill.DEFENCE),
            getLevel(Skill.HITPOINTS),
            getLevel(Skill.PRAYER),
            getLevel(Skill.RANGED),
            getLevel(Skill.MAGIC));
    }

    public int getPrayerPoints() {
        return prayerPoints;
    }

    public int getMaxPrayerPoints() {
        return getLevel(Skill.PRAYER);
    }

    public void setPrayerPoints(int points) {
        this.prayerPoints = Math.clamp(points, 0, getMaxPrayerPoints());
        if (this.prayerPoints == 0) {
            this.activePrayer = PrayerType.NONE;
        }
    }

    public void restorePrayer() {
        this.prayerPoints = getMaxPrayerPoints();
    }

    public boolean drainPrayer(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (prayerPoints <= 0) {
            activePrayer = PrayerType.NONE;
            return false;
        }
        prayerPoints = Math.max(0, prayerPoints - amount);
        if (prayerPoints == 0) {
            activePrayer = PrayerType.NONE;
            return false;
        }
        return true;
    }

    public PrayerType getActivePrayer() {
        return activePrayer;
    }

    public boolean setActivePrayer(PrayerType prayer) {
        if (prayer == null || prayer == PrayerType.NONE) {
            this.activePrayer = PrayerType.NONE;
            return true;
        }
        if (getLevel(Skill.PRAYER) < prayer.requiredLevel() || prayerPoints <= 0) {
            return false;
        }
        this.activePrayer = prayer;
        return true;
    }

    public long getCoins() {
        return coins;
    }

    public void setCoins(long coins) {
        this.coins = Math.max(0L, Math.min(MAX_COINS, coins));
    }

    public void addCoins(long amount) {
        if (amount > 0L) {
            this.coins = amount >= MAX_COINS - this.coins ? MAX_COINS : this.coins + amount;
        }
    }

    public boolean spendCoins(long amount) {
        if (amount <= 0L) {
            return true;
        }
        if (this.coins < amount) {
            return false;
        }
        this.coins -= amount;
        return true;
    }

    public boolean hasLodestone() {
        return hasLodestone;
    }

    public int getLodestoneX() {
        return lodestoneX;
    }

    public int getLodestoneY() {
        return lodestoneY;
    }

    public int getLodestoneZ() {
        return lodestoneZ;
    }

    public String getLodestoneDimension() {
        return lodestoneDimension;
    }

    public void setLodestone(int x, int y, int z, String dimension) {
        this.hasLodestone = true;
        this.lodestoneX = x;
        this.lodestoneY = y;
        this.lodestoneZ = z;
        this.lodestoneDimension = dimension == null || dimension.isBlank() ? "minecraft:overworld" : dimension;
    }

    public boolean hasSlayerTask() {
        return !slayerTaskId.isEmpty() && slayerTaskRemaining > 0;
    }

    public String getSlayerTaskId() {
        return slayerTaskId;
    }

    public int getSlayerTaskRemaining() {
        return slayerTaskRemaining;
    }

    public boolean assignSlayerTask(SlayerTaskCatalog.Task task) {
        if (task == null
                || !task.equals(SlayerTaskCatalog.find(task.id()).orElse(null))
                || hasSlayerTask()
                || getLevel(Skill.SLAYER) < task.requiredSlayerLevel()) {
            return false;
        }
        slayerTaskId = task.id();
        slayerTaskRemaining = task.killCount();
        return true;
    }

    public Optional<SlayerTaskProgress> progressSlayerTask(String entityId) {
        if (!hasSlayerTask()) {
            return Optional.empty();
        }
        SlayerTaskCatalog.Task task = SlayerTaskCatalog.find(slayerTaskId).orElse(null);
        if (task == null || !task.targetEntityId().equals(entityId)) {
            return Optional.empty();
        }
        slayerTaskRemaining--;
        int remaining = slayerTaskRemaining;
        boolean completed = remaining == 0;
        if (completed) {
            slayerTaskId = "";
        }
        return Optional.of(new SlayerTaskProgress(task, remaining, completed));
    }

    public PlayerSkillsData copy() {
        PlayerSkillsData copy = new PlayerSkillsData();
        System.arraycopy(this.xp, 0, copy.xp, 0, this.xp.length);
        copy.prayerPoints = this.prayerPoints;
        copy.activePrayer = this.activePrayer;
        copy.coins = this.coins;
        copy.hasLodestone = this.hasLodestone;
        copy.lodestoneX = this.lodestoneX;
        copy.lodestoneY = this.lodestoneY;
        copy.lodestoneZ = this.lodestoneZ;
        copy.lodestoneDimension = this.lodestoneDimension;
        copy.slayerTaskId = this.slayerTaskId;
        copy.slayerTaskRemaining = this.slayerTaskRemaining;
        return copy;
    }

    public String serialize() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("v2|");
        for (int i = 0; i < xp.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(xp[i]);
        }
        sb.append('|').append(prayerPoints);
        sb.append('|').append(activePrayer.id());
        sb.append('|').append(coins);
        sb.append('|').append(hasLodestone ? '1' : '0');
        sb.append('|').append(lodestoneX);
        sb.append('|').append(lodestoneY);
        sb.append('|').append(lodestoneZ);
        sb.append('|').append(lodestoneDimension);
        sb.append('|').append(slayerTaskId);
        sb.append('|').append(slayerTaskRemaining);
        return sb.toString();
    }

    public static PlayerSkillsData deserialize(String raw) {
        PlayerSkillsData data = new PlayerSkillsData();
        if (raw == null || raw.isBlank()) {
            return data;
        }
        try {
            String[] parts = raw.split("\\|", -1);
            boolean versionOne = "v1".equals(parts[0]);
            boolean versionTwo = "v2".equals(parts[0]);
            if ((versionOne && parts.length < 10) || (versionTwo && parts.length < 12)
                    || (!versionOne && !versionTwo)) {
                Constants.LOG.warning("Ignoring invalid MineScape player data with an unsupported or incomplete format.");
                return data;
            }
            String[] xpParts = parts[1].split(",");
            Skill[] skills = Skill.values();
            for (int i = 0; i < Math.min(skills.length, xpParts.length); i++) {
                data.setXp(skills[i], Integer.parseInt(xpParts[i]));
            }
            data.setPrayerPoints(Integer.parseInt(parts[2]));
            PrayerType prayer = PrayerType.byId(parts[3]);
            if (prayer != null) {
                data.setActivePrayer(prayer);
            }
            data.setCoins(Long.parseLong(parts[4]));
            if ("1".equals(parts[5])) {
                data.setLodestone(
                    Integer.parseInt(parts[6]),
                    Integer.parseInt(parts[7]),
                    Integer.parseInt(parts[8]),
                    parts[9]);
            }
            if (versionTwo) {
                SlayerTaskCatalog.Task task = parts[10].isEmpty()
                    ? null
                    : SlayerTaskCatalog.find(parts[10]).orElse(null);
                int remaining = Integer.parseInt(parts[11]);
                if ((parts[10].isEmpty() && remaining != 0)
                        || (!parts[10].isEmpty() && (task == null || remaining <= 0
                            || remaining > task.killCount()
                            || data.getLevel(Skill.SLAYER) < task.requiredSlayerLevel()))) {
                    Constants.LOG.warning("Ignoring invalid MineScape Slayer task in saved player data.");
                } else if (task != null) {
                    data.slayerTaskId = task.id();
                    data.slayerTaskRemaining = remaining;
                }
            }
        } catch (NumberFormatException exception) {
            Constants.LOG.log(java.util.logging.Level.WARNING,
                    "Could not parse MineScape player data; using a fresh profile.", exception);
            return new PlayerSkillsData();
        }
        return data;
    }

    @Override
    public String toString() {
        return "PlayerSkillsData[xp=" + Arrays.toString(xp) + ", coins=" + coins + "]";
    }

    public record LevelUpResult(Skill skill, int oldLevel, int newLevel, int xpGained) {
        public boolean leveledUp() {
            return newLevel > oldLevel;
        }
    }

    public record SlayerTaskProgress(SlayerTaskCatalog.Task task, int remaining, boolean completed) {}
}
