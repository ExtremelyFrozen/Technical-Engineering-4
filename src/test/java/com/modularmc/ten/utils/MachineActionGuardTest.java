// -*- coding: utf-8 -*-
package com.modularmc.ten.utils;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link MachineActionGuard} 的身份约定与接线契约：
 * <ul>
 *   <li>虚构玩家名字固定 ASCII、UUID 由名字派生且稳定（写进 FTB 盟友假玩家名单后不能漂移）</li>
 *   <li>三个角色互不冲突</li>
 *   <li>采矿场 / 方块破坏器在入库 fits 之前、方块成型器在放置之前调用保护协商</li>
 * </ul>
 */
class MachineActionGuardTest {

    @Test
    void roleProfileNames_areStableAscii() {
        assertEquals("[KER]Quarry", MachineActionGuard.Role.QUARRY.profileName());
        assertEquals("[KER]BlockBreaker", MachineActionGuard.Role.BLOCK_BREAKER.profileName());
        assertEquals("[KER]BlockFormer", MachineActionGuard.Role.BLOCK_FORMER.profileName());
    }

    @Test
    void roleUuids_areDerivedFromNameAndStable() {
        for (MachineActionGuard.Role role : MachineActionGuard.Role.values()) {
            UUID expected = UUID.nameUUIDFromBytes(("ker:machine:" + role.profileName()).getBytes());
            assertEquals(expected, role.uuid(), role + " uuid must derive from profile name");
            assertEquals(role.uuid(), role.uuid(), role + " uuid must be deterministic");
        }
    }

    @Test
    void roleUuids_areDistinctAcrossRoles() {
        UUID q = MachineActionGuard.Role.QUARRY.uuid();
        UUID b = MachineActionGuard.Role.BLOCK_BREAKER.uuid();
        UUID f = MachineActionGuard.Role.BLOCK_FORMER.uuid();
        assertNotEquals(q, b);
        assertNotEquals(q, f);
        assertNotEquals(b, f);
    }

    private static String read(String relative) throws Exception {
        File file = new File("src/main/java/com/modularmc/ten/" + relative);
        assertTrue(file.exists(), "missing source: " + relative);
        return Files.readString(file.toPath());
    }

    @Test
    void quarry_consultsGuardBeforeInsertingDrops() throws Exception {
        String src = read("common/blockentity/machine/QuarryBlockEntity.java");
        int guard = src.indexOf("MachineActionGuard.canBreak(level, MachineActionGuard.Role.QUARRY");
        assertTrue(guard > 0, "Quarry must call MachineActionGuard.canBreak with Role.QUARRY");
        int fit = src.indexOf("fitAll(drops)", guard);
        int destroy = src.indexOf("level.destroyBlock(pos, false)", guard);
        assertTrue(fit > guard, "guard must run before fitAll(drops)");
        assertTrue(destroy > guard, "guard must run before destroyBlock");
    }

    @Test
    void blockBreaker_consultsGuardBeforeInsertingDrops() throws Exception {
        String src = read("common/blockentity/machine/BlockBreakerBlockEntity.java");
        int guard = src.indexOf("MachineActionGuard.canBreak(level, MachineActionGuard.Role.BLOCK_BREAKER");
        assertTrue(guard > 0, "BlockBreaker must call MachineActionGuard.canBreak with Role.BLOCK_BREAKER");
        int fit = src.indexOf("fitAll(drops)", guard);
        int destroy = src.indexOf("level.destroyBlock(target, false)", guard);
        assertTrue(fit > guard, "guard must run before fitAll(drops)");
        assertTrue(destroy > guard, "guard must run before destroyBlock");
    }

    @Test
    void blockFormer_consultsGuardBeforePlacing() throws Exception {
        String src = read("common/blockentity/machine/BlockFormerBlockEntity.java");
        int guard = src.indexOf("MachineActionGuard.canPlace(level, MachineActionGuard.Role.BLOCK_FORMER");
        assertTrue(guard > 0, "BlockFormer must call MachineActionGuard.canPlace with Role.BLOCK_FORMER");
        int set = src.indexOf("level.setBlock(target, placeState", guard);
        assertTrue(set > guard, "guard must run before setBlock");
    }

    @Test
    void guardUsesBreakBlockEvent_andEventHooksPlace() throws Exception {
        String src = read("utils/MachineActionGuard.java");
        // NeoForge 26.1.2 已把 BlockEvent.BreakEvent 拆为 event.level.block.BreakBlockEvent
        assertTrue(src.contains("import net.neoforged.neoforge.event.level.block.BreakBlockEvent;"));
        assertTrue(src.contains("new BreakBlockEvent(level, pos, state, actor)"));
        assertTrue(src.contains("EventHooks.onBlockPlace(actor"));
        assertFalse(src.contains("BlockEvent.BreakEvent"));
    }
}