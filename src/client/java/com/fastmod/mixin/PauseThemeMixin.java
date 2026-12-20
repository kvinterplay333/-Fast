package com.fastmod.mixin;

import com.fastmod.gui.FastPauseMenu;
import com.fastmod.gui.Studio;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameMenuScreen.class)
public abstract class PauseThemeMixin extends Screen {
    @Shadow private ButtonWidget exitButton;
    @Shadow public abstract boolean shouldShowMenu();
    @Unique private FastPauseMenu fastmod$pause;

    protected PauseThemeMixin(Text title){super(title);}

    @Inject(method="init()V",at=@At("TAIL"))
    private void fastmod$attachPause(CallbackInfo ci){
        fastmod$pause=Studio.enabled[Studio.PAUSE] && shouldShowMenu()
                ? FastPauseMenu.attach(children(),textRenderer,title,exitButton) : null;
    }

    @Inject(method="renderBackground",at=@At("TAIL"))
    private void fastmod$pauseBackground(DrawContext c,int mx,int my,float delta,CallbackInfo ci){
        if(fastmod$pause!=null)fastmod$pause.background(c,mx,my,client.options.getPanoramaSpeed().getValue());
    }
}
