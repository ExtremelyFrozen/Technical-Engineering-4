package com.modularmc.ker.component;

import com.modularmc.ker.api.upgrade.UpgradeDefinition;
import com.modularmc.ker.api.upgrade.UpgradeDefinitions;
import com.modularmc.ker.common.data.KERDataComponents;
import com.modularmc.ker.common.data.KERDataComponents.EnergyUnitComponent;
import com.modularmc.ker.common.item.EnergyUnitItem;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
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
 * 数据落在自定义 DataComponent {@link KERDataComponents#ENERGY_UNIT}（26.1.2 规范：
 * 物品栈数据走 DataComponent，不再写 NBT）。旧版写在 {@code CUSTOM_DATA} 的
 * {@code energy}/{@code charging} 键只作读档迁移来源：读到时按旧值初始化，下次
 * {@link #save(ItemStack)} 写入组件并清掉旧键。
 */
public class EnergyUnitData {

    /** 便携式能量单元的升级槽数，与机器的通用升级槽数对齐。 */
    public static final int UPGRADE_SLOTS = 6;

    /** 旧版 {@code CUSTOM_DATA} 迁移用键名（只读，不再写入）。 */
    private static final String LEGACY_TAG_ENERGY = "energy";
    private static final String LEGACY_TAG_CHARGING = "charging";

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
     * 超容由 {@link #save(ItemStack)} 统一按 {@link #capacity()} 截断。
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
        if (def.category() == com.modularmc.ker.common.item.upgrades.UpgradeCategory.TIER) return true;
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
            if (def.category() == com.modularmc.ker.common.item.upgrades.UpgradeCategory.TIER) {
                k = Math.max(k, def.effect().power());
            } else if (def.effect().energyCapacity() > 1.0) {
                expand += def.effect().energyCapacity();
            }
        }
        long total = Math.round(EnergyUnitItem.maxEnergy() * k * Math.max(1.0, expand));
        return (int) Math.min(Math.max(total, 0L), Integer.MAX_VALUE);
    }

    // ───── 存取 ─────

    public void save(ItemStack stack) {
        if (stack.isEmpty()) return;
        stack.set(KERDataComponents.ENERGY_UNIT, new EnergyUnitComponent(Math.min(energy, capacity()), charging, upgrades));
        if (charging) {
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        } else {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
        clearLegacyCustomData(stack);
    }

    public static EnergyUnitData of(ItemStack stack) {
        if (stack.isEmpty()) {
            return new EnergyUnitData(0, EnergyUnitItem.chargingDefault());
        }
        EnergyUnitComponent component = stack.get(KERDataComponents.ENERGY_UNIT);
        if (component != null) {
            EnergyUnitData data = new EnergyUnitData(component.energy(), component.charging());
            List<ItemStack> stored = component.upgrades();
            for (int i = 0; i < UPGRADE_SLOTS && i < stored.size(); i++) {
                ItemStack upgrade = stored.get(i);
                if (data.acceptsUpgrade(upgrade)) {
                    data.setUpgrade(i, upgrade);
                }
            }
            return data;
        }
        // 旧版 CUSTOM_DATA 迁移：只认 energy / charging 两个键，升级槽为空。
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null || custom.isEmpty()) {
            return new EnergyUnitData(0, EnergyUnitItem.chargingDefault());
        }
        CompoundTag tag = custom.copyTag();
        return new EnergyUnitData(
                tag.getInt(LEGACY_TAG_ENERGY).orElse(0),
                tag.getBoolean(LEGACY_TAG_CHARGING).orElse(EnergyUnitItem.chargingDefault()));
    }

    /**
     * 写入新组件后清掉旧版 {@code CUSTOM_DATA} 里的 energy/charging 键，
     * 避免两处数据并存；标签里若还有别的键则原样保留。
     */
    private static void clearLegacyCustomData(ItemStack stack) {
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null || custom.isEmpty()) return;
        CompoundTag tag = custom.copyTag();
        tag.remove(LEGACY_TAG_ENERGY);
        tag.remove(LEGACY_TAG_CHARGING);
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }
}