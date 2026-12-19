package com.modularmc.kenergy.common.item;

import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

public class KERBucketItem extends BucketItem {

    public KERBucketItem(Fluid fluid) {
        super(fluid, new Properties().stacksTo(1).craftRemainder(Items.BUCKET));
    }

    public KERBucketItem(Fluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    public String getDescriptionId() {
        return super.getDescriptionId();
    }
}
