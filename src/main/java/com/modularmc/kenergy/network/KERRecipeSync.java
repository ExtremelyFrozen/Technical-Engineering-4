// -*- coding: utf-8 -*-
package com.modularmc.kenergy.network;

import com.modularmc.kenergy.KER;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 1.21.1 的数据包同步入口：NeoForge 21.1 不提供按配方类型按需同步的 API，
 * 客户端会在数据包同步时收到完整的原版配方集合，因此这里只负责刷新服务端的
 * 数据包注册表快照（升级定义、兼容来源、传输/频道/冷却液档位）并递增机器配方代际。
 * <p>
 * 在玩家加入与数据包重载时触发，覆盖两种场景。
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
        com.modularmc.kenergy.api.upgrade.UpgradeDefinitions.rebuild(access);
        com.modularmc.kenergy.api.data.CompatSources.rebuild(access);
        com.modularmc.kenergy.api.transmission.TransmissionTiers.rebuild(access);
        com.modularmc.kenergy.api.option.ChannelTiers.rebuild(access);
        com.modularmc.kenergy.api.option.CoolantTiers.rebuild(access);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        // 数据包升级定义快照刷新（服务端权威，供同步到客户端的注册表解析）。
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            com.modularmc.kenergy.api.upgrade.UpgradeDefinitions.rebuild(server.registryAccess());
            com.modularmc.kenergy.api.data.CompatSources.rebuild(server.registryAccess());
            com.modularmc.kenergy.api.transmission.TransmissionTiers.rebuild(server.registryAccess());
            com.modularmc.kenergy.api.option.ChannelTiers.rebuild(server.registryAccess());
            com.modularmc.kenergy.api.option.CoolantTiers.rebuild(server.registryAccess());
        } else {
            com.modularmc.kenergy.api.transmission.TransmissionTiers.clearCache();
            com.modularmc.kenergy.api.option.ChannelTiers.clearCache();
            com.modularmc.kenergy.api.option.CoolantTiers.clearCache();
        }
        com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity.bumpRecipeGeneration();
    }
}
