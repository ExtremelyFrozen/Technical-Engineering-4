package com.modularmc.kenergy.common.block.machine;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.blockentity.CmBlockEntity;
import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;
import com.modularmc.kenergy.common.blockentity.CableBlockEntity;
import com.modularmc.kenergy.common.blockentity.PipeBlockEntity;
import com.modularmc.kenergy.common.data.KERTags;
import com.modularmc.kenergy.common.gui.KERMachineBlockUIFactory;
import com.modularmc.kenergy.common.item.upgrades.UpgradeInstallHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import org.jetbrains.annotations.Nullable;

public class BaseMachineBlock extends Block implements EntityBlock, BlockUIMenuType.BlockUI {

    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /**
     * 机器方块统一属性：铁块级硬度、需要正确工具、工作时发光。
     *
     * <p>
     * 注册处必须经 {@code .properties(BaseMachineBlock::applyMachineProperties)} 套用：
     * Registrate 的 {@code block(name, factory)} 把自身默认 Properties 传进 {@code (Properties)}
     * 构造，无参构造不会执行；漏套用则方块落到原版默认硬度 0（一碰即碎）。
     */
    public static BlockBehaviour.Properties applyMachineProperties(BlockBehaviour.Properties props) {
        return props.mapColor(MapColor.METAL)
                // 与铁块同硬度：机器不该被随手挖掉，线缆/管道在 CableBased 里另设低硬度
                .strength(5, 6)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE)
                .lightLevel(state -> state.getValue(ACTIVE) ? 6 : 0);
    }

    public BaseMachineBlock() {
        this(applyMachineProperties(Properties.of()));
    }

    public BaseMachineBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            if (type.isValid(state)) {
                BlockEntity be = type.create(pos, state);
                if (be != null) {
                    return be;
                }
            }
        }
        return null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (lvl, pos, st, be) -> {
            if (be instanceof CmBlockEntity cm) {
                cm.serverTick();
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // 交互链放行扳手，避免打开 GUI 与 SpannerItem 的旋转/拆解冲突。
        // usedItemHand 已由交互包处理设置，与 useItemOn 的 hand 一致。
        if (player.getItemInHand(player.getUsedItemHand()).is(KERTags.SPANNER)) {
            return InteractionResult.PASS;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof CmMachineBlockEntity machine && !machine.isMachineEnabled()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable(KER.MOD_ID + ".machine_disabled"), true);
            }
            return InteractionResult.CONSUME;
        }
        if (be instanceof PipeBlockEntity pipe && !pipe.hasUi()) {
            return InteractionResult.PASS;
        }
        if (be instanceof CableBlockEntity cable && !cable.hasUi()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        } else if (player instanceof ServerPlayer serverPlayer) {
            BlockUIMenuType.openUI(serverPlayer, pos);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof CmMachineBlockEntity machine && !machine.isMachineEnabled()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(
                        net.minecraft.network.chat.Component.translatable(KER.MOD_ID + ".machine_disabled"), true);
            }
            return ItemInteractionResult.CONSUME;
        }
        // 扳手右键不打开机器 GUI，放行到 Item.useOn，由 SpannerItem 分流旋转/拆解。
        if (stack.is(KERTags.SPANNER)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // 普通右键手持升级组件直接安装且不开 GUI；仅支持升级槽的机器进入此分支。
        if (be instanceof CmMachineBlockEntity machine && !stack.isEmpty() && com.modularmc.kenergy.api.upgrade.UpgradeDefinitions.definition(stack) != null && machine.supportsUpgradeSlots()) {
            if (level.isClientSide()) {
                return ItemInteractionResult.SUCCESS;
            }
            if (machine.upgradeHandler == null) {
                return ItemInteractionResult.CONSUME;
            }
            if (UpgradeInstallHelper.tryInstall(machine.upgradeHandler, stack, machine::validUpgrade)) {
                // 消耗手持 1 个（副本插入 + 原物 shrink 成对，防复制漏洞；创造不消耗对齐原版惯例）
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                player.displayClientMessage(net.minecraft.network.chat.Component.empty()
                        .append(stack.getHoverName())
                        .append(net.minecraft.network.chat.Component.translatable("kenergyengineering.info.upgrade_successfully")), true);
            } else {
                // 无空位 → 槽满提示；兼容性拒绝（互斥/canApply/不支持） → 不支持提示；均阻止放入与开 UI
                boolean noEmptySlot = UpgradeInstallHelper.findFirstEmptySlot(machine.upgradeHandler) < 0;
                String key = noEmptySlot ? "kenergyengineering.info.too_much_upgrades" : "kenergyengineering.info.not_support_upgrade";
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(key), true);
            }
            return ItemInteractionResult.CONSUME;
        }
        if (be instanceof CmMachineBlockEntity machine && !player.isShiftKeyDown() && !machine.tanks.isEmpty()) {
            if (FluidUtil.interactWithFluidHandler(player, hand, machine.getFluidHandler(hit.getDirection()))) {
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        if (be instanceof PipeBlockEntity pipe && !pipe.hasUi()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (be instanceof CableBlockEntity cable && !cable.hasUi()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.sidedSuccess(true);
        } else if (player instanceof ServerPlayer serverPlayer) {
            BlockUIMenuType.openUI(serverPlayer, pos);
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.sidedSuccess(false);
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        if (holder.player.level().getBlockEntity(holder.pos) instanceof CmMachineBlockEntity machine) {
            return machine.createUI(holder);
        }
        if (holder.player.level().getBlockEntity(holder.pos) instanceof PipeBlockEntity pipe && pipe.hasUi()) {
            return pipe.createUI(holder);
        }
        if (holder.player.level().getBlockEntity(holder.pos) instanceof CableBlockEntity cable && cable.hasUi()) {
            return cable.createUI(holder);
        }
        return KERMachineBlockUIFactory.createFallback(holder);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof CmMachineBlockEntity machine) {
                machine.dropAllContents();
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return true;
    }
}
