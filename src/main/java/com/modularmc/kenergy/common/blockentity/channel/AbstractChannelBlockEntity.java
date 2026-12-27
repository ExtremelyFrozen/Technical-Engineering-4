package com.modularmc.kenergy.common.blockentity.channel;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.KERConstants;
import com.modularmc.kenergy.api.blockentity.CmMachineBlockEntity;
import com.modularmc.kenergy.api.capability.MachineEnergyStorage;
import com.modularmc.kenergy.api.capability.MachineFluidTank;
import com.modularmc.kenergy.api.option.FaceOption;
import com.modularmc.kenergy.common.blockentity.PipeBlockEntity;
import com.modularmc.kenergy.common.blockentity.TransferNetworks;
import com.modularmc.kenergy.common.channel.ChannelKey;
import com.modularmc.kenergy.common.channel.ChannelRegistry;
import com.modularmc.kenergy.common.channel.ChannelType;
import com.modularmc.kenergy.common.channel.ChannelVisibility;
import com.modularmc.kenergy.common.channel.SharedStorage;
import com.modularmc.kenergy.utils.ComponentHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextField;
import com.lowdragmc.lowdraglib2.gui.ui.event.HoverTooltips;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import com.lowdragmc.lowdraglib2.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib2.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib2.syncdata.annotation.RPCMethod;
import com.lowdragmc.lowdraglib2.syncdata.rpc.RPCSender;
import dev.vfyjxf.taffy.style.TaffyPosition;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * 频道方块基类（末影箱模式）。
 * <p>
 * 接入（{@link #join}）后与同名称+同类型的其他频道方块共享同一虚拟存储
 * （{@link SharedStorage}，全局跨维度）；接入后槽位直接绑定共享存储，无需逐 tick
 * 轮询搬运。退出（{@link #leave}）时本地缓冲内容优先回流频道共享存储，频道满则留本地缓冲。
 * <p>
 * RPC 语义：C→S 经 {@code rpcToServer} 发起，服务端处理器以 {@code sender.isRemote()}
 * 守卫；S→C 单播经 {@code rpcToPlayer}、广播经 {@code rpcToTracking}，客户端处理器以
 * {@code sender.isServer()} 守卫。
 */
public abstract class AbstractChannelBlockEntity extends CmMachineBlockEntity {

    /** 频道名输入合法字符（排除目录分隔符 ':' ';'，最长 16 字符）。 */
    private static final Pattern CHANNEL_NAME_PATTERN = Pattern.compile("^[\\w\\u4e00-\\u9fa5\\- ]{1,16}$");

    /** 已接入的频道名；空串表示未接入。@Persisted 存档持久化，@DescSynced 客户端同步。 */
    @Persisted
    @DescSynced
    protected String channelId = "";

    /** 已接入频道的当前成员数（服务端 tick 刷新）；@DescSynced 同步客户端推算共享槽位上限（64×成员数）。 */
    @Persisted
    @DescSynced
    protected int joinedMemberCount = 0;

    /** 客户端 UI 频道目录缓存（服务端 RPC 推送，格式 name:count;name:count）。 */
    private String directoryData = "";

    /** 物品 UI 门面 handler（服务端接入态动态委托共享存储，客户端委托本地缓冲）。 */
    private ChannelItemHandlerFacade itemFacade;

    private boolean chunkUnloadingLocal = false;

    public AbstractChannelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setEfficiency(0);
    }

    @Override
    public boolean hasUpgrade() {
        return false;
    }

    @Override
    public boolean supportsUpgradeSlots() {
        return false;
    }

    @Override
    protected boolean enforcesUniqueItemSlots() {
        // 频道是共享存储，同一物品跨成员槽聚合是核心用法
        return false;
    }

    @Override
    public boolean hasSideBar() {
        return true;
    }

    @Override
    public int initialFaceModeEnergy() {
        return FaceOption.OFF;
    }

    @Override
    public int initialFaceModeItem() {
        return FaceOption.OFF;
    }

    @Override
    public int initialFaceModeFluid() {
        return FaceOption.OFF;
    }

    // ───── 频道接入状态 ─────

    /** 该频道方块的存储类型（与子类一一对应）。 */
    protected abstract ChannelType channelType();

    public boolean isJoined() {
        return channelId != null && !channelId.isEmpty();
    }

    public String joinedChannelName() {
        return channelId == null ? "" : channelId;
    }

    /** 已接入频道的成员数（客户端同步值；未接入恒 0）。 */
    public int joinedMemberCount() {
        return joinedMemberCount;
    }

    protected ChannelKey channelKey(String name) {
        return new ChannelKey(name, channelType());
    }

    protected ChannelKey joinedKey() {
        return isJoined() ? channelKey(channelId) : null;
    }

    /** 成员唯一标识：维度 + 坐标（跨维度可区分）。 */
    public String memberId() {
        return level != null ? level.dimension().location().toString() + ":" + worldPosition.toShortString() : worldPosition.toShortString();
    }

    protected ChannelRegistry registry() {
        if (level == null || level.isClientSide()) {
            return null;
        }
        return ChannelRegistry.get(level.getServer());
    }

    /** 接入态下当前频道的共享存储；未接入或客户端返回 null。 */
    public SharedStorage sharedStorage() {
        ChannelRegistry reg = registry();
        ChannelKey key = joinedKey();
        return reg == null || key == null ? null : reg.get(key);
    }

    // ───── 接入 / 退出 ─────

    /**
     * 接入频道。本地内容并入共享存储（频道满留本地）；同一成员重复接入同一
     * 频道幂等返回 false。已接入其他频道时先退出旧频道。
     *
     * @return true 表示接入成功
     */
    public boolean join(String name) {
        return join(name, null);
    }

    /**
     * 带操作者校验的接入入口（UI / 连接器使用）：私有频道仅所有者可接入；
     * playerId 为 null 时保持内部/测试直连语义（不校验可见性）。
     */
    public boolean join(String name, @Nullable UUID playerId) {
        if (level == null || level.isClientSide()) {
            return false;
        }
        if (!isValidChannelName(name)) {
            return false;
        }
        if (isJoined() && channelId.equals(name)) {
            return false;
        }
        ChannelRegistry reg = registry();
        if (reg == null) {
            return false;
        }
        ChannelKey key = channelKey(name);
        // 已存在的私有频道：非所有者直接拒绝，且不得先退出旧频道。
        if (reg.get(key) != null && playerId != null && !reg.isVisibleTo(key, playerId.toString())) {
            return false;
        }
        if (isJoined()) {
            leave();
        }
        if (reg.get(key) == null) {
            reg.getOrCreate(key, ChannelVisibility.PUBLIC, null);
        }
        reg.join(key, memberId());
        channelId = name;
        joinedMemberCount = reg.memberCount(key);
        // join 本地内容并入共享（满留本地）
        pushLocalToShared();
        markDirty();
        setActive(true);
        return true;
    }

    /**
     * 退出频道。本地缓冲内容优先回流频道共享存储，频道满则留本地缓冲；
     * 共享容量按成员数重算（拒绝缩容由 SharedStorage 保证，内容不丢）。
     *
     * @return true 表示退出成功
     */
    public boolean leave() {
        if (!isJoined()) {
            return false;
        }
        if (level == null || level.isClientSide()) {
            return false;
        }
        ChannelRegistry reg = registry();
        ChannelKey key = joinedKey();
        if (reg != null && key != null) {
            // 先注销成员使共享容量按剩余成员数重算，再回流本地内容；
            // 回流异常时不会残留幽灵成员占用共享上限。
            reg.leave(key, memberId());
            try {
                pushLocalToShared();
            } catch (Exception e) {
                KER.LOGGER.error("[Channel] Failed to push local buffer to shared storage on leave at {}",
                        worldPosition, e);
            }
        }
        channelId = "";
        joinedMemberCount = 0;
        markDirty();
        setActive(false);
        return true;
    }

    /**
     * 本地缓冲内容并入共享存储（满留本地）。子类按存储类型实现。
     * join 与 leave 共用：join 时并入本地已有内容，leave 时回流断开。
     */
    protected abstract void pushLocalToShared();

    private static boolean isValidChannelName(String name) {
        return name != null && CHANNEL_NAME_PATTERN.matcher(name).matches();
    }

    // ───── tick：零 tick 传输 ─────

    @Override
    public void tick() {
        doBaseData();
        setActive(isJoined());
        refreshJoinedMemberCount();
    }

    /** 服务端每 tick 刷新已接入频道的成员数（@DescSynced 同步客户端，驱动共享槽位上限显示）。 */
    private void refreshJoinedMemberCount() {
        if (level == null || level.isClientSide() || !isJoined()) {
            return;
        }
        ChannelRegistry reg = registry();
        ChannelKey key = joinedKey();
        if (reg == null || key == null) {
            return;
        }
        int count = reg.memberCount(key);
        if (joinedMemberCount != count) {
            joinedMemberCount = count;
        }
    }

    // ───── 生命周期：方块破坏时断开频道（chunk unload 不断开）─────

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        chunkUnloadingLocal = true;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        chunkUnloadingLocal = false;
    }

    @Override
    public void setRemoved() {
        boolean shouldLeave = !chunkUnloadingLocal && level != null && !level.isClientSide() && isJoined();
        // 必须先标记 removed 再 leave：leave 会调用 setActive(false) 回写方块状态，
        // 而 setActive 仅在 isRemoved() 时跳过回写。
        super.setRemoved();
        if (shouldLeave) {
            leave();
        }
    }

    // ───── 面能力：未接入不暴露；接入态由子类指向共享 handler ─────

    @Override
    public boolean hasFaceCapabilityEnergy(Direction side) {
        return false;
    }

    @Override
    public boolean hasFaceCapabilityItem(Direction side) {
        return false;
    }

    @Override
    public boolean hasFaceCapabilityFluid(Direction side) {
        return false;
    }

    /**
     * 频道只有自己那一种资源页：基类按「有没有 handler/罐体」判定会误判——三个频道都建了
     * 本地缓冲（能量频道有 10000FE、物品频道有 9 槽、流体频道有 2 罐），照基类算会出现
     * 物品频道也能配能量面这种无意义页。
     */
    @Override
    protected boolean supportsFaceResource(int changeType) {
        return switch (channelType()) {
            case ITEM -> changeType == FaceOption.TYPE_ITEM;
            case FLUID -> changeType == FaceOption.TYPE_FLUID;
            case ENERGY -> changeType == FaceOption.TYPE_ENERGY;
        };
    }

    // ───── 频道主动 IO：拉取/推送都写共享存储 ─────
    // 面是共享存储的接入点，但频道自己也可以替玩家搬运：主动输入把相邻容器搬进共享，
    // 主动输出把共享搬进相邻容器。两侧都直接读写 SharedStorage，不能碰本地缓冲——
    // 接入态 UI 槽位绑定的是共享存储，写本地缓冲会出现「界面槽位不刷新」。

    @Override
    protected boolean supportsFaceDirection(int changeType, int mode) {
        // 频道是共享存储：向内向外都真实存在，四态全部可选（资源页仍由 supportsFaceResource 限定）
        return true;
    }

    @Override
    protected boolean supportsFaceOnSide(Direction direction) {
        // 只有朝向外侧、模型突出的那一面接容器（capability 也只在这一面暴露），
        // 其余五面配了无处可用；不收窄会让面板出现「改一个面连带改另一个面」的假象。
        return direction == getFacing();
    }

    @Override
    protected void doActiveItemIo() {
        if (channelType() != ChannelType.ITEM) {
            return;
        }
        SharedStorage shared = activeSharedStorage();
        if (shared == null) {
            return;
        }
        boolean activeIn = isFaceActiveInput(FaceOption.TYPE_ITEM);
        boolean activeOut = isFaceActiveOutput(FaceOption.TYPE_ITEM);
        if (!activeIn && !activeOut) {
            return;
        }
        IItemHandler handler = shared.getItemHandler();
        for (Direction direction : Direction.values()) {
            if (!hasFaceCapabilityItem(direction)) {
                continue;
            }
            int mode = itemFaceMode.getOrDefault(direction, FaceOption.OFF);
            if (FaceOption.machinePulls(mode, activeIn)) {
                pullItems(direction, handler);
            }
            if (FaceOption.machinePushes(mode, activeOut)) {
                pushItems(direction, handler);
            }
        }
    }

    /**
     * 从相邻容器拉物品进共享槽位。
     * <p>
     * 记账口径与机器主动拉取一致：模拟抽 → 模拟插 → 实抽 → 实插，实插不足退回源。
     * 目标必须是共享 handler 而不是本地缓冲——接入态 UI 槽位绑定的是共享存储，
     * 写本地缓冲会出现「界面槽位不刷新」。
     */
    private void pullItems(Direction direction, IItemHandler target) {
        BlockPos sourcePos = worldPosition.relative(direction);
        if (level.getBlockEntity(sourcePos) instanceof PipeBlockEntity) {
            return; // 相邻为管道：由管道逐级传递处理，频道不跨管道拉
        }
        IItemHandler source = TransferNetworks.getItems(level, sourcePos, direction.getOpposite());
        if (source == null) {
            return;
        }
        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack simulated = source.extractItem(slot, Integer.MAX_VALUE, true);
            if (simulated.isEmpty()) {
                continue;
            }
            ItemStack simLeft = TransferNetworks.insertItem(target, simulated.copy(), true);
            int accepted = simulated.getCount() - simLeft.getCount();
            if (accepted <= 0) {
                continue;
            }
            ItemStack extracted = source.extractItem(slot, accepted, false);
            if (extracted.isEmpty()) {
                continue;
            }
            ItemStack leftover = TransferNetworks.insertItem(target, extracted.copy(), false);
            if (!leftover.isEmpty()) {
                // 防御竞态：实插失败的部分退回源
                TransferNetworks.insertItem(source, leftover, false);
            }
        }
    }

    /** 把共享槽位搬进相邻容器（同 tick 搬空该槽，目标拒收则停止）。 */
    private void pushItems(Direction direction, IItemHandler source) {
        BlockPos targetPos = worldPosition.relative(direction);
        if (level.getBlockEntity(targetPos) instanceof PipeBlockEntity) {
            return;
        }
        IItemHandler sink = TransferNetworks.getItems(level, targetPos, direction.getOpposite());
        if (sink == null) {
            return;
        }
        for (int slot = 0; slot < source.getSlots(); slot++) {
            while (true) {
                ItemStack stack = source.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    break;
                }
                int countBefore = stack.getCount();
                ItemStack simExtract = source.extractItem(slot, countBefore, true);
                if (simExtract.isEmpty()) {
                    break;
                }
                ItemStack simLeft = TransferNetworks.insertItem(sink, simExtract.copy(), true);
                int acceptable = simExtract.getCount() - simLeft.getCount();
                if (acceptable <= 0) {
                    break;
                }
                ItemStack extracted = source.extractItem(slot, acceptable, false);
                if (extracted.isEmpty()) {
                    break;
                }
                ItemStack leftover = TransferNetworks.insertItem(sink, extracted.copy(), false);
                if (!leftover.isEmpty()) {
                    TransferNetworks.insertItem(source, leftover, false);
                    break;
                }
                if (source.getStackInSlot(slot).getCount() >= countBefore) {
                    break;
                }
            }
        }
    }

    @Override
    protected void doActiveFluidIo() {
        if (channelType() != ChannelType.FLUID) {
            return;
        }
        SharedStorage shared = activeSharedStorage();
        if (shared == null) {
            return;
        }
        List<MachineFluidTank> tanks = shared.getTanks();
        boolean activeIn = isFaceActiveInput(FaceOption.TYPE_FLUID);
        boolean activeOut = isFaceActiveOutput(FaceOption.TYPE_FLUID);
        if (!activeIn && !activeOut) {
            return;
        }
        for (Direction direction : Direction.values()) {
            if (!hasFaceCapabilityFluid(direction)) {
                continue;
            }
            int mode = fluidFaceMode.getOrDefault(direction, FaceOption.OFF);
            if (FaceOption.machinePulls(mode, activeIn)) {
                pullFluids(direction, tanks);
            }
            if (FaceOption.machinePushes(mode, activeOut)) {
                pushFluids(direction, tanks);
            }
        }
    }

    /** 从相邻容器拉流体进共享罐（模拟抽 → 模拟灌 → 实抽 → 实灌，不足退回源）。 */
    private void pullFluids(Direction direction, List<MachineFluidTank> target) {
        BlockPos sourcePos = worldPosition.relative(direction);
        if (level.getBlockEntity(sourcePos) instanceof PipeBlockEntity) {
            return;
        }
        IFluidHandler source = TransferNetworks.getFluids(level, sourcePos, direction.getOpposite());
        if (source == null) {
            return;
        }
        for (int tank = 0; tank < source.getTanks(); tank++) {
            FluidStack inTank = source.getFluidInTank(tank);
            if (inTank.isEmpty()) {
                continue;
            }
            FluidStack simulated = source.drain(inTank.copy(), IFluidHandler.FluidAction.SIMULATE);
            if (simulated.isEmpty()) {
                continue;
            }
            int acceptable = fillTanks(target, simulated.copy(), IFluidHandler.FluidAction.SIMULATE);
            if (acceptable <= 0) {
                continue;
            }
            FluidStack drained = source.drain(simulated.copyWithAmount(acceptable),
                    IFluidHandler.FluidAction.EXECUTE);
            if (drained.isEmpty()) {
                continue;
            }
            int filled = fillTanks(target, drained.copy(), IFluidHandler.FluidAction.EXECUTE);
            if (filled < drained.getAmount()) {
                source.fill(drained.copyWithAmount(drained.getAmount() - filled),
                        IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    /** 把共享罐搬进相邻容器（逐罐推送，目标拒收或罐空即停）。 */
    private void pushFluids(Direction direction, List<MachineFluidTank> tanks) {
        BlockPos targetPos = worldPosition.relative(direction);
        if (level.getBlockEntity(targetPos) instanceof PipeBlockEntity) {
            return;
        }
        IFluidHandler sink = TransferNetworks.getFluids(level, targetPos, direction.getOpposite());
        if (sink == null) {
            return;
        }
        for (MachineFluidTank tank : tanks) {
            pushFluidTank(tank, sink);
        }
    }

    /** 把一份流体灌进共享罐组，返回实际灌入量（不修改入参 amount 以外的内容）。 */
    private static int fillTanks(List<MachineFluidTank> tanks, FluidStack stack, IFluidHandler.FluidAction action) {
        int filled = 0;
        for (MachineFluidTank tank : tanks) {
            int remaining = stack.getAmount() - filled;
            if (remaining <= 0) {
                break;
            }
            filled += tank.fill(stack.copyWithAmount(remaining), action);
        }
        return filled;
    }

    @Override
    protected void doActiveEnergyIo() {
        if (channelType() != ChannelType.ENERGY) {
            return;
        }
        SharedStorage shared = activeSharedStorage();
        if (shared == null) {
            return;
        }
        MachineEnergyStorage handler = shared.getEnergy();
        boolean activeIn = isFaceActiveInput(FaceOption.TYPE_ENERGY);
        boolean activeOut = isFaceActiveOutput(FaceOption.TYPE_ENERGY);
        if (!activeIn && !activeOut) {
            return;
        }
        for (Direction direction : Direction.values()) {
            if (!hasFaceCapabilityEnergy(direction)) {
                continue;
            }
            int mode = energyFaceMode.getOrDefault(direction, FaceOption.OFF);
            if (FaceOption.machinePulls(mode, activeIn)) {
                pullEnergy(direction, handler);
            }
            if (FaceOption.machinePushes(mode, activeOut)) {
                pushEnergy(direction, handler);
            }
        }
    }

    /** 把共享单元的电送到相邻接收方（模拟取 → 模拟收 → 实取 → 实收，不足退回）。 */
    private void pushEnergy(Direction direction, MachineEnergyStorage source) {
        int available = source.getEnergyStored();
        if (available <= 0) {
            return;
        }
        IEnergyStorage sink = TransferNetworks.getEnergy(level, worldPosition.relative(direction),
                direction.getOpposite());
        if (sink == null || !sink.canReceive()) {
            return;
        }
        int simExtract = source.extractEnergy(available, true);
        if (simExtract <= 0) {
            return;
        }
        int acceptable = sink.receiveEnergy(simExtract, true);
        if (acceptable <= 0) {
            return;
        }
        int drained = source.extractEnergy(acceptable, false);
        if (drained <= 0) {
            return;
        }
        int received = sink.receiveEnergy(drained, false);
        if (received < drained) {
            source.receiveEnergy(drained - received, false);
        }
    }

    /** 从相邻能量源拉电进共享单元（模拟抽 → 模拟收 → 实抽 → 实收，不足退回源）。 */
    private void pullEnergy(Direction direction, MachineEnergyStorage target) {
        int space = target.getMaxEnergyStored() - target.getEnergyStored();
        if (space <= 0) {
            return;
        }
        IEnergyStorage source = TransferNetworks.getEnergy(level, worldPosition.relative(direction),
                direction.getOpposite());
        if (source == null || !source.canExtract()) {
            return;
        }
        int available = source.extractEnergy(space, true);
        if (available <= 0) {
            return;
        }
        int acceptable = target.receiveEnergy(available, true);
        if (acceptable <= 0) {
            return;
        }
        int drained = source.extractEnergy(acceptable, false);
        if (drained <= 0) {
            return;
        }
        int received = target.receiveEnergy(drained, false);
        if (received < drained) {
            source.receiveEnergy(drained - received, false);
        }
    }

    /** 接入态才允许主动搬运：未接入时面能力本身就不暴露，也没有共享存储可写。 */
    private SharedStorage activeSharedStorage() {
        if (level == null || level.isClientSide() || !isJoined()) {
            return null;
        }
        return sharedStorage();
    }

    // ───── 物品 UI 门面（零 tick：接入后槽位直接绑定共享存储）─────

    public ChannelItemHandlerFacade getChannelItemFacade() {
        if (itemFacade == null) {
            itemFacade = new ChannelItemHandlerFacade(this);
        }
        return itemFacade;
    }

    // ───── RPC：频道目录同步 + 创建/接入/退出 ─────
    // LDLib2 语义：C→S 包在服务端执行时 sender=RPCSender.ofClient(player)（isRemote()=true、asPlayer()=玩家）；
    // S→C 包在客户端执行时 sender=RPCSender.ofServer()（isServer()=true）。

    /** C→S：请求频道目录（UI 打开时）。 */
    @RPCMethod
    public void rpcRequestChannelDirectory(RPCSender sender) {
        if (sender.isRemote() && sender.asPlayer() != null) {
            rpcToPlayer(sender.asPlayer(), "rpcSyncChannelDirectory", encodeDirectory(sender.asPlayer()));
        }
    }

    /** S→C：推送频道目录（name:count;name:count，按类型过滤）。 */
    @RPCMethod
    public void rpcSyncChannelDirectory(RPCSender sender, String directory) {
        if (sender.isServer()) {
            this.directoryData = directory == null ? "" : directory;
        }
    }

    /** C→S：创建频道（命名 + 可见性，visibility: 1=公开 0=私有）。 */
    @RPCMethod
    public void rpcCreateChannel(RPCSender sender, String name, int visibility) {
        if (!sender.isRemote() || !isValidChannelName(name) || sender.asPlayer() == null) {
            return;
        }
        ChannelRegistry reg = registry();
        if (reg == null) {
            return;
        }
        ChannelKey key = channelKey(name);
        if (reg.get(key) == null) {
            reg.getOrCreate(key, ChannelVisibility.fromWire(visibility), sender.asPlayer().getUUID().toString());
        }
        pushDirectory(sender.asPlayer());
    }

    /** C→S：接入频道。 */
    @RPCMethod
    public void rpcJoinChannel(RPCSender sender, String name) {
        if (!sender.isRemote() || !isValidChannelName(name) || sender.asPlayer() == null) {
            return;
        }
        if (join(name, sender.asPlayer().getUUID())) {
            pushDirectory(sender.asPlayer());
        }
    }

    /** C→S：退出当前频道。 */
    @RPCMethod
    public void rpcLeaveChannel(RPCSender sender) {
        if (!sender.isRemote()) {
            return;
        }
        if (leave()) {
            pushDirectory(sender.asPlayer());
        }
    }

    /** C→S：切换当前频道可见性（1=公开 0=私有），仅所有者可操作。 */
    @RPCMethod
    public void rpcSetChannelVisibility(RPCSender sender, int visibility) {
        if (!sender.isRemote() || sender.asPlayer() == null) {
            return;
        }
        ChannelRegistry reg = registry();
        ChannelKey key = joinedKey();
        if (reg == null || key == null) {
            return;
        }
        if (reg.setVisibility(key, sender.asPlayer().getUUID().toString(), ChannelVisibility.fromWire(visibility))) {
            pushDirectory(sender.asPlayer());
        }
    }

    /**
     * C→S：删除当前接入频道。仅空频道可删（共享内容全空且无其他成员，操作者自身除外）；
     * 非空频道不执行、频道保留。操作者自身也是成员——先退出清空成员集再删；成功后推送目录同步。
     */
    @RPCMethod
    public void rpcDeleteChannel(RPCSender sender) {
        if (!sender.isRemote() || sender.asPlayer() == null) {
            return;
        }
        ChannelRegistry reg = registry();
        ChannelKey key = joinedKey();
        if (reg == null || key == null || !reg.canManage(key, sender.asPlayer().getUUID().toString())) {
            return;
        }
        SharedStorage storage = reg.get(key);
        // 非空频道拒绝：共享内容残留或其他成员仍在（操作者不退出、频道保留）
        if (storage == null || !storage.isEmpty() || reg.memberCount(key) > 1) {
            return;
        }
        // 操作者自身也是成员：先退出清空成员集（本地缓冲不回流量——频道整体删除），再删频道
        reg.leave(key, memberId());
        if (reg.remove(key)) {
            channelId = "";
            joinedMemberCount = 0;
            markDirty();
            setActive(false);
            pushDirectory(sender.asPlayer());
        }
    }

    private void pushDirectory(ServerPlayer player) {
        if (player != null) {
            rpcToPlayer(player, "rpcSyncChannelDirectory", encodeDirectory(player));
        }
    }

    /**
     * 仅输出查看者可见的频道：name:members:public:owned;
     * public/owned 均为 1/0，其中 owned 表示该查看者是否可管理此频道。
     */
    private String encodeDirectory(@Nullable ServerPlayer viewer) {
        ChannelRegistry reg = registry();
        if (reg == null) {
            return "";
        }
        String viewerId = viewer == null ? null : viewer.getUUID().toString();
        StringBuilder sb = new StringBuilder();
        for (ChannelKey key : reg.listChannels(channelType())) {
            if (!reg.isVisibleTo(key, viewerId)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(key.name()).append(':').append(reg.memberCount(key))
                    .append(':').append(reg.visibility(key).wireValue())
                    .append(':').append(reg.canManage(key, viewerId) ? 1 : 0);
        }
        return sb.toString();
    }

    private List<ChannelEntry> parseDirectory() {
        List<ChannelEntry> entries = new ArrayList<>();
        if (directoryData == null || directoryData.isEmpty()) {
            return entries;
        }
        for (String part : directoryData.split(";")) {
            if (part.isEmpty()) {
                continue;
            }
            String[] fields = part.split(":", -1);
            if (fields.length < 2 || fields[0].isEmpty()) {
                continue;
            }
            try {
                int members = Integer.parseInt(fields[1]);
                boolean isPublic = fields.length < 3 || "1".equals(fields[2]);
                boolean owned = fields.length >= 4 && "1".equals(fields[3]);
                entries.add(new ChannelEntry(fields[0], members, isPublic, owned));
            } catch (NumberFormatException ignored) {
                // 防御性解析：跳过损坏片段（服务端编码受频道名正则约束，正常不会出现）
            }
        }
        return entries;
    }

    @Nullable
    private static ChannelEntry findEntry(List<ChannelEntry> entries, String name) {
        for (ChannelEntry entry : entries) {
            if (entry.name().equals(name)) {
                return entry;
            }
        }
        return null;
    }

    private record ChannelEntry(String name, int members, boolean isPublic, boolean owned) {}

    /** LDLib2 2.2.37 无 HoverTooltips.create 工厂，使用兼容构造器。 */
    private static HoverTooltips tooltip(Component... components) {
        return new HoverTooltips(List.of(components), null, null, null);
    }

    // ───── UI ─────

    protected ModularUI buildChannelUI(BlockUIMenuType.BlockUIHolder holder,
                                       ResourceLocation background,
                                       Consumer<UIElement> inventoryBuilder,
                                       Consumer<UIElement> contentBuilder) {
        return buildMachineUI(holder, background, root -> {
            inventoryBuilder.accept(root);
        }, root -> {
            addChannelEntryWidgets(root, holder);
            contentBuilder.accept(root);
        });
    }

    protected UIElement label(int x, int y, String text) {
        Label label = new Label();
        label.setText(Component.literal(text));
        label.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(x);
            layout.top(y);
        });
        return label;
    }

    /**
     * 频道目录列表左缘：两频道统一为 61 —— 与玩家物品栏第 4 槽（0 基 index 3）左缘对齐
     * （addPlayerInventory 中 InventorySlots 左缘 7、槽 18px 无间隙：7+3×18=61）。
     */
    protected int channelListX() {
        return 61;
    }

    /** 条目背景宽度：两频道统一 46（完整采样 channel_entry_* 素材 46×13 不裁切）。 */
    protected int channelListEntryWidth() {
        return 46;
    }

    /**
     * 频道目录 UI：全局频道列表（按类型过滤，显示名称+成员数）+ 右侧创建按钮 +
     * 频道名输入框 + 点击条目接入 + 接入态「退出」按钮 + 当前频道标识。
     */
    private void addChannelEntryWidgets(UIElement root, BlockUIMenuType.BlockUIHolder holder) {
        var state = ChannelUIState.of(holder);
        int listX = channelListX();
        int entryWidth = channelListEntryWidth();
        int entryX = listX + 1;

        // UI 打开时向服务端请求当前频道目录
        if (holder.player.level().isClientSide()) {
            rpcToServer("rpcRequestChannelDirectory");
        }

        // 列表容器底图：channel_list_bg（69x73 深色容器）
        int listBgWidth = 69;
        var listContainer = absolute(new UIElement(), listX, 5, listBgWidth, 73);
        listContainer.style(style -> style.backgroundTexture(
                SpriteTexture.of(KERConstants.CHANNEL_LIST_BG).setSprite(0, 0, listBgWidth, 73)));
        root.addChild(listContainer);

        var entryBackgrounds = new UIElement[5];
        var entryLabels = new Label[5];
        var miniButtons = new UIElement[5];
        boolean[] entryHovered = new boolean[5];
        boolean[] miniHovered = new boolean[5];
        boolean[] currentFlags = new boolean[5];
        for (int i = 0; i < 5; i++) {
            int entryY = 7 + i * 14;
            int miniY = 6 + i * 14;
            int row = i;
            var background = absolute(new UIElement(), entryX, entryY, entryWidth, 13)
                    .style(style -> style.backgroundTexture(SpriteTexture.of(KERConstants.CHANNEL_ENTRY_BG_NORMAL).setSprite(0, 0, entryWidth, 13)));
            background.addEventListener(UIEvents.MOUSE_ENTER, event -> {
                entryHovered[row] = true;
                applyEntryBackground(background, entryWidth, true);
            });
            background.addEventListener(UIEvents.MOUSE_LEAVE, event -> {
                entryHovered[row] = false;
                applyEntryBackground(background, entryWidth, false);
            });
            background.addEventListener(UIEvents.MOUSE_DOWN, event -> {
                if (event.button == 0) {
                    var entries = parseDirectory();
                    int entryIndex = state.cursorFrom + row;
                    if (entryIndex < entries.size() && !entries.get(entryIndex).name().equals(channelId)) {
                        rpcToServer("rpcJoinChannel", entries.get(entryIndex).name());
                    }
                }
            });
            background.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
                var entries = parseDirectory();
                int entryIndex = state.cursorFrom + row;
                if (entryIndex < entries.size()) {
                    var entry = entries.get(entryIndex);
                    event.hoverTooltips = tooltip(
                            Component.literal(entry.name()).withStyle(ChatFormatting.WHITE),
                            Component.literal("(" + entry.members() + ")").withStyle(ChatFormatting.GRAY),
                            ComponentHelper.translated(entry.isPublic() ? ChatFormatting.GREEN : ChatFormatting.GOLD,
                                    ComponentHelper.getKey(entry.isPublic() ? "channel.visibility.public" : "channel.visibility.private")));
                }
            });
            var label = new Label();
            label.layout(layout -> {
                layout.positionType(TaffyPosition.ABSOLUTE);
                layout.left(entryX + 6);
                layout.top(entryY + 2);
            });
            label.textStyle(style -> style.textShadow(false).fontSize(8));
            var miniButton = absolute(new UIElement(), entryX + entryWidth, miniY, 10, 15)
                    .style(style -> style.backgroundTexture(miniSprite(KERConstants.CHANNEL_ENTRY_STATE_OUT_NORMAL)));
            miniButton.addEventListener(UIEvents.MOUSE_ENTER, event -> {
                miniHovered[row] = true;
                applyMiniIcon(miniButton, currentFlags[row], true);
            });
            miniButton.addEventListener(UIEvents.MOUSE_LEAVE, event -> {
                miniHovered[row] = false;
                applyMiniIcon(miniButton, currentFlags[row], false);
            });
            miniButton.addEventListener(UIEvents.MOUSE_DOWN, event -> {
                if (event.button == 0) {
                    var entries = parseDirectory();
                    int entryIndex = state.cursorFrom + row;
                    if (entryIndex < entries.size()) {
                        String name = entries.get(entryIndex).name();
                        if (isJoined() && name.equals(channelId)) {
                            rpcToServer("rpcLeaveChannel");
                        } else {
                            rpcToServer("rpcJoinChannel", name);
                        }
                    }
                }
            });
            entryBackgrounds[i] = background;
            entryLabels[i] = label;
            miniButtons[i] = miniButton;
            root.addChild(background);
            root.addChild(label);
            root.addChild(miniButton);
        }

        // 翻页按钮（列表容器右上/右下角）：▲上翻右上、▼下翻右下。
        int scrollButtonX = listX + 56;
        var scrollUpButton = channelSheetButton(scrollButtonX, 6, KERConstants.CHANNEL_SCROLL_UP_NORMAL, KERConstants.CHANNEL_SCROLL_UP_HOVER);
        scrollUpButton.setOnClick(event -> state.scrollUp());
        root.addChild(scrollUpButton);

        var scrollDownButton = channelSheetButton(scrollButtonX, 65, KERConstants.CHANNEL_SCROLL_DOWN_NORMAL, KERConstants.CHANNEL_SCROLL_DOWN_HOVER);
        scrollDownButton.setOnClick(event -> state.scrollDown(parseDirectory().size()));
        root.addChild(scrollDownButton);

        // 右侧操作区：频道名输入框 + 创建按钮 + 当前频道标识 + 退出按钮。
        var nameField = new TextField();
        nameField.setText("");
        nameField.setTextRegexValidator("^[\\w\\u4e00-\\u9fa5\\- ]+$");
        nameField.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(130);
            layout.top(5);
            layout.width(40);
            layout.height(12);
        });

        var createButton = channelSheetButton(130, 21, KERConstants.CHANNEL_CREATE_NORMAL, KERConstants.CHANNEL_CREATE_HOVER);
        createButton.setOnClick(event -> {
            String name = nameField.getValue() == null ? "" : nameField.getValue().trim();
            if (!name.isEmpty()) {
                rpcToServer("rpcCreateChannel", name, state.createPublic ? 1 : 0);
            }
        });
        createButton.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = tooltip(ComponentHelper.translated(ComponentHelper.getKey("channel.create"))));

        var currentLabel = new Label();
        currentLabel.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(130);
            layout.top(69);
        });
        currentLabel.textStyle(style -> style.textShadow(false).fontSize(8));
        currentLabel.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            if (isJoined()) {
                event.hoverTooltips = tooltip(
                        ComponentHelper.translated(ComponentHelper.getKey("channel.current"))
                                .append(Component.literal(channelId))
                                .withStyle(ChatFormatting.GREEN));
            } else {
                event.hoverTooltips = tooltip(
                        ComponentHelper.translated(ComponentHelper.getKey("channel.current"))
                                .append(ComponentHelper.translated(ComponentHelper.getKey("channel.none"))));
            }
        });

        // 公开/私有切换（原断开按钮槽位复用）：未接入时决定新建频道可见性；
        // 已接入时切换当前频道可见性，仅所有者生效（非所有者保持图案不置灰，tooltip 说明）。
        var visibilityButton = channelSheetButton(130, 53,
                KERConstants.CHANNEL_VISIBILITY_PRIVATE_NORMAL, KERConstants.CHANNEL_VISIBILITY_PRIVATE_HOVER);
        visibilityButton.setOnClick(event -> {
            var entries = parseDirectory();
            if (!isJoined()) {
                state.createPublic = !state.createPublic;
                return;
            }
            var current = findEntry(entries, channelId);
            if (current != null && current.owned()) {
                rpcToServer("rpcSetChannelVisibility", current.isPublic() ? 0 : 1);
            }
        });
        visibilityButton.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            var entries = parseDirectory();
            boolean joinedNow = isJoined();
            var current = joinedNow ? findEntry(entries, channelId) : null;
            boolean isPublic = joinedNow ? (current != null && current.isPublic()) : state.createPublic;
            boolean canToggle = !joinedNow || (current != null && current.owned());
            event.hoverTooltips = tooltip(visibilityTooltip(joinedNow, isPublic, canToggle).toArray(new Component[0]));
        });

        var deleteButton = channelSheetButton(130, 37, KERConstants.CHANNEL_DELETE_NORMAL, KERConstants.CHANNEL_DELETE_HOVER);
        deleteButton.setOnClick(event -> rpcToServer("rpcDeleteChannel"));
        deleteButton.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> event.hoverTooltips = tooltip(ComponentHelper.translated(ComponentHelper.getKey("channel.delete"))));
        deleteButton.setDisplay(false);

        root.addChild(nameField);
        root.addChild(createButton);
        root.addChild(visibilityButton);
        root.addChild(deleteButton);
        root.addChild(currentLabel);

        boolean[] renderedVisibilityPublic = { false };
        Runnable update = () -> {
            var entries = parseDirectory();
            boolean joined = isJoined();
            for (int i = 0; i < 5; i++) {
                int entryIndex = state.cursorFrom + i;
                boolean visible = entryIndex < entries.size();
                entryBackgrounds[i].setDisplay(visible);
                entryLabels[i].setDisplay(visible);
                miniButtons[i].setDisplay(visible);
                if (!visible) {
                    entryHovered[i] = false;
                    miniHovered[i] = false;
                    continue;
                }
                var entry = entries.get(entryIndex);
                boolean current = joined && entry.name().equals(channelId);
                currentFlags[i] = current;
                applyEntryBackground(entryBackgrounds[i], entryWidth, entryHovered[i]);
                entryLabels[i].setText(entryText(entry, current, entryWidth));
                applyMiniIcon(miniButtons[i], current, miniHovered[i]);
            }
            if (joined) {
                String name = channelId;
                currentLabel.setText(Component.literal(
                        approxWidth(name) > CURRENT_LABEL_MAX_WIDTH ? truncateToWidth(name, CURRENT_LABEL_MAX_WIDTH - 5) + "…" : name)
                        .withStyle(ChatFormatting.GREEN));
            } else {
                currentLabel.setText(ComponentHelper.translated(ComponentHelper.getKey("channel.not_joined"))
                        .withStyle(ChatFormatting.GRAY));
            }
            boolean visibilityPublic;
            boolean visibilityManageable;
            if (joined) {
                var currentEntry = findEntry(entries, channelId);
                visibilityPublic = currentEntry != null && currentEntry.isPublic();
                visibilityManageable = currentEntry != null && currentEntry.owned();
            } else {
                visibilityPublic = state.createPublic;
                visibilityManageable = true;
            }
            if (visibilityPublic != renderedVisibilityPublic[0]) {
                applyVisibilityButtonStyle(visibilityButton, visibilityPublic);
                renderedVisibilityPublic[0] = visibilityPublic;
            }
            // 删除按钮（操作区 ✕ 单入口）显示条件：操作者是频道成员（已接入）、有管理权且当前频道为空
            boolean deletable = joined && visibilityManageable && entries.stream()
                    .anyMatch(e -> e.name().equals(channelId) && e.members() <= 1);
            deleteButton.setDisplay(deletable);
        };
        update.run();
        root.addEventListener(UIEvents.TICK, event -> update.run());
    }

    /** 操作区「当前频道」label 文本预算：x=130..172（GUI 176 宽，右缘留边），8px 字体近似宽。 */
    private static final int CURRENT_LABEL_MAX_WIDTH = 42;

    /** 条目行文本：名字 + 成员数，名字按近似宽度截断 + 省略号；当前频道绿色标识。 */
    private static Component entryText(ChannelEntry entry, boolean current, int entryWidth) {
        String name = entry.name();
        int members = entry.members();
        int suffixW = 8 + 6 * String.valueOf(members).length();
        int nameBudget = entryWidth - 6 - suffixW;
        boolean showSuffix = nameBudget >= 12;
        if (!showSuffix) {
            nameBudget = entryWidth - 6;
        }
        String shown = approxWidth(name) > nameBudget ? truncateToWidth(name, nameBudget - 5) + "…" : name;
        Component nameComp = Component.literal(shown)
                .withStyle(current ? ChatFormatting.GREEN : ChatFormatting.WHITE);
        if (showSuffix) {
            return nameComp.copy().append(Component.literal(" (" + members + ")").withStyle(ChatFormatting.GRAY));
        }
        return nameComp;
    }

    /** 8px 字体近似显示宽度：CJK 全角 8px，其余半角按 5px 估算。 */
    private static int approxWidth(String s) {
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            w += Character.UnicodeScript.of(s.charAt(i)) == Character.UnicodeScript.HAN ? 8 : 5;
        }
        return w;
    }

    /** 按 {@link #approxWidth} 截断到 maxWidth 内（调用方已为省略号留出预算）。 */
    private static String truncateToWidth(String s, int maxWidth) {
        if (maxWidth <= 0) {
            return "";
        }
        int w = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int cw = Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN ? 8 : 5;
            if (w + cw > maxWidth) {
                return s.substring(0, i);
            }
            w += cw;
        }
        return s;
    }

    private static <T extends UIElement> T absolute(T element, int x, int y, int width, int height) {
        element.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(x);
            layout.top(y);
            layout.width(width);
            layout.height(height);
        });
        return element;
    }

    /** 频道可见性切换按钮 tooltip：标题 + 当前状态 + 操作说明/无权限说明。 */
    private static List<Component> visibilityTooltip(boolean joined, boolean isPublic, boolean canToggle) {
        List<Component> lines = new ArrayList<>(4);
        lines.add(ComponentHelper.translated(ChatFormatting.GOLD, ComponentHelper.getKey("channel.visibility.title")));
        lines.add(ComponentHelper.translated(isPublic ? ChatFormatting.GREEN : ChatFormatting.GOLD,
                ComponentHelper.getKey(isPublic ? "channel.visibility.public" : "channel.visibility.private")));
        if (!canToggle) {
            lines.add(ComponentHelper.translated(ChatFormatting.GRAY, ComponentHelper.getKey("channel.visibility.only_owner")));
        } else if (!joined) {
            lines.add(ComponentHelper.translated(ChatFormatting.GRAY, ComponentHelper.getKey("channel.visibility.create_hint")));
        } else {
            lines.add(ComponentHelper.translated(ChatFormatting.GRAY, ComponentHelper.getKey("channel.visibility.switch_hint")));
        }
        return lines;
    }

    /** 二态切换按钮换图：公开/私有各自 normal+hover 资源对。 */
    private static void applyVisibilityButtonStyle(Button button, boolean isPublic) {
        ResourceLocation normal = isPublic ? KERConstants.CHANNEL_VISIBILITY_PUBLIC_NORMAL : KERConstants.CHANNEL_VISIBILITY_PRIVATE_NORMAL;
        ResourceLocation hover = isPublic ? KERConstants.CHANNEL_VISIBILITY_PUBLIC_HOVER : KERConstants.CHANNEL_VISIBILITY_PRIVATE_HOVER;
        button.buttonStyle(style -> {
            style.baseTexture(buttonSprite(normal));
            style.hoverTexture(buttonSprite(hover));
            style.pressedTexture(buttonSprite(hover));
        });
    }

    /** 频道面板图标按钮（12x12）：LDLib2 Button 组件 + buttonStyle 三态（base=normal、hover=hover、pressed 复用 hover）。 */
    private static Button channelSheetButton(int x, int y, ResourceLocation normal, ResourceLocation hover) {
        var button = new Button();
        button.noText();
        button.buttonStyle(style -> {
            style.baseTexture(buttonSprite(normal));
            style.hoverTexture(buttonSprite(hover));
            style.pressedTexture(buttonSprite(hover));
        });
        button.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(x);
            layout.top(y);
            layout.width(12);
            layout.height(12);
        });
        return button;
    }

    /** 频道面板按钮图标（12x12 整图）。 */
    private static SpriteTexture buttonSprite(ResourceLocation texture) {
        return SpriteTexture.of(texture).setSprite(0, 0, 12, 12);
    }

    /** 条目行接入状态按钮图标（10x15 整图）。 */
    private static SpriteTexture miniSprite(ResourceLocation texture) {
        return SpriteTexture.of(texture).setSprite(0, 0, 10, 15);
    }

    /** 条目行背景按 hover 态切 in/out。 */
    private static void applyEntryBackground(UIElement background, int entryWidth, boolean hovered) {
        background.style(style -> style.backgroundTexture(
                SpriteTexture.of(hovered ? KERConstants.CHANNEL_ENTRY_BG_HOVER : KERConstants.CHANNEL_ENTRY_BG_NORMAL)
                        .setSprite(0, 0, entryWidth, 13)));
    }

    /** mini 状态按钮按接入态 × hover 态选图。 */
    private static void applyMiniIcon(UIElement mini, boolean current, boolean hovered) {
        ResourceLocation texture = hovered ? (current ? KERConstants.CHANNEL_ENTRY_STATE_IN_HOVER : KERConstants.CHANNEL_ENTRY_STATE_OUT_HOVER) : (current ? KERConstants.CHANNEL_ENTRY_STATE_IN_NORMAL : KERConstants.CHANNEL_ENTRY_STATE_OUT_NORMAL);
        mini.style(style -> style.backgroundTexture(miniSprite(texture)));
    }

    private static final class ChannelUIState {

        private int cursorFrom;
        /** 未接入时新建频道的可见性选择；默认私有。 */
        private boolean createPublic;

        static ChannelUIState of(BlockUIMenuType.BlockUIHolder holder) {
            // UI 实例局部状态：每次打开 GUI 滚动位置从 0 开始
            return new ChannelUIState();
        }

        void scrollUp() {
            cursorFrom = Math.max(0, cursorFrom - 1);
        }

        void scrollDown(int size) {
            if (size <= 5) {
                cursorFrom = 0;
            } else {
                cursorFrom = Math.min(size - 5, cursorFrom + 1);
            }
        }
    }

    /**
     * 该频道是否需要在内部维持能量存储。
     * 仅能量频道返回 true（构造时经 setCapacity 建立真实储能）；
     * 物品/流体频道无能量需求，返回 false 使能量基础设施完全惰性化。
     */
    protected boolean needsEnergyStorage() {
        return false;
    }

    @Override
    public void initMachine() {
        super.initMachine();
        if (needsEnergyStorage()) {
            return;
        }
        // 物品/流体频道不需要能量存储：把能量基础设施清零，避免 initMachine/doBaseData
        // 仍创建并逐 tick 缩放默认 10000FE 的内部缓冲。hasFaceCapabilityEnergy=false 已阻断
        // 外部能量访问，此处进一步确保容量恒为 0（速率为不限，容量 0 即封顶；doBaseData
        // 依赖 energyStorage 非空才继续，因此保留对象本身而非置 null）。
        initialEnergyStorage = 0;
        maxStorageEnergy = 0;
        if (energyStorage != null) {
            energyStorage.setCapacity(0);
        }
    }
}
