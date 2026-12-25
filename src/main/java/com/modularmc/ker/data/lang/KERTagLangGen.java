package com.modularmc.ker.data.lang;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.data.Mat;
import com.modularmc.ker.data.KERMaterialTagGen;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

/**
 * Tag 名称本地化（移植自 1.21.1 {@code KERTagLangGen}）。
 * <p>
 * JEI 的标签名显示链路：JEI RenderHelper.getName(TagKey) → NeoForge
 * {@code Tags.getTagTranslationKey(tag)} → 键格式
 * {@code tag.<registry>.<namespace>.<path，'/' 换 '.'>}，无翻译时回退
 * {@code #<namespace>:<path>} 显示裸 id。
 * 因此本文件为 KER 注册/引用的全部标签生成标准键
 * （如 {@code tag.item.c.ingots.tin}），并保留旧短键
 * {@code tag.c.ingots.tin}（第三方/EMI 查询兼容）。
 * <p>
 * 覆盖范围 = src/main/resources/data 下全部 tags json：
 * <ul>
 * <li>c: 命名空间（类别 + 材质家族，item + block）</li>
 * <li>kenergyengineering: 自有标签（catalyst/spanner/采矿场等）</li>
 * <li>minecraft: 本模组追加值的原版标签（mineable/pickaxe、needs_iron_tool）</li>
 * </ul>
 */
public final class KERTagLangGen {

    public static final LinkedHashMap<String, String> EN_ENTRIES = new LinkedHashMap<>();
    public static final LinkedHashMap<String, String> ZH_ENTRIES = new LinkedHashMap<>();

    /** 已写入键去重：item/block 同名类别在旧短键体系下同 key，值相同则合并。 */
    private static final Set<String> WRITTEN = new HashSet<>();

    static {
        init();
    }

    private static void init() {
        // ── c: 物品类别（单段）──
        addTag("item", "c", "coolants", "Coolants", "冷却剂");
        addTag("item", "c", "dusts", "Dusts", "粉尘");
        addTag("item", "c", "gears", "Gears", "齿轮");
        addTag("item", "c", "gems", "Gems", "宝石");
        addTag("item", "c", "ingots", "Ingots", "锭");
        addTag("item", "c", "moulds", "Moulds", "模具");
        addTag("item", "c", "mushrooms", "Mushrooms", "蘑菇");
        addTag("item", "c", "nuggets", "Nuggets", "粒");
        addTag("item", "c", "ores", "Ores", "矿石");
        addTag("item", "c", "plates", "Plates", "板");
        addTag("item", "c", "raw_materials", "Raw Materials", "粗原料");
        addTag("item", "c", "storage_blocks", "Storage Blocks", "存储块");

        // ── c: 物品材质家族（Mat 枚举驱动）──
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL,
                Mat.POWERED_TIN, Mat.CHLORIUM, Mat.MUSHRIUM, Mat.NETHERITE }) {
            addMatForm("ingots", "Ingot", "锭", mat);
        }
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL,
                Mat.POWERED_TIN, Mat.CHLORIUM, Mat.MUSHRIUM, Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD,
                Mat.LAPIS, Mat.QUARTZ, Mat.AMETHYST, Mat.STARLIGHT }) {
            addMatForm("dusts", "Dust", "粉", mat);
        }
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL,
                Mat.POWERED_TIN, Mat.CHLORIUM, Mat.MUSHRIUM, Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD,
                Mat.LAPIS, Mat.QUARTZ }) {
            addMatForm("nuggets", "Nugget", "粒", mat);
        }
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL,
                Mat.POWERED_TIN, Mat.CHLORIUM, Mat.MUSHRIUM, Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD,
                Mat.LAPIS, Mat.QUARTZ, Mat.AMETHYST, Mat.REDSTONE }) {
            addMatForm("plates", "Plate", "板", mat);
        }
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL,
                Mat.POWERED_TIN, Mat.CHLORIUM, Mat.MUSHRIUM, Mat.NETHERITE, Mat.DIAMOND, Mat.EMERALD,
                Mat.LAPIS, Mat.QUARTZ, Mat.AMETHYST, Mat.REDSTONE }) {
            addMatForm("gears", "Gear", "齿轮", mat);
        }
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL,
                Mat.POWERED_TIN, Mat.CHLORIUM, Mat.NETHERITE, Mat.MUSHRIUM }) {
            addMatForm("rods", "Rod", "杆", mat);
        }
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL,
                Mat.POWERED_TIN, Mat.CHLORIUM, Mat.NETHERITE, Mat.MUSHRIUM }) {
            addMatForm("wires", "Wire", "线", mat);
        }
        addTag("item", "c", "rods", "Rods", "杆");
        addTag("item", "c", "wires", "Wires", "线");
        // 物品矿石标签（ore item 形态，c:ores/copper）
        addTag("item", "c", "ores/copper", "Copper Ore", "铜矿石");

        // 宝石（gem 类别：材质名即 gem 名）
        for (Mat mat : new Mat[] { Mat.DIAMOND, Mat.EMERALD, Mat.LAPIS, Mat.QUARTZ, Mat.AMETHYST }) {
            addTag("item", "c", "gems/" + mat.id, mat.englishName(), mat.cn);
        }
        // 粗原料
        for (Mat mat : new Mat[] { Mat.IRON, Mat.GOLD, Mat.COPPER, Mat.TIN, Mat.NICKEL }) {
            addTag("item", "c", "raw_materials/" + mat.id, "Raw " + mat.englishName(), "粗" + mat.cn);
        }
        // 存储块（物品）
        for (Mat mat : new Mat[] { Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM }) {
            addTag("item", "c", "storage_blocks/" + mat.id, mat.englishName() + " Block", mat.cn + "块");
        }
        addTag("item", "c", "storage_blocks/raw_tin", "Raw Tin Block", "粗锡块");
        addTag("item", "c", "storage_blocks/raw_nickel", "Raw Nickel Block", "粗镍块");

        // ── c: 冷却剂分档 ──
        addTag("item", "c", "coolants/basic", "Basic Coolants", "基础冷却剂");
        addTag("item", "c", "coolants/standard", "Standard Coolants", "标准冷却剂");
        addTag("item", "c", "coolants/premium", "Premium Coolants", "高效冷却剂");

        // ── c: 材料聚合（锭或粉；标签文件由 KERMaterialTagGen 生成）──
        for (Mat mat : Mat.values()) {
            if (KERMaterialTagGen.hasMatTag(mat)) {
                addTag("item", "c", "mats/" + mat.id,
                        mat.englishName() + " Materials", mat.cn + "材料");
            }
        }

        // ── c: 方块类别 ──
        addTag("block", "c", "cobblestones", "Cobblestones", "圆石");
        addTag("block", "c", "cobblestones/normal", "Normal Cobblestones", "普通圆石");
        addTag("block", "c", "gravels", "Gravels", "沙砾");
        addTag("block", "c", "netherracks", "Netherracks", "下界岩");
        addTag("block", "c", "obsidians", "Obsidians", "黑曜石");
        addTag("block", "c", "obsidians/normal", "Normal Obsidians", "普通黑曜石");
        addTag("block", "c", "ores", "Ores", "矿石");
        addTag("block", "c", "ores/tin", "Tin Ore", "锡矿石");
        addTag("block", "c", "ores/nickel", "Nickel Ore", "镍矿石");
        addTag("block", "c", "sands", "Sands", "沙子");
        addTag("block", "c", "stones", "Stones", "石头");
        addTag("block", "c", "storage_blocks", "Storage Blocks", "存储块");
        for (Mat mat : new Mat[] { Mat.TIN, Mat.NICKEL, Mat.POWERED_TIN, Mat.CHLORIUM }) {
            addTag("block", "c", "storage_blocks/" + mat.id, mat.englishName() + " Block", mat.cn + "块");
        }
        addTag("block", "c", "storage_blocks/raw_tin", "Raw Tin Block", "粗锡块");
        addTag("block", "c", "storage_blocks/raw_nickel", "Raw Nickel Block", "粗镍块");

        // ── kenergyengineering 自有物品标签 ──
        addTag("item", KER.MOD_ID, "catalyst", "Catalysts", "催化剂");
        addTag("item", KER.MOD_ID, "common_ingots", "Common Ingots", "常见金属锭");
        addTag("item", KER.MOD_ID, "uncommon_ingots", "Uncommon Ingots", "稀有金属锭");
        addTag("item", KER.MOD_ID, "valuable_ingots", "Valuable Ingots", "贵重金属锭");
        addTag("item", KER.MOD_ID, "spanner", "Spanners", "扳手");

        // ── kenergyengineering 方块标签 ──
        addTag("block", KER.MOD_ID, "quarry_valids", "Quarry-Valid Blocks", "采矿场可挖掘方块");
        addTag("block", KER.MOD_ID, "wrench_dismantleable", "Wrench Dismantleable", "扳手可拆解");

        // ── minecraft: 本模组追加值的原版方块标签 ──
        addTag("block", "minecraft", "mineable/pickaxe", "Mineable by Pickaxe", "镐可挖掘");
        addTag("block", "minecraft", "needs_iron_tool", "Requires Iron Tool", "需要铁质工具");
    }

    /** 材质家族条目：英文为「Material + FormEn」，中文为「cn + FormCn」。 */
    private static void addMatForm(String category, String formEn, String formCn, Mat mat) {
        addTag("item", "c", category + "/" + mat.id,
                mat.englishName() + " " + formEn, mat.cn + formCn);
    }

    /**
     * 同时写入标准 JEI/EMI/NeoForge 键与第三方/EMI 兼容短键。
     * 标准键形如 tag.item.c.ingots.tin，兼容短键形如 tag.c.ingots.tin。
     * item/block 同名类别（ores/storage_blocks）的短键值相同，由 WRITTEN 去重合并。
     */
    private static void addTag(String registry, String namespace, String path, String en, String cn) {
        String tagPath = path.replace('/', '.');
        addRaw("tag." + registry + "." + namespace + "." + tagPath, en, cn);
        addRaw("tag." + namespace + "." + tagPath, en, cn);
    }

    private static void addRaw(String key, String en, String cn) {
        if (!WRITTEN.add(key)) {
            return; // 重复键（item/block 同名短键同值）：首写为准
        }
        EN_ENTRIES.put(key, en);
        ZH_ENTRIES.put(key, cn);
    }

    private KERTagLangGen() {}
}