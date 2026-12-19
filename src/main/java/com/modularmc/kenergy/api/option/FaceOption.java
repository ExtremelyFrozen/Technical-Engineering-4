package com.modularmc.kenergy.api.option;

import java.util.function.IntPredicate;

/**
 * 机器面配置常量与判定：每面 4 状态 + 每资源页 2 个主动开关。
 *
 * <p>
 * <b>面状态</b>（持久化，4 种）只决定该面的开放方向与外部 capability 权限：
 * <ul>
 * <li>{@link #OFF} 禁用：外部不可塞、不可抽；</li>
 * <li>{@link #BE_OUT} 输出：外部可抽取；</li>
 * <li>{@link #BE_IN} 输入：外部可塞入；</li>
 * <li>{@link #BOTH} 输入/输出：外部可塞入也可抽取。</li>
 * </ul>
 * 判定统一走本类的 {@link #allowsExternalInsert} / {@link #allowsExternalExtract}，不要在调用点散写状态比较。
 *
 * <p>
 * <b>主动开关</b>（按资源页独立，存在机器上，用下面的 bit 工具读写）：只追加机器主动搬运，
 * 不收回状态原有的外部权限：
 * <ul>
 * <li>主动输入开启：状态含输入（{@code BE_IN} / {@code BOTH}）的面由机器自拉（{@link #machinePulls}）；</li>
 * <li>主动输出开启：状态含输出（{@code BE_OUT} / {@code BOTH}）的面由机器自推（{@link #machinePushes}）。</li>
 * </ul>
 *
 * <p>
 * <b>显示变体</b>（7 种图标/文案，不是持久化值，由 {@link #displayVariant} 计算）：
 * 4 状态 + 主动修饰变体（输入→{@code face_in}、输出→{@code face_out}、
 * 输入/输出→{@code face_both_in_out}）。{@code BOTH} 状态只要任一主动开关开启就显示双向激活变体。
 */
public final class FaceOption {

    public static final int NONE = -1;

    // ───── 4 个面状态（持久化值，循环顺序即编号顺序：禁用 → 输出 → 输入 → 输入/输出）─────
    public static final int OFF = 0;
    public static final int BE_OUT = 1;
    public static final int BE_IN = 2;
    public static final int BOTH = 3;

    /** 面配置类型索引：GUI 类型按钮、RPC 的 changeType 与面同步数组共用这套编号。 */
    public static final int TYPE_ENERGY = 0;
    public static final int TYPE_ITEM = 1;
    public static final int TYPE_FLUID = 2;
    public static final int TYPE_COUNT = 3;

    // ───── 7 个显示变体（图标/文案索引，非持久化）─────
    public static final int VARIANT_OFF = 0;
    public static final int VARIANT_BE_OUT = 1;
    public static final int VARIANT_BE_IN = 2;
    public static final int VARIANT_BOTH = 3;
    public static final int VARIANT_IN = 4;
    public static final int VARIANT_OUT = 5;
    public static final int VARIANT_BOTH_IN_OUT = 6;

    // ───── 旧 6 态编号（仅旧存档 / 旧组件迁移用，新数据不再写入）─────
    public static final int LEGACY_IN = 1;
    public static final int LEGACY_OUT = 2;
    public static final int LEGACY_BE_IN = 3;
    public static final int LEGACY_BE_OUT = 4;
    public static final int LEGACY_BOTH = 5;

    private FaceOption() {}

    /** 面状态数量（不含 {@link #NONE}）。 */
    public static int size() {
        return 4;
    }

    public static boolean isValid(int state) {
        return state >= OFF && state < size();
    }

    /** 该状态是否含「向内」方向（外部塞入 / 机器自拉）。 */
    public static boolean hasInput(int state) {
        return state == BE_IN || state == BOTH;
    }

    /** 该状态是否含「向外」方向（外部抽取 / 机器自推）。 */
    public static boolean hasOutput(int state) {
        return state == BE_OUT || state == BOTH;
    }

    /** 机器是否从该面主动拉取：主动输入开启且面状态含输入。 */
    public static boolean machinePulls(int state, boolean activeInput) {
        return activeInput && hasInput(state);
    }

    /** 机器是否向该面主动推送：主动输出开启且面状态含输出。 */
    public static boolean machinePushes(int state, boolean activeOutput) {
        return activeOutput && hasOutput(state);
    }

    /** 外部 capability 能否向该面写入（被输入）：输入 / 输入输出。 */
    public static boolean allowsExternalInsert(int state) {
        return hasInput(state);
    }

    /** 外部 capability 能否从该面取出（被输出）：输出 / 输入输出。 */
    public static boolean allowsExternalExtract(int state) {
        return hasOutput(state);
    }

    /** 该面是否存在机器主动行为（主动输入或主动输出任一开启且状态含对应方向）。 */
    public static boolean isActive(int state, boolean activeInput, boolean activeOutput) {
        return machinePulls(state, activeInput) || machinePushes(state, activeOutput);
    }

    /** 主动开关位：某资源页的主动输入 bit。 */
    public static int activeInputBit(int changeType) {
        return 1 << (changeType * 2);
    }

    /** 主动开关位：某资源页的主动输出 bit。 */
    public static int activeOutputBit(int changeType) {
        return 1 << (changeType * 2 + 1);
    }

    /**
     * 计算面按钮的显示变体（{@code VARIANT_*}）：状态 + 该资源页的两个主动开关。
     * {@code BOTH} 状态只要任一主动开关开启就显示 {@code face_both_in_out}。
     */
    public static int displayVariant(int state, boolean activeInput, boolean activeOutput) {
        return switch (state) {
            case BE_OUT -> activeOutput ? VARIANT_OUT : VARIANT_BE_OUT;
            case BE_IN -> activeInput ? VARIANT_IN : VARIANT_BE_IN;
            case BOTH -> activeInput || activeOutput ? VARIANT_BOTH_IN_OUT : VARIANT_BOTH;
            default -> VARIANT_OFF;
        };
    }

    /** 显示变体对应的文案键后缀（{@code kenergyengineering.info.<key>}）。 */
    public static String variantKey(int variant) {
        return switch (variant) {
            case VARIANT_BE_OUT -> "be_out";
            case VARIANT_BE_IN -> "be_in";
            case VARIANT_BOTH -> "both";
            case VARIANT_IN -> "in";
            case VARIANT_OUT -> "out";
            case VARIANT_BOTH_IN_OUT -> "both_in_out";
            default -> "off";
        };
    }

    /** 4 态文案键（日志/测试可读性用）；非法值按 {@code invalid(n)} 输出。 */
    public static String toStr(int state) {
        return switch (state) {
            case OFF -> "off";
            case BE_OUT -> "be_out";
            case BE_IN -> "be_in";
            case BOTH -> "both";
            default -> "invalid(" + state + ")";
        };
    }

    /**
     * 旧 6 态编号 → 新 4 面状态：{@code IN}/{@code BE_IN} 都归入 {@code BE_IN}，
     * {@code OUT}/{@code BE_OUT} 都归入 {@code BE_OUT}，{@code BOTH} 保持。
     */
    public static int migrateLegacyState(int legacyMode) {
        return switch (legacyMode) {
            case LEGACY_IN, LEGACY_BE_IN -> BE_IN;
            case LEGACY_OUT, LEGACY_BE_OUT -> BE_OUT;
            case LEGACY_BOTH -> BOTH;
            default -> OFF;
        };
    }

    /** 旧 6 态里的主动输入档（{@code IN}）在迁移时要求该资源页打开主动输入开关。 */
    public static boolean legacyNeedsActiveInput(int legacyMode) {
        return legacyMode == LEGACY_IN;
    }

    /** 旧 6 态里的主动输出档（{@code OUT}）在迁移时要求该资源页打开主动输出开关。 */
    public static boolean legacyNeedsActiveOutput(int legacyMode) {
        return legacyMode == LEGACY_OUT;
    }

    /** 旧 6 态编号是否在合法区间（仅旧组件/旧档校验用）。 */
    public static boolean isLegacyMode(int legacyMode) {
        return legacyMode >= OFF && legacyMode <= LEGACY_BOTH;
    }

    /**
     * 从 {@code start} 的下一项开始循环查找第一个被 {@code allowed} 接受的面状态，
     * 最多绕一圈；全都不可用时返回 {@code start}（语义等于「这一页没有可切换的目标」）。
     *
     * <p>
     * GUI 循环必须走本方法而不是自己 {@code +1}：可选范围由设备功能性与标签共同决定，
     * 直接自增会落到该方块不允许的状态上。
     */
    public static int nextAllowed(int start, IntPredicate allowed) {
        int current = isValid(start) ? start : OFF;
        int state = current;
        for (int i = 0; i < size(); i++) {
            state = state + 1 >= size() ? OFF : state + 1;
            if (allowed.test(state)) {
                return state;
            }
        }
        return current;
    }
}
