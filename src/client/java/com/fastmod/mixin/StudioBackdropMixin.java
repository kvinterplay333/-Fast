package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.screen.Screen.class)
public abstract class StudioBackdropMixin {
    @Inject(method="renderPanoramaBackground",at=@At("RETURN"))
    private void fast$background(net.minecraft.client.gui.DrawContext ctx,float delta,CallbackInfo ci){
        if(!Studio.enabled[8] || !((Object)this instanceof net.minecraft.client.gui.screen.TitleScreen))return;
        var win=net.minecraft.client.MinecraftClient.getInstance().getWindow();
        int w=win.getScaledWidth(),h=win.getScaledHeight();
        ctx.fillGradient(0,0,w,h,0x8210192A,0xED090D18);
        for(int i=0;i<36;i++){
            int x=(int)((i*83L+System.currentTimeMillis()/90)%Math.max(w,1));
            int y=(int)(h*(.5+.45*Math.sin(i*12.7+System.nanoTime()*1e-10)));
            ctx.fill(x,y,x+2,y+2,(Studio.accent()&0xffffff)|0x60000000);
        }
    }
}
