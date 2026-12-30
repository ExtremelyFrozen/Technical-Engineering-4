package com.modularmc.kenergy.common.blockentity;

import com.modularmc.kenergy.KERConstants;
import com.modularmc.kenergy.api.blockentity.CmBlockEntity;
import com.modularmc.kenergy.api.transmission.CableRenderState;
import com.modularmc.kenergy.api.transmission.ConnectionType;
import com.modularmc.kenergy.api.transmission.ITransmitterProvider;
import com.modularmc.kenergy.api.transmission.TransmissionTiers;
import com.modularmc.kenergy.api.transmission.TransmitterNetworkRegistry;
import com.modularmc.kenergy.api.transmission.energy.EnergyNetwork;
import com.modularmc.kenergy.api.transmission.energy.EnergyTransmitter;
import com.modularmc.kenergy.api.transmission.energy.TransmitterEnergyStorage;
import com.modularmc.kenergy.common.gui.KERMachineBlockUIFactory;
import com.modularmc.kenergy.utils.CompactNumber;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.energy.IEnergyStorage;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib2.syncdata.annotation.Persisted;
import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * 能量线缆方块实体：持有 {@link EnergyTransmitter}，网络所有权归能量网络；
 * 组网/拆网由 {@link TransmitterNetworkRegistry} 在 level tick 内延迟驱动。
 * 能量常态归网络所有，BE 持久化保存网络能量份额（区块卸载不丢能），orphan 时用本地缓冲兜底。
 * 对外能量能力入口为 {@code getEnergy(side)}。
 */
public class CableBlockEntity extends CmBlockEntity implements ITransmitterProvider {

    private final EnergyTransmitter transmitter;

    private boolean joinPending;

    /**
     * 输出面位图镜像（bit d = Direction d 为 PULL）：LDLib2 @DescSynced 自动同步到客户端，
     * 供 Jade/模型读取方向模式（transmitter 本体不经 managed 字段体系，无客户端同步）；
     * 服务端在 onModeChange 后重写。
     */
    @Persisted
    @DescSynced
    public byte pullFacesMask;

    /**
     * 打包后的连接外观 + active 渲染态，由服务端权威维护，不写入 BlockState。
     * 随方块实体数据包下发（{@link #getUpdateTag} → {@code writeTileData}），客户端在
     * {@link #applyRenderTag} 里写入并请求重绘；{@code @DescSynced} 另走 LDLib2 的字段同步，
     * 供 GUI 等场景读取。
     */
    @Persisted
    @DescSynced
    public int renderPacked;

    public CableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        var tierDef = TransmissionTiers.forBlock(state.getBlock());
        long capacity = tierDef != null ? tierDef.capacity() : 1_000L;
        long throughput = tierDef != null ? tierDef.throughput() : 200L;
        this.transmitter = new EnergyTransmitter(this, capacity, throughput);
    }

    @Override
    public EnergyTransmitter getTransmitter() {
        return transmitter;
    }

    public IEnergyStorage getEnergy(Direction side) {
        return new TransmitterEnergyStorage(transmitter, side);
    }

    public boolean hasUi() {
        return false;
    }

    @Override
    protected void tick() {
        if (level == null || level.isClientSide()) {
            return;
        }
        if (joinPending) {
            joinPending = false;
            transmitter.refreshConnections();
            TransmitterNetworkRegistry.join(transmitter);
        }
        // 数据包重载后档位可能被覆写；同步刷新本线缆节点的容量/吞吐字段。
        var tierDef = TransmissionTiers.forBlock(getBlockState().getBlock());
        if (tierDef != null && (transmitter.bufferCapacity != tierDef.capacity() || transmitter.throughput != tierDef.throughput())) {
            transmitter.bufferCapacity = tierDef.capacity();
            transmitter.throughput = tierDef.throughput();
        }
        // 网络传输由注册表驱动；此处仅同步活性状态（驱动 core/part/connect 的 active 模型）
        EnergyNetwork net = transmitter.getNetwork();
        setActive(net != null && net.getLastMoved() > 0);
    }

    // ───── ITransmitterProvider：网络接入生命周期 ─────

    @Override
    public void onLoad() {
        super.onLoad();
        joinNetwork();
    }

    private void joinNetwork() {
        // 延迟到服务端首 tick：onLoad 期间查询邻居会触发相邻 BE 创建与互查，造成递归组网。
        if (level != null && !level.isClientSide()) {
            joinPending = true;
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide()) {
            TransmitterNetworkRegistry.remove(transmitter);
        }
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null && !level.isClientSide()) {
            TransmitterNetworkRegistry.remove(transmitter);
        }
        super.onChunkUnloaded();
    }

    @Override
    public boolean isInvalid() {
        return isRemoved();
    }

    @Override
    public void notifyChanges() {
        // 标记 BE 数据变化并刷新渲染态；方块更新只在渲染态变化时由 markRenderDirty 发出，
        // 且不触发邻居更新，避免 neighborChanged → refreshConnections 递归。
        setChanged();
        if (level != null && !level.isClientSide()) {
            refreshRenderState();
            refreshPullFacesMask();
        }
    }

    @Override
    public int getRenderPacked() {
        return renderPacked;
    }

    @Override
    public void refreshRenderState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean active = new CableRenderState(renderPacked).active();
        int next = CableRenderState.pack(transmitter, active);
        if (renderPacked != next) {
            renderPacked = next;
            markRenderDirty();
        }
    }

    /**
     * 服务端唯一的重绘请求入口：{@code sendBlockUpdated} 既让客户端区块重新烘焙，
     * 又经 {@code ChunkHolder#broadcastBlockEntity} 把 {@link #getUpdateTag} 里的渲染态一并送到。
     * flags=2 不含 UPDATE_NEIGHBORS，不会走 neighborChanged → refreshConnections 递归。
     */
    private void markRenderDirty() {
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * 渲染态必须随方块实体数据包下发。
     * <p>
     * 原版 {@code BlockEntity#getUpdateTag} 默认返回空标签、{@link #getUpdatePacket()} 默认返回 null；
     * 两者都要覆写，区块加载与 {@code sendBlockUpdated} 才能把 {@code renderPacked} 送到客户端。
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** 渲染态经 ModelData 交给客户端的动态 BakedModel；每次调用都现算，不缓存旧值。 */
    @Override
    public ModelData getModelData() {
        return ModelData.of(CableRenderState.PROPERTY, new CableRenderState(renderPacked));
    }

    /** 重算输出面位图镜像（服务端；@DescSynced 变化时自动推客户端）。 */
    public void refreshPullFacesMask() {
        byte mask = 0;
        for (Direction d : Direction.values()) {
            if (transmitter.getConnectionTypeRaw(d) == ConnectionType.PULL) {
                mask |= (byte) (1 << d.ordinal());
            }
        }
        pullFacesMask = mask;
    }

    // ───── 持久化（含单 BE 能量格式兼容）─────

    @Override
    protected void readTileData(CompoundTag tag, HolderLookup.Provider registries) {
        transmitter.read(registries, tag);
        if (tag.contains("Energy", Tag.TAG_LONG)) {
            transmitter.setBuffer(tag.getLong("Energy"));
        } else if (tag.contains("energy", Tag.TAG_INT)) {
            // 旧版数据迁移：原单 BE storage 能量读入本地缓冲，首次 join 由 absorbBuffer 上缴网络
            transmitter.setBuffer(tag.getInt("energy"));
        }
        applyRenderTag(tag);
    }

    /**
     * 渲染态写入 + 客户端重绘。缺一不可：
     * {@code requestModelDataUpdate()} 只把坐标记进 ModelDataManager 的 needModelDataRefresh，
     * 下次取数时刷新缓存；真正让区块重新烘焙的是客户端
     * {@code ClientLevel#sendBlockUpdated → LevelRenderer#blockChanged → setBlockDirty}。
     * <p>
     * 没有 renderPacked 键时直接跳过：LDLib2 的 GUI 同步会用空 tag 反复触发 readTileData，
     * 不能让它把渲染态清掉、也不能白刷一遍区块。
     */
    private void applyRenderTag(CompoundTag tag) {
        if (!tag.contains("renderPacked")) {
            return;
        }
        renderPacked = tag.getInt("renderPacked");
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 0);
        }
    }

    @Override
    protected void writeTileData(CompoundTag tag, HolderLookup.Provider registries) {
        transmitter.write(registries, tag);
        // 渲染态随存档与 BE 数据包（getUpdateTag → saveWithoutMetadata）一起走，
        // 客户端建 BE 时就能拿到正确的连接外观，不必等下一次方块更新。
        tag.putInt("renderPacked", renderPacked);
        EnergyNetwork net = transmitter.getNetwork();
        long share;
        if (net != null && net.size() > 0) {
            // 均分份额存档：余数给 root 成员，保证 Σ份额 = 网络能量（卸载不丢 FE）
            share = net.getBuffer() / net.size();
            if (isNetworkRootMember(net)) {
                share += net.getBuffer() % net.size();
            }
        } else {
            share = transmitter.getBuffer();
        }
        tag.putLong("Energy", share);
    }

    private boolean isNetworkRootMember(EnergyNetwork net) {
        BlockPos min = null;
        for (EnergyTransmitter t : net.getTransmitters()) {
            if (min == null || t.getBlockPos().asLong() < min.asLong()) {
                min = t.getBlockPos();
            }
        }
        return worldPosition.equals(min);
    }

    // ───── GUI ─────

    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        UIElement root = KERMachineBlockUIFactory.createRoot(KERConstants.LEGACY_SHEET);
        root.addChild(label(8, 8, "Energy Cable"));
        root.addChild(label(8, 20, "Stored: " + CompactNumber.format(transmitter.getNetworkEnergy()) + " FE"));
        root.addChild(label(8, 32, "Rate: " + transferFor(getBlockState()) + " FE/t"));
        return KERMachineBlockUIFactory.buildModularUI(root, holder.player);
    }

    // ───── 分级参数：数值登记在 KERBlocks.cable(...)，与物品 tooltip 共用一份 ─────

    private static long capacityFor(BlockState state) {
        var tier = TransmissionTiers.forBlock(state.getBlock());
        return tier == null ? 0 : tier.capacity();
    }

    private static long transferFor(BlockState state) {
        var tier = TransmissionTiers.forBlock(state.getBlock());
        return tier == null ? 0 : tier.throughput();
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

    /** active 仅修改渲染态位，保持 BlockState.ACTIVE 为 false。 */
    private void setActive(boolean active) {
        int next = CableRenderState.withActive(renderPacked, active);
        if (renderPacked != next) {
            renderPacked = next;
            markRenderDirty();
        }
    }
}
