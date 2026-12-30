package com.modularmc.ker.common.blockentity.machine;

import com.modularmc.ker.api.blockentity.RadiusMachineBlockEntity;
import com.modularmc.ker.api.option.IngredientType;
import com.modularmc.ker.api.option.MachineType;
import com.modularmc.ker.common.gui.KERMachineBlockUIFactory;
import com.modularmc.ker.common.item.upgrades.LevelupPotion;
import com.modularmc.ker.common.item.upgrades.UpgradeConstants;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;

import java.util.List;

public class BeaconBlockEntity extends RadiusMachineBlockEntity {

    /** Beacon base duration in ticks — used as the nominal duration before batch multiplication */
    private static final int BEACON_BASE_DURATION = 400;

    /** 初始 XZ 半径 32 → 面板跨度 64 半单位；Y 轴由设备接管（见 {@link #autoYRange()}）。 */
    public static final int BASE_XZ_RANGE = 64;

    public BeaconBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setCapacity(kFE(20));
        setEfficiency(300);
        initialRadius = 32;
        radius = 32;
        setDefaultRange(BASE_XZ_RANGE, 1, BASE_XZ_RANGE);
    }

    @Override
    protected boolean rangeAdjustReady() {
        return true;
    }

    @Override
    protected int baseRangeCap() {
        return BASE_XZ_RANGE;
    }

    /** Y 半径行只读时保留按钮原样（悬停提示已被机器接管，点击无效）。 */
    @Override
    public boolean hidesAdjustRowButton(int row) {
        return false;
    }

    @Override
    public int machineType() {
        return MachineType.BEACON;
    }

    @Override
    public int inventorySize() {
        return 1;
    }

    @Override
    public IngredientType slotType(int slot) {
        return IngredientType.INPUT;
    }

    @Override
    public boolean valid(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public IngredientType tankType(int tank) {
        return IngredientType.IGNORE;
    }

    @Override
    public boolean valid(int slot, FluidStack stack) {
        return true;
    }

    @Override
    public boolean autoYRange() {
        return true;
    }

    @Override
    public java.util.List<net.minecraft.world.phys.AABB> getRangeBoxes() {
        return java.util.List.of(adjustedRangeBox());
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return buildMachineUI(holder, KERMachineBlockUIFactory.backgroundFor(machineType()), root -> {
            // 输入槽 (79,32)：中心 x=88 与下方宽进度条竖中线 (48+40) 对齐；y=32 中心 41 符合主区中线
            root.addChild(KERMachineBlockUIFactory.machineSlotModular(this, 0, 79, 32));
        }, root -> {
            root.addChild(KERMachineBlockUIFactory.energyGaugeModular(this, 8, 18, true));
            // 宽进度条 (48,57)：输入槽在上、进度条在下，上下平行（垂直分离 7px），而非同一水平带平齐
            root.addChild(KERMachineBlockUIFactory.progressGaugeWide(this, 48, 57, true));
            root.addChild(KERMachineBlockUIFactory.rangeDisplayToggleButton(this));
        });
    }

    @Override
    public void applyEffect() {
        if (level == null) return;
        AABB box = adjustedRangeBox();
        List<Player> players = level.getEntitiesOfClass(Player.class, box);
        ItemStack stack = itemHandler.getStackInSlot(0);
        if (stack.isEmpty()) return;

        PotionContents potion = stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        if (potion == PotionContents.EMPTY) return;

        var effects = potion.getAllEffects();
        if (!effects.iterator().hasNext()) return;

        int amplifier = hasBehavior("potion_amplifier")
                ? behaviorInt("potion_amplifier", "amplifier", UpgradeConstants.POTION_AMPLIFIER)
                : 0;
        int B = getLockedBatchSize();

        for (Player player : players) {
            effects.forEach(effect -> {
                // Duration × B with long intermediate and int safety clamp
                long durationLong = (long) BEACON_BASE_DURATION * B;
                int durationClamped = (int) Math.min(durationLong, Integer.MAX_VALUE);
                player.addEffect(new MobEffectInstance(effect.getEffect(), durationClamped, amplifier, true, true));
            });
        }
    }

    @Override
    public double effectInterval() {
        return 10;
    }

    @Override
    public boolean conditionStart() {
        return !itemHandler.getStackInSlot(0).isEmpty();
    }
}
