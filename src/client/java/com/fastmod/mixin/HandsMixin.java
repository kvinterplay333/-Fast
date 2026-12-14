package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.render.item.HeldItemRenderer.class)
public abstract class HandsMixin {
    @Inject(method="renderFirstPersonItem",at=@At("HEAD"))
    private void fast$begin(net.minecraft.client.network.AbstractClientPlayerEntity p,float progress,float pitch,
            net.minecraft.util.Hand hand,float swing,net.minecraft.item.ItemStack stack,float equip,
            net.minecraft.client.util.math.MatrixStack matrices,net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            int light,CallbackInfo ci){
        matrices.push();
        Studio.hand(matrices,hand==net.minecraft.util.Hand.MAIN_HAND?p.getMainArm():p.getMainArm().getOpposite());
    }
    @Inject(method="renderFirstPersonItem",at=@At("RETURN"))
    private void fast$end(net.minecraft.client.network.AbstractClientPlayerEntity p,float progress,float pitch,
            net.minecraft.util.Hand hand,float swing,net.minecraft.item.ItemStack stack,float equip,
            net.minecraft.client.util.math.MatrixStack matrices,net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            int light,CallbackInfo ci){
        matrices.pop();
    }
}
