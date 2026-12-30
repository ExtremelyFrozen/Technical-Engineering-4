// -*- coding: utf-8 -*-
package com.modularmc.ker.client;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.recipe.EngineFuelRecipe;
import com.modularmc.ker.api.recipe.FormsCombinedRecipe;
import com.modularmc.ker.api.recipe.VirtualMiningRecipe;
import com.modularmc.ker.common.blockentity.EngineFuels;
import com.modularmc.ker.common.data.KERRecipeTypes;
import com.modularmc.ker.network.JeiSyncState;

import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client-only cache of KER machine recipes received from the server via
 * NeoForge's {@link RecipesReceivedEvent}.
 * <p>
 * This cache exists only on the client and has no JEI import statements.
 * {@link JeiSyncState} governs session gate, snapshot readiness, and the
 * machine injection guard — see that class for state machine semantics.
 * <p>
 * <b>Session gate:</b> The cache only accepts recipe events when the
 * session is active (between login and logout). Late events after logout
 * are silently rejected.
 * <p>
 * <b>Complete snapshot semantics:</b> The cache only marks a snapshot
 * as complete (via {@link JeiSyncState#acceptSnapshot()}) when a
 * {@link RecipesReceivedEvent} confirms that <em>all five</em> KER
 * target recipe types were received from the server. Partial events
 * or events missing any target type are ignored.
 * <p>
 * Call {@link #init()} during client setup to register game bus listeners.
 * {@link #init()} is idempotent.
 */
public final class KERClientRecipeCache {

    static final JeiSyncState STATE = new JeiSyncState();

    private static final Map<RecipeType<?>, List<FormsCombinedRecipe>> CACHED = new HashMap<>();
    /** 客户端同步到的引擎燃料配方（{@code engine_fuel}），已按「精确物品优先」排好查询顺序。 */
    private static volatile List<EngineFuelRecipe> ENGINE_FUELS = List.of();
    /** 客户端同步到的虚拟采掘配方（{@code virtual_mining}）。 */
    private static volatile List<VirtualMiningRecipe> VIRTUAL_MINING_RECIPES = List.of();
    private static final AtomicBoolean initCalled = new AtomicBoolean(false);

    private KERClientRecipeCache() {}

    private static final List<RecipeType<?>> TARGET_TYPES = List.of(
            KERRecipeTypes.PULVERIZER_T.get(),
            KERRecipeTypes.COMPRESSOR_T.get(),
            KERRecipeTypes.REFINER_T.get(),
            KERRecipeTypes.INDUCTION_FURNACE_T.get(),
            KERRecipeTypes.PSIONICANT_T.get()
    );

    private static final Set<RecipeType<?>> TARGET_TYPE_SET = Set.copyOf(TARGET_TYPES);

    public static void init() {
        if (!initCalled.compareAndSet(false, true)) {
            KER.LOGGER.debug("KERClientRecipeCache.init() called again — skipping");
            return;
        }
        NeoForge.EVENT_BUS.addListener(KERClientRecipeCache::onRecipesReceived);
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
        ENGINE_FUELS = List.of();
        VIRTUAL_MINING_RECIPES = List.of();
        com.modularmc.ker.api.upgrade.UpgradeDefinitions.clearCache();
        if (event.getPlayer().level() != null) {
            com.modularmc.ker.api.upgrade.UpgradeDefinitions.rebuild(event.getPlayer().level().registryAccess());
            com.modularmc.ker.api.data.CompatSources.rebuild(event.getPlayer().level().registryAccess());
        }
        KER.LOGGER.debug("KERClientRecipeCache: session started");
    }

    private static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        STATE.endSession();
        synchronized (KERClientRecipeCache.class) {
            CACHED.clear();
        }
        ENGINE_FUELS = List.of();
        VIRTUAL_MINING_RECIPES = List.of();
        com.modularmc.ker.api.upgrade.UpgradeDefinitions.clearCache();
        KER.LOGGER.debug("KERClientRecipeCache: session ended, cache cleared");
    }

    // ── Recipe event handling ────────────────────────────────────────

    private static void onRecipesReceived(RecipesReceivedEvent event) {
        // Reject events when not in an active session (late/stale events)
        if (!STATE.isSessionAccepting()) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level != null) {
            com.modularmc.ker.api.upgrade.UpgradeDefinitions.rebuild(mc.level.registryAccess());
            com.modularmc.ker.api.data.CompatSources.rebuild(mc.level.registryAccess());
        }

        Set<RecipeType<?>> eventTypes = event.getRecipeTypes();
        RecipeMap fuelMap = event.getRecipeMap();
        // 引擎燃料是独立配方类型，不参与下面「五类机器配方齐全才收快照」的门禁：
        // 26.1.2 每次配方同步都是整包下发，直接整包替换燃料列表即可。
        if (fuelMap != null) {
            ENGINE_FUELS = collectFuelRecipes(fuelMap);
            VIRTUAL_MINING_RECIPES = collectVirtualMiningRecipes(fuelMap);
        }
        if (eventTypes == null || !eventTypes.containsAll(TARGET_TYPE_SET)) {
            KER.LOGGER.debug("KERClientRecipeCache: partial or null event — not marking snapshot complete");
            return;
        }

        RecipeMap recipeMap = fuelMap;
        if (recipeMap == null) {
            KER.LOGGER.debug("KERClientRecipeCache: null recipe map — ignoring event");
            return;
        }

        Map<RecipeType<?>, List<FormsCombinedRecipe>> newCache = new HashMap<>();

        for (RecipeType<?> type : TARGET_TYPES) {
            List<FormsCombinedRecipe> recipes = collectRecipes(recipeMap, type);
            newCache.put(type, Collections.unmodifiableList(recipes));
        }

        synchronized (KERClientRecipeCache.class) {
            CACHED.clear();
            CACHED.putAll(newCache);
        }

        STATE.acceptSnapshot();

        // Log snapshot summary: generation and recipe count per type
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

    /** 客户端同步到的引擎燃料配方（按查询优先级排好序，只读）。 */
    public static List<EngineFuelRecipe> getEngineFuelRecipes() {
        return ENGINE_FUELS;
    }

    /** 客户端同步到的虚拟采掘配方（只读）。 */
    public static List<VirtualMiningRecipe> getVirtualMiningRecipes() {
        return VIRTUAL_MINING_RECIPES;
    }

    // Package-private for use by KERJeiPlugin
    public static JeiSyncState getState() {
        return STATE;
    }

    // ── Recipe collection ────────────────────────────────────────────

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static List<EngineFuelRecipe> collectFuelRecipes(RecipeMap recipeMap) {
        Collection<RecipeHolder<?>> raw = (Collection) recipeMap.byType((RecipeType) KERRecipeTypes.ENGINE_FUEL_T.get());
        if (raw == null || raw.isEmpty()) return List.of();
        List<EngineFuelRecipe> fuels = new ArrayList<>();
        for (RecipeHolder<?> holder : raw) {
            if (holder.value() instanceof EngineFuelRecipe fuel) {
                fuels.add(fuel);
            }
        }
        return EngineFuels.sortForLookup(fuels);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static List<VirtualMiningRecipe> collectVirtualMiningRecipes(RecipeMap recipeMap) {
        Collection<RecipeHolder<?>> raw = (Collection) recipeMap.byType((RecipeType) KERRecipeTypes.VIRTUAL_MINING_T.get());
        if (raw == null || raw.isEmpty()) return List.of();
        List<VirtualMiningRecipe> recipes = new ArrayList<>();
        for (RecipeHolder<?> holder : raw) {
            if (holder.value() instanceof VirtualMiningRecipe recipe) {
                recipes.add(recipe);
            }
        }
        recipes.sort(java.util.Comparator.comparingLong(r -> r.upgrade().items().count()));
        return List.copyOf(recipes);
    }

    @SuppressWarnings("rawtypes")
    private static List<FormsCombinedRecipe> collectRecipes(RecipeMap recipeMap, RecipeType<?> targetType) {
        @SuppressWarnings("unchecked")
        java.util.Collection<RecipeHolder<?>> raw = (java.util.Collection) recipeMap.byType((RecipeType) targetType);
        if (raw == null || raw.isEmpty()) return List.of();

        List<FormsCombinedRecipe> result = new ArrayList<>();
        for (Object obj : raw) {
            if (obj instanceof RecipeHolder<?> holder && holder.value() instanceof FormsCombinedRecipe fcr) {
                result.add(fcr);
            }
        }
        return result;
    }
}
