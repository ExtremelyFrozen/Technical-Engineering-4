package com.modularmc.kenergy.api.option;

import com.modularmc.kenergy.utils.TagHelper;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * 冷却剂查询（数据驱动）。
 * <p>
 * 准入标签仍为 {@code c:coolants}。数值优先级：
 * 代码显式覆盖 > 物品 {@code coolant} DataMap > 物品 {@code coolant_tier} DataMap 档位
 * > 旧 {@code c:coolants/basic|standard|premium} 标签兼容 > basic 兜底。
 * 档位定义来自 {@link CoolantTiers}，新档位不必新建标签。
 */
public final class Coolants {

    /** 冷却剂准入标签。 */
    public static final TagKey<Item> COOLANTS = TagHelper.keyItem("c:coolants");

    /** 代码侧显式注册：物品 → 冷却数据，覆盖数据包与标签结果。 */
    private static final Map<Item, Coolant> EXPLICIT = new HashMap<>();

    private Coolants() {}

    public static TagKey<Item> tagForTier(net.minecraft.resources.ResourceLocation tierId) {
        return TagHelper.keyItem("c:coolants/" + tierId.getPath());
    }

    /**
     * 查询冷却剂数据；非冷却剂返回 {@code null}。
     */
    public static Coolant get(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Coolant explicit = EXPLICIT.get(stack.getItem());
        if (explicit != null) {
            return explicit;
        }
        if (!stack.is(COOLANTS)) {
            return null;
        }
        Coolant dataDriven = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .wrapAsHolder(stack.getItem()).getData(com.modularmc.kenergy.api.data.KERDataMaps.COOLANT);
        if (dataDriven != null) {
            return dataDriven;
        }
        Coolant tier = CoolantTiers.resolve(stack);
        return tier != null ? tier : CoolantTiers.basic();
    }

    /**
     * 查询物品是否为已注册的冷却剂。
     */
    public static boolean isCoolant(ItemStack stack) {
        return get(stack) != null;
    }

    /**
     * 代码侧注册一种冷却剂。同一物品重复注册时后者覆盖前者。
     */
    public static void register(Item item, Coolant coolant) {
        if (item == null) {
            throw new IllegalArgumentException("coolant item must not be null");
        }
        if (coolant == null) {
            throw new IllegalArgumentException("coolant data must not be null");
        }
        EXPLICIT.put(item, coolant);
    }
}
