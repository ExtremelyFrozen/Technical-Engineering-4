package com.modularmc.kenergy.common.blockentity.machine;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 采石厂破坏方块契约：不能走会广播 levelEvent(2001) 的原版 destroyBlock，
 * 否则客户端会生成方块破坏粒子；同时仍需保留音效与方块破坏游戏事件。
 */
class QuarryNoBreakParticlesContractTest {

    private static final Path QUARRY = Path.of(
            "src/main/java/com/modularmc/kenergy/common/blockentity/machine/QuarryBlockEntity.java");

    @Test
    void quarryBreakingDoesNotEmitBlockBreakParticles() throws Exception {
        String source = Files.readString(QUARRY);
        assertFalse(source.contains("level.destroyBlock("), "quarry must not call destroyBlock (broadcasts 2001)");
        assertFalse(source.contains(".levelEvent(2001"), "quarry must not broadcast block break effect");
        assertTrue(source.contains("breakBlockWithoutParticles(pos"), "custom quiet break helper must be used");
        assertTrue(source.contains("GameEvent.BLOCK_DESTROY"), "block destroy game event must be preserved");
        assertTrue(source.contains("getBreakSound()"), "break sound must be preserved");
    }
}
