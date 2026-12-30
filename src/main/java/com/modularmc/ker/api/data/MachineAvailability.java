package com.modularmc.ker.api.data;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.machine.KERMachines;
import com.modularmc.ker.api.machine.MachineDefinition;
import com.modularmc.ker.config.ConfigHolder;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 机器的统一可用性判定：全局配置 {@code machine.enable*} 与数据包
 * {@code kenergyengineering:machine_tuning} 的 {@code enabled} 字段任一关闭即视为禁用。
 * <p>
 * 供服务端 tick/交互/能力、创造物品栏、配方过滤以及 JEI/EMI 集成共用，保证“禁用”在
 * 所有玩家可见入口上表达一致。
 */
public final class MachineAvailability {

    private MachineAvailability() {}

    /** 全局开关是否启用该方块对应的机器；没有注册为机器的方块返回 {@code true}。 */
    public static boolean isConfigEnabled(Block block) {
        MachineDefinition def = KERMachines.byBlock(block);
        return def == null || ConfigHolder.enableMachine(def);
    }

    /** 方块状态是否启用：配置开关打开且数据包未设置 {@code enabled=false}。 */
    public static boolean isEnabled(BlockState state) {
        return state != null && isConfigEnabled(state.getBlock()) && KERDataMaps.tuning(state).enabled();
    }

    /** 方块是否启用。 */
    public static boolean isEnabled(Block block) {
        return block != null && isEnabled(block.defaultBlockState());
    }

    /** 物品堆（方块物品）是否启用；非方块物品恒为启用。 */
    public static boolean isEnabled(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        return !(stack.getItem() instanceof BlockItem blockItem) || isEnabled(blockItem.getBlock());
    }

    }