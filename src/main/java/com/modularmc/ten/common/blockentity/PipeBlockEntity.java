package com.modularmc.ten.common.blockentity;

import com.modularmc.ten.TENConstants;
import com.modularmc.ten.api.blockentity.CmBlockEntity;
import com.modularmc.ten.api.capability.CapabilityAdapters;
import com.modularmc.ten.api.capability.MachineItemHandler;
import com.modularmc.ten.api.transmission.ConnectionType;
import com.modularmc.ten.api.transmission.ITransmitterProvider;
import com.modularmc.ten.api.transmission.TransmitterNetworkRegistry;
import com.modularmc.ten.api.transmission.item.ItemNetwork;
import com.modularmc.ten.api.transmission.item.ItemTransmitter;
import com.modularmc.ten.api.transmission.item.TransferUtil;
import com.modularmc.ten.common.block.machine.BaseMachineBlock;
import com.modularmc.ten.common.block.machine.CableBased;
import com.modularmc.ten.common.gui.TENMachineBlockUIFactory;
import com.modularmc.ten.utils.ComponentHelper;
import com.modularmc.ten.utils.SafeOperationHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.items.IItemHandler;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib2.syncdata.annotation.Persisted;
import com.mojang.serialization.Codec;
import dev.vfyjxf.taffy.style.TaffyPosition;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Map;

/**
 * 物品管道（pipe / pipe_white / pipe_black）——接入 1.21.1 传输网络模型。
 * <p>
 * 搬运由 {@link ItemNetwork#onUpdate()} 按 5 tick 全局相位统一执行：
 * 源边仅 PULL 面主动从设备抽物品，受端边 PUSH/NORMAL 面接收投放；
 * 每周期一条物品即时完成 source → sink 搬运，无管内缓冲、无运输实体。
 * 过滤仍由 pipe_white（白名单）/ pipe_black（黑名单）27 格标记物提供。
 * 扳手模式切换走 {@link CableBased#useItemOn} → {@link ItemTransmitter#onModeChange}。
 */
public class PipeBlockEntity extends CmBlockEntity implements ITransmitterProvider {

    private static final String FILTER_KEY = "filter";
    private static final String TRANSMITTER_KEY = "transmitter";
    private static final int FILTER_SLOTS = 27;
    /** 旧逐级传递常量，仅保留供 Jade 兼容引用；新网络每 5 tick 搬运 1 件。 */
    public static final int TRANSFER_RATE = 1;
    private static final int NETWORK_TICK_INTERVAL = 5;

    private final MachineItemHandler filterInventory = new MachineItemHandler(FILTER_SLOTS);
    private final ItemTransmitter transmitter = new ItemTransmitter(this) {

        @Override
        public boolean isItemAllowed(ItemStack stack) {
            return PipeBlockEntity.this.isItemAllowed(stack);
        }
    };

    /** PULL 面位掩码（@DescSynced 供客户端 Jade 读取抽入面）。 */
    @Persisted
    @DescSynced
    public byte pullFacesMask;

    private final Container filterContainer = new Container() {

        @Override
        public int getContainerSize() {
            return filterInventory.getSlots();
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < filterInventory.getSlots(); i++) {
                if (!filterInventory.getStackInSlot(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return filterInventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return filterInventory.extractItem(slot, amount, false);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack stack = filterInventory.getStackInSlot(slot);
            filterInventory.setStackInSlot(slot, ItemStack.EMPTY);
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            filterInventory.setStackInSlot(slot, stack);
        }

        @Override
        public void setChanged() {
            markDirty();
        }

        @Override
        public boolean stillValid(Player player) {
            return level != null && !isRemoved() && player.distanceToSqr(
                    worldPosition.getX() + 0.5,
                    worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5) <= 64.0;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < filterInventory.getSlots(); i++) {
                filterInventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    };

    public PipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        filterInventory.setChangeListener(this::markDirty);
    }

    public MachineItemHandler getFilterInventory() {
        return filterInventory;
    }

    /** 是否有配置 UI（仅过滤管道 pipe_white/pipe_black 有过滤配置 GUI）。 */
    public boolean hasUi() {
        return isFiltered();
    }

    @Override
    public ItemTransmitter getTransmitter() {
        return transmitter;
    }

    @Override
    public boolean isInvalid() {
        return isRemoved();
    }

    /** 该连接端（面）是否为抽入点（管道主动拉取）。public 供客户端 Jade 读取同步掩码。 */
    public boolean isPullSide(Direction side) {
        return (pullFacesMask & (1 << side.ordinal())) != 0;
    }

    /** 切换连接端抽入点状态（PULL ↔ NORMAL）。返回切换后是否为抽入点。 */
    public boolean togglePullSide(Direction side) {
        ConnectionType cur = transmitter.getConnectionTypeRaw(side);
        ConnectionType next = cur == ConnectionType.PULL ? ConnectionType.NORMAL : ConnectionType.PULL;
        transmitter.setConnectionTypeRaw(side, next);
        transmitter.onModeChange(side);
        refreshRenderState();
        return next == ConnectionType.PULL;
    }

    // ── 网络生命周期 ─────────────────────────────────────────────

    @Override
    public void notifyChanges() {
        refreshPullFacesMask();
        markDirty();
        refreshRenderState();
    }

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
        ItemNetwork net = transmitter.getNetwork();
        boolean active = net != null && net.hasLastMoved();
        if (next.hasProperty(BaseMachineBlock.ACTIVE)) {
            next = next.setValue(BaseMachineBlock.ACTIVE, active);
        }
        if (next != current) {
            level.setBlock(worldPosition, next, Block.UPDATE_CLIENTS);
        }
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
        if (level.getGameTime() % NETWORK_TICK_INTERVAL != 0) {
            return;
        }
        ItemNetwork net = transmitter.getNetwork();
        boolean active = net != null && net.hasLastMoved();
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
        if (level != null && !level.isClientSide()) {
            transmitter.setNetwork(null, false);
            TransmitterNetworkRegistry.remove(transmitter);
            if (!chunkUnloading && !destroyDropsHandled) {
                dropAllContents();
            }
        }
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        this.chunkUnloading = false;
        this.destroyDropsHandled = false;
        if (level != null && !level.isClientSide()) {
            TransmitterNetworkRegistry.join(transmitter);
        }
    }

    /**
     * 外部物品能力（hopper/机器主动输出不会直接走这里——机器对管道相邻面直接返回；
     * 其它模组管道/料斗会调用）：插入经本管道所在 ItemNetwork 路由到可达受端。
     */
    public IItemHandler getTransportHandler(@Nullable Direction side) {
        return new IItemHandler() {

            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (stack.isEmpty() || !isItemAllowed(stack)) {
                    return stack;
                }
                return insertIntoNetwork(stack, side, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return isItemAllowed(stack);
            }
        };
    }

    private ItemStack insertIntoNetwork(ItemStack stack, @Nullable Direction fromSide, boolean simulate) {
        if (level == null || level.isClientSide()) {
            return stack;
        }
        ItemNetwork net = transmitter.getNetwork();
        if (net == null) {
            return stack;
        }
        BlockPos excluded = fromSide == null ? null : worldPosition.relative(fromSide);
        ItemStack remaining = stack.copy();
        int remainingCount = remaining.getCount();
        int original = remainingCount;
        for (Map.Entry<BlockPos, ItemTransmitter> e : net.positionedTransmitters.entrySet()) {
            BlockPos pipePos = e.getKey();
            ItemTransmitter pipe = e.getValue();
            for (Direction d : Direction.values()) {
                if (!pipe.getConnectionTypeRaw(d).isPushOrNormal()) {
                    continue;
                }
                BlockPos target = pipePos.relative(d);
                if (target.equals(excluded) || net.positionedTransmitters.containsKey(target)
                        || level.getBlockEntity(target) instanceof ITransmitterProvider) {
                    continue;
                }
                IItemHandler sink = CapabilityAdapters.getItems(level, target, d.getOpposite());
                if (sink == null) {
                    continue;
                }
                ItemStack part = stack.copyWithCount(remainingCount);
                ItemStack rest = TransferUtil.insertItem(sink, part, simulate);
                int moved = remainingCount - rest.getCount();
                remainingCount -= moved;
                if (remainingCount <= 0) {
                    break;
                }
            }
            if (remainingCount <= 0) {
                break;
            }
        }
        if (remainingCount == original) {
            return stack;
        }
        ItemStack leftover = remaining.copyWithCount(remainingCount);
        return leftover;
    }

    // ── 过滤（pipe_white / pipe_black 方块变体）─────────────────────────

    /** 该管道是否带过滤（pipe_white / pipe_black；普通 pipe 无过滤）。public 供客户端 Jade 状态显示读取。 */
    public boolean isFiltered() {
        return isWhitelist() || isBlacklist();
    }

    /** 是否白名单管道（pipe_white，标记物匹配才放行）。public 供客户端 Jade 状态显示读取。 */
    public boolean isWhitelist() {
        return "pipe_white".equals(SafeOperationHelper.regNameOf(getBlockState().getBlock()));
    }

    /** 是否黑名单管道（pipe_black，标记物匹配则拦截）。public 供客户端 Jade 状态显示读取。 */
    public boolean isBlacklist() {
        return "pipe_black".equals(SafeOperationHelper.regNameOf(getBlockState().getBlock()));
    }

    public boolean isItemAllowed(ItemStack stack) {
        if (!isFiltered()) {
            return true;
        }
        boolean matched = false;
        for (int i = 0; i < filterInventory.getSlots(); i++) {
            ItemStack filter = filterInventory.getStackInSlot(i);
            if (!filter.isEmpty() && ItemStack.isSameItemSameComponents(filter, stack)) {
                matched = true;
                break;
            }
        }
        return isWhitelist() ? matched : !matched;
    }

    // ── GUI（过滤配置：3×9 固定 27 槽，1 页；无翻页/无升级）──────────────

    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        UIElement root = TENMachineBlockUIFactory.createRoot(TENConstants.MACHINE_GUI);
        if (isFiltered()) {
            String modeKey = isWhitelist() ? "kenergyengineering.pipe.filter.whitelist" : "kenergyengineering.pipe.filter.blacklist";
            root.addChild(label(8, 6, ComponentHelper.translated(modeKey)));
            for (int i = 0; i < filterInventory.getSlots(); i++) {
                int x = 7 + (i % 9) * 18;
                int y = 24 + (i / 9) * 18;
                root.addChild(filterSlot(i, x, y));
            }
        }
        TENMachineBlockUIFactory.addPlayerInventory(root);
        return TENMachineBlockUIFactory.buildModularUI(root, holder.player);
    }

    private ItemSlot filterSlot(int index, int x, int y) {
        Slot slot = new Slot(filterContainer, index, 0, 0) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return true;
            }
        };
        return TENMachineBlockUIFactory.itemSlotModular(slot, x, y);
    }

    private static Label label(int x, int y, Component text) {
        Label label = new Label();
        label.setText(text);
        label.layout(layout -> {
            layout.positionType(TaffyPosition.ABSOLUTE);
            layout.left(x);
            layout.top(y);
        });
        return label;
    }

    // ── 持久化（过滤槽 + 传输节点状态；无管内缓冲）──────────────────────

    @Override
    protected void readTileData(ValueInput input) {
        super.readTileData(input);
        input.read(FILTER_KEY, Codec.list(ItemStack.OPTIONAL_CODEC)).ifPresent(stacks -> {
            for (int i = 0; i < Math.min(stacks.size(), filterInventory.getSlots()); i++) {
                filterInventory.setStackInSlot(i, stacks.get(i));
            }
        });
        input.read(TRANSMITTER_KEY, CompoundTag.CODEC).ifPresent(tag -> {
            transmitter.read(tag);
            refreshPullFacesMask();
        });
    }

    @Override
    protected void writeTileData(ValueOutput output) {
        super.writeTileData(output);
        var stacks = new ArrayList<ItemStack>();
        for (int i = 0; i < filterInventory.getSlots(); i++) {
            stacks.add(filterInventory.getStackInSlot(i));
        }
        output.store(FILTER_KEY, Codec.list(ItemStack.OPTIONAL_CODEC), stacks);
        output.store(TRANSMITTER_KEY, CompoundTag.CODEC, transmitter.write(new CompoundTag()));
    }

    // ── 掉落（破坏管道时：过滤标记物不丢失；无管内缓冲）────────────────

    private transient boolean chunkUnloading = false;
    private transient boolean destroyDropsHandled = false;

    /** 由方块 destroy 处理标记已掉落，避免 setRemoved 重复掉落。 */
    public void markDestroyDropsHandled() {
        this.destroyDropsHandled = true;
    }

    /** 掉落全部过滤标记物（物品绝不因管道破坏而消失）。 */
    public void dropAllContents() {
        if (level == null) {
            return;
        }
        for (int i = 0; i < filterInventory.getSlots(); i++) {
            ItemStack stack = filterInventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
                filterInventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }
}