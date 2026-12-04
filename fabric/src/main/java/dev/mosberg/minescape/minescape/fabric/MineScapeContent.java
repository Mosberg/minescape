package dev.mosberg.minescape.minescape.fabric;

import dev.mosberg.minescape.minescape.Constants;
import dev.mosberg.minescape.minescape.content.IContentRegistrar;
import dev.mosberg.minescape.minescape.content.ModContent;
import dev.mosberg.minescape.minescape.rpg.Skill;
import dev.mosberg.minescape.minescape.rpg.SpellType;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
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
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public final class MineScapeContent implements IContentRegistrar {
    private static ToolMaterial tierForIndex(int tierIndex) {
        return switch (tierIndex) {
            case 0 -> ToolMaterial.COPPER;
            case 1, 2 -> ToolMaterial.IRON;
            case 3, 4 -> ToolMaterial.DIAMOND;
            default -> ToolMaterial.NETHERITE;
        };
    }

    @Override
    public void registerOreVein(String name, float strength, int requiredMiningLevel) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new Block(BlockBehaviour.Properties.of()
            .setId(blockKey)
            .strength(strength, 6.0f)
            .requiresCorrectToolForDrops()
            .sound(SoundType.STONE));
        register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey)));
    }

    @Override
    public void registerFunctionalBlock(String name, float strength, int lightLevel) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
            .setId(blockKey)
            .strength(strength, 8.0f)
            .sound(SoundType.STONE);
        if (lightLevel > 0) {
            props = props.lightLevel(state -> lightLevel);
        }

        Block block = new Block(props) {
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
                    case "prayer_altar" -> MineScapeGameplay.usePrayerAltar(serverPlayer, pos);
                    case "lumbridge_lodestone" -> MineScapeGameplay.useLodestone(serverPlayer, pos);
                    case "runescape_anvil" -> MineScapeGameplay.useAnvil(serverPlayer, InteractionHand.MAIN_HAND, pos);
                    case "fletching_table" -> MineScapeGameplay.openFletchingTable(serverPlayer);
                    case "runecrafting_altar" -> MineScapeGameplay.useRunecraftingAltar(serverPlayer);
                    default -> {
                    }
                }
                return InteractionResult.CONSUME;
            }
        };
        register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey)));
    }

    @Override
    public void registerFarmingPatch(String name, float strength) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new FarmingPatchBlock(
            BlockBehaviour.Properties.of().setId(blockKey).strength(strength, 2.0f).sound(SoundType.GRAVEL),
            (player, xp) -> {
                if (player instanceof ServerPlayer serverPlayer) {
                    MineScapePlayerAttachment.awardXp(serverPlayer, Skill.FARMING, xp);
                }
            });
        register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey)));
    }

    @Override
    public void registerAgilityObstacle(String name, String obstacleType) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new AgilityObstacleBlock(
            BlockBehaviour.Properties.of().setId(blockKey).strength(1.5f).sound(SoundType.WOOD),
            Objects.requireNonNull(obstacleType),
            MineScapeGameplay::onAgilityObstacleCrossed);
        register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey)));
    }

    @Override
    public void registerSimpleItem(String name, int maxStackSize) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(maxStackSize)));
    }

    @Override
    public void registerCoins(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(64)) {
            @Override
            public @NonNull InteractionResult use(
                @NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand
            ) {
                if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    MineScapeGameplay.depositCoins(serverPlayer, hand);
                }
                return InteractionResult.SUCCESS;
            }
        });
    }

    @Override
    public void registerBones(String name, int prayerXp) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(64)) {
            @Override
            public @NonNull InteractionResult use(
                @NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand
            ) {
                if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    MineScapeGameplay.buryBones(serverPlayer, hand, prayerXp);
                }
                return InteractionResult.SUCCESS;
            }
        });
    }

    @Override
    public void registerFood(String name, int nutrition, float saturation, float healHp) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder()
            .nutrition(nutrition)
            .saturationModifier(saturation)
            .alwaysEdible()
            .build();
        register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(16).food(food)) {
            @Override
            public @NonNull InteractionResult use(
                @NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand
            ) {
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
    public void registerScimitar(
        String name, int tierIndex, float attackDamage, float attackSpeed, int requiredAttackLevel
    ) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new Item(
            new Item.Properties().setId(key).stacksTo(1).sword(tierForIndex(tierIndex), attackDamage, attackSpeed)));
    }

    @Override
    public void registerPickaxe(String name, int tierIndex, float attackDamage, float attackSpeed) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new Item(
            new Item.Properties().setId(key).stacksTo(1).pickaxe(tierForIndex(tierIndex), attackDamage, attackSpeed)));
    }

    @Override
    public void registerRuneArmor(String name, String slotName) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        ArmorType armorType = switch (slotName) {
            case "helmet" -> ArmorType.HELMET;
            case "chestplate" -> ArmorType.CHESTPLATE;
            case "leggings" -> ArmorType.LEGGINGS;
            default -> ArmorType.BOOTS;
        };
        register(BuiltInRegistries.ITEM, key, new Item(
            new Item.Properties().setId(key).stacksTo(1).humanoidArmor(ArmorMaterials.DIAMOND, armorType)));
    }

    @Override
    public void registerSpellbook(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(1)) {
            @Override
            public @NonNull InteractionResult use(
                @NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand
            ) {
                if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    SpellType spell = player.isShiftKeyDown() ? SpellType.HIGH_ALCHEMY : SpellType.FIRE_STRIKE;
                    if (spell == SpellType.FIRE_STRIKE
                        && MineScapePlayerAttachment.get(serverPlayer).getLevel(Skill.MAGIC) < SpellType.FIRE_STRIKE.requiredLevel()) {
                        spell = SpellType.WIND_STRIKE;
                    }
                    MineScapeGameplay.castSpell(serverPlayer, spell);
                }
                return InteractionResult.SUCCESS;
            }
        });
    }

    @Override
    public void registerFireStaff(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new Item(
            new Item.Properties().setId(key).stacksTo(1).sword(ToolMaterial.COPPER, 2.0f, -2.4f)));
    }

    @Override
    public void registerBow(String name, int maxStackSize, int requiredFletchingLevel) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new MineScapeBowItem(
            new Item.Properties().setId(key).stacksTo(maxStackSize).durability(384),
            requiredFletchingLevel
        ));
    }

    @Override
    public void registerArrow(String name, int maxStackSize, int requiredFletchingLevel) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, Objects.requireNonNull(name));
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        register(BuiltInRegistries.ITEM, key, new MineScapeArrowItem(
            new Item.Properties().setId(key).stacksTo(maxStackSize)
        ));
    }

    public static void registerCreativeTab() {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "minescape_tab");
        ResourceKey<CreativeModeTab> key = ResourceKey.create(Registries.CREATIVE_MODE_TAB, id);
        CreativeModeTab tab = FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.minescape"))
            .icon(() -> new ItemStack(MineScapeGameplay.item("rune_scimitar")))
            .displayItems((params, output) -> {
                for (String itemId : ModContent.ALL_ITEM_IDS) {
                    output.accept(MineScapeGameplay.item(itemId));
                }
            })
            .build();
        register(BuiltInRegistries.CREATIVE_MODE_TAB, key, tab);
    }

    @SuppressWarnings("null")
    private static <T> void register(Registry<T> registry, ResourceKey<T> key, T value) {
        Registry.register(registry, key, value);
    }
}
