package com.fastmod.mixin;

import com.fastmod.module.ServerTps;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class CombatNetworkMixin {
    @Inject(method="onWorldTimeUpdate",at=@At("TAIL"))
    private void fastmod$sampleTps(WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
        ServerTps.sample(packet.time());
    }
}
