package com.fastmod.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface ClientPlayerInteractionManagerAccessor {
    @Accessor("destroyDelay")
    int getBlockBreakingCooldown();

    @Accessor("destroyDelay")
    void setBlockBreakingCooldown(int cooldown);
}
