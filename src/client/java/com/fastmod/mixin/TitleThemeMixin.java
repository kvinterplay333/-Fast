package com.fastmod.mixin;

import com.fastmod.gui.FastTitleMenu;
import com.fastmod.gui.Studio;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
public abstract class TitleThemeMixin extends Screen {
    @Unique private FastTitleMenu fastmod$home;

    protected TitleThemeMixin(Text title){super(title);}

    @Unique
    private void fastmod$theme(boolean enabled){
        Studio.enabled[Studio.TITLE]=enabled;
        Studio.save();
        client.setScreen(new TitleScreen(false));
    }

    @Inject(method="init()V",at=@At("TAIL"))
    private void fastmod$init(CallbackInfo ci){
        if(fastmod$home!=null)fastmod$home.release();
        fastmod$home=null;
        if(!Studio.enabled[Studio.TITLE]){
            addDrawableChild(ButtonWidget.builder(Text.literal("Fast"),b->fastmod$theme(true))
                    .dimensions(6,6,46,20).build());
            return;
        }
        if(width<280||height<200)return;
        ButtonWidget[] main=FastTitleMenu.find(children());
        if(main==null)return;
        ButtonWidget more=ButtonWidget.builder(Text.translatable("fastmod.title.standard"),b->fastmod$theme(false))
                .dimensions(0,0,140,20).build();
        fastmod$home=new FastTitleMenu(client,width,height,main,more);
        // Keep the original handlers, tooltips, narration and account checks.
        clearChildren();
        for(ButtonWidget b:main)addDrawableChild(b);
        addDrawableChild(more);
    }

    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void fastmod$draw(DrawContext context,int mouseX,int mouseY,float delta,CallbackInfo ci){
        if(fastmod$home==null)return;
        fastmod$home.render(context,width,height,mouseX,mouseY,delta);
        ci.cancel();
    }

    @Inject(method="renderBackground",at=@At("HEAD"),cancellable=true)
    private void fastmod$skipPanorama(DrawContext context,int mouseX,int mouseY,float delta,CallbackInfo ci){
        if(fastmod$home!=null)ci.cancel();
    }

    @Inject(method="isRealmsNotificationsGuiDisplayed",at=@At("HEAD"),cancellable=true)
    private void fastmod$overlay(CallbackInfoReturnable<Boolean> cir){
        if(fastmod$home!=null)cir.setReturnValue(false);
    }

    @Inject(method="removed",at=@At("HEAD"))
    private void fastmod$release(CallbackInfo ci){
        if(fastmod$home!=null)fastmod$home.release();
    }
}
