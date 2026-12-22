package com.fastmod.mixin;

import com.fastmod.gui.FastPauseMenu;
import com.fastmod.gui.Studio;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseThemeMixin extends Screen {
    @Shadow private Button disconnectButton;
    @Shadow public abstract boolean showsPauseMenu();
    @Unique private FastPauseMenu fastmod$pause;

    protected PauseThemeMixin(Component title){super(title);}

    @Inject(method="init()V",at=@At("TAIL"))
    private void fastmod$attachPause(CallbackInfo ci){
        fastmod$pause=Studio.enabled[Studio.PAUSE] && showsPauseMenu()
                ? FastPauseMenu.attach(children(),font,title,disconnectButton) : null;
    }

    @Inject(method="extractBackground",at=@At("TAIL"))
    private void fastmod$pauseBackground(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        if(fastmod$pause!=null)fastmod$pause.background(c,mx,my,minecraft.options.panoramaSpeed().get());
    }
}
