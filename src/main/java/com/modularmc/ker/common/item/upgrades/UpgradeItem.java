package com.modularmc.ker.common.item.upgrades;

import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;
import com.modularmc.ker.common.item.KERBaseItem;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.LevelReader;

import java.util.List;
import java.util.function.Consumer;

public abstract class UpgradeItem extends KERBaseItem {

    /** 组件本身按 64 堆叠存放（背包里能摞一叠）；机器升级槽另行限为单槽 1 张。 */
    public static final int UPGRADE_MAX_STACK = 64;

    double percent;

    private UpgradeCategory category = UpgradeCategory.MODIFIER;
    private String family = "";
    private int tier = 0;
    private int maxPerMachine = CmMachineBlockEntity.MAX_UPGRADE_SLOTS;
    private UpgradeEffect modifiers = UpgradeEffect.NONE;
    /** 增益组件多级变体的档位（1 起），决定 tooltip 的本地化路径。 */
    private int variant = 1;

    public UpgradeItem(double per) {
        super(new Properties().stacksTo(UPGRADE_MAX_STACK));
        percent = per;
    }

    public UpgradeItem(double per, Properties properties) {
        super(properties.stacksTo(UPGRADE_MAX_STACK));
        percent = per;
    }

    public final UpgradeCategory category() {
        return category;
    }

    public final String family() {
        return family;
    }

    public final int tier() {
        return tier;
    }

    public final int maxPerMachine() {
        return maxPerMachine;
    }

    public final UpgradeEffect modifiers() {
        return modifiers;
    }

    public final int variant() {
        return variant;
    }

    /**
     * 同类别数量统计与互斥判定使用的身份键。内置升级按实现类区分（同名三档卡共享一类），
     * KubeJS 自定义升级覆写为按注册物品实例区分，避免不同自定义升级互相占用名额。
     */
    public Object stackingKey() {
        return getClass();
    }

    /** 自定义升级的显示标题；内置升级返回 null，由本地化路径生成。 */
    public Component customTitle() {
        return null;
    }

    protected final UpgradeItem variant(int level) {
        this.variant = level;
        return this;
    }

    /** 整合组件：声明所属族与档位。整机只允许装一张，由 {@code validUpgrade} 在放入时拒绝。 */
    protected final UpgradeItem asTier(String family, int tier, UpgradeEffect modifiers) {
        this.category = UpgradeCategory.TIER;
        this.family = family;
        this.tier = tier;
        this.modifiers = modifiers;
        return this;
    }

    /** 增益组件：声明线性叠加的系数。 */
    protected final UpgradeItem asModifier(UpgradeEffect modifiers) {
        this.category = UpgradeCategory.MODIFIER;
        this.modifiers = modifiers;
        return this;
    }

    /** 独特组件：整机仅一个生效，模式 marker 仍由 {@link #effect} 写入。 */
    protected final UpgradeItem asSpecialization() {
        this.category = UpgradeCategory.SPECIALIZATION;
        this.maxPerMachine = 1;
        return this;
    }

    protected final UpgradeItem limitedTo(int max) {
        this.maxPerMachine = max;
        return this;
    }

    /**
     * 兼容性检查：只判能不能装，不写任何数值。
     * 真正生效的卡由 {@code applyUpgradeEffects()} 按三类别规则筛选。
     */
    public boolean canApply(IUpgradableMachine machine) {
        return true;
    }

    /**
     * 副作用入口：独特组件的模式 marker、范围类的半径 / 上限、光合注能标记等。
     * 数值系数一律走 {@link #modifiers()}，不要在这里重复乘。
     */
    public boolean effect(IUpgradableMachine machine) {
        return true;
    }

    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        // 潜行右键机器时把交互透传给 BaseMachineBlock，才能触发快速安装升级卡。
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        for (Component line : UpgradeTooltipFormatter.format(stack, this)) {
            tooltip.accept(line);
        }
    }
}

