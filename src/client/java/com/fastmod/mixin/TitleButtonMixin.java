package com.fastmod.mixin;

import com.fastmod.gui.FastButtonSkin;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PressableWidget.class)
public abstract class TitleButtonMixin implements FastButtonSkin.Target {
    @Unique private FastButtonSkin fastmod$owner;
    @Unique private int fastmod$slot;

    @Override public void fastmod$attach(FastButtonSkin owner,int slot){
        fastmod$owner=owner;
        fastmod$slot=slot;
    }

    // Only explicitly attached title and pause buttons receive a skin.
    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void fastmod$button(DrawContext ctx,int mouseX,int mouseY,float delta,CallbackInfo ci){
        if(fastmod$owner==null)return;
        fastmod$owner.drawButton(ctx,fastmod$slot);
        ci.cancel();
    }
}
