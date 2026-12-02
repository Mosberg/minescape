package dev.mosberg.minescape.minescape.neoforge;

import com.mojang.serialization.Codec;
import dev.mosberg.minescape.minescape.CommonClass;
import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.content.IContentRegistrar;
import dev.mosberg.minescape.minescape.content.ModContent;
import dev.mosberg.minescape.minescape.neoforge.network.MineScapeNetworking;
import dev.mosberg.minescape.minescape.rpg.PlayerSkillsData;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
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
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.level.block.RightClickBlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

@Mod(Constants.MOD_ID)
public final class MineScapeNeoForge {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Constants.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Constants.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constants.MOD_ID);
    private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
        DeferredRegister.create(BuiltInRegistries.TEST_FUNCTION, Constants.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Constants.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<String>> SKILLS_DATA =
        ATTACHMENT_TYPES.register("skills_data", () ->
            AttachmentType.builder(() -> new PlayerSkillsData().serialize())
                .serialize(Codec.STRING.fieldOf("skills_data"))
                .copyOnDeath()
                .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MINESCAPE_TAB =
        TABS.register("minescape_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.minescape"))
            .icon(() -> new ItemStack(MineScapeNeoForgeGameplay.item("rune_scimitar")))
            .displayItems((params, output) -> {
                for (String itemId : ModContent.ALL_ITEM_IDS) {
                    output.accept(MineScapeNeoForgeGameplay.item(itemId));
                }
            })
            .build());

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MINESCAPE_ALTAR_AND_ORES =
        TEST_FUNCTIONS.register("minescape_altar_and_ores", () -> (Consumer<GameTestHelper>) helper -> {
            BlockPos pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos, MineScapeNeoForgeGameplay.block("prayer_altar"));
            helper.assertTrue(
                helper.getBlockState(pos).getLightEmission(helper.getLevel(), helper.absolutePos(pos)) >= 8,
                "Prayer Altar must emit light level 8 or higher");
            PlayerSkillsData data = new PlayerSkillsData();
            data.addXp(Skill.MINING, 100);
            helper.assertTrue(data.getLevel(Skill.MINING) == 2, "100 Mining XP should reach level 2");
            helper.succeed();
        });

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
                        .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                        .strength(strength, 6.0f)
                        .requiresCorrectToolForDrops()
                        .sound(SoundType.STONE)));
                ITEMS.register(name, () -> new BlockItem(block.get(),
                    new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))));
            }

            @Override
            public void registerFunctionalBlock(String name, float strength, int lightLevel) {
                DeferredBlock<Block> block = BLOCKS.register(name, () -> {
                    BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                        .setId(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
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
                            @NonNull BlockHitResult hit
                        ) {
                            if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
                                return InteractionResult.SUCCESS;
                            }
                            switch (name) {
                                case "prayer_altar" -> MineScapeNeoForgeGameplay.usePrayerAltar(serverPlayer, pos);
                                case "lumbridge_lodestone" -> MineScapeNeoForgeGameplay.useLodestone(serverPlayer, pos);
                                case "runescape_anvil" -> MineScapeNeoForgeGameplay.useAnvil(serverPlayer, InteractionHand.MAIN_HAND, pos);
                                default -> {}
                            }
                            return InteractionResult.CONSUME;
                        }
                    };
                });
                ITEMS.register(name, () -> new BlockItem(block.get(),
                    new Item.Properties().setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))));
            }

            @Override
            public void registerSimpleItem(String name, int maxStackSize) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(maxStackSize)));
            }

            @Override
            public void registerCoins(String name) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(64)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand) {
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
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(64)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand) {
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
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(16)
                    .food(food)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand) {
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
            public void registerScimitar(String name, int tierIndex, float attackDamage, float attackSpeed, int requiredAttackLevel) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(1)
                    .sword(tierForIndex(tierIndex), attackDamage, attackSpeed)));
            }

            @Override
            public void registerPickaxe(String name, int tierIndex, float attackDamage, float attackSpeed) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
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
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(1)
                    .humanoidArmor(ArmorMaterials.DIAMOND, armorType)));
            }

            @Override
            public void registerSpellbook(String name) {
                ITEMS.register(name, () -> new Item(new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(1)) {
                    @Override
                    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand) {
                        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                            SpellType spell = player.isShiftKeyDown() ? SpellType.HIGH_ALCHEMY : SpellType.FIRE_STRIKE;
                            if (spell == SpellType.FIRE_STRIKE
                                && MineScapeNeoForgeGameplay.getSkills(serverPlayer).getLevel(Skill.MAGIC) < SpellType.FIRE_STRIKE.requiredLevel()) {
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
                    .setId(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name)))
                    .stacksTo(1)
                    .sword(ToolMaterial.COPPER, 2.0f, -2.4f)));
            }
        });

        modEventBus.addListener(GatherDataEvent.Client.class, event ->
            event.createProvider(MineScapeLanguageProvider::new));
        modEventBus.addListener(RegisterPayloadHandlersEvent.class,
            MineScapeNetworking::register);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        TABS.register(modEventBus);
        TEST_FUNCTIONS.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);

        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) ->
            MineScapeNeoForgeGameplay.onServerTick(event.getServer()));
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
        // Firemaking: right-click with flint and steel on logs
        NeoForge.EVENT_BUS.addListener((RightClickBlockEvent.Pre event) -> {
            if (event.getPlayer() instanceof ServerPlayer serverPlayer && !event.getWorld().isClientSide()) {
                ItemStack held = event.getPlayer().getItemInHand(event.getHand());
                if (held.is(Items.FLINT_AND_STEEL) && event.getState().is(BlockTags.LOGS)) {
                    MineScapeNeoForgeGameplay.onFireLit(serverPlayer, event.getPos(), event.getState());
                }
            }
        });
        // Fishing: picking up raw fish items awards Fishing XP
        // Cooking: picking up cooked fish items awards Cooking XP
        NeoForge.EVENT_BUS.addListener((ItemPickupEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer && !event.getWorld().isClientSide()) {
                ItemStack stack = event.getStack();
                Item fishItem = stack.getItem();
                String path = BuiltInRegistries.ITEM.getKey(fishItem).getPath();
                if (path.startsWith("raw_")) {
                    MineScapeNeoForgeGameplay.onFishCaught(serverPlayer, fishItem);
                } else if (path.startsWith("cooked_")) {
                    MineScapeNeoForgeGameplay.onFoodCooked(serverPlayer, fishItem);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
                MineScapeNeoForgeGameplay.onPlayerAttackEntity(serverPlayer, event.getTarget());
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                event.setAmount(MineScapeNeoForgeGameplay.modifyIncomingDamage(
                    serverPlayer, event.getSource(), event.getAmount()));
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getSource().getEntity() instanceof ServerPlayer killer) {
                MineScapeNeoForgeGameplay.onMobKilled(killer, event.getEntity());
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
            MineScapeNeoForgeCommands.register(event.getDispatcher()));
    }
}
