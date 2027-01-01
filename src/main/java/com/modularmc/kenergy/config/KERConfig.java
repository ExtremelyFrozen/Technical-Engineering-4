package com.modularmc.kenergy.config;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.integration.almostunified.AlmostUnifiedCompat;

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
        /** 统一机器禁用列表：值可以是机器类型 id 或旧方块 id（如 kenergyengineering:machine_pulverizer）。 */
        public final ModConfigSpec.ConfigValue<List<? extends String>> disabledMachines;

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

            disabledMachines = builder
                    .comment("Machine type ids disabled globally. Either the machine id or its block id is accepted.",
                            "Example: kenergyengineering:machine_pulverizer or kenergyengineering:pulverizer.")
                    .translation(key("machine.disabledMachines"))
                    .defineListAllowEmpty("disabledMachines", List.of(), () -> "",
                            s -> s instanceof String str && str.contains(":"));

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

        public List<String> disabledMachines() {
            return disabledMachines.get().stream().map(String::valueOf).toList();
        }

        public boolean isMachineDisabled(String machineId) {
            var disabled = disabledMachines();
            return disabled.contains(machineId);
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
     * {@code kenergyengineering:provider_priority} 条件在加载期求值；安装了 Almost Unified
     * 且 {@code preferAlmostUnified} 开启时优先跟随其目标物品，未命中再退回此列表。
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
        public final ModConfigSpec.BooleanValue preferAlmostUnified;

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
                            s -> s instanceof String str && !str.isBlank());
            providerPriority = builder
                    .comment("Which mod owns an item when several mods ship the same material,",
                            "best first. Consulted when Almost Unified is absent, its target is not",
                            "one of our candidates, or compat.preferAlmostUnified is off. Candidates",
                            "missing from this list keep their order from the data and lose to anything listed.")
                    .translation(key("compat.providerPriority"))
                    .defineList("providerPriority", DEFAULT_PROVIDER_PRIORITY, () -> "", s -> s instanceof String);
            preferAlmostUnified = builder
                    .comment("When Almost Unified is installed, follow its chosen target item for shared",
                            "materials instead of compat.providerPriority. Set false to keep using the",
                            "built-in priority list. Unification tags without a target in our candidate",
                            "group, and a switched-off source, still fall back to compat.providerPriority.")
                    .translation(key("compat.preferAlmostUnified"))
                    .define("preferAlmostUnified", true);
            builder.pop();
        }

        /**
         * 该来源的兼容配方是否启用。表行的 source 可能是 {@code "a,b"} 形式，
         * 任一来源被关闭就整条消失。
         */
        public boolean enabled(String source) {
            var disabled = read(disabledSources, () -> List.<String>of());
            for (String s : source.split(",")) {
                String trimmed = s.trim();
                if (disabled.contains(trimmed)) return false;
                if (!com.modularmc.kenergy.api.data.CompatSources.isEnabled(trimmed)) return false;
            }
            return true;
        }

        /**
         * 选出一个候选组的唯一赢家：Almost Unified 在场且开启偏好时先跟随其
         * {@code getVariantItemTarget}，目标不属于候选组、来源被关闭或运行期未就绪时退回内置顺序。
         */
        public String resolveProvider(List<String> candidates, List<String> outputs) {
            if (read(preferAlmostUnified, () -> true)) {
                String preferred = AlmostUnifiedCompat.preferredProvider(candidates, outputs);
                if (preferred != null && candidates.contains(preferred) && enabled(preferred)
                        && ModList.get().isLoaded(preferred)) {
                    return preferred;
                }
            }
            return firstProvider(candidates);
        }

        /**
         * 从 candidates 里按 {@code providerPriority} 挑第一个已加载的模组，决定这一份内容归属谁。
         * 不在列表里的候选排在末尾并保持数据里的顺序；一个都没加载时返回 {@code null}。
         */
        public String firstProvider(List<String> candidates) {
            var order = read(providerPriority, () -> DEFAULT_PROVIDER_PRIORITY);
            boolean configCustomized = !order.equals(DEFAULT_PROVIDER_PRIORITY);
            List<String> sorted = new ArrayList<>(candidates);
            sorted.sort(Comparator.comparingInt((String mod) -> {
                if (configCustomized) {
                    int index = order.indexOf(mod);
                    if (index >= 0) return index;
                }
                return com.modularmc.kenergy.api.data.CompatSources.priorityOf(mod, 1000);
            }).thenComparingInt(mod -> {
                int index = order.indexOf(mod);
                return index < 0 ? Integer.MAX_VALUE : index;
            }));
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
