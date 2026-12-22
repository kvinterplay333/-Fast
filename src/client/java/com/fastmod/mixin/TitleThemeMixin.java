package com.fastmod.mixin;

import com.fastmod.gui.FastTitleMenu;
import com.fastmod.gui.Studio;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
public abstract class TitleThemeMixin extends Screen {
    @Unique private FastTitleMenu fastmod$home;

    protected TitleThemeMixin(Component title){super(title);}

    @Unique
    private void fastmod$theme(boolean enabled){
        Studio.enabled[Studio.TITLE]=enabled;
        Studio.save();
        minecraft.gui.setScreen(new TitleScreen(false));
    }

    @Inject(method="init()V",at=@At("TAIL"))
    private void fastmod$init(CallbackInfo ci){
        if(fastmod$home!=null)fastmod$home.release();
        fastmod$home=null;
        if(!Studio.enabled[Studio.TITLE]){
            addRenderableWidget(Button.builder(Component.literal("Fast"),b->fastmod$theme(true))
                    .bounds(6,6,46,20).build());
            return;
        }
        if(width<280||height<200)return;
        Button[] main=FastTitleMenu.find(children());
        if(main==null)return;
        Button more=Button.builder(Component.translatable("fastmod.title.standard"),b->fastmod$theme(false))
                .bounds(0,0,140,20).build();
        fastmod$home=new FastTitleMenu(minecraft,width,height,main,more);
        // Keep the original handlers, tooltips, narration and account checks.
        clearWidgets();
        for(Button b:main)addRenderableWidget(b);
        addRenderableWidget(more);
    }

    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void fastmod$draw(GuiGraphicsExtractor context,int mouseX,int mouseY,float delta,CallbackInfo ci){
        if(fastmod$home==null)return;
        fastmod$home.render(context,width,height,mouseX,mouseY,delta);
        ci.cancel();
    }

    @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
    private void fastmod$skipPanorama(GuiGraphicsExtractor context,int mouseX,int mouseY,float delta,CallbackInfo ci){
        if(fastmod$home!=null)ci.cancel();
    }

    @Inject(method="realmsNotificationsEnabled",at=@At("HEAD"),cancellable=true)
    private void fastmod$overlay(CallbackInfoReturnable<Boolean> cir){
        if(fastmod$home!=null)cir.setReturnValue(false);
    }

    @Inject(method="removed",at=@At("HEAD"))
    private void fastmod$release(CallbackInfo ci){
        if(fastmod$home!=null)fastmod$home.release();
    }
}
