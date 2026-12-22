package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.fastmod.gui.FastInterface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.screens.ProgressScreen.class)
public abstract class ProgressThemeMixin {
    @Shadow private boolean stop;
    @Shadow private int progress;
    @Shadow private net.minecraft.network.chat.Component stage;
    @Shadow private net.minecraft.network.chat.Component header;

    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void fastmod$progress(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        if(!stop && Studio.ui[Studio.LOADING]){
            String label=stage!=null && !stage.getString().isBlank()?stage.getString():header!=null?header.getString():"Загрузка";
            FastInterface.loading(c,progress*.01f,label,true);
        }
    }
}
