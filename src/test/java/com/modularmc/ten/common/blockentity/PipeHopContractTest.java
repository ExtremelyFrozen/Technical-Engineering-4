// -*- coding: utf-8 -*-
package com.modularmc.ten.common.blockentity;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;

/**
 * 物品管道网络模型契约（1.21.1 传输网络移植后）：
 * <ul>
 *   <li>网络搬运：{@code ItemNetwork.onUpdate} 按 gameTime 全局 5 tick 相位执行，每周期 1 件即时 source→sink</li>
 *   <li>节点接入：PipeBlockEntity 实现 ITransmitterProvider 并入 {@code TransmitterNetworkRegistry}；
 *       无管内缓冲、无运输实体</li>
 *   <li>连接模式：源边仅 PULL 主动抽取，受端边 PUSH/NORMAL 接收；扳手经 CableBased.useItemOn 切换</li>
 *   <li>过滤保留：pipe_white/pipe_black 标记物过滤经 ItemTransmitter.isItemAllowed 注入 ItemNetwork</li>
 *   <li>持久化：过滤槽 + 传输节点连接位/模式；旧缓冲字段不再存在</li>
 * </ul>
 */
class PipeHopContractTest {

    private static final String PIPE_SRC = "src/main/java/com/modularmc/ten/common/blockentity/PipeBlockEntity.java";
    private static final String ITEM_NET_SRC = "src/main/java/com/modularmc/ten/api/transmission/item/ItemNetwork.java";
    private static final String ITEM_TRANS_SRC = "src/main/java/com/modularmc/ten/api/transmission/item/ItemTransmitter.java";
    private static final String REGISTRY_SRC = "src/main/java/com/modularmc/ten/api/transmission/TransmitterNetworkRegistry.java";

    static String readSource(String relativePath) throws Exception {
        var f = new File(relativePath);
        assertTrue(f.exists(), "Source file must exist: " + relativePath);
        return Files.readString(f.toPath());
    }

    static String methodBody(String src, String methodHeader) throws Exception {
        int methodIdx = src.indexOf(methodHeader);
        assertTrue(methodIdx >= 0, "Method must exist: " + methodHeader);
        int bodyStart = src.indexOf('{', methodIdx);
        assertTrue(bodyStart >= 0, "Method body start not found: " + methodHeader);
        int depth = 1;
        int i = bodyStart + 1;
        while (depth > 0 && i < src.length()) {
            char c = src.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') depth--;
            i++;
        }
        return src.substring(bodyStart, i);
    }

    @Test
    void networkRateOneItemPerFiveTicks() throws Exception {
        var src = readSource(PIPE_SRC);
        assertTrue(src.contains("public static final int TRANSFER_RATE = 1"),
                "网络模型每周期搬运 1 件（TRANSFER_RATE = 1）");
        assertTrue(src.contains("NETWORK_TICK_INTERVAL = 5"),
                "全局 5 tick 相位常量必须存在");
        var netSrc = readSource(ITEM_NET_SRC);
        assertTrue(netSrc.contains("level.getGameTime() % 5 != 0"),
                "ItemNetwork 必须按 gameTime 全局 5 tick 相位执行");
        assertTrue(!src.contains("speedLevel") && !src.contains("enderLevel"),
                "升级等级系统保持移除状态");
    }

    @Test
    void joinsTransmitterNetworkRegistry() throws Exception {
        var src = readSource(PIPE_SRC);
        assertTrue(src.contains("extends CmBlockEntity implements ITransmitterProvider"),
                "PipeBlockEntity 必须实现 ITransmitterProvider");
        assertTrue(src.contains("TransmitterNetworkRegistry.join(transmitter)"),
                "PipeBlockEntity 必须同时经 TransmitterNetworkRegistry 入网");
        var reg = readSource(REGISTRY_SRC);
        assertTrue(reg.contains("ArrayDeque<BlockPos>") && reg.contains("visited.add(pos)"),
                "网络组网 BFS 必须具备 visited 去重");
    }

    @Test
    void noHopBufferOrPerPipeTickTransfer() throws Exception {
        var src = readSource(PIPE_SRC);
        assertTrue(!src.contains("BUFFER_CAPACITY") && !src.contains("sourceDirs"),
                "逐级传递缓冲与来源方向记录必须移除（1.21.1 网络无管内缓冲）");
        assertTrue(!src.contains("pushBuffer") && !src.contains("pullFromContainers"),
                "管道 tick 不得再逐级推送/抽取");
        String tickBody = methodBody(src, "protected void tick");
        assertTrue(tickBody.contains("hasLastMoved()"),
                "管道 tick 只同步网络活性状态");
    }

    @Test
    void networkPullAndPushEdgeSemantics() throws Exception {
        var netSrc = readSource(ITEM_NET_SRC);
        assertTrue(netSrc.contains("sourcePipe.getConnectionTypeRaw(sourceDir) != ConnectionType.PULL"),
                "源边仅 PULL 模式主动抽取");
        assertTrue(netSrc.contains("!sinkPipe.getConnectionTypeRaw(sinkDir).isPushOrNormal()"),
                "受端边仅 PUSH/NORMAL 模式接收投放");
        assertTrue(netSrc.contains("TransferUtil.moveItems(source, sink, 1, sourcePipe::isItemAllowed)"),
                "每周期移动 1 件并应用源管道过滤");
        var transSrc = readSource(ITEM_TRANS_SRC);
        assertTrue(transSrc.contains("public boolean isItemAllowed(ItemStack stack)"),
                "ItemTransmitter 必须提供过滤钩子");
    }

    @Test
    void connectivityAndPullMaskExposed() throws Exception {
        var src = readSource(PIPE_SRC);
        assertTrue(src.contains("public boolean togglePullSide(Direction side)"),
                "togglePullSide 必须存在（扳手/兼容入口）");
        assertTrue(src.contains("public boolean isPullSide(Direction side)"),
                "isPullSide 必须存在（Jade 读取同步掩码）");
        assertTrue(src.contains("@Persisted") && src.contains("@DescSynced") && src.contains("byte pullFacesMask"),
                "pullFacesMask 必须持久化并同步客户端");
        assertTrue(src.contains("ConnectionType.PULL ? ConnectionType.NORMAL : ConnectionType.PULL"),
                "togglePullSide 必须在 PULL ↔ NORMAL 间切换");
    }

    @Test
    void externalHandlerRoutesThroughNetwork() throws Exception {
        var src = readSource(PIPE_SRC);
        assertTrue(src.contains("public IItemHandler getTransportHandler"),
                "管道必须提供对外 IItemHandler 插入入口");
        String body = methodBody(src, "private ItemStack insertIntoNetwork");
        assertTrue(body.contains("net.positionedTransmitters") && body.contains("TransferUtil.insertItem"),
                "外部插入必须沿 ItemNetwork 路由到可达受端");
    }

    @Test
    void transmitterPersistedInTileData() throws Exception {
        var src = readSource(PIPE_SRC);
        String readBody = methodBody(src, "protected void readTileData");
        assertTrue(readBody.contains("TRANSMITTER_KEY") && readBody.contains("transmitter.read(tag)"),
                "readTileData 必须恢复传输节点连接位/六向模式");
        assertTrue(!readBody.contains("BUFFER_KEY"),
                "旧缓冲字段不再读取");
        String writeBody = methodBody(src, "protected void writeTileData");
        assertTrue(writeBody.contains("TRANSMITTER_KEY") && writeBody.contains("transmitter.write(new CompoundTag())"),
                "writeTileData 必须持久化传输节点状态");
        assertTrue(!writeBody.contains("BUFFER_KEY"),
                "旧缓冲字段不再写入");
    }

    @Test
    void filterStillGatesItems() throws Exception {
        var src = readSource(PIPE_SRC);
        assertTrue(src.contains("public boolean isFiltered()") && src.contains("public boolean isWhitelist()"),
                "过滤模式 getter 必须保留（pipe_white/pipe_black）");
        String body = methodBody(src, "\n    public boolean isItemAllowed");
        assertTrue(body.contains("isWhitelist() ? matched : !matched"),
                "白名单匹配放行、黑名单不匹配放行");
        String handler = methodBody(src, "public IItemHandler getTransportHandler");
        assertTrue(handler.contains("isItemAllowed(stack)"),
                "外部插入入口必须应用过滤");
    }
}