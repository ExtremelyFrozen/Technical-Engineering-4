package com.modularmc.ker.api.blockentity;

import com.modularmc.ker.api.option.MachineType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class ProcessingMachineBlockEntity extends CmMachineBlockEntity {

    public ProcessingMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int machineType() {
        return MachineType.MACHINE_PROCESS;
    }

    /** 加工机按 lockedB 并行处理，并行运行升级有效。 */
    @Override
    public boolean supportsBatch() {
        return true;
    }

    /**
     * Base processing time in ticks at 1 FE/t energy input.
     * Higher energy input reduces processing time proportionally.
     */
    public abstract int baseTickTime();

    @Override
    public void tick() {
        // 待机精简路径：只跑光合注能 / 主动 IO / 输入指纹。
        if (idleTick()) return;
        doBaseData();
        process();
    }

    public void process() {
        // Client guard — process/injection runs only on the server logical side
        if (level != null && level.isClientSide()) return;

        // P2-T7: Syn光合注能在所有condition/signal/energyAllowRun门禁之前执行。
        // 即使 conditionStart() == false（无任务），有光向本机补能也应允许注入。
        tryInjectPhotosynEnergy();

        boolean start = conditionStart();
        if (start && signalAllowRun() && energyAllowRun()) {
            setActive(true);

            // ── Step 1: Expected total FE/t, calculated as long ──
            long expected = Math.round((double) getActualEfficiency() * getLockedBatchSize());

            // ── Step 2: Guard — out of valid int range → stagnate ──
            if (expected <= 0 || expected > Integer.MAX_VALUE) {
                setActive(false);
                return;
            }
            int fePerTick = (int) expected;

            // ── Step 3: Energy check — insufficient stored → pause ──
            if (energyStorage == null || energyStorage.getEnergyStored() < fePerTick) {
                setActive(false);
                return;
            }

            // ── Step 4: Output check — output full → pause ──
            if (cooking()) {
                setActive(false);
                return;
            }

            // ── Step 5: Atomic energy extraction — simulate then execute ──
            // Simulate: verify full expected amount can be extracted
            if (energyStorage.extractEnergy(fePerTick, true) != fePerTick) {
                // Cannot extract full amount (maxExtract or stored insufficient)
                setActive(false);
                return;
            }
            // Execute: real extraction must match expected in single-thread context
            if (energyStorage.extractEnergy(fePerTick, false) != fePerTick) {
                // Fail-fast: invariant violation — can't silently under-deduct
                throw new IllegalStateException(
                        "Energy under-extraction: expected " + fePerTick + " FE but extracted less. Machine state may be inconsistent.");
            }
            recordEnergyUse(fePerTick);

            // ── Step 6: 进度按运行速度推进（基准 1，可被超频回路与全局倍率调整）──
            advanceProgressBySpeed();

            // Per-tick processing hook — called only when this tick actually
            // processes (energy consumed, progress advanced). Subclasses override
            // for periodic logic such as catalyst consumption (Condenser).
            onProcessTick();

            // ── Step 7: Completion check — >= maxProgress ──
            if (progress >= maxProgress) {
                onCookFinish();
                progress = 0;
            }
        } else {
            setActive(false);
            // 原料消失守卫：仅当任务条件不满足且信号/能量未阻断时，进行中的进度作废归零。
            // 需要「缺原料时暂停并保留进度」的机器（如物质结晶器缺催化剂）可覆写钩子跳过清零。
            if (!start) {
                // 缺可选耗材时需要暂停并保留进度的机器（物质结晶器）跳过清零。
                if (!keepsProgressWhenStartFails() && progress > 0) {
                    progress = 0;
                    clearLockedBatch();
                }
            }
            // 无任务且进度已归零 = 待机；缺能/断信号保持 AWAKE。
            enterIdle();
        }
    }

    public boolean cooking() {
        return false;
    }

    public void onCookFinish() {}

    public boolean conditionStart() {
        return true;
    }

    /**
     * conditionStart 返回 false 时是否保留进行中的进度与批次锁。
     * 默认 false（原料消失守卫清进度）；缺可选耗材时暂停的机器覆写为 true。
     */
    protected boolean keepsProgressWhenStartFails() {
        return false;
    }

    /**
     * Called every tick after progress advancement and energy consumption,
     * but before the completion check. Subclasses can override for per-tick
     * processing logic such as catalyst consumption (Condenser).
     * <p>
     * Only called when the tick actually processes (energy consumed,
     * progress advanced). NOT called when the machine is stalled
     * (energy insufficient, output full, or conditions not met).
     */
    protected void onProcessTick() {
        // Default: no-op. Subclasses override as needed.
    }
}
