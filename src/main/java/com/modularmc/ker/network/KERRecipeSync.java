// -*- coding: utf-8 -*-
package com.modularmc.ker.network;

import com.modularmc.ker.KER;
import com.modularmc.ker.common.data.KERRecipeTypes;

import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Server-side handler that sends KER machine recipe types and vanilla cooking
 * recipe types to the client via NeoForge's native datapack sync mechanism.
 * <p>
 * Uses {@link OnDatapackSyncEvent#sendRecipes(RecipeType<?>...)} which works
 * without JEI on the server — the client will receive a
 * {@link net.neoforged.neoforge.client.event.RecipesReceivedEvent} with the
 * requested recipe types populated in the recipe map.
 * <p>
 * This fires on both player join and datapack reload (when
 * {@code event.getPlayer() == null}), covering both scenarios.
 * <p>
 * Five KER {@link com.modularmc.ker.api.recipe.FormsCombinedRecipe} types plus
 * three vanilla cooking types (SMELTING, BLASTING, SMOKING) are sent so JEI
 * on the client can display them without an integrated server.
 * <p>
 * Call {@link #init()} during common setup to register the game bus listener.
 */
public final class KERRecipeSync {

    private KERRecipeSync() {
        // Utility class — no instances
    }

    private static final AtomicBoolean initialized = new AtomicBoolean(false);

    /**
     * Registers the {@link OnDatapackSyncEvent} listener on
     * {@link NeoForge#EVENT_BUS}. Idempotent — repeated calls do not
     * re-register the listener. Must be called during common setup.
     */
    public static void init() {
        if (!initialized.compareAndSet(false, true)) {
            KER.LOGGER.debug("KERRecipeSync.init() called again — skipping");
            return;
        }
        NeoForge.EVENT_BUS.addListener(KERRecipeSync::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(KERRecipeSync::onServerAboutToStart);
        KER.LOGGER.debug("KERRecipeSync initialized — OnDatapackSyncEvent listener registered");
    }

    private static void onServerAboutToStart(net.neoforged.neoforge.event.server.ServerAboutToStartEvent event) {
        var access = event.getServer().registryAccess();
        com.modularmc.ker.api.data.CompatSources.rebuild(access);
        com.modularmc.ker.api.transmission.TransmissionTiers.rebuild(access);
        com.modularmc.ker.api.option.ChannelTiers.rebuild(access);
        com.modularmc.ker.api.option.CoolantTiers.rebuild(access);
    }

    private static final int KER_TYPE_COUNT = 7;
    private static final int VANILLA_TYPE_COUNT = 3;
    private static final int TOTAL_TYPE_COUNT = KER_TYPE_COUNT + VANILLA_TYPE_COUNT;

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        // 数据包升级定义快照刷新（服务端权威，供同步到客户端的注册表解析）。
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            com.modularmc.ker.api.upgrade.UpgradeDefinitions.rebuild(server.registryAccess());
            com.modularmc.ker.api.data.CompatSources.rebuild(server.registryAccess());
            com.modularmc.ker.api.transmission.TransmissionTiers.rebuild(server.registryAccess());
            com.modularmc.ker.api.option.ChannelTiers.rebuild(server.registryAccess());
            com.modularmc.ker.api.option.CoolantTiers.rebuild(server.registryAccess());
        } else {
            com.modularmc.ker.api.transmission.TransmissionTiers.clearCache();
            com.modularmc.ker.api.option.ChannelTiers.clearCache();
            com.modularmc.ker.api.option.CoolantTiers.clearCache();
        }
        com.modularmc.ker.api.blockentity.CmMachineBlockEntity.bumpRecipeGeneration();
        // ── KER data-pack recipe types ────────────────────────────────
        // Machine recipe types + engine fuel + virtual mining are sent so
        // JEI/client recipe caches can display them without an integrated server.
        event.sendRecipes(
                KERRecipeTypes.PULVERIZER_T.get(),
                KERRecipeTypes.COMPRESSOR_T.get(),
                KERRecipeTypes.REFINER_T.get(),
                KERRecipeTypes.INDUCTION_FURNACE_T.get(),
                KERRecipeTypes.PSIONICANT_T.get(),
                KERRecipeTypes.ENGINE_FUEL_T.get(),
                KERRecipeTypes.VIRTUAL_MINING_T.get());

        // ── Three vanilla cooking types ──────────────────────────────
        // Smelter JEI categories source their recipes from JEI's built-in
        // vanilla recipe lookups. On servers without JEI, these must be
        // explicitly sent or the JEI lookup will return empty.
        event.sendRecipes(
                RecipeType.SMELTING,
                RecipeType.BLASTING,
                RecipeType.SMOKING);

        KER.LOGGER.info("KERRecipeSync: sent {} KER + {} vanilla recipe types (total {})",
                KER_TYPE_COUNT, VANILLA_TYPE_COUNT, TOTAL_TYPE_COUNT);
    }
}
