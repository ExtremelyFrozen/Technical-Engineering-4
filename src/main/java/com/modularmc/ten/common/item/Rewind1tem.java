package com.modularmc.ten.common.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrialSpawnerBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.block.entity.vault.VaultServerData;

public class Rewind1tem extends TENBaseItem {
    public Rewind1tem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos blockpos = context.getClickedPos();
        //激活和未激活状态下可用，防止开启过程中使用出现问题
        if (level.getBlockEntity(blockpos) instanceof TrialSpawnerBlockEntity entity && level.getBlockState(blockpos).getValue(TrialSpawnerBlock.STATE) == TrialSpawnerState.COOLDOWN){
            if (level instanceof ServerLevel) {
                TrialSpawner spawner = entity.getTrialSpawner();
                TrialSpawnerData data = spawner.getData();
                data.reset();
                spawner.markUpdated();
                context.getItemInHand().shrink(1);
            }else ParticleUtils.spawnParticlesOnBlockFaces(level, blockpos, ParticleTypes.WAX_OFF, UniformInt.of(3, 5));
            return InteractionResult.sidedSuccess(level.isClientSide);

        }

        return InteractionResult.PASS;
    }

}
