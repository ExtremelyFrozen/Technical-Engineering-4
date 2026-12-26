package com.modularmc.ker.common.blockentity.machine;

import com.modularmc.ker.api.blockentity.RadiusMachineBlockEntity;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.utils.MachineActionGuard;
import com.modularmc.ker.utils.MachineToolEnergy;
import com.modularmc.ker.utils.WorkingHelper;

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
        // 基础宽度 1 格；面板默认 1×1×1，靠范围调节/范围升级扩大工作盒
        initialRadius = 1;
        radius = 1;
    }

    @Override
    protected boolean rangeAdjustReady() {
        return true;
    }

    @Override
    public void tick() {
        // 待机时用机器自身 FE 给槽 0 的 FE/AE 工具充能；运行中不抢基础作业储能
        if (!isActive()) {
            MachineToolEnergy.chargeToolSlots(this, 0);
        }
        super.tick();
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
        // 线框与实际遍历共用同一个工作盒：中心 = 机器位置 + XYZ 偏移，半径 = range/2 方块、每轴方块数 = range。
        return java.util.List.of(adjustedRangeBox());
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {
            // 采矿场式布局：槽0 工具 + 槽1..12 输出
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
            root.addChild(KERMachineBlockUIFactory.useEnchantmentsToggleButton(this, KERMachineBlockUIFactory.TOGGLE_LEFT_X, KERMachineBlockUIFactory.TOGGLE_Y));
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
        // 范围面板驱动：按工作盒逐格遍历（硬上限 ADJUST_SCAN_LIMIT）
        var bounds = adjustedBounds();
        int scanned = 0;
        for (BlockPos cursor : BlockPos.betweenClosed(bounds.min(), bounds.max())) {
            // betweenClosed 复用 MutableBlockPos：写操作前取不可变拷贝
            BlockPos target = cursor.immutable();
            if (++scanned > ADJUST_SCAN_LIMIT || tool.isEmpty()) {
                break;
            }
            if (target.equals(worldPosition)) {
                continue;
            }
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
            // 工具作业：普通耐久工具扣 1 耐久；FE/AE 工具不扣耐久，由机器自身 FE 充能（见 MachineToolEnergy），
            // 工具无电且机器供不起充能时停机，保留剩余方块待下一周期。
            if (!MachineToolEnergy.tryConsumeUse(this, tool, level)) {
                break;
            }
            fitAll(drops);
            level.destroyBlock(target, false);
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
        if (!MachineToolEnergy.canWork(tool)) {
            return false;
        }
        // 范围判定对齐 applyEffect：工作盒内任一格存在可破坏方块即启动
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
            BlockState state = level.getBlockState(target);
            if (!state.isAir() && !state.hasBlockEntity() && tool.isCorrectToolForDrops(state)) {
                return true;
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
