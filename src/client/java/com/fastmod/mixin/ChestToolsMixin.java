package com.fastmod.mixin;

import com.fastmod.gui.FastActionButton;
import com.fastmod.gui.InventoryActions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class ChestToolsMixin extends Screen {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow protected int imageWidth;
    @Unique private Button fastmod$store;
    @Unique private Button fastmod$take;

    protected ChestToolsMixin(Component title){super(title);}

    @Inject(method="init()V",at=@At("TAIL"))
    private void fastmod$chestControls(CallbackInfo ci){
        if(!((Object)this instanceof ContainerScreen chest))return;
        fastmod$store=fastmod$take=null;
        int left=leftPos+imageWidth+4;
        int w=Math.min(82,width-left-3);
        if(w<18)return;
        fastmod$store=fastmod$addAction(chest,left,topPos+17,w,true);
        fastmod$take=fastmod$addAction(chest,left,topPos+41,w,false);
    }

    @Unique
    private Button fastmod$addAction(ContainerScreen chest,int left,int top,int w,boolean deposit){
        String key=deposit?"fastmod.chest.store":"fastmod.chest.take";
        Button b=addRenderableWidget(Button.builder(Component.translatable(key),
                button->InventoryActions.move(minecraft,chest,deposit))
                .bounds(left,top,w,20).tooltip(Tooltip.create(Component.translatable(key+".tip"))).build());
        FastActionButton.attach(b,font,deposit?FastActionButton.STORE:FastActionButton.TAKE);
        return b;
    }

    // Treat both controls as part of the window, including right-clicks and releases.
    @Inject(method="hasClickedOutside",at=@At("HEAD"),cancellable=true)
    private void fastmod$inside(double mx,double my,int left,int top,CallbackInfoReturnable<Boolean> cir){
        if(fastmod$store!=null && (fastmod$store.isMouseOver(mx,my) || fastmod$take.isMouseOver(mx,my)))
            cir.setReturnValue(false);
    }

    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void fastmod$dropProgress(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        InventoryActions.warning(minecraft,c);
    }
}
