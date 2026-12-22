package com.fastmod.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.fastmod.FastInput;

/** Only client-side, vanilla slot actions on the currently open handler. */
public final class InventoryActions {
    private InventoryActions() {}
    private static final long HOLD_NS=700_000_000L;
    private static AbstractContainerMenu armed;
    private static Screen origin;
    private static long start;
    private static boolean captured, equipment;

    private static boolean ready(Minecraft c,AbstractContainerMenu handler){
        return c.player!=null && c.level!=null && c.gameMode!=null && c.isWindowActive()
                && c.player.isAlive() && !c.player.isSpectator() && handler==c.player.containerMenu
                && handler.getCarried().isEmpty();
    }

    private static boolean mainSlot(Minecraft c,Slot s){
        return s.container==c.player.getInventory() && s.getContainerSlot()>=0 && s.getContainerSlot()<36;
    }

    private static boolean room(Minecraft c,ChestMenu chest,ItemStack stack,boolean deposit){
        for(Slot dst:chest.slots){
            if(!(deposit ? dst.container==chest.getContainer() : mainSlot(c,dst)))continue;
            if(!dst.isActive() || !dst.mayPlace(stack))continue;
            ItemStack old=dst.getItem();
            if(old.isEmpty() || (old.getCount()<dst.getMaxStackSize(stack)
                    && ItemStack.isSameItemSameComponents(old,stack)))return true;
        }
        return false;
    }

    public static void move(Minecraft c,ContainerScreen screen,boolean deposit){
        ChestMenu chest=screen.getMenu();
        cancel();
        for(Slot slot:chest.slots){
            if(c.gui.screen()!=screen || !ready(c,chest))return;
            if(!(deposit ? mainSlot(c,slot) : slot.container==chest.getContainer()))continue;
            if(!slot.isActive() || !slot.hasItem() || !slot.mayPickup(c.player))continue;
            if(!room(c,chest,slot.getItem(),deposit))continue;
            c.gameMode.handleContainerInput(chest.containerId,slot.index,0,ContainerInput.QUICK_MOVE,c.player);
        }
    }

    private static boolean eligible(Minecraft c,AbstractContainerMenu h){
        if(!ready(c,h))return false;
        if(c.gui.screen() instanceof ContainerScreen chest)return chest.getMenu()==h;
        return (c.gui.screen()==null || c.gui.screen() instanceof InventoryScreen)
                && h==c.player.inventoryMenu;
    }

    private static boolean down(long window,int key){
        return FastInput.keyState(window,key)==FastInput.PRESS;
    }

    /** Consume the initial Q as well as repeats, even if Alt was released first. */
    public static boolean key(Minecraft c,long window,int key,int action){
        if(window!=c.getWindow().handle())return false;
        if(key==FastInput.KEY_LEFT_ALT && action==FastInput.RELEASE)cancel();
        if(key!=FastInput.KEY_Q)return false;
        if(action==FastInput.RELEASE){
            cancel();
            captured=false;
            return false;
        }
        if(action!=FastInput.PRESS)return captured;
        reset();
        if(!down(window,FastInput.KEY_LEFT_ALT) || down(window,FastInput.KEY_F3)
                || c.player==null || (c.gui.screen()!=null && !(c.gui.screen() instanceof InventoryScreen)
                    && !(c.gui.screen() instanceof ContainerScreen)))return false;

        captured=true;
        AbstractContainerMenu h=c.player.containerMenu;
        if(eligible(c,h)){
            origin=c.gui.screen();
            armed=h;
            equipment=Studio.dropEquipment && h==c.player.inventoryMenu;
            start=System.nanoTime();
        }
        return true;
    }

    private static void cancel(){
        armed=null;
        origin=null;
    }

    public static boolean ownsKey(int key){
        return captured && key==FastInput.KEY_Q;
    }

    public static void reset(){
        cancel();
        captured=false;
    }

    public static void tick(Minecraft c){
        if(armed==null)return;
        long window=c.getWindow().handle();
        if(c.gui.screen()!=origin || !eligible(c,armed) || !down(window,FastInput.KEY_Q)
                || !down(window,FastInput.KEY_LEFT_ALT)){
            cancel();
            return;
        }
        if(System.nanoTime()-start<HOLD_NS)return;
        AbstractContainerMenu handler=armed;
        Screen screen=origin;
        cancel(); // One pass per physical press, even if new stacks arrive later.
        for(Slot slot:handler.slots){
            if(screen!=c.gui.screen() || !eligible(c,handler))break;
            if(slot.container!=c.player.getInventory() || (!equipment && !mainSlot(c,slot)))continue;
            if(!slot.isActive() || !slot.hasItem() || !slot.mayPickup(c.player))continue;
            c.gameMode.handleContainerInput(handler.containerId,slot.index,1,ContainerInput.THROW,c.player);
        }
    }

    public static void warning(Minecraft c,GuiGraphicsExtractor ctx){
        if(armed==null || origin!=c.gui.screen())return;
        int cx=c.getWindow().getGuiScaledWidth()/2;
        int y=origin==null ? c.getWindow().getGuiScaledHeight()/2+21 : 4;
        Component label=Component.translatable(equipment?"fastmod.drop.gear":"fastmod.drop.main");
        int w=c.font.width(label)+22;
        int x=cx-w/2;
        double fraction=Math.clamp((System.nanoTime()-start)/(double)HOLD_NS,0.0,1.0);
        FastPanels.roundBox(ctx,x,y,w,21,6,0xF6101523);
        ctx.centeredText(c.font,label,cx,y+5,0xFFFFC1A7);
        ctx.fill(x+8,y+16,x+w-8,y+18,0xFF454050);
        int fill=(int)((w-16)*fraction);
        if(fill>0)ctx.fill(x+8,y+16,x+8+fill,y+18,0xFFFF937E);
    }
}
