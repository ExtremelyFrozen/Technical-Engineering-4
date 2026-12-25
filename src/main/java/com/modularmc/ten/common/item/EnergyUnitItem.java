package com.modularmc.ten.common.item;

import com.modularmc.ten.common.gui.EnergyUnitPortableUI;
import com.modularmc.ten.component.EnergyUnitData;
import com.modularmc.ten.config.ConfigHolder;
import com.modularmc.ten.utils.ComponentHelper;
import com.modularmc.ten.utils.CompactNumber;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import com.lowdragmc.lowdraglib2.gui.factory.HeldItemUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

import java.util.function.Consumer;

/**
 * 便携式能量单元：可随身携带的储能设备，支持两种升级（整合组件给全局倍率、
 * 储能扩充给容量倍率），配置界面走 LDLib2 的手持物品界面（快捷键打开）。
 */
public class EnergyUnitItem extends TENBaseItem implements HeldItemUIMenuType.HeldItemUI {

    public EnergyUnitItem(Properties properties) {
        super(properties.stacksTo(1).durability(0));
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

    // ───── Tooltip ─────
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, builder, flag);
        EnergyUnitData data = EnergyUnitData.of(stack);
        builder.accept(Component.literal("FE: " + CompactNumber.format(data.getEnergy()) + " / " + CompactNumber.format(data.capacity()))
                .withStyle(ChatFormatting.GOLD));
        builder.accept(Component.literal(data.isCharging() ? "[充能中]" : "[已关闭]")
                .withStyle(data.isCharging() ? ChatFormatting.GREEN : ChatFormatting.RED));
    }
}