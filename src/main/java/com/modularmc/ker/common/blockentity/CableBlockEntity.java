package com.modularmc.ker.common.blockentity;

import com.modularmc.ker.KERConstants;
import com.modularmc.ker.api.blockentity.CmBlockEntity;
import com.modularmc.ker.api.transmission.ConnectionType;
import com.modularmc.ker.api.transmission.ITransmitterProvider;
import com.modularmc.ker.api.transmission.TransmitterNetworkRegistry;
import com.modularmc.ker.api.transmission.energy.EnergyNetwork;
import com.modularmc.ker.api.transmission.energy.EnergyTransmitter;
import com.modularmc.ker.api.transmission.TransmissionTiers;
import com.modularmc.ker.api.transmission.energy.TransmitterEnergyStorage;
import com.modularmc.ker.common.block.machine.BaseMachineBlock;
import com.modularmc.ker.common.block.machine.CableBased;
import com.modularmc.ker.common.block.machine.CableTier;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.utils.SafeOperationHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.modularmc.ker.api.capability.compat.IEnergyStorage;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib2.syncdata.annotation.Persisted;
import com.mojang.serialization.Codec;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * 能量线缆方块实体：接入 1.21.1 传输网络模型。
 * <p>
 * 能量归属网络级缓冲（容量=成员容量之和、吞吐=成员最小值），本地 buffer 仅 orphan 兜底；
 * 连接模式由 {@link EnergyTransmitter} 权威管理（NORMAL/PULL/PUSH），
 * 外观连接位在服务端由 {@link #refreshRenderState()} 写入 BlockState 六向 CONNECTION 属性。
 */
public class CableBlockEntity extends CmBlockEntity implements ITransmitterProvider {

    private static final String TRANSMITTER_KEY = "transmitter";

    public final EnergyTransmitter transmitter;
    private boolean chunkUnloading;

    /**
     * 输出面位图镜像（bit d = Direction d 为 PULL）：LDLib2 @DescSynced 同步到客户端，
     * 供 Jade 显示哪些面处于主动抽取模式；服务端在 notifyChanges 后重写。
     */
    @Persisted
    @DescSynced
    public byte pullFacesMask;

    public CableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        var tierDef = TransmissionTiers.forBlock(state.getBlock());
        long capacity = tierDef != null ? tierDef.capacity() : 1_000L;
        long throughput = tierDef != null ? tierDef.throughput() : 200L;
        this.transmitter = new EnergyTransmitter(this, capacity, throughput);
    }

    /** 对外能量能力：按面门控的 TransmitterEnergyStorage（收发分别受 PULL/PUSH 模式与吞吐限流）。 */
    public IEnergyStorage getEnergy(Direction side) {
        return new TransmitterEnergyStorage(transmitter, side);
    }

    public boolean hasUi() {
        return false;
    }

    @Override
    public EnergyTransmitter getTransmitter() {
        return transmitter;
    }

    @Override
    public boolean isInvalid() {
        return isRemoved();
    }

    @Override
    public void notifyChanges() {
        refreshPullFacesMask();
        markDirty();
        refreshRenderState();
    }

    /** 重算输出面位图镜像（服务端；@DescSynced 变化时自动推客户端）。 */
    private void refreshPullFacesMask() {
        byte mask = 0;
        for (Direction d : Direction.values()) {
            if (transmitter.getConnectionTypeRaw(d) == ConnectionType.PULL) {
                mask |= (byte) (1 << d.ordinal());
            }
        }
        pullFacesMask = mask;
    }

    @Override
    protected void onPlaced() {
        if (level != null && !level.isClientSide()) {
            transmitter.refreshConnections();
            TransmitterNetworkRegistry.join(transmitter);
        }
    }

    @Override
    protected void tick() {
        if (level == null || level.isClientSide()) {
            return;
        }
        // 数据包重载后档位可能被覆写；同步刷新本线缆节点的容量/吞吐字段。
        var tierDef = TransmissionTiers.forBlock(getBlockState().getBlock());
        if (tierDef != null && (transmitter.bufferCapacity != tierDef.capacity()
                || transmitter.throughput != tierDef.throughput())) {
            transmitter.bufferCapacity = tierDef.capacity();
            transmitter.throughput = tierDef.throughput();
        }
        EnergyNetwork net = transmitter.getNetwork();
        boolean active = net != null && net.getLastMoved() > 0;
        setActive(active);
    }

    @Override
    public void refreshRenderState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState current = getBlockState();
        BlockState next = current;
        for (Direction d : Direction.values()) {
            int conn = 0;
            if ((transmitter.getTransmitterConnections() & (1 << d.ordinal())) != 0) {
                conn = 1;
            } else if ((transmitter.getAcceptorConnections() & (1 << d.ordinal())) != 0) {
                conn = 2;
            }
            next = next.setValue(CableBased.CONNECTION.get(d), conn);
        }
        EnergyNetwork net = transmitter.getNetwork();
        boolean active = net != null && net.getLastMoved() > 0;
        if (next.hasProperty(BaseMachineBlock.ACTIVE)) {
            next = next.setValue(BaseMachineBlock.ACTIVE, active);
        }
        if (next != current) {
            // 仅同步客户端，避免 setBlock(3) 触发邻居更新→再次刷新连接的递归
            level.setBlock(worldPosition, next, Block.UPDATE_CLIENTS);
        }
    }

    private void setActive(boolean active) {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(BaseMachineBlock.ACTIVE) && state.getValue(BaseMachineBlock.ACTIVE) != active) {
            level.setBlock(worldPosition, state.setValue(BaseMachineBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        chunkUnloading = true;
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide() && !chunkUnloading) {
            transmitter.setNetwork(null, false);
            TransmitterNetworkRegistry.remove(transmitter);
        }
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        chunkUnloading = false;
        if (level != null && !level.isClientSide()) {
            // 区块重新加载/方块恢复：重新入网（延迟到 level tick 处理）
            TransmitterNetworkRegistry.join(transmitter);
        }
    }

    @Override
    protected void readTileData(ValueInput input) {
        input.read(TRANSMITTER_KEY, CompoundTag.CODEC).ifPresent(transmitter::read);
        transmitter.setBuffer(input.read("energy", Codec.LONG).orElse(0L));
    }

    @Override
    protected void writeTileData(ValueOutput output) {
        output.store(TRANSMITTER_KEY, CompoundTag.CODEC, transmitter.write(new CompoundTag()));
        output.store("energy", Codec.LONG, transmitter.getBuffer());
    }

    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        UIElement root = KERMachineBlockUIFactory.createRoot(KERConstants.GUI_HANDLER);
        root.addChild(label(8, 8, "Energy Cable"));
        EnergyNetwork net = transmitter.getNetwork();
        long stored = net != null ? net.getBuffer() : transmitter.getBuffer();
        long cap = net != null ? net.getCapacity() : transmitter.getCapacity();
        long rate = net != null ? net.netThroughput() : transmitter.getThroughput();
        root.addChild(label(8, 20, "Stored: " + com.modularmc.ker.utils.CompactNumber.format(stored) + " / " + com.modularmc.ker.utils.CompactNumber.format(cap) + " FE"));
        root.addChild(label(8, 32, "Rate: " + com.modularmc.ker.utils.CompactNumber.format(rate) + " FE/t"));
        return KERMachineBlockUIFactory.buildModularUI(root, holder.player);
    }

    private static Label label(int x, int y, String text) {
        Label label = new Label();
        label.setText(Component.literal(text));
        label.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(x);
            layout.top(y);
        });
        return label;
    }
}