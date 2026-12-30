package com.modularmc.ker.config;

import com.modularmc.ker.KER;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * NeoForge ModConfigSpec definitions for KER (Kenergy Engineering).
 * <p>
 * Replaces the {@code dev.toma.configuration} annotation system used in origin/1.21.
 * Split into COMMON ({@code te4-config.toml}) and CLIENT ({@code te4-client.toml}) specs.
 * <p>
 * All ranges and defaults verified against {@code origin/1.21} annotations
 * (see {@code plans/.evidence/evidence_26_1_2_feature_parity_01.md}).
 */
public final class KERConfig {

    // ── COMMON spec (te4-config.toml) ──────────────────────────────────

    public static final ModConfigSpec COMMON_SPEC;
    public static final MachineConfig MACHINE;
    public static final EnergyUnitConfig ENERGY_UNIT;
    public static final FarmConfig FARM;
    /** 邻居兼容层开关（compat 配方加载期过滤、材料归属优先级）。 */
    public static final CompatConfig COMPAT;

    // ── CLIENT spec (te4-client.toml) ─────────────────────────────────

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ClientConfig CLIENT;

    static {
        var commonBuilder = new ModConfigSpec.Builder();
        MACHINE = new MachineConfig(commonBuilder);
        ENERGY_UNIT = new EnergyUnitConfig(commonBuilder);
        FARM = new FarmConfig(commonBuilder);
        COMPAT = new CompatConfig(commonBuilder);
        COMMON_SPEC = commonBuilder.build();

        var clientBuilder = new ModConfigSpec.Builder();
        CLIENT = new ClientConfig(clientBuilder);
        CLIENT_SPEC = clientBuilder.build();
    }

    private KERConfig() {
        // static holder only
    }

    private static String key(String path) {
        return KER.MOD_ID + ".configuration." + path;
    }

    // ── Config sections ───────────────────────────────────────────────

    /**
     * {@code machine} block — machine enable toggles and energy multiplier.
     * Matches origin/1.21 {@code ConfigHolder.MachineConfigs}.
     */
    public static final class MachineConfig {

        public final ModConfigSpec.DoubleValue energyMultiplier;
        public final ModConfigSpec.DoubleValue generationMultiplier;
        public final ModConfigSpec.DoubleValue baseEnergyCapacityMultiplier;
        public final ModConfigSpec.BooleanValue enableSmelter;
        public final ModConfigSpec.BooleanValue enablePulverizer;
        public final ModConfigSpec.BooleanValue enableCompressor;
        public final ModConfigSpec.BooleanValue enableRefiner;
        public final ModConfigSpec.BooleanValue enableInductionFurnace;
        public final ModConfigSpec.BooleanValue enablePsionicant;
        public final ModConfigSpec.BooleanValue enableBeacon;
        public final ModConfigSpec.BooleanValue enableMobRipper;
        public final ModConfigSpec.BooleanValue enableQuarry;
        public final ModConfigSpec.BooleanValue enableEnchantmentFlusher;
        public final ModConfigSpec.BooleanValue enableCondenser;
        public final ModConfigSpec.BooleanValue enableFarmManager;

        MachineConfig(ModConfigSpec.Builder builder) {
            builder.push("machine")
                    .comment("Machine-related configuration options")
                    .translation(key("machine"));

            energyMultiplier = builder
                    .comment("Global FE/t consumption multiplier for consuming machines; engines and energy cells are not scaled")
                    .translation(key("machine.energyMultiplier"))
                    .defineInRange("energyMultiplier", 1.0, 0.01, 100.0);

            generationMultiplier = builder
                    .comment("Global FE output multiplier for engines; scales both output FE/t and total energy per fuel; energy cells are not scaled")
                    .translation(key("machine.generationMultiplier"))
                    .defineInRange("generationMultiplier", 1.0, 0.01, 100.0);

            baseEnergyCapacityMultiplier = builder
                    .comment("Global multiplier applied to machine base energy capacity and derived charge/discharge limits; 1.0 keeps existing capacities unchanged")
                    .translation(key("machine.baseEnergyCapacityMultiplier"))
                    .defineInRange("baseEnergyCapacityMultiplier", 1.0, 0.01, 100.0);

            enableSmelter = builder
                    .comment("Enable the Smelter machine")
                    .translation(key("machine.enableSmelter"))
                    .define("enableSmelter", true);

            enablePulverizer = builder
                    .comment("Enable the Pulverizer machine")
                    .translation(key("machine.enablePulverizer"))
                    .define("enablePulverizer", true);

            enableCompressor = builder
                    .comment("Enable the Compressor machine")
                    .translation(key("machine.enableCompressor"))
                    .define("enableCompressor", true);

            enableRefiner = builder
                    .comment("Enable the Refiner machine")
                    .translation(key("machine.enableRefiner"))
                    .define("enableRefiner", true);

            enableInductionFurnace = builder
                    .comment("Enable the Induction Furnace machine")
                    .translation(key("machine.enableInductionFurnace"))
                    .define("enableInductionFurnace", true);

            enablePsionicant = builder
                    .comment("Enable the Psionicant machine")
                    .translation(key("machine.enablePsionicant"))
                    .define("enablePsionicant", true);

            enableBeacon = builder
                    .comment("Enable the Beacon machine")
                    .translation(key("machine.enableBeacon"))
                    .define("enableBeacon", true);

            enableMobRipper = builder
                    .comment("Enable the Mob Ripper machine")
                    .translation(key("machine.enableMobRipper"))
                    .define("enableMobRipper", true);

            enableQuarry = builder
                    .comment("Enable the Quarry machine")
                    .translation(key("machine.enableQuarry"))
                    .define("enableQuarry", true);

            enableEnchantmentFlusher = builder
                    .comment("Enable the Enchantment Flusher machine")
                    .translation(key("machine.enableEnchantmentFlusher"))
                    .define("enableEnchantmentFlusher", true);

            enableCondenser = builder
                    .comment("Enable the Condenser machine")
                    .translation(key("machine.enableCondenser"))
                    .define("enableCondenser", true);

            enableFarmManager = builder
                    .comment("Enable the Farm Manager machine")
                    .translation(key("machine.enableFarmManager"))
                    .define("enableFarmManager", true);

            builder.pop();
        }

        public double energyMultiplier() {
            return energyMultiplier.get();
        }

        public double generationMultiplier() {
            return generationMultiplier.get();
        }

        public double baseEnergyCapacityMultiplier() {
            return baseEnergyCapacityMultiplier.get();
        }

        public boolean enableSmelter() {
            return enableSmelter.get();
        }

        public boolean enablePulverizer() {
            return enablePulverizer.get();
        }

        public boolean enableCompressor() {
            return enableCompressor.get();
        }

        public boolean enableRefiner() {
            return enableRefiner.get();
        }

        public boolean enableInductionFurnace() {
            return enableInductionFurnace.get();
        }

        public boolean enablePsionicant() {
            return enablePsionicant.get();
        }

        public boolean enableBeacon() {
            return enableBeacon.get();
        }

        public boolean enableMobRipper() {
            return enableMobRipper.get();
        }

        public boolean enableQuarry() {
            return enableQuarry.get();
        }

        public boolean enableEnchantmentFlusher() {
            return enableEnchantmentFlusher.get();
        }

        public boolean enableCondenser() {
            return enableCondenser.get();
        }

        public boolean enableFarmManager() {
            return enableFarmManager.get();
        }
    }

    /**
     * {@code energyUnit} block — Energy Unit item power stats.
     * Matches origin/1.21 {@code ConfigHolder.EnergyUnitConfigs}.
     */
    public static final class EnergyUnitConfig {

        public final ModConfigSpec.IntValue maxEnergy;
        public final ModConfigSpec.IntValue chargeRate;
        public final ModConfigSpec.IntValue inputRate;
        public final ModConfigSpec.IntValue outputRate;
        public final ModConfigSpec.BooleanValue chargingDefault;

        EnergyUnitConfig(ModConfigSpec.Builder builder) {
            builder.push("energyUnit")
                    .comment("Energy Unit item configuration")
                    .translation(key("energyUnit"));

            maxEnergy = builder
                    .comment("Maximum energy storage of the Energy Unit")
                    .translation(key("energyUnit.maxEnergy"))
                    .defineInRange("maxEnergy", 400_000, 1000, 100_000_000);

            chargeRate = builder
                    .comment("Energy Unit charge rate (FE/t)")
                    .translation(key("energyUnit.chargeRate"))
                    .defineInRange("chargeRate", 2_000, 1, 100_000);

            inputRate = builder
                    .comment("Energy Unit input rate (FE/t)")
                    .translation(key("energyUnit.inputRate"))
                    .defineInRange("inputRate", 2_000, 1, 100_000);

            outputRate = builder
                    .comment("Energy Unit output rate (FE/t)")
                    .translation(key("energyUnit.outputRate"))
                    .defineInRange("outputRate", 2_000, 1, 100_000);

            chargingDefault = builder
                    .comment("Default charging mode for new Energy Units")
                    .translation(key("energyUnit.chargingDefault"))
                    .define("chargingDefault", false);

            builder.pop();
        }

        public int maxEnergy() {
            return maxEnergy.get();
        }

        public int chargeRate() {
            return chargeRate.get();
        }

        public int inputRate() {
            return inputRate.get();
        }

        public int outputRate() {
            return outputRate.get();
        }

        public boolean chargingDefault() {
            return chargingDefault.get();
        }
    }

    /**
     * {@code farm} block — Farm Manager crop configuration.
     * Matches origin/1.21 {@code ConfigHolder.FarmConfigs}.
     */
    public static final class FarmConfig {

        public final ModConfigSpec.ConfigValue<List<? extends String>> bushCrops;

        FarmConfig(ModConfigSpec.Builder builder) {
            builder.push("farm")
                    .comment("Farm Manager crop configuration")
                    .translation(key("farm"));

            bushCrops = builder
                    .comment("List of bush crop block IDs that the Farm Manager can harvest")
                    .translation(key("farm.bushCrops"))
                    .defineListAllowEmpty("bushCrops",
                            List.of("minecraft:sweet_berry_bush"),
                            () -> "minecraft:sweet_berry_bush",
                            o -> o instanceof String);

            builder.pop();
        }

        public List<String> bushCrops() {
            return bushCrops.get().stream()
                    .map(String::valueOf)
                    .toList();
        }
    }

    /**
     * {@code client} block — Client-side HUD toggles.
     * Matches origin/1.21 {@code ConfigHolder.ClientConfigs}.
     */
    public static final class ClientConfig {

        public final ModConfigSpec.BooleanValue showMachineHUD;
        public final ModConfigSpec.BooleanValue showCableHUD;
        public final ModConfigSpec.BooleanValue panelAnimationEnabled;
        public final ModConfigSpec.IntValue panelAnimationSpeed;
        public final ModConfigSpec.IntValue upgradePanelAnimationSpeed;

        ClientConfig(ModConfigSpec.Builder builder) {
            builder.push("client")
                    .comment("Client-side HUD configuration")
                    .translation(key("client"));

            showMachineHUD = builder
                    .comment("Show machine HUD overlay")
                    .translation(key("client.showMachineHUD"))
                    .define("showMachineHUD", true);

            showCableHUD = builder
                    .comment("Show cable HUD overlay")
                    .translation(key("client.showCableHUD"))
                    .define("showCableHUD", true);

            builder.pop();

            // 展开面板动画：统一速度与升级面板独立覆盖，均以 px/tick 计。
            builder.push("panelAnimation")
                    .comment("Expandable panel animation")
                    .translation(key("panelAnimation"));

            panelAnimationEnabled = builder
                    .comment("Enable expand/collapse animation for config & upgrade panels. False = instant toggle")
                    .translation(key("panelAnimation.enabled"))
                    .define("enabled", true);
            panelAnimationSpeed = builder
                    .comment("Common panel expand speed (px per tick). Higher = faster. Applies when per-panel override is 0")
                    .translation(key("panelAnimation.speed"))
                    .defineInRange("speed", 6, 1, 100);
            upgradePanelAnimationSpeed = builder
                    .comment("Upgrade panel expand speed override (px per tick). 0 = use common speed")
                    .translation(key("panelAnimation.upgradeSpeed"))
                    .defineInRange("upgradeSpeed", 0, 0, 100);

            builder.pop();
        }

        public boolean showMachineHUD() {
            return showMachineHUD.get();
        }

        public boolean showCableHUD() {
            return showCableHUD.get();
        }

        /** 升级面板独立速度为 0 时回退统一速度；动画关闭时返回 Integer.MAX_VALUE（单 tick 直达目标宽）。 */
        public int panelAnimationSpeed(String panel) {
            if (!panelAnimationEnabled.get()) {
                return Integer.MAX_VALUE;
            }
            if ("upgrade".equals(panel) && upgradePanelAnimationSpeed.get() > 0) {
                return upgradePanelAnimationSpeed.get();
            }
            return panelAnimationSpeed.get();
        }

        private static String key(String path) {
            return KER.MOD_ID + ".configuration." + path;
        }
    }

    /**
     * 邻居兼容层开关（1.21.1 {@code KERConfig.CompatConfig} 移植）。
     * 按来源模组关闭：列出的来源其 compat 配方在加载期整体消失，JEI 也不会显示。
     * <p>
     * {@code providerPriority} 是同一材料被多个模组提供时的归属顺序，由
     * {@code kenergyengineering:provider_priority} 条件在加载期求值。
     */
    public static final class CompatConfig {

        /**
         * 可关闭的兼容来源，与 {@code KERCompatGen} 的表行一一对应。
         * 不在表内的 id 会被 validator 拒绝，{@code KERCompatGen} 生成表行时也拿它做断言。
         */
        public static final List<String> KNOWN_SOURCES = List.of(
                "enderio", "enderio_evolution", "mekanism", "immersiveengineering",
                "alltheores", "allthemodium", "neoecoae", "ae2", "ae2cs",
                "extendedae", "extendedae_plus", "data_energistics", "industrialforegoing");

        /** 材料归属的默认顺序：本模组优先，其后是自带矿石资产的 ECO，再按「内容更贴近我们 / 更通用」排，原版垫底。 */
        private static final List<String> DEFAULT_PROVIDER_PRIORITY = List.of(
                "kenergyengineering", "neoecoae", "enderio_evolution", "enderio", "mekanism",
                "immersiveengineering", "alltheores", "allthemodium", "minecraft");

        public final ModConfigSpec.ConfigValue<List<? extends String>> disabledSources;
        public final ModConfigSpec.ConfigValue<List<? extends String>> providerPriority;

        CompatConfig(ModConfigSpec.Builder builder) {
            builder.push("compat").comment("Neighbour-mod compat recipe toggles")
                    .translation(key("compat"));
            disabledSources = builder
                    .comment("Compat sources to switch off. Empty = all on.",
                            "Valid values: " + String.join(", ", KNOWN_SOURCES) + ".",
                            "A switched-off source loses its compat recipes and stops owning shared",
                            "materials, so the ore chain falls through to the next provider.")
                    .translation(key("compat.disabledSources"))
                    // defineListAllowEmpty 必须提供 newElementSupplier，配置界面才能新增条目。
                    .defineListAllowEmpty("disabledSources", List.of(), () -> "",
                            s -> s instanceof String str && KNOWN_SOURCES.contains(str));
            providerPriority = builder
                    .comment("Which mod owns an item when several mods ship the same material,",
                            "best first. Only consulted where the data ships one variant per provider,",
                            "i.e. the pulverizer ore chain. Candidates missing from this list keep",
                            "their order from the data and lose to anything listed.")
                    .translation(key("compat.providerPriority"))
                    .defineList("providerPriority", DEFAULT_PROVIDER_PRIORITY, () -> "", s -> s instanceof String);
            builder.pop();
        }

        /**
         * 该来源的兼容配方是否启用。表行的 source 可能是 {@code "a,b"} 形式，
         * 任一来源被关闭就整条消失。
         */
        public boolean enabled(String source) {
            var disabled = read(disabledSources, () -> List.<String>of());
            for (String s : source.split(",")) {
                if (disabled.contains(s)) return false;
            }
            return true;
        }

        /**
         * 从 candidates 里按 {@code providerPriority} 挑第一个已加载的模组，决定这一份内容归属谁。
         * 不在列表里的候选排在末尾并保持数据里的顺序；一个都没加载时返回 {@code null}。
         */
        public String firstProvider(List<String> candidates) {
            var order = read(providerPriority, () -> DEFAULT_PROVIDER_PRIORITY);
            List<String> sorted = new ArrayList<>(candidates);
            sorted.sort(Comparator.comparingInt(mod -> providerRank(order, mod)));
            for (var mod : sorted) {
                // 关掉的来源不贡献 compat 配方，也不参与共享材料归属，两个开关语义一致
                if (enabled(mod) && ModList.get().isLoaded(mod)) return mod;
            }
            return null;
        }

        private static int providerRank(List<? extends String> order, String mod) {
            int index = order.indexOf(mod);
            return index < 0 ? Integer.MAX_VALUE : index;
        }

        /**
         * 配方条件在数据包加载期求值，早于配置求值的场景不能让 {@code get()} 抛
         * "Cannot get config value before config is loaded" 把整批配方带走，因此未加载时退到默认值。
         */
        private static <T> T read(ModConfigSpec.ConfigValue<T> value, Supplier<T> fallback) {
            return COMMON_SPEC.isLoaded() ? value.get() : fallback.get();
        }

        private static String key(String path) {
            return KER.MOD_ID + ".configuration." + path;
        }
    }
}
