package com.modularmc.kenergy.api.machine;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.KERDataMaps;
import com.modularmc.kenergy.api.data.MachineAvailability;
import com.modularmc.kenergy.api.option.MachineType;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 机器类型注册表。内置机器在静态初始化时按同一套定义登记，附属模组可调用
 * {@link #register(MachineDefinition)} 注册自己的机器；KER 的配置禁用、创造栏、
 * 配方过滤与 XEI 可用性判定都从这里取机器身份。
 */
public final class KERMachines {

    private static final Map<ResourceLocation, MachineDefinition> BY_ID = new LinkedHashMap<>();
    private static final Map<ResourceLocation, MachineDefinition> BY_BLOCK = new LinkedHashMap<>();
    private static final Map<String, MachineDefinition> BY_LEGACY_NAME = new LinkedHashMap<>();

    static {
        registerBuiltins();
    }

    private KERMachines() {}

    public static synchronized MachineDefinition register(MachineDefinition definition) {
        if (definition == null) {
            throw new IllegalArgumentException("MachineDefinition must not be null");
        }
        if (BY_ID.containsKey(definition.id())) {
            throw new IllegalArgumentException("Duplicate machine type id: " + definition.id());
        }
        if (definition.blockId() != null && BY_BLOCK.containsKey(definition.blockId())) {
            throw new IllegalArgumentException("Block already registered as a machine: " + definition.blockId());
        }
        BY_ID.put(definition.id(), definition);
        if (definition.blockId() != null) {
            BY_BLOCK.put(definition.blockId(), definition);
        }
        if (!definition.legacyName().isBlank()) {
            BY_LEGACY_NAME.put(definition.legacyName().toUpperCase(Locale.ROOT), definition);
        }
        return definition;
    }

    public static MachineDefinition register(ResourceLocation id, String legacyName, int legacyType, String category,
                                             int minInputs, int maxInputs, int minOutputs, int maxOutputs,
                                             String translationKey, ResourceLocation creativeSection, ResourceLocation blockId) {
        return register(new MachineDefinition(id, legacyName, legacyType, category,
                minInputs, maxInputs, minOutputs, maxOutputs, translationKey, creativeSection, blockId, false));
    }

    public static MachineDefinition byId(ResourceLocation id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static boolean isKnownId(ResourceLocation id) {
        return id != null && BY_ID.containsKey(id);
    }

    public static boolean isLegacyTypeName(String name) {
        if (name == null) return false;
        String normalized = name.toUpperCase(Locale.ROOT);
        return BY_LEGACY_NAME.containsKey(normalized) || normalized.equals("GENERATOR") || normalized.equals("MACHINE_PROCESS") || normalized.equals("MACHINE_EFFECT") || normalized.equals("MACHINE_RADIUSED");
    }

    public static MachineDefinition byLegacyName(String name) {
        if (name == null) return null;
        return BY_LEGACY_NAME.get(name.toUpperCase(Locale.ROOT));
    }

    public static MachineDefinition byLegacyType(int legacyType) {
        for (MachineDefinition def : BY_ID.values()) {
            if (def.legacyType() == legacyType && legacyType >= 0) return def;
        }
        return null;
    }

    public static MachineDefinition byBlock(Block block) {
        if (block == null) return null;
        return byBlockId(BuiltInRegistries.BLOCK.getKey(block));
    }

    public static MachineDefinition byBlockId(ResourceLocation blockId) {
        return blockId == null ? null : BY_BLOCK.get(blockId);
    }

    public static MachineDefinition byState(BlockState state) {
        return state == null ? null : byBlock(state.getBlock());
    }

    public static Collection<MachineDefinition> all() {
        return List.copyOf(BY_ID.values());
    }

    public static boolean isAddonBlock(Block block) {
        MachineDefinition def = byBlock(block);
        return def != null && !def.builtIn();
    }

    /** 机器类型 id、旧式类别短名或 {@code #block_tag} 是否命中该方块。 */
    public static boolean matchesRef(BlockState state, String ref) {
        if (state == null || ref == null || ref.isBlank()) return false;
        if (ref.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(ref.substring(1));
            if (tagId == null) return false;
            return state.is(TagKey.create(Registries.BLOCK, tagId));
        }
        MachineDefinition def = byState(state);
        if (def == null) return false;
        if (ref.equals(def.id().toString())) return true;
        if (ref.equalsIgnoreCase(def.legacyName())) return true;
        if (ref.equalsIgnoreCase(def.category())) return true;
        // 旧版类别短名（MACHINE_PROCESS / MACHINE_EFFECT / MACHINE_RADIUSED / GENERATOR）
        String legacyCategory = switch (def.legacyType()) {
            case MachineType.GENERATOR, MachineType.ENGINE_SOLAR, MachineType.ENGINE_EXTRACTION, MachineType.ENGINE_METAL, MachineType.ENGINE_BIOMASS -> "GENERATOR";
            case MachineType.MACHINE_EFFECT, MachineType.BEACON, MachineType.MOB_RIPPER, MachineType.FARM, MachineType.BLOCK_BREAKER, MachineType.BLOCK_FORMER -> "MACHINE_EFFECT";
            case MachineType.MACHINE_RADIUSED, MachineType.QUARRY -> "MACHINE_RADIUSED";
            default -> "MACHINE_PROCESS";
        };
        return ref.equalsIgnoreCase(legacyCategory);
    }

    /**
     * 统一启停判定：配置 {@code machine.disabledMachines} 与数据包
     * {@code machine_tuning.enabled} 任一关闭都视为禁用。
     */
    public static boolean isMachineEnabled(MachineDefinition definition) {
        if (definition == null) return false;
        if (definition.blockId() != null) {
            Block block = BuiltInRegistries.BLOCK.get(definition.blockId());
            if (block != null && block != Blocks.AIR) {
                return MachineAvailability.isEnabled(block);
            }
        }
        return com.modularmc.kenergy.config.ConfigHolder.enableMachine(definition);
    }

    public static MachineMetadata metadataOverride(Block block) {
        if (block == null) return MachineMetadata.EMPTY;
        return BuiltInRegistries.BLOCK.wrapAsHolder(block).getData(KERDataMaps.MACHINE_METADATA) == null ? MachineMetadata.EMPTY : BuiltInRegistries.BLOCK.wrapAsHolder(block).getData(KERDataMaps.MACHINE_METADATA);
    }

    public static String effectiveCategory(Block block) {
        return metadataOverride(block).category().orElseGet(() -> {
            MachineDefinition def = byBlock(block);
            return def == null ? "machine_process" : def.category();
        });
    }

    public static int[] effectiveSchemaBounds(Block block) {
        MachineDefinition def = byBlock(block);
        int minIn = def == null ? 1 : def.minInputs();
        int maxIn = def == null ? 1 : def.maxInputs();
        int minOut = def == null ? 1 : def.minOutputs();
        int maxOut = def == null ? 1 : def.maxOutputs();
        MachineMetadata meta = metadataOverride(block);
        if (meta.minInputs().isPresent()) minIn = meta.minInputs().get();
        if (meta.maxInputs().isPresent()) maxIn = meta.maxInputs().get();
        if (meta.minOutputs().isPresent()) minOut = meta.minOutputs().get();
        if (meta.maxOutputs().isPresent()) maxOut = meta.maxOutputs().get();
        if (minIn > maxIn || minOut > maxOut) {
            throw new IllegalArgumentException("Invalid machine_metadata schema bounds for " + block);
        }
        return new int[] { minIn, maxIn, minOut, maxOut };
    }

    public static String effectiveDisplayName(Block block) {
        return metadataOverride(block).displayName().orElseGet(() -> {
            MachineDefinition def = byBlock(block);
            return def == null ? "" : def.translationKey();
        });
    }

    public static ResourceLocation effectiveCreativeSection(Block block) {
        return metadataOverride(block).creativeSection().orElseGet(() -> {
            MachineDefinition def = byBlock(block);
            return def == null ? KER.id("machines") : def.creativeSection();
        });
    }

    private static void registerBuiltins() {
        ResourceLocation machinesSection = KER.id("machines");
        reg("machine_smelter", "FURNACE", MachineType.FURNACE, "machine_process", 1, 1, 1, 1, "block.kenergyengineering.machine_smelter", machinesSection);
        reg("machine_pulverizer", "PULVERIZER", MachineType.PULVERIZER, "machine_process", 1, 1, 1, 4, "block.kenergyengineering.machine_pulverizer", machinesSection);
        reg("machine_compressor", "COMPRESSOR", MachineType.COMPRESSOR, "machine_process", 2, 2, 1, 1, "block.kenergyengineering.machine_compressor", machinesSection);
        reg("machine_refiner", "REFINER", MachineType.REFINER, "machine_process", 1, 2, 1, 2, "block.kenergyengineering.machine_refiner", machinesSection);
        reg("machine_induction_furnace", "INDUCTION_FURNACE", MachineType.INDUCTION_FURNACE, "machine_process", 1, 3, 1, 1, "block.kenergyengineering.machine_induction_furnace", machinesSection);
        reg("machine_psionicant", "PSIONICANT", MachineType.PSIONICANT, "machine_process", 2, 2, 1, 1, "block.kenergyengineering.machine_psionicant", machinesSection);
        reg("machine_matter_condenser", "MATTER_CONDENSER", MachineType.MATTER_CONDENSER, "machine_process", 1, 1, 1, 1, "block.kenergyengineering.machine_matter_condenser", machinesSection);
        reg("machine_enchantment_flusher", "ENCHANTMENT_FLUSHER", MachineType.ENCHANTMENT_FLUSHER, "machine_process", 1, 1, 1, 1, "block.kenergyengineering.machine_enchantment_flusher", machinesSection);
        reg("machine_beacon_simulator", "BEACON", MachineType.BEACON, "machine_effect", 1, 1, 0, 0, "block.kenergyengineering.machine_beacon_simulator", machinesSection);
        reg("machine_mob_ripper", "MOB_RIPPER", MachineType.MOB_RIPPER, "machine_effect", 1, 1, 1, 3, "block.kenergyengineering.machine_mob_ripper", machinesSection);
        reg("machine_quarry", "QUARRY", MachineType.QUARRY, "machine_radiused", 0, 0, 1, 1, "block.kenergyengineering.machine_quarry", machinesSection);
        reg("machine_farm_manager", "FARM", MachineType.FARM, "machine_effect", 1, 1, 1, 3, "block.kenergyengineering.machine_farm_manager", machinesSection);
        reg("machine_block_breaker", "BLOCK_BREAKER", MachineType.BLOCK_BREAKER, "machine_radiused", 1, 1, 1, 4, "block.kenergyengineering.machine_block_breaker", machinesSection);
        reg("machine_block_former", "BLOCK_FORMER", MachineType.BLOCK_FORMER, "machine_radiused", 2, 2, 1, 1, "block.kenergyengineering.machine_block_former", machinesSection);
        reg("machine_cooler", "COOLER", MachineType.COOLER, "machine_process", 1, 1, 1, 1, "block.kenergyengineering.machine_cooler", machinesSection);
        reg("engine_solar", "ENGINE_SOLAR", MachineType.ENGINE_SOLAR, "generator", 0, 0, 0, 0, "block.kenergyengineering.engine_solar", machinesSection);
        reg("engine_extraction", "ENGINE_EXTRACTION", MachineType.ENGINE_EXTRACTION, "generator", 1, 1, 0, 0, "block.kenergyengineering.engine_extraction", machinesSection);
        reg("engine_metal", "ENGINE_METAL", MachineType.ENGINE_METAL, "generator", 1, 1, 0, 0, "block.kenergyengineering.engine_metal", machinesSection);
        reg("engine_biomass", "ENGINE_BIOMASS", MachineType.ENGINE_BIOMASS, "generator", 1, 1, 0, 0, "block.kenergyengineering.engine_biomass", machinesSection);
        reg("energy_cell", "CELL", MachineType.CELL, "machine_effect", 0, 0, 0, 0, "block.kenergyengineering.energy_cell", machinesSection);
        reg("creative_energy_cell", "CREATIVE_CELL", MachineType.CREATIVE_CELL, "machine_effect", 0, 0, 0, 0, "block.kenergyengineering.creative_energy_cell", machinesSection);
    }

    private static void reg(String blockPath, String legacyName, int legacyType, String category,
                            int minIn, int maxIn, int minOut, int maxOut, String translationKey, ResourceLocation creativeSection) {
        ResourceLocation id = KER.id(blockPath);
        BY_ID.put(id, new MachineDefinition(id, legacyName, legacyType, category, minIn, maxIn,
                minOut, maxOut, translationKey, creativeSection, id, true));
        BY_BLOCK.put(id, BY_ID.get(id));
        BY_LEGACY_NAME.put(legacyName.toUpperCase(Locale.ROOT), BY_ID.get(id));
    }
}
