/**
 * KER 升级扩展 API（代码侧，不依赖 KubeJS）。
 *
 * <ul>
 * <li>{@link com.modularmc.kenergy.api.upgrade.KERUpgrades#register}：把自定义升级直接注册到附属模组自己的物品注册表；</li>
 * <li>{@link com.modularmc.kenergy.api.upgrade.UpgradeBuilder}：与 KubeJS 升级构建器同能力的纯 Java 参数构建器；</li>
 * <li>{@link com.modularmc.kenergy.common.item.upgrades.UpgradeItem}：需要超出通道参数的新效果时可直接继承注册。</li>
 * </ul>
 *
 * <p>
 * 升级数值结算、互斥与 tooltip 展示复用 KER 既有链路，注册后的物品和内置升级一样参与
 * {@code validUpgrade} 校验与 {@code applyUpgradeEffects()} 结算。
 */
package com.modularmc.kenergy.api.upgrade;
