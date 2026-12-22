package com.fastmod.mixin;

import com.fastmod.gui.FastButtonSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class TitleButtonMixin implements FastButtonSkin.Target {
    @Unique private FastButtonSkin fastmod$owner;
    @Unique private int fastmod$slot;

    @Override public void fastmod$attach(FastButtonSkin owner,int slot){
        fastmod$owner=owner;
        fastmod$slot=slot;
    }

    // Option rows may create cycling buttons after screen initialization.
    @Inject(method="extractWidgetRenderState",at=@At("HEAD"),cancellable=true)
    private void fastmod$button(GuiGraphicsExtractor ctx,int mouseX,int mouseY,float delta,CallbackInfo ci){
        if(fastmod$owner==null){
            var client=net.minecraft.client.Minecraft.getInstance();
            if(!com.fastmod.gui.FastBrowser.settings(client.gui.screen()))return;
            AbstractButton button=(AbstractButton)(Object)this;
            if(button.getWidth()<46 || button.getMessage().getString().isBlank())return;
            com.fastmod.gui.FastActionButton.attach(button,client.font,0);
        }
        fastmod$owner.drawButton(ctx,fastmod$slot);
        ci.cancel();
    }
}
