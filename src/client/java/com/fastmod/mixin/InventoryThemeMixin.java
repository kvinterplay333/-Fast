package com.fastmod.mixin;

import com.fastmod.gui.FastInventory;
import com.fastmod.gui.Studio;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({InventoryScreen.class, CreativeModeInventoryScreen.class})
public abstract class InventoryThemeMixin<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    @Unique private final FastInventory fastmod$inventory=new FastInventory();

    protected InventoryThemeMixin(T handler, Inventory inventory, Component title){
        super(handler,inventory,title);
    }

    @Unique
    private boolean fastmod$survival(){
        return Studio.enabled[Studio.INVENTORY] && minecraft.player!=null
                && (Object)this instanceof InventoryScreen && imageWidth==176 && imageHeight==166;
    }

    @Unique
    private void fastmod$panel(GuiGraphicsExtractor c,int mx,int my,boolean creative){
        fastmod$inventory.draw(c,font,leftPos,topPos,imageWidth,imageHeight,menu.slots,
                minecraft.player.getInventory(),mx,my,creative,minecraft.options.panoramaSpeed().get());
    }

    @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
    private void fastmod$survivalBackground(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        if(!fastmod$survival())return;
        fastmod$panel(c,mx,my,false);
        InventoryScreen.extractEntityInInventoryFollowsMouse(c,leftPos+26,topPos+8,leftPos+75,topPos+78,30,.0625f,mx,my,minecraft.player);
        ci.cancel();
    }

    @Inject(method="extractLabels",at=@At("HEAD"),cancellable=true)
    private void fastmod$craftingTitle(GuiGraphicsExtractor c,int mx,int my,CallbackInfo ci){
        if(!fastmod$survival())return;
        // HandledScreen has already translated the matrix by (x,y) here.
        c.text(font,title,97,6,Studio.accent());
        ci.cancel();
    }

    @Inject(method="extractBackground",at=@At("TAIL"))
    private void fastmod$creativeGrid(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        if(Studio.enabled[Studio.INVENTORY] && minecraft.player!=null && (Object)this instanceof CreativeModeInventoryScreen)
            fastmod$panel(c,mx,my,true);
    }
}
