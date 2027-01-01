package com.modularmc.kenergy.component;

import com.modularmc.kenergy.api.upgrade.UpgradeDefinition;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinitions;
import com.modularmc.kenergy.common.item.EnergyUnitItem;
import com.modularmc.kenergy.common.item.upgrades.UpgradeCategory;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;

/**
 * 便携式能量单元的全部状态：存量、充能开关，以及 6 个升级槽里的卡。
 *
 * <p>
 * 升级只收两族：整合组件（全局倍率 k）与储能扩充（容量倍率）。容量 = 配置基准
 * {@code EnergyUnitItem.maxEnergy()} × k × 扩充倍率，与方块能量单元同一口径
 * （方块侧见 {@code CmMachineBlockEntity#scaledCapacity}）。
 *
 * <p>
 * 数据落在 {@code CUSTOM_DATA} 的同一个复合标签里：任何一次写回都必须整体重写，
 * 所以 {@link #save(ItemStack)} 永远从当前对象建标签，不要只写单个键。
 */
public class EnergyUnitData {

    /** 便携式能量单元的升级槽数，与机器的通用升级槽数对齐。 */
    public static final int UPGRADE_SLOTS = 6;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_CHARGING = "charging";
    private static final String TAG_UPGRADES = "upgrades";

    private int energy;
    private boolean charging;
    private final List<ItemStack> upgrades = new ArrayList<>(UPGRADE_SLOTS);

    public EnergyUnitData(int energy, boolean charging) {
        this.energy = Math.max(0, energy);
        this.charging = charging;
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            upgrades.add(ItemStack.EMPTY);
        }
    }

    public int getEnergy() {
        return energy;
    }

    /**
     * 写入存量。上限取决于当前装卡后的容量，因此这里只做非负裁剪；
     * 超容由 {@link #capacity()} 在 {@link #save(ItemStack)} 时统一截断。
     */
    public void setEnergy(int energy) {
        this.energy = Math.max(0, energy);
    }

    public boolean isCharging() {
        return charging;
    }

    public void setCharging(boolean charging) {
        this.charging = charging;
    }

    // ───── 升级槽 ─────

    public int upgradeSlots() {
        return UPGRADE_SLOTS;
    }

    public ItemStack getUpgrade(int slot) {
        if (slot < 0 || slot >= UPGRADE_SLOTS) return ItemStack.EMPTY;
        return upgrades.get(slot);
    }

    /** 写入槽内卡片；{@code stack} 数量按 1 处理，空栈即清槽。 */
    public void setUpgrade(int slot, ItemStack stack) {
        if (slot < 0 || slot >= UPGRADE_SLOTS) return;
        upgrades.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    /** 该卡能不能进这个单元的升级槽：整合组件（全局倍率）与储能扩充两族。 */
    public boolean acceptsUpgrade(ItemStack stack) {
        UpgradeDefinition def = UpgradeDefinitions.definition(stack);
        if (def == null) return false;
        if (def.category() == UpgradeCategory.TIER) return true;
        return def.effect().energyCapacity() > 1.0;
    }

    /**
     * 当前容量：配置基准 × 全局倍率 k × 储能扩充倍率之和。与方块侧口径一致：
     * 整合组件取最高一档，储能扩充按卡面倍率直接相加（两张 ×8 = ×16，五张 = ×40），
     * 没装卡时倍率回落 1。
     */
    public int capacity() {
        double k = 1.0;
        double expand = 0.0;
        for (ItemStack stack : upgrades) {
            UpgradeDefinition def = UpgradeDefinitions.definition(stack);
            if (def == null) continue;
            if (def.category() == UpgradeCategory.TIER) {
                k = Math.max(k, def.effect().power());
            } else if (def.effect().energyCapacity() > 1.0) {
                expand += def.effect().energyCapacity();
            }
        }
        long total = Math.round(EnergyUnitItem.maxEnergy() * k * Math.max(1.0, expand));
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    // ───── 存取 ─────

    public void save(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_ENERGY, Math.min(energy, capacity()));
        tag.putBoolean(TAG_CHARGING, charging);
        ListTag list = new ListTag();
        for (ItemStack upgrade : upgrades) {
            list.add(StringTag.valueOf(
                    upgrade.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(upgrade.getItem()).toString()));
        }
        tag.put(TAG_UPGRADES, list);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        if (charging) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        } else {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
    }

    public static EnergyUnitData of(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null || custom.isEmpty()) {
            return new EnergyUnitData(0, EnergyUnitItem.chargingDefault());
        }
        CompoundTag tag = custom.copyTag();
        EnergyUnitData data = new EnergyUnitData(tag.getInt(TAG_ENERGY), tag.getBoolean(TAG_CHARGING));
        ListTag list = tag.getList(TAG_UPGRADES, StringTag.TAG_STRING);
        for (int i = 0; i < UPGRADE_SLOTS && i < list.size(); i++) {
            String id = list.getString(i);
            if (id.isEmpty()) continue;
            ResourceLocation key = ResourceLocation.tryParse(id);
            if (key == null) continue;
            var item = BuiltInRegistries.ITEM.get(key);
            if (item == null || item == net.minecraft.world.item.Items.AIR) continue;
            data.upgrades.set(i, new ItemStack(item));
        }
        return data;
    }
}
