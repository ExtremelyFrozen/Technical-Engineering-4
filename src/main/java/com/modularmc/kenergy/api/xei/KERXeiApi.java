package com.modularmc.kenergy.api.xei;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.MachineAvailability;
import com.modularmc.kenergy.api.machine.KERMachines;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * XEI（JEI/EMI）显式注册门面：为附属模组提供稳定的类别描述与禁用机器统一判定。
 * <p>
 * 内置类别仍由 KER 客户端插件注册；附属可用 {@link #registerCategory} 注册附加信息，
 * 并在自己的 XEI 插件中调用 {@link #isCategoryVisible(ResourceLocation)} 过滤禁用机器类别。
 */
public final class KERXeiApi {

    /** 类别描述；{@code machineBlockId} 非空时，对应机器被禁用则该类别不可见。 */
    public record Category(ResourceLocation id, Component title, net.minecraft.world.item.ItemStack icon,
                           ResourceLocation machineBlockId, boolean builtIn) {

        public Category {
            if (id == null || title == null || icon == null) {
                throw new IllegalArgumentException("XEI category id/title/icon must not be null");
            }
        }
    }

    private static final Map<ResourceLocation, Category> CATEGORIES = new ConcurrentHashMap<>();

    private KERXeiApi() {}

    public static void clear() {
        CATEGORIES.clear();
    }

    public static Category registerCategory(ResourceLocation id, Component title,
                                            net.minecraft.world.item.ItemStack icon, ResourceLocation machineBlockId) {
        Category category = new Category(id, title, icon, machineBlockId, false);
        CATEGORIES.put(id, category);
        return category;
    }

    /** 内置类别登记（由 KER 自身 XEI 集成调用，外部附属请用 {@link #registerCategory}）。 */
    public static Category registerBuiltInCategory(String path, ResourceLocation machineBlockId) {
        ResourceLocation id = KER.id(path);
        Category existing = CATEGORIES.get(id);
        if (existing != null && existing.builtIn()) return existing;
        Category category = new Category(id, Component.translatable("kenergyengineering.jei.category." + path),
                new net.minecraft.world.item.ItemStack(Items.FURNACE), machineBlockId, true);
        CATEGORIES.put(id, category);
        return category;
    }

    public static Category registerCategory(ResourceLocation id, Component title, net.minecraft.world.item.ItemStack icon) {
        return registerCategory(id, title, icon, null);
    }

    public static Map<ResourceLocation, Category> categories() {
        return Map.copyOf(CATEGORIES);
    }

    /** 类别是否可见：附属类别若绑定机器且机器被禁用，则隐藏。 */
    public static boolean isCategoryVisible(ResourceLocation categoryId) {
        Category category = CATEGORIES.get(categoryId);
        if (category == null) return true;
        if (category.machineBlockId() == null) return true;
        Block block = BuiltInRegistries.BLOCK.get(category.machineBlockId());
        if (block == null) return false;
        return MachineAvailability.isEnabled(block);
    }

    /** 机器方块是否启用（数据包元数据 + 配置禁用列表统一判定）。 */
    public static boolean isMachineEnabled(Block block) {
        return MachineAvailability.isEnabled(block);
    }

    /** 按机器 id 判定是否启用；未知 id 返回 false。 */
    public static boolean isMachineEnabled(String machineId) {
        ResourceLocation id = ResourceLocation.tryParse(machineId);
        if (id == null) return false;
        var def = KERMachines.byId(id);
        if (def == null) return false;
        return KERMachines.isMachineEnabled(def);
    }

    /** 占位默认图标，供附属按需复用。 */
    public static net.minecraft.world.item.ItemStack defaultIcon() {
        return new net.minecraft.world.item.ItemStack(Items.CRAFTING_TABLE);
    }

    /** 约定的类别 id 前缀，便于附属避免命名冲突。 */
    public static ResourceLocation id(String path) {
        return KER.id(path);
    }
}
