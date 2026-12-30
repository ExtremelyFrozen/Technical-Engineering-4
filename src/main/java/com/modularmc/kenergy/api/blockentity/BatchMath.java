package com.modularmc.kenergy.api.blockentity;

/**
 * Pure domain math for batch factor (B) calculation.
 * <p>
 * Contains no Minecraft dependencies — safe to call from unit tests
 * without game bootstrap. Used by {@link CmMachineBlockEntity#validateAndLockB}
 * during normal production operation.
 * <p>
 * All methods are stateless and thread-safe.
 */
public final class BatchMath {

    private BatchMath() {}

    /**
     * Hard cap for B_actual。并行增量本身的上限是 19（6 × Shulker + 1），
     * 全局倍率最高 ×4（升级：潜影组件），两者相乘得 76。
     */
    public static final int B_HARD_MAX = 76;

    /**
     * Validates that the given batch size B is positive.
     *
     * @param B the batch size to validate
     * @throws IllegalArgumentException if B <= 0
     */
    public static void requirePositiveBatchSize(int B) {
        if (B <= 0) throw new IllegalArgumentException("B must be >= 1, got: " + B);
    }

    /**
     * Pure calculation of B_actual from all dimensional constraints.
     * <p>
     * Takes the minimum across all constraints, capped at {@value #B_HARD_MAX}.
     * Returns 0 if any constraint reduces B below 1 (operation cannot start).
     *
     * @param B_theory   theoretical B (= 1 + Σbatch_i)
     * @param B_byItems  item input dimension constraint
     * @param B_byFluids fluid input dimension constraint
     * @param B_byOutput output capacity dimension constraint
     * @param B_byEnergy energy dimension constraint
     * @return clamped B in 0..{@value #B_HARD_MAX}, where 0 means cannot start
     */
    public static int calculateBActual(int B_theory, int B_byItems, int B_byFluids,
                                       int B_byOutput, int B_byEnergy) {
        return calculateBActual(B_theory, B_byItems, B_byFluids, B_byOutput, B_byEnergy, B_HARD_MAX);
    }

    /**
     * 带机器专属硬上限的 B_actual 计算；机器 {@code machine_stats.max_batch} 可降低上限。
     */
    public static int calculateBActual(int B_theory, int B_byItems, int B_byFluids,
                                       int B_byOutput, int B_byEnergy, int hardMax) {
        int B = Math.max(0, B_theory);
        B = Math.min(B, Math.max(0, B_byItems));
        B = Math.min(B, Math.max(0, B_byFluids));
        B = Math.min(B, Math.max(0, B_byOutput));
        B = Math.min(B, Math.max(0, B_byEnergy));
        int cap = Math.max(1, Math.min(B_HARD_MAX, hardMax));
        B = Math.min(B, cap);
        return Math.max(0, B);
    }
}
