package com.modularmc.ker.common.item;

import com.modularmc.ker.common.gui.EnergyUnitPortableUI;
import com.modularmc.ker.component.EnergyUnitData;
import com.modularmc.ker.config.ConfigHolder;
import com.modularmc.ker.utils.ComponentHelper;
import com.modularmc.ker.utils.CompactNumber;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

import com.lowdragmc.lowdraglib2.gui.factory.HeldItemUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

import java.util.function.Consumer;

/**
 * 便携式能量单元：可随身携带的储能设备，支持两种升级（整合组件给全局倍率、
 * 储能扩充给容量倍率），配置界面走 LDLib2 的手持物品界面（快捷键打开）。
 */
public class EnergyUnitItem extends KERBaseItem implements HeldItemUIMenuType.HeldItemUI {

    public EnergyUnitItem(Properties properties) {
        // 26.4.1 strict ItemStack validation rejects stack damage 0 >= max damage 0;
        // the energy bar is drawn by overridden isBarVisible/getBarWidth/getBarColor, so no durability component is needed.
        super(properties.stacksTo(1));
    }

    // ───── Config access ─────
    /** 配置里的基准容量；实际容量还要乘升级倍率，见 {@link EnergyUnitData#capacity()}。 */
    public static int maxEnergy() {
        return ConfigHolder.energyUnit().maxEnergy();
    }

    public static int inputRate() {
        return ConfigHolder.energyUnit().inputRate();
    }

    public static int outputRate() {
        return ConfigHolder.energyUnit().outputRate();
    }

    public static int chargeRate() {
        return ConfigHolder.energyUnit().chargeRate();
    }

    public static boolean chargingDefault() {
        return ConfigHolder.energyUnit().chargingDefault();
    }

    // ───── Use: toggle charging mode ─────
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            EnergyUnitData data = EnergyUnitData.of(stack);
            data.setCharging(!data.isCharging());
            data.save(stack);
            String status = data.isCharging() ? ComponentHelper.getKey("energy_capacity.charging_on") : ComponentHelper.getKey("energy_capacity.charging_off");
            player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.GREEN, status));
        }
        return InteractionResult.SUCCESS;
    }

    // ───── 手持物品界面（快捷键打开）─────

    @Override
    public ModularUI createUI(HeldItemUIMenuType.HeldItemUIHolder holder) {
        return EnergyUnitPortableUI.build(holder);
    }

    /** 界面开着时必须还握着这个单元，换手或丢掉就自动关。 */
    @Override
    public boolean stillValid(HeldItemUIMenuType.HeldItemUIHolder holder) {
        ItemStack held = holder.player.getItemInHand(holder.hand);
        return held.getItem() instanceof EnergyUnitItem;
    }

    @Override
    public Component getUIDisplayName(HeldItemUIMenuType.HeldItemUIHolder holder) {
        return holder.itemStack.getHoverName();
    }

    // ───── 能量条（悬浮在物品图标下方的绘制条，复用原版耐久条渲染）─────
    // 参考 Mekanism/RefinedStorage 能量物品：isBarVisible/getBarWidth/getBarColor。
    @Override
    public boolean isBarVisible(ItemStack stack) {
        // 非空时显示能量条（stacksTo(1) 故无堆叠数量重叠问题）
        return !stack.isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        // 13 格原版条宽，按能量比例填充（上限取装卡后的实际容量）
        EnergyUnitData data = EnergyUnitData.of(stack);
        int max = data.capacity();
        if (max <= 0) {
            return 0;
        }
        long ratio = (long) data.getEnergy() * 13 / max;
        return (int) Math.max(0, Math.min(13, ratio));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        // 能量色：绿→黄→红渐变（低能量红、中黄、高绿），与常见能量条一致
        EnergyUnitData data = EnergyUnitData.of(stack);
        int max = data.capacity();
        float pct = max <= 0 ? 0f : (float) data.getEnergy() / max;
        if (pct < 0.3f) {
            return 0xFF5555; // 低：红
        } else if (pct < 0.7f) {
            return 0xFFFF55; // 中：黄
        } else {
            return 0x55FF55; // 高：绿
        }
    }

    // ───── Glint sync ─────
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        super.inventoryTick(stack, level, owner, slot);
        // Keep legacy / externally created stacks in sync without writing every tick.
        if (owner.tickCount % 20 != 0) return;
        boolean charging = EnergyUnitData.of(stack).isCharging();
        Boolean glint = stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        if (charging) {
            if (!Boolean.TRUE.equals(glint)) {
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }
        } else if (Boolean.TRUE.equals(glint)) {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
    }

    // ───── Tooltip ─────
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        EnergyUnitData data = EnergyUnitData.of(stack);
        Component energyValue = Component.literal(CompactNumber.format(data.getEnergy()) + "/"
                + CompactNumber.format(data.capacity()) + " FE").withStyle(ChatFormatting.GRAY);
        builder.accept(Component.translatable(ComponentHelper.getKey("energy_capacity.tooltip.storage")).append(energyValue));
        Component chargeState = Component.translatable(ComponentHelper.getKey(data.isCharging()
                ? "energy_capacity.tooltip.enabled" : "energy_capacity.tooltip.disabled"))
                .withStyle(data.isCharging() ? ChatFormatting.GREEN : ChatFormatting.RED);
        builder.accept(Component.translatable(ComponentHelper.getKey("energy_capacity.tooltip.charging")).append(chargeState));
    }
}