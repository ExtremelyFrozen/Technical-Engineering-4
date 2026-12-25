package com.modularmc.ten.common.item.upgrades;

public interface IUpgradableMachine {

    boolean onUpgradeApply(double percent, int slotIncrease);

    boolean isType(String type);

    int getCurrentRadius();

    void setCurrentRadius(int radius);

    int getInitialRadius();

    // ───── P2 乘法模型 API (T1-T5) ─────

    /**
     * Apply a duration multiplier to the machine's processing time.
     * The multiplier is compounded multiplicatively: total = Π factor_i.
     * <p>
     * Only implemented on {@link com.modularmc.ten.api.blockentity.CmMachineBlockEntity}.
     * Default no-op for backward compatibility.
     *
     * @param factor the duration multiplier (must be finite, > 0)
     * @throws IllegalArgumentException if factor is NaN, infinite, or ≤ 0
     */
    default void applyDurationMultiplier(double factor) {
        if (Double.isNaN(factor) || Double.isInfinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("Invalid duration multiplier: " + factor);
        }
    }

    /**
     * Apply a power (FE/t) multiplier to the machine's base efficiency.
     * The multiplier is compounded multiplicatively: total = Π factor_i.
     * <p>
     * Only implemented on {@link com.modularmc.ten.api.blockentity.CmMachineBlockEntity}.
     * Default no-op for backward compatibility.
     *
     * @param factor the power multiplier (must be finite, > 0)
     * @throws IllegalArgumentException if factor is NaN, infinite, or ≤ 0
     */
    default void applyPowerMultiplier(double factor) {
        if (Double.isNaN(factor) || Double.isInfinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("Invalid power multiplier: " + factor);
        }
    }

    /**
     * Increase the batch counter by the given amount (additive).
     * B_theory = 1 + Σbatch_i, capped at 19.
     * <p>
     * Only implemented on {@link com.modularmc.ten.api.blockentity.CmMachineBlockEntity}.
     * Default no-op for backward compatibility.
     *
     * @param increase non-negative batch increment
     * @throws IllegalArgumentException if increase is negative
     */
    default void applyBatchIncrease(int increase) {
        if (increase < 0) {
            throw new IllegalArgumentException("Batch increase must be non-negative: " + increase);
        }
    }

    default void applyAdjustRangeCapMultiplier(int factor) {}

    /**
     * 该机器是否接入范围调节面板（面板的 XYZ 盒就是它的工作区）。
     * 26.1.2 尚未移植范围调节面板，默认返回 false。
     */
    default boolean supportsRangeAdjust() {
        return false;
    }

    /**
     * Mark that a Photosynthetic Suppressor (LevelupSyn) is installed.
     * Duplicate calls are silently ignored (safe idempotency).
     * <p>
     * Only implemented on {@link com.modularmc.ten.api.blockentity.CmMachineBlockEntity}.
     * Default no-op for backward compatibility.
     */
    default void applyPhotosyn() {
        // Default no-op
    }

    /**
     * 该机器是否真的消费并行运行（`getLockedBatchSize()` / 每 lane 的 `laneB`）。
     * 加工 / 配方 / 效果三类基类返回 true，熔炼机返回 true，光伏引擎返回 false。
     */
    default boolean supportsBatch() {
        return false;
    }

    /** 是否消费副产物维度（粉碎机返回 true）。 */
    default boolean supportsByproductTuning() {
        return false;
    }

    /** 是否有「收获」动作（农场管理器返回 true）。 */
    default boolean supportsHarvestSpecialization() {
        return false;
    }

    // ───── Recipe mode (Blast/Smoke) ─────

    /** Recipe mode: vanilla furnace (smelting). */
    int RECIPE_MODE_SMELTING = 0;
    /** Recipe mode: blast furnace. */
    int RECIPE_MODE_BLASTING = 1;
    /** Recipe mode: smoker. */
    int RECIPE_MODE_SMOKING = 2;

    /**
     * Set the recipe mode for this machine.
     * Used by {@link LevelupBlast} and {@link LevelupSmoke} to switch
     * furnace recipe types. Only meaningful on FURNACE machines.
     * <p>
     * Default no-op for backward compatibility.
     */
    default void setRecipeMode(int mode) {
        // Default no-op
    }

    /**
     * @return the current recipe mode (default: {@link #RECIPE_MODE_SMELTING})
     */
    default int getRecipeMode() {
        return RECIPE_MODE_SMELTING;
    }

    // ───── Unlimited energy transfer (Stream) ─────

    /**
     * Enable or disable unlimited energy transfer for this machine.
     * When enabled, maxReceive and maxExtract are set to Integer.MAX_VALUE
     * during doBaseData, removing all rate limits on energy transfer.
     * <p>
     * Only affects transfer rate — capacity, FaceOption, canExternalExtract,
     * and direction guards remain unchanged.
     * <p>
     * Default no-op for backward compatibility.
     * <p>
     * Only implemented on {@link com.modularmc.ten.api.blockentity.CmMachineBlockEntity}.
     */
    default void setUnlimitedEnergyTransfer(boolean unlimited) {
        // Default no-op
    }

    /**
     * @return true if unlimited energy transfer is enabled
     */
    default boolean hasUnlimitedEnergyTransfer() {
        return false;
    }
}
