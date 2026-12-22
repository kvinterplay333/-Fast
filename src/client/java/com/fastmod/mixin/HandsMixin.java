package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.class)
public abstract class HandsMixin {
    @Inject(method="submitArmWithItem",at=@At("HEAD"))
    private void fast$begin(net.minecraft.client.renderer.state.level.PlayerRenderState p,net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState hands,float progress,float pitch,
            net.minecraft.world.InteractionHand hand,float swing,net.minecraft.world.item.ItemStack stack,float equip,
            com.mojang.blaze3d.vertex.PoseStack matrices,net.minecraft.client.renderer.SubmitNodeCollector queue,
            int light,CallbackInfo ci){
        matrices.pushPose();
        if(p.avatarRenderState!=null) Studio.hand(matrices,hand==net.minecraft.world.InteractionHand.MAIN_HAND?p.avatarRenderState.mainArm:p.avatarRenderState.mainArm.getOpposite());
    }
    @Inject(method="submitArmWithItem",at=@At("RETURN"))
    private void fast$end(net.minecraft.client.renderer.state.level.PlayerRenderState p,net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState hands,float progress,float pitch,
            net.minecraft.world.InteractionHand hand,float swing,net.minecraft.world.item.ItemStack stack,float equip,
            com.mojang.blaze3d.vertex.PoseStack matrices,net.minecraft.client.renderer.SubmitNodeCollector queue,
            int light,CallbackInfo ci){
        matrices.popPose();
    }
}
