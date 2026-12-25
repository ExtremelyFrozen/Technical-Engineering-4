package com.modularmc.ten.common.blockentity.machine;

import com.modularmc.ten.api.blockentity.RadiusMachineBlockEntity;
import com.modularmc.ten.api.option.IngredientType;
import com.modularmc.ten.api.option.MachineType;
import com.modularmc.ten.common.gui.TENMachineBlockUIFactory;
import com.modularmc.ten.utils.MachineActionGuard;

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
        // 基础宽度 1 格（左右各 0 格），LevelupRg 范围升级使生效范围左右扩大
        initialRadius = 1;
        radius = 1;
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
        // 成型机生效范围：沿面向方向延伸 B 格（深度），宽轴由 radius 决定（范围增加=左右扩大）。
        // 实际放置目标为 offsetTarget(i, j)，i=1..B（深度）、j=±(radius-1)（宽轴）。
        int b = Math.max(1, getTheoreticalBatchSize());
        int w = Math.max(1, radius); // 宽轴半径（1 格 = 仅本列）
        Direction facing = getFacing();
        int mx = worldPosition.getX();
        int my = worldPosition.getY();
        int mz = worldPosition.getZ();
        int x1, y1, z1, x2, y2, z2;
        switch (facing) {
            case NORTH -> { x1 = mx - (w - 1); x2 = mx + w; y1 = my; y2 = my + 1; z1 = mz - b; z2 = mz; }
            case SOUTH -> { x1 = mx - (w - 1); x2 = mx + w; y1 = my; y2 = my + 1; z1 = mz + 1; z2 = mz + 1 + b; }
            case EAST  -> { x1 = mx + 1; x2 = mx + 1 + b; y1 = my; y2 = my + 1; z1 = mz - (w - 1); z2 = mz + w; }
            default    -> { x1 = mx - b; x2 = mx; y1 = my; y2 = my + 1; z1 = mz - (w - 1); z2 = mz + w; }
        }
        return java.util.List.of(new net.minecraft.world.phys.AABB(x1, y1, z1, x2, y2, z2));
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, TENMachineBlockUIFactory.backgroundFor(machineType()), root -> {
            // 采矿场式布局，但槽位语义为：槽0 输入（当前放置）、槽1..12 候选栏
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 0, 43, 34));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 1, 79, 16));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 2, 97, 16));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 3, 115, 16));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 4, 133, 16));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 5, 79, 34));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 6, 97, 34));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 7, 115, 34));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 8, 133, 34));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 9, 79, 52));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 10, 97, 52));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 11, 115, 52));
            root.addChild(TENMachineBlockUIFactory.machineSlotModular(this, 12, 133, 52));
        }, root -> {
            root.addChild(TENMachineBlockUIFactory.energyGaugeModular(this, 8, 18, true));
            root.addChild(TENMachineBlockUIFactory.progressGaugeWide(this, 48, 74, true));
            root.addChild(TENMachineBlockUIFactory.rangeDisplayToggleButton(this));
        });
    }

    @Override
    public void applyEffect() {
        if (level == null || itemHandler == null) {
            return;
        }
        // 批量+范围语义：沿面向方向延伸放置 B 格（深度），宽轴 ±(radius-1)（左右扩大）。
        // 能耗已按 B 放大，必须同步兑现放置量。候选栏逐格补充输入槽。
        int B = getLockedBatchSize();
        int w = Math.max(1, radius);
        for (int i = 1; i <= B; i++) {
            for (int j = -(w - 1); j <= (w - 1); j++) {
                ItemStack stack = itemHandler.getStackInSlot(0);
                if (!(stack.getItem() instanceof BlockItem blockItem)) {
                    break; // 输入槽耗尽（候选栏也空）→ 停止，下周期重新锁定
                }
                BlockPos target = offsetTarget(i, j);
                BlockState targetState = level.getBlockState(target);
                if (!targetState.isAir() && !targetState.canBeReplaced()) {
                    continue; // 该格被占用，跳过尝试下一格
                }
                // 放置物块：先检查是否能在目标格存活（花/蘑菇/火把等不适宜表面会立即消失）
                BlockState placeState = blockItem.getBlock().defaultBlockState();
                if (!placeState.canSurvive(level, target)) {
                    continue;
                }
                // 领地保护拒绝时跳过该格：物品还没扣，不能先扣再放弃放置
                if (!MachineActionGuard.canPlace(level, MachineActionGuard.Role.BLOCK_FORMER, target)) {
                    continue;
                }
                level.setBlock(target, placeState, Block.UPDATE_ALL);
                // 消耗输入槽一个
                stack.shrink(1);
                if (stack.isEmpty()) {
                    // 输入槽耗尽 → 从候选栏补充下一个物块
                    refillFromCandidates();
                }
                setChanged();
            }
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
        // 范围判定对齐 applyEffect 的批量+范围语义：面向方向 1..B 格 × 宽轴 ±(radius-1) 内
        // 任一格可放置（空/可替换且方块可存活）即启动。
        int B = getTheoreticalBatchSize();
        int w = Math.max(1, radius);
        for (int i = 1; i <= B; i++) {
            for (int j = -(w - 1); j <= (w - 1); j++) {
                BlockPos target = offsetTarget(i, j);
                BlockState targetState = level.getBlockState(target);
                if ((targetState.isAir() || targetState.canBeReplaced())
                        && blockItem.getBlock().defaultBlockState().canSurvive(level, target)) {
                    return true;
                }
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
