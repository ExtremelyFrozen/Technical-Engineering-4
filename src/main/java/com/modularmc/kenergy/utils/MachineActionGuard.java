package com.modularmc.kenergy.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;

import com.mojang.authlib.GameProfile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 机器代玩家做方块操作时的身份与保护协商。
 *
 * <p>
 * 采矿场、方块破坏器、方块成型器原先直接调 {@code Level#destroyBlock} / {@code Level#setBlock}，
 * 这两条路不发任何方块事件；而 FTB Chunks 之类领地保护只挂在「玩家动作」上
 * （{@code BlockEvent.BreakEvent} / {@code EntityPlaceEvent}），所以机器对它们是隐形的：
 * 保护拦不住，团队设置里的「允许假玩家」也永远不会被读取（没有假玩家可读取）。
 *
 * <p>
 * 这里给每台机器一个固定的虚构玩家，按玩家破坏/放置的方式发一次事件，只认事件是否被取消：
 * <ul>
 * <li>破坏：直接构造 {@link BlockEvent.BreakEvent}，不走 {@code CommonHooks#fireBlockBreak}——
 * 后者还会附带工具攻击判定与世界出生点保护，那是真人玩家的门槛，不是机器该受的。</li>
 * <li>放置：走 {@link EventHooks#onBlockPlace}，与原版末影人搬运方块的写法一致。</li>
 * </ul>
 *
 * <p>
 * 名字固定成 ASCII，方便服主在 FTB 团队的「盟友假玩家名单」里直接填；
 * 没有装任何领地保护时事件无人取消，行为与改动前完全一致。
 */
public final class MachineActionGuard {

    /** 机器的虚构玩家身份。名字进事件、也进 FTB 团队的假玩家名单，改名前先想清楚兼容。 */
    public enum Role {

        QUARRY("[KER]Quarry"),
        BLOCK_BREAKER("[KER]BlockBreaker"),
        BLOCK_FORMER("[KER]BlockFormer");

        private final String profileName;

        Role(String profileName) {
            this.profileName = profileName;
        }

        public String profileName() {
            return this.profileName;
        }

        /** UUID 由名字派生：同一台机器在存档、重启、跨维度之间都是同一个假玩家。 */
        public UUID uuid() {
            return UUID.nameUUIDFromBytes(("ker:machine:" + this.profileName).getBytes(StandardCharsets.UTF_8));
        }
    }

    private MachineActionGuard() {}

    /**
     * 询问各保护方是否允许本次破坏。返回 false 时调用方必须放弃这一格，且不能先把掉落塞进仓库。
     */
    public static boolean canBreak(Level level, Role role, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return true;
        }
        FakePlayer actor = actorAt(serverLevel, role, pos);
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, actor);
        NeoForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }

    /** 询问各保护方是否允许在目标格放置。返回 false 时调用方跳过该格。 */
    public static boolean canPlace(Level level, Role role, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return true;
        }
        FakePlayer actor = actorAt(serverLevel, role, pos);
        ResourceKey<Level> dimension = level.dimension();
        return !EventHooks.onBlockPlace(actor, BlockSnapshot.create(dimension, level, pos), Direction.UP);
    }

    /**
     * 取本机的虚构玩家，并把位置摆到目标格：部分保护/掉落条件量的是「玩家到方块」的距离。
     * 实例由 {@link FakePlayerFactory} 按维度缓存，来回写位置是安全的，服务端单线程。
     */
    private static FakePlayer actorAt(ServerLevel level, Role role, BlockPos pos) {
        FakePlayer actor = FakePlayerFactory.get(level, new GameProfile(role.uuid(), role.profileName()));
        actor.setPos(Vec3.atCenterOf(pos));
        return actor;
    }
}
