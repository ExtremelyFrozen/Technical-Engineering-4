package com.modularmc.ten.common.blockentity.machine;

import com.modularmc.ten.api.blockentity.RadiusMachineBlockEntity;
import com.modularmc.ten.api.option.IngredientType;
import com.modularmc.ten.api.option.MachineType;
import com.modularmc.ten.common.gui.TENMachineBlockUIFactory;
import com.modularmc.ten.utils.ItemNBTHelper;
import com.modularmc.ten.utils.MachineActionGuard;
import com.modularmc.ten.utils.WorkingHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

import java.util.List;

/**
 * 方块破坏器（Block Breaker）。
 * <p>
 * 套用采矿场 GUI：槽 0 为工具（镐），槽 1..12 为输出。工作范围为沿面向方向
 * 延伸 B 格（深度）× 宽轴 ±(radius-1)（LevelupRg 范围升级左右扩大）：周期性破坏
 * 范围内方块，掉落物进输出槽，并消耗工具耐久。
 * <p>
 * 破坏规则参照采矿场普通模式：不破坏含方块实体（容器/机器，避免数据丢失）的方块，
 * 并要求工具是破坏该方块的正确工具（含挖掘等级约束）。
 */
public class BlockBreakerBlockEntity extends RadiusMachineBlockEntity {

    public BlockBreakerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(20));
        setEfficiency(10);
        // 基础宽度 1 格（左右各 0 格），LevelupRg 范围升级使生效范围左右扩大
        initialRadius = 1;
        radius = 1;
    }

    @Override
    public int machineType() {
        return MachineType.BLOCK_BREAKER;
    }

    @Override
    public int inventorySize() {
        return 13;
    }

    @Override
    public IngredientType slotType(int slot) {
        return slot == 0 ? IngredientType.INPUT : IngredientType.OUTPUT;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        if (slot == 0) {
            return stack.has(DataComponents.TOOL);
        }
        return true;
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
        // 破坏机生效范围：沿面向方向延伸 B 格（深度），宽轴由 radius 决定（范围增加=左右扩大）。
        // 实际工作目标为 worldPosition.relative(getFacing(), i)，i=1..B；
        // 宽轴（垂直于 facing 的水平轴）±(radius-1)（radius=1 时 1 格宽）。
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
            // 采矿场式布局：槽0 工具 + 槽1..12 输出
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
            root.addChild(TENMachineBlockUIFactory.useEnchantmentsToggleButton(this, 48, 48));
        });
    }

    @Override
    public void applyEffect() {
        if (level == null || itemHandler == null) {
            return;
        }
        // 批量升级（B>1）时按批次动态扩展输出槽上限，对齐 Quarry
        installDynamicOutputLimit();
        ItemStack tool = itemHandler.getStackInSlot(0);
        if (tool.isEmpty()) {
            return;
        }
        // 批量+范围语义：沿面向方向延伸 B 格（深度），宽轴 ±(radius-1)（范围增加=左右扩大）。
        // 与 Quarry/Farm/MobRip 的批量兑现一致——能耗已按 B 放大，产出必须同步兑现。
        int B = getLockedBatchSize();
        int w = Math.max(1, radius); // 宽轴半径
        for (int i = 1; i <= B; i++) {
            for (int j = -(w - 1); j <= (w - 1); j++) {
                // 工具在破坏中途损坏/耗尽 → 停止剩余格，下周期重新锁定
                if (tool.isEmpty()) {
                    break;
                }
                BlockPos target = offsetTarget(i, j);
                BlockState state = level.getBlockState(target);
                if (state.isAir() || state.hasBlockEntity()) {
                    continue;
                }
                if (!tool.isCorrectToolForDrops(state)) {
                    continue;
                }
                List<ItemStack> drops = state.getDrops(WorkingHelper.getLootBuilder(level, target, effectiveToolForDrops(tool)));
                if (drops.isEmpty()) {
                    continue;
                }
                if (!canFitAll(drops)) {
                    break; // 输出容量不足：保留进度，输出清空后下周期重试
                }
                // 领地保护拒绝时跳过该格：掉落还没入库，不能先塞仓库再放弃破坏
                if (!MachineActionGuard.canBreak(level, MachineActionGuard.Role.BLOCK_BREAKER, target, state)) {
                    continue;
                }
                fitAll(drops);
                level.destroyBlock(target, false);
                ItemNBTHelper.damage(tool, level, 1);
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
        return 3;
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
        ItemStack tool = itemHandler.getStackInSlot(0);
        if (tool.isEmpty()) {
            return false;
        }
        // 范围判定对齐 applyEffect 的批量+范围语义：面向方向 1..B 格 × 宽轴 ±(radius-1) 内
        // 任一格存在可破坏方块即启动。conditionStart 阶段 B 尚未锁定，用理论 B（1+Σbatch）。
        int B = getTheoreticalBatchSize();
        int w = Math.max(1, radius);
        for (int i = 1; i <= B; i++) {
            for (int j = -(w - 1); j <= (w - 1); j++) {
                BlockState state = level.getBlockState(offsetTarget(i, j));
                if (!state.isAir() && !state.hasBlockEntity() && tool.isCorrectToolForDrops(state)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean cooking() {
        // 输出容量阻塞判定：本次批次 B 个产出单位无法全部容纳 → 停顿（保留进度）。
        if (itemHandler == null) {
            return false;
        }
        int B = getLockedBatchSize();
        int units = 0;
        for (int i = 1; i < itemHandler.getSlots(); i++) {
            ItemStack existing = itemHandler.getStackInSlot(i);
            units += existing.isEmpty() ? itemHandler.getSlotLimit(i) : Math.max(0, itemHandler.getSlotLimit(i) - existing.getCount());
        }
        return units < B;
    }

    // ── 输出槽快照+模拟+提交（沿用 Quarry 的防丢失模式）──

    /**
     * 按锁定批次 B 动态扩展输出槽（1..12）上限，避免批量升级时溢出早停。
     * Limit = min(lockedB + 63, 99)，并保留既有堆叠。
     */
    private void installDynamicOutputLimit() {
        if (itemHandler == null) {
            return;
        }
        int B = getLockedBatchSize();
        int cap = (int) Math.min(64L * Math.max(1, B), Integer.MAX_VALUE);
        itemHandler.setDynamicSlotLimit((slot, candidate) -> {
            if (slot < 1 || slot >= inventorySize()) {
                return 64;
            }
            ItemStack existing = itemHandler.getStackInSlot(slot);
            if (!existing.isEmpty()) {
                return Math.max(cap, existing.getCount());
            }
            return cap;
        });
    }

    private boolean canFitAll(List<ItemStack> stacks) {
        int outputStart = 1;
        int slotCount = itemHandler.getSlots() - outputStart;
        ItemStack[] simulated = copyOutputSlots(outputStart, slotCount);
        for (ItemStack stack : stacks) {
            ItemStack remaining = simulateInsert(simulated, stack.copy(), outputStart);
            if (!remaining.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private ItemStack[] copyOutputSlots(int start, int count) {
        ItemStack[] copy = new ItemStack[count];
        for (int i = 0; i < count; i++) {
            ItemStack s = itemHandler.getStackInSlot(start + i);
            copy[i] = s.isEmpty() ? ItemStack.EMPTY : s.copy();
        }
        return copy;
    }

    private ItemStack simulateInsert(ItemStack[] slots, ItemStack stack, int outputStart) {
        for (int j = 0; j < slots.length && !stack.isEmpty(); j++) {
            if (slots[j].isEmpty()) {
                int slotLimit = itemHandler.getSlotLimit(outputStart + j);
                if (stack.getCount() <= slotLimit) {
                    slots[j] = stack;
                    stack = ItemStack.EMPTY;
                } else {
                    ItemStack fill = stack.copy();
                    fill.setCount(slotLimit);
                    slots[j] = fill;
                    stack.shrink(slotLimit);
                }
            } else if (ItemStack.isSameItem(slots[j], stack)) {
                int slotLimit = itemHandler.getSlotLimit(outputStart + j);
                int room = slotLimit - slots[j].getCount();
                int moved = Math.min(room, stack.getCount());
                if (moved > 0) {
                    slots[j].grow(moved);
                    stack.shrink(moved);
                }
            }
        }
        return stack;
    }

    private void fitAll(List<ItemStack> stacks) {
        int outputStart = 1;
        int slotCount = itemHandler.getSlots() - outputStart;
        ItemStack[] snapshot = copyOutputSlots(outputStart, slotCount);
        for (ItemStack stack : stacks) {
            ItemStack remaining = simulateInsert(snapshot, stack.copy(), outputStart);
            if (!remaining.isEmpty()) {
                // Fail-fast：canFitAll 前置检查应已阻止部分状态进入 handler
                throw new IllegalStateException(
                        "BlockBreaker cannot fit all drops: " + stack + " has " + remaining.getCount() + " remaining.");
            }
        }
        for (int i = 0; i < slotCount; i++) {
            itemHandler.setStackInSlot(outputStart + i, snapshot[i]);
        }
    }
}
