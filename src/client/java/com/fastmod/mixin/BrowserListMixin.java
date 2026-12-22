package com.fastmod.mixin;

import com.fastmod.gui.FastBrowser;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
public abstract class BrowserListMixin implements FastBrowser.Target {
    @Unique private FastBrowser fastmod$browser;

    @Override public void fastmod$styleList(FastBrowser theme){
        fastmod$browser=theme;
    }

    @Inject(method={"extractListBackground","extractListSeparators"},at=@At("HEAD"),cancellable=true)
    private void fastmod$clearList(GuiGraphicsExtractor c,CallbackInfo ci){
        if(fastmod$browser!=null)ci.cancel();
    }

    @Inject(method="extractSelection",at=@At("HEAD"),cancellable=true)
    private void fastmod$selection(CallbackInfo ci){
        if(fastmod$browser!=null)ci.cancel();
    }

    @Inject(method="extractItem",at=@At("HEAD"))
    private void fastmod$row(GuiGraphicsExtractor c,int mx,int my,float delta,@Coerce Object entry,CallbackInfo ci){
        if(fastmod$browser!=null && entry instanceof LayoutElement row)fastmod$browser.row(c,row,mx,my);
    }
}
