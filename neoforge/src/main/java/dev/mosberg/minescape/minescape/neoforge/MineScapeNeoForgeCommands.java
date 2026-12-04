package dev.mosberg.minescape.minescape.neoforge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import dev.mosberg.minescape.minescape.rpg.MineScapeEconomy;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.PrayerType;
import dev.mosberg.minescape.minescape.rpg.QuestCatalog;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.SlayerTaskCatalog;
import dev.mosberg.minescape.minescape.rpg.SpellType;
import dev.mosberg.minescape.minescape.rpg.XpTable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /minescape commands on NeoForge.
 */
public final class MineScapeNeoForgeCommands {
    private MineScapeNeoForgeCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("minescape")
                .then(Commands.literal("stats").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PlayerSkillsData data = MineScapeNeoForgeGameplay.getSkills(player);
                    player.sendSystemMessage(Component.literal(
                            "=== MineScape Stats | Combat: " + data.getCombatLevel()
                                    + " | Total: " + data.getTotalLevel()
                                    + " | GP: " + data.getCoins() + " ===")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    for (Skill skill : Skill.values()) {
                        int xp = data.getXp(skill);
                        int lvl = data.getLevel(skill);
                        int rem = XpTable.xpToNextLevel(xp);
                        player.sendSystemMessage(Component.literal(
                                String.format("  %-12s Lvl %-2d (XP: %,d | Next: %,d)",
                                        skill.displayName(), lvl, xp, rem))
                                .withStyle(ChatFormatting.YELLOW));
                    }
                    return 1;
                }))
                .then(Commands.literal("slayer")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            showSlayerStatus(player, MineScapeNeoForgeGameplay.getSkills(player));
                            return 1;
                        })
                        .then(Commands.literal("tasks").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            showSlayerTasks(player);
                            return 1;
                        }))
                        .then(Commands.literal("assign")
                                .then(Commands.argument("task", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            return MineScapeNeoForgeGameplay.assignSlayerTask(
                                                    player, StringArgumentType.getString(ctx, "task")) ? 1 : 0;
                                        }))))
                .then(Commands.literal("quest")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            showQuests(player, MineScapeNeoForgeGameplay.getSkills(player));
                            return 1;
                        })
                        .then(Commands.literal("start")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            return MineScapeNeoForgeGameplay.startQuest(
                                                    player, StringArgumentType.getString(ctx, "id")) ? 1 : 0;
                                        }))))
                .then(Commands.literal("prayer")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    PrayerType prayer = PrayerType.byId(StringArgumentType.getString(ctx, "name"));
                                    return prayer != null && MineScapeNeoForgeGameplay.togglePrayer(player, prayer) ? 1
                                            : 0;
                                })))
                .then(Commands.literal("spell")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    SpellType spell = SpellType.byId(StringArgumentType.getString(ctx, "name"));
                                    return spell != null && MineScapeNeoForgeGameplay.castSpell(player, spell) ? 1 : 0;
                                })))
                .then(Commands.literal("shop").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PlayerSkillsData data = MineScapeNeoForgeGameplay.getSkills(player);
                    player.sendSystemMessage(Component.literal(
                            "=== MineScape General Store (Your GP: " + data.getCoins() + ") ===")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    for (MineScapeEconomy.ShopOffer offer : MineScapeEconomy.shopOffers().values()) {
                        player.sendSystemMessage(Component.literal(
                                "  " + offer.itemId() + " - " + offer.displayName() + " (" + offer.priceGp() + " gp)")
                                .withStyle(ChatFormatting.YELLOW));
                    }
                    return 1;
                }))
                .then(Commands.literal("buy")
                        .then(Commands.argument("item", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    return MineScapeNeoForgeGameplay.buyFromShop(player,
                                            StringArgumentType.getString(ctx, "item"), 1) ? 1 : 0;
                                })
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            return MineScapeNeoForgeGameplay.buyFromShop(
                                                    player,
                                                    StringArgumentType.getString(ctx, "item"),
                                                    IntegerArgumentType.getInteger(ctx, "count")) ? 1 : 0;
                                        })))));
    }

    private static void showSlayerStatus(ServerPlayer player, PlayerSkillsData data) {
        if (!data.hasSlayerTask()) {
            player.sendSystemMessage(Component.literal(
                    "No active Slayer task. Use /minescape slayer tasks to choose one.")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        SlayerTaskCatalog.find(data.getSlayerTaskId()).ifPresent(task ->
                player.sendSystemMessage(Component.literal("Active Slayer task: ")
                        .append(Component.translatable(task.entityTranslationKey()))
                        .append(Component.literal(" (" + data.getSlayerTaskRemaining() + " kills remaining)."))
                        .withStyle(ChatFormatting.YELLOW)));
    }

    private static void showQuests(ServerPlayer player, PlayerSkillsData data) {
        player.sendSystemMessage(Component.literal("MineScape quests:")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        if (data.hasActiveQuest()) {
            data.getActiveQuest().ifPresent(quest -> player.sendSystemMessage(Component.literal(
                    "Active: " + quest.name() + " (" + data.getActiveQuestProgress() + "/"
                            + quest.targetCount() + ")")
                    .withStyle(ChatFormatting.YELLOW)));
        }
        for (QuestCatalog.Quest quest : QuestCatalog.quests()) {
            String state = data.isQuestCompleted(quest.id())
                    ? "Completed"
                    : data.hasActiveQuest()
                            && data.getActiveQuest().map(active -> active.id().equals(quest.id())).orElse(false)
                                    ? "In progress"
                                    : "Available: /minescape quest start " + quest.id();
            player.sendSystemMessage(Component.literal("  " + quest.name() + " - " + state)
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void showSlayerTasks(ServerPlayer player) {
        player.sendSystemMessage(Component.literal("Available Slayer tasks:")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (SlayerTaskCatalog.Task task : SlayerTaskCatalog.tasks()) {
            player.sendSystemMessage(Component.literal(
                    "  /minescape slayer assign " + task.id() + " - Slayer level "
                            + task.requiredSlayerLevel() + ", " + task.killCount() + " kills: ")
                    .append(Component.translatable(task.entityTranslationKey()))
                    .withStyle(ChatFormatting.YELLOW));
        }
    }
}
