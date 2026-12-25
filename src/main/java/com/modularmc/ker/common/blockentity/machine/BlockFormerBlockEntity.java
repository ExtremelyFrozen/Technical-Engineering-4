package com.modularmc.ker.common.blockentity.machine;

import com.modularmc.ker.api.blockentity.RadiusMachineBlockEntity;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.utils.MachineActionGuard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

/**
 * 方块成型器（Block Former）。
 * <p>
 * 套用采矿场 GUI 设计，但槽位语义调整：槽 0 为「当前放置物块」输入槽，
 * 槽 1..12 为候选栏（存放待放置物块）。工作范围为沿面向方向延伸 B 格（深度）×
 * 宽轴 ±(radius-1)（LevelupRg 范围升级左右扩大）：周期性把输入槽物块放置到
 * 范围内，消耗后由候选栏自动补充输入槽，直至候选耗尽。
 */
public class BlockFormerBlockEntity extends RadiusMachineBlockEntity {

    public BlockFormerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(20));
        setEfficiency(10);
        // 基础宽度 1 格；面板默认 1×1×1，靠范围调节/范围升级扩大工作盒
        initialRadius = 1;
        radius = 1;
    }

    @Override
    protected boolean rangeAdjustReady() {
        return true;
    }

    @Override
    public int machineType() {
        return MachineType.BLOCK_FORMER;
    }

    @Override
    public int inventorySize() {
        return 13;
    }

    @Override
    public IngredientType slotType(int slot) {
        // 槽 0 = 当前放置物块（输入）；槽 1..12 = 候选栏（可放入待放置物块、可取出）
        return slot == 0 ? IngredientType.INPUT : IngredientType.BOTH;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        // 候选栏与输入槽都只接受可放置的方块物品
        return stack.getItem() instanceof BlockItem;
    }

    @Override
    public IngredientType tankType(int tank) {
        return IngredientType.IGNORE;
    }

    @Override
    public boolean valid(int slot, FluidStack stack) {
        return true;
    }

    @Override
    public java.util.List<net.minecraft.world.phys.AABB> getRangeBoxes() {
        // 线框与实际遍历共用同一个工作盒：中心 = 机器位置 + XYZ 偏移，半径 = range/2 方块、每轴方块数 = range。
        return java.util.List.of(adjustedRangeBox());
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {
            // 采矿场式布局，但槽位语义为：槽0 输入（当前放置）、槽1..12 候选栏
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 0, 43, 34));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 1, 79, 16));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 2, 97, 16));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 3, 115, 16));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 4, 133, 16));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 5, 79, 34));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 6, 97, 34));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 7, 115, 34));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 8, 133, 34));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 9, 79, 52));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 10, 97, 52));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 11, 115, 52));
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 12, 133, 52));
        }, root -> {
            root.addChild(KERMachineBlockUIFactory.energyGaugeModular(this, 8, 18, true));
            root.addChild(KERMachineBlockUIFactory.progressGaugeWide(this, 48, 74, true));
            root.addChild(KERMachineBlockUIFactory.rangeDisplayToggleButton(this));
        });
    }

    @Override
    public void applyEffect() {
        if (level == null || itemHandler == null) {
            return;
        }
        // 范围面板驱动：按工作盒逐格放置（硬上限 ADJUST_SCAN_LIMIT），候选栏逐格补充输入槽。
        var bounds = adjustedBounds();
        int scanned = 0;
        for (BlockPos cursor : BlockPos.betweenClosed(bounds.min(), bounds.max())) {
            BlockPos target = cursor.immutable();
            if (++scanned > ADJUST_SCAN_LIMIT) {
                break;
            }
            if (target.equals(worldPosition)) {
                continue;
            }
            ItemStack stack = itemHandler.getStackInSlot(0);
            if (!(stack.getItem() instanceof BlockItem blockItem)) {
                break; // 输入槽耗尽（候选栏也空）→ 停止，下周期重新锁定
            }
            BlockState targetState = level.getBlockState(target);
            if (!targetState.isAir() && !targetState.canBeReplaced()) {
                continue;
            }
            BlockState placeState = blockItem.getBlock().defaultBlockState();
            if (!placeState.canSurvive(level, target)) {
                continue;
            }
            if (!MachineActionGuard.canPlace(level, MachineActionGuard.Role.BLOCK_FORMER, target)) {
                continue;
            }
            level.setBlock(target, placeState, Block.UPDATE_ALL);
            stack.shrink(1);
            if (stack.isEmpty()) {
                refillFromCandidates();
            }
            setChanged();
        }
    }

    /**
     * 计算目标格：深度 i（沿 facing 向前），宽轴 j（垂直于 facing 的水平轴偏移）。
     */
    private BlockPos offsetTarget(int i, int j) {
        return switch (getFacing()) {
            case NORTH -> worldPosition.offset(j, 0, -i);
            case SOUTH -> worldPosition.offset(j, 0, i);
            case EAST -> worldPosition.offset(i, 0, j);
            default -> worldPosition.offset(-i, 0, j); // WEST
        };
    }

    @Override
    public double effectInterval() {
        return 5;
    }

    /** 工作范围内的方块变化没有事件源，只能靠探针复查；缩短到 10 tick。 */
    @Override
    protected int idleProbePeriod() {
        return 10;
    }

    @Override
    public boolean conditionStart() {
        if (level == null || itemHandler == null) {
            return false;
        }
        ItemStack stack = itemHandler.getStackInSlot(0);
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }
        // 范围判定对齐 applyEffect：工作盒内任一格可放置即启动
        var bounds = adjustedBounds();
        int scanned = 0;
        for (BlockPos cursor : BlockPos.betweenClosed(bounds.min(), bounds.max())) {
            BlockPos target = cursor.immutable();
            if (++scanned > ADJUST_SCAN_LIMIT) {
                break;
            }
            if (target.equals(worldPosition)) {
                continue;
            }
            BlockState targetState = level.getBlockState(target);
            if ((targetState.isAir() || targetState.canBeReplaced())
                    && blockItem.getBlock().defaultBlockState().canSurvive(level, target)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从候选栏（槽 1..12）取第一个非空物块的一个，放入输入槽（槽 0）。
     * 候选栏整体耗尽后输入槽保持为空（conditionStart 停机）。
     */
    private void refillFromCandidates() {
        for (int i = 1; i < itemHandler.getSlots(); i++) {
            ItemStack cand = itemHandler.getStackInSlot(i);
            if (cand.isEmpty()) {
                continue;
            }
            ItemStack move = cand.copy();
            move.setCount(1);
            itemHandler.setStackInSlot(0, move);
            cand.shrink(1);
            itemHandler.setStackInSlot(i, cand);
            return;
        }
    }
}
