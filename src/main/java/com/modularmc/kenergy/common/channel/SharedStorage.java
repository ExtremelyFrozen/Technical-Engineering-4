package com.modularmc.kenergy.common.channel;

import com.modularmc.kenergy.api.capability.MachineEnergyStorage;
import com.modularmc.kenergy.api.capability.MachineFluidTank;
import com.modularmc.kenergy.api.capability.MachineItemHandler;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 频道共享存储（末影箱模式核心）。
 * <p>
 * 槽位数固定（物品 9 槽 3×3、流体 2 tank、能量 1 单元），容量=标准容量×成员数
 * 动态重算：
 * <ul>
 * <li>物品：每槽堆叠上限 = {@value #BASE_ITEM_STACK} × 成员数（经 {@link MachineItemHandler#setDynamicSlotLimit}
 * 实现，天然保证槽内已有数量不被缩容）</li>
 * <li>流体：tank 容量 = {@value #BASE_FLUID_CAPACITY} mB × 成员数，拒绝缩容</li>
 * <li>能量：单元容量 = {@value #BASE_ENERGY_CAPACITY} FE（kFE(10)）× 成员数，拒绝缩容</li>
 * </ul>
 * <p>
 * 缩容硬约束（内容不丢）：成员减少时仅当 stored ≤ 新容量才应用新容量，否则保持
 * 当前容量直至清空。
 * <p>
 * 持久化使用 CompoundTag 与 HolderLookup.Provider，由 {@link ChannelRegistry#save} 序列化，
 * 并由 SavedData.Factory 的反序列化器经 {@link #loadFromNbt} 恢复。
 */
public final class SharedStorage {

    /** 物品频道固定槽位数：3×3 */
    public static final int ITEM_SLOTS = 9;
    /** 流体频道固定 tank 数 */
    public static final int FLUID_TANKS = 2;
    /** 能量频道固定单元数 */
    public static final int ENERGY_UNITS = 1;
    /** 单成员标准：每槽堆叠上限 */
    public static final int BASE_ITEM_STACK = 64;
    /** 单成员标准：tank 容量（mB） */
    public static final int BASE_FLUID_CAPACITY = 2000;
    /** 单成员标准：能量容量 = kFE(10) */
    public static final int BASE_ENERGY_CAPACITY = 10000;

    private final com.modularmc.kenergy.api.option.ChannelTierDefinition tier;
    private final ChannelType type;
    private final MachineItemHandler itemHandler;
    private final List<MachineFluidTank> tanks = new ArrayList<>();
    private final MachineEnergyStorage energy;
    private int memberCount;
    private Runnable changeListener = () -> {};

    private SharedStorage(ChannelType type) {
        this(type, com.modularmc.kenergy.api.option.ChannelTiers.defaultTier());
    }

    private SharedStorage(ChannelType type, com.modularmc.kenergy.api.option.ChannelTierDefinition tier) {
        this.type = type;
        this.tier = tier == null ? com.modularmc.kenergy.api.option.ChannelTiers.defaultTier() : tier;
        switch (type) {
            case ITEM -> {
                this.itemHandler = new MachineItemHandler(ITEM_SLOTS);
                this.energy = null;
            }
            case FLUID -> {
                for (int i = 0; i < FLUID_TANKS; i++) {
                    tanks.add(new MachineFluidTank(this.tier.fluidCapacity()));
                }
                this.itemHandler = null;
                this.energy = null;
            }
            case ENERGY -> {
                this.itemHandler = null;
                this.energy = new MachineEnergyStorage(this.tier.energyCapacity());
            }
            default -> throw new IllegalStateException("Unsupported channel type: " + type);
        }
    }

    public static SharedStorage forItem() {
        return new SharedStorage(ChannelType.ITEM);
    }

    public static SharedStorage forItem(com.modularmc.kenergy.api.option.ChannelTierDefinition tier) {
        return new SharedStorage(ChannelType.ITEM, tier);
    }

    public static SharedStorage forFluid() {
        return new SharedStorage(ChannelType.FLUID);
    }

    public static SharedStorage forFluid(com.modularmc.kenergy.api.option.ChannelTierDefinition tier) {
        return new SharedStorage(ChannelType.FLUID, tier);
    }

    public static SharedStorage forEnergy() {
        return new SharedStorage(ChannelType.ENERGY);
    }

    public static SharedStorage forEnergy(com.modularmc.kenergy.api.option.ChannelTierDefinition tier) {
        return new SharedStorage(ChannelType.ENERGY, tier);
    }

    public com.modularmc.kenergy.api.option.ChannelTierDefinition tier() {
        return tier;
    }

    // ───── 受控访问（按类型隔离，非法访问 fail-fast）─────

    public ChannelType type() {
        return type;
    }

    public MachineItemHandler getItemHandler() {
        if (type != ChannelType.ITEM) {
            throw new IllegalStateException("Not an item channel: " + type);
        }
        return itemHandler;
    }

    public List<MachineFluidTank> getTanks() {
        if (type != ChannelType.FLUID) {
            throw new IllegalStateException("Not a fluid channel: " + type);
        }
        return tanks;
    }

    public MachineEnergyStorage getEnergy() {
        if (type != ChannelType.ENERGY) {
            throw new IllegalStateException("Not an energy channel: " + type);
        }
        return energy;
    }

    public int memberCount() {
        return memberCount;
    }

    /**
     * 共享存储内容是否全空（物品槽全空 / 流体 tank 全空 / 能量 0）。
     * 频道删除的前置校验（{@link ChannelRegistry#remove}）：内容非空禁止删除（内容不丢硬约束）。
     */
    public boolean isEmpty() {
        switch (type) {
            case ITEM -> {
                for (int i = 0; i < ITEM_SLOTS; i++) {
                    if (!itemHandler.getStackInSlot(i).isEmpty()) {
                        return false;
                    }
                }
            }
            case FLUID -> {
                for (MachineFluidTank tank : tanks) {
                    if (tank.getFluidAmount() > 0) {
                        return false;
                    }
                }
            }
            case ENERGY -> {
                if (energy.getEnergyStored() > 0) {
                    return false;
                }
            }
        }
        return true;
    }

    // ───── 容量模型 ─────

    /**
     * 成员数变更后的容量重算入口（由 {@link ChannelRegistry#join}/{@link ChannelRegistry#leave} 调用）。
     * 容量=标准×max(1, 成员数)；成员减少时拒绝缩容（stored ≤ 新容量才应用）。
     */
    public void refreshMemberCount(int count) {
        this.memberCount = count;
        refreshCapacities();
    }

    private void refreshCapacities() {
        int n = Math.max(1, memberCount);
        switch (type) {
            case ITEM -> {
                int stackLimit = tier.itemStackLimit() * n;
                // MachineItemHandler#getSlotLimit 内部对已有数量取 max，天然不缩容既有堆叠
                itemHandler.setDynamicSlotLimit((slot, stack) -> stackLimit);
            }
            case FLUID -> {
                int capacity = tier.fluidCapacity() * n;
                for (MachineFluidTank tank : tanks) {
                    if (tank.getFluidAmount() <= capacity) {
                        tank.setCapacity(capacity);
                    }
                }
            }
            case ENERGY -> {
                int capacity = tier.energyCapacity() * n;
                if (energy.getEnergyStored() <= capacity) {
                    energy.setCapacity(capacity);
                }
            }
            default -> throw new IllegalStateException("Unsupported channel type: " + type);
        }
        changeListener.run();
    }

    // ───── 内容变更 → 存档脏标记 ─────

    public void setChangeListener(Runnable listener) {
        this.changeListener = listener != null ? listener : () -> {};
        if (itemHandler != null) {
            itemHandler.setChangeListener(this.changeListener);
        }
        tanks.forEach(tank -> tank.setChangeListener(this.changeListener));
        if (energy != null) {
            energy.setChangeListener(this.changeListener);
        }
    }

    // ───── 持久化 ─────

    /** 保存到 NBT，由 {@link ChannelRegistry#save} 调用。 */
    public void saveToNbt(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString("type", type.name());
        tag.putInt("memberCount", memberCount);
        switch (type) {
            case ITEM -> {
                ListTag items = new ListTag();
                for (int i = 0; i < ITEM_SLOTS; i++) {
                    ItemStack stack = itemHandler.getStackInSlot(i);
                    if (!stack.isEmpty()) {
                        // 经 MachineItemHandler 的 BigCount 通道写入：vanilla CODEC 的 count 限 1..99，
                        // 频道堆叠上限是 64×成员数，直接 saveOptional 会在超限时抛错
                        items.add(MachineItemHandler.saveStack(stack, registries));
                    } else {
                        items.add(new CompoundTag());
                    }
                }
                tag.put("items", items);
            }
            case FLUID -> {
                ListTag fluids = new ListTag();
                for (MachineFluidTank tank : tanks) {
                    CompoundTag tankTag = new CompoundTag();
                    tank.writeToNBT(registries, tankTag);
                    fluids.add(tankTag);
                }
                tag.put("fluids", fluids);
            }
            case ENERGY -> tag.putInt("energy", energy != null ? energy.getEnergyStored() : 0);
            default -> throw new IllegalStateException("Unsupported channel type: " + type);
        }
    }

    /** 从 NBT 恢复，由 {@link ChannelRegistry} 的 SavedData.Factory 反序列化器调用。 */
    public void loadFromNbt(CompoundTag tag, HolderLookup.Provider registries) {
        this.memberCount = tag.getInt("memberCount");
        switch (type) {
            case ITEM -> {
                ListTag items = tag.getList("items", Tag.TAG_COMPOUND);
                for (int i = 0; i < Math.min(items.size(), ITEM_SLOTS); i++) {
                    ItemStack stack = MachineItemHandler.readStack(items.getCompound(i), registries);
                    if (!stack.isEmpty()) {
                        itemHandler.setStackInSlot(i, stack);
                    }
                }
            }
            case FLUID -> {
                ListTag fluids = tag.getList("fluids", Tag.TAG_COMPOUND);
                for (int i = 0; i < Math.min(fluids.size(), FLUID_TANKS); i++) {
                    tanks.get(i).readFromNBT(registries, fluids.getCompound(i));
                }
            }
            case ENERGY -> {
                if (energy != null) {
                    energy.setEnergy(Math.max(0, tag.getInt("energy")));
                }
            }
            default -> throw new IllegalStateException("Unsupported channel type: " + type);
        }
        refreshCapacities();
    }
}
