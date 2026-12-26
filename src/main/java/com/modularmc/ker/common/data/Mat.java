package com.modularmc.ker.common.data;

import com.modularmc.ker.KER;

import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Material variant definition shared by:
 * <ul>
 * <li>{@link KERItems#registerVariants(String, String, String, Mat...)} — item registration</li>
 * <li>KERRecipeGen — recipe auto-generation</li>
 * </ul>
 */
public enum Mat {

    // id cn ore deep raw ingot nugget block?
    IRON("iron", "铁", false, false, false, true, true, false),
    GOLD("gold", "金", false, false, false, true, true, false),
    COPPER("copper", "铜", false, false, false, true, true, false),
    TIN("tin", "锡", true, true, true, true, true, true),
    NICKEL("nickel", "镍", true, true, true, true, true, true),
    POWERED_TIN("powered_tin", "充能锡", false, false, false, true, true, true),
    CHLORIUM("chlorium", "叶绿", false, false, false, true, true, true),
    MUSHRIUM("mushrium", "蘑菇", false, false, false, true, true, false),
    STARLIGHT("starlight", "星辉", false, false, false, false, false, false),
    NETHERITE("netherite", "下界合金", false, false, false, true, true, false),
    DIAMOND("diamond", "钻石", false, false, false, false, true, false),
    EMERALD("emerald", "绿宝石", false, false, false, false, true, false),
    LAPIS("lapis", "青金石", false, false, false, false, true, false),
    QUARTZ("quartz", "石英", false, false, false, false, true, false),
    AMETHYST("amethyst", "紫水晶", false, false, false, false, false, false),
    REDSTONE("redstone", "红石", false, false, false, false, false, false);

    /** Registry suffix: "tin" → {@code kenergyengineering:tin_ingot}. */
    public final String id;
    /** Chinese name for translation entries. */
    /** Which variant forms are actually registered for this material. */
    private final java.util.BitSet registeredForms = new java.util.BitSet();
    private static final String[] FORM_NAMES = { "dust", "ingot", "nugget", "plate", "gear", "rod", "wire" };

    /** Public read-only accessor for validator and tag provider. */
    public static String[] formNames() {
        return FORM_NAMES.clone();
    }

    /** Mark a form category as registered (called from {@code registerVariants}). */
    public void markRegistered(String category) {
        for (int i = 0; i < FORM_NAMES.length; i++) {
            if (FORM_NAMES[i].equals(category)) {
                registeredForms.set(i);
                return;
            }
        }
    }

    /** Whether a given form category is actually registered as items. */
    public boolean isRegistered(String category) {
        for (int i = 0; i < FORM_NAMES.length; i++) {
            if (FORM_NAMES[i].equals(category)) return registeredForms.get(i);
        }
        return false;
    }

    public final String cn;

    // ── Recipe metadata ──────────────────────────────────────────────

    /** Has overworld ore block registered. */
    public final boolean hasOre;
    /** Has deepslate ore block registered. */
    public final boolean hasDeepOre;
    /** Has raw material item registered. */
    public final boolean hasRaw;
    /** Has ingot item registered (or uses vanilla ingot). */
    public final boolean hasIngot;
    /** Has nugget item registered. */
    public final boolean hasNugget;
    /** Has storage block registered. */
    public final boolean hasBlock;

    Mat(String id, String cn,
        boolean hasOre, boolean hasDeepOre, boolean hasRaw,
        boolean hasIngot, boolean hasNugget, boolean hasBlock) {
        this.id = id;
        this.cn = cn;
        this.hasOre = hasOre;
        this.hasDeepOre = hasDeepOre;
        this.hasRaw = hasRaw;
        this.hasIngot = hasIngot;
        this.hasNugget = hasNugget;
        this.hasBlock = hasBlock;
    }

    // ── Name helpers (moved from KERItems.Mat) ───────────────────────

    /** English name of this material alone, e.g. "Powered Tin". */
    public String englishName() {
        return switch (this) {
            case IRON -> "Iron";
            case GOLD -> "Gold";
            case COPPER -> "Copper";
            case TIN -> "Tin";
            case NICKEL -> "Nickel";
            case POWERED_TIN -> "Powered Tin";
            case CHLORIUM -> "Chlorium";
            case MUSHRIUM -> "Mushrium";
            case STARLIGHT -> "Starlight";
            case NETHERITE -> "Netherite";
            case DIAMOND -> "Diamond";
            case EMERALD -> "Emerald";
            case LAPIS -> "Lapis Lazuli";
            case QUARTZ -> "Nether Quartz";
            case AMETHYST -> "Amethyst";
            case REDSTONE -> "Redstone";
        };
    }

    /**
     * Canonical progression tier of this material, or {@code null} when the
     * material is not part of the tier ladder (e.g. auxiliary metals/gems).
     */
    public MaterialTier materialTier() {
        return switch (this) {
            case IRON -> MaterialTier.TIER_0;
            case POWERED_TIN -> MaterialTier.TIER_1;
            case CHLORIUM -> MaterialTier.TIER_2;
            case MUSHRIUM -> MaterialTier.TIER_3;
            default -> null;
        };
    }

    /** Convenience numeric form of {@link #materialTier()}; -1 for unranked materials. */
    public int tierLevel() {
        MaterialTier tier = materialTier();
        return tier == null ? -1 : tier.level;
    }

    /** Combined English name: "{material} {category}", e.g. "Tin Ingot". */
    public String englishName(String categoryEn) {
        return englishName() + " " + categoryEn;
    }

    /**
     * The mod item ID for a given suffix.
     * Vanilla materials redirect ingot/nugget to {@code minecraft:} namespace.
     */
    public String itemId(String suffix) {
        if ((this == IRON || this == GOLD || this == COPPER) && suffix.equals("ingot"))
            return "minecraft:" + id + "_" + suffix;
        if ((this == IRON || this == GOLD) && (suffix.equals("nugget") || suffix.equals("raw_nugget")))
            return "minecraft:" + id + "_" + suffix;
        if (this == NETHERITE && suffix.equals("ingot"))
            return "minecraft:netherite_ingot";
        if (this == DIAMOND && suffix.equals("ingot"))
            return "minecraft:diamond";
        if (this == EMERALD && suffix.equals("ingot"))
            return "minecraft:emerald";
        if (this == LAPIS && suffix.equals("ingot"))
            return "minecraft:lapis_lazuli";
        if (this == QUARTZ && suffix.equals("ingot"))
            return "minecraft:quartz";
        if (this == REDSTONE && suffix.equals("ingot"))
            return "minecraft:redstone";
        if (this == AMETHYST && suffix.equals("ingot"))
            return "minecraft:amethyst_shard";
        if (suffix.equals("raw") && hasRaw)
            return KER.MOD_ID + ":raw_" + id;
        if (suffix.equals("raw_block") && hasRaw)
            return KER.MOD_ID + ":raw_" + id + "_block";
        if (suffix.startsWith("raw_") && hasRaw)
            return KER.MOD_ID + ":raw_" + id;
        if (suffix.equals("deep_ore"))
            return KER.MOD_ID + ":deep_" + id + "_ore";
        return KER.MOD_ID + ":" + id + "_" + suffix;
    }

    /** Common tag path: "c:ingots/tin". */
    public String tag(String category) {
        return "c:" + category + "/" + id;
    }

    /** Recipe resource location: "kenergyengineering:compressor/tin_plate". */
    public Identifier recipeId(String prefix, String suffix) {
        return KER.id(prefix + "/" + id + "_" + suffix);
    }

    /** Recipe resource location (single segment): "kenergyengineering:vanilla/mould_gear". */
    public Identifier recipeId(String prefix) {
        return KER.id(prefix + "/" + id);
    }

    /**
     * Whether this material has a given variant form registered.
     * Mirrors the actual {@code registerVariants()} calls in {@link KERItems}.
     * <p>
     * NOTE: Must be kept in sync with {@code KERItems.registerVariants()} —
     * if a form is added/removed in registration, update this method accordingly.
     */
    public boolean hasForm(String category) {
        return switch (category) {
            case "dust" -> this != REDSTONE;
            case "ingot" -> hasIngot;
            case "nugget" -> hasNugget;
            case "plate" -> this != STARLIGHT;
            case "gear" -> this != STARLIGHT;
            case "rod" -> hasIngot;
            case "wire" -> hasIngot;
            default -> false;
        };
    }

    /**
     * Tag category for compressor source.
     * {@code "ingots"} for ingot-based, {@code "gems"} for gem-based,
     * or {@code null} for direct-item materials (redstone).
     */
    public String compressTagCategory() {
        if (hasIngot) return "ingots";
        return switch (this) {
            case DIAMOND, EMERALD, LAPIS, QUARTZ, AMETHYST -> "gems";
            default -> null;
        };
    }

    /** For compressor recipe: whether the source uses a tag (true) or direct item (false). */
    public boolean compressUsesTag() {
        return compressTagCategory() != null;
    }

    /** For compressor recipe: the source tag or item ID. */
    public String compressSource() {
        String cat = compressTagCategory();
        return cat != null ? tag(cat) : itemId("ingot");
    }

    // ── Raw block pulverizer support ─────────────────────────────

    /**
     * Whether this material has a raw storage block suitable for pulverizer
     * processing. Separate from {@link #hasRaw} (which controls item
     * registration) — vanilla iron/gold/copper have minecraft-namespace
     * raw blocks even though their raw items are not registered by this mod.
     */
    public boolean hasRawBlock() {
        return this == IRON || this == GOLD || this == COPPER || this == TIN || this == NICKEL;
    }

    /**
     * Resource location string for the raw storage block item/block.
     * Vanilla materials use the minecraft namespace; mod materials use
     * the mod namespace.
     */
    public String rawBlockId() {
        if (this == IRON) return "minecraft:raw_iron_block";
        if (this == GOLD) return "minecraft:raw_gold_block";
        if (this == COPPER) return "minecraft:raw_copper_block";
        return KER.MOD_ID + ":raw_" + id + "_block";
    }

    /**
     * Common tag path for the raw storage block, e.g. "c:storage_blocks/raw_iron".
     */
    public String rawBlockTag() {
        return "c:storage_blocks/raw_" + id;
    }

    // ── Shapeless recipe metadata ──────────────────────────────

    /**
     * A cross-material shapeless (crafting table) recipe definition.
     * Ingredients are stored as logical IDs ({@code "c:dusts/tin"},
     * {@code "minecraft:redstone"}) and converted to 26.1 bare-string
     * format by {@code ref()} at build time.
     *
     * @param ingredients Ingredient IDs ({@code c:...} for tags, {@code ns:path} for items — no {@code #})
     * @param resultItem  Output item ID
     * @param resultCount Output stack count
     */
    public record ShapelessRecipe(List<String> ingredients, String resultItem, int resultCount) {}

    /**
     * Cross-material shapeless recipes specific to this material.
     * Returns an empty list for materials without special recipes.
     * <p>
     * Duplicate entries in {@code ingredients} are intentional and must be
     * preserved — they represent multiple copies of the same ingredient.
     */
    public List<ShapelessRecipe> shapelessRecipes() {
        return switch (this) {
            case POWERED_TIN -> List.of(new ShapelessRecipe(
                    List.of("c:dusts/tin", "c:dusts/copper",
                            "minecraft:redstone", "minecraft:redstone"),
                    "kenergyengineering:powered_tin_dust", 2));
            case CHLORIUM -> List.of(new ShapelessRecipe(
                    List.of("c:dusts/powered_tin", "c:dusts/powered_tin",
                            "minecraft:glowstone_dust", "minecraft:glowstone_dust",
                            "c:dusts/nickel"),
                    "kenergyengineering:chlorium_dust", 2));
            default -> List.of();
        };
    }
}
