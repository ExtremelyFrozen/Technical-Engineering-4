package com.modularmc.ker.api.blockentity;

import com.google.gson.JsonObject;
import com.modularmc.ker.KER;

import com.modularmc.ker.api.capability.EnergyDirectRestorable;
import com.modularmc.ker.api.capability.FluidHandlerResourceAdapter;
import com.modularmc.ker.api.capability.MachineEnergyStorage;
import com.modularmc.ker.api.capability.MachineFluidTank;
import com.modularmc.ker.api.capability.MachineItemHandler;
import com.modularmc.ker.api.capability.OversizedItemStackCodec;
import com.modularmc.ker.api.option.FaceOption;
import com.modularmc.ker.api.machine.KERMachines;
import com.modularmc.ker.api.machine.MachineStateStore;
import com.modularmc.ker.api.machine.MachineUpgradeHooks;
import com.modularmc.ker.api.transmission.TransmissionTierDefinition;
import com.modularmc.ker.api.upgrade.UpgradeBehaviorInstance;
import com.modularmc.ker.api.upgrade.UpgradeBehaviors;
import com.modularmc.ker.api.upgrade.UpgradeChannels;
import com.modularmc.ker.api.upgrade.UpgradeDefinition;
import com.modularmc.ker.api.upgrade.UpgradeDefinitions;
import com.modularmc.ker.api.data.MachineStats;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.api.option.RedstoneMode;
import com.modularmc.ker.common.blockentity.PipeBlockEntity;
import com.modularmc.ker.common.data.KERTags;
import com.modularmc.ker.common.blockentity.TransferNetworks;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.common.item.upgrades.IUpgradableMachine;
import com.modularmc.ker.common.item.upgrades.UpgradeCategory;
import com.modularmc.ker.common.item.upgrades.UpgradeConstants;
import com.modularmc.ker.common.item.upgrades.UpgradeEffect;
import com.modularmc.ker.common.item.upgrades.UpgradeItem;
import com.modularmc.ker.api.data.KERDataMaps;
import com.modularmc.ker.api.data.MachineAvailability;
import com.modularmc.ker.api.data.MachineTuning;
import com.modularmc.ker.config.ConfigHolder;
import com.modularmc.ker.config.MachineConfigMath;
import com.modularmc.ker.utils.SkyLightHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.modularmc.ker.api.capability.compat.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import com.modularmc.ker.api.capability.compat.IFluidHandler;
import com.modularmc.ker.api.capability.compat.IItemHandler;
import com.modularmc.ker.api.capability.compat.IItemHandlerModifiable;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib2.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib2.syncdata.annotation.RPCMethod;
import com.lowdragmc.lowdraglib2.syncdata.rpc.RPCSender;
import com.mojang.serialization.Codec;
import dev.vfyjxf.taffy.style.TaffyPosition;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public abstract class CmMachineBlockEntity extends CmBlockEntity implements IUpgradableMachine, MachineUpgradeHooks {

    // ───── ldlib2 自动同步/持久化字段（由 FieldManagedStorage 管理）─────
    @Persisted
    @DescSynced
    public int progress = 0;
    @Persisted
    @DescSynced
    public int maxProgress = 0;
    @Persisted
    @DescSynced
    public int energyStored = 0;    // mirror of energyStorage.getEnergyStored()
    @Persisted
    @DescSynced
    public int maxEnergyStored = 0; // mirror of maxStorageEnergy
    @Persisted
    @DescSynced
    public int fuel = 0;
    @Persisted
    @DescSynced
    public int maxFuel = 0;
    /** 当前一份燃料修正后的总持续 tick；开烧时按总能量 ÷ 实际产出率写入。 */
    @Persisted
    @DescSynced
    public int fuelTicksTotal = 0;
    @Persisted
    @DescSynced
    public int energyRec = 0;       // E_REC
    @Persisted
    @DescSynced
    public int energyExt = 0;       // E_EXT
    @Persisted
    @DescSynced
    public int itemRec = 0;         // I_REC
    @Persisted
    @DescSynced
    public int itemExt = 0;         // I_EXT
    @Persisted
    @DescSynced
    public int fluidRec = 0;        // F_REC
    @Persisted
    @DescSynced
    public int fluidExt = 0;        // F_EXT
    @Persisted
    @DescSynced
    public int effAuc = 0;          // EFF_AUC
    @Persisted
    @DescSynced
    public int eff = 0;             // EFF
    /** 当前实测耗电（FE/t）：最近 5 tick 实际扣能的滑动平均，停机后归零。 */
    @Persisted
    @DescSynced
    public int energyUse = 0;
    /** 当前升级配置下可达到的峰值耗电（FE/t）：实际效率 × 理论并行数 B × 流水线倍率。 */
    @Persisted
    @DescSynced
    public int energyUseMax = 0;
    @Persisted
    @DescSynced
    public int upgSize = MAX_UPGRADE_SLOTS; // UPGSIZE — always 6, all slots permanently unlocked
    @Persisted
    @DescSynced
    public int facingVal = 2;       // FACE (Direction.NORTH)
    @Persisted
    @DescSynced
    public int redstoneMode = RedstoneMode.OFF;
    @Persisted
    @DescSynced
    public boolean active = false;
    /**
     * 范围显示开关：为有工作生效范围的机器（信标/采矿场/种植站/破坏机/成型机/冷却机/
     * 生物啃噬者）在开启后由客户端 {@code RangeDisplayBER} 渲染工作范围线框。
     * 持久化 + 客户端同步（@DescSynced），经 {@link #rpcToggleRangeVisible} 切换。
     */
    @Persisted
    @DescSynced
    public boolean rangeVisible = false;

    // ───── 范围调节面板：设备的 XYZ 半径与 XYZ 相对偏移（服务端权威）─────
    /** 范围调节面板六行对应的同步字段名：0..2 = 范围 XYZ，3..5 = 偏移 XYZ。 */
    public static final String[] ADJUST_FIELDS = { "rangeX", "rangeY", "rangeZ", "offsetX", "offsetY", "offsetZ" };
    /** Y 半径行下标：{@link #autoYRange()} 的机型把它锁成只读。 */
    public static final int ADJUST_ROW_RANGE_Y = 1;
    /** Y 偏移行下标：同上。 */
    public static final int ADJUST_ROW_OFFSET_Y = 4;
    /** 半径/偏移硬上限：半径以 0.5 方块为单位（64 = 32 半径 = 每轴 64 方块）。 */
    public static final int ADJUST_RANGE_MAX = 64;
    /** 可设半径上限的兜底起点（1 半单位 = 1×1×1）：机型不覆写 {@link #baseRangeCap()} 时用它。 */
    public static final int ADJUST_BASE_CAP = 1;
    /** 单次遍历方块的硬上限：超大范围时截断扫描，避免每 tick 卡顿。 */
    public static final int ADJUST_SCAN_LIMIT = 4096;

    /** 工作盒的方块坐标闭区间（含端点）。 */
    public record AdjustBounds(BlockPos min, BlockPos max) {}

    /** 三轴工作范围跨度，以 0.5 方块为单位：1 = 每轴 1 方块，16 = 每轴 16 方块（半径 8）。 */
    @Persisted
    @DescSynced
    public int rangeX = 1;
    @Persisted
    @DescSynced
    public int rangeY = 1;
    @Persisted
    @DescSynced
    public int rangeZ = 1;
    /** 三轴相对偏移（整数格），上限跟着同一轴的范围跨度走。 */
    @Persisted
    @DescSynced
    public int offsetX = 0;
    @Persisted
    @DescSynced
    public int offsetY = 0;
    @Persisted
    @DescSynced
    public int offsetZ = 0;
    /** 当前可调节半径上限（半单位）：baseRangeCap() 打底、范围升级每张 ×2，硬上限 ADJUST_RANGE_MAX。 */
    @DescSynced
    public int adjustRangeCap = ADJUST_RANGE_MAX;

    // ───── 自动 Y 轴：探测结果（不持久化、不同步，两侧各按本地区块计算）─────
    /** 最近一次探测到的世界内容底 / 顶（含端点）。 */
    private int autoExtentMinY;
    private int autoExtentMaxY;
    /** 探测结果是否可用；false 时退回维度声明高度兜底。 */
    private boolean autoExtentValid;
    /** 下一次允许探测的 gameTime，用于刷新周期与失败重试。 */
    private long autoExtentNextProbe;

    /**
     * Y 轴是否由设备自动接管（采矿场 / 模拟信标为 true）。为 true 时设备的 Y 边界
     * 由 {@link #autoRangeMinY()} / {@link #autoRangeMaxY()} 给出——这两个端点是设备
     * 自己探测出来的世界内容范围，不是维度声明高度。
     */
    public boolean autoYRange() {
        return false;
    }

    /** 自动 Y 下界（含）：设备自主探测到的世界内容底。 */
    public int autoRangeMinY() {
        return autoExtentValid ? autoExtentMinY : declaredMinY();
    }

    /** 自动 Y 上界（含）：设备自主探测到的世界内容顶。 */
    public int autoRangeMaxY() {
        return autoExtentValid ? autoExtentMaxY : declaredMaxY();
    }

    /** 首次探测出结果前的兜底下界：维度声明的最低构建高度。 */
    private int declaredMinY() {
        return level == null ? -64 : level.getMinY();
    }

    /** 首次探测出结果前的兜底上界：维度声明的最高构建高度。 */
    private int declaredMaxY() {
        return level == null ? 319 : level.getMaxY();
    }

    /** 探测采样半径（区块）：按工作盒宽度给，保证采样区盖住设备真正会碰到的区块。 */
    private int autoExtentChunkRadius() {
        return (Math.max(adjustSpanX(), adjustSpanZ()) / 2) / 16;
    }

    /**
     * 重探自动 Y 轴的范围：只对 {@link #autoYRange()} 为 true 的机型生效，服务端按本地
     * 已加载区块计算（不加载区块、不加网络通道）。内容范围会随玩家挖 / 建变化，故按
     * {@link VerticalExtent#REFRESH_TICKS} 周期刷新；采样区没加载好时 {@link VerticalExtent#RETRY_TICKS} 后重试。
     */
    protected void refreshAutoYExtent() {
        if (level == null || !autoYRange()) {
            return;
        }
        long now = level.getGameTime();
        if (now < autoExtentNextProbe) {
            return;
        }
        // 以工作盒中心取样：面板偏移可以把盒子挪出自身好几个区块，按机器位置取样会漏掉盒下方的地形
        BlockPos center = new BlockPos(adjustCenterX(), worldPosition.getY(), adjustCenterZ());
        VerticalExtent.Extent probed = VerticalExtent.probe(level, center, autoExtentChunkRadius());
        autoExtentNextProbe = now + (probed == null ? VerticalExtent.RETRY_TICKS : VerticalExtent.REFRESH_TICKS);
        if (probed != null) {
            autoExtentValid = true;
            autoExtentMinY = probed.minY();
            autoExtentMaxY = probed.maxY();
        }
    }

    /**
     * 应用工具/武器附魔开关：控制采矿场/破坏器（工具时运/精准等）与啃噬者（武器伤害附魔）
     * 是否应用工具槽物品的附魔效果。默认开启（应用附魔），经 {@link #rpcToggleUseEnchantments} 切换。
     */
    @Persisted
    @DescSynced
    public boolean useEnchantments = true;

    // Face config for client display — server-authoritative mirror, rebuilt from faceMode
    // maps in readTileData/doBaseData. NOT @Persisted (derived data; persistence lives in the
    // faceMode maps via dire* keys). NOT @DescSynced: int[] sync is unreliable (initial sync
    // fails, client keeps defaults until first manual sync) — instead buildMachineUI() pushes
    // all faces on GUI open, and syncAllFacesToClients() pushes on every change.
    public int[] energyFaceData = new int[6];
    public int[] itemFaceData = new int[6];
    public int[] fluidFaceData = new int[6];

    /**
     * 主动输入/主动输出开关位掩码（按资源页独立）：bit(changeType*2) = 主动输入，bit(changeType*2+1) = 主动输出。
     * 服务端权威，客户端镜像经 rpcSyncFaceInfo 同步；旧档由 readTileData 折算。
     */
    public int faceActiveSwitches = 0;

    /** 是否已按「拆卸时朝向 → 放置时朝向」旋转过面配置（运行期一次性，不持久化）。 */
    private boolean faceRotationApplied;

    /**
     * 面语义版本键，逐级迁移：
     * <ul>
     * <li>1 = 被动面（BE_IN / BE_OUT / BOTH）不再由机器主动搬运，仅 OUT 主动推。
     * 缺键即旧档：产能类机器（引擎/单元）的能量 BOTH 面迁移为 OUT——旧版靠 BOTH 主动放电。</li>
     * <li>2 = 能量「向外」档位只留给产能类。版本 1 的存档里普通机器能量面仍是 BOTH/OUT，
     * 迁移为 BE_IN（保留外部可塞电），否则升级后会被归一化成关闭、整台机器断电。</li>
     * <li>3 = 面配置改为 4 状态（OFF / BE_OUT / BE_IN / BOTH）+ 每资源页 2 个主动开关。
     * 旧 6 态（IN/OUT/BE_IN/BE_OUT/BOTH）按级迁移后折算：IN → BE_IN + 主动输入，
     * OUT → BE_OUT + 主动输出；开关掩码另存 {@link #FACE_ACTIVE_SWITCHES_KEY}。</li>
     * </ul>
     */
    public static final String FACE_SEMANTICS_KEY = "faceSemantics";
    /** 面配置 NBT 键：主动输入/输出开关位掩码（扳手拆卸快照与读档共用）。 */
    public static final String FACE_ACTIVE_SWITCHES_KEY = "faceActiveSwitches";
    /** 面语义版本 3：4 面状态 + 每资源页主动开关。 */
    public static final int FACE_SEMANTICS_ACTIVE_SWITCHES = 3;
    private static final int FACE_SEMANTICS_PASSIVE = 1;
    private static final int FACE_SEMANTICS_ENERGY_DIRECTIONS = 2;

    // ───── P1-T2/P2: 乘法模型与批处理字段 ─────
    public double durationMultiplier = 1.0;
    public double powerMultiplier = 1.0;
    /**
     * 批量升级计数（Shulker +3 / Power +1）。服务端 doBaseData 每 tick 计算；
     * 客户端 @DescSynced 同步（范围预览 getRangeBoxes 需要读取真实 B，否则客户端恒 1）。
     */
    @Persisted
    @DescSynced
    public int batch = 0;
    public boolean photosynInstalled = false;

    // ───── Recipe mode (Blast/Smoke) ─────
    public int recipeMode = RECIPE_MODE_SMELTING;

    // ───── Unlimited energy transfer (Stream) ─────
    public boolean unlimitedEnergyTransfer = false;

    // ───── 1.21.1 升级结算字段 ─────
    /** 每 tick 推进的进度刻度（速度通道 N = (1 + Σ速度增量) × 全局倍率 k）。 */
    public int runSpeed = 1;
    /** 全局倍率对并行运行数的放大系数：B = (1 + Σ并行增量) × batchMultiplier。 */
    public double batchMultiplier = 1.0;
    /** 储能 / 储液扩充卡的倍率之和（未装卡恒 1.0），全局倍率 k 由 scaledCapacity 另乘。 */
    public double energyCapacityMultiplier = 1.0;
    public double fluidCapacityMultiplier = 1.0;
    /** 本 tick 实际生效的独特组件升级；服务端权威，不持久化。 */
    @Nullable
    private UpgradeDefinition activeSpecialization = null;

    /**
     * Locked maxProgress, set during conditionStart() alongside lockedB.
     * Once a recipe operation is locked, maxProgress stays fixed until the
     * cycle completes or recipe identity changes. Prevents per-tick drift
     * from {@link #durationMultiplier} changes between doBaseData cycles.
     * <p>
     * 0 = not locked (use fresh computation).
     * Not persisted — recalculated each conditionStart when no lock exists.
     */
    public int lockedMaxProgress = 0;

    /**
     * Locked batch size B_actual, set during conditionStart().
     * <p>
     * 0 = not locked (no batch active). Once locked at start of a recipe cycle,
     * this value stays fixed until the cycle completes or recipe identity changes.
     * During processing, {@link #getLockedBatchSize()} returns at least 1.
     * <p>
     * Ranges: B_theory = 1 + Σbatch_i, capped at 1..19.
     * B_actual is further constrained by input/output/energy dimensions.
     * <p>
     * Not persisted — recalculated each conditionStart. P2 upgrade system
     * will set the {@link #batch} field which feeds into B_theory.
     */
    public int lockedB = 0;

    // ───── Machine fields ─────
    public MachineEnergyStorage energyStorage;
    public int maxStorageEnergy;
    public int initialEnergyStorage;
    public int maxReceiveEnergy;
    public int initialEnergyReceive;
    public int maxExtractEnergy;
    public int initialEnergyExtract;
    public int efficientIn;
    public int initialEfficientIn;

    public MachineItemHandler itemHandler;
    public MachineItemHandler upgradeHandler;
    public int maxReceiveItem;
    public int initialItemReceive;
    public int maxExtractItem;
    public int initialItemExtract;
    public int upgradeSize = MAX_UPGRADE_SLOTS;
    public int initialUpgradeSize = MAX_UPGRADE_SLOTS;
    public static final int MAX_UPGRADE_SLOTS = 6;

    /**
     * 视图态：升级槽面板处于展开态的玩家。不持久化、不 @DescSynced，
     * 只供服务端容器的 quickMoveStack 门控使用（见 upgradeMenuSlot 的 mayPlace）。
     * 按玩家区分，避免同机多人打开 GUI 时互相覆盖；条目随 BE 卸载回收。
     */
    private final Set<UUID> upgradePanelOpenPlayers = ConcurrentHashMap.newKeySet();

    public List<MachineFluidTank> tanks = new ArrayList<>();
    public int maxReceiveFluid;
    public int initialFluidReceive;
    public int maxExtractFluid;
    public int initialFluidExtract;

    public Map<Direction, Integer> energyFaceMode = new HashMap<>();
    public Map<Direction, Integer> itemFaceMode = new HashMap<>();
    public Map<Direction, Integer> fluidFaceMode = new HashMap<>();

    private boolean machineInitialised = false;
    private IFluidHandler combinedFluidHandler;

    // ───── M3: machine_stats 代码默认快照与数据包覆盖状态 ─────
    private boolean codeStatsCaptured = false;
    private int codeEnergyCapacity = -1;
    private int codeEfficientIn = -1;
    private int codeItemReceive;
    private int codeItemExtract;
    private int codeFluidReceive;
    private int codeFluidExtract;
    private MachineStats appliedMachineStats = MachineStats.EMPTY;
    private final MachineStateStore customState = new MachineStateStore();

    // ───── M3: 当前生效的聚合升级通道与变更通知签名 ─────
    private Map<Identifier, Double> appliedUpgradeChannels = Map.of();
    private String appliedUpgradeSignature = "";

    // Cached ResourceHandler adapters for the new capability boundary.
    // Lazily constructed and invalidated on machine re-init.
    private ResourceHandler<FluidResource> fluidResourceHandler;
    private EnumMap<Direction, ResourceHandler<FluidResource>> sidedFluidResourceHandlers;

    public CmMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        // 默认面取 initialFaceMode*()：普通机器能量面为 BE_IN，物品/流体面为 BOTH；
        // 产能类能量面覆写为 BE_OUT，并通过 initialActiveOutput 默认开启能量页主动输出。
        // 构造期覆写只能返回常量，不能读取尚未初始化的子类字段。
        int energyMode = initialFaceModeEnergy();
        int itemMode = initialFaceModeItem();
        int fluidMode = initialFaceModeFluid();
        for (Direction d : Direction.values()) {
            energyFaceMode.put(d, energyMode);
            itemFaceMode.put(d, itemMode);
            fluidFaceMode.put(d, fluidMode);
        }
        Arrays.fill(energyFaceData, energyMode);
        Arrays.fill(itemFaceData, itemMode);
        Arrays.fill(fluidFaceData, fluidMode);
        faceActiveSwitches = 0;
        for (int resource = 0; resource < FaceOption.TYPE_COUNT; resource++) {
            if (initialActiveInput(resource)) faceActiveSwitches |= FaceOption.activeInputBit(resource);
            if (initialActiveOutput(resource)) faceActiveSwitches |= FaceOption.activeOutputBit(resource);
        }
        customState.setDirtyListener(this::setChanged);
    }

    public abstract int inventorySize();

    public abstract int machineType();

    /**
     * 该机器是否同时被服务端配置 {@code machine.enable*} 与数据包
     * {@code machine_tuning.enabled} 启用；任一方关闭都视为禁用。
     */
    public boolean isMachineEnabled() {
        return MachineAvailability.isEnabled(getBlockState());
    }

    /**
     * 服务端 tick 入口：{@code machine.enable*} 关闭的机器直接停止 tick，
     * 不再处理配方、不主动 IO，并把发光状态收回；重新启用后正常恢复。
     * 客户端仍走默认路径（只处理 onClientTick），避免客户端表现冻结。
     */
    @Override
    public void serverTick() {
        if (level != null && !level.isClientSide() && !isMachineEnabled()) {
            if (active) setActive(false);
            return;
        }
        refreshMachineStatsIfChanged();
        notifyMachineTick();
        super.serverTick();
    }

    public static int kFE(double k) {
        return (int) (1000 * k);
    }

    public void setCapacity(int energy) {
        if (!codeStatsCaptured) {
            codeEnergyCapacity = energy;
        }
        applyEnergyCapacityBase(energy);
    }

    private void applyEnergyCapacityBase(int energy) {
        initialEnergyStorage = energy;
        maxStorageEnergy = energy;
        initialEnergyReceive = Math.max(energy / 200, 1);
        maxReceiveEnergy = initialEnergyReceive;
        initialEnergyExtract = Math.max(energy / 200, 1);
        maxExtractEnergy = initialEnergyExtract;
        if (energyStorage == null) {
            energyStorage = new MachineEnergyStorage(energy, Math.max(energy / 100, 1), Math.max(energy / 100, 1));
            energyStorage.setChangeListener(this::onEnergyStorageChanged);
        } else {
            energyStorage.setCapacity(energy);
            energyStorage.setMaxReceive(Math.max(energy / 100, 1));
            energyStorage.setMaxExtract(Math.max(energy / 100, 1));
        }
    }

    public void setEfficiency(int eff) {
        if (!codeStatsCaptured) {
            codeEfficientIn = eff;
        }
        initialEfficientIn = efficientIn = eff;
    }

    /** 当前机器基础数值数据包覆盖；没有条目时返回 EMPTY。 */
    public MachineStats machineStats() {
        return KERDataMaps.machineStats(getBlockState());
    }

    private void captureCodeStatsDefaults() {
        if (codeStatsCaptured) return;
        codeStatsCaptured = true;
        if (codeEnergyCapacity < 0) codeEnergyCapacity = initialEnergyStorage;
        if (codeEfficientIn < 0) codeEfficientIn = initialEfficientIn;
        codeItemReceive = initialItemReceive;
        codeItemExtract = initialItemExtract;
        codeFluidReceive = initialFluidReceive;
        codeFluidExtract = initialFluidExtract;
    }

    /**
     * 应用当前 machine_stats 覆盖，并保留未覆盖字段的代码默认值。
     * 只更新基础字段；实际容量/倍率由 doBaseDataHeavy 统一重算。
     */
    private void applyMachineStatsBase() {
        captureCodeStatsDefaults();
        MachineStats stats = machineStats();
        appliedMachineStats = stats;

        int baseCapacity = stats.energyCapacity().orElse(codeEnergyCapacity > 0 ? codeEnergyCapacity : 0);
        if (baseCapacity <= 0) {
            baseCapacity = MachineConfigMath.DEFAULT_ENERGY_CAPACITY;
        }
        initialEnergyStorage = baseCapacity;
        initialEnergyReceive = stats.energyReceive().orElse(Math.max(baseCapacity / 200, 1));
        initialEnergyExtract = stats.energyExtract().orElse(Math.max(baseCapacity / 200, 1));

        int baseEfficiency = codeEfficientIn >= 0 ? codeEfficientIn : initialEfficientIn;
        if (isGenerationMachine()) {
            baseEfficiency = stats.generationPerTick().orElse(baseEfficiency);
        } else {
            baseEfficiency = stats.energyPerTick().orElse(baseEfficiency);
        }
        initialEfficientIn = Math.max(0, baseEfficiency);
        efficientIn = initialEfficientIn;

        initialItemReceive = stats.itemReceiveOr(codeItemReceive > 0 ? codeItemReceive : 8);
        initialItemExtract = stats.itemExtractOr(codeItemExtract > 0 ? codeItemExtract : 8);
        initialFluidReceive = stats.fluidReceiveOr(codeFluidReceive > 0 ? codeFluidReceive : 100);
        initialFluidExtract = stats.fluidExtractOr(codeFluidExtract > 0 ? codeFluidExtract : 100);

        if (energyStorage != null) {
            energyStorage.setCapacity(initialEnergyStorage);
            energyStorage.setMaxReceive(Math.max(initialEnergyStorage / 100, 1));
            energyStorage.setMaxExtract(Math.max(initialEnergyStorage / 100, 1));
        }
    }

    private void refreshMachineStatsIfChanged() {
        if (!machineInitialised) return;
        MachineStats current = machineStats();
        if (!current.equals(appliedMachineStats)) {
            applyMachineStatsBase();
            wakeForConfig();
        }
    }

    public int machineMaxBatch() {
        return Math.max(1, Math.min(BatchMath.B_HARD_MAX,
                machineStats().maxBatchOr(BatchMath.B_HARD_MAX)));
    }

    public Map<Identifier, Double> upgradeChannels() {
        return appliedUpgradeChannels;
    }

    public double upgradeChannel(Identifier channel) {
        if (channel == null) return 0.0;
        return appliedUpgradeChannels.getOrDefault(channel, UpgradeChannels.identity(channel));
    }

    public MachineStateStore customState() {
        return customState;
    }

    private void notifyMachineTick() {
        try {
            onMachineTick(this);
        } catch (RuntimeException e) {
            KER.LOGGER.error("Machine hook onMachineTick failed at {} {}", getBlockState(), worldPosition, e);
        }
    }

    public void notifyRecipeCompleted(Identifier recipeId, int batch) {
        try {
            onRecipeCompleted(this, recipeId, batch);
        } catch (RuntimeException e) {
            KER.LOGGER.error("Machine hook onRecipeCompleted failed at {} {}", getBlockState(), worldPosition, e);
        }
    }

    private void notifyUpgradesChangedIfNeeded(String signature) {
        if (signature.equals(appliedUpgradeSignature)) return;
        appliedUpgradeSignature = signature;
        try {
            onUpgradesChanged(this, appliedUpgradeChannels);
        } catch (RuntimeException e) {
            KER.LOGGER.error("Machine hook onUpgradesChanged failed at {} {}", getBlockState(), worldPosition, e);
        }
    }

    public void initMachine() {
        if (machineInitialised) return;
        machineInitialised = true;
        applyMachineStatsBase();

        if (initialEnergyStorage <= 0) initialEnergyStorage = MachineConfigMath.DEFAULT_ENERGY_CAPACITY;
        if (initialEnergyReceive <= 0) initialEnergyReceive = Math.max(initialEnergyStorage / 200, 1);
        if (initialEnergyExtract <= 0) initialEnergyExtract = Math.max(initialEnergyStorage / 200, 1);
        if (maxStorageEnergy <= 0) maxStorageEnergy = initialEnergyStorage;
        if (maxReceiveEnergy <= 0) maxReceiveEnergy = initialEnergyReceive;
        if (maxExtractEnergy <= 0) maxExtractEnergy = initialEnergyExtract;

        if (itemHandler == null || itemHandler.getSlots() != inventorySize()) {
            itemHandler = new MachineItemHandler(inventorySize(), this::canPlaceItem);
        } else {
            itemHandler.setValidator(this::canPlaceItem);
        }
        itemHandler.setChangeListener(this::onItemHandlerChanged);

        if (upgradeHandler == null) {
            upgradeHandler = new MachineItemHandler(MAX_UPGRADE_SLOTS, this::validUpgrade);
        } else {
            upgradeHandler.setValidator(this::validUpgrade);
        }
        // 组件物品在背包可堆叠到 64，但机器升级槽只认单张：手倒、漏斗/管道与快捷移动都按该上限截断。
        upgradeHandler.setDynamicSlotLimit((slot, stack) -> 1);
        upgradeHandler.setChangeListener(this::onUpgradeChanged);

        if (energyStorage == null) {
            energyStorage = new MachineEnergyStorage(maxStorageEnergy, maxReceiveEnergy, maxExtractEnergy);
        }
        energyStorage.setChangeListener(this::onEnergyStorageChanged);

        if (maxReceiveItem <= 0) maxReceiveItem = initialItemReceive > 0 ? initialItemReceive : 8;
        if (maxExtractItem <= 0) maxExtractItem = initialItemExtract > 0 ? initialItemExtract : 8;
        initialItemReceive = maxReceiveItem;
        initialItemExtract = maxExtractItem;

        if (maxReceiveFluid <= 0) maxReceiveFluid = initialFluidReceive > 0 ? initialFluidReceive : 100;
        if (maxExtractFluid <= 0) maxExtractFluid = initialFluidExtract > 0 ? initialFluidExtract : 100;
        initialFluidReceive = maxReceiveFluid;
        initialFluidExtract = maxExtractFluid;

        for (var tank : tanks) tank.setChangeListener(this::onTankChanged);
        combinedFluidHandler = createCombinedFluidHandler();
        installBatchSlotLimit();
        // 能力对象已就绪，才能准确判定「这台方块有没有这种资源」→ 面配置归一化放最后
        normalizeFaceModes();
    }

    /** 非批量槽位的常规堆叠上限（升级槽、结构槽等）。 */
    private static final int DEFAULT_SLOT_LIMIT = 64;

    /**
     * 安装全机器统一的并行运行倍增堆叠上限。provider 每次求值都现读理论并行数 B，
     * 不需要随配方变化或锁定份数重装。
     */
    protected void installBatchSlotLimit() {
        if (itemHandler == null) return;
        itemHandler.setDynamicSlotLimit(this::batchSlotLimitFor);
    }

    /**
     * 槽位堆叠上限：可进/可出的槽按「物品自身上限 × 理论并行数 B」倍增，不可堆叠物品保持 1，
     * 其余槽使用 {@value #DEFAULT_SLOT_LIMIT}。子类可覆写以表达个别槽位的特殊语义。
     */
    protected int batchSlotLimitFor(int slot, ItemStack candidate) {
        IngredientType type = slotType(slot);
        if (!type.canIn() && !type.canOut()) {
            return DEFAULT_SLOT_LIMIT;
        }
        // 空槽查询时无从得知物品上限，按 64×B 预留；真正插入时会带 candidate 再算一次。
        int maxStackSize = candidate.isEmpty() ? DEFAULT_SLOT_LIMIT : Math.max(1, candidate.getMaxStackSize());
        if (maxStackSize <= 1) {
            return 1;
        }
        return (int) Math.min((long) maxStackSize * getTheoreticalBatchSize(), Integer.MAX_VALUE);
    }

    // ───── ldlib2 NBT: 确保反序列化前 handler 已初始化 ─────
    @Override
    protected void loadAdditional(ValueInput input) {
        initMachine();
        super.loadAdditional(input);
    }

    /**
     * Whether this machine has upgrade slots at all (fixed capability).
     * Controls whether {@link #buildMachineUI} adds the 6 upgrade slot UI.
     * <p>
     * Override to {@code false} for machines that cannot accept upgrades
     * (e.g. Cell, CreativeCell, AbstractChannel). Normal machines and engines
     * inherit the default {@code true} — their 6 slots are always shown.
     */
    public boolean supportsUpgradeSlots() {
        return true;
    }

    public boolean hasUpgrade() {
        if (upgradeHandler == null) return false;
        for (int i = 0; i < upgradeHandler.getSlots(); i++) {
            if (!upgradeHandler.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    public boolean hasUpgrade(Class<? extends UpgradeItem> upgradeClass) {
        if (upgradeHandler == null) return false;
        for (int i = 0; i < upgradeHandler.getSlots(); i++) {
            ItemStack stack = upgradeHandler.getStackInSlot(i);
            if (stack.isEmpty() || !upgradeClass.isInstance(stack.getItem())) continue;
            UpgradeDefinition def = UpgradeDefinitions.definition(stack);
            if (def != null && def.category() == UpgradeCategory.SPECIALIZATION
                    && activeSpecialization != null
                    && !activeSpecialization.stackingKey().equals(def.stackingKey())) {
                continue;
            }
            return true;
        }
        return false;
    }

    /**
     * 当前生效升级中是否含有指定行为 id（不带命名空间的路径自动补 kenergyengineering）。
     * 行为可以来自数据包定义，也可以来自旧内核/附属自定义行为；不再依赖具体升级子类。
     */
    public boolean hasBehavior(String behaviorPath) {
        if (upgradeHandler == null) return false;
        for (int i = 0; i < upgradeHandler.getSlots(); i++) {
            ItemStack stack = upgradeHandler.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            UpgradeDefinition def = UpgradeDefinitions.definition(stack);
            if (def == null) continue;
            if (def.category() == UpgradeCategory.SPECIALIZATION && activeSpecialization != null
                    && !activeSpecialization.stackingKey().equals(def.stackingKey())) {
                continue;
            }
            if (activeDefinitionMatches(def, behaviorPath)) return true;
        }
        return false;
    }

    public @Nullable JsonObject behaviorParams(String behaviorPath) {
        if (upgradeHandler == null) return null;
        for (int i = 0; i < upgradeHandler.getSlots(); i++) {
            ItemStack stack = upgradeHandler.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            UpgradeDefinition def = UpgradeDefinitions.definition(stack);
            if (def == null) continue;
            if (def.category() == UpgradeCategory.SPECIALIZATION && activeSpecialization != null
                    && !activeSpecialization.stackingKey().equals(def.stackingKey())) {
                continue;
            }
            if (activeDefinitionMatches(def, behaviorPath)) {
                var list = def.behaviorsOf(behaviorPath);
                if (!list.isEmpty()) return list.getFirst().params();
            }
        }
        return null;
    }

    public double behaviorDouble(String behaviorPath, String key, double fallback) {
        return UpgradeBehaviors.readDouble(behaviorParams(behaviorPath), key, fallback);
    }

    public int behaviorInt(String behaviorPath, String key, int fallback) {
        return UpgradeBehaviors.readInt(behaviorParams(behaviorPath), key, fallback);
    }

    private static boolean activeDefinitionMatches(UpgradeDefinition def, String behaviorPath) {
        if (behaviorPath.contains(":")) {
            return def.hasBehavior(behaviorPath);
        }
        return def.hasBehavior("kenergyengineering:" + behaviorPath);
    }

    private boolean isDefinitionApplicable(UpgradeDefinition def, ItemStack stack) {
        if (def.effect().batch() > 0 && !supportsBatch()) return false;
        for (UpgradeBehaviorInstance behavior : def.behaviors()) {
            var handler = UpgradeBehaviors.get(behavior.type());
            if (handler == null || !handler.canApply(this, behavior.params())) return false;
        }
        if (!def.onlyMachines().isEmpty()) {
            boolean any = false;
            for (String ref : def.onlyMachines()) {
                if (KERMachines.matchesRef(getBlockState(), ref) || isType(ref)) {
                    any = true;
                    break;
                }
            }
            if (!any) return false;
        }
        for (String ref : def.excludeMachines()) {
            if (KERMachines.matchesRef(getBlockState(), ref) || isType(ref)) return false;
        }
        // 兼容没有 DataMap 条目的旧 UpgradeItem：保留其 Java canApply 能力判定。
        if (UpgradeDefinitions.definitionId(stack.getItem()) == null && stack.getItem() instanceof UpgradeItem legacy
                && !legacy.canApply(this)) {
            return false;
        }
        return true;
    }

    public boolean hasSideBar() {
        return true;
    }

    /**
     * {@code machine.energyMultiplier} 是否作用于本机的 FE/t。
     * 引擎（发电端）与能量单元（充放电中转）的额定值属于产能/传输规格，不参与耗能倍率，
     * 否则同一份燃料或电池在倍率变化时会改变峰值功率或传输速率。
     */
    /** 是否为引擎/发电类机器（产能倍率与产能接收上限适用于这些机器）。 */
    public boolean isGenerationMachine() {
        return switch (machineType()) {
            case MachineType.GENERATOR,
                 MachineType.ENGINE_SOLAR,
                 MachineType.ENGINE_EXTRACTION,
                 MachineType.ENGINE_METAL,
                 MachineType.ENGINE_BIOMASS -> true;
            default -> false;
        };
    }

    public boolean appliesGlobalEnergyMultiplier() {
        return switch (machineType()) {
            case MachineType.GENERATOR,
                 MachineType.ENGINE_SOLAR,
                 MachineType.ENGINE_EXTRACTION,
                 MachineType.ENGINE_METAL,
                 MachineType.ENGINE_BIOMASS,
                 MachineType.CELL,
                 MachineType.CREATIVE_CELL -> false;
            default -> true;
        };
    }

    /**
     * 本机当前的数据包调优（{@code machine_tuning} DataMap）；没有条目时为全 1.0。
     */
    public MachineTuning machineTuning() {
        if (level == null || isRemoved()) return MachineTuning.DEFAULT;
        return KERDataMaps.tuning(getBlockState());
    }

    /** 全局容量倍率 × 本机 DataMap 容量倍率。 */
    public double effectiveCapacityMultiplier() {
        return MachineConfigMath.effectiveMultiplier(
                ConfigHolder.baseEnergyCapacityMultiplier(), machineTuning().capacityMultiplier());
    }

    /** 全局耗能倍率 × 本机 DataMap 耗能倍率；引擎与能量单元不吃耗能倍率。 */
    public double effectiveEnergyMultiplier() {
        if (!appliesGlobalEnergyMultiplier()) return 1.0;
        return MachineConfigMath.effectiveMultiplier(
                ConfigHolder.energyMultiplier(), machineTuning().energyMultiplier());
    }

    /** 全局产能倍率 × 本机 DataMap 产能倍率；只对引擎有意义。 */
    public double effectiveGenerationMultiplier() {
        return MachineConfigMath.effectiveMultiplier(
                ConfigHolder.generationMultiplier(), machineTuning().generationMultiplier());
    }

    /**
     * @return base FE/t with power multiplier and effective consumption multiplier applied,
     *         WITHOUT batch/lockedB.
     */
    public int getActualEfficiency() {
        if (!appliesGlobalEnergyMultiplier()) return efficientIn;
        return MachineConfigMath.scaleConsumption(efficientIn, effectiveEnergyMultiplier());
    }

    public double getActualEfficiencyPercent() {
        return 1.0;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean a) {
        if (active == a) return;
        active = a;
        if (level != null) {
            BlockState state = getBlockState();
            // BE 已移除时不得回写方块状态，否则会把破坏位置重新写成未接入方块。
            if (isRemoved()) return;
            if (state.hasProperty(com.modularmc.ker.common.block.machine.BaseMachineBlock.ACTIVE) && state.getValue(com.modularmc.ker.common.block.machine.BaseMachineBlock.ACTIVE) != a) {
                level.setBlock(worldPosition,
                        state.setValue(com.modularmc.ker.common.block.machine.BaseMachineBlock.ACTIVE, a), Block.UPDATE_ALL);
            }
        }
        markDirty();
    }

    public void setFacing(Direction direction) {
        if (direction == null) return;
        int value = direction.get3DDataValue();
        if (facingVal == value) return;
        facingVal = value;
        if (level != null) {
            BlockState state = getBlockState();
            if (state.hasProperty(com.modularmc.ker.common.block.machine.HorizontalMachineBlock.FACING) && direction.getAxis().isHorizontal()) {
                level.setBlock(worldPosition,
                        state.setValue(com.modularmc.ker.common.block.machine.HorizontalMachineBlock.FACING, direction), Block.UPDATE_ALL);
            } else if (state.hasProperty(com.modularmc.ker.common.block.machine.DirectionalMachineBlock.FACING)) {
                level.setBlock(worldPosition,
                        state.setValue(com.modularmc.ker.common.block.machine.DirectionalMachineBlock.FACING, direction), Block.UPDATE_ALL);
            }
        }
        markDirty();
    }

    /**
     * 机器朝向：优先读方块状态的 FACING 属性（与方块实际朝向一致，权威）。
     * 无 FACING 属性时回退到 {@link #facingVal}（持久化镜像，供 GUI/恢复使用）。
     * <p>
     * 修复：放置时方块 FACING 由 {@code getStateForPlacement} 设为玩家朝向反方向，
     * 但 facingVal 默认 NORTH 且未同步，导致面配置/工作范围与方块朝向脱节。
     * 统一以方块状态为权威朝向。
     */
    public Direction getFacing() {
        BlockState state = getBlockState();
        if (state.hasProperty(com.modularmc.ker.common.block.machine.HorizontalMachineBlock.FACING)) {
            Direction d = state.getValue(com.modularmc.ker.common.block.machine.HorizontalMachineBlock.FACING);
            // 同步镜像字段，保持 GUI/持久化一致
            facingVal = d.get3DDataValue();
            return d;
        }
        if (state.hasProperty(com.modularmc.ker.common.block.machine.DirectionalMachineBlock.FACING)) {
            Direction d = state.getValue(com.modularmc.ker.common.block.machine.DirectionalMachineBlock.FACING);
            facingVal = d.get3DDataValue();
            return d;
        }
        return Direction.from3DDataValue(facingVal);
    }

    /**
     * 把六面配置从 {@code from} 朝向的逻辑面整体旋转到 {@code to} 朝向。
     * <p>
     * 面配置按世界方向存储（capability 查询直接用 Direction），GUI 与拆卸重放都以
     * 「机器正面」为逻辑基准。机器被拆下换方向重放时，必须把旧朝向的逻辑面映射到新朝向，
     * 否则「正面」会跑到世界北面去。
     */
    private void rotateFaceModes(Direction from, Direction to) {
        int[] energy = new int[6];
        int[] item = new int[6];
        int[] fluid = new int[6];
        for (Direction oldDir : Direction.values()) {
            Direction newDir = faceForLogicalSide(to, logicalSideForFace(from, oldDir));
            if (newDir == null) {
                continue;
            }
            int newIndex = newDir.get3DDataValue();
            energy[newIndex] = energyFaceMode.getOrDefault(oldDir, initialFaceModeEnergy());
            item[newIndex] = itemFaceMode.getOrDefault(oldDir, initialFaceModeItem());
            fluid[newIndex] = fluidFaceMode.getOrDefault(oldDir, initialFaceModeFluid());
        }
        for (Direction direction : Direction.values()) {
            int index = direction.get3DDataValue();
            energyFaceMode.put(direction, energy[index]);
            itemFaceMode.put(direction, item[index]);
            fluidFaceMode.put(direction, fluid[index]);
        }
    }

    /**
     * 逻辑面编号 → 世界方向；编号为 0 前 / 1 后 / 2 左 / 3 右 / 4 上 / 5 下。
     *
     * <p>
     * 任意朝向都是<b>双射</b>（六个方向互不重复），包括频道这类六向方块朝上/朝下的情形：
     * 竖直朝向以北方为向上参考，左右按水平叉积补齐，不能直接套用水平朝向的上下方向。
     */
    @Nullable
    public static Direction faceForLogicalSide(Direction facing, int logicalSide) {
        // 朝上/朝下时没有屏幕意义上的「上」，固定取北方；水平朝向取世界 UP。
        Direction up = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
        // 左 = front × up：水平朝向等价于 facing.getClockWise()（Y 轴朝向调用它会抛异常）。
        Direction left = facing.getAxis() == Direction.Axis.Y ? (facing == Direction.UP ? Direction.WEST : Direction.EAST) : facing.getClockWise();
        return switch (logicalSide) {
            case 0 -> facing;
            case 1 -> facing.getOpposite();
            case 2 -> left;
            case 3 -> left.getOpposite();
            case 4 -> up;
            case 5 -> up.getOpposite();
            default -> null;
        };
    }

    /** 世界方向 → 逻辑面编号；{@link #faceForLogicalSide} 的逆映射，找不到时返回 -1。 */
    public static int logicalSideForFace(Direction facing, Direction direction) {
        for (int side = 0; side < 6; side++) {
            if (faceForLogicalSide(facing, side) == direction) {
                return side;
            }
        }
        return -1;
    }

    public int initialFaceModeEnergy() {
        // 普通机器是耗能方：默认「输入」——外部线缆/管道可塞电，但拿不走机器的工作电量。
        // 产能类（引擎 / 单元 / 创造单元）覆写为「输出」并开启能量页主动输出。
        return FaceOption.BE_IN;
    }

    public int initialFaceModeItem() {
        return FaceOption.BOTH;
    }

    public int initialFaceModeFluid() {
        return FaceOption.BOTH;
    }

    /** 初始主动输入开关（默认关闭）；需要默认主动搬运的子类覆写。 */
    public boolean initialActiveInput(int changeType) {
        return false;
    }

    /** 初始主动输出开关（默认关闭）；产能类能量页覆写为开启。 */
    public boolean initialActiveOutput(int changeType) {
        return false;
    }

    public boolean hasFaceCapabilityEnergy(@Nullable Direction side) {
        return true;
    }

    public boolean hasFaceCapabilityItem(@Nullable Direction side) {
        return true;
    }

    public boolean hasFaceCapabilityFluid(@Nullable Direction side) {
        return !tanks.isEmpty();
    }

    // ───── 面配置可选范围：由方块标签组合决定 ─────

    /**
     * 该面类型在此方块上是否存在，决定面板该页有没有「关闭」之外的可选模式。
     *
     * <p>
     * 只问「有没有这种资源」，与朝向/接入状态无关——频道方块的面能力要接入后才暴露，
     * 但玩家在未接入时也该能预配置面，故不走 {@link #hasFaceCapabilityFluid} 那套带 side 的门控。
     */
    protected boolean supportsFaceResource(int changeType) {
        return switch (changeType) {
            case FaceOption.TYPE_ENERGY -> energyStorage != null;
            case FaceOption.TYPE_ITEM -> itemHandler != null && itemHandler.getSlots() > 0;
            case FaceOption.TYPE_FLUID -> !tanks.isEmpty();
            default -> false;
        };
    }

    /** 公开查询该方块是否存在指定资源页，供 UI 默认页回落判定。 */
    public boolean hasFaceResource(int changeType) {
        return supportsFaceResource(changeType);
    }

    /**
     * 主动开关（主动输入/主动输出）是否允许，默认允许；带
     * {@code kenergyengineering:no_active_face_energy} / {@code _item} / {@code _fluid} 的方块被去除。
     */
    protected boolean allowsActiveFace(int changeType) {
        BlockState state = getBlockState();
        return switch (changeType) {
            case FaceOption.TYPE_ENERGY -> !state.is(KERTags.NO_ACTIVE_FACE_ENERGY);
            case FaceOption.TYPE_ITEM -> !state.is(KERTags.NO_ACTIVE_FACE_ITEM);
            case FaceOption.TYPE_FLUID -> !state.is(KERTags.NO_ACTIVE_FACE_FLUID);
            default -> false;
        };
    }

    /** 该资源页能否打开主动开关：有这种资源，且方块标签未收回该资源的主动面。 */
    public boolean allowsFaceActiveSwitch(int changeType) {
        return supportsFaceResource(changeType) && allowsActiveFace(changeType);
    }

    /**
     * 该面模式在这个方向上是否有实际用途——按设备功能性判定，与方块标签无关。
     *
     * <p>
     * 四个状态归成两种能力：<b>向内</b>（{@code BE_IN} 外部塞入、{@code BOTH} 的收侧）
     * 要求设备有可进项；<b>向外</b>（{@code BE_OUT} 外部抽取、{@code BOTH} 的发侧）要求设备有可出项。
     * 主动输入/主动输出是页级开关，只修饰已含对应方向的面状态，不单独进入轮换。
     */
    protected boolean supportsFaceDirection(int changeType, int mode) {
        boolean needIn = FaceOption.hasInput(mode);
        boolean needOut = FaceOption.hasOutput(mode);
        if (!needIn && !needOut) {
            return true; // OFF 不需要任何方向能力
        }
        return switch (changeType) {
            case FaceOption.TYPE_ENERGY -> (!needIn || canPullEnergy()) && (!needOut || canExternalExtract());
            case FaceOption.TYPE_ITEM -> (!needIn || hasItemSlot(false)) && (!needOut || hasItemSlot(true));
            case FaceOption.TYPE_FLUID -> (!needIn || hasTank(false)) && (!needOut || hasTank(true));
            default -> false;
        };
    }

    /** 能量主动输入是否有意义：普通机器取电、能量单元充电；引擎是纯电源，灌电只会来回搬运。 */
    private boolean canPullEnergy() {
        if (!canExternalExtract()) {
            return true;
        }
        return machineType() == MachineType.CELL || machineType() == MachineType.CREATIVE_CELL;
    }

    /** 是否存在可进（{@code output=false}）/ 可出（{@code output=true}）的物品槽。 */
    private boolean hasItemSlot(boolean output) {
        if (itemHandler == null) {
            return false;
        }
        for (int slot = 0; slot < itemHandler.getSlots(); slot++) {
            IngredientType type = slotType(slot);
            if (output ? type.canOut() : type.canIn()) {
                return true;
            }
        }
        return false;
    }

    /** 是否存在可进（{@code output=false}）/ 可出（{@code output=true}）的流体罐。 */
    private boolean hasTank(boolean output) {
        for (int tank = 0; tank < tanks.size(); tank++) {
            IngredientType type = tankType(tank);
            if (output ? type.canOut() : type.canIn()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 面配置可选范围的类型级判定：关闭恒可选；其余三档要求该资源存在，且该方向在设备功能上有意义。
     * 写入路径请用带方向的 {@link #allowsFaceMode(Direction, int, int)}——本方法不看「这一面是不是入口」。
     */
    public final boolean allowsFaceMode(int changeType, int mode) {
        if (!FaceOption.isValid(mode)) {
            return false;
        }
        if (mode == FaceOption.OFF) {
            return true;
        }
        if (!supportsFaceResource(changeType)) {
            return false;
        }
        return supportsFaceDirection(changeType, mode);
    }

    /**
     * 方向级可选范围：在类型级 {@link #allowsFaceMode(int, int)} 之外再收一层
     * 「这一面是不是本设备的面入口」。
     */
    public final boolean allowsFaceMode(@Nullable Direction direction, int changeType, int mode) {
        if (!FaceOption.isValid(mode)) {
            return false;
        }
        if (direction != null && !supportsFaceOnSide(direction)) {
            return mode == FaceOption.OFF;
        }
        return allowsFaceMode(changeType, mode);
    }

    /** 该世界方向是否是本设备的面配置入口。默认六面都可配，共享存储型方块可收窄。 */
    protected boolean supportsFaceOnSide(Direction direction) {
        return true;
    }

    /**
     * 把面配置归一到可选集合内（非法项落回 {@link FaceOption#OFF}）。
     * 放在 {@link #initMachine()} 末尾执行——此时能力对象已建好，{@link #supportsFaceResource} 才能给出准确答案。
     */
    protected void normalizeFaceModes() {
        normalizeFaceMap(energyFaceMode, FaceOption.TYPE_ENERGY);
        normalizeFaceMap(itemFaceMode, FaceOption.TYPE_ITEM);
        normalizeFaceMap(fluidFaceMode, FaceOption.TYPE_FLUID);
        normalizeFaceActiveSwitches();
    }

    private void normalizeFaceMap(Map<Direction, Integer> map, int changeType) {
        for (Direction direction : Direction.values()) {
            int mode = map.getOrDefault(direction, FaceOption.OFF);
            if (!allowsFaceMode(direction, changeType, mode)) {
                map.put(direction, FaceOption.OFF);
            }
        }
    }

    /** 清掉不支持/被标签收回的页的主动开关位，防止读档或粘贴带入无效位。 */
    private int activeSwitchMask() {
        int mask = 0;
        for (int type = 0; type < FaceOption.TYPE_COUNT; type++) {
            mask |= FaceOption.activeInputBit(type) | FaceOption.activeOutputBit(type);
        }
        return mask;
    }

    private void normalizeFaceActiveSwitches() {
        int allowed = 0;
        for (int type = 0; type < FaceOption.TYPE_COUNT; type++) {
            if (allowsFaceActiveSwitch(type)) {
                allowed |= FaceOption.activeInputBit(type) | FaceOption.activeOutputBit(type);
            }
        }
        faceActiveSwitches &= allowed;
    }

    /** 该资源页的主动输入开关是否开启（含标签门控；GUI 客户端同样可读）。 */
    public boolean isFaceActiveInput(int changeType) {
        return changeType >= 0 && changeType < FaceOption.TYPE_COUNT && (faceActiveSwitches & FaceOption.activeInputBit(changeType)) != 0 && allowsActiveFace(changeType);
    }

    /** 该资源页的主动输出开关是否开启（含标签门控；GUI 客户端同样可读）。 */
    public boolean isFaceActiveOutput(int changeType) {
        return changeType >= 0 && changeType < FaceOption.TYPE_COUNT && (faceActiveSwitches & FaceOption.activeOutputBit(changeType)) != 0 && allowsActiveFace(changeType);
    }

    /** 直接写某资源页的主动开关位（RPC、连接器、拆卸恢复与测试共用，不含门控与同步）。 */
    public void setFaceActiveSwitch(int changeType, boolean output, boolean enabled) {
        if (changeType < 0 || changeType >= FaceOption.TYPE_COUNT) {
            return;
        }
        int bit = output ? FaceOption.activeOutputBit(changeType) : FaceOption.activeInputBit(changeType);
        faceActiveSwitches = enabled ? (faceActiveSwitches | bit) : (faceActiveSwitches & ~bit);
    }

    /**
     * 面配置（状态或主动开关）服务端写入后统一收口：标脏、唤醒重算 hasActiveFace、刷新镜像并推送客户端。
     * 调用方须保证在服务端线程执行（RPC / 物品使用 / 拆卸恢复都满足）。
     */
    public void onFaceConfigChanged() {
        setChanged();
        wakeForConfig();
        rebuildFaceData();
        syncAllFacesToClients();
    }

    /** 外部能否向该面写入能量：状态含输入（输入 / 输入输出）。 */
    protected boolean canReceiveEnergy(@Nullable Direction side) {
        if (!hasFaceCapabilityEnergy(side)) return false;
        if (side == null) return true;
        return FaceOption.allowsExternalInsert(energyFaceMode.getOrDefault(side, FaceOption.OFF));
    }

    /** 外部能否从该面取出能量：状态含输出（输出 / 输入输出）。 */
    protected boolean canExtractEnergy(@Nullable Direction side) {
        if (!hasFaceCapabilityEnergy(side)) return false;
        if (side == null) return true;
        return FaceOption.allowsExternalExtract(energyFaceMode.getOrDefault(side, FaceOption.OFF));
    }

    /** 物品面接收门控：状态含输入（输入 / 输入输出）即可被外部塞入。 */
    protected boolean canReceiveItem(@Nullable Direction side) {
        if (!hasFaceCapabilityItem(side)) return false;
        if (side == null) return true;
        return FaceOption.allowsExternalInsert(itemFaceMode.getOrDefault(side, FaceOption.OFF));
    }

    /** 物品面提取门控：状态含输出（输出 / 输入输出）即可被外部抽取。 */
    protected boolean canExtractItem(@Nullable Direction side) {
        if (!hasFaceCapabilityItem(side)) return false;
        if (side == null) return true;
        return FaceOption.allowsExternalExtract(itemFaceMode.getOrDefault(side, FaceOption.OFF));
    }

    /** 外部能否向该面写入流体：状态含输入（输入 / 输入输出）。 */
    protected boolean canReceiveFluid(@Nullable Direction side) {
        if (!hasFaceCapabilityFluid(side)) return false;
        if (side == null) return true;
        return FaceOption.allowsExternalInsert(fluidFaceMode.getOrDefault(side, FaceOption.OFF));
    }

    /** 外部能否从该面取出流体：状态含输出（输出 / 输入输出）。 */
    protected boolean canExtractFluid(@Nullable Direction side) {
        if (!hasFaceCapabilityFluid(side)) return false;
        if (side == null) return true;
        return FaceOption.allowsExternalExtract(fluidFaceMode.getOrDefault(side, FaceOption.OFF));
    }

    public boolean signalAllowRun() {
        if (level == null) return true;
        boolean power = level.hasNeighborSignal(worldPosition);
        return switch (redstoneMode) {
            case RedstoneMode.LOW -> !power;
            case RedstoneMode.HIGH -> power;
            default -> true;
        };
    }

    /**
     * @return theoretical batch size for infrastructure capacity scaling:
     *         max(1, min(1 + batch, 19)). Derived from installed upgrades,
     *         recalculable per tick. Used for storage/throughput amplification.
     */
    public int getTheoreticalBatchSize() {
        // 不支持并行运行的机器恒返回 1：全局倍率对它们只作用于速度与耗时，
        // 不能把堆叠 / 流体 / 储能的容量凭空放大。
        if (!supportsBatch()) return 1;
        int parallel = 1 + batch;
        int scaled = (int) Math.round(parallel * Math.max(1.0, batchMultiplier));
        return Math.max(1, Math.min(scaled, machineMaxBatch()));
    }

    /**
     * 按运行耗时倍率缩放一份配方的刻度：max(1, round(基础耗时 × durationMultiplier))。
     * 进程启动时用它锁定 maxProgress，周期内倍率漂移不影响已经开跑的这一份。
     */
    protected int scaledDuration(int baseTicks) {
        if (baseTicks <= 0) return 1;
        return Math.max(1, (int) Math.round(baseTicks * durationMultiplier));
    }

    /**
     * 按运行速度推进一次进度：返回本 tick 实际推进的进度。
     * 速度恒为自然数，所以一次推进就是整 N 格，不需要余数累积。
     */
    protected int advanceProgressBySpeed() {
        int step = Math.max(1, runSpeed);
        progress += step;
        return step;
    }

    /**
     * 容量结算：base × 并行数 × 全局倍率 k × 扩充卡倍率。
     * <p>
     * 支持并行的机器由 getTheoreticalBatchSize() 带上 k（B = (1 + Σ并行增) × k）；
     * 不支持的机器（细胞、能量单元）parallel 恒 1，这里单独补乘一次 k。
     * 用 long 结算后钳到 int 上限，避免 ×8 扩充叠 4 倍全局倍率时溢出。
     */
    protected int scaledCapacity(int base, double expansion) {
        if (base <= 0) return 0;
        double k = Math.max(1.0, batchMultiplier);
        double parallel = supportsBatch() ? getTheoreticalBatchSize() : 1.0;
        double extraK = supportsBatch() ? 1.0 : k;
        long scaled = Math.round(base * parallel * extraK * Math.max(0.1, expansion));
        return (int) Math.min(scaled, Integer.MAX_VALUE);
    }

    /**
     * Safe multiplication with long intermediate and int clamp.
     * Returns 0 if either operand is <= 0.
     */
    public static int safeMultiply(int a, int b) {
        if (a <= 0 || b <= 0) return 0;
        long result = (long) a * b;
        return (int) Math.min(result, Integer.MAX_VALUE);
    }

    public boolean energyAllowRun() {
        if (energyStorage == null) return false;
        // P3-T1a: When a batch is locked, check against total FE/t (baseFe × lockedB)
        // to prevent active=true flicker when stored >= baseFe but < totalFe.
        // When no lock is active, use base FE/t (preserves original behavior and
        // does not block photosyn accumulation).
        int baseFe = getActualEfficiency();
        int checkFe = hasLockedBatch() ? (int) Math.round((double) baseFe * getLockedBatchSize()) : baseFe;
        return switch (machineType()) {
            case com.modularmc.ker.api.option.MachineType.GENERATOR, com.modularmc.ker.api.option.MachineType.ENGINE_SOLAR, com.modularmc.ker.api.option.MachineType.ENGINE_EXTRACTION, com.modularmc.ker.api.option.MachineType.ENGINE_METAL, com.modularmc.ker.api.option.MachineType.ENGINE_BIOMASS -> energyStorage.getEnergyStored() + checkFe <= maxStorageEnergy;
            default -> energyStorage.getEnergyStored() >= checkFe;
        };
    }

    public final boolean canExternalExtract() {
        return switch (machineType()) {
            case com.modularmc.ker.api.option.MachineType.GENERATOR, com.modularmc.ker.api.option.MachineType.ENGINE_SOLAR, com.modularmc.ker.api.option.MachineType.ENGINE_EXTRACTION, com.modularmc.ker.api.option.MachineType.ENGINE_METAL, com.modularmc.ker.api.option.MachineType.ENGINE_BIOMASS, com.modularmc.ker.api.option.MachineType.CELL, com.modularmc.ker.api.option.MachineType.CREATIVE_CELL -> true;
            default -> false;
        };
    }

    /**
     * 旧档 {@code faceSemantics} 1 → 2 迁移的适用范围：只有「能量向外档位在新语义下不成立」的
     * 方块才需要把 {@code BOTH}/{@code OUT} 改写成 {@code BE_IN}。
     * <p>
     * 不能只看 {@link #canExternalExtract()}：频道这类共享存储两向都真实存在（覆写了
     * {@link #supportsFaceDirection}），改写会让旧档频道停止对外供电。按「这台设备到底有没有
     * 能量输出档位」判定，与面可选范围共用同一份事实。
     */
    private boolean migratesEnergyOutputToPassiveInput() {
        return !canExternalExtract() && !supportsFaceDirection(FaceOption.TYPE_ENERGY, FaceOption.BE_OUT);
    }

    // ───── 变更监听：内容变化同步唤醒/重算 ─────

    /** 升级槽内容变化：同步客户端（RPC 广播）+ 重算 baseData 并转全量 tick。 */
    private void onUpgradeChanged() {
        syncUpgradesToClients();
        setChanged();
        wakeForConfig();
    }

    /**
     * 服务端：全量推送 6 升级槽到追踪客户端。
     * LDLib2 客户端同步不发送 writeTileData 内容，升级槽须经 rpcToTracking 推送 ItemStack。
     */
    private void syncUpgradesToClients() {
        if (level == null || level.isClientSide() || upgradeHandler == null) {
            return;
        }
        int slots = upgradeHandler.getSlots();
        rpcToTracking("rpcSyncUpgradeData",
                upgradeHandler.getStackInSlot(0), upgradeHandler.getStackInSlot(1),
                upgradeHandler.getStackInSlot(2), upgradeHandler.getStackInSlot(3),
                upgradeHandler.getStackInSlot(4), slots > 5 ? upgradeHandler.getStackInSlot(5) : ItemStack.EMPTY);
    }

    /** 输入槽内容变化：写存档并立即唤醒，保证物品放入当 tick 开始加工。 */
    private void onItemHandlerChanged() {
        setChanged();
        wakeForInput();
    }

    /** 流体罐内容变化：同物品槽。 */
    private void onTankChanged() {
        setChanged();
        wakeForInput();
    }

    /** 储能变化：只写存档，不在这里唤醒（由 IDLE 路径做能量镜像）。 */
    private void onEnergyStorageChanged() {
        setChanged();
    }
    // ───── 待机状态机（1.21.1 对齐）─────
    public static final byte STATE_AWAKE = 0;
    public static final byte STATE_IDLE = 1;
    /** 安全网探针周期（tick）：指纹与事件都漏掉时兜底重评。 */
    public static final int IDLE_PROBE_TICKS = 40;

    /** 配方重载代际：数据包重载时自增，待机机器每 tick 只做一次 int 比较即可感知。 */
    private static volatile int RECIPE_GENERATION = 0;

    /** 数据包/配方重载后调用：让全部待机机器在下一 tick 重评。 */
    public static void bumpRecipeGeneration() {
        RECIPE_GENERATION++;
    }

    private byte runState = STATE_AWAKE;
    /** heavy 段（升级/容量/面/范围重算）是否需要执行。 */
    private boolean baseDataDirty = true;
    /** 上次 heavy 段使用的 machine.* 配置值，用于感知配置热重载。 */
    private double lastAppliedCapacityMultiplier = Double.NaN;
    private double lastAppliedEnergyMultiplier = Double.NaN;
    private double lastAppliedGenerationMultiplier = Double.NaN;
    private int idleProbeCountdown = 0;
    /** 6 面是否存在物品主动面（IN 拉取 / OUT 推出）。 */
    private boolean hasActiveFace = false;
    private long lastInputFingerprint = Long.MIN_VALUE;
    private int seenGeneration = -1;

    /** 输入侧变化（物品/流体/能量/红石）：不改机器参数，直接转全量 tick。 */
    protected void wakeForInput() {
        runState = STATE_AWAKE;
        idleProbeCountdown = 0;
    }

    /** 配置侧变化（升级/面/范围/红石模式/配方重载）：需要重算 baseData 并转全量 tick。 */
    protected void wakeForConfig() {
        baseDataDirty = true;
        runState = STATE_AWAKE;
        idleProbeCountdown = 0;
    }

    /** 进入待机：只由子类 process() 在「无任务且进度归零」时调用。 */
    protected void enterIdle() {
        runState = STATE_IDLE;
        idleProbeCountdown = idleProbePeriod();
        // 待机不采样耗能：清空滑动窗口，避免面板停留在进入待机前的平均值。
        Arrays.fill(energyUseSamples, 0);
        energyUseSampleIndex = 0;
        energyUseThisTick = 0;
        if (energyUse != 0) {
            energyUse = 0;
            setChanged();
        }
    }

    /** 安全网探针周期（tick）。扫描类机器的工作范围变化没有事件源，可覆写缩短。 */
    protected int idleProbePeriod() {
        return IDLE_PROBE_TICKS;
    }

    public boolean isIdle() {
        return runState == STATE_IDLE;
    }

    /**
     * 输入指纹：物品槽（含数据组件）+ 流体罐。
     * 用 ItemStack.hashCode() 覆盖「同实例改数量 / 改组件」；指纹变化即可能有活。
     */
    public long inputFingerprint() {
        long h = 0x9E3779B97F4A7C15L;
        if (itemHandler != null) {
            for (int i = 0, n = itemHandler.getSlots(); i < n; i++) {
                ItemStack s = itemHandler.getStackInSlot(i);
                h = h * 31 + (s.isEmpty() ? 0 : s.hashCode());
            }
        }
        for (int i = 0, n = tanks.size(); i < n; i++) {
            FluidStack f = tanks.get(i).getFluid();
            h = h * 31 + (f.isEmpty() ? 0 : (f.getFluid().hashCode() * 31 + f.getAmount()));
        }
        return h;
    }

    /** 重算 6 面 × 3 类是否存在机器主动面（面状态含对应方向且该页主动开关开启）。 */
    private void recomputeActiveFace() {
        boolean energyIn = isFaceActiveInput(FaceOption.TYPE_ENERGY);
        boolean energyOut = isFaceActiveOutput(FaceOption.TYPE_ENERGY);
        boolean itemIn = isFaceActiveInput(FaceOption.TYPE_ITEM);
        boolean itemOut = isFaceActiveOutput(FaceOption.TYPE_ITEM);
        boolean fluidIn = isFaceActiveInput(FaceOption.TYPE_FLUID);
        boolean fluidOut = isFaceActiveOutput(FaceOption.TYPE_FLUID);
        for (Direction d : Direction.values()) {
            if (FaceOption.isActive(energyFaceMode.getOrDefault(d, FaceOption.OFF), energyIn, energyOut) || FaceOption.isActive(itemFaceMode.getOrDefault(d, FaceOption.OFF), itemIn, itemOut) || FaceOption.isActive(fluidFaceMode.getOrDefault(d, FaceOption.OFF), fluidIn, fluidOut)) {
                hasActiveFace = true;
                return;
            }
        }
        hasActiveFace = false;
    }

    /**
     * 待机精简路径（基类骨架，子类 tick 调用）。
     *
     * @return true = 本 tick 已按待机路径处理完；false = 已被唤醒，调用方应立即走
     *         {@link #doBaseData()} + {@code process()}，保证唤醒与启动在同一 tick 内完成。
     */
    protected boolean idleTick() {
        if (runState != STATE_IDLE) return false;

        // ① 光合注能契约：无任务也要补能（未装卡时是一次 boolean 早退）
        injectPhotosynInIdle();

        // ② 主动 IO：只有存在主动面时才搬运；拉入会经 changeListener 直接唤醒
        if (hasActiveFace) {
            doActiveItemIo();
            doActiveFluidIo();
            doActiveEnergyIo();
            if (runState != STATE_IDLE) return false;
        }

        // ③ 能量镜像；储能跨过「至少能跑一份」门槛时唤醒
        if (energyStorage != null) {
            int stored = energyStorage.getEnergyStored();
            if (stored != energyStored) {
                int minRun = Math.max(1, getActualEfficiency());
                boolean crossedRunThreshold = energyStored < minRun && stored >= minRun;
                energyStored = stored;
                if (crossedRunThreshold) {
                    wakeForInput();
                    return false;
                }
            }
        }

        // ④ 输入指纹：变化即可能有活 → 同一 tick 转全量
        long fp = inputFingerprint();
        if (fp != lastInputFingerprint) {
            lastInputFingerprint = fp;
            wakeForInput();
            return false;
        }

        // ⑤ 配方重载代际
        if (seenGeneration != RECIPE_GENERATION) {
            seenGeneration = RECIPE_GENERATION;
            wakeForConfig();
            return false;
        }

        // ⑥ 安全网探针
        if (--idleProbeCountdown <= 0) {
            idleProbeCountdown = idleProbePeriod();
            wakeForInput();
            return false;
        }
        return true;
    }

    /** 每 tick 重算的低频 @DescSynced 字段：值比较后通知存档。 */
    private void pushLazyIfChanged() {
        // 26 的 @DescSynced 字段由 LDLib2 存储统一同步；这里只需维护持久化脏位。
        // 保留方法骨架，便于以后接入显式脏位推送。
    }

    public void doBaseData() {
        initMachine();
        // 放在 energyStorage 早退之前：自动 Y 轴是工作区事实，与能量是否就绪无关
        refreshAutoYExtent();
        if (energyStorage == null) return;

        // machine.* 配置与数据包 machine_tuning 热重载：
        // 容量倍率影响容量/速率，耗能倍率影响耗能端 FE/t，产能倍率影响引擎产出与燃料预算；
        // 任一有效倍率变化都需要重算 heavy 段（容量、速率与镜像）。首次进入时也会触发一次。
        double configuredCapacity = effectiveCapacityMultiplier();
        double configuredEnergy = effectiveEnergyMultiplier();
        double configuredGeneration = effectiveGenerationMultiplier();
        if (Double.compare(configuredCapacity, lastAppliedCapacityMultiplier) != 0
                || Double.compare(configuredEnergy, lastAppliedEnergyMultiplier) != 0
                || Double.compare(configuredGeneration, lastAppliedGenerationMultiplier) != 0) {
            lastAppliedCapacityMultiplier = configuredCapacity;
            lastAppliedEnergyMultiplier = configuredEnergy;
            lastAppliedGenerationMultiplier = configuredGeneration;
            wakeForConfig();
        }

        // heavy 段：升级效果 / 容量缩放 / 面镜像 / 范围钳制，只在被唤醒或配置变化时重算
        if (baseDataDirty) {
            baseDataDirty = false;
            doBaseDataHeavy();
        }
        doBaseDataFast();
    }

    /** 重算段：仅由事件或配置变化触发。 */
    private void doBaseDataHeavy() {
        resetUpgradeEffects();
        // ── Single apply: reset then apply exactly once per heavy cycle ──
        applyUpgradeEffects();

        int theoreticalB = getTheoreticalBatchSize();
        // 容量：base × 全局容量倍率 × 数据包本机倍率 × 并行数 × 全局倍率 k × 扩充卡倍率
        // 创造能量单元 initialEnergyStorage == Integer.MAX_VALUE，不参与容量倍率缩放。
        double configuredCapacityMultiplier = effectiveCapacityMultiplier();
        boolean scaleByBaseConfig = initialEnergyStorage != Integer.MAX_VALUE;
        int baseStorage = scaleByBaseConfig
                ? MachineConfigMath.scaleCapacity(initialEnergyStorage, configuredCapacityMultiplier)
                : initialEnergyStorage;
        int baseReceive = scaleByBaseConfig
                ? MachineConfigMath.scaleRate(initialEnergyReceive, configuredCapacityMultiplier)
                : initialEnergyReceive;
        int baseExtract = scaleByBaseConfig
                ? MachineConfigMath.scaleRate(initialEnergyExtract, configuredCapacityMultiplier)
                : initialEnergyExtract;
        int effectiveStorage = scaledCapacity(baseStorage, energyCapacityMultiplier);
        int effectiveReceive = safeMultiply(baseReceive, theoreticalB);
        if (isGenerationMachine()) {
            // 产能倍率/功率升级提高单 tick 产出时，接收上限必须至少覆盖实际产出，否则产出会被储能入口截断。
            effectiveReceive = Math.max(effectiveReceive, safeMultiply(getActualEfficiency(), theoreticalB));
        }
        int effectiveExtract = Math.max(
                safeMultiply(baseExtract, theoreticalB),
                safeMultiply(efficientIn, theoreticalB));

        energyStorage.setCapacity(effectiveStorage);
        energyStorage.setMaxReceive(effectiveReceive);
        energyStorage.setMaxExtract(effectiveExtract);

        maxStorageEnergy = effectiveStorage;
        maxReceiveEnergy = effectiveReceive;
        maxExtractEnergy = effectiveExtract;

        // ── Stream: Unlimited energy transfer overrides rate limits ──
        if (hasUnlimitedEnergyTransfer()) {
            maxReceiveEnergy = Integer.MAX_VALUE;
            maxExtractEnergy = Integer.MAX_VALUE;
            energyStorage.setMaxReceive(Integer.MAX_VALUE);
            energyStorage.setMaxExtract(Integer.MAX_VALUE);
        }

        // 流体容量批量缩放：每 tank 按自身 initialCapacity 独立缩放
        if (!tanks.isEmpty()) {
            for (var tank : tanks) {
                int effectiveFluidCapacity = scaledCapacity(
                        machineStats().fluidCapacityOr(tank.getInitialCapacity()), fluidCapacityMultiplier);
                tank.setCapacity(Math.max(effectiveFluidCapacity, tank.getFluidAmount()));
            }
        }

        if (energyStorage.getEnergyStored() > maxStorageEnergy) {
            energyStorage.setEnergy(maxStorageEnergy);
        }

        // 范围升级卸下后 cap 变小、旧档半径低于 1、偏移超出同轴范围：收回合法区间
        clampAdjustFields();

        // ── Sync face maps to arrays for client (server-authoritative mirror) ──
        if (rebuildFaceData()) {
            syncAllFacesToClients();
        }
        recomputeActiveFace();
    }

    /** 每 tick 段：镜像值、主动物品 IO、首次全量同步。 */
    private void doBaseDataFast() {
        progress = Math.max(progress, 0);

        if (energyStorage.getEnergyStored() > maxStorageEnergy) {
            energyStorage.setEnergy(maxStorageEnergy);
        }
        energyStored = energyStorage.getEnergyStored();
        maxEnergyStored = maxStorageEnergy;
        energyRec = maxReceiveEnergy;
        energyExt = maxExtractEnergy;
        int actualEfficiency = getActualEfficiency();
        eff = actualEfficiency;
        itemRec = maxReceiveItem;
        itemExt = maxExtractItem;
        fluidRec = maxReceiveFluid;
        fluidExt = maxExtractFluid;
        upgSize = MAX_UPGRADE_SLOTS;
        effAuc = actualEfficiency;
        energyUse = rollEnergyUseSample();
        energyUseMax = safeMultiply(safeMultiply(getActualEfficiency(), getTheoreticalBatchSize()), energyUseMaxFactor());
        pushLazyIfChanged();

        // ── 主动 IO：面状态含对应方向 + 页级主动开关开启（无速率上限，每次尽力搬空）──
        if (hasActiveFace) {
            doActiveItemIo();
            doActiveFluidIo();
            doActiveEnergyIo();
        }
    }

    // ───── 范围显示（Range Display）─────

    /**
     * 有工作生效范围的机器应覆写此方法返回其工作范围（AABB 列表，世界坐标）。
     * 无范围/默认返回空列表 → 不渲染。
     * <p>
     * 已覆写机器：模拟信标（AABB 球形）、采矿场（水平方形向下）、种植站（背面方形）、
     * 生物啃噬者（背面方形+高度层）、破坏机/成型机（朝向条带：B 格深×宽轴）、冷却机（正面一格）。
     * <p>
     * 由客户端 {@code RangeDisplayBER} 读取用于渲染线框（客户端 BlockEntityRenderer，
     * 参考 just-dire-things 的 AreaAffectingBER）。服务端不渲染粒子，仅提供数据。
     */
    public List<AABB> getRangeBoxes() {
        return java.util.Collections.emptyList();
    }

    /**
     * C→S：切换范围显示开关（GUI 按钮调用）。
     * 同其它 RPC：C→S 方向服务端执行时 sender 为 ofClient(player)（isRemote()=true）。
     */
    @RPCMethod
    public void rpcToggleRangeVisible(RPCSender sender) {
        if (sender.isRemote()) {
            rangeVisible = !rangeVisible;
            setChanged();
        }
    }

    /**
     * C→S：切换是否应用工具/武器附魔（采矿场/破坏器/啃噬者按钮）。
     * 同其它 RPC：C→S 方向服务端执行时 sender 为 ofClient(player)（isRemote()=true）。
     */
    @RPCMethod
    public void rpcToggleUseEnchantments(RPCSender sender) {
        if (sender.isRemote()) {
            useEnchantments = !useEnchantments;
            setChanged();
        }
    }

    // ───── 范围调节面板：服务端模型（1.21.1 对齐）─────

    /** 是否接入范围调节面板：默认不注册，由带范围的机型覆写。 */
    @Override
    public boolean supportsRangeAdjust() {
        return false;
    }

    /** 无升级时每轴可设上限（半单位）：机型按自己的初始跨度覆写，范围升级每张再 ×2。 */
    protected int baseRangeCap() {
        return ADJUST_BASE_CAP;
    }

    /** 指定行是否只读：Y 轴自动的设备仅锁住 Y 半径；偏移三行保持可调。 */
    public boolean isAdjustRowLocked(int row) {
        return autoYRange() && row == ADJUST_ROW_RANGE_Y;
    }

    /** 只读行仍保留按钮（不隐藏、不改色），仅悬停提示并由服务端拒绝；默认一律显示。 */
    public boolean hidesAdjustRowButton(int row) {
        return false;
    }

    /** 工作盒中心 X：机器自身 + X 偏移。 */
    public int adjustCenterX() {
        return worldPosition.getX() + offsetX;
    }

    public int adjustCenterZ() {
        return worldPosition.getZ() + offsetZ;
    }

    /** 每轴跨度（方块数）= range 半单位值；range=1 只有 1 格，range=16 为 16 格。 */
    public int adjustSpanX() {
        return Math.max(1, rangeX);
    }

    public int adjustSpanY() {
        return Math.max(1, rangeY);
    }

    public int adjustSpanZ() {
        return Math.max(1, rangeZ);
    }

    /** 盒边界（闭区间）：以中心向正负对称取整展开，奇数跨度时西/北/下层少一格。 */
    public int adjustMinX() {
        return adjustCenterX() - (adjustSpanX() - 1) / 2;
    }

    public int adjustMaxX() {
        return adjustMinX() + adjustSpanX() - 1;
    }

    public int adjustMinZ() {
        return adjustCenterZ() - (adjustSpanZ() - 1) / 2;
    }

    public int adjustMaxZ() {
        return adjustMinZ() + adjustSpanZ() - 1;
    }

    public int adjustMinY() {
        if (autoYRange()) {
            int lo = level == null ? Integer.MIN_VALUE : level.getMinY();
            int hi = level == null ? Integer.MAX_VALUE : level.getMaxY();
            int minY = Math.min(autoRangeMinY(), autoRangeMaxY()) + offsetY;
            return Math.max(lo, Math.min(hi, minY));
        }
        int cy = worldPosition.getY() + offsetY;
        return cy - (adjustSpanY() - 1) / 2;
    }

    public int adjustMaxY() {
        if (autoYRange()) {
            int lo = level == null ? Integer.MIN_VALUE : level.getMinY();
            int hi = level == null ? Integer.MAX_VALUE : level.getMaxY();
            int maxY = Math.max(autoRangeMinY(), autoRangeMaxY()) + offsetY;
            int clampedMin = adjustMinY();
            return Math.max(clampedMin, Math.max(lo, Math.min(hi, maxY)));
        }
        return adjustMinY() + adjustSpanY() - 1;
    }

    /** 指定偏移行的可设上限（格）：等于同一轴的范围跨度，硬上限 ADJUST_RANGE_MAX。 */
    public int adjustOffsetCap(int row) {
        int range = switch (row) {
            case 3 -> adjustSpanX();
            case 4 -> autoYRange() ? Math.max(1, autoRangeMaxY() - autoRangeMinY() + 1) : adjustSpanY();
            case 5 -> adjustSpanZ();
            default -> ADJUST_RANGE_MAX;
        };
        return Math.min(ADJUST_RANGE_MAX, Math.max(1, range));
    }

    /** 范围调节面板驱动的工作盒；Y 自动接管的机型忽略 rangeY，但 offsetY 仍平移自动 Y 边界。 */
    public AdjustBounds adjustedBounds() {
        return new AdjustBounds(
                new BlockPos(adjustMinX(), adjustMinY(), adjustMinZ()),
                new BlockPos(adjustMaxX(), adjustMaxY(), adjustMaxZ()));
    }

    /** 工作盒的世界绝对坐标 AABB（方块边界），供范围线框预览。 */
    public AABB adjustedRangeBox() {
        var bounds = adjustedBounds();
        return new AABB(
                bounds.min().getX(), bounds.min().getY(), bounds.min().getZ(),
                bounds.max().getX() + 1, bounds.max().getY() + 1, bounds.max().getZ() + 1);
    }

    /**
     * 收尾钳位：范围钳 1..adjustRangeCap，偏移按同轴上上限收回。
     * 只在越界时写字段；Y 自动接管的机型不动 rangeY 但仍钳位 offsetY。
     */
    protected void clampAdjustFields() {
        int cap = Math.max(1, Math.min(ADJUST_RANGE_MAX, adjustRangeCap));
        if (rangeX < 1 || rangeX > cap) rangeX = Math.max(1, Math.min(rangeX, cap));
        if (rangeZ < 1 || rangeZ > cap) rangeZ = Math.max(1, Math.min(rangeZ, cap));
        if (!autoYRange() && (rangeY < 1 || rangeY > cap)) rangeY = Math.max(1, Math.min(rangeY, cap));
        int capX = adjustOffsetCap(3);
        if (offsetX < -capX || offsetX > capX) offsetX = Math.max(-capX, Math.min(offsetX, capX));
        int capY = adjustOffsetCap(4);
        if (offsetY < -capY || offsetY > capY) offsetY = Math.max(-capY, Math.min(offsetY, capY));
        int capZ = adjustOffsetCap(5);
        if (offsetZ < -capZ || offsetZ > capZ) offsetZ = Math.max(-capZ, Math.min(offsetZ, capZ));
    }

    /** 范围升级：把可调节半径上限按倍率放大，钳在硬上限内。 */
    @Override
    public void applyAdjustRangeCapMultiplier(int factor) {
        if (factor <= 0) return;
        adjustRangeCap = (int) Math.min(ADJUST_RANGE_MAX, (long) adjustRangeCap * factor);
    }

    /** GUI 读取指定行的当前值；越界行返回 0。 */
    public int adjustValue(int row) {
        return switch (row) {
            case 0 -> rangeX;
            case 1 -> rangeY;
            case 2 -> rangeZ;
            case 3 -> offsetX;
            case 4 -> offsetY;
            case 5 -> offsetZ;
            default -> 0;
        };
    }

    /** 面板显示值：半径行显示 0.5 步进的小数，偏移行显示整数格。 */
    public String adjustDisplayValue(int row) {
        int value = adjustValue(row);
        return row < 3 ? String.valueOf(value / 2.0) : Integer.toString(value);
    }

    /**
     * C→S：范围调节面板加减按钮。row 对应 ADJUST_FIELDS，delta 只允许 ±1；
     * mode：0 步进 ±1，1 直接到最大，-1 直接到最小。
     */
    @RPCMethod
    public void rpcAdjustRange(RPCSender sender, int row, int delta, int mode) {
        if (!sender.isRemote()) return;
        if (row < 0 || row >= ADJUST_FIELDS.length || (delta != 1 && delta != -1)) return;
        if (isAdjustRowLocked(row)) return;
        int current = adjustValue(row);
        boolean isRange = row < 3;
        int min = isRange ? 1 : -adjustOffsetCap(row);
        int max = isRange ? adjustRangeCap : adjustOffsetCap(row);
        int next = switch (mode) {
            case 1 -> max;
            case -1 -> min;
            default -> Math.max(min, Math.min(max, current + delta));
        };
        if (next == current) return;
        switch (row) {
            case 0 -> rangeX = next;
            case 1 -> rangeY = next;
            case 2 -> rangeZ = next;
            case 3 -> offsetX = next;
            case 4 -> offsetY = next;
            case 5 -> offsetZ = next;
            default -> {}
        }
        setChanged();
        // 工作区间变了：扫描类机器的 conditionStart 结果随之失效，必须重评。
        wakeForConfig();
    }

    /**
     * 返回用于掉落生成的工具：开关开启时返回真实工具（附魔生效），
     * 关闭时返回无附魔的工具副本（时运/精准等不生效）。
     * 供采矿场/破坏器在 {@code state.getDrops(lootBuilder)} 时使用。
     */
    protected ItemStack effectiveToolForDrops(ItemStack tool) {
        if (useEnchantments || tool.isEmpty()) {
            return tool;
        }
        // 移除全部附魔组件（Enchantments/数据组件中的附魔），保留工具本体
        ItemStack copy = tool.copy();
        copy.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        return copy;
    }

    /**
     * 尝试从光合供能（Syn）向本机储能注入 FE/t（由 {@link UpgradeConstants#SYN_PHOTOSYN_FE} 决定）。
     * <p>
     * 仅在以下条件同时满足时注入：
     * <ul>
     * <li>{@link #photosynInstalled} 为 true（已安装 LevelupSyn）</li>
     * <li>machine type 为 PROCESS 或 EFFECT（Syn 仅限这两类）</li>
     * <li>有效光照（{@link SkyLightHelper#hasEffectiveLight}）</li>
     * </ul>
     * <p>
     * 注入量固定为 {@value UpgradeConstants#SYN_PHOTOSYN_FE} FE/t，不受 B、powerMultiplier、batch 影响。
     * 满储时余量自然丢弃，不报错。
     * 不向相邻 capability 或网络 channel 推送能量。
     *
     * @return 实际注入的 FE 量（0-SYN_PHOTOSYN_FE），便于测试验证
     */
    protected int tryInjectPhotosynEnergy() {
        if (!photosynInstalled) return 0;
        // Use isType() so concrete machine types (FURNACE=10, PULVERIZER=11, BEACON=20, etc.)
        // that register as MACHINE_PROCESS/MACHINE_EFFECT via the isType switch are accepted,
        // while GENERATOR and other non-process/effect types are correctly rejected.
        // See CmMachineBlockEntity.isType() for the full type mapping.
        if (!(isType("MACHINE_PROCESS") || isType("MACHINE_EFFECT"))) {
            return 0;
        }
        if (energyStorage == null) return 0;
        if (!SkyLightHelper.hasEffectiveLight(level, worldPosition)) return 0;
        // Inject directly to internal storage — bypasses sided capability to ensure
        // the energy stays local and is NOT exported via the capability network.
        return energyStorage.receiveEnergy(UpgradeConstants.SYN_PHOTOSYN_FE, false);
    }

    /** 待机路径的光合注能入口。 */
    private void injectPhotosynInIdle() {
        tryInjectPhotosynEnergy();
    }

    // ───── 批处理锁定接口 (P1-T3a/b/c 共享) ─────

    /**
     * Pure calculation of B_actual from all dimensional constraints.
     * <p>
     * Takes the minimum across all constraints, capped at 19 (hard max).
     * Returns 0 if any constraint reduces B below 1 (cannot start).
     * <p>
     * This is a public static domain helper for testing — called by
     * {@link #validateAndLockB} during normal operation.
     * Delegates to {@link BatchMath#calculateBActual}.
     *
     * @param B_theory   theoretical B (= 1 + Σbatch_i)
     * @param B_byItems  item input dimension constraint
     * @param B_byFluids fluid input dimension constraint
     * @param B_byOutput output capacity dimension constraint
     * @param B_byEnergy energy dimension constraint
     * @return clamped B in 0..19, where 0 means cannot start
     */
    public static int calculateBActual(int B_theory, int B_byItems, int B_byFluids,
                                       int B_byOutput, int B_byEnergy) {
        return BatchMath.calculateBActual(B_theory, B_byItems, B_byFluids, B_byOutput, B_byEnergy);
    }

    /**
     * @return true if a batch lock is currently active (lockedB != 0)
     */
    public boolean hasLockedBatch() {
        return lockedB != 0;
    }

    /**
     * Clear the current batch lock and maxProgress lock. Called on operation
     * completion, identity change, or when operation can no longer continue.
     * After this call, {@link #hasLockedBatch()} returns false and
     * {@link #getLockedBatchSize()} returns 1 (the effective floor).
     */
    public void clearLockedBatch() {
        lockedB = 0;
        lockedMaxProgress = 0;
    }

    /**
     * Lock B for a new operation. Only call after {@link #calculateBActual}
     * or {@link #validateAndLockB} confirmed B >= 1.
     *
     * @param B the locked batch size (1..19)
     * @throws IllegalArgumentException if B <= 0
     */
    public void lockBatchForNewOperation(int B) {
        BatchMath.requirePositiveBatchSize(B);
        lockedB = Math.min(B, machineMaxBatch());
    }

    /**
     * @return locked batch size B_actual, minimum 1 (当 lockedB=0 时返回 1)
     */
    public int getLockedBatchSize() {
        return Math.max(1, lockedB);
    }

    /**
     * 外部推进进度（冷却器等）：默认作用于单流水线 {@code progress}。
     * 多流水线机器以后覆写此方法，把推进量分派到自己的各条流水线，
     * 避免只改到一台机器的单进度镜像上。
     */
    public void advanceProgress(int ticks) {
        progress = Math.min(maxProgress, progress + ticks);
        setChanged();
    }

    public int fuelTotalTicks() {
        return Math.max(0, fuelTicksTotal);
    }

    /** 已消耗 tick：按已耗 FE 占比折算，与燃料条填充比例同源。 */
    public int fuelDoneTicks() {
        int total = fuelTotalTicks();
        if (total <= 0 || maxFuel <= 0) return 0;
        int consumed = Math.max(0, maxFuel - fuel);
        long done = Math.round((double) total * consumed / maxFuel);
        return (int) Math.max(0, Math.min(total, done));
    }

    /** 单流水线进度比例；多流水线机器（熔炼机）按 lane 覆写。 */
    public double progressFraction(int lane) {
        if (lane >= 0) return 0;
        return maxProgress <= 0 ? 0 : Math.min(1.0, (double) progress / maxProgress);
    }

    /** 单流水线周期刻度；多流水线机器按 lane 覆写。 */
    public int progressTotalTicks(int lane) {
        return lane >= 0 ? 0 : Math.max(0, maxProgress);
    }

    /** 单流水线已完成刻度；多流水线机器按 lane 覆写。 */
    public int progressDoneTicks(int lane) {
        if (lane >= 0) return 0;
        return Math.max(0, Math.min(progressTotalTicks(lane), progress));
    }

    /**
     * @return true if maxProgress is locked (lockedMaxProgress != 0)
     */
    public boolean hasLockedMaxProgress() {
        return lockedMaxProgress != 0;
    }

    /**
     * Lock maxProgress at the start of a new operation.
     * Duration multiplier is captured at operation start and frozen
     * to prevent per-tick drift from upgrade recalculations.
     *
     * @param progress the max progress to lock (>= 1)
     */
    public void lockMaxProgressForNewOperation(int progress) {
        lockedMaxProgress = Math.max(1, progress);
    }

    /**
     * 计算并锁定 B_actual。按四维约束缩小 B 值，钳位 0..19。
     * 若 B_actual < 1 则返回 false 并清锁（调用方应 cancelStart）。
     *
     * @param B_theory   理论 B（= 1 + Σbatch_i）
     * @param B_byItems  物品输入维度约束
     * @param B_byFluids 流体输入维度约束
     * @param B_byOutput 输出容量维度约束
     * @param B_byEnergy 当前储能维度约束
     * @return true 如果 B ≥ 1 且已锁定；false 表示不可启动
     */
    protected boolean validateAndLockB(int B_theory, int B_byItems, int B_byFluids,
                                       int B_byOutput, int B_byEnergy) {
        int B = BatchMath.calculateBActual(B_theory, B_byItems, B_byFluids, B_byOutput, B_byEnergy, machineMaxBatch());
        if (B <= 0) {
            clearLockedBatch();
            return false;
        }
        lockBatchForNewOperation(B);
        return true;
    }

    /** 能量消耗滑动窗口长度（tick）：信息栏「当前能量消耗」按此取平均。 */
    private static final int ENERGY_USE_WINDOW = 5;
    private final int[] energyUseSamples = new int[ENERGY_USE_WINDOW];
    private int energyUseSampleIndex = 0;
    private int energyUseThisTick = 0;

    /** 单 tick 峰值能耗倍率：多流水线机器（熔炉三路）覆写为流水线数。 */
    protected int energyUseMaxFactor() {
        return 1;
    }

    /**
     * 记账本 tick 实际扣掉的能量（处理型/效果型机器在成功提取后调用）。
     * 不记账即视为本 tick 未消耗（停机、缺能、缺料），会随窗口滑出而归零。
     */
    protected void recordEnergyUse(int fe) {
        if (fe > 0) {
            energyUseThisTick += fe;
        }
    }

    /** 收口上一 tick 的采样、推进环形缓冲，返回窗口平均 FE/t。 */
    private int rollEnergyUseSample() {
        energyUseSamples[energyUseSampleIndex] = energyUseThisTick;
        energyUseSampleIndex = (energyUseSampleIndex + 1) % ENERGY_USE_WINDOW;
        energyUseThisTick = 0;
        long sum = 0;
        for (int sample : energyUseSamples) {
            sum += sample;
        }
        return (int) Math.min(Integer.MAX_VALUE, sum / ENERGY_USE_WINDOW);
    }

    // Slots
    public IngredientType slotType(int slot) {
        return IngredientType.IGNORE;
    }

    public boolean valid(int slot, ItemStack stack) {
        return true;
    }

    /**
     * 是否启用「同角色槽位内同一物品唯一」。电池仓、频道共享存储等合法占用多槽的机器
     * 可覆写返回 false；默认开启。按输入槽组与输出槽组分别去重，跨组互不影响。
     */
    protected boolean enforcesUniqueItemSlots() {
        return true;
    }

    /**
     * 插入校验总入口：子类 {@link #valid(int, ItemStack)} 钩子 + 同角色去重。
     * item handler 的 validator、面 capability、GUI mayPlace 都走这里；
     * 机器自身产出走 {@code setStackInSlot}/{@code grow}，不经此门。
     */
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (!valid(slot, stack)) return false;
        if (!enforcesUniqueItemSlots() || stack.isEmpty()) return true;
        var handler = itemHandler;
        if (handler == null) return true;
        IngredientType type = slotType(slot);
        if (!type.canIn() && !type.canOut()) return true;
        boolean inputGroup = type.canIn();
        for (int i = 0; i < handler.getSlots(); i++) {
            if (i == slot) continue;
            IngredientType other = slotType(i);
            if (inputGroup ? !other.canIn() : !other.canOut()) continue;
            if (ItemStack.isSameItem(handler.getStackInSlot(i), stack)) return false;
        }
        return true;
    }

    /**
     * 设备级升级白名单：默认全收，特定设备（能量单元）按族收窄。
     * 放入拦截与效果结算共用这一判定，避免出现「装不进却生效」或相反的错位。
     */
    public boolean acceptsUpgrade(UpgradeItem item) {
        return true;
    }

    /** 按数据包定义判断设备是否接收该升级；默认沿用旧 acceptsUpgrade 白名单。 */
    public boolean acceptsUpgrade(UpgradeDefinition definition, ItemStack stack) {
        if (stack.getItem() instanceof UpgradeItem legacy) {
            return acceptsUpgrade(legacy);
        }
        return true;
    }

    public boolean validUpgrade(int slot, ItemStack stack) {
        if (!supportsUpgradeSlots()) return false;
        if (slot < 0 || slot >= MAX_UPGRADE_SLOTS) return false;
        UpgradeDefinition def = UpgradeDefinitions.definition(stack);
        if (def == null) return false;
        if (!isDefinitionApplicable(def, stack)) return false;
        if (!acceptsUpgrade(def, stack)) return false;

        int sameKind = 0;
        int specializations = 0;
        int tiers = 0;
        // initMachine() 构造 handler 时本字段尚未赋值，需容忍 null
        if (upgradeHandler != null) {
            for (int i = 0; i < upgradeHandler.getSlots(); i++) {
                ItemStack other = upgradeHandler.getStackInSlot(i);
                if (other.isEmpty()) continue;
                UpgradeDefinition installed = UpgradeDefinitions.definition(other);
                if (installed == null) continue;
                if (installed.stackingKey().equals(def.stackingKey())) sameKind++;
                if (installed.category() == UpgradeCategory.SPECIALIZATION) specializations++;
                if (installed.category() == UpgradeCategory.TIER) tiers++;
            }
        }
        if (sameKind >= def.maxPerMachine()) return false;
        if (def.category() == UpgradeCategory.TIER && tiers > 0) return false;
        if (def.category() == UpgradeCategory.SPECIALIZATION && specializations > 0) return false;
        return true;
    }

    public IngredientType tankType(int tank) {
        return IngredientType.IGNORE;
    }

    public boolean valid(int slot, FluidStack stack) {
        return true;
    }

    protected void resetUpgradeEffects() {
        efficientIn = initialEfficientIn;
        maxStorageEnergy = initialEnergyStorage;
        maxReceiveEnergy = initialEnergyReceive;
        maxExtractEnergy = initialEnergyExtract;
        maxReceiveItem = initialItemReceive;
        maxExtractItem = initialItemExtract;
        maxReceiveFluid = initialFluidReceive;
        maxExtractFluid = initialFluidExtract;
        upgradeSize = MAX_UPGRADE_SLOTS;
        // 重置乘法模型字段
        durationMultiplier = 1.0;
        powerMultiplier = 1.0;
        runSpeed = 1;
        batchMultiplier = 1.0;
        batch = 0;
        // 容量倍率属于「重算段」的输入，卸载卡后必须回落 1，否则会残留上一轮的容量。
        energyCapacityMultiplier = 1.0;
        fluidCapacityMultiplier = 1.0;
        // 上限先回到设备自己的基础上限（machine_stats.range_cap 可覆盖），再由范围升级逐张 ×2 抬高。
        adjustRangeCap = Math.max(1, Math.min(ADJUST_RANGE_MAX,
                machineStats().rangeCapOr(baseRangeCap())));
        photosynInstalled = false;
        recipeMode = RECIPE_MODE_SMELTING;
        unlimitedEnergyTransfer = false;
        activeSpecialization = null;
        // NOTE: lockedB and lockedMaxProgress are NOT reset here —
        // batch/duration lock lifecycle is managed independently by
        // conditionStart/clearLockedBatch/lockBatchForNewOperation.
        // This prevents per-tick lock clearing (S1 fix).
    }

    /**
     * 三类别结算（每次 doBaseData 在重置后调用一次）：
     * 整合组件取最高档、独特组件取第一个、增益组件线性叠加。
     * 置入阶段已经拦住了第二张整合组件 / 独特组件卡，这里的「取最高档 / 取第一个」只是
     * 旧存档等绕过校验的多张残留的兜底。数值系数先汇总再一次写入，避免逐卡乘性累积。
     */
    protected void applyUpgradeEffects() {
        if (upgradeHandler == null) return;

        Map<Object, Integer> seen = new HashMap<>();
        List<UpgradeDefinition> applicableDefs = new ArrayList<>();
        List<ItemStack> applicableStacks = new ArrayList<>();
        for (int i = 0; i < upgradeHandler.getSlots(); i++) {
            ItemStack stack = upgradeHandler.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            UpgradeDefinition def = UpgradeDefinitions.definition(stack);
            if (def == null) continue;
            if (!isDefinitionApplicable(def, stack)) continue;
            if (!acceptsUpgrade(def, stack)) continue;
            int count = seen.merge(def.stackingKey(), 1, Integer::sum);
            if (count > def.maxPerMachine()) continue;
            applicableDefs.add(def);
            applicableStacks.add(stack);
        }

        UpgradeDefinition bestTier = null;
        UpgradeDefinition specialization = null;
        List<Integer> activeIndices = new ArrayList<>();
        Map<Identifier, List<Double>> channelInputs = new LinkedHashMap<>();
        StringBuilder signature = new StringBuilder();

        for (int idx = 0; idx < applicableDefs.size(); idx++) {
            UpgradeDefinition def = applicableDefs.get(idx);
            switch (def.category()) {
                case TIER -> {
                    if (bestTier == null || def.tier() > bestTier.tier()) bestTier = def;
                }
                case SPECIALIZATION -> {
                    if (specialization == null) specialization = def;
                }
                case MODIFIER -> {
                    collectEffectChannels(def.effect(), channelInputs);
                    activeIndices.add(idx);
                }
            }
        }
        if (bestTier != null) {
            collectEffectChannels(bestTier.effect(), channelInputs);
            activeIndices.add(applicableDefs.indexOf(bestTier));
        }
        activeSpecialization = specialization;

        // 逐通道按注册的合并规则结算；内置六通道沿用旧数值口径。
        Map<Identifier, Double> aggregated = new LinkedHashMap<>();
        for (Map.Entry<Identifier, List<Double>> entry : channelInputs.entrySet()) {
            Identifier channel = entry.getKey();
            var channelDef = UpgradeChannels.require(channel);
            double value = UpgradeChannels.aggregate(channel, entry.getValue());
            if (!UpgradeChannels.isIdentity(channelDef, value)) {
                aggregated.put(channel, value);
            }
        }
        appliedUpgradeChannels = Collections.unmodifiableMap(aggregated);

        double totalPower = Math.max(0.1, aggregated.getOrDefault(UpgradeChannels.POWER, 1.0));
        int speedAdd = (int) Math.round(aggregated.getOrDefault(UpgradeChannels.SPEED, 0.0));
        double duration = aggregated.getOrDefault(UpgradeChannels.DURATION, 1.0);
        int batchAdd = (int) Math.round(aggregated.getOrDefault(UpgradeChannels.BATCH, 0.0));
        double energyCapacity = aggregated.getOrDefault(UpgradeChannels.ENERGY_CAPACITY, 0.0);
        double fluidCapacity = aggregated.getOrDefault(UpgradeChannels.FLUID_CAPACITY, 0.0);
        double tierK = bestTier != null ? Math.max(1.0, bestTier.effect().channelValue(UpgradeChannels.POWER)) : 1.0;

        applyPowerMultiplier(totalPower);
        runSpeed = (int) Math.max(1, Math.round((1.0 + speedAdd) * tierK));
        applyDurationMultiplier(Math.max(0.05, duration));
        batchMultiplier = tierK;
        if (batchAdd > 0) applyBatchIncrease(batchAdd);

        energyCapacityMultiplier = Math.max(1.0, energyCapacity);
        fluidCapacityMultiplier = Math.max(1.0, fluidCapacity);

        List<UpgradeDefinition> applied = new ArrayList<>();
        for (int idx : activeIndices) {
            if (idx < 0) continue;
            UpgradeDefinition def = applicableDefs.get(idx);
            if (applied.contains(def)) continue;
            applied.add(def);
            applyDefinitionBehaviors(def);
        }
        if (specialization != null) {
            applyDefinitionBehaviors(specialization);
        }
        // 旧 UpgradeItem 子类（没有 DataMap 定义且未声明 behaviors）仍保留 Java effect 扩展入口。
        for (int idx : activeIndices) {
            ItemStack stack = applicableStacks.get(idx);
            UpgradeDefinition def = applicableDefs.get(idx);
            if (UpgradeDefinitions.definitionId(stack.getItem()) == null && def.behaviors().isEmpty()
                    && stack.getItem() instanceof UpgradeItem up) {
                up.effect(this);
            }
        }
        if (specialization != null) {
            int spIndex = applicableDefs.indexOf(specialization);
            if (spIndex >= 0) {
                ItemStack stack = applicableStacks.get(spIndex);
                if (UpgradeDefinitions.definitionId(stack.getItem()) == null && specialization.behaviors().isEmpty()
                        && stack.getItem() instanceof UpgradeItem up) {
                    up.effect(this);
                }
            }
        }

        upgradeSize = MAX_UPGRADE_SLOTS;
        efficientIn = Math.max(1, (int) Math.round(initialEfficientIn * powerMultiplier));

        for (ItemStack stack : applicableStacks) {
            Identifier itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            signature.append(itemId).append(';');
        }
        if (bestTier != null) signature.append("tier=").append(bestTier.tier()).append(';');
        if (specialization != null) signature.append("spec=").append(specialization.stackingKey()).append(';');
        notifyUpgradesChangedIfNeeded(signature.toString());
    }

    private static void collectEffectChannels(UpgradeEffect effect, Map<Identifier, List<Double>> out) {
        if (effect == null || effect.isNone()) return;
        for (Map.Entry<Identifier, Double> entry : effect.channels().entrySet()) {
            out.computeIfAbsent(entry.getKey(), k -> new ArrayList<>()).add(entry.getValue());
        }
    }

    private void applyDefinitionBehaviors(UpgradeDefinition def) {
        for (UpgradeBehaviorInstance behavior : def.behaviors()) {
            var handler = UpgradeBehaviors.get(behavior.type());
            if (handler != null) handler.apply(this, behavior.params());
        }
    }

    /**
     * All 6 upgrade slots are permanently unlocked.
     * The old slot-unlock system has been removed.
     */
    public int getUnlockedUpgradeSlots() {
        return MAX_UPGRADE_SLOTS;
    }

    // ───── P2 乘法模型 API 实现 (T1-T5) ─────

    @Override
    public void applyDurationMultiplier(double factor) {
        if (Double.isNaN(factor) || Double.isInfinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("Invalid duration multiplier: " + factor);
        }
        durationMultiplier *= factor;
    }

    @Override
    public void applyPowerMultiplier(double factor) {
        if (Double.isNaN(factor) || Double.isInfinite(factor) || factor <= 0) {
            throw new IllegalArgumentException("Invalid power multiplier: " + factor);
        }
        powerMultiplier *= factor;
    }

    @Override
    public void applyBatchIncrease(int increase) {
        if (increase < 0) {
            throw new IllegalArgumentException("Batch increase must be non-negative: " + increase);
        }
        batch += increase;
        // Cap Σbatch_i at maxBatch - 1 so B_theory never exceeds the machine's hard batch cap.
        int hardCap = Math.max(0, machineMaxBatch() - 1);
        if (batch > hardCap) batch = hardCap;
    }

    @Override
    public void applyPhotosyn() {
        if (photosynInstalled) return; // Safe idempotency — already installed
        photosynInstalled = true;
    }

    @Override
    public void setRecipeMode(int mode) {
        // P3: First-wins semantics — only allow transition from SMELTING.
        // The first special mode upgrade (Blast/Smoke) in slot order wins.
        // Subsequent calls (including the other special mode) are silently
        // ignored. Same-mode reapplication is harmless (no state drift).
        if (this.recipeMode == RECIPE_MODE_SMELTING) {
            this.recipeMode = mode;
        }
    }

    @Override
    public int getRecipeMode() {
        return this.recipeMode;
    }

    @Override
    public void setUnlimitedEnergyTransfer(boolean unlimited) {
        this.unlimitedEnergyTransfer = unlimited;
    }

    @Override
    public boolean hasUnlimitedEnergyTransfer() {
        return this.unlimitedEnergyTransfer;
    }

    // Capability access
    public IEnergyStorage getEnergyStorage(@Nullable Direction side) {
        if (energyStorage == null) {
            return null;
        }
        return new MachineEnergyWrapper(side);
    }

    /**
     * 机器能量侧面包装：面配置/信号门控应用于外部传输，同时实现
     * {@link EnergyDirectRestorable} 供事务回滚绕过门控直接恢复能量。
     */
    private final class MachineEnergyWrapper implements IEnergyStorage, EnergyDirectRestorable {

        private final Direction side;

        MachineEnergyWrapper(Direction side) {
            this.side = side;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (!signalAllowRun() || !canReceiveEnergy(side)) {
                return 0;
            }
            // 速率不限流：storage 的 maxReceive 恒为不限，实际由空余容量封顶
            return energyStorage.receiveEnergy(maxReceive, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (!canExternalExtract()) {
                return 0;
            }
            if (!signalAllowRun() || !canExtractEnergy(side)) {
                return 0;
            }
            return energyStorage.extractEnergy(maxExtract, simulate);
        }

        @Override
        public int getEnergyStored() {
            return signalAllowRun() || side == null ? energyStorage.getEnergyStored() : 0;
        }

        @Override
        public int getMaxEnergyStored() {
            return maxStorageEnergy;
        }

        @Override
        public boolean canExtract() {
            return canExternalExtract() && canExtractEnergy(side);
        }

        @Override
        public boolean canReceive() {
            return canReceiveEnergy(side);
        }

        // ── EnergyDirectRestorable：事务回滚绕过门控直接读写 ──

        @Override
        public int getEnergyDirect() {
            return energyStorage.getEnergyStored();
        }

        @Override
        public void setEnergyDirect(int energy) {
            energyStorage.setEnergy(energy);
        }
    }

    public IItemHandler getItemHandler(@Nullable Direction side) {
        if (itemHandler == null) return null;
        if (side == null) return itemHandler;
        // 实现 IItemHandlerModifiable：setStackInSlot 直通内层（绕过 side 门控），
        // 供 ItemHandlerResourceAdapter 事务回滚精确恢复——否则 simulate 探测真实变更后
        // revertToSnapshot 因非 modifiable 跳过，导致物品被 simulate 抽走/塞入无法还原（丢失/复制）。
        return new IItemHandlerModifiable() {

            @Override
            public int getSlots() {
                return itemHandler.getSlots();
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                // 直通内层（与 setStackInSlot 对称）：事务快照（createSnapshot）与回滚（revertToSnapshot）
                // 必须读写同一真实槽内容。若此处按 canExtractItem 门控返回 EMPTY，则 IN-only 面（只进不出）
                // 的 insert 事务快照被污染为全空，abort 回滚时 setStackInSlot(EMPTY) 会清空真实物品（丢失）。
                // 窥探语义让位于事务正确性；insert/extract 门控仍在，物品实际进出不受影响。
                return itemHandler.getStackInSlot(slot);
            }

            @Override
            public void setStackInSlot(int slot, ItemStack stack) {
                // 回滚语义：恢复到事务前全量状态，绕过 side 门控（事务前状态即合法存在）。
                // 注：该直通也为对外 capability 暴露了可写入口，是事务回滚所需与便利性权衡，已文档化。
                itemHandler.setStackInSlot(slot, stack);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (!signalAllowRun() || !canReceiveItem(side)) return stack;
                if (!slotType(slot).canIn() || !valid(slot, stack)) return stack;
                return insertItemIntoSlot(slot, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!signalAllowRun() || !canExtractItem(side) || !slotType(slot).canOut()) return ItemStack.EMPTY;
                // 速率不限流：只按面权限与槽位类型门控，数量由调用方决定
                return itemHandler.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return itemHandler.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slotType(slot).canIn() && valid(slot, stack) && itemHandler.isItemValid(slot, stack);
            }
        };
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (combinedFluidHandler == null && !tanks.isEmpty()) {
            combinedFluidHandler = createCombinedFluidHandler();
        }
        if (combinedFluidHandler == null) return null;
        if (side == null) return combinedFluidHandler;
        return new IFluidHandler() {

            @Override
            public int getTanks() {
                return combinedFluidHandler.getTanks();
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                // 观察读不设面权限门控（否则主动输出面在外部读取侧表现为空罐），
                // 抽取权限由 drain 单独门控
                return combinedFluidHandler.getFluidInTank(tank);
            }

            @Override
            public int getTankCapacity(int tank) {
                return combinedFluidHandler.getTankCapacity(tank);
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return tankType(tank).canIn() && valid(tank, stack) && combinedFluidHandler.isFluidValid(tank, stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                if (!signalAllowRun() || !canReceiveFluid(side)) return 0;
                return fillFluidRange(resource, action, true);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                if (!signalAllowRun() || !canExtractFluid(side)) return FluidStack.EMPTY;
                return drainFluid(resource, action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                if (!signalAllowRun() || !canExtractFluid(side)) return FluidStack.EMPTY;
                return drainFluid(maxDrain, action);
            }
        };
    }

    // ───── Fluid ResourceHandler (cached adapters for capability boundary) ─────

    /**
     * Returns a {@link ResourceHandler<FluidResource>} for the fluid capability boundary,
     * backed by {@link FluidHandlerResourceAdapter} with side-based permissions.
     *
     * <p>
     * Results are lazily cached: one unsided instance for {@code side == null},
     * and one per {@link Direction} for sided access. The cache is stable for the
     * lifetime of the block entity — the fields are never reset to null. All
     * adapters share the same {@link #tanks} list (no data copy) and evaluate
     * face mode and redstone signal dynamically through lambda suppliers, so
     * permission changes take effect on the next call without cache invalidation.
     *
     * @param side the direction, or null for unsided access
     * @return the cached ResourceHandler, or null if no tanks are available
     */
    public ResourceHandler<FluidResource> getFluidResourceHandler(@Nullable Direction side) {
        if (tanks.isEmpty()) return null;
        if (side == null) {
            if (fluidResourceHandler == null) {
                fluidResourceHandler = createFluidResourceHandler(null);
            }
            return fluidResourceHandler;
        }
        if (sidedFluidResourceHandlers == null) {
            sidedFluidResourceHandlers = new EnumMap<>(Direction.class);
        }
        return sidedFluidResourceHandlers.computeIfAbsent(side, this::createFluidResourceHandler);
    }

    /**
     * Creates a new {@link FluidHandlerResourceAdapter} for the given side.
     * Permissions: side==null → allowed; otherwise → signalAllowRun + face config.
     * Commit callback: {@link #markDirty()} (inherited from {@link CmBlockEntity}).
     */
    private FluidHandlerResourceAdapter createFluidResourceHandler(@Nullable Direction side) {
        return new FluidHandlerResourceAdapter(
                tanks,
                this::tankType,
                (index, stack) -> valid(index.intValue(), stack),
                () -> side == null || (signalAllowRun() && canReceiveFluid(side)),
                () -> side == null || (signalAllowRun() && canExtractFluid(side)),
                this::markDirty);
    }

    // ───── NBT ─────
    /** 4 态 + 每资源页主动开关的旧档迁移（semantics &lt; {@link #FACE_SEMANTICS_ACTIVE_SWITCHES}）。 */
    private void migrateLegacyFaceConfig(int semantics) {
        // 1) 旧版 BOTH 兼作「机器主动推送」→ 产能类机器的能量 BOTH 面改写为旧 OUT。
        if (semantics < FACE_SEMANTICS_PASSIVE && canExternalExtract()) {
            for (Direction direction : Direction.values()) {
                if (energyFaceMode.getOrDefault(direction, FaceOption.OFF) == FaceOption.LEGACY_BOTH) {
                    energyFaceMode.put(direction, FaceOption.LEGACY_OUT);
                }
            }
        }
        // 2) 能量「向外」档位只给产能类 → 耗能机器的旧 BOTH/OUT 保留有效半边旧 BE_IN。
        if (semantics < FACE_SEMANTICS_ENERGY_DIRECTIONS && migratesEnergyOutputToPassiveInput()) {
            for (Direction direction : Direction.values()) {
                int mode = energyFaceMode.getOrDefault(direction, FaceOption.OFF);
                if (mode == FaceOption.LEGACY_BOTH || mode == FaceOption.LEGACY_OUT) {
                    energyFaceMode.put(direction, FaceOption.LEGACY_BE_IN);
                }
            }
        }
        // 3) 旧 6 态折算为新 4 态：IN → BE_IN + 主动输入，OUT → BE_OUT + 主动输出。
        // 页级开关无法表达同一页内混合主动/被动面，出现 IN/OUT 即按该页开启对应主动开关。
        int mask = 0;
        mask |= migrateLegacyMap(energyFaceMode, FaceOption.TYPE_ENERGY);
        mask |= migrateLegacyMap(itemFaceMode, FaceOption.TYPE_ITEM);
        mask |= migrateLegacyMap(fluidFaceMode, FaceOption.TYPE_FLUID);
        faceActiveSwitches = mask;
    }

    private int migrateLegacyMap(Map<Direction, Integer> map, int changeType) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            int legacy = map.getOrDefault(direction, FaceOption.OFF);
            map.put(direction, FaceOption.migrateLegacyState(legacy));
            if (FaceOption.legacyNeedsActiveInput(legacy)) mask |= FaceOption.activeInputBit(changeType);
            if (FaceOption.legacyNeedsActiveOutput(legacy)) mask |= FaceOption.activeOutputBit(changeType);
        }
        return mask;
    }

    @Override
    protected void readTileData(ValueInput input) {
        if (energyStorage != null) energyStorage.setEnergy(input.getInt("energy").orElse(0));
        if (itemHandler != null) {
            // 使用自定义 oversized codec 支持超 99 堆叠（批量 64×B）持久化
            input.read("inventory", OversizedItemStackCodec.LIST_CODEC).ifPresent(stacks -> {
                for (int i = 0; i < Math.min(stacks.size(), itemHandler.getSlots()); i++) {
                    itemHandler.setStackInSlot(i, stacks.get(i));
                }
            });
        }
        if (upgradeHandler != null) {
            // 升级槽正常堆叠（≤64），沿用原生 codec
            input.read("upgrades", Codec.list(ItemStack.OPTIONAL_CODEC)).ifPresent(stacks -> {
                for (int i = 0; i < Math.min(stacks.size(), upgradeHandler.getSlots()); i++) {
                    upgradeHandler.setStackInSlot(i, stacks.get(i));
                }
            });
        }
        upgradeSize = MAX_UPGRADE_SLOTS; // Always 6; old upgrade_size NBT is ignored
        // Read old upgrade_size for forward compat (value discarded, always 6)
        input.getInt("upgrade_size").ifPresent(oldSize -> { /* ignored — all 6 slots always unlocked */ });
        // 仅真实存档/更新包应用面配置；GUI 空同步缺键时不能把 RPC 镜像重置为默认值。
        boolean hasFaceConfig = input.getInt("direEnergy" + Direction.NORTH.get3DDataValue()).isPresent();
        // 存档加载时 level 尚未绑定，按服务端存档处理；GUI 空同步只发生在已入世界的 BE。
        boolean clientSide = level != null && level.isClientSide();
        if (!clientSide || hasFaceConfig) {
            for (Direction direction : Direction.values()) {
                int idx = direction.get3DDataValue();
                energyFaceMode.put(direction, input.getInt("direEnergy" + idx).orElse(initialFaceModeEnergy()));
                itemFaceMode.put(direction, input.getInt("direItem" + idx).orElse(initialFaceModeItem()));
                fluidFaceMode.put(direction, input.getInt("direFluid" + idx).orElse(initialFaceModeFluid()));
            }
            // 扳手拆卸的物品会带着旧朝向的面配置重新放置。面配置按世界方向存储，
            // 若不按「旧朝向 → 新朝向」旋转，玩家换个方向摆放后面语义就整体错位。
            // 只跑一次：同一份 tag 若被重复应用，二次旋转会把配置拧回去。
            input.getInt("facingVal").ifPresent(savedFacingRaw -> {
                if (!faceRotationApplied) {
                    faceRotationApplied = true;
                    Direction savedFacing = Direction.from3DDataValue(savedFacingRaw);
                    Direction currentFacing = getFacing();
                    if (savedFacing != currentFacing) {
                        rotateFaceModes(savedFacing, currentFacing);
                    }
                }
            });
            // 面语义迁移：逐级补齐，每级只跑一次；版本 3 把旧 6 态折算为 4 态 + 页级主动开关。
            int semantics = input.getInt(FACE_SEMANTICS_KEY).orElse(0);
            if (semantics < FACE_SEMANTICS_ACTIVE_SWITCHES) {
                migrateLegacyFaceConfig(semantics);
            } else {
                faceActiveSwitches = input.getInt(FACE_ACTIVE_SWITCHES_KEY).orElse(0) & activeSwitchMask();
            }
            normalizeFaceModes();
            // 读档后立即重建 faceData 镜像与服务端状态
            rebuildFaceData();
            recomputeActiveFace();
        }
        loadSerializedHandlers(input);
        input.read("custom_state", Codec.unboundedMap(Codec.STRING, Codec.STRING))
                .ifPresent(customState::loadFromSave);

        // ── P5-T1: Old save compatibility — unconditional progress reset ──
        // Old NBT (pre-refactor) stored accumulated FE in progress/maxProgress.
        // A furnace recipe could be ~3000 FE — well below any tick-based threshold.
        // Without a schema version field to distinguish formats, the only safe
        // approach is to unconditionally clear progress/maxProgress on every load,
        // letting conditionStart() establish fresh tick-based values on the next cycle.
        // Inventory, energy storage, upgrades, and face config are preserved above.
        progress = 0;
        maxProgress = 0;
        // Clear runtime locks so conditionStart() re-initialises them
        lockedB = 0;
        lockedMaxProgress = 0;
    }

    @Override
    protected void writeTileData(ValueOutput output) {
        if (energyStorage != null) output.store("energy", Codec.INT, energyStorage.getEnergyStored());
        if (itemHandler != null) {
            var stacks = new java.util.ArrayList<ItemStack>();
            for (int i = 0; i < itemHandler.getSlots(); i++) {
                stacks.add(itemHandler.getStackInSlot(i));
            }
            // 使用自定义 oversized codec 支持超 99 堆叠（批量 64×B）持久化
            output.store("inventory", OversizedItemStackCodec.LIST_CODEC, stacks);
        }
        if (upgradeHandler != null) {
            var stacks = new java.util.ArrayList<ItemStack>();
            for (int i = 0; i < upgradeHandler.getSlots(); i++) {
                stacks.add(upgradeHandler.getStackInSlot(i));
            }
            output.store("upgrades", Codec.list(ItemStack.OPTIONAL_CODEC), stacks);
        }
        output.store("upgrade_size", Codec.INT, MAX_UPGRADE_SLOTS);
        for (Direction direction : Direction.values()) {
            int idx = direction.get3DDataValue();
            output.store("direEnergy" + idx, Codec.INT, energyFaceMode.getOrDefault(direction, initialFaceModeEnergy()));
            output.store("direItem" + idx, Codec.INT, itemFaceMode.getOrDefault(direction, initialFaceModeItem()));
            output.store("direFluid" + idx, Codec.INT, fluidFaceMode.getOrDefault(direction, initialFaceModeFluid()));
        }
        // 写入即视为已迁移，后续读档不重复改写面语义。
        output.store(FACE_SEMANTICS_KEY, Codec.INT, FACE_SEMANTICS_ACTIVE_SWITCHES);
        output.store(FACE_ACTIVE_SWITCHES_KEY, Codec.INT, faceActiveSwitches);
        if (!customState.snapshotForSave().isEmpty()) {
            output.store("custom_state", Codec.unboundedMap(Codec.STRING, Codec.STRING), customState.snapshotForSave());
        }
        saveSerializedHandlers(output);
    }

    // ───── @RPCMethod: 替换自定义网络包 ─────
    /** C→S: 切换红石模式 */
    @RPCMethod
    public void rpcSetRedstoneMode(RPCSender sender, int mode) {
        // LDLib2 中 C→S RPC 在服务端执行时 sender 为 ofClient(player)：isRemote()=true、asPlayer()=玩家
        // （isServer() 仅对 S→C 方向为 true，此处用于 C→S 会永远不执行）。
        if (sender.isRemote()) {
            redstoneMode = mode;
            setChanged();
            wakeForInput();
        }
    }

    private static boolean isValidFaceIndex(int dirIndex) {
        return dirIndex >= 0 && dirIndex < 6;
    }

    /** C→S: 切换面配置 */
    @RPCMethod
    public void rpcCycleFaceMode(RPCSender sender, int changeType, int dirIndex) {
        if (sender.isRemote() && isValidFaceIndex(dirIndex)) {
            Direction direction = Direction.from3DDataValue(dirIndex);
            Map<Direction, Integer> map;
            switch (changeType) {
                case FaceOption.TYPE_ENERGY -> map = energyFaceMode;
                case FaceOption.TYPE_ITEM -> map = itemFaceMode;
                case FaceOption.TYPE_FLUID -> map = fluidFaceMode;
                default -> {
                    return;
                }
            }
            int current = map.getOrDefault(direction, FaceOption.OFF);
            // 可选范围由方向级 + 类型级两层判定给出（该面是不是入口 → 设备功能性与标签）：
            // 跳过的模式点了不生效；频道只有朝向面能配，其余五面点了只会落回关闭。
            int mode = FaceOption.nextAllowed(current, candidate -> allowsFaceMode(direction, changeType, candidate));
            if (mode == current) {
                // 该页只有当前模式可选（资源不存在 → 只剩关闭），点击视为无操作
                return;
            }
            map.put(direction, mode);
            // 面配置改动可能新增/移除机器主动面，必须刷新 hasActiveFace 与客户端镜像。
            onFaceConfigChanged();
        }
    }

    /** C→S: 切换某资源页的主动输入/输出开关（output=0 输入切换，1 输出切换）。 */
    @RPCMethod
    public void rpcToggleFaceActive(RPCSender sender, int changeType, int output) {
        if (!sender.isRemote() || changeType < 0 || changeType >= FaceOption.TYPE_COUNT) {
            return;
        }
        if (!allowsFaceActiveSwitch(changeType)) {
            return;
        }
        int bit = output != 0 ? FaceOption.activeOutputBit(changeType) : FaceOption.activeInputBit(changeType);
        faceActiveSwitches ^= bit;
        onFaceConfigChanged();
    }

    /**
     * 清空某资源页的全部面配置：六个方向改为 OFF，并关闭该页的主动输入/输出开关。
     * 不触碰其他资源页；RPC 与测试共用。
     */
    public void clearFaceModes(int changeType) {
        Map<Direction, Integer> map;
        switch (changeType) {
            case FaceOption.TYPE_ENERGY -> map = energyFaceMode;
            case FaceOption.TYPE_ITEM -> map = itemFaceMode;
            case FaceOption.TYPE_FLUID -> map = fluidFaceMode;
            default -> {
                return;
            }
        }
        for (Direction direction : Direction.values()) {
            map.put(direction, FaceOption.OFF);
        }
        faceActiveSwitches &= ~(FaceOption.activeInputBit(changeType) | FaceOption.activeOutputBit(changeType));
        onFaceConfigChanged();
    }

    /** C→S: 清空当前资源页的面配置（全部禁用）。 */
    @RPCMethod
    public void rpcClearFaceModes(RPCSender sender, int changeType) {
        if (!sender.isRemote() || changeType < 0 || changeType >= FaceOption.TYPE_COUNT) {
            return;
        }
        clearFaceModes(changeType);
    }

    /** C→S：GUI 打开时客户端请求全量面配置（服务端逐面单播 rpcSyncFaceInfo）。 */
    @RPCMethod
    public void rpcRequestFaceSync(RPCSender sender) {
        if (sender.isRemote() && sender.asPlayer() != null) {
            for (Direction d : Direction.values()) {
                int idx = d.get3DDataValue();
                rpcToPlayer(sender.asPlayer(), "rpcSyncFaceInfo", idx,
                        energyFaceData[idx], itemFaceData[idx], fluidFaceData[idx], faceActiveSwitches);
            }
        }
    }

    /**
     * 从 faceMode maps 重建客户端镜像 faceData（3 类型 × 6 面）。
     * 返回是否发生变化（供调用方决定是否推送客户端）。
     */
    private boolean rebuildFaceData() {
        boolean changed = false;
        for (Direction d : Direction.values()) {
            int idx = d.get3DDataValue();
            int e = energyFaceMode.getOrDefault(d, initialFaceModeEnergy());
            int i = itemFaceMode.getOrDefault(d, initialFaceModeItem());
            int f = fluidFaceMode.getOrDefault(d, initialFaceModeFluid());
            if (energyFaceData[idx] != e || itemFaceData[idx] != i || fluidFaceData[idx] != f) {
                changed = true;
            }
            energyFaceData[idx] = e;
            itemFaceData[idx] = i;
            fluidFaceData[idx] = f;
        }
        return changed;
    }

    /** 推送全部 6 面 × 3 类型 faceData 与主动开关到 tracking 客户端（逐面复用 rpcSyncFaceInfo）。 */
    private void syncAllFacesToClients() {
        // 客户端 createUI 重建 menu 时无 server level，rpcToTracking 会抛
        // "BlockEntity is not on a server"（面配置修复 5c672bf 引入的回归）——服务端才推送。
        if (level == null || level.isClientSide()) {
            return;
        }
        for (Direction d : Direction.values()) {
            int idx = d.get3DDataValue();
            rpcToTracking("rpcSyncFaceInfo", idx, energyFaceData[idx], itemFaceData[idx], fluidFaceData[idx], faceActiveSwitches);
        }
    }

    /** C→S：升级面板打开时客户端请求全量升级数据，服务端向追踪客户端广播。 */
    @RPCMethod
    public void rpcRequestUpgradeData(RPCSender sender) {
        if (sender.isRemote() && sender.asPlayer() != null) {
            syncUpgradesToClients();
        }
    }

    /**
     * C→S：上报升级槽面板展开态（open 非 0 为展开）。quickMoveStack 在服务端执行，
     * 读不到客户端 UIState；服务端容器据此决定升级槽是否参与快捷移动。
     * 参数沿用项目既有 RPC 的 int 写法，避免运行期参数序列化对 boolean 的隐式依赖。
     */
    @RPCMethod
    public void rpcSetUpgradePanelOpen(RPCSender sender, int open) {
        if (!sender.isRemote() || sender.asPlayer() == null) {
            return;
        }
        setUpgradePanelOpenFor(sender.asPlayer(), open != 0);
    }

    /** 记录该玩家的升级槽面板展开态。RPC 入口与回归测试共用同一处状态写入。 */
    public void setUpgradePanelOpenFor(Player player, boolean open) {
        if (player == null) {
            return;
        }
        if (open) {
            upgradePanelOpenPlayers.add(player.getUUID());
        } else {
            upgradePanelOpenPlayers.remove(player.getUUID());
        }
    }

    /** 服务端容器判定：该玩家的升级槽面板是否展开（决定升级槽能否接收快捷移动）。 */
    public boolean isUpgradePanelOpenFor(Player player) {
        return player != null && upgradePanelOpenPlayers.contains(player.getUUID());
    }

    /** S→C：客户端写回 upgradeHandler，使 GUI 升级槽（SlotItemHandler 绑定客户端 handler）渲染物品。 */
    @RPCMethod
    public void rpcSyncUpgradeData(RPCSender sender, ItemStack s0, ItemStack s1, ItemStack s2,
                                   ItemStack s3, ItemStack s4, ItemStack s5) {
        if (!sender.isServer() || upgradeHandler == null) {
            return;
        }
        // setStackInSlot 会触发 onContentsChanged → onUpgradeChanged → 服务端广播；
        // 客户端 setChanged 有 !isClientSide 守卫，syncUpgradesToClients 有 isClientSide 守卫，无回声环。
        ItemStack[] stacks = { s0, s1, s2, s3, s4, s5 };
        for (int i = 0; i < Math.min(6, upgradeHandler.getSlots()); i++) {
            ItemStack incoming = stacks[i] == null ? ItemStack.EMPTY : stacks[i];
            if (!ItemStack.matches(upgradeHandler.getStackInSlot(i), incoming)) {
                upgradeHandler.setStackInSlot(i, incoming);
            }
        }
    }

    // ───── 主动 IO（状态含对应方向 + 页级主动开关开启；无速率上限，每次尽力搬空）─────

    /**
     * 机器主动物品 IO：主动输入开启时含输入状态的面自拉，主动输出开启时含输出状态的面自推。
     * 两个方向互相独立，同一面在「输入/输出」+ 两个开关都开启时同时具备拉/推（face_both_in_out）。
     */
    protected void doActiveItemIo() {
        if (level == null || level.isClientSide() || itemHandler == null) {
            return;
        }
        boolean activeIn = isFaceActiveInput(FaceOption.TYPE_ITEM);
        boolean activeOut = isFaceActiveOutput(FaceOption.TYPE_ITEM);
        if (!activeIn && !activeOut) {
            return;
        }
        for (Direction direction : Direction.values()) {
            int mode = itemFaceMode.getOrDefault(direction, FaceOption.OFF);
            if (FaceOption.machinePulls(mode, activeIn)) {
                activePullItems(direction);
            }
            if (FaceOption.machinePushes(mode, activeOut)) {
                activePushItems(direction);
            }
        }
    }

    /** 主动拉取：从相邻容器（非管道）拉物品到输入槽，尽力搬空源槽（无速率上限）。 */
    private void activePullItems(Direction direction) {
        BlockPos sourcePos = worldPosition.relative(direction);
        if (level.getBlockEntity(sourcePos) instanceof PipeBlockEntity) {
            return; // 相邻为管道：由管道逐级传递处理，机器不主动跨管道拉
        }
        IItemHandler source = TransferNetworks.getItems(level, sourcePos, direction.getOpposite());
        if (source == null) {
            return;
        }
        int remaining = Integer.MAX_VALUE; // 无速率上限：剩余预算取最大，每次拉取到源槽搬空/输入槽满为止
        for (int srcSlot = 0; srcSlot < source.getSlots() && remaining > 0; srcSlot++) {
            ItemStack simulated = source.extractItem(srcSlot, remaining, true);
            if (simulated.isEmpty()) {
                continue;
            }
            // simulate 确认输入槽可接收
            ItemStack simLeft = insertIntoInputSlots(simulated.copy(), true);
            int accepted = simulated.getCount() - simLeft.getCount();
            if (accepted <= 0) {
                continue;
            }
            ItemStack extracted = source.extractItem(srcSlot, accepted, false);
            if (extracted.isEmpty()) {
                continue;
            }
            ItemStack leftover = insertIntoInputSlots(extracted.copy(), false);
            if (!leftover.isEmpty()) {
                // 防御竞态：真实插入失败退回源
                TransferNetworks.insertItem(source, leftover, false);
            }
            remaining -= accepted;
        }
    }

    /**
     * 主动推出：从输出槽推物品到相邻容器（非管道），尽力搬空输出槽（无速率上限）。
     * <p>
     * 记账口径：每次都以 capability 的实际返回值为准。先模拟提取拿到「本次真的能取出多少」
     * （超堆叠槽单次提取量可能小于槽内数量），再模拟插入拿到目标能收多少，随后才执行
     * 提取与插入；目标实收 = 机器实扣，绝不按「意欲推送量」记账——否则超堆叠槽会复制物品。
     */
    private void activePushItems(Direction direction) {
        BlockPos targetPos = worldPosition.relative(direction);
        if (level.getBlockEntity(targetPos) instanceof PipeBlockEntity) {
            return; // 相邻为管道：由管道逐级传递处理
        }
        IItemHandler sink = TransferNetworks.getItems(level, targetPos, direction.getOpposite());
        if (sink == null) {
            return;
        }
        for (int slot = 0; slot < itemHandler.getSlots(); slot++) {
            if (!slotType(slot).canOut()) {
                continue; // 仅输出槽
            }
            // 同一 tick 内循环搬空该槽，直到槽空或目标拒收（保持"无速率上限"语义）
            while (true) {
                ItemStack stack = itemHandler.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    break;
                }
                int countBefore = stack.getCount();
                ItemStack simExtract = itemHandler.extractItem(slot, countBefore, true);
                if (simExtract.isEmpty()) {
                    break; // 该槽当前不可提取
                }
                ItemStack simLeft = TransferNetworks.insertItem(sink, simExtract.copy(), true);
                int acceptable = simExtract.getCount() - simLeft.getCount();
                if (acceptable <= 0) {
                    break; // 目标拒收或已满：物品留在输出槽
                }
                ItemStack extracted = itemHandler.extractItem(slot, acceptable, false);
                if (extracted.isEmpty()) {
                    break; // 防御：模拟与实际不一致时放弃本槽，不做无依据的扣减
                }
                ItemStack leftover = TransferNetworks.insertItem(sink, extracted.copy(), false);
                if (!leftover.isEmpty()) {
                    // 防御竞态：真实插入失败的部分原样退回本槽（直接合并，绕过堆叠上限——
                    // 这些物品刚从该槽取出，槽内必然容得下），不凭空消失
                    ItemStack current = itemHandler.getStackInSlot(slot);
                    if (current.isEmpty()) {
                        itemHandler.setStackInSlot(slot, leftover);
                    } else if (ItemStack.isSameItemSameComponents(current, leftover)) {
                        current.grow(leftover.getCount());
                        itemHandler.setStackInSlot(slot, current);
                    } else {
                        itemHandler.insertItem(slot, leftover, false);
                    }
                    break;
                }
                if (itemHandler.getStackInSlot(slot).getCount() >= countBefore) {
                    break; // 防御：提取未生效（异常 capability）时终止，避免死循环
                }
            }
        }
    }

    /**
     * 机器主动流体 IO：主动输入开启时含输入状态的面自拉（相邻 → 输入罐），
     * 主动输出开启时含输出状态的面自推（输出罐 → 相邻），无速率上限；两个方向互相独立。
     * 相邻为管道时跳过（由管道逐级传递处理，同物品/能量口径；本模组没有流体管道，判定为防御性对齐）。
     */
    protected void doActiveFluidIo() {
        if (level == null || level.isClientSide() || tanks.isEmpty()) {
            return;
        }
        boolean activeIn = isFaceActiveInput(FaceOption.TYPE_FLUID);
        boolean activeOut = isFaceActiveOutput(FaceOption.TYPE_FLUID);
        if (!activeIn && !activeOut) {
            return;
        }
        for (Direction direction : Direction.values()) {
            int mode = fluidFaceMode.getOrDefault(direction, initialFaceModeFluid());
            if (FaceOption.machinePulls(mode, activeIn)) {
                activePullFluid(direction);
            }
            if (FaceOption.machinePushes(mode, activeOut)) {
                activePushFluid(direction);
            }
        }
    }

    /** 主动推：逐输出罐搬进相邻容器。 */
    private void activePushFluid(Direction direction) {
        if (!hasFaceCapabilityFluid(direction)) {
            return;
        }
        if (level.getBlockEntity(worldPosition.relative(direction)) instanceof PipeBlockEntity) {
            return; // 相邻为管道：由管道逐级传递处理
        }
        IFluidHandler sink = TransferNetworks.getFluids(level, worldPosition.relative(direction), direction.getOpposite());
        if (sink == null) {
            return;
        }
        // 逐输出罐推送，源取罐本身：combinedFluidHandler 恒定从首个可输出罐出液，
        // 罐 0 的流体被相邻拒收时后面的罐会被全部堵死（两罐装不同流体时必现）。
        // 不经 getFluidHandler(side)：主动输出面会被 canExtractFluid（只放行被动面）挡死。
        for (int tank = 0; tank < tanks.size(); tank++) {
            if (!tankType(tank).canOut()) {
                continue; // 仅输出罐
            }
            pushFluidTank(tanks.get(tank), sink);
        }
    }

    /**
     * 主动拉：把相邻容器的流体搬进本机可输入罐（IN 面）。
     * <p>
     * 与物品侧同一记账口径：模拟抽 → 模拟灌 → 实抽 → 实灌；实灌不足的部分倒回源，
     * 不以「想抽多少」记账。相邻方块必须自己暴露 {@code IFluidHandler}（容器、接口、
     * 储罐皆可），本方法不按方块类型做特判。
     */
    private void activePullFluid(Direction direction) {
        if (!hasFaceCapabilityFluid(direction)) {
            return;
        }
        BlockPos sourcePos = worldPosition.relative(direction);
        if (level.getBlockEntity(sourcePos) instanceof PipeBlockEntity) {
            return;
        }
        IFluidHandler source = TransferNetworks.getFluids(level, sourcePos, direction.getOpposite());
        if (source == null) {
            return;
        }
        for (int srcTank = 0; srcTank < source.getTanks(); srcTank++) {
            FluidStack inTank = source.getFluidInTank(srcTank);
            if (inTank.isEmpty()) {
                continue;
            }
            FluidStack simulated = source.drain(inTank.copy(), IFluidHandler.FluidAction.SIMULATE);
            if (simulated.isEmpty()) {
                continue;
            }
            int acceptable = fillFluidRange(simulated.copy(), IFluidHandler.FluidAction.SIMULATE, true);
            if (acceptable <= 0) {
                continue;
            }
            FluidStack toDrain = simulated.copy();
            toDrain.setAmount(acceptable);
            FluidStack drained = source.drain(toDrain, IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) {
                continue;
            }
            int filled = fillFluidRange(drained.copy(), IFluidHandler.FluidAction.EXECUTE, true);
            if (filled < drained.getAmount()) {
                // 防御竞态：实灌不足的部分原样退回源，不蒸发
                FluidStack back = drained.copy();
                back.setAmount(drained.getAmount() - filled);
                source.fill(back, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    /**
     * 把单个罐搬进相邻容器：同 tick 循环到罐空或对方拒收（无速率上限，同物品口径）。
     * <p>
     * 全程按 capability 的实际返回值记账：先模拟拿「对方能收多少」，再按此量实抽、实灌；
     * 灌入阶段实收小于实抽的部分倒回本罐，流体不凭空消失。
     * <p>
     * 子类复用：频道方块的主动输出把共享罐逐个交给本方法，记账口径与机器主动输出一致。
     */
    protected static void pushFluidTank(IFluidHandler source, IFluidHandler sink) {
        while (true) {
            FluidStack available = source.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
            if (available.isEmpty()) {
                return;
            }
            int acceptable = sink.fill(available, IFluidHandler.FluidAction.SIMULATE);
            if (acceptable <= 0) {
                return; // 目标拒收或已满：留在罐里
            }
            FluidStack extracted = source.drain(acceptable, IFluidHandler.FluidAction.EXECUTE);
            if (extracted.isEmpty()) {
                return; // 防御：模拟与执行不一致时放弃本罐，不做无依据的扣减
            }
            int filled = sink.fill(extracted, IFluidHandler.FluidAction.EXECUTE);
            if (filled < extracted.getAmount()) {
                // 防御竞态：未被接收的部分倒回本罐，不凭空消失
                source.fill(extracted.copyWithAmount(extracted.getAmount() - filled),
                        IFluidHandler.FluidAction.EXECUTE);
                return;
            }
        }
    }

    /**
     * 机器主动能量 IO：主动输入开启时含输入状态的面自拉（相邻 → 本机储能），
     * 主动输出开启时含输出状态的面自推（本机储能 → 相邻），两个方向互相独立。
     *
     * <p>
     * 推只在产能类机器（{@link #canExternalExtract()} 为 true，沿用旧名：这类机器的储能本就该被取走）
     * 生效——普通机器即使把面设成含输出状态也不会往外送电，避免耗能设备把输入电倒灌回网络。
     * 拉对所有带储能、且该面暴露能量能力的机器生效（耗能设备的供电方式之一）。
     */
    protected void doActiveEnergyIo() {
        if (level == null || level.isClientSide() || energyStorage == null) {
            return;
        }
        boolean activeIn = isFaceActiveInput(FaceOption.TYPE_ENERGY);
        boolean activeOut = isFaceActiveOutput(FaceOption.TYPE_ENERGY);
        if (!activeIn && !activeOut) {
            return;
        }
        for (Direction direction : Direction.values()) {
            int mode = energyFaceMode.getOrDefault(direction, initialFaceModeEnergy());
            if (FaceOption.machinePulls(mode, activeIn)) {
                activePullEnergy(direction);
            }
            if (FaceOption.machinePushes(mode, activeOut) && canExternalExtract()) {
                activePushEnergy(direction);
            }
        }
    }

    /** 主动推：把本机储能送给相邻接收方（速率不限流，接收方上限封顶）。 */
    private void activePushEnergy(Direction direction) {
        // 不按 hasFaceCapabilityEnergy 过滤：引擎类只在 UP 面暴露能量能力，但旧行为允许
        // 侧面主动输出把电推给相邻机器；收紧会静默改变既有存档的供电方式。
        IEnergyStorage sink = TransferNetworks.getEnergy(level, worldPosition.relative(direction), direction.getOpposite());
        if (sink == null || !sink.canReceive()) {
            return;
        }
        // 速率不限流：可推能量 = 当前储能，接收方上限与对面容量再封顶
        int available = energyStorage.getEnergyStored();
        if (available <= 0) {
            return;
        }
        int accepted = sink.receiveEnergy(available, false);
        if (accepted > 0) {
            energyStorage.extractEnergy(accepted, false);
        }
    }

    /**
     * 主动拉：从相邻能量源抽取到本机储能（IN 面）。
     * <p>
     * 与物品/流体侧同一记账口径：模拟抽 → 模拟收 → 实抽 → 实收，实收不足的部分退回源。
     * 相邻方块必须自己暴露 {@code IEnergyStorage}；创造能量单元等「被动输出」面正是这条路径的源。
     */
    private void activePullEnergy(Direction direction) {
        if (!hasFaceCapabilityEnergy(direction)) {
            return;
        }
        int space = maxStorageEnergy - energyStorage.getEnergyStored();
        if (space <= 0) {
            return;
        }
        IEnergyStorage source = TransferNetworks.getEnergy(level, worldPosition.relative(direction), direction.getOpposite());
        if (source == null || !source.canExtract()) {
            return;
        }
        int available = source.extractEnergy(space, true);
        if (available <= 0) {
            return;
        }
        int acceptable = energyStorage.receiveEnergy(available, true);
        if (acceptable <= 0) {
            return;
        }
        int drained = source.extractEnergy(acceptable, false);
        if (drained <= 0) {
            return;
        }
        int received = energyStorage.receiveEnergy(drained, false);
        if (received < drained) {
            // 防御竞态：实收不足的部分原样退回源（对方拒收则只能视为竞态损失）
            source.receiveEnergy(drained - received, false);
        }
    }

    /** 对外 capability 单槽插入钩子；默认直通，熔炼机可在输入槽上覆盖为多 lane 均分。 */
    protected ItemStack insertItemIntoSlot(int slot, ItemStack stack, boolean simulate) {
        return itemHandler.insertItem(slot, stack, simulate);
    }

    /** 尝试将物品插入机器输入槽（slotType canIn），返回剩余。 */
    protected ItemStack insertIntoInputSlots(ItemStack stack, boolean simulate) {
        ItemStack remaining = stack;
        for (int slot = 0; slot < itemHandler.getSlots() && !remaining.isEmpty(); slot++) {
            if (!slotType(slot).canIn()) {
                continue;
            }
            remaining = itemHandler.insertItem(slot, remaining, simulate);
        }
        return remaining;
    }

    /** S→C: 同步面配置与主动开关到客户端 */
    @RPCMethod
    public void rpcSyncFaceInfo(RPCSender sender, int dirIndex, int energyMode, int itemMode, int fluidMode, int activeSwitches) {
        // S→C 包在客户端执行时 sender 为 ofServer()（isServer()=true）；校验 dirIndex 防越界写数组
        if (sender.isServer() && isValidFaceIndex(dirIndex)) {
            energyFaceData[dirIndex] = energyMode;
            itemFaceData[dirIndex] = itemMode;
            fluidFaceData[dirIndex] = fluidMode;
            faceActiveSwitches = activeSwitches & activeSwitchMask();
            Direction d = Direction.from3DDataValue(dirIndex);
            // 同步 maps：客户端 rebuildFaceData 以 maps 为源重算，只写 faceData 不写 maps
            // 会在后续 rebuild 时被回滚（回退默认按钮状态）
            energyFaceMode.put(d, energyMode);
            itemFaceMode.put(d, itemMode);
            fluidFaceMode.put(d, fluidMode);
        }
    }

    // ───── UI helpers ─────
    public Component getDisplayName() {
        return component != null ? component : getBlockState().getBlock().getName();
    }

    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return KERMachineBlockUIFactory.createFallback(holder);
    }

    protected final ModularUI buildMachineUI(BlockUIMenuType.BlockUIHolder holder,
                                             Identifier background,
                                             Consumer<UIElement> inventoryBuilder,
                                             Consumer<UIElement> contentBuilder) {
        initMachine();
        var root = KERMachineBlockUIFactory.createRoot(background);
        var uiState = new KERMachineBlockUIFactory.UIState(holder);
        // Machine name label at top-left
        root.addChild(new Label()
                .setText(holder.blockState.getBlock().getName())
                .layout(layout -> {
                    layout.positionType(TaffyPosition.ABSOLUTE);
                    layout.left(6);
                    layout.top(4);
                    layout.width(0);
                    layout.height(10);
                }));
        // 升级面板先于机器槽挂进 UI 树：服务端 quickMoveStack 依赖注册顺序保证展开时优先进入升级槽。
        if (supportsUpgradeSlots()) {
            KERMachineBlockUIFactory.addUpgradeSlotsTab(root, this, uiState, holder.player);
        }
        inventoryBuilder.accept(root);
        KERMachineBlockUIFactory.addPlayerInventory(root);
        KERMachineBlockUIFactory.addCommonSidebar(root, holder, this, uiState);
        // GUI 打开（服务端 createUI 构建）时推送完整 faceData 到客户端：
        // faceData 是 int[]，@DescSynced 初始同步不可靠（客户端保持默认直到首次手动同步），
        // 改为打开 GUI 即推送真实配置，避免「进入世界显示默认、首次点击才跳变」。
        syncAllFacesToClients();
        contentBuilder.accept(root);
        return KERMachineBlockUIFactory.buildModularUI(root, holder.player);
    }

    // ───── Serialized handlers (tanks) ─────
    protected void loadSerializedHandlers(ValueInput input) {
        for (int i = 0; i < tanks.size(); i++) {
            final int idx = i;
            input.read("tank" + i, FluidStack.OPTIONAL_CODEC).ifPresent(fluid -> {
                tanks.get(idx).setFluid(fluid);
            });
        }
    }

    protected void saveSerializedHandlers(ValueOutput output) {
        for (int i = 0; i < tanks.size(); i++) {
            output.store("tank" + i, FluidStack.OPTIONAL_CODEC, tanks.get(i).getFluid());
        }
    }

    // ───── Fluid helpers ─────
    protected IFluidHandler createCombinedFluidHandler() {
        return new IFluidHandler() {

            @Override
            public int getTanks() {
                return tanks.size();
            }

            @Override
            public FluidStack getFluidInTank(int tank) {
                return tank >= 0 && tank < tanks.size() ? tanks.get(tank).getFluid() : FluidStack.EMPTY;
            }

            @Override
            public int getTankCapacity(int tank) {
                return tank >= 0 && tank < tanks.size() ? tanks.get(tank).getCapacity() : 0;
            }

            @Override
            public boolean isFluidValid(int tank, FluidStack stack) {
                return tank >= 0 && tank < tanks.size() && tankType(tank).canIn() && valid(tank, stack) && tanks.get(tank).isFluidValid(stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return fillFluidRange(resource, action, true);
            }

            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return drainFluid(resource, action);
            }

            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                return drainFluid(maxDrain, action);
            }
        };
    }

    protected int fillFluidRange(FluidStack resource, IFluidHandler.FluidAction action, boolean respectSlotType) {
        FluidStack remaining = resource.copy();
        for (int i = 0; i < tanks.size() && !remaining.isEmpty(); i++) {
            if (respectSlotType && !tankType(i).canIn()) continue;
            if (!valid(i, remaining)) continue;
            int filled = tanks.get(i).fill(remaining, action);
            remaining.shrink(filled);
        }
        return resource.getAmount() - remaining.getAmount();
    }

    protected FluidStack drainFluid(FluidStack resource, IFluidHandler.FluidAction action) {
        FluidStack drained = FluidStack.EMPTY;
        for (int i = 0; i < tanks.size(); i++) {
            if (!tankType(i).canOut()) continue;
            FluidStack current = tanks.get(i).getFluid();
            if (current.isEmpty() || !current.is(resource.getFluid())) continue;
            FluidStack piece = tanks.get(i).drain(resource.getAmount() - drained.getAmount(), action);
            if (piece.isEmpty()) continue;
            if (drained.isEmpty()) drained = piece.copy();
            else drained.grow(piece.getAmount());
            if (drained.getAmount() >= resource.getAmount()) break;
        }
        return drained;
    }

    protected FluidStack drainFluid(int maxDrain, IFluidHandler.FluidAction action) {
        FluidStack drained = FluidStack.EMPTY;
        for (int i = 0; i < tanks.size(); i++) {
            if (!tankType(i).canOut()) continue;
            FluidStack piece = tanks.get(i).drain(maxDrain - drained.getAmount(), action);
            if (piece.isEmpty()) continue;
            if (drained.isEmpty()) drained = piece.copy();
            else if (drained.is(piece.getFluid())) drained.grow(piece.getAmount());
            if (drained.getAmount() >= maxDrain) break;
        }
        return drained;
    }

    // Guard flag: true when the chunk is being unloaded (setRemoved should NOT drop contents in that case).
    private transient boolean chunkUnloading = false;
    // Guard flag: set by BaseMachineBlock.destroy() to prevent double-drop when
    // player breaking also triggers setRemoved().
    private transient boolean destroyDropsHandled = false;

    /**
     * Called by {@code BaseMachineBlock.destroy()} to signal that drops have
     * already been handled, so {@link #setRemoved()} should not drop again.
     */
    public void markDestroyDropsHandled() {
        this.destroyDropsHandled = true;
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.chunkUnloading = true;
    }

    @Override
    public void setRemoved() {
        // Drop contents when the block is removed/replaced (NOT during chunk unload, where
        // onChunkUnloaded() is called first and sets the guard flag).
        // Also skip if BaseMachineBlock.destroy() already handled the drops.
        if (!chunkUnloading && !destroyDropsHandled && level != null && !level.isClientSide()) {
            dropAllContents();
        }
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        this.chunkUnloading = false;
        this.destroyDropsHandled = false;
    }

    public void dropAllContents() {
        if (level == null || itemHandler == null) return;
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    itemHandler.getStackInSlot(i));
        }
        if (upgradeHandler != null) {
            for (int i = 0; i < upgradeHandler.getSlots(); i++) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                        upgradeHandler.getStackInSlot(i));
            }
        }
    }

    /**
     * Apply a percent-based throughput/storage bonus to the machine.
     * <p>
     * The slotIncrease parameter is deprecated/ignored — all 6 upgrade slots
     * are permanently unlocked. This parameter is kept in the signature for
     * backward compatibility with existing {@link UpgradeItem#effect} calls
     * that pass a slot increase value.
     *
     * @param percent      the throughput multiplier (0.2 = +20%, -0.1 = -10%)
     * @param slotIncrease ignored; kept for API compatibility
     * @return true
     */
    @Override
    public boolean onUpgradeApply(double percent, int slotIncrease) {
        efficientIn = (int) (efficientIn + initialEfficientIn * percent);
        maxStorageEnergy = (int) (maxStorageEnergy + initialEnergyStorage * percent);
        maxReceiveEnergy = (int) (maxReceiveEnergy + initialEnergyReceive * percent);
        maxExtractEnergy = (int) (maxExtractEnergy + initialEnergyExtract * percent);
        maxReceiveItem = (int) (maxReceiveItem + initialItemReceive * percent);
        maxExtractItem = (int) (maxExtractItem + initialItemExtract * percent);
        maxReceiveFluid = (int) (maxReceiveFluid + initialFluidReceive * percent);
        maxExtractFluid = (int) (maxExtractFluid + initialFluidExtract * percent);
        // slotIncrease is ignored: all 6 slots are permanently unlocked
        upgradeSize = MAX_UPGRADE_SLOTS;
        return true;
    }

    @Override
    public boolean isType(String type) {
        if (KERMachines.matchesRef(getBlockState(), type)) {
            return true;
        }
        return switch (type) {
            case "MACHINE_PROCESS" -> machineType() == MachineType.MACHINE_PROCESS || machineType() == MachineType.FURNACE || machineType() == MachineType.PULVERIZER || machineType() == MachineType.COMPRESSOR || machineType() == MachineType.REFINER || machineType() == MachineType.INDUCTION_FURNACE || machineType() == MachineType.PSIONICANT || machineType() == MachineType.MATTER_CONDENSER || machineType() == MachineType.ENCHANTMENT_FLUSHER;
            case "MACHINE_EFFECT" -> machineType() == MachineType.MACHINE_EFFECT || machineType() == MachineType.BEACON || machineType() == MachineType.MOB_RIPPER || machineType() == MachineType.FARM || machineType() == MachineType.BLOCK_BREAKER || machineType() == MachineType.BLOCK_FORMER || machineType() == MachineType.COOLER;
            case "FURNACE" -> machineType() == MachineType.FURNACE;
            case "BEACON" -> machineType() == MachineType.BEACON;
            // Quarry-mode upgrades (LevelupIce/Magma/Mineral) must be QUARRY-only:
            // FARM is excluded so these upgrades cannot occupy slots without effect.
            case "QUARRY" -> machineType() == MachineType.QUARRY;
            default -> false;
        };
    }

    @Override
    public int getCurrentRadius() {
        return 0;
    }

    @Override
    public void setCurrentRadius(int radius) {}

    @Override
    public int getInitialRadius() {
        return 0;
    }
}
