// -*- coding: utf-8 -*-
package com.modularmc.ker.api.blockentity;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 1.21.1 面配置系统（4 态 FaceOption + 每资源页主动输入/输出开关）实时同步契约。
 * <p>
 * 覆盖：S→C 六参数 {@code rpcSyncFaceInfo} 守卫与镜像回写、{@code rpcCycleFaceMode}
 * 按设备可选范围轮换、{@code rpcToggleFaceActive} / {@code rpcClearFaceModes}、
 * 统一收口 {@code onFaceConfigChanged} 与初始全量同步。
 */
class FaceConfigRealtimeSyncContractTest {

    private static final String CM_SRC_PATH =
            "com/modularmc/ker/api/blockentity/CmMachineBlockEntity.java";

    static String readCmMachineSource() throws Exception {
        var f = new File("src/main/java/" + CM_SRC_PATH);
        assertTrue(f.exists(), "Source file must exist: " + CM_SRC_PATH);
        return Files.readString(f.toPath());
    }

    static String methodBody(String src, String header) {
        int idx = src.indexOf(header);
        assertTrue(idx >= 0, "Method must exist: " + header);
        int bodyStart = src.indexOf('{', idx);
        return src.substring(bodyStart, findMatchingBrace(src, bodyStart));
    }

    @Nested
    class RpcSyncFaceInfoContract {

        @Test
        void rpcSyncFaceInfo_uses_isServer_guard_and_bounds_check() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void rpcSyncFaceInfo");
            assertFalse(body.contains("!sender.isServer()"),
                    "rpcSyncFaceInfo must NOT use !sender.isServer()");
            assertTrue(body.contains("sender.isServer() && isValidFaceIndex(dirIndex)"),
                    "rpcSyncFaceInfo must guard both sender direction and dirIndex range");
        }

        @Test
        void rpcSyncFaceInfo_writes_face_arrays_switches_and_maps() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void rpcSyncFaceInfo");
            assertTrue(body.contains("energyFaceData[dirIndex] = energyMode"));
            assertTrue(body.contains("itemFaceData[dirIndex] = itemMode"));
            assertTrue(body.contains("fluidFaceData[dirIndex] = fluidMode"));
            assertTrue(body.contains("faceActiveSwitches = activeSwitches & activeSwitchMask()"),
                    "client mirror must mask active switches to supported bits");
            assertTrue(body.contains("energyFaceMode.put(d, energyMode)"));
            assertTrue(body.contains("itemFaceMode.put(d, itemMode)"));
            assertTrue(body.contains("fluidFaceMode.put(d, fluidMode)"));
        }
    }

    @Nested
    class RpcCycleFaceModeContract {

        @Test
        void rpcCycleFaceMode_guards_before_direction_and_uses_allowed_rotation() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void rpcCycleFaceMode");
            int guardIdx = body.indexOf("isValidFaceIndex(dirIndex)");
            int directionIdx = body.indexOf("Direction.from3DDataValue(dirIndex)");
            assertTrue(guardIdx >= 0 && directionIdx >= 0 && guardIdx < directionIdx,
                    "dirIndex guard must precede Direction.from3DDataValue");
            assertTrue(body.contains("FaceOption.nextAllowed(current, candidate -> allowsFaceMode(direction, changeType, candidate))"),
                    "rotation must skip states disallowed by target device");
            assertTrue(body.contains("onFaceConfigChanged()"),
                    "face change must go through unified onFaceConfigChanged()");
        }

        @Test
        void rpcCycleFaceMode_handles_all_three_types_and_default_rejects() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void rpcCycleFaceMode");
            assertTrue(body.contains("case FaceOption.TYPE_ENERGY -> map = energyFaceMode"));
            assertTrue(body.contains("case FaceOption.TYPE_ITEM -> map = itemFaceMode"));
            assertTrue(body.contains("case FaceOption.TYPE_FLUID -> map = fluidFaceMode"));
            assertTrue(body.contains("default ->"), "invalid changeType must return without write");
        }
    }

    @Nested
    class ActiveSwitchAndClearContract {

        @Test
        void rpcToggleFaceActive_checks_support_and_clears_masks() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void rpcToggleFaceActive");
            assertTrue(body.contains("!sender.isRemote()"), "C→S RPC must require remote sender");
            assertTrue(body.contains("changeType < 0 || changeType >= FaceOption.TYPE_COUNT"));
            assertTrue(body.contains("allowsFaceActiveSwitch(changeType)"),
                    "switch must be rejected on resource pages the target does not support");
            assertTrue(body.contains("faceActiveSwitches ^= bit"));
            assertTrue(body.contains("onFaceConfigChanged()"));
        }

        @Test
        void rpcClearFaceModes_clears_page_and_active_bits() throws Exception {
            var src = readCmMachineSource();
            var rpcBody = methodBody(src, "public void rpcClearFaceModes");
            assertTrue(rpcBody.contains("clearFaceModes(changeType)"));
            var clearBody = methodBody(src, "public void clearFaceModes");
            assertTrue(clearBody.contains("map.put(direction, FaceOption.OFF)"));
            assertTrue(clearBody.contains("faceActiveSwitches &= ~(FaceOption.activeInputBit(changeType) | FaceOption.activeOutputBit(changeType))"));
            assertTrue(clearBody.contains("onFaceConfigChanged()"));
        }
    }

    @Nested
    class UnifiedSyncContract {

        @Test
        void onFaceConfigChanged_rebuilds_and_broadcasts() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void onFaceConfigChanged");
            int dirtyIdx = body.indexOf("setChanged()");
            int wakeIdx = body.indexOf("wakeForConfig()");
            int rebuildIdx = body.indexOf("rebuildFaceData()");
            int syncIdx = body.indexOf("syncAllFacesToClients()");
            assertTrue(dirtyIdx >= 0 && wakeIdx >= 0 && rebuildIdx >= 0 && syncIdx >= 0,
                    "onFaceConfigChanged must setChanged, wakeForConfig, rebuildFaceData, syncAllFacesToClients");
            assertTrue(dirtyIdx < wakeIdx && wakeIdx < rebuildIdx && rebuildIdx < syncIdx,
                    "unified sync order: dirty -> wake -> rebuild -> broadcast");
        }

        @Test
        void syncAllFacesToClients_sends_six_args_with_active_switches() throws Exception {
            var body = methodBody(readCmMachineSource(), "private void syncAllFacesToClients");
            int rpcIdx = body.indexOf("rpcToTracking(\"rpcSyncFaceInfo\"");
            assertTrue(rpcIdx >= 0, "syncAllFacesToClients must push rpcSyncFaceInfo");
            String line = body.substring(rpcIdx, body.indexOf(';', rpcIdx));
            assertTrue(line.contains("energyFaceData[idx]") && line.contains("itemFaceData[idx]")
                            && line.contains("fluidFaceData[idx]") && line.contains("faceActiveSwitches"),
                    "rpcSyncFaceInfo payload must carry three face values plus active switch mask");
        }

        @Test
        void rpcRequestFaceSync_unicasts_six_args_to_requester() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void rpcRequestFaceSync");
            assertTrue(body.contains("sender.isRemote() && sender.asPlayer() != null"));
            int rpcIdx = body.indexOf("rpcToPlayer(sender.asPlayer(), \"rpcSyncFaceInfo\"");
            assertTrue(rpcIdx >= 0, "request must unicast sync packets to requester");
            String line = body.substring(rpcIdx, body.indexOf(';', rpcIdx));
            assertTrue(line.contains("faceActiveSwitches"));
        }

        @Test
        void doBaseData_still_rebuilds_face_data() throws Exception {
            var src = readCmMachineSource();
            var body = methodBody(src, "public void doBaseData");
            assertTrue(body.contains("rebuildFaceData()") || body.contains("doBaseDataHeavy()") || body.contains("doBaseDataFast()"));
            var rebuild = methodBody(src, "private boolean rebuildFaceData");
            assertTrue(rebuild.contains("energyFaceData[idx] = e"));
            assertTrue(rebuild.contains("itemFaceData[idx] = i"));
            assertTrue(rebuild.contains("fluidFaceData[idx] = f"));
        }

        @Test
        void rpcSetRedstoneMode_does_not_sync_face_info() throws Exception {
            var body = methodBody(readCmMachineSource(), "public void rpcSetRedstoneMode");
            assertFalse(body.contains("rpcSyncFaceInfo") || body.contains("onFaceConfigChanged"),
                    "redstone mode change must not broadcast face config");
        }
    }

    static int findMatchingBrace(String s, int openIdx) {
        if (s.charAt(openIdx) != '{') {
            throw new IllegalArgumentException("Character at openIdx must be '{'");
        }
        int depth = 1;
        for (int i = openIdx + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return i + 1;
            }
        }
        throw new IllegalArgumentException("No matching brace found from index " + openIdx);
    }
}