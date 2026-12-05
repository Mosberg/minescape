package dev.mosberg.minescape.minescape.neoforge;

import java.util.function.Consumer;

import org.jspecify.annotations.NonNull;

import com.mojang.serialization.Codec;

import dev.mosberg.minescape.minescape.CommonClass;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.content.IContentRegistrar;
import dev.mosberg.minescape.minescape.content.ModContent;
import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.FletchingRecipes;
import dev.mosberg.minescape.minescape.rpg.MeleeCombatRules;
import dev.mosberg.minescape.minescape.rpg.MeleeCombatState;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
import dev.mosberg.minescape.minescape.rpg.SlayerTaskCatalog;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.SpellType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(Constants.MOD_ID)
public final class MineScapeNeoForge {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Constants.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Constants.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB,
            Constants.MOD_ID);
    private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS = DeferredRegister
            .create(BuiltInRegistries.TEST_FUNCTION, Constants.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister
            .create(NeoForgeRegistries.ATTACHMENT_TYPES, Constants.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<String>> SKILLS_DATA = ATTACHMENT_TYPES
            .register("skills_data", () -> AttachmentType.builder(() -> new PlayerSkillsData().serialize())
                    .serialize(Codec.STRING.fieldOf("skills_data"))
                    .copyOnDeath()
                    .build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MeleeCombatState>> MELEE_COMBAT_STATE =
            ATTACHMENT_TYPES.register("melee_combat_state",
                    () -> AttachmentType.builder(MeleeCombatState::new).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MINESCAPE_TAB = TABS.register("minescape_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.minescape"))
                    .icon(() -> new ItemStack(MineScapeNeoForgeGameplay.item("rune_scimitar")))
                    .displayItems((params, output) -> {
                        for (String itemId : ModContent.ALL_ITEM_IDS) {
                            output.accept(MineScapeNeoForgeGameplay.item(itemId));
                        }
                    })
                    .build());

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MINESCAPE_ALTAR_AND_ORES = TEST_FUNCTIONS
            .register("minescape_altar_and_ores", () -> (Consumer<GameTestHelper>) helper -> {
                BlockPos pos = new BlockPos(1, 1, 1);
                helper.setBlock(pos, MineScapeNeoForgeGameplay.block("prayer_altar"));
                helper.assertTrue(
                        helper.getBlockState(pos).getLightEmission(helper.getLevel(), helper.absolutePos(pos)) >= 8,
                        "Prayer Altar must emit light level 8 or higher");
                helper.assertTrue(
                        MineScapeNeoForgeGameplay.block("runecrafting_altar").defaultBlockState()
                                .getLightEmission(helper.getLevel(), helper.absolutePos(pos)) >= 8,
                        "Runecrafting Altar must emit light level 8 or higher");
                helper.assertTrue(
                        MineScapeNeoForgeGameplay.item("rune_essence") != net.minecraft.world.item.Items.AIR,
                        "Rune Essence must be registered");
                helper.assertTrue(
                        MineScapeNeoForgeGameplay.block("farming_patch").defaultBlockState()
                                .getValue(FarmingPatchBlock.AGE) == 0
                                && MineScapeNeoForgeGameplay.item("guam_seed") != net.minecraft.world.item.Items.AIR
                                && MineScapeNeoForgeGameplay.item("guam_leaf") != net.minecraft.world.item.Items.AIR,
                        "The farming patch, seed, and harvest output must be registered");
                helper.assertTrue(
                        MineScapeNeoForgeGameplay.block("agility_rope") instanceof AgilityObstacleBlock
                                && MineScapeNeoForgeGameplay.block("agility_balance") instanceof AgilityObstacleBlock
                                && MineScapeNeoForgeGameplay.block("agility_wall") instanceof AgilityObstacleBlock,
                        "All three ordered Agility course obstacles must be registered");
                Item bow = MineScapeNeoForgeGameplay.item("magic_shortbow");
                Item arrow = MineScapeNeoForgeGameplay.item("rune_arrows");
                helper.assertTrue(bow instanceof BowItem && new ItemStack(bow).getMaxDamage() == 384,
                        "MineScape bows must be durable vanilla BowItems");
                helper.assertTrue(arrow instanceof ArrowItem, "MineScape arrows must be vanilla ArrowItems");
                helper.assertTrue(new ItemStack(arrow).is(ItemTags.ARROWS),
                        "MineScape arrows must be accepted by vanilla bows");
                PlayerSkillsData data = new PlayerSkillsData();
                data.addXp(Skill.MINING, 100);
                helper.assertTrue(data.getLevel(Skill.MINING) == 2, "100 Mining XP should reach level 2");
                helper.succeed();
            });

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MINESCAPE_FLETCHING = TEST_FUNCTIONS
            .register("minescape_fletching", () -> (Consumer<GameTestHelper>) helper -> {
                Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
                PlayerSkillsData data = new PlayerSkillsData();
                Item oakLogs = MineScapeNeoForgeGameplay.item("oak_logs");
                Item logs = MineScapeNeoForgeGameplay.item("logs");
                Item bowString = MineScapeNeoForgeGameplay.item("bow_string");
                Item arrowShafts = MineScapeNeoForgeGameplay.item("arrow_shafts");
                Item feathers = MineScapeNeoForgeGameplay.item("feathers");

                player.getInventory().add(new ItemStack(oakLogs));
                player.getInventory().add(new ItemStack(bowString));
                MineScapeNeoForgeGameplay.FletchingResult underLevel =
                        MineScapeNeoForgeGameplay.craftFletching(
                                player.getInventory(), data, "oak_shortbow", FletchingRecipes.Category.BOWS);
                helper.assertTrue(
                        underLevel.failure() == MineScapeNeoForgeGameplay.FletchingFailure.LEVEL_TOO_LOW
                                && inventoryCount(player, oakLogs) == 1
                                && inventoryCount(player, bowString) == 1
                                && data.getXp(Skill.FLETCHING) == 0,
                        "A player below the recipe level must keep the required materials");

                MineScapeNeoForgeGameplay.FletchingResult wrongCategory =
                        MineScapeNeoForgeGameplay.craftFletching(
                                player.getInventory(), data, "shortbow", FletchingRecipes.Category.ARROWS);
                helper.assertTrue(
                        wrongCategory.failure() == MineScapeNeoForgeGameplay.FletchingFailure.WRONG_CATEGORY
                                && inventoryCount(player, oakLogs) == 1
                                && data.getXp(Skill.FLETCHING) == 0,
                        "A recipe submitted to the wrong category must not consume materials");

                MineScapeNeoForgeGameplay.FletchingResult missingMaterials =
                        MineScapeNeoForgeGameplay.craftFletching(
                                player.getInventory(), data, "shortbow", FletchingRecipes.Category.BOWS);
                helper.assertTrue(
                        missingMaterials.failure() == MineScapeNeoForgeGameplay.FletchingFailure.MISSING_MATERIALS
                                && inventoryCount(player, oakLogs) == 1
                                && inventoryCount(player, bowString) == 1
                                && data.getXp(Skill.FLETCHING) == 0,
                        "A recipe missing materials must not consume the materials it does have");

                player.getInventory().add(new ItemStack(logs));
                MineScapeNeoForgeGameplay.FletchingResult shortbow =
                        MineScapeNeoForgeGameplay.craftFletching(
                                player.getInventory(), data, "shortbow", FletchingRecipes.Category.BOWS);
                helper.assertTrue(
                        shortbow.succeeded()
                                && inventoryCount(player, logs) == 0
                                && inventoryCount(player, bowString) == 0
                                && inventoryCount(player, MineScapeNeoForgeGameplay.item("shortbow")) == 1
                                && data.getXp(Skill.FLETCHING) == 8,
                        "A valid shortbow action must consume inputs, create output, and award XP");

                player.getInventory().add(new ItemStack(arrowShafts, 15));
                player.getInventory().add(new ItemStack(feathers, 15));
                MineScapeNeoForgeGameplay.FletchingResult arrows =
                        MineScapeNeoForgeGameplay.craftFletching(
                                player.getInventory(), data, "bronze_arrows", FletchingRecipes.Category.ARROWS);
                helper.assertTrue(
                        arrows.succeeded()
                                && inventoryCount(player, arrowShafts) == 0
                                && inventoryCount(player, feathers) == 0
                                && inventoryCount(player, MineScapeNeoForgeGameplay.item("bronze_arrows")) == 15
                                && data.getXp(Skill.FLETCHING) == 68,
                        "A valid arrow action must consume materials, create a batch, and award XP");

                PlayerSkillsData runecraftingData = new PlayerSkillsData();
                MineScapeNeoForgeGameplay.RunecraftingResult missingEssence =
                        MineScapeNeoForgeGameplay.craftRunecrafting(player.getInventory(), runecraftingData, "air");
                helper.assertTrue(
                        missingEssence.failure() == MineScapeNeoForgeGameplay.RunecraftingFailure.MISSING_ESSENCE
                                && runecraftingData.getXp(Skill.RUNECRAFT) == 0,
                        "The altar must not award XP when the player has no rune essence");
                player.getInventory().add(new ItemStack(MineScapeNeoForgeGameplay.item("rune_essence")));
                MineScapeNeoForgeGameplay.RunecraftingResult airRune =
                        MineScapeNeoForgeGameplay.craftRunecrafting(
                                player.getInventory(), runecraftingData, "air");
                helper.assertTrue(
                        airRune.succeeded()
                                && inventoryCount(player, MineScapeNeoForgeGameplay.item("rune_essence")) == 0
                                && inventoryCount(player, MineScapeNeoForgeGameplay.item("air_rune")) == 1
                                && runecraftingData.getXp(Skill.RUNECRAFT) == airRune.recipe().xpReward(),
                        "A valid altar craft must consume essence, create an air rune, and award XP");
                helper.succeed();
            });

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MINESCAPE_PLAYER_STATE =
            TEST_FUNCTIONS.register("minescape_player_state", () -> (Consumer<GameTestHelper>) helper -> {
                Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
                PlayerSkillsData data = new PlayerSkillsData();
                helper.assertTrue(
                        data.assignSlayerTask(SlayerTaskCatalog.find("zombie").orElseThrow()),
                        "A level-1 player must be able to accept a zombie Slayer task");
                player.setData(SKILLS_DATA.get(), data.serialize());
                PlayerSkillsData restored = PlayerSkillsData.deserialize(player.getData(SKILLS_DATA.get()));
                helper.assertTrue(
                        "zombie".equals(restored.getSlayerTaskId()) && restored.getSlayerTaskRemaining() == 10,
                        "NeoForge player attachments must persist Slayer task progress");

                helper.assertTrue(
                        restored.startQuest("a_copper_beginning"),
                        "A new player must be able to start the copper quest");
                for (int i = 0; i < 3; i++) {
                    restored.progressQuest("minescape:copper_ore_vein");
                }
                restored.addXp(Skill.MINING, 60);
                player.setData(SKILLS_DATA.get(), restored.serialize());
                restored = PlayerSkillsData.deserialize(player.getData(SKILLS_DATA.get()));
                helper.assertTrue(
                        restored.isQuestCompleted("a_copper_beginning")
                                && restored.getXp(Skill.MINING) == 60
                                && restored.progressQuest("minescape:copper_ore_vein").isEmpty(),
                        "NeoForge player attachments must persist completed quests without repeat rewards");

                MeleeCombatState combatState = player.getData(MELEE_COMBAT_STATE.get());
                helper.assertTrue(
                        combatState.tryStartAttack(100, MeleeCombatRules.ATTACK_COOLDOWN_TICKS)
                                && !combatState.tryStartAttack(111, MeleeCombatRules.ATTACK_COOLDOWN_TICKS),
                        "NeoForge player attachments must enforce melee cooldowns");
                helper.assertTrue(
                        dev.mosberg.minescape.minescape.rpg.ClientActionRules.isValid("prayer", "thick_skin")
                                && dev.mosberg.minescape.minescape.rpg.ClientActionRules.isValid("buy", "air_rune")
                                && !dev.mosberg.minescape.minescape.rpg.ClientActionRules.isValid("unknown", "anything"),
                        "NeoForge must apply the shared client-action allowlist");
                helper.succeed();
            });

    private static int inventoryCount(Player player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static ToolMaterial tierForIndex(int tierIndex) {
        return switch (tierIndex) {
            case 0 -> ToolMaterial.COPPER;
            case 1, 2 -> ToolMaterial.IRON;
            case 3, 4 -> ToolMaterial.DIAMOND;
            default -> ToolMaterial.NETHERITE;
        };
    }

    public MineScapeNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        CommonClass.init();
        modContainer.registerConfig(ModConfig.Type.LOCAL, MineScapeConfig.SPEC);

        ModContent.register(new IContentRegistrar() {
            @Override
            public void registerOreVein(String name, float strength, int requiredMiningLevel) {
                DeferredBlock<Block> block = BLOCKS.register(name, () -> new Block(
                        BlockBehaviour.Properties.of()
                                .setId(ResourceKey.create(Registries.BLOCK,
                                        Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                                .strength(strength, 6.0f)
                                .requiresCorrectToolForDrops()
                                .sound(SoundType.STONE)));
                ITEMS.register(name, () -> new BlockItem(block.get(),
                        new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))));
            }

            @Override
            public void registerFunctionalBlock(String name, float strength, int lightLevel) {
                DeferredBlock<Block> block = BLOCKS.register(name, () -> {
                    BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                            .setId(ResourceKey.create(Registries.BLOCK,
                                    Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                            .strength(strength, 8.0f)
                            .sound(SoundType.STONE);
                    if (lightLevel > 0) {
                        props = props.lightLevel(state -> lightLevel);
                    }
                    return new Block(props) {
                        @Override
                        protected @NonNull InteractionResult useWithoutItem(
                                @NonNull BlockState state,
                                @NonNull Level level,
                                @NonNull BlockPos pos,
                                @NonNull Player player,
                                @NonNull BlockHitResult hit) {
                            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                                return InteractionResult.SUCCESS;
                            }
                            switch (name) {
                                case "prayer_altar" -> MineScapeNeoForgeGameplay.usePrayerAltar(serverPlayer, pos);
                                case "lumbridge_lodestone" -> MineScapeNeoForgeGameplay.useLodestone(serverPlayer, pos);
                                case "runescape_anvil" ->
                                    MineScapeNeoForgeGameplay.useAnvil(serverPlayer, InteractionHand.MAIN_HAND, pos);
                                case "fletching_table" ->
                                    MineScapeNeoForgeGameplay.openFletchingTable(serverPlayer);
                                case "runecrafting_altar" ->
                                    MineScapeNeoForgeGameplay.useRunecraftingAltar(serverPlayer);
                                default -> {
                                }
                            }
                            return InteractionResult.CONSUME;
                        }
                    };
                });
                ITEMS.register(name, () -> new BlockItem(block.get(),
                        new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))));
            }

            @Override
            public void registerFarmingPatch(String name, float strength) {
                DeferredBlock<Block> block = BLOCKS.register(name, () -> new FarmingPatchBlock(
                        BlockBehaviour.Properties.of()
                                .setId(ResourceKey.create(Registries.BLOCK,
                                        Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                                .strength(strength, 2.0f)
                                .sound(SoundType.GRAVEL),
                        (player, xp) -> {
                            if (player instanceof ServerPlayer serverPlayer) {
                                MineScapeNeoForgeGameplay.awardXp(serverPlayer, Skill.FARMING, xp);
                            }
                        }));
                ITEMS.register(name, () -> new BlockItem(block.get(),
                        new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))));
            }

            @Override
            public void registerAgilityObstacle(String name, String obstacleType) {
                DeferredBlock<Block> block = BLOCKS.register(name, () -> new AgilityObstacleBlock(
                        BlockBehaviour.Properties.of()
                                .setId(ResourceKey.create(Registries.BLOCK,
                                        Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                                .strength(1.5f)
                                .sound(SoundType.WOOD),
                        obstacleType,
                        MineScapeNeoForgeGameplay::onAgilityObstacleCrossed));
                ITEMS.register(name, () -> new BlockItem(block.get(),
                        new Item.Properties().setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))));
            }

            @Override
            public void registerSimpleItem(String name, int maxStackSize) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(maxStackSize)));
            }

            @Override
            public void registerCoins(String name) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(64)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player,
                            @NonNull InteractionHand hand) {
                        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                            MineScapeNeoForgeGameplay.depositCoins(serverPlayer, hand);
                        }
                        return InteractionResult.SUCCESS;
                    }
                });
            }

            @Override
            public void registerBones(String name, int prayerXp) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(64)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player,
                            @NonNull InteractionHand hand) {
                        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                            MineScapeNeoForgeGameplay.buryBones(serverPlayer, hand, prayerXp);
                        }
                        return InteractionResult.SUCCESS;
                    }
                });
            }

            @Override
            public void registerFood(String name, int nutrition, float saturation, float healHp) {
                FoodProperties food = new FoodProperties.Builder()
                        .nutrition(nutrition)
                        .saturationModifier(saturation)
                        .alwaysEdible()
                        .build();
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(16)
                        .food(food)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player,
                            @NonNull InteractionHand hand) {
                        ItemStack stack = player.getItemInHand(hand);
                        if (player.getHealth() < player.getMaxHealth()) {
                            if (!level.isClientSide()) {
                                player.heal(healHp);
                                stack.shrink(1);
                            }
                            return InteractionResult.SUCCESS;
                        }
                        return super.use(level, player, hand);
                    }
                });
            }

            @Override
            public void registerScimitar(String name, int tierIndex, float attackDamage, float attackSpeed,
                    int requiredAttackLevel) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(1)
                        .sword(tierForIndex(tierIndex), attackDamage, attackSpeed)));
            }

            @Override
            public void registerPickaxe(String name, int tierIndex, float attackDamage, float attackSpeed) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(1)
                        .pickaxe(tierForIndex(tierIndex), attackDamage, attackSpeed)));
            }

            @Override
            public void registerRuneArmor(String name, String slotName) {
                ArmorType armorType = switch (slotName) {
                    case "helmet" -> ArmorType.HELMET;
                    case "chestplate" -> ArmorType.CHESTPLATE;
                    case "leggings" -> ArmorType.LEGGINGS;
                    default -> ArmorType.BOOTS;
                };
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(1)
                        .humanoidArmor(ArmorMaterials.DIAMOND, armorType)));
            }

            @Override
            public void registerSpellbook(String name) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(1)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player,
                            @NonNull InteractionHand hand) {
                        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                            SpellType spell = player.isShiftKeyDown() ? SpellType.HIGH_ALCHEMY : SpellType.FIRE_STRIKE;
                            if (spell == SpellType.FIRE_STRIKE
                                    && MineScapeNeoForgeGameplay.getSkills(serverPlayer)
                                            .getLevel(Skill.MAGIC) < SpellType.FIRE_STRIKE.requiredLevel()) {
                                spell = SpellType.WIND_STRIKE;
                            }
                            MineScapeNeoForgeGameplay.castSpell(serverPlayer, spell);
                        }
                        return InteractionResult.SUCCESS;
                    }
                });
            }

            @Override
            public void registerFireStaff(String name) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(1)
                        .sword(ToolMaterial.COPPER, 2.0f, -2.4f)));
            }

            @Override
            public void registerBow(String name, int maxStackSize, int requiredFletchingLevel) {
                ITEMS.register(name, () -> new MineScapeBowItem(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(maxStackSize)
                        .durability(384), requiredFletchingLevel));
            }

            @Override
            public void registerArrow(String name, int maxStackSize, int requiredFletchingLevel) {
                ITEMS.register(name, () -> new MineScapeArrowItem(new Item.Properties()
                        .setId(ResourceKey.create(Registries.ITEM,
                                Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .stacksTo(maxStackSize)));
            }
        });

        modEventBus.addListener(GatherDataEvent.Client.class,
                event -> event.createProvider(MineScapeLanguageProvider::new));
        modEventBus.addListener(RegisterPayloadHandlersEvent.class,
                MineScapeNetworking::register);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        TABS.register(modEventBus);
        TEST_FUNCTIONS.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);

        NeoForge.EVENT_BUS
                .addListener((ServerTickEvent.Post event) -> MineScapeNeoForgeGameplay.onServerTick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                MineScapeNetworking.sendSkills(serverPlayer, MineScapeNeoForgeGameplay.getSkills(serverPlayer));
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                MineScapeNetworking.sendSkills(serverPlayer, MineScapeNeoForgeGameplay.getSkills(serverPlayer));
            }
        });
        NeoForge.EVENT_BUS.addListener((BreakBlockEvent event) -> {
            if (event.getPlayer() instanceof ServerPlayer serverPlayer) {
                if (!MineScapeNeoForgeGameplay.canBreakBlock(serverPlayer, event.getState())) {
                    event.setCanceled(true);
                } else {
                    MineScapeNeoForgeGameplay.onBlockBroken(serverPlayer, event.getState());
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (event.getTarget() instanceof LivingEntity) {
                if (event.getEntity().level().isClientSide()) {
                    boolean ready = event.getEntity().getData(MELEE_COMBAT_STATE.get()).tryStartAttack(
                            event.getEntity().level().getGameTime(),
                            MeleeCombatRules.ATTACK_COOLDOWN_TICKS);
                    if (!ready) {
                        event.setCanceled(true);
                    }
                } else if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                    MineScapeNeoForgeGameplay.onPlayerAttackEntity(serverPlayer, event.getTarget());
                    event.setCanceled(true);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (!(event.getEntity() instanceof ServerPlayer player)
                    || event.getHand() != InteractionHand.MAIN_HAND
                    || !player.isShiftKeyDown()
                    || player.isSpectator()) {
                return;
            }
            String difficulty;
            if (event.getTarget() instanceof Villager villager && !villager.isBaby()) {
                difficulty = "easy";
            } else if (event.getTarget() instanceof WanderingTrader) {
                difficulty = "medium";
            } else {
                return;
            }
            MineScapeNeoForgeGameplay.onPickpocketNPC(player, difficulty);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                if (MineScapeNeoForgeGameplay.blocksIncomingDamage(serverPlayer, event.getSource())) {
                    event.setCanceled(true);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                MineScapeNeoForgeGameplay.onMobKilled(killer, event.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post event) -> {
            if (event.getHealthDamage() > 0.0F) {
                MineScapeNeoForgeGameplay.awardRangedHitXp(event.getSource());
            }
        });
        NeoForge.EVENT_BUS.addListener((ItemFishedEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                for (ItemStack drop : event.getDrops()) {
                    MineScapeNeoForgeGameplay.onFishCaught(player, drop);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.ItemSmeltedEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                MineScapeNeoForgeGameplay.onFoodCooked(player, event.getSmelting());
            }
        });
        NeoForge.EVENT_BUS.addListener(
                (RegisterCommandsEvent event) -> MineScapeNeoForgeCommands.register(event.getDispatcher()));
    }
}
