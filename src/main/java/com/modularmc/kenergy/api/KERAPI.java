package com.modularmc.kenergy.api;

import com.modularmc.kenergy.api.data.CompatSources;
import com.modularmc.kenergy.api.data.MachineAvailability;
import com.modularmc.kenergy.api.machine.KERMachines;
import com.modularmc.kenergy.api.machine.MachineDefinition;
import com.modularmc.kenergy.api.option.Coolant;
import com.modularmc.kenergy.api.option.Coolants;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviorHandler;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviorInstance;
import com.modularmc.kenergy.api.upgrade.UpgradeBehaviors;
import com.modularmc.kenergy.api.upgrade.UpgradeBuilder;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinition;
import com.modularmc.kenergy.api.upgrade.UpgradeDefinitions;
import com.modularmc.kenergy.api.xei.KERXeiApi;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * 科能工程对外稳定 API 总门面。
 * <p>
 * 附属模组只应依赖本类与各子门面暴露的方法；内部机器实现、配方实现和
 * 行为调用点不属于稳定契约，可能随版本调整。各子门面语义：
 * <ul>
 * <li>{@link Upgrades}：升级定义查询、构建器与行为注册；</li>
 * <li>{@link Machines}：机器定义注册、查询、元数据覆盖与启停；</li>
 * <li>{@link Xei}：XEI 类别描述与禁用机器过滤；</li>
 * <li>{@link RecipeTypes}：配方 schema/校验扩展入口的稳定别名；</li>
 * <li>{@link Data}：数据包注册表与 DataMap 查询入口；</li>
 * </ul>
 */
public final class KERAPI {

    private KERAPI() {}

    public static final class Upgrades {

        private Upgrades() {}

        public static UpgradeDefinition definition(ItemStack stack) {
            return UpgradeDefinitions.definition(stack);
        }

        public static UpgradeDefinition definition(ResourceLocation id) {
            return UpgradeDefinitions.get(id);
        }

        public static UpgradeBuilder builder() {
            return new UpgradeBuilder();
        }

        public static void registerBehavior(String id, UpgradeBehaviorHandler handler) {
            UpgradeBehaviors.register(id, handler);
        }

        public static UpgradeBehaviorInstance behavior(String type, com.google.gson.JsonObject params) {
            ResourceLocation id = ResourceLocation.tryParse(type);
            if (id == null) throw new IllegalArgumentException("Invalid upgrade behavior id: " + type);
            return new UpgradeBehaviorInstance(id, params);
        }
    }

    public static final class Machines {

        private Machines() {}

        public static void register(MachineDefinition definition) {
            KERMachines.register(definition);
        }

        public static MachineDefinition byId(ResourceLocation id) {
            return KERMachines.byId(id);
        }

        public static MachineDefinition byBlockId(ResourceLocation blockId) {
            return KERMachines.byBlockId(blockId);
        }

        public static boolean isEnabled(MachineDefinition definition) {
            return KERMachines.isMachineEnabled(definition);
        }

        public static boolean isEnabled(String machineId) {
            return KERXeiApi.isMachineEnabled(machineId);
        }
    }

    public static final class Xei {

        private Xei() {}

        public static KERXeiApi.Category registerCategory(ResourceLocation id, net.minecraft.network.chat.Component title,
                                                          ItemStack icon, ResourceLocation machineBlockId) {
            return KERXeiApi.registerCategory(id, title, icon, machineBlockId);
        }

        public static boolean isCategoryVisible(ResourceLocation categoryId) {
            return KERXeiApi.isCategoryVisible(categoryId);
        }

        public static boolean isMachineEnabled(net.minecraft.world.level.block.Block block) {
            return KERXeiApi.isMachineEnabled(block);
        }
    }

    public static final class RecipeTypes {

        private RecipeTypes() {}

        /** 配方类型/校验器的注册入口位于 KubeJS 集成包；无 KJS 时该方法不可用。 */
        public static boolean isKubeJsIntegrationAvailable() {
            try {
                Class.forName("com.modularmc.kenergy.integration.kubejs.KERRecipeSchemas");
                Class.forName("dev.latvian.mods.kubejs.plugin.KubeJSPlugin");
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }
    }

    public static final class Data {

        private Data() {}

        public static Coolant coolant(ItemStack stack) {
            return Coolants.get(stack);
        }

        public static boolean isCompatSourceEnabled(String source) {
            return CompatSources.isEnabled(source);
        }

        public static boolean isMachineEnabled(net.minecraft.world.level.block.Block block) {
            return MachineAvailability.isEnabled(block);
        }
    }
}
