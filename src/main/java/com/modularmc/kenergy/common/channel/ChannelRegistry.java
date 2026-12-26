package com.modularmc.kenergy.common.channel;

import com.modularmc.kenergy.KER;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 频道注册表：存档级持久化的频道 → 共享存储映射（末影箱模式数据层）。
 * <p>
 * 持久化：挂载到主世界 {@link net.minecraft.server.level.ServerLevel} 的
 * {@link net.minecraft.world.level.storage.DimensionDataStorage}（SavedData 实现），
 * 文件位于存档 data 目录 {@code channel_registry.dat}。
 * 懒加载（{@link #get} 经 computeIfAbsent）+ 事件驱动保存（任何变更 setDirty，
 * 含共享存储内容变更的监听回调）。跨维度：所有维度统一经 {@code server.overworld()}
 * 访问同一实例，频道全局共享。
 * <p>
 * 成员跟踪：每个频道维护已接入成员集合（{@code 维度:坐标} 标识），join/leave 幂等；
 * 成员数=集合大小，驱动 {@link SharedStorage} 动态容量。
 * <p>
 * 可见性元数据：公开/私有 + 所有者 UUID 字符串，旧存档缺省公开且无主，
 * 首次切换可见性时由操作者认领所有者。
 */
public final class ChannelRegistry extends SavedData {

    private static final SavedData.Factory<ChannelRegistry> FACTORY = new SavedData.Factory<>(
            ChannelRegistry::new,
            (tag, registries) -> {
                ChannelRegistry registry = new ChannelRegistry();
                registry.loadFromNbt(tag, registries);
                return registry;
            });

    private final Map<ChannelKey, SharedStorage> storages = new LinkedHashMap<>();
    private final Map<ChannelKey, Set<String>> members = new HashMap<>();
    private final Map<ChannelKey, ChannelVisibility> visibilities = new HashMap<>();
    private final Map<ChannelKey, String> owners = new HashMap<>();

    /**
     * 获取（懒加载）全局频道注册表。任何维度均可调用；数据统一持久化在主世界。
     */
    public static ChannelRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, KER.MOD_ID + "_channel_registry");
    }

    public SharedStorage getOrCreate(ChannelKey key) {
        return getOrCreate(key, ChannelVisibility.PUBLIC, null);
    }

    /**
     * 获取或创建频道，并仅在新建时写入可见性与所有者（已存在的频道保持原元数据，
     * 防止同名覆盖或越权改归属）。
     */
    public SharedStorage getOrCreate(ChannelKey key, ChannelVisibility visibility, @Nullable String owner) {
        SharedStorage existing = storages.get(key);
        if (existing != null) {
            return existing;
        }
        SharedStorage storage = switch (key.type()) {
            case ITEM -> SharedStorage.forItem();
            case FLUID -> SharedStorage.forFluid();
            case ENERGY -> SharedStorage.forEnergy();
        };
        // 共享存储内容变化 → 存档脏标记（事件驱动保存）
        storage.setChangeListener(this::setDirty);
        storages.put(key, storage);
        visibilities.put(key, visibility == null ? ChannelVisibility.PUBLIC : visibility);
        if (owner != null && !owner.isEmpty()) {
            owners.put(key, owner);
        }
        setDirty();
        return storage;
    }

    public ChannelVisibility visibility(ChannelKey key) {
        return visibilities.getOrDefault(key, ChannelVisibility.PUBLIC);
    }

    /** 频道所有者 UUID 字符串；旧存档无主频道返回 null。 */
    @Nullable
    public String owner(ChannelKey key) {
        return owners.get(key);
    }

    /** 公开频道人人可见；私有频道仅所有者可见（查看者缺失时按不可见处理）。 */
    public boolean isVisibleTo(ChannelKey key, @Nullable String viewerId) {
        if (visibility(key) == ChannelVisibility.PUBLIC) {
            return true;
        }
        return viewerId != null && viewerId.equals(owners.get(key));
    }

    /**
     * 是否可管理频道（切换可见性、删除等）：有主频道仅所有者可管理；
     * 旧存档无主公开频道沿用旧行为，任何接入者都可管理，首次改可见性时认领所有者。
     */
    public boolean canManage(ChannelKey key, @Nullable String actorId) {
        if (actorId == null) {
            return false;
        }
        String owner = owners.get(key);
        if (owner != null) {
            return owner.equals(actorId);
        }
        return visibility(key) == ChannelVisibility.PUBLIC;
    }

    /**
     * 修改频道可见性。仅所有者可改；旧无主公开频道由首次操作者认领所有者。
     *
     * @return true 表示权限通过且可见性已写入
     */
    public boolean setVisibility(ChannelKey key, String actorId, ChannelVisibility visibility) {
        if (storages.get(key) == null || visibility == null || !canManage(key, actorId)) {
            return false;
        }
        if (owners.get(key) == null) {
            owners.put(key, actorId);
        }
        if (visibilities.put(key, visibility) == visibility) {
            return false;
        }
        setDirty();
        return true;
    }

    public SharedStorage get(ChannelKey key) {
        return storages.get(key);
    }

    public int memberCount(ChannelKey key) {
        return members.getOrDefault(key, Set.of()).size();
    }

    /** 按类型列出全部频道（目录同步用，保持创建顺序）。 */
    public List<ChannelKey> listChannels(ChannelType type) {
        List<ChannelKey> result = new ArrayList<>();
        for (ChannelKey key : storages.keySet()) {
            if (key.type() == type) {
                result.add(key);
            }
        }
        return result;
    }

    /**
     * 接入频道。幂等：同一成员重复 join 返回 false 且不重复计数。
     * 新频道自动创建共享存储；容量按新成员数重算。
     *
     * @return true 表示本次实际新增成员
     */
    public boolean join(ChannelKey key, String memberId) {
        SharedStorage storage = getOrCreate(key);
        Set<String> set = members.computeIfAbsent(key, k -> new HashSet<>());
        if (!set.add(memberId)) {
            return false;
        }
        storage.refreshMemberCount(set.size());
        setDirty();
        return true;
    }

    /**
     * 退出频道。成员数减少后容量重算（拒绝缩容由 {@link SharedStorage} 保证）。
     * 空频道（成员 0）保留存储与内容，可随时重新接入。
     *
     * @return true 表示本次确实移除了成员
     */
    public boolean leave(ChannelKey key, String memberId) {
        SharedStorage storage = storages.get(key);
        if (storage == null) {
            return false;
        }
        Set<String> set = members.get(key);
        if (set == null || !set.remove(memberId)) {
            return false;
        }
        storage.refreshMemberCount(set.size());
        setDirty();
        return true;
    }

    /**
     * 删除频道。仅空频道可删：共享存储内容全空且成员集为空；两 map 同步清理并打存档脏标记。
     * 非空（内容或成员残留）不执行、返回 false——内容不丢硬约束。
     *
     * @return true 表示删除成功
     */
    public boolean remove(ChannelKey key) {
        SharedStorage storage = storages.get(key);
        if (storage == null) {
            return false;
        }
        if (!storage.isEmpty() || !members.getOrDefault(key, Set.of()).isEmpty()) {
            return false;
        }
        storages.remove(key);
        members.remove(key);
        visibilities.remove(key);
        owners.remove(key);
        setDirty();
        return true;
    }

    // ───── 持久化 ─────

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag channels = new ListTag();
        for (Map.Entry<ChannelKey, SharedStorage> e : storages.entrySet()) {
            ChannelKey key = e.getKey();
            CompoundTag entryTag = new CompoundTag();
            entryTag.putString("name", key.name());
            entryTag.putString("type", key.type().name());
            CompoundTag storageTag = new CompoundTag();
            e.getValue().saveToNbt(storageTag, registries);
            entryTag.put("storage", storageTag);
            ListTag memberList = new ListTag();
            for (String memberId : members.getOrDefault(key, Set.of())) {
                memberList.add(StringTag.valueOf(memberId));
            }
            entryTag.put("members", memberList);
            entryTag.putString("visibility", visibility(key).isPublic() ? "public" : "private");
            String owner = owners.get(key);
            if (owner != null && !owner.isEmpty()) {
                entryTag.putString("owner", owner);
            }
            channels.add(entryTag);
        }
        tag.put("channels", channels);
        return tag;
    }

    /** 从 NBT 恢复频道与共享存储，由 {@link #FACTORY} 的反序列化器调用。 */
    private void loadFromNbt(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag channels = tag.getList("channels", Tag.TAG_COMPOUND);
        for (int i = 0; i < channels.size(); i++) {
            CompoundTag entryTag = channels.getCompound(i);
            String name = entryTag.getString("name");
            String typeName = entryTag.getString("type");
            ChannelType type;
            try {
                type = ChannelType.valueOf(typeName);
            } catch (IllegalArgumentException e) {
                continue; // 未知类型跳过（前向兼容）
            }
            ChannelKey key = new ChannelKey(name, type);
            SharedStorage storage = switch (type) {
                case ITEM -> SharedStorage.forItem();
                case FLUID -> SharedStorage.forFluid();
                case ENERGY -> SharedStorage.forEnergy();
            };
            storage.loadFromNbt(entryTag.getCompound("storage"), registries);
            storage.setChangeListener(this::setDirty);

            Set<String> memberSet = new HashSet<>();
            ListTag memberList = entryTag.getList("members", Tag.TAG_STRING);
            for (int m = 0; m < memberList.size(); m++) {
                memberSet.add(memberList.getString(m));
            }
            storage.refreshMemberCount(memberSet.size());

            storages.put(key, storage);
            members.put(key, memberSet);
            visibilities.put(key, ChannelVisibility.fromName(entryTag.getString("visibility")));
            String owner = entryTag.getString("owner");
            if (!owner.isEmpty()) {
                owners.put(key, owner);
            }
        }
    }
}
