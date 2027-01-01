package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.common.item.upgrades.CustomUpgradeItem;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * KER 升级系统的代码侧公开入口（不依赖 KubeJS）。
 *
 * <p>
 * 推荐写法是在附属模组自己的 {@link DeferredRegister.Items} 上调用
 * {@link #register(DeferredRegister.Items, String, String, Component, Consumer)}，
 * 注册名即物品 id 路径，基础属性会自动写入 {@code setId}：
 *
 * <pre>{@code
 *
 * public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("mymod");
 *
 * public static final DeferredHolder<Item, CustomUpgradeItem> SPEED_CARD = KERUpgrades.register(ITEMS, "mymod", "speed_card",
 *         Component.translatable("item.mymod.speed_card"),
 *         b -> b.category(UpgradeCategory.MODIFIER).speed(2));
 * }</pre>
 *
 * <p>
 * 需要完全自定义物品属性时也可以用 {@link #builder()} 直接构建
 * {@link CustomUpgradeItem}，自行交给注册表。
 */
public final class KERUpgrades {

    private KERUpgrades() {}

    /**
     * 注册一个自定义升级通道。{@code channelId} 可省略命名空间（补 kenergyengineering），
     * 第三方通道应使用完整 {@code mymod:channel} 形式；重复注册会抛错。
     */
    public static void registerChannel(String channelId, double identity, UpgradeChannels.MergeRule rule) {
        UpgradeChannels.register(UpgradeChannels.parseId(channelId), identity, rule);
    }

    /** 注册一个使用自定义 reducer 的升级通道。 */
    public static void registerChannel(String channelId, double identity,
                                       java.util.function.DoubleBinaryOperator reducer) {
        UpgradeChannels.register(UpgradeChannels.parseId(channelId), identity, reducer);
    }

    /** 新建一个自定义升级参数构建器。 */
    public static UpgradeBuilder builder() {
        return new UpgradeBuilder();
    }

    /**
     * 在给定物品注册表上注册一个自定义升级物品。
     *
     * @param items      附属模组的物品 DeferredRegister
     * @param namespace  物品命名空间（通常为附属模组 mod id）
     * @param name       物品注册名（同时作为 id 路径）
     * @param title      物品显示标题（同时用于升级 tooltip 标题行）
     * @param configurer 参数配置回调，可为 null
     */
    public static DeferredHolder<Item, CustomUpgradeItem> register(
                                                                   DeferredRegister.Items items,
                                                                   String namespace,
                                                                   String name,
                                                                   Component title,
                                                                   Consumer<UpgradeBuilder> configurer) {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(title, "title");
        if (!items.getNamespace().equals(namespace)) {
            throw new IllegalArgumentException(
                    "namespace '" + namespace + "' does not match DeferredRegister namespace '" + items.getNamespace() + "'");
        }
        ResourceLocation itemId = ResourceLocation.fromNamespaceAndPath(namespace, name);
        return items.register(name, () -> {
            UpgradeBuilder builder = new UpgradeBuilder();
            if (configurer != null) {
                configurer.accept(builder);
            }
            return builder.build(itemId, title);
        });
    }

    /**
     * 注册自定义升级物品，显示标题默认使用 {@code item.<namespace>.<name>} 翻译键。
     */
    public static DeferredHolder<Item, CustomUpgradeItem> register(
                                                                   DeferredRegister.Items items,
                                                                   String namespace,
                                                                   String name,
                                                                   Consumer<UpgradeBuilder> configurer) {
        return register(items, namespace, name,
                Component.translatable("item." + namespace + "." + name), configurer);
    }

    /**
     * 省略 namespace 的推荐重载：直接沿用 {@code items} 自身的命名空间，避免两者不一致。
     */
    public static DeferredHolder<Item, CustomUpgradeItem> register(
                                                                   DeferredRegister.Items items,
                                                                   String name,
                                                                   Component title,
                                                                   Consumer<UpgradeBuilder> configurer) {
        Objects.requireNonNull(items, "items");
        return register(items, items.getNamespace(), name, title, configurer);
    }

    /**
     * 省略 namespace 与 title 的推荐重载：命名空间取自 {@code items}，标题用默认翻译键。
     */
    public static DeferredHolder<Item, CustomUpgradeItem> register(
                                                                   DeferredRegister.Items items,
                                                                   String name,
                                                                   Consumer<UpgradeBuilder> configurer) {
        Objects.requireNonNull(items, "items");
        return register(items, items.getNamespace(), name, configurer);
    }
}
