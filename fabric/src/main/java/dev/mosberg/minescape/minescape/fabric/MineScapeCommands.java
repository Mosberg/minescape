package dev.mosberg.minescape.minescape.fabric;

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
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;

/**
 * /minescape commands for stats, prayers, spells, and the GP General Store.
 */
public final class MineScapeCommands {
    private MineScapeCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("minescape")
                .then(Commands.literal("stats").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PlayerSkillsData data = MineScapePlayerAttachment.get(player);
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
                        showSlayerStatus(player, MineScapePlayerAttachment.get(player));
                        return 1;
                    })
                    .then(Commands.literal("tasks").executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        showSlayerTasks(player);
                        return 1;
                    }))
                    .then(Commands.literal("assign")
                        .then(Commands.argument("task", Objects.requireNonNull(StringArgumentType.word()))
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                return MineScapeGameplay.assignSlayerTask(
                                    player, StringArgumentType.getString(ctx, "task")) ? 1 : 0;
                            }))))
                .then(Commands.literal("quest")
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        showQuests(player, MineScapePlayerAttachment.get(player));
                        return 1;
                    })
                    .then(Commands.literal("start")
                        .then(Commands.argument("id", Objects.requireNonNull(StringArgumentType.word()))
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                return MineScapeGameplay.startQuest(
                                    player, StringArgumentType.getString(ctx, "id")) ? 1 : 0;
                            }))))
                .then(Commands.literal("prayer")
                    .then(Commands.argument("name", Objects.requireNonNull(StringArgumentType.word()))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            PrayerType prayer = PrayerType.byId(name);
                            if (prayer == null) {
                                player.sendSystemMessage(Component.literal(
                                    "Prayers: none, thick_skin, burst_of_strength, clarity_of_thought, superhuman_strength, protect_from_melee")
                                    .withStyle(ChatFormatting.RED));
                                return 0;
                            }
                            return MineScapeGameplay.togglePrayer(player, prayer) ? 1 : 0;
                        })))
                .then(Commands.literal("spell")
                    .then(Commands.argument("name", Objects.requireNonNull(StringArgumentType.word()))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String name = StringArgumentType.getString(ctx, "name");
                            SpellType spell = SpellType.byId(name);
                            if (spell == null) {
                                player.sendSystemMessage(Component.literal(
                                    "Spells: wind_strike, fire_strike, high_alchemy, home_teleport")
                                    .withStyle(ChatFormatting.RED));
                                return 0;
                            }
                            return MineScapeGameplay.castSpell(player, spell) ? 1 : 0;
                        })))
                .then(Commands.literal("shop").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    PlayerSkillsData data = MineScapePlayerAttachment.get(player);
                    player.sendSystemMessage(Component.literal(
                        "=== MineScape General Store (Your GP: " + data.getCoins() + ") ===")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    for (MineScapeEconomy.ShopOffer offer : MineScapeEconomy.shopOffers().values()) {
                        player.sendSystemMessage(Component.literal(
                            "  " + offer.itemId() + " - " + offer.displayName() + " (" + offer.priceGp() + " gp)")
                            .withStyle(ChatFormatting.YELLOW));
                    }
                    player.sendSystemMessage(Component.literal("Use /minescape buy <item_id> [count]")
                        .withStyle(ChatFormatting.GRAY));
                    return 1;
                }))
                .then(Commands.literal("buy")
                    .then(Commands.argument("item", Objects.requireNonNull(StringArgumentType.word()))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String item = StringArgumentType.getString(ctx, "item");
                            return MineScapeGameplay.buyFromShop(player, item, 1) ? 1 : 0;
                        })
                        .then(Commands.argument("count", Objects.requireNonNull(IntegerArgumentType.integer(1, 64)))
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String item = StringArgumentType.getString(ctx, "item");
                                int count = IntegerArgumentType.getInteger(ctx, "count");
                                return MineScapeGameplay.buyFromShop(player, item, count) ? 1 : 0;
                            }))))));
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
                : data.hasActiveQuest() && data.getActiveQuest().map(active -> active.id().equals(quest.id())).orElse(false)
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
