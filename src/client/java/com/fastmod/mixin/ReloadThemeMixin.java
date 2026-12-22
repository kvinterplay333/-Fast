package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.fastmod.gui.FastInterface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Unique;

@Mixin(net.minecraft.client.gui.screens.LoadingOverlay.class)
public abstract class ReloadThemeMixin {
    @Shadow private float currentProgress;
    @Shadow private long fadeOutStart;
    @Shadow @Final private boolean fadeIn;
    @Unique private long fastmod$completed;

    // Leave vanilla reload completion, error handling and callbacks intact.
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void fastmod$reload(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        if(!Studio.ui[Studio.PACKS])return;
        if(fadeOutStart>=0 && fastmod$completed==0)fastmod$completed=System.nanoTime();
        double elapsed=fastmod$completed==0?0:(System.nanoTime()-fastmod$completed)*1e-9;
        if(elapsed<1.0){
            FastInterface.loading(c,fastmod$completed==0?currentProgress:1f,"Обновление ресурсов",fadeIn);
        }else if(elapsed<1.55){
            int alpha=(int)(240*(1.55-elapsed)/.55);
            c.fill(0,0,c.guiWidth(),c.guiHeight(),(alpha<<24)|0x0D121D);
        }
    }
}
