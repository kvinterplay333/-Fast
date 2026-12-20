package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import com.fastmod.gui.FastInterface;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Unique;

@Mixin(net.minecraft.client.gui.screen.SplashOverlay.class)
public abstract class ReloadThemeMixin {
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;
    @Shadow @Final private boolean reloading;
    @Unique private long fastmod$completed;

    // Leave vanilla reload completion, error handling and callbacks intact.
    @Inject(method="render",at=@At("TAIL"))
    private void fastmod$reload(DrawContext c,int mx,int my,float delta,CallbackInfo ci){
        if(!Studio.ui[Studio.PACKS])return;
        if(reloadCompleteTime>=0 && fastmod$completed==0)fastmod$completed=System.nanoTime();
        double elapsed=fastmod$completed==0?0:(System.nanoTime()-fastmod$completed)*1e-9;
        if(elapsed<1.0){
            FastInterface.loading(c,fastmod$completed==0?progress:1f,"Обновление ресурсов",reloading);
        }else if(elapsed<1.55){
            int alpha=(int)(240*(1.55-elapsed)/.55);
            c.fill(0,0,c.getScaledWindowWidth(),c.getScaledWindowHeight(),(alpha<<24)|0x0D121D);
        }
    }
}
