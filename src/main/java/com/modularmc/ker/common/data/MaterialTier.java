package com.modularmc.ker.common.data;

/**
 * Canonical progression tiers for Kenergy Engineering raw materials.
 *
 * <p>Tier 2 covers both Chlorium and Shulker-derived components; the latter is
 * a vanilla item rather than a {@link Mat} entry, so {@link Mat#materialTier()}
 * only maps the mod-material half while recipes may use either.</p>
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