package com.modularmc.kenergy.common.item;

import com.modularmc.kenergy.api.option.FaceOption;
import com.modularmc.kenergy.common.blockentity.channel.AbstractChannelBlockEntity;
import com.modularmc.kenergy.common.data.KERDataComponents;
import com.modularmc.kenergy.common.data.KERDataComponents.ChannelConfigComponent;
import com.modularmc.kenergy.utils.ComponentHelper;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 频道连接器：频道方块面配置的复制/应用工具。
 * <p>
 * 数据经自定义 DataComponent {@link ChannelConfigComponent} 存储：
 * <ul>
 * <li>潜行右键频道方块且未持有组件 → <b>复制</b>：读源 BE 面配置 Maps + 频道名，存入组件</li>
 * <li>潜行右键频道方块且持有组件 → <b>应用</b>：写目标 BE 面配置 Maps + 同步客户端
 * int[6] DescSynced 数组 + 推送同步；channelId 非空则目标 join</li>
 * <li>潜行右键空气/非频道方块 → <b>清空</b>组件</li>
 * <li>非潜行右键 → PASS（不拦截 GUI 等原交互）</li>
 * </ul>
 */
public class ChannelConnectorItem extends KERBaseItem {

    public ChannelConnectorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        // 非潜行 → PASS：不拦截频道方块 GUI 等原交互
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockEntity be = level.getBlockEntity(context.getClickedPos());

        // 潜行右键非频道方块（含空气）→ 清空组件
        if (!(be instanceof AbstractChannelBlockEntity channel)) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            stack.remove(KERDataComponents.CHANNEL_CONFIG.get());
            player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.GREEN,
                    ComponentHelper.getKey("channel_connector.cleared")));
            return InteractionResult.CONSUME;
        }

        // 潜行右键频道方块且未持有组件 → 复制
        if (!stack.has(KERDataComponents.CHANNEL_CONFIG.get())) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            stack.set(KERDataComponents.CHANNEL_CONFIG.get(), copyFrom(channel));
            player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.GREEN,
                    ComponentHelper.getKey("channel_connector.copied")));
            return InteractionResult.CONSUME;
        }

        // 潜行右键频道方块且持有组件 → 应用
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ChannelConfigComponent config = stack.get(KERDataComponents.CHANNEL_CONFIG.get());
        if (config != null) {
            boolean applied = applyTo(channel, config);
            if (!applied) {
                // 面配置数据非法（size!=6 或含越界值）→ 不写入，提示不崩溃
                player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.RED,
                        ComponentHelper.getKey("channel_connector.invalid_config")));
                return InteractionResult.CONSUME;
            }
            // 面配置已写入；channelId 非空则目标 join（失败捕获提示不崩溃）
            boolean joined = true;
            if (config.channelId() != null && !config.channelId().isEmpty()) {
                try {
                    joined = channel.join(config.channelId(), player.getUUID());
                } catch (RuntimeException ex) {
                    joined = false;
                }
            }
            if (!joined) {
                player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.RED,
                        ComponentHelper.getKey("channel_connector.applied_join_failed")));
            } else {
                player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.GREEN,
                        ComponentHelper.getKey("channel_connector.applied")));
            }
        }
        return InteractionResult.CONSUME;
    }

    /** 潜行右键空气：清空组件（useOn 不覆盖空气点击，需在 use() 兜底）。非潜行不拦截。 */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.has(KERDataComponents.CHANNEL_CONFIG.get())) {
            if (level.isClientSide()) {
                return InteractionResultHolder.success(stack);
            }
            stack.remove(KERDataComponents.CHANNEL_CONFIG.get());
            player.sendSystemMessage(ComponentHelper.translated(ChatFormatting.GREEN,
                    ComponentHelper.getKey("channel_connector.cleared")));
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    /**
     * 复制：读源 BE 面配置 Maps（energyFaceMode/itemFaceMode/fluidFaceMode 按
     * Direction 序转 int[6]）+ 当前频道名 + 主动开关掩码，组装组件载荷。
     */
    private static ChannelConfigComponent copyFrom(AbstractChannelBlockEntity source) {
        List<Integer> energy = new ArrayList<>(6);
        List<Integer> item = new ArrayList<>(6);
        List<Integer> fluid = new ArrayList<>(6);
        for (Direction d : Direction.values()) {
            energy.add(source.energyFaceMode.getOrDefault(d, source.initialFaceModeEnergy()));
            item.add(source.itemFaceMode.getOrDefault(d, source.initialFaceModeItem()));
            fluid.add(source.fluidFaceMode.getOrDefault(d, source.initialFaceModeFluid()));
        }
        return new ChannelConfigComponent(energy, item, fluid, source.joinedChannelName(), source.faceActiveSwitches);
    }

    /**
     * 应用：入口校验三组面状态列表（每组 size==6 且每值在合法区间），
     * 旧版组件（{@link ChannelConfigComponent#LEGACY_SWITCHES}）按旧 6 态规则折算为 4 态 + 页级开关；
     * 全部合法才写入（避免部分写入/IndexOutOfBounds），不合法返回 false。
     * 写入目标 BE 面配置 Maps + 主动开关掩码后统一走 {@link AbstractChannelBlockEntity#onFaceConfigChanged()} 同步。
     *
     * @return true 表示校验通过且已写入
     */
    private static boolean applyTo(AbstractChannelBlockEntity target, ChannelConfigComponent config) {
        List<Integer> energyFaces = config.energyFaces();
        List<Integer> itemFaces = config.itemFaces();
        List<Integer> fluidFaces = config.fluidFaces();
        int activeSwitches = config.activeSwitches();
        if (activeSwitches == ChannelConfigComponent.LEGACY_SWITCHES) {
            // 旧版组件没有掩码字段：列表存旧 6 态编号，迁移口径与旧存档一致
            if (!isValidLegacyFaceList(energyFaces) || !isValidLegacyFaceList(itemFaces) || !isValidLegacyFaceList(fluidFaces)) {
                return false;
            }
            activeSwitches = legacyMask(energyFaces, FaceOption.TYPE_ENERGY) | legacyMask(itemFaces, FaceOption.TYPE_ITEM) | legacyMask(fluidFaces, FaceOption.TYPE_FLUID);
            energyFaces = migrateLegacyFaceList(energyFaces);
            itemFaces = migrateLegacyFaceList(itemFaces);
            fluidFaces = migrateLegacyFaceList(fluidFaces);
        } else if (!isValidFaceList(energyFaces) || !isValidFaceList(itemFaces) || !isValidFaceList(fluidFaces)) {
            return false;
        }
        // 目标设备已初始化才能判定「这台设备该方向能不能选」；initMachine 幂等
        target.initMachine();
        for (Direction d : Direction.values()) {
            int idx = d.get3DDataValue();
            // 复制来源可能是另一类方块（或旧版本存的配置），逐项按目标设备的可选范围收敛：
            // 直接写入会让频道方块装上一个「点了也不生效」的面；频道只有朝向面是入口，
            // 其余五面在这里一并落回关闭。
            target.energyFaceMode.put(d, clampToTarget(target, d, FaceOption.TYPE_ENERGY, energyFaces.get(idx)));
            target.itemFaceMode.put(d, clampToTarget(target, d, FaceOption.TYPE_ITEM, itemFaces.get(idx)));
            target.fluidFaceMode.put(d, clampToTarget(target, d, FaceOption.TYPE_FLUID, fluidFaces.get(idx)));
        }
        // 主动开关只保留目标支持的资源页位上仍允许开启的位
        int mask = 0;
        for (int type = 0; type < FaceOption.TYPE_COUNT; type++) {
            if (!target.allowsFaceActiveSwitch(type)) {
                continue;
            }
            int bits = FaceOption.activeInputBit(type) | FaceOption.activeOutputBit(type);
            mask |= activeSwitches & bits;
        }
        target.faceActiveSwitches = mask;
        target.onFaceConfigChanged();
        return true;
    }

    /** 越界、不适用于目标设备、或不在目标面入口上的面状态一律落回关闭。 */
    private static int clampToTarget(AbstractChannelBlockEntity target, Direction direction, int changeType, int mode) {
        return target.allowsFaceMode(direction, changeType, mode) ? mode : FaceOption.OFF;
    }

    /** 入口校验：面状态列表必须为固定 6 项（Direction 序）且每值在 4 态合法区间。 */
    private static boolean isValidFaceList(List<Integer> faces) {
        if (faces == null || faces.size() != 6) {
            return false;
        }
        for (Integer v : faces) {
            if (v == null || !FaceOption.isValid(v)) {
                return false;
            }
        }
        return true;
    }

    /** 旧版组件校验：固定 6 项且每值在旧 6 态区间。 */
    private static boolean isValidLegacyFaceList(List<Integer> faces) {
        if (faces == null || faces.size() != 6) {
            return false;
        }
        for (Integer v : faces) {
            if (v == null || !FaceOption.isLegacyMode(v)) {
                return false;
            }
        }
        return true;
    }

    private static List<Integer> migrateLegacyFaceList(List<Integer> faces) {
        List<Integer> migrated = new ArrayList<>(6);
        for (Integer v : faces) {
            migrated.add(FaceOption.migrateLegacyState(v));
        }
        return migrated;
    }

    private static int legacyMask(List<Integer> faces, int changeType) {
        int mask = 0;
        for (Integer v : faces) {
            if (FaceOption.legacyNeedsActiveInput(v)) mask |= FaceOption.activeInputBit(changeType);
            if (FaceOption.legacyNeedsActiveOutput(v)) mask |= FaceOption.activeOutputBit(changeType);
        }
        return mask;
    }
}
