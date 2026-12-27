package com.modularmc.kenergy.common.data;

/**
 * Kenergy Engineering 原材料的标准化进阶位阶。
 *
 * <p>
 * 2 级同时覆盖叶绿与潜影材料；潜影壳是原版物品而不是 {@link Mat} 条目，
 * 因此 {@link Mat#materialTier()} 只映射本模组材料的一半，配方可以任选其一。
 * </p>
 */
public enum MaterialTier {

    TIER_0(0, "iron", "铁", "Iron"),
    TIER_1(1, "powered_tin", "充能锡", "Powered Tin"),
    TIER_2(2, "chlorium_shulker", "叶绿/潜影", "Chlorium / Shulker"),
    TIER_3(3, "mushrium", "蘑菇", "Mushrium");

    public final int level;
    public final String id;
    public final String cn;
    public final String en;

    MaterialTier(int level, String id, String cn, String en) {
        this.level = level;
        this.id = id;
        this.cn = cn;
        this.en = en;
    }
}
