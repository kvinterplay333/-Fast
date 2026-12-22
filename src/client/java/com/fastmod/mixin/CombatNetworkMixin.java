package com.fastmod.mixin;

import com.fastmod.module.ServerTps;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class CombatNetworkMixin {
    @Inject(method="handleSetTime",at=@At("TAIL"))
    private void fastmod$sampleTps(ClientboundSetTimePacket packet, CallbackInfo ci) {
        ServerTps.sample(packet.gameTime());
    }
}
