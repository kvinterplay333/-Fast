package com.fastmod.mixin;

import com.fastmod.gui.FastInventory;
import com.fastmod.gui.Studio;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({InventoryScreen.class, CreativeInventoryScreen.class})
public abstract class InventoryThemeMixin<T extends ScreenHandler> extends HandledScreen<T> {
    @Unique private final FastInventory fastmod$inventory=new FastInventory();

    protected InventoryThemeMixin(T handler, PlayerInventory inventory, Text title){
        super(handler,inventory,title);
    }

    @Unique
    private boolean fastmod$survival(){
        return Studio.enabled[Studio.INVENTORY] && client.player!=null
                && (Object)this instanceof InventoryScreen && backgroundWidth==176 && backgroundHeight==166;
    }

    @Unique
    private void fastmod$panel(DrawContext c,int mx,int my,boolean creative){
        fastmod$inventory.draw(c,textRenderer,x,y,backgroundWidth,backgroundHeight,handler.slots,
                client.player.getInventory(),mx,my,creative,client.options.getPanoramaSpeed().getValue());
    }

    @Inject(method="drawBackground",at=@At("HEAD"),cancellable=true)
    private void fastmod$survivalBackground(DrawContext c,float delta,int mx,int my,CallbackInfo ci){
        if(!fastmod$survival())return;
        fastmod$panel(c,mx,my,false);
        InventoryScreen.drawEntity(c,x+26,y+8,x+75,y+78,30,.0625f,mx,my,client.player);
        ci.cancel();
    }

    @Inject(method="drawForeground",at=@At("HEAD"),cancellable=true)
    private void fastmod$craftingTitle(DrawContext c,int mx,int my,CallbackInfo ci){
        if(!fastmod$survival())return;
        // HandledScreen has already translated the matrix by (x,y) here.
        c.drawTextWithShadow(textRenderer,title,97,6,Studio.accent());
        ci.cancel();
    }

    @Inject(method="drawBackground",at=@At("TAIL"))
    private void fastmod$creativeGrid(DrawContext c,float delta,int mx,int my,CallbackInfo ci){
        if(Studio.enabled[Studio.INVENTORY] && client.player!=null && (Object)this instanceof CreativeInventoryScreen)
            fastmod$panel(c,mx,my,true);
    }
}
