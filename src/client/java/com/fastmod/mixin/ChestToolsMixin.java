package com.fastmod.mixin;

import com.fastmod.gui.FastActionButton;
import com.fastmod.gui.InventoryActions;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class ChestToolsMixin extends Screen {
    @Shadow protected int x;
    @Shadow protected int y;
    @Shadow protected int backgroundWidth;

    protected ChestToolsMixin(Text title){super(title);}

    @Inject(method="init()V",at=@At("TAIL"))
    private void fastmod$chestControls(CallbackInfo ci){
        if(!((Object)this instanceof GenericContainerScreen chest))return;
        int left=x+backgroundWidth+4;
        int w=Math.min(82,width-left-3);
        if(w<18)return;
        fastmod$addAction(chest,left,y+17,w,true);
        fastmod$addAction(chest,left,y+41,w,false);
    }

    @Unique
    private void fastmod$addAction(GenericContainerScreen chest,int left,int top,int w,boolean deposit){
        String key=deposit?"fastmod.chest.store":"fastmod.chest.take";
        ButtonWidget b=addDrawableChild(ButtonWidget.builder(Text.translatable(key),
                button->InventoryActions.move(client,chest,deposit))
                .dimensions(left,top,w,20).tooltip(Tooltip.of(Text.translatable(key+".tip"))).build());
        FastActionButton.attach(b,textRenderer,deposit?FastActionButton.STORE:FastActionButton.TAKE);
    }

    @Inject(method="render",at=@At("TAIL"))
    private void fastmod$dropProgress(DrawContext c,int mx,int my,float delta,CallbackInfo ci){
        InventoryActions.warning(client,c);
    }
}
