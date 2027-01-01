package com.modularmc.kenergy.common.item;

import com.modularmc.kenergy.api.upgrade.UpgradeDefinition;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinitions;
import com.modularmc.kenergy.common.item.upgrades.UpgradeCategory;
import com.modularmc.kenergy.component.EnergyUnitData;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.function.Supplier;

/**
 * 便携式能量单元升级槽的物品处理器：读写手持物品里的 6 张卡，每次变更立刻写回同一份
 * 物品数据（{@code KERDataComponents.ENERGY_UNIT}），所以界面的插拔与物品数据始终同源。
 *
 * <p>
 * 不缓存 ItemStack 引用：背包同步会把槽里的对象换成新实例，只缓存引用会在换栈后写丢数据。
 * 每次操作都经 {@code unitStack} 现取当前手持栈，再整体解析 / 整体写回。
 *
 * <p>
 * 槽位上限恒为 1：组件本身在背包里可堆 64，但升级槽只认单张（与机器升级槽同一规则）。
 */
public class EnergyUnitUpgradeHandler implements IItemHandlerModifiable {

    private final Supplier<ItemStack> unitStack;

    public EnergyUnitUpgradeHandler(Supplier<ItemStack> unitStack) {
        this.unitStack = unitStack;
    }

    private ItemStack liveStack() {
        ItemStack stack = unitStack.get();
        return stack == null ? ItemStack.EMPTY : stack;
    }

    private EnergyUnitData data() {
        return EnergyUnitData.of(liveStack());
    }

    @Override
    public int getSlots() {
        return EnergyUnitData.UPGRADE_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return data().getUpgrade(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (slot < 0 || slot >= getSlots()) return stack;
        ItemStack unit = liveStack();
        if (unit.isEmpty()) return stack;
        EnergyUnitData data = data();
        if (!canAcceptAt(data, slot, stack)) return stack;
        if (!data.getUpgrade(slot).isEmpty()) {
            // 槽位上限 1：任何已有卡都挡住后续插入，同款也不叠。
            return stack;
        }
        if (simulate) return stack.copyWithCount(stack.getCount() - 1);
        data.setUpgrade(slot, stack.copyWithCount(1));
        data.save(unit);
        return stack.copyWithCount(stack.getCount() - 1);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        if (slot < 0 || slot >= getSlots()) return ItemStack.EMPTY;
        ItemStack unit = liveStack();
        if (unit.isEmpty()) return ItemStack.EMPTY;
        EnergyUnitData data = data();
        ItemStack existing = data.getUpgrade(slot);
        if (existing.isEmpty()) return ItemStack.EMPTY;
        if (simulate) return existing.copyWithCount(1);
        data.setUpgrade(slot, ItemStack.EMPTY);
        data.save(unit);
        return existing.copyWithCount(1);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    /**
     * 供容器槽同步与 {@code SlotItemHandler#set} 使用：直接覆盖该槽内容，不做合并。
     * 非白名单物品一律清空该槽，避免客户端塞进不合法的卡。
     */
    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        if (slot < 0 || slot >= getSlots()) return;
        ItemStack unit = liveStack();
        if (unit.isEmpty()) return;
        EnergyUnitData data = data();
        ItemStack target = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        if (!target.isEmpty() && !canAcceptAt(data, slot, target)) target = ItemStack.EMPTY;
        data.setUpgrade(slot, target);
        data.save(unit);
    }

    /**
     * 该槽能不能放这张卡：先过白名单，再按机器侧同一规则拦第二张整合组件
     * （TIER 整机只生效最高一档，多装只占槽位）；增益组件不设数量上限，可叠加。
     */
    private boolean canAcceptAt(EnergyUnitData data, int slot, ItemStack stack) {
        if (!data.acceptsUpgrade(stack)) return false;
        UpgradeDefinition def = UpgradeDefinitions.definition(stack);
        if (def == null) return false;
        if (def.category() != UpgradeCategory.TIER) return true;
        for (int i = 0; i < EnergyUnitData.UPGRADE_SLOTS; i++) {
            if (i == slot) continue;
            UpgradeDefinition installed = UpgradeDefinitions.definition(data.getUpgrade(i));
            if (installed != null && installed.category() == UpgradeCategory.TIER) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return data().acceptsUpgrade(stack);
    }
}
