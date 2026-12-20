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

@Mixin(net.minecraft.client.gui.screen.ProgressScreen.class)
public abstract class ProgressThemeMixin {
    @Shadow private boolean done;
    @Shadow private int progress;
    @Shadow private net.minecraft.text.Text task;
    @Shadow private net.minecraft.text.Text title;

    @Inject(method="render",at=@At("TAIL"))
    private void fastmod$progress(DrawContext c,int mx,int my,float delta,CallbackInfo ci){
        if(!done && Studio.ui[Studio.LOADING]){
            String label=task!=null && !task.getString().isBlank()?task.getString():title!=null?title.getString():"Загрузка";
            FastInterface.loading(c,progress*.01f,label,true);
        }
    }
}
