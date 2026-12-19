package com.modularmc.kenergy.common.item;

import com.modularmc.kenergy.common.gui.EnergyUnitPortableUI;
import com.modularmc.kenergy.component.EnergyUnitData;
import com.modularmc.kenergy.config.ConfigHolder;
import com.modularmc.kenergy.utils.CompactNumber;
import com.modularmc.kenergy.utils.ComponentHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.lowdragmc.lowdraglib2.gui.factory.HeldItemUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

import java.util.List;

/**
 * 便携式能量单元：可随身携带的储能设备，支持两种升级（整合组件给全局倍率、
 * 储能扩充给容量倍率），配置界面走 LDLib2 的手持物品界面（快捷键打开）。
 */
public class EnergyUnitItem extends KERBaseItem implements HeldItemUIMenuType.HeldItemUI {

    public EnergyUnitItem(Properties properties) {
        super(properties.stacksTo(1).durability(0));
    }

    // ───── Config access ─────
    /** 配置里的基准容量；实际容量还要乘升级倍率，见 {@link EnergyUnitData#capacity()}。 */
    public static int maxEnergy() {
        return ConfigHolder.maxEnergy();
    }

    public static int inputRate() {
        return ConfigHolder.inputRate();
    }

    public static int outputRate() {
        return ConfigHolder.outputRate();
    }

    public static int chargeRate() {
        return ConfigHolder.chargeRate();
    }

    public static boolean chargingDefault() {
        return ConfigHolder.chargingDefault();
    }

    // ───── Use: toggle charging mode ─────
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            EnergyUnitData data = EnergyUnitData.of(stack);
            data.setCharging(!data.isCharging());
            data.save(stack);
            String status = data.isCharging() ? ComponentHelper.getKey("energy_capacity.charging_on") : ComponentHelper.getKey("energy_capacity.charging_off");
            player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.GREEN, status));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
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
        return getName(holder.itemStack);
    }

    // ───── Tooltip ─────
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        EnergyUnitData data = EnergyUnitData.of(stack);
        tooltip.add(Component.literal("FE: " + CompactNumber.format(data.getEnergy()) + " / " + CompactNumber.format(data.capacity()))
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(data.isCharging() ? "[充能中]" : "[已关闭]")
                .withStyle(data.isCharging() ? ChatFormatting.GREEN : ChatFormatting.RED));
    }
}
