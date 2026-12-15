package com.fastmod.mixin;

import com.fastmod.gui.FastBrowser;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.EntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntryListWidget.class)
public abstract class BrowserListMixin implements FastBrowser.Target {
    @Unique private FastBrowser fastmod$browser;

    @Override public void fastmod$styleList(FastBrowser theme){
        fastmod$browser=theme;
    }

    @Inject(method={"drawMenuListBackground","drawHeaderAndFooterSeparators"},at=@At("HEAD"),cancellable=true)
    private void fastmod$clearList(DrawContext c,CallbackInfo ci){
        if(fastmod$browser!=null)ci.cancel();
    }

    @Inject(method="drawSelectionHighlight",at=@At("HEAD"),cancellable=true)
    private void fastmod$selection(DrawContext c,EntryListWidget.Entry<?> entry,int color,CallbackInfo ci){
        if(fastmod$browser!=null)ci.cancel();
    }

    @Inject(method="renderEntry",at=@At("HEAD"))
    private void fastmod$row(DrawContext c,int mx,int my,float delta,EntryListWidget.Entry<?> entry,CallbackInfo ci){
        if(fastmod$browser!=null)fastmod$browser.row(c,entry,mx,my);
    }
}
