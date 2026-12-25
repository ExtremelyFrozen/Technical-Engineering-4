package com.modularmc.ker.api.blockentity;

import com.modularmc.ker.api.capability.EnergyDirectRestorable;
import com.modularmc.ker.api.capability.FluidHandlerResourceAdapter;
import com.modularmc.ker.api.capability.MachineEnergyStorage;
import com.modularmc.ker.api.capability.MachineFluidTank;
import com.modularmc.ker.api.capability.MachineItemHandler;
import com.modularmc.ker.api.capability.OversizedItemStackCodec;
import com.modularmc.ker.api.option.FaceOption;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.api.option.RedstoneMode;
import com.modularmc.ker.common.blockentity.PipeBlockEntity;
import com.modularmc.ker.common.blockentity.TransferNetworks;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.common.item.upgrades.IUpgradableMachine;
import com.modularmc.ker.common.item.upgrades.UpgradeCategory;
import com.modularmc.ker.common.item.upgrades.UpgradeConstants;
import com.modularmc.ker.common.item.upgrades.UpgradeEffect;
import com.modularmc.ker.common.item.upgrades.UpgradeItem;
import com.modularmc.ker.utils.SkyLightHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Containers;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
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
import java.util.function.Consumer;

public abstract class CmMachineBlockEntity extends CmBlockEntity implements IUpgradableMachine {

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
    private UpgradeItem activeSpecialization = null;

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

    // Cached ResourceHandler adapters for the new capability boundary.
    // Lazily constructed and invalidated on machine re-init.
    private ResourceHandler<FluidResource> fluidResourceHandler;
    private EnumMap<Direction, ResourceHandler<FluidResource>> sidedFluidResourceHandlers;

    public CmMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        for (Direction d : Direction.values()) {
            energyFaceMode.put(d, FaceOption.BOTH);
            itemFaceMode.put(d, FaceOption.BOTH);
            fluidFaceMode.put(d, FaceOption.BOTH);
        }
        Arrays.fill(energyFaceData, FaceOption.BOTH);
        Arrays.fill(itemFaceData, FaceOption.BOTH);
        Arrays.fill(fluidFaceData, FaceOption.BOTH);
    }

    public abstract int inventorySize();

    public abstract int machineType();

    public static int kFE(double k) {
        return (int) (1000 * k);
    }

    public void setCapacity(int energy) {
        initialEnergyStorage = energy;
        maxStorageEnergy = energy;
        initialEnergyReceive = Math.max(energy / 200, 1);
        maxReceiveEnergy = initialEnergyReceive;
        initialEnergyExtract = Math.max(energy / 200, 1);
        maxExtractEnergy = initialEnergyExtract;
        energyStorage = new MachineEnergyStorage(energy, Math.max(energy / 100, 1), Math.max(energy / 100, 1));
        energyStorage.setChangeListener(this::onEnergyStorageChanged);
    }

    public void setEfficiency(int eff) {
        initialEfficientIn = efficientIn = eff;
    }

    public void initMachine() {
        if (machineInitialised) return;
        machineInitialised = true;

        if (initialEnergyStorage <= 0) initialEnergyStorage = 10000;
        if (initialEnergyReceive <= 0) initialEnergyReceive = Math.max(initialEnergyStorage / 200, 1);
        if (initialEnergyExtract <= 0) initialEnergyExtract = Math.max(initialEnergyStorage / 200, 1);
        if (maxStorageEnergy <= 0) maxStorageEnergy = initialEnergyStorage;
        if (maxReceiveEnergy <= 0) maxReceiveEnergy = initialEnergyReceive;
        if (maxExtractEnergy <= 0) maxExtractEnergy = initialEnergyExtract;

        if (itemHandler == null || itemHandler.getSlots() != inventorySize()) {
            itemHandler = new MachineItemHandler(inventorySize(), this::valid);
        } else {
            itemHandler.setValidator(this::valid);
        }
        itemHandler.setChangeListener(this::onItemHandlerChanged);

        if (upgradeHandler == null) {
            upgradeHandler = new MachineItemHandler(MAX_UPGRADE_SLOTS, this::validUpgrade);
        } else {
            upgradeHandler.setValidator(this::validUpgrade);
        }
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
            // 旧档可能同时插着多张独特组件升级：只有本 tick 生效的那张能被 marker 查询命中
            if (stack.getItem() instanceof UpgradeItem up && up.category() == UpgradeCategory.SPECIALIZATION
                    && up != activeSpecialization) {
                continue;
            }
            return true;
        }
        return false;
    }

    public boolean hasSideBar() {
        return true;
    }

    /**
     * @return base FE/t with power multiplier applied, WITHOUT batch/lockedB.
     *         Computed as max(1, round(initialEfficientIn × powerMultiplier))
     */
    public int getActualEfficiency() {
        return efficientIn;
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

    public int initialFaceModeEnergy() {
        return FaceOption.BOTH;
    }

    public int initialFaceModeItem() {
        return FaceOption.BOTH;
    }

    public int initialFaceModeFluid() {
        return FaceOption.BOTH;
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

    protected boolean canReceiveEnergy(@Nullable Direction side) {
        if (!hasFaceCapabilityEnergy(side)) return false;
        if (side == null) return true;
        return FaceOption.isIn(energyFaceMode.getOrDefault(side, FaceOption.OFF)) || energyFaceMode.getOrDefault(side, FaceOption.OFF) == FaceOption.BOTH;
    }

    protected boolean canExtractEnergy(@Nullable Direction side) {
        if (!hasFaceCapabilityEnergy(side)) return false;
        if (side == null) return true;
        return FaceOption.isOut(energyFaceMode.getOrDefault(side, FaceOption.OFF)) || energyFaceMode.getOrDefault(side, FaceOption.OFF) == FaceOption.BOTH;
    }

    /**
     * 物品面接收门控（主动/被动语义）：仅「被动输入 / 被动双向」允许被外部塞入；
     * 「主动输入」由机器自身主动拉取（{@link #doActiveItemIo}），不开放给外部。
     */
    protected boolean canReceiveItem(@Nullable Direction side) {
        if (!hasFaceCapabilityItem(side)) return false;
        if (side == null) return true;
        int mode = itemFaceMode.getOrDefault(side, FaceOption.OFF);
        return mode == FaceOption.BE_IN || mode == FaceOption.BOTH;
    }

    /**
     * 物品面提取门控（主动/被动语义）：仅「被动输出 / 被动双向」允许被外部抽取；
     * 「主动输出」由机器自身主动推出（{@link #doActiveItemIo}），不开放给外部。
     */
    protected boolean canExtractItem(@Nullable Direction side) {
        if (!hasFaceCapabilityItem(side)) return false;
        if (side == null) return true;
        int mode = itemFaceMode.getOrDefault(side, FaceOption.OFF);
        return mode == FaceOption.BE_OUT || mode == FaceOption.BOTH;
    }

    protected boolean canReceiveFluid(@Nullable Direction side) {
        if (!hasFaceCapabilityFluid(side)) return false;
        if (side == null) return true;
        return FaceOption.isIn(fluidFaceMode.getOrDefault(side, FaceOption.OFF)) || fluidFaceMode.getOrDefault(side, FaceOption.OFF) == FaceOption.BOTH;
    }

    protected boolean canExtractFluid(@Nullable Direction side) {
        if (!hasFaceCapabilityFluid(side)) return false;
        if (side == null) return true;
        return FaceOption.isOut(fluidFaceMode.getOrDefault(side, FaceOption.OFF)) || fluidFaceMode.getOrDefault(side, FaceOption.OFF) == FaceOption.BOTH;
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
        return Math.max(1, Math.min(scaled, 19));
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

    // ───── 变更监听：内容变化同步唤醒/重算 ─────

    /** 升级槽内容变化：重算 baseData 并转全量 tick。 */
    private void onUpgradeChanged() {
        setChanged();
        wakeForConfig();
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

    private boolean hasActiveItemFace() {
        for (Direction d : Direction.values()) {
            int mode = itemFaceMode.getOrDefault(d, FaceOption.OFF);
            if (mode == FaceOption.IN || mode == FaceOption.OUT) return true;
        }
        return false;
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

        // ② 主动物品 IO：只有存在 IN/OUT 面时才搬运；拉入会改指纹唤醒
        if (hasActiveFace) {
            doActiveItemIo();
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
        // 容量：base × 并行数 × 全局倍率 k × 扩充卡倍率（1.21.1 scaledCapacity 口径）
        int effectiveStorage = scaledCapacity(initialEnergyStorage, energyCapacityMultiplier);
        int effectiveReceive = safeMultiply(initialEnergyReceive, theoreticalB);
        int effectiveExtract = Math.max(
                safeMultiply(initialEnergyExtract, theoreticalB),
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
                int effectiveFluidCapacity = scaledCapacity(tank.getInitialCapacity(), fluidCapacityMultiplier);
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
        hasActiveFace = hasActiveItemFace();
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
        eff = efficientIn;
        itemRec = maxReceiveItem;
        itemExt = maxExtractItem;
        fluidRec = maxReceiveFluid;
        fluidExt = maxExtractFluid;
        upgSize = MAX_UPGRADE_SLOTS;
        effAuc = efficientIn;
        pushLazyIfChanged();

        // ── 主动物品 IO：面配置 IN=机器主动拉取 / OUT=机器主动推出（64/tick）──
        if (hasActiveFace) {
            doActiveItemIo();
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

    /** 指定行是否只读：Y 轴自动的设备锁住 Y 半径与 Y 偏移两行。 */
    public boolean isAdjustRowLocked(int row) {
        return autoYRange() && (row == ADJUST_ROW_RANGE_Y || row == ADJUST_ROW_OFFSET_Y);
    }

    /** 指定行是否把加减按钮从面板上摘掉。默认跟随 {@link #isAdjustRowLocked(int)}。 */
    public boolean hidesAdjustRowButton(int row) {
        return isAdjustRowLocked(row);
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
            return autoRangeMinY();
        }
        int cy = worldPosition.getY() + offsetY;
        return cy - (adjustSpanY() - 1) / 2;
    }

    public int adjustMaxY() {
        if (autoYRange()) {
            return Math.max(autoRangeMinY(), autoRangeMaxY());
        }
        return adjustMinY() + adjustSpanY() - 1;
    }

    /** 指定偏移行的可设上限（格）：等于同一轴的范围跨度，硬上限 ADJUST_RANGE_MAX。 */
    public int adjustOffsetCap(int row) {
        int range = switch (row) {
            case 3 -> adjustSpanX();
            case 4 -> adjustSpanY();
            case 5 -> adjustSpanZ();
            default -> ADJUST_RANGE_MAX;
        };
        return Math.min(ADJUST_RANGE_MAX, Math.max(1, range));
    }

    /** 范围调节面板驱动的工作盒；Y 自动接管的机型忽略 rangeY 与 offsetY。 */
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
     * 只在越界时写字段；Y 自动接管的机型不动 rangeY / offsetY。
     */
    protected void clampAdjustFields() {
        int cap = Math.max(1, Math.min(ADJUST_RANGE_MAX, adjustRangeCap));
        if (rangeX < 1 || rangeX > cap) rangeX = Math.max(1, Math.min(rangeX, cap));
        if (rangeZ < 1 || rangeZ > cap) rangeZ = Math.max(1, Math.min(rangeZ, cap));
        if (!autoYRange() && (rangeY < 1 || rangeY > cap)) rangeY = Math.max(1, Math.min(rangeY, cap));
        int capX = adjustOffsetCap(3);
        if (offsetX < -capX || offsetX > capX) offsetX = Math.max(-capX, Math.min(offsetX, capX));
        if (!autoYRange()) {
            int capY = adjustOffsetCap(4);
            if (offsetY < -capY || offsetY > capY) offsetY = Math.max(-capY, Math.min(offsetY, capY));
        }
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
        lockedB = Math.min(B, 19);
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
        int B = calculateBActual(B_theory, B_byItems, B_byFluids, B_byOutput, B_byEnergy);
        if (B <= 0) {
            clearLockedBatch();
            return false;
        }
        lockBatchForNewOperation(B);
        return true;
    }

    // Slots
    public IngredientType slotType(int slot) {
        return IngredientType.IGNORE;
    }

    public boolean valid(int slot, ItemStack stack) {
        return true;
    }

    /**
     * 设备级升级白名单：默认全收，特定设备（能量单元）按族收窄。
     * 放入拦截与效果结算共用这一判定，避免出现「装不进却生效」或相反的错位。
     */
    public boolean acceptsUpgrade(UpgradeItem item) {
        return true;
    }

    public boolean validUpgrade(int slot, ItemStack stack) {
        if (!supportsUpgradeSlots()) return false;
        if (slot < 0 || slot >= MAX_UPGRADE_SLOTS) return false;
        if (!(stack.getItem() instanceof UpgradeItem upgradeItem)) return false;
        if (!upgradeItem.canApply(this)) return false;
        if (!acceptsUpgrade(upgradeItem)) return false;

        int sameKind = 0;
        int specializations = 0;
        int tiers = 0;
        // initMachine() 构造 handler 时本字段尚未赋值，需容忍 null
        if (upgradeHandler != null) {
            for (int i = 0; i < upgradeHandler.getSlots(); i++) {
                ItemStack other = upgradeHandler.getStackInSlot(i);
                if (other.isEmpty() || !(other.getItem() instanceof UpgradeItem installed)) continue;
                if (installed.getClass() == upgradeItem.getClass()) sameKind++;
                if (installed.category() == UpgradeCategory.SPECIALIZATION) specializations++;
                if (installed.category() == UpgradeCategory.TIER) tiers++;
            }
        }
        // 单机数量上限由升级组件自己声明（光合供能抑制等）。
        if (sameKind >= upgradeItem.maxPerMachine()) return false;
        // 整合组件（全局倍率）与独特组件（唯一效果）整机各只能有一个，槽里已有同类时直接拒绝插入。
        // 旧存档里已存在的多张由 applyUpgradeEffects 取最高档 / 取第一个兜底。
        if (upgradeItem.category() == UpgradeCategory.TIER && tiers > 0) return false;
        if (upgradeItem.category() == UpgradeCategory.SPECIALIZATION && specializations > 0) return false;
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
        // 上限先回到设备自己的基础上限，再由范围升级逐张 ×2 抬高。
        adjustRangeCap = Math.max(1, Math.min(ADJUST_RANGE_MAX, baseRangeCap()));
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

        Map<Class<? extends UpgradeItem>, Integer> seen = new HashMap<>();
        List<UpgradeItem> applicable = new ArrayList<>();
        for (int i = 0; i < upgradeHandler.getSlots(); i++) {
            ItemStack stack = upgradeHandler.getStackInSlot(i);
            if (!(stack.getItem() instanceof UpgradeItem up)) continue;
            if (!up.canApply(this)) continue;
            if (!acceptsUpgrade(up)) continue;
            int count = seen.merge(up.getClass(), 1, Integer::sum);
            if (count > up.maxPerMachine()) continue;
            applicable.add(up);
        }

        UpgradeItem bestTier = null;
        UpgradeItem specialization = null;
        List<UpgradeItem> active = new ArrayList<>();
        double power = 1.0;
        int speedAdd = 0;
        double duration = 1.0;
        int batchAdd = 0;
        double energyCapacity = 0.0;
        double fluidCapacity = 0.0;

        for (UpgradeItem up : applicable) {
            switch (up.category()) {
                case TIER -> {
                    if (bestTier == null || up.tier() > bestTier.tier()) bestTier = up;
                }
                case SPECIALIZATION -> {
                    if (specialization == null) specialization = up;
                }
                case MODIFIER -> {
                    UpgradeEffect e = up.modifiers();
                    power += e.power() - 1.0;
                    speedAdd += e.speed();
                    duration += e.duration() - 1.0;
                    batchAdd += e.batch();
                    // 容量通道按卡面倍率直接相加（两张 ×8 = ×16），其余三通道是 1 + Σ(倍率 − 1)
                    if (e.energyCapacity() != 1.0) energyCapacity += e.energyCapacity();
                    if (e.fluidCapacity() != 1.0) fluidCapacity += e.fluidCapacity();
                    active.add(up);
                }
            }
        }
        double tierK = 1.0;
        if (bestTier != null) {
            UpgradeEffect e = bestTier.modifiers();
            tierK = Math.max(1.0, e.power());
            power += e.power() - 1.0;
            duration += e.duration() - 1.0;
            batchAdd += e.batch();
            active.add(bestTier);
        }
        activeSpecialization = specialization;

        // 1 + Σ(k-1) 线性叠加，钳正数下限；只乘一次，避免每卡逐次舍入漂移。
        // 实际耗时 = 配方耗时 × 耗时倍率 ÷ N，耗电 = 功率 × 耗时；速度与耗时各自生效。
        double totalPower = Math.max(0.1, power);
        applyPowerMultiplier(totalPower);
        // N = (1 + Σ速度增量) × 全局倍率 k
        runSpeed = (int) Math.max(1, Math.round((1.0 + speedAdd) * tierK));
        applyDurationMultiplier(Math.max(0.05, duration));
        // B = (1 + Σ并行增量) × k
        batchMultiplier = tierK;
        if (batchAdd > 0) applyBatchIncrease(batchAdd);

        // 容量通道：只记录扩充卡倍率之和（没装卡回落 1），全局倍率 k 由 scaledCapacity 统一乘上，
        // 这样非并行设备（能量单元、细胞）也能吃到 k。
        energyCapacityMultiplier = Math.max(1.0, energyCapacity);
        fluidCapacityMultiplier = Math.max(1.0, fluidCapacity);

        // 模式 marker / 范围 / 光合标记等副作用只对实际生效的卡调用
        for (UpgradeItem up : active) up.effect(this);
        if (specialization != null) specialization.effect(this);

        upgradeSize = MAX_UPGRADE_SLOTS;
        efficientIn = Math.max(1, (int) Math.round(initialEfficientIn * powerMultiplier));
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
        // Cap Σbatch_i at 18 so B_theory max is 19 (6×Shulker = 18)
        if (batch > 18) batch = 18;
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
            return energyStorage.receiveEnergy(Math.min(maxReceive, maxReceiveEnergy), simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (!canExternalExtract()) {
                return 0;
            }
            if (!signalAllowRun() || !canExtractEnergy(side)) {
                return 0;
            }
            return energyStorage.extractEnergy(Math.min(maxExtract, maxExtractEnergy), simulate);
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
                return itemHandler.insertItem(slot, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!signalAllowRun() || !canExtractItem(side) || !slotType(slot).canOut()) return ItemStack.EMPTY;
                return itemHandler.extractItem(slot, Math.min(amount, maxExtractItem), simulate);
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
                return canExtractFluid(side) ? combinedFluidHandler.getFluidInTank(tank) : FluidStack.EMPTY;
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
        for (Direction direction : Direction.values()) {
            int idx = direction.get3DDataValue();
            energyFaceMode.put(direction, input.getInt("direEnergy" + idx).orElse(initialFaceModeEnergy()));
            itemFaceMode.put(direction, input.getInt("direItem" + idx).orElse(initialFaceModeItem()));
            fluidFaceMode.put(direction, input.getInt("direFluid" + idx).orElse(initialFaceModeFluid()));
        }
        // Rebuild client-mirror faceData from restored faceMode maps so server-side state
        // is correct immediately after load (doBaseData change-detection will sync to clients).
        rebuildFaceData();
        loadSerializedHandlers(input);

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
        // 同 rpcSetRedstoneMode：C→S 方向服务端执行时 isRemote()=true。
        if (sender.isRemote() && isValidFaceIndex(dirIndex)) {
            Direction direction = Direction.from3DDataValue(dirIndex);
            Map<Direction, Integer> map;
            switch (changeType) {
                case 0 -> map = energyFaceMode;
                case 1 -> map = itemFaceMode;
                case 2 -> map = fluidFaceMode;
                default -> {
                    return;
                }
            }
            int mode = map.getOrDefault(direction, FaceOption.OFF) + 1;
            if (mode >= FaceOption.size()) mode = 0;
            map.put(direction, mode);
            setChanged();
            wakeForConfig();
            // Immediately sync arrays to match updated maps, preventing stale
            // window between doBaseData ticks. Use local reads for consistency.
            int newEnergyMode = energyFaceMode.getOrDefault(direction, FaceOption.OFF);
            int newItemMode = itemFaceMode.getOrDefault(direction, FaceOption.OFF);
            int newFluidMode = fluidFaceMode.getOrDefault(direction, FaceOption.OFF);
            energyFaceData[dirIndex] = newEnergyMode;
            itemFaceData[dirIndex] = newItemMode;
            fluidFaceData[dirIndex] = newFluidMode;
            // 完整同步全部 6 面 × 3 类型（int[] 元素变更不触发 @DescSynced；
            // 单面同步会导致其他面/其他类型保持旧值——进入界面时选中的类型才更新）。
            syncAllFacesToClients();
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

    /** 推送全部 6 面 × 3 类型 faceData 到 tracking 客户端（逐面复用 rpcSyncFaceInfo）。 */
    private void syncAllFacesToClients() {
        // 客户端 createUI 重建 menu 时无 server level，rpcToTracking 会抛
        // "BlockEntity is not on a server"（面配置修复 5c672bf 引入的回归）——服务端才推送。
        if (level == null || level.isClientSide()) {
            return;
        }
        for (Direction d : Direction.values()) {
            int idx = d.get3DDataValue();
            rpcToTracking("rpcSyncFaceInfo", idx, energyFaceData[idx], itemFaceData[idx], fluidFaceData[idx]);
        }
    }

    // ───── 主动物品 IO（面配置 IN=主动输入 / OUT=主动输出，64/tick）─────

    /** 机器主动拉取/推出的统一传输量（化繁为简：与管道一致 64/tick）。 */
    private static final int ACTIVE_IO_RATE = 64;

    /**
     * 主动物品 IO：按面配置执行机器自身的拉取/推送（每 tick 调用一次）。
     * IN 面 → 从相邻容器拉取到输入槽；OUT 面 → 从输出槽推送到相邻容器。
     * 相邻为管道时跳过（管道由逐级传递独立处理）。
     */
    private void doActiveItemIo() {
        if (level == null || level.isClientSide() || itemHandler == null) {
            return;
        }
        for (Direction direction : Direction.values()) {
            int mode = itemFaceMode.getOrDefault(direction, FaceOption.OFF);
            if (mode == FaceOption.IN) {
                activePullItems(direction);
            } else if (mode == FaceOption.OUT) {
                activePushItems(direction);
            }
        }
    }

    /** 主动输入：从该面相邻容器拉取物品到机器输入槽（每 tick 最多 {@link #ACTIVE_IO_RATE}）。 */
    private void activePullItems(Direction direction) {
        BlockPos sourcePos = worldPosition.relative(direction);
        if (level.getBlockEntity(sourcePos) instanceof PipeBlockEntity) {
            return; // 相邻为管道：由管道逐级传递处理，机器不主动跨管道拉
        }
        IItemHandler source = TransferNetworks.getItems(level, sourcePos, direction.getOpposite());
        if (source == null) {
            return;
        }
        int remaining = ACTIVE_IO_RATE;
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

    /** 主动输出：从机器输出槽推送物品到该面相邻容器（每 tick 最多 {@link #ACTIVE_IO_RATE}）。 */
    private void activePushItems(Direction direction) {
        BlockPos targetPos = worldPosition.relative(direction);
        if (level.getBlockEntity(targetPos) instanceof PipeBlockEntity) {
            return; // 相邻为管道：由管道逐级传递处理
        }
        IItemHandler sink = TransferNetworks.getItems(level, targetPos, direction.getOpposite());
        if (sink == null) {
            return;
        }
        int remaining = ACTIVE_IO_RATE;
        for (int slot = 0; slot < itemHandler.getSlots() && remaining > 0; slot++) {
            if (!slotType(slot).canOut()) {
                continue; // 仅输出槽
            }
            ItemStack stack = itemHandler.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int toPush = Math.min(stack.getCount(), remaining);
            ItemStack toInsert = stack.copy();
            toInsert.setCount(toPush);
            ItemStack leftover = TransferNetworks.insertItem(sink, toInsert, false);
            int accepted = toPush - leftover.getCount();
            if (accepted > 0) {
                itemHandler.extractItem(slot, accepted, false);
                remaining -= accepted;
            }
        }
    }

    // ───── 主动能量 IO（能量单元/发电机向相邻机器主动推送）─────

    /**
     * 能量主动输出：向相邻能量接收方（机器/Cable）主动推送能量。
     * 修复：能量单元（Cell/CreativeCell）仅被动暴露 capability，Cable 可抽取，
     * 但相邻机器（无 Cable 时）无法直接获得能量。主动推送使能量单元能直接供电相邻机器。
     * <p>
     * 仅对 energyFaceMode 为 OUT/BOTH 的面推送；每 tick 最多 {@link #maxExtractEnergy}。
     */
    protected void doActiveEnergyIo() {
        if (level == null || level.isClientSide() || energyStorage == null) {
            return;
        }
        for (Direction direction : Direction.values()) {
            int mode = energyFaceMode.getOrDefault(direction, initialFaceModeEnergy());
            if (mode != FaceOption.OUT && mode != FaceOption.BOTH) {
                continue;
            }
            if (canExtractEnergy(direction) && !canExternalExtract()) {
                continue;
            }
            IEnergyStorage sink = TransferNetworks.getEnergy(level, worldPosition.relative(direction), direction.getOpposite());
            if (sink == null || !sink.canReceive()) {
                continue;
            }
            // 本机可推能量 = min(储能, maxExtractEnergy)
            int available = Math.min(energyStorage.getEnergyStored(), maxExtractEnergy);
            if (available <= 0) {
                continue;
            }
            int accepted = sink.receiveEnergy(available, false);
            if (accepted > 0) {
                energyStorage.extractEnergy(accepted, false);
            }
        }
    }

    /** 尝试将物品插入机器输入槽（slotType canIn），返回剩余。 */
    private ItemStack insertIntoInputSlots(ItemStack stack, boolean simulate) {
        ItemStack remaining = stack;
        for (int slot = 0; slot < itemHandler.getSlots() && !remaining.isEmpty(); slot++) {
            if (!slotType(slot).canIn()) {
                continue;
            }
            remaining = itemHandler.insertItem(slot, remaining, simulate);
        }
        return remaining;
    }

    /** S→C: 同步面配置到客户端 */
    @RPCMethod
    public void rpcSyncFaceInfo(RPCSender sender, int dirIndex, int energyMode, int itemMode, int fluidMode) {
        // Guard: only accept from server (executeClient uses RPCSender.ofServer()),
        // and validate dirIndex range to prevent ArrayIndexOutOfBoundsException.
        if (sender.isServer() && isValidFaceIndex(dirIndex)) {
            energyFaceData[dirIndex] = energyMode;
            itemFaceData[dirIndex] = itemMode;
            fluidFaceData[dirIndex] = fluidMode;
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
        inventoryBuilder.accept(root);
        if (supportsUpgradeSlots()) {
            KERMachineBlockUIFactory.addUpgradeSlots(root, this);
        }
        KERMachineBlockUIFactory.addPlayerInventory(root);
        KERMachineBlockUIFactory.addCommonSidebar(root, holder, this, new KERMachineBlockUIFactory.UIState(holder));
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
