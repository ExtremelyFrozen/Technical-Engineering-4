package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.KERDataMaps;
import com.modularmc.kenergy.common.item.upgrades.CustomUpgradeItem;
import com.modularmc.kenergy.common.item.upgrades.CustomUpgradeSpec;
import com.modularmc.kenergy.common.item.upgrades.LevelupBlast;
import com.modularmc.kenergy.common.item.upgrades.LevelupFilter;
import com.modularmc.kenergy.common.item.upgrades.LevelupIce;
import com.modularmc.kenergy.common.item.upgrades.LevelupKnow;
import com.modularmc.kenergy.common.item.upgrades.LevelupMagma;
import com.modularmc.kenergy.common.item.upgrades.LevelupMineral;
import com.modularmc.kenergy.common.item.upgrades.LevelupOddGrowth;
import com.modularmc.kenergy.common.item.upgrades.LevelupPotion;
import com.modularmc.kenergy.common.item.upgrades.LevelupPress;
import com.modularmc.kenergy.common.item.upgrades.LevelupReseed;
import com.modularmc.kenergy.common.item.upgrades.LevelupRg;
import com.modularmc.kenergy.common.item.upgrades.LevelupSmoke;
import com.modularmc.kenergy.common.item.upgrades.LevelupStream;
import com.modularmc.kenergy.common.item.upgrades.LevelupSyn;
import com.modularmc.kenergy.common.item.upgrades.UpgradeCategory;
import com.modularmc.kenergy.common.item.upgrades.UpgradeItem;

import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 数据包升级定义注册表与解析入口。
 * <p>
 * 数据文件位于 {@code data/<namespace>/kenergyengineering/upgrade/<name>.json}；
 * 物品 DataMap {@code data/<namespace>/data_maps/item/upgrade.json} 把物品映射到升级定义 id。
 * 没有 DataMap 条目的旧 {@link UpgradeItem} 会退回内置 Java 字段，保证旧存档/旧附属兼容。
 */
public final class UpgradeDefinitions {

    public static final ResourceKey<Registry<UpgradeDefinition>> REGISTRY_KEY = ResourceKey.createRegistryKey(KER.id("upgrade"));

    /** 服务端/客户端最近一次加载的同步快照；数据包 reload 或登录后刷新。 */
    private static volatile Map<ResourceLocation, UpgradeDefinition> cache = Map.of();

    private UpgradeDefinitions() {}

    /** 在 mod bus 上注册同步数据包注册表。 */
    public static void registerDataPackRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(REGISTRY_KEY, UpgradeDefinition.CODEC, UpgradeDefinition.CODEC);
    }

    /** 用当前注册表重建快照，并对所有条目做严格加载校验。 */
    public static void rebuild(RegistryAccess access) {
        Map<ResourceLocation, UpgradeDefinition> next = new HashMap<>();
        if (access != null) {
            var lookup = access.lookupOrThrow(REGISTRY_KEY);
            lookup.listElementIds().forEach(key -> {
                ResourceLocation id = key.location();
                UpgradeDefinition def = lookup.getOrThrow(key).value();
                validate(id, def);
                next.put(id, def);
            });
        }
        cache = Map.copyOf(next);
    }

    public static void clearCache() {
        cache = Map.of();
    }

    private static void validate(ResourceLocation id, UpgradeDefinition def) {
        if (def == null) {
            throw new IllegalArgumentException("Upgrade definition '" + id + "' must not be null");
        }
        for (ResourceLocation channel : def.effect().channels().keySet()) {
            if (!UpgradeChannels.isRegistered(channel)) {
                throw new IllegalArgumentException("Upgrade '" + id + "' references unknown upgrade channel '" + channel + "'");
            }
        }
        for (UpgradeBehaviorInstance behavior : def.behaviors()) {
            UpgradeBehaviorHandler handler = UpgradeBehaviors.require(behavior.type());
            try {
                handler.validate(behavior.params());
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid behavior '" + behavior.type() + "' in upgrade '" + id + "': " + e.getMessage(), e);
            }
        }
        for (String ref : def.onlyMachines()) {
            validateMachineRef(id, "only_machines", ref);
        }
        for (String ref : def.excludeMachines()) {
            validateMachineRef(id, "exclude_machines", ref);
        }
    }

    private static void validateMachineRef(ResourceLocation upgradeId, String field, String ref) {
        if (ref == null || ref.isBlank()) {
            throw new IllegalArgumentException("Upgrade '" + upgradeId + "' has blank machine ref in " + field);
        }
        if (ref.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(ref.substring(1));
            if (tag == null) {
                throw new IllegalArgumentException("Upgrade '" + upgradeId + "' has invalid machine tag '" + ref + "'");
            }
            return;
        }
        // 旧式机器类型名不含命名空间；1.21.1 的 ResourceLocation.tryParse("BEACON")
        // 会把全大写短名解析成 minecraft:BEACON，因此必须先按旧类别名判定。
        if (!ref.contains(":") && com.modularmc.kenergy.api.machine.KERMachines.isLegacyTypeName(ref)) {
            return;
        }
        ResourceLocation machineId = ResourceLocation.tryParse(ref);
        if (machineId == null && !com.modularmc.kenergy.api.machine.KERMachines.isLegacyTypeName(ref)) {
            throw new IllegalArgumentException("Upgrade '" + upgradeId + "' has invalid machine ref '" + ref + "'");
        }
        if (machineId != null && !com.modularmc.kenergy.api.machine.KERMachines.isKnownId(machineId)) {
            throw new IllegalArgumentException("Upgrade '" + upgradeId + "' references unknown machine '" + ref + "'");
        }
    }

    public static Map<ResourceLocation, UpgradeDefinition> snapshot() {
        return cache;
    }

    public static UpgradeDefinition get(ResourceLocation id) {
        UpgradeDefinition def = id == null ? null : cache.get(id);
        return def == null || !def.enabled() ? null : def;
    }

    /** 物品对应的数据包定义 id（可能为 null）。 */
    public static ResourceLocation definitionId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return definitionId(stack.getItem());
    }

    public static ResourceLocation definitionId(Item item) {
        if (item == null) return null;
        return BuiltInRegistries.ITEM.wrapAsHolder(item).getData(KERDataMaps.UPGRADE_ID);
    }

    /**
     * 解析物品当前生效的升级定义：数据包 DataMap 优先，没有条目时退回旧 UpgradeItem 字段。
     */
    public static UpgradeDefinition definition(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        Item item = stack.getItem();
        ResourceLocation id = definitionId(item);
        if (id != null) {
            UpgradeDefinition def = get(id);
            if (def != null) {
                return def;
            }
            // DataMap 指向的 id 尚未同步/不存在时不静默退回旧逻辑，避免覆盖意图被忽略。
            return null;
        }
        if (item instanceof UpgradeItem upgrade) {
            return legacyDefinition(upgrade);
        }
        return null;
    }

    /**
     * 旧 UpgradeItem 的 Java 字段快照。仅供没有 DataMap 条目的旧附属/测试兜底；
     * 内置升级在 jar 自带数据包中已有完整 Definition。
     */
    public static UpgradeDefinition legacyDefinition(UpgradeItem item) {
        List<String> only = new ArrayList<>();
        List<String> exclude = new ArrayList<>();
        List<UpgradeBehaviorInstance> behaviors = new ArrayList<>();
        Optional<net.minecraft.network.chat.Component> title = Optional.ofNullable(item.customTitle());

        if (item instanceof CustomUpgradeItem custom) {
            CustomUpgradeSpec spec = custom.spec();
            only.addAll(spec.onlyMachines());
            exclude.addAll(spec.excludeMachines());
            behaviors.addAll(spec.behaviors());
        } else if (item instanceof LevelupSyn) {
            only.add("MACHINE_PROCESS");
            only.add("MACHINE_EFFECT");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.PHOTOSYN, params("fe", 10)));
        } else if (item instanceof LevelupRg) {
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.RANGE_CAP_MULTIPLIER, params("multiplier", 2)));
        } else if (item instanceof LevelupPotion) {
            only.add("BEACON");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.POTION_AMPLIFIER, params("amplifier", 1)));
        } else if (item instanceof LevelupKnow) {
            only.add("FURNACE");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.KNOWLEDGE));
        } else if (item instanceof LevelupBlast) {
            only.add("FURNACE");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.RECIPE_MODE, params("mode", 1)));
        } else if (item instanceof LevelupSmoke) {
            only.add("FURNACE");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.RECIPE_MODE, params("mode", 2)));
        } else if (item instanceof LevelupIce) {
            only.add("QUARRY");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.QUARRY_ICE));
        } else if (item instanceof LevelupMagma) {
            only.add("QUARRY");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.QUARRY_MAGMA));
        } else if (item instanceof LevelupMineral) {
            only.add("QUARRY");
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.QUARRY_MINERAL));
        } else if (item instanceof LevelupStream) {
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.UNLIMITED_ENERGY_TRANSFER));
        } else if (item instanceof LevelupPress) {
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.BYPRODUCT_PRESS));
        } else if (item instanceof LevelupFilter) {
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.BYPRODUCT_FILTER));
        } else if (item instanceof LevelupOddGrowth) {
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.FARM_ODD_GROWTH));
        } else if (item instanceof LevelupReseed) {
            behaviors.add(UpgradeBehaviorInstance.of(UpgradeBehaviors.FARM_RESEED));
        }

        int max = item.category() == UpgradeCategory.SPECIALIZATION ? 1 : item.maxPerMachine();
        return new UpgradeDefinition(true, item.category(), item.family(), item.tier(), max,
                item.modifiers(), only, exclude, behaviors, title, List.of());
    }

    private static JsonObject params(String key, Object value) {
        JsonObject object = new JsonObject();
        if (value instanceof Number number) {
            object.addProperty(key, number);
        } else if (value instanceof Boolean bool) {
            object.addProperty(key, bool);
        } else {
            object.addProperty(key, String.valueOf(value));
        }
        return object;
    }
}
