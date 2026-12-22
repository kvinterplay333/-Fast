package com.fastmod.mixin;

import com.fastmod.gui.InventoryActions;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class InventoryShortcutMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void fastmod$drop(long window,int action,KeyEvent input,CallbackInfo ci){
        if(InventoryActions.key(Minecraft.getInstance(),window,com.fastmod.FastInput.legacyKey(input.key()),action))ci.cancel();
    }
}
