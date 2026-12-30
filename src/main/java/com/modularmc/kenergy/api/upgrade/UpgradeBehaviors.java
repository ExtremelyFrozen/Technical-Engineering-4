package com.modularmc.kenergy.api.upgrade;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.blockentity.IUpgradableMachine;
import com.modularmc.kenergy.common.item.upgrades.UpgradeConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.google.gson.JsonObject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 升级特殊行为注册表。内置特殊卡与附属模组行为共用同一套 id 与结算入口。
 */
public final class UpgradeBehaviors {

    public static final String PHOTOSYN = "photosyn";
    public static final String UNLIMITED_ENERGY_TRANSFER = "unlimited_energy_transfer";
    public static final String RECIPE_MODE = "recipe_mode";
    public static final String RANGE_CAP_MULTIPLIER = "range_cap_multiplier";
    public static final String BYPRODUCT_PRESS = "byproduct_press";
    public static final String BYPRODUCT_FILTER = "byproduct_filter";
    public static final String QUARRY_ICE = "quarry_ice";
    public static final String QUARRY_MAGMA = "quarry_magma";
    public static final String QUARRY_MINERAL = "quarry_mineral";
    public static final String FARM_ODD_GROWTH = "farm_odd_growth";
    public static final String FARM_RESEED = "farm_reseed";
    public static final String POTION_AMPLIFIER = "potion_amplifier";
    public static final String KNOWLEDGE = "knowledge";

    private static final Map<ResourceLocation, UpgradeBehaviorHandler> REGISTRY = new ConcurrentHashMap<>();

    static {
        registerBuiltins();
    }

    private UpgradeBehaviors() {}

    /**
     * 注册行为类型。重复注册同一 id 视为错误，避免模组间静默覆盖。
     */
    public static void register(ResourceLocation id, UpgradeBehaviorHandler handler) {
        if (id == null) throw new IllegalArgumentException("Upgrade behavior id must not be null");
        if (handler == null) throw new IllegalArgumentException("Upgrade behavior handler must not be null");
        UpgradeBehaviorHandler previous = REGISTRY.putIfAbsent(id, handler);
        if (previous != null) {
            throw new IllegalArgumentException("Duplicate upgrade behavior id: " + id);
        }
    }

    public static void register(String path, UpgradeBehaviorHandler handler) {
        register(KER.id(path), handler);
    }

    public static UpgradeBehaviorHandler get(ResourceLocation id) {
        return REGISTRY.get(id);
    }

    public static UpgradeBehaviorHandler require(ResourceLocation id) {
        UpgradeBehaviorHandler handler = REGISTRY.get(id);
        if (handler == null) {
            throw new IllegalArgumentException("Unknown upgrade behavior: " + id);
        }
        return handler;
    }

    public static boolean isRegistered(ResourceLocation id) {
        return REGISTRY.containsKey(id);
    }

    public static Map<ResourceLocation, UpgradeBehaviorHandler> all() {
        return Map.copyOf(REGISTRY);
    }

    private static void registerBuiltins() {
        register(PHOTOSYN, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                readInt(params, "fe", UpgradeConstants.SYN_PHOTOSYN_FE);
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {
                machine.applyPhotosyn();
            }

            @Override
            public void appendTooltip(JsonObject params, Consumer<Component> lines) {
                int fe = readInt(params, "fe", UpgradeConstants.SYN_PHOTOSYN_FE);
                lines.accept(Component.translatable(KER.MOD_ID + ".upgrade_tip.photosyn.fe",
                        (fe >= 0 ? "+" : "") + fe).withStyle(ChatFormatting.GOLD));
            }
        });
        register(UNLIMITED_ENERGY_TRANSFER, new UpgradeBehaviorHandler() {

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {
                machine.setUnlimitedEnergyTransfer(true);
            }
        });
        register(RECIPE_MODE, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                int mode = readInt(params, "mode", -1);
                if (mode < 1 || mode > 2) {
                    throw new IllegalArgumentException("recipe_mode.mode must be 1 (blasting) or 2 (smoking), got " + mode);
                }
            }

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.isType("FURNACE");
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {
                machine.setRecipeMode(readInt(params, "mode", 1));
            }
        });
        register(RANGE_CAP_MULTIPLIER, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                int factor = readInt(params, "multiplier", UpgradeConstants.RG_CAP_MULTIPLIER);
                if (factor <= 0) {
                    throw new IllegalArgumentException("range_cap_multiplier.multiplier must be > 0, got " + factor);
                }
            }

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.supportsRangeAdjust();
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {
                int factor = readInt(params, "multiplier", UpgradeConstants.RG_CAP_MULTIPLIER);
                if (machine.supportsRangeAdjust()) {
                    machine.applyAdjustRangeCapMultiplier(factor);
                }
            }

            @Override
            public void appendTooltip(JsonObject params, Consumer<Component> lines) {
                int factor = readInt(params, "multiplier", UpgradeConstants.RG_CAP_MULTIPLIER);
                lines.accept(Component.translatable(KER.MOD_ID + ".upgrade_tip.range.mult", factor)
                        .withStyle(ChatFormatting.GOLD));
            }
        });
        register(BYPRODUCT_PRESS, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                requirePositiveDouble(params, "chance", UpgradeConstants.BYPRODUCT_PRESS_CHANCE);
                requirePositiveInt(params, "count", UpgradeConstants.BYPRODUCT_PRESS_COUNT);
            }

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.supportsByproductTuning();
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}
        });
        register(BYPRODUCT_FILTER, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                requirePositiveDouble(params, "chance", UpgradeConstants.BYPRODUCT_FILTER_CHANCE);
            }

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.supportsByproductTuning();
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}
        });
        register(QUARRY_ICE, quarryBehavior());
        register(QUARRY_MAGMA, quarryBehavior());
        register(QUARRY_MINERAL, quarryBehavior());
        register(FARM_ODD_GROWTH, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                requirePositiveInt(params, "targets", UpgradeConstants.FARM_GROW_TARGETS);
                requirePositiveInt(params, "age_steps", UpgradeConstants.FARM_GROW_AGE_STEPS);
            }

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.supportsHarvestSpecialization();
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}
        });
        register(FARM_RESEED, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                requirePositiveDouble(params, "chance", UpgradeConstants.FARM_RESEED_CHANCE);
            }

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.supportsHarvestSpecialization();
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}
        });
        register(POTION_AMPLIFIER, new UpgradeBehaviorHandler() {

            @Override
            public void validate(JsonObject params) {
                readInt(params, "amplifier", UpgradeConstants.POTION_AMPLIFIER);
            }

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.isType("BEACON");
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}

            @Override
            public void appendTooltip(JsonObject params, Consumer<Component> lines) {
                int amplifier = readInt(params, "amplifier", UpgradeConstants.POTION_AMPLIFIER);
                lines.accept(Component.translatable(KER.MOD_ID + ".upgrade_tip.potion.amplifier",
                        (amplifier >= 0 ? "+" : "") + amplifier).withStyle(ChatFormatting.GOLD));
            }
        });
        register(KNOWLEDGE, new UpgradeBehaviorHandler() {

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.isType("FURNACE");
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}
        });
    }

    private static UpgradeBehaviorHandler quarryBehavior() {
        return new UpgradeBehaviorHandler() {

            @Override
            public boolean canApply(IUpgradableMachine machine, JsonObject params) {
                return machine.isType("QUARRY");
            }

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}
        };
    }

    private static UpgradeBehaviorHandler noopBehavior() {
        return new UpgradeBehaviorHandler() {

            @Override
            public void apply(IUpgradableMachine machine, JsonObject params) {}
        };
    }

    public static int readInt(JsonObject params, String key, int fallback) {
        if (params == null || !params.has(key) || params.get(key).isJsonNull()) {
            return fallback;
        }
        if (!params.get(key).isJsonPrimitive() || !params.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Behavior param '" + key + "' must be an integer");
        }
        return params.get(key).getAsInt();
    }

    public static double readDouble(JsonObject params, String key, double fallback) {
        if (params == null || !params.has(key) || params.get(key).isJsonNull()) {
            return fallback;
        }
        if (!params.get(key).isJsonPrimitive() || !params.get(key).getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Behavior param '" + key + "' must be a number");
        }
        double value = params.get(key).getAsDouble();
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Behavior param '" + key + "' must be finite");
        }
        return value;
    }

    private static void requirePositiveDouble(JsonObject params, String key, double fallback) {
        double value = readDouble(params, key, fallback);
        if (value <= 0) {
            throw new IllegalArgumentException("Behavior param '" + key + "' must be > 0, got " + value);
        }
    }

    private static void requirePositiveInt(JsonObject params, String key, int fallback) {
        int value = readInt(params, key, fallback);
        if (value <= 0) {
            throw new IllegalArgumentException("Behavior param '" + key + "' must be > 0, got " + value);
        }
    }
}
