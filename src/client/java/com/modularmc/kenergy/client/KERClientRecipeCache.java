package com.modularmc.kenergy.client;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.recipe.FormsCombinedRecipe;
import com.modularmc.kenergy.common.data.KERRecipeTypes;
import com.modularmc.kenergy.network.JeiSyncState;

import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 客户端机器配方缓存，通过 NeoForge 的 {@link RecipesUpdatedEvent} 接收服务端同步的配方。
 * <p>
 * 完整性检查通过 {@link RecipeManager#getAllRecipesFor(RecipeType)} 逐类型验证；
 * 任一目标类型尚未收到配方时不接受快照。
 */
public final class KERClientRecipeCache {

    static final JeiSyncState STATE = new JeiSyncState();

    private static final Map<RecipeType<?>, List<FormsCombinedRecipe>> CACHED = new HashMap<>();
    private static final AtomicBoolean initCalled = new AtomicBoolean(false);

    private KERClientRecipeCache() {}

    @SuppressWarnings("unchecked")
    private static final List<RecipeType<? extends FormsCombinedRecipe>> TARGET_TYPES = List.of(
            (RecipeType<? extends FormsCombinedRecipe>) KERRecipeTypes.PULVERIZER_T.get(),
            (RecipeType<? extends FormsCombinedRecipe>) KERRecipeTypes.COMPRESSOR_T.get(),
            (RecipeType<? extends FormsCombinedRecipe>) KERRecipeTypes.REFINER_T.get(),
            (RecipeType<? extends FormsCombinedRecipe>) KERRecipeTypes.INDUCTION_FURNACE_T.get(),
            (RecipeType<? extends FormsCombinedRecipe>) KERRecipeTypes.PSIONICANT_T.get()
    );

    public static void init() {
        if (!initCalled.compareAndSet(false, true)) {
            KER.LOGGER.debug("KERClientRecipeCache.init() called again — skipping");
            return;
        }
        NeoForge.EVENT_BUS.addListener(KERClientRecipeCache::onRecipesUpdated);
        NeoForge.EVENT_BUS.addListener(KERClientRecipeCache::onPlayerLogin);
        NeoForge.EVENT_BUS.addListener(KERClientRecipeCache::onPlayerLogout);
        KER.LOGGER.debug("KERClientRecipeCache initialized");
    }

    // ── Session gate ─────────────────────────────────────────────────

    private static void onPlayerLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        STATE.startSession();
        synchronized (KERClientRecipeCache.class) {
            CACHED.clear();
        }
        com.modularmc.kenergy.api.upgrade.UpgradeDefinitions.clearCache();
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level != null) {
            com.modularmc.kenergy.api.upgrade.UpgradeDefinitions.rebuild(mc.level.registryAccess());
            com.modularmc.kenergy.api.data.CompatSources.rebuild(mc.level.registryAccess());
        }
        KER.LOGGER.debug("KERClientRecipeCache: session started");
    }

    private static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        STATE.endSession();
        synchronized (KERClientRecipeCache.class) {
            CACHED.clear();
        }
        com.modularmc.kenergy.api.upgrade.UpgradeDefinitions.clearCache();
        KER.LOGGER.debug("KERClientRecipeCache: session ended, cache cleared");
    }

    // ── Recipe event handling ────────────────────────────────────────

    private static void onRecipesUpdated(RecipesUpdatedEvent event) {
        if (!STATE.isSessionAccepting()) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level != null) {
            com.modularmc.kenergy.api.upgrade.UpgradeDefinitions.rebuild(mc.level.registryAccess());
            com.modularmc.kenergy.api.data.CompatSources.rebuild(mc.level.registryAccess());
        }

        RecipeManager recipeManager = event.getRecipeManager();
        if (recipeManager == null) return;

        // 逐类型检查完整性。
        for (var type : TARGET_TYPES) {
            var recipes = recipeManager.getAllRecipesFor((RecipeType) type);
            if (recipes == null || recipes.isEmpty()) {
                KER.LOGGER.debug("KERClientRecipeCache: type {} not yet received — not marking snapshot complete", type);
                return;
            }
        }

        Map<RecipeType<?>, List<FormsCombinedRecipe>> newCache = new HashMap<>();
        for (var type : TARGET_TYPES) {
            List<FormsCombinedRecipe> recipes = collectRecipes(recipeManager, type);
            newCache.put(type, Collections.unmodifiableList(recipes));
        }

        synchronized (KERClientRecipeCache.class) {
            CACHED.clear();
            CACHED.putAll(newCache);
        }

        STATE.acceptSnapshot();

        StringBuilder recipeSummary = new StringBuilder();
        for (RecipeType<?> type : TARGET_TYPES) {
            List<FormsCombinedRecipe> recipes = CACHED.getOrDefault(type, List.of());
            recipeSummary.append(type.toString()).append("=").append(recipes.size()).append(" ");
        }
        KER.LOGGER.info("KERClientRecipeCache: snapshot accepted (generation {}), recipes: {}",
                STATE.getGeneration(), recipeSummary.toString().trim());
    }

    // ── Public queries ───────────────────────────────────────────────

    public static List<FormsCombinedRecipe> getMachineRecipes(RecipeType<?> type) {
        synchronized (KERClientRecipeCache.class) {
            return CACHED.getOrDefault(type, List.of());
        }
    }

    public static boolean hasRecipes(RecipeType<?> type) {
        synchronized (KERClientRecipeCache.class) {
            return CACHED.containsKey(type) && !CACHED.get(type).isEmpty();
        }
    }

    public static JeiSyncState getState() {
        return STATE;
    }

    // ── Recipe collection ────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private static <T extends FormsCombinedRecipe> List<FormsCombinedRecipe> collectRecipes(
            RecipeManager recipeManager, RecipeType<? extends FormsCombinedRecipe> targetType) {
        var holders = recipeManager.getAllRecipesFor((RecipeType<T>) targetType);
        if (holders == null || holders.isEmpty()) return List.of();
        List<FormsCombinedRecipe> result = new ArrayList<>();
        for (var holder : holders) {
            result.add(holder.value());
        }
        return result;
    }
}