package com.modularmc.kenergy.common.item.upgrades;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviorInstance;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviors;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinition;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinitions;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 升级 tooltip 生成器：数值全部取自 {@link UpgradeConstants} 与
 * {@link UpgradeItem#modifiers()}，模板键由 {@code KERLangHandler} 生成。
 *
 * <p>
 * 只写升级组件自身带来的收益：整合组件给「全局倍率」一个关键词行，增益组件只列
 * {@code 速度 / 耗时 / 功率 / 并行运行数} 四条通道里真正被改动的那些——运行速度（+N）、
 * 运行耗时（±n%）、运行功率（FE/t），需要并行时再补一行并行运行数。
 * 没有变化的维度整行不出现，不写「不变」。独特组件只写卡面专有文本。
 * 插件类别、互斥关系与适用机型都不进文案——冲突在放入槽位的那一刻由
 * {@code validUpgrade} / {@code canApply} 直接拒绝。
 */
public final class UpgradeTooltipFormatter {

    private static final double EPSILON = 1e-6;

    private UpgradeTooltipFormatter() {}

    public static List<Component> format(UpgradeItem item) {
        if (item == null) return List.of();
        List<Component> lines = new ArrayList<>();
        String path = regPathFor(item);
        Component customTitle = item.customTitle();
        if (customTitle != null) {
            lines.add(customTitle.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            addTitle(lines, path);
        }
        if (item.category() == UpgradeCategory.TIER) {
            addTier(lines, item.modifiers());
        } else if (item.category() == UpgradeCategory.MODIFIER) {
            addModifier(lines, item.modifiers());
        }
        addCardText(lines, item, path);
        return lines;
    }

    /**
     * 数据包定义优先的 tooltip 入口：任意被 DataMap 声明为升级的物品都可用。
     * 没有数据包定义时退回旧 UpgradeItem 字段实现。
     */
    public static List<Component> format(ItemStack stack, UpgradeItem legacyItem) {
        UpgradeDefinition def = UpgradeDefinitions.definition(stack);
        if (def == null) {
            return legacyItem == null ? List.of() : format(legacyItem);
        }
        if (legacyItem != null && UpgradeDefinitions.definitionId(stack.getItem()) == null) {
            return format(legacyItem);
        }
        List<Component> lines = new ArrayList<>();
        String path = legacyItem != null ? regPathFor(legacyItem) : "";
        Component customTitle = def.title().orElse(legacyItem != null ? legacyItem.customTitle() : null);
        if (customTitle != null) {
            lines.add(customTitle.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else if (legacyItem != null) {
            addTitle(lines, path);
        } else {
            lines.add(stack.getHoverName().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        if (def.category() == UpgradeCategory.TIER) {
            addTier(lines, def.effect());
        } else if (def.category() == UpgradeCategory.MODIFIER) {
            addModifier(lines, def.effect());
        }
        addCardTextFromDefinition(lines, def, path, legacyItem != null);
        for (Component extra : def.tooltip()) {
            lines.add(extra.copy().withStyle(ChatFormatting.GOLD));
        }
        for (UpgradeBehaviorInstance behavior : def.behaviors()) {
            if (isBuiltinTooltipBehavior(behavior.type().toString())) continue;
            var handler = UpgradeBehaviors.get(behavior.type());
            if (handler != null) handler.appendTooltip(behavior.params(), lines::add);
        }
        return lines;
    }

    private static boolean isBuiltinTooltipBehavior(String id) {
        return id.startsWith("kenergyengineering:") && switch (id.substring("kenergyengineering:".length())) {
            case UpgradeBehaviors.PHOTOSYN, UpgradeBehaviors.RANGE_CAP_MULTIPLIER, UpgradeBehaviors.POTION_AMPLIFIER -> true;
            default -> false;
        };
    }

    private static void addCardTextFromDefinition(List<Component> lines, UpgradeDefinition def, String path,
                                                  boolean hasLegacyItem) {
        if (def.hasBehavior(UpgradeBehaviors.PHOTOSYN)) {
            int fe = UpgradeBehaviors.readInt(
                    def.behaviorsOf(UpgradeBehaviors.PHOTOSYN).getFirst().params(), "fe", UpgradeConstants.SYN_PHOTOSYN_FE);
            addPhotosynFe(lines, fe);
            if (hasLegacyItem) {
                addPureText(lines, path, 4);
                addPureText(lines, path, 5);
            }
        } else if (def.hasBehavior(UpgradeBehaviors.RANGE_CAP_MULTIPLIER)) {
            int factor = UpgradeBehaviors.readInt(
                    def.behaviorsOf(UpgradeBehaviors.RANGE_CAP_MULTIPLIER).getFirst().params(),
                    "multiplier", UpgradeConstants.RG_CAP_MULTIPLIER);
            addRangeMultiplier(lines, factor);
        } else if (def.hasBehavior(UpgradeBehaviors.POTION_AMPLIFIER)) {
            int amplifier = UpgradeBehaviors.readInt(
                    def.behaviorsOf(UpgradeBehaviors.POTION_AMPLIFIER).getFirst().params(),
                    "amplifier", UpgradeConstants.POTION_AMPLIFIER);
            addAmplifier(lines, amplifier);
        } else if (def.hasBehavior(UpgradeBehaviors.KNOWLEDGE)) {
            if (hasLegacyItem) {
                addPureText(lines, path, 1);
                addPureText(lines, path, 2);
            }
        } else if (def.hasBehavior(UpgradeBehaviors.RECIPE_MODE) || def.hasBehavior(UpgradeBehaviors.QUARRY_ICE) || def.hasBehavior(UpgradeBehaviors.QUARRY_MAGMA) || def.hasBehavior(UpgradeBehaviors.QUARRY_MINERAL) || def.hasBehavior(UpgradeBehaviors.UNLIMITED_ENERGY_TRANSFER)) {
            if (hasLegacyItem) addPureText(lines, path, 1);
        } else if (def.hasBehavior(UpgradeBehaviors.BYPRODUCT_PRESS)) {
            if (hasLegacyItem) {
                addPureText(lines, path, 1);
                addPureText(lines, path, 2);
            }
        } else if (def.hasBehavior(UpgradeBehaviors.BYPRODUCT_FILTER)) {
            if (hasLegacyItem) addPureText(lines, path, 1);
        } else if (def.hasBehavior(UpgradeBehaviors.FARM_ODD_GROWTH)) {
            if (hasLegacyItem) {
                addPureText(lines, path, 1);
                addPureText(lines, path, 2);
            }
        } else if (def.hasBehavior(UpgradeBehaviors.FARM_RESEED)) {
            if (hasLegacyItem) {
                addPureText(lines, path, 1);
                addPureText(lines, path, 2);
                addPureText(lines, path, 3);
            }
        }
    }

    /**
     * 整合组件：只给「全局倍率 ×k」这一个关键词行。
     * 速度 / 耗时 / 耗电三者的变化已由该关键词定义，不逐项展开；
     * 整合组件不带并行运行，也就不出并行运行行。
     */
    private static void addTier(List<Component> lines, UpgradeEffect effect) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.global.multiply", decimal(effect.power()))
                .withStyle(ChatFormatting.GOLD));
    }

    /**
     * 增益组件：只列出实际改变的通道，没有变化的维度整行不写。
     *
     * <p>
     * 可写的有四项：运行速度（+N）、运行耗时（配方本身的长度，±n%）、
     * 运行功率（FE/t）、并行运行数。速度与耗时是两条独立通道——
     * 速度管「每 tick 推进几格」，耗时管「配方有多长」——所以两张卡各写各的行，
     * 同时装时两行都出现。完成一次配方的耗电是功率与耗时的乘积，玩家自己相乘即可。
     */
    private static void addModifier(List<Component> lines, UpgradeEffect effect) {
        if (effect.speed() != 0) addRunSpeed(lines, effect.speed());
        if (!isOne(effect.duration())) addRunDuration(lines, effect.duration());
        if (!isOne(effect.power())) addRunPower(lines, effect.power());
        if (effect.batch() > 0) addBatchCount(lines, effect.batch());
        // 容量通道与运行通道分开写：容量只影响仓库上限，不参与耗时、耗电。
        if (!isOne(effect.energyCapacity())) addStorageCapacity(lines, true, effect.energyCapacity());
        if (!isOne(effect.fluidCapacity())) addStorageCapacity(lines, false, effect.fluidCapacity());
    }

    /** 容量行写整数倍率（x2 / x4 / x8），与卡面声明一致；实际值还要再乘全局倍率。 */
    private static void addStorageCapacity(List<Component> lines, boolean energy, double multiplier) {
        String key = energy ? ".upgrade_tip.storage.energy" : ".upgrade_tip.storage.fluid";
        lines.add(Component.translatable(KER.MOD_ID + key, change(multiplier))
                .withStyle(ChatFormatting.GOLD));
    }

    /** 卡面专有文本：光合注能、范围、药水等级等非数值维度。 */
    private static void addCardText(List<Component> lines, UpgradeItem item, String path) {
        if (item instanceof LevelupSyn) {
            addPhotosynFe(lines, UpgradeConstants.SYN_PHOTOSYN_FE);
            addPureText(lines, path, 4);
            addPureText(lines, path, 5);

        } else if (item instanceof LevelupRg) {
            addRangeMultiplier(lines, UpgradeConstants.RG_CAP_MULTIPLIER);

        } else if (item instanceof LevelupPotion) {
            addAmplifier(lines, UpgradeConstants.POTION_AMPLIFIER);

        } else if (item instanceof LevelupKnow) {
            addPureText(lines, path, 1);
            addPureText(lines, path, 2);

        } else if (item instanceof LevelupBlast || item instanceof LevelupSmoke || item instanceof LevelupIce || item instanceof LevelupMagma || item instanceof LevelupMineral || item instanceof LevelupStream) {
            addPureText(lines, path, 1);

        } else if (item instanceof LevelupPress) {
            addPureText(lines, path, 1);
            addPureText(lines, path, 2);

        } else if (item instanceof LevelupFilter) {
            addPureText(lines, path, 1);

        } else if (item instanceof LevelupOddGrowth) {
            addPureText(lines, path, 1);
            addPureText(lines, path, 2);

        } else if (item instanceof LevelupReseed) {
            addPureText(lines, path, 1);
            addPureText(lines, path, 2);
            addPureText(lines, path, 3);
        }
    }

    /** 速度行写整数增量：N 只能是自然数，所以是「运行速度 +2」而不是百分比。 */
    private static void addRunSpeed(List<Component> lines, int add) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.run.speed", formatSignedInt(add))
                .withStyle(ChatFormatting.GOLD));
    }

    /** 耗时行写配方长度的百分比变化：{@code 0.90 → -10%}。 */
    private static void addRunDuration(List<Component> lines, double value) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.run.duration", change(value))
                .withStyle(ChatFormatting.GOLD));
    }

    private static void addRunPower(List<Component> lines, double value) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.run.power", change(value))
                .withStyle(ChatFormatting.GOLD));
    }

    /**
     * 倍率的卡面写法：整数倍率写 {@code xN}，其余写成百分比变化 {@code +20% / -25%}。
     * 数值源恒为 0.05 的整数倍，百分比必然是 5 的整数倍，不做二次取整。
     */
    private static String change(double value) {
        if (Math.abs(value - Math.rint(value)) < EPSILON) {
            return "x" + (long) Math.rint(value);
        }
        long pct = Math.round((value - 1.0) * 100.0);
        return (pct >= 0 ? "+" : "") + pct + "%";
    }

    /** 多级变体：II / III 档的本地化路径加数字后缀，I 档沿用基础路径。 */
    static String regPathFor(UpgradeItem item) {
        String base = basePath(item);
        return item.variant() > 1 ? base + "_" + item.variant() : base;
    }

    private static String basePath(UpgradeItem item) {
        if (item instanceof LevelupAug) return "augmented_levelup";
        if (item instanceof LevelupPower) return "powered_levelup";
        if (item instanceof LevelupShulker) return "relic_levelup";
        if (item instanceof LevelupSyn) return "photosyn_levelup";
        if (item instanceof LevelupRg) return "range_levelup";
        if (item instanceof LevelupBlast) return "blast_levelup";
        if (item instanceof LevelupSmoke) return "smoke_levelup";
        if (item instanceof LevelupPotion) return "potion_levelup";
        if (item instanceof LevelupIce) return "ice_levelup";
        if (item instanceof LevelupMagma) return "magma_levelup";
        if (item instanceof LevelupMineral) return "mineral_levelup";
        if (item instanceof LevelupKnow) return "knowledge_levelup";
        if (item instanceof LevelupStream) return "stream_levelup";
        if (item instanceof LevelupEfficiency) return "efficiency_levelup";
        if (item instanceof LevelupParallel) return "parallel_levelup";
        if (item instanceof LevelupDuration) return "duration_levelup";
        if (item instanceof LevelupSpeed) return "speed_levelup";
        if (item instanceof LevelupPress) return "press_levelup";
        if (item instanceof LevelupFilter) return "filter_levelup";
        if (item instanceof LevelupOddGrowth) return "oddgrowth_levelup";
        if (item instanceof LevelupReseed) return "resprout_levelup";
        if (item instanceof LevelupEnergyStorage) return "energy_expand_levelup";
        if (item instanceof LevelupFluidStorage) return "fluid_expand_levelup";
        return item.getClass().getSimpleName();
    }

    private static boolean isOne(double value) {
        return Math.abs(value - 1.0) < EPSILON;
    }

    private static String decimal(double value) {
        String raw = String.format(Locale.ROOT, "%.2f", value);
        if (raw.contains(".")) {
            raw = raw.replaceAll("0*$", "").replaceAll("\\.$", "");
        }
        return raw;
    }

    public static String formatSignedInt(int value) {
        return (value >= 0 ? "+" : "") + value;
    }

    private static void addTitle(List<Component> lines, String path) {
        MutableComponent title = Component.translatable(KER.MOD_ID + "." + path + ".0")
                .withStyle(ChatFormatting.GOLD)
                .withStyle(ChatFormatting.BOLD);
        lines.add(title);
    }

    private static void addBatchCount(List<Component> lines, int count) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.batch.add", formatSignedInt(count))
                .withStyle(ChatFormatting.GOLD));
    }

    private static void addPhotosynFe(List<Component> lines, int fe) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.photosyn.fe", formatSignedInt(fe))
                .withStyle(ChatFormatting.GOLD));
    }

    /** 范围升级卡面：整数倍率写 {@code xN}（与超频等倍率口径一致）。 */
    private static void addRangeMultiplier(List<Component> lines, int factor) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.range.mult", factor)
                .withStyle(ChatFormatting.GOLD));
    }

    private static void addAmplifier(List<Component> lines, int amp) {
        lines.add(Component.translatable(KER.MOD_ID + ".upgrade_tip.potion.amplifier", formatSignedInt(amp))
                .withStyle(ChatFormatting.GOLD));
    }

    private static void addPureText(List<Component> lines, String path, int index) {
        MutableComponent text = Component.translatable(KER.MOD_ID + "." + path + "." + index)
                .withStyle(ChatFormatting.GOLD);
        lines.add(text);
    }
}
