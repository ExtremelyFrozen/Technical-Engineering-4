package com.example.keraddon;

import com.modularmc.kenergy.api.machine.MachineStateStore;
import com.modularmc.kenergy.api.machine.MachineUpgradeHooks;
import com.modularmc.kenergy.api.machine.KERMachines;
import com.modularmc.kenergy.api.machine.MachineDefinition;
import com.modularmc.kenergy.api.option.ChannelTierDefinition;
import com.modularmc.kenergy.api.option.ChannelTiers;
import com.modularmc.kenergy.api.option.Coolant;
import com.modularmc.kenergy.api.option.CoolantTiers;
import com.modularmc.kenergy.api.transmission.TransmissionTiers;
import com.modularmc.kenergy.api.upgrade.KERUpgrades;
import com.modularmc.kenergy.api.upgrade.UpgradeChannels;
import com.modularmc.kenergy.common.block.machine.BaseMachineBlock;
import com.modularmc.kenergy.common.item.upgrades.CustomUpgradeItem;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 附属模组接入 KER API 的最小可编译示例。
 * <p>
 * 覆盖四条公开接入链路：自定义升级通道与升级卡、机器钩子与自定义状态、
 * 自定义线缆/频道/冷却剂档位、以及通过 {@code machine.disabledMachines} 禁用附属机器。
 */
@Mod(ExampleAddon.MOD_ID)
public class ExampleAddon {

    public static final String MOD_ID = "ker_addon_example";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);

    public static final ResourceLocation EXAMPLE_POWER_CHANNEL = ResourceLocation.fromNamespaceAndPath(MOD_ID, "example_power");
    public static final ResourceLocation EXAMPLE_CABLE_TIER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "example_cable");
    public static final ResourceLocation EXAMPLE_CHANNEL_TIER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "example_channel");
    public static final ResourceLocation EXAMPLE_COOLANT_TIER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "example_coolant");

    static {
        // 第三方通道必须带自己的命名空间；ADD 规则表示同通道数值线性累加。
        KERUpgrades.registerChannel(EXAMPLE_POWER_CHANNEL.toString(), 1.0, UpgradeChannels.MergeRule.ADD);
    }

    public static final DeferredHolder<Block, BaseMachineBlock> EXAMPLE_MACHINE =
            BLOCKS.register("example_machine", () -> new BaseMachineBlock());
    public static final DeferredHolder<Block, Block> EXAMPLE_CABLE_BLOCK =
            BLOCKS.register("example_cable", () -> new Block(BlockBehaviour.Properties.of().strength(2.0f)));
    public static final DeferredHolder<Block, Block> EXAMPLE_CHANNEL_BLOCK =
            BLOCKS.register("example_channel", () -> new Block(BlockBehaviour.Properties.of().strength(2.0f)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExampleMachineBlockEntity>>
            EXAMPLE_MACHINE_BE = BLOCK_ENTITIES.register("example_machine", ExampleAddon::createMachineType);

    public static final DeferredHolder<Item, Item> EXAMPLE_COOLANT_ITEM =
            ITEMS.register("example_coolant", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, CustomUpgradeItem> EXAMPLE_UPGRADE =
            KERUpgrades.register(ITEMS, "example_upgrade",
                    Component.translatable("item.ker_addon_example.example_upgrade"),
                    b -> b.category("modifier")
                            .family("example")
                            .tier(1)
                            .maxPerMachine(2)
                            .channel(EXAMPLE_POWER_CHANNEL.toString(), 1.05));

    public ExampleAddon(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ITEMS.registerSimpleBlockItem("example_machine", EXAMPLE_MACHINE);
        ITEMS.registerSimpleBlockItem("example_cable", EXAMPLE_CABLE_BLOCK);
        ITEMS.registerSimpleBlockItem("example_channel", EXAMPLE_CHANNEL_BLOCK);
        modBus.addListener(ExampleAddon::onCommonSetup);
    }

    private static BlockEntityType<ExampleMachineBlockEntity> createMachineType() {
        // 1.21.1 的 BlockEntityType 通过 Builder 注册；类型引用延迟到构造时再取。
        @SuppressWarnings("unchecked")
        BlockEntityType<ExampleMachineBlockEntity>[] ref = new BlockEntityType[1];
        BlockEntityType<ExampleMachineBlockEntity> type = BlockEntityType.Builder.of(
                (pos, state) -> new ExampleMachineBlockEntity(ref[0], pos, state),
                EXAMPLE_MACHINE.get()).build(null);
        ref[0] = type;
        return type;
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            KERMachines.register(new MachineDefinition(
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "example_machine"),
                    "ExampleMachine",
                    1000,
                    "machine_process",
                    0, 1, 0, 1,
                    "block.ker_addon_example.example_machine",
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "machines"),
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, "example_machine"),
                    false));

            // 自定义档位注册与方块/物品绑定；数据包可以用同一 id 覆写数值，或新增档位。
            TransmissionTiers.register(EXAMPLE_CABLE_TIER, 5_000L, 500L);
            TransmissionTiers.bind(EXAMPLE_CABLE_BLOCK.get(), EXAMPLE_CABLE_TIER);
            ChannelTiers.register(EXAMPLE_CHANNEL_TIER, new ChannelTierDefinition(32, 1000, 5000));
            ChannelTiers.bind(EXAMPLE_CHANNEL_BLOCK.get(), EXAMPLE_CHANNEL_TIER);
            CoolantTiers.register(EXAMPLE_COOLANT_TIER, new Coolant(7, 30, 32));
            // 自定义冷却剂物品通过 resources 下的 coolant_tier DataMap 绑定到该档位。
        });
    }

    /** 示例状态键：全部带命名空间，只会序列化为标量字符串。 */
    public static final class StateKeys {
        public static final ResourceLocation TICK_COUNT = ResourceLocation.fromNamespaceAndPath(MOD_ID, "tick_count");
        public static final ResourceLocation PURIFIED = ResourceLocation.fromNamespaceAndPath(MOD_ID, "purified");
        public static final ResourceLocation LAST_RECIPE = ResourceLocation.fromNamespaceAndPath(MOD_ID, "last_recipe");

        private StateKeys() {}
    }

    /** 示例机器钩子：覆写三钩子并读写受限持久化状态。 */
    public static final class ExampleHooks implements MachineUpgradeHooks {

        @Override
        public void onUpgradesChanged(com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity machine,
                                      java.util.Map<ResourceLocation, Double> channels) {
            MachineStateStore state = customState(machine);
            state.putDouble(ResourceLocation.fromNamespaceAndPath(MOD_ID, "last_power"),
                    channels.getOrDefault(EXAMPLE_POWER_CHANNEL, 1.0));
        }

        @Override
        public void onMachineTick(com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity machine) {
            MachineStateStore state = customState(machine);
            state.putInt(StateKeys.TICK_COUNT, state.getInt(StateKeys.TICK_COUNT, 0) + 1);
        }

        @Override
        public void onRecipeCompleted(com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity machine,
                                      ResourceLocation recipeId, int batch) {
            MachineStateStore state = customState(machine);
            state.putString(StateKeys.LAST_RECIPE, recipeId.toString());
            state.putBoolean(StateKeys.PURIFIED, batch > 0);
        }
    }
}