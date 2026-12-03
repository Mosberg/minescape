package dev.mosberg.minescape.minescape.rpg;

public final class MeleeCombatState {
    private long nextAttackTick;

    public boolean tryStartAttack(long currentTick, int cooldownTicks) {
        if (cooldownTicks <= 0) {
            throw new IllegalArgumentException("Attack cooldown must be positive");
        }
        if (currentTick < nextAttackTick) {
            return false;
        }
        nextAttackTick = currentTick > Long.MAX_VALUE - cooldownTicks
            ? Long.MAX_VALUE
            : currentTick + cooldownTicks;
        return true;
    }
}
