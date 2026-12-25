package com.modularmc.ker.common.blockentity.machine;

import com.modularmc.ker.api.blockentity.RadiusMachineBlockEntity;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.utils.ItemNBTHelper;
import com.modularmc.ker.utils.SafeOperationHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class MobRipBlockEntity extends RadiusMachineBlockEntity {

    /** 初始 XZ 半径 4.5 → 面板跨度 9 半单位；Y 默认 3 层。 */
    public static final int BASE_XZ_RANGE = 9;

    public MobRipBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(20));
        setEfficiency(15);
        initialRadius = 4;
        radius = 4;
        setDefaultRange(BASE_XZ_RANGE, 3, BASE_XZ_RANGE);
    }

    @Override
    protected boolean rangeAdjustReady() {
        return true;
    }

    @Override
    protected int baseRangeCap() {
        return BASE_XZ_RANGE;
    }

    @Override
    public int machineType() {
        return MachineType.MOB_RIPPER;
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
        // 范围面板的工作盒：以机器自身为 0 点、XYZ 三轴对称展开；朝向只决定外观。
        return java.util.List.of(adjustedRangeBox());
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        // 布局与 Quarry 逐坐标对齐（用户确认两者基本一致）：
        // 输入槽 (43,34)、12 输出槽 3×4 网格 (79/97/115/133 × 16/34/52)。
        // 输入槽中心 y=43 与输出网格第二行中心对齐，x 间距 18 不重叠。
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {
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
            // 输出网格底 y=70，进度条 y=74（间距 4）避免贴边；中心 x=88 与输出列中心对齐
            root.addChild(KERMachineBlockUIFactory.progressGaugeWide(this, 48, 74, true));
            root.addChild(KERMachineBlockUIFactory.rangeDisplayToggleButton(this));
            root.addChild(KERMachineBlockUIFactory.useEnchantmentsToggleButton(this, KERMachineBlockUIFactory.TOGGLE_LEFT_X, KERMachineBlockUIFactory.TOGGLE_Y));
        });
    }

    @Override
    public void applyEffect() {
        if (level == null) return;
        int B = getLockedBatchSize();

        // P3-T1c: Check if a weapon was present at operation start.
        // If weapon WAS valid and breaks during iterations, stop remaining loop
        // rather than falling back to fist damage. If no weapon was ever present,
        // preserve original semantics (allow operation without weapon).
        boolean weaponWasPresentAtStart = hasValidWeapon();

        for (int i = 0; i < B; i++) {
            // P3-T1c: If weapon was originally present but now empty/broken → stop
            if (weaponWasPresentAtStart && !hasValidWeapon()) {
                break;
            }
            if (!tryHurtOneEntity()) {
                // If no valid entity found, continue looping — other iterations
                // may still find valid targets (entities can be re-selected)
                continue;
            }
        }
    }

    /**
     * Check whether the weapon in slot 0 is still valid for use.
     * A weapon is considered valid if it exists, is not empty, and has a TOOL component.
     * P3-T1c: If the weapon was originally present but has broken (empty/damaged),
     * remaining iterations should stop rather than falling back to fist damage.
     *
     * @return true if a valid weapon is available
     */
    private boolean hasValidWeapon() {
        ItemStack weapon = itemHandler.getStackInSlot(0);
        return !weapon.isEmpty() && weapon.has(DataComponents.TOOL);
    }

    /**
     * Try to select and damage one entity within range.
     *
     * @return true if an entity was damaged, false if no valid target found
     */
    private boolean tryHurtOneEntity() {
        if (level == null) return false;
        // 生效范围：与范围线框 / 面板完全同源的工作盒。
        AABB box = adjustedRangeBox();
        List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);
        // Filter out dead entities and creative players
        entities.removeIf(e -> !e.isAlive() || (e instanceof Player p && p.isCreative()));
        if (entities.isEmpty()) return false;

        LivingEntity target = SafeOperationHelper.randomInCollection(entities);
        if (target == null || !target.isAlive()) return false;
        if (target instanceof Player p && p.isCreative()) return false;

        ItemStack weapon = itemHandler.getStackInSlot(0);
        float damage = weaponDamage(weapon); // 无武器=玩家空手 1.0；有武器=ATTACK_DAMAGE 属性全量（基础+修饰符）
        if (level instanceof ServerLevel serverLevel && useEnchantments && !weapon.isEmpty()) {
            // 应用附魔伤害：直接套用原版附魔链（EnchantmentHelper.modifyDamage 执行数据驱动的附魔效果，
            // 覆盖锋利/亡灵杀手/节肢杀手等全部攻击类附魔），而非硬穷举个别附魔。
            damage = EnchantmentHelper.modifyDamage(
                    serverLevel, weapon, target, target.damageSources().cactus(), damage);
        }
        target.hurt(target.damageSources().cactus(), damage);
        // Only damage the weapon item if it actually exists (not ItemStack.EMPTY)
        if (!weapon.isEmpty()) {
            ItemNBTHelper.damage(weapon, level, 1);
        }
        return true;
    }

    /**
     * 武器攻击伤害：取 ATTACK_DAMAGE 属性修饰符全量计算（玩家手持该武器时的真实伤害）。
     * 无武器（或非武器物品）回落到玩家空手基础值 1.0；负值兜底到 0（防极端修饰符致 hurt 负伤）。
     */
    private float weaponDamage(ItemStack weapon) {
        if (weapon.isEmpty() || !weapon.has(DataComponents.TOOL)) {
            return 1.0f;
        }
        return (float) Math.max(0, computeAttributeValue(1.0, attributeModifiers(weapon, Attributes.ATTACK_DAMAGE)));
    }

    /**
     * 武器攻击速度（每秒次数）：取 ATTACK_SPEED 属性修饰符（玩家手持该武器时的攻速），
     * 无武器回落玩家空手基础值 4.0（每 0.25s 一次）；下限 0.1 防极端负修饰符除零/负间隔。
     */
    private double weaponAttackSpeed(ItemStack weapon) {
        if (weapon.isEmpty() || !weapon.has(DataComponents.TOOL)) {
            return 4.0;
        }
        return Math.max(0.1, computeAttributeValue(4.0, attributeModifiers(weapon, Attributes.ATTACK_SPEED)));
    }

    /** 读武器 ATTRIBUTE_MODIFIERS 组件中 MAINHAND 槽位指定属性的修饰符集合。 */
    private static Collection<AttributeModifier> attributeModifiers(ItemStack weapon, Holder<Attribute> attribute) {
        ItemAttributeModifiers component = weapon.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        List<AttributeModifier> result = new ArrayList<>();
        for (ItemAttributeModifiers.Entry entry : component.modifiers()) {
            if (entry.attribute().is(attribute) && entry.slot().test(EquipmentSlot.MAINHAND)) {
                result.add(entry.modifier());
            }
        }
        return result;
    }

    /** 按原版 AttributeMap.calculateValue 三阶段顺序（ADD_VALUE → ADD_MULTIPLIED_BASE → MULTIPLY_TOTAL）计算属性值。 */
    private static double computeAttributeValue(double base, Collection<AttributeModifier> modifiers) {
        double value = base;
        for (var m : modifiers) {
            if (m.operation() == AttributeModifier.Operation.ADD_VALUE) {
                value += m.amount();
            }
        }
        double afterAdd = value;
        for (var m : modifiers) {
            if (m.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
                value += afterAdd * m.amount();
            }
        }
        for (var m : modifiers) {
            if (m.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
                value *= 1.0 + m.amount();
            }
        }
        return value;
    }

    @Override
    public double effectInterval() {
        // 工作周期与武器攻击速度相关：间隔 = 1/攻速 秒（攻速 4.0 → 每 0.25s 一次；无武器=玩家空手 4.0）
        return 1.0 / weaponAttackSpeed(itemHandler.getStackInSlot(0));
    }
}
