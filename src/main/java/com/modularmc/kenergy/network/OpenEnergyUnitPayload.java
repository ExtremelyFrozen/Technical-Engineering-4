package com.modularmc.kenergy.network;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.common.item.EnergyUnitItem;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.lowdragmc.lowdraglib2.gui.factory.HeldItemUIMenuType;

/**
 * 快捷键请求打开便携式设备配置界面。
 *
 * <p>
 * 只认手持：先看主手再看副手，手上不是便携式能量单元就什么都不做——
 * 不在背包里随便找一个开界面，避免玩家按键后弹出别人的设备。
 */
public record OpenEnergyUnitPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<OpenEnergyUnitPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(KER.MOD_ID, "open_energy_unit"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenEnergyUnitPayload> CODEC = StreamCodec.unit(new OpenEnergyUnitPayload());

    @Override
    public Type<OpenEnergyUnitPayload> type() {
        return TYPE;
    }

    public static void handle(OpenEnergyUnitPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            for (InteractionHand hand : new InteractionHand[] { InteractionHand.MAIN_HAND, InteractionHand.OFF_HAND }) {
                ItemStack stack = player.getItemInHand(hand);
                if (stack.getItem() instanceof EnergyUnitItem) {
                    HeldItemUIMenuType.openUI(player, hand);
                    return;
                }
            }
        });
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(TYPE, CODEC, OpenEnergyUnitPayload::handle);
    }
}
