package com.fastmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Only client-side, vanilla slot actions on the currently open handler. */
public final class InventoryActions {
    private InventoryActions() {}
    private static final long HOLD_NS=700_000_000L;
    private static ScreenHandler armed;
    private static Screen origin;
    private static long start;
    private static boolean captured, equipment;

    private static boolean ready(MinecraftClient c,ScreenHandler handler){
        return c.player!=null && c.world!=null && c.interactionManager!=null && c.isWindowFocused()
                && c.player.isAlive() && !c.player.isSpectator() && handler==c.player.currentScreenHandler
                && handler.getCursorStack().isEmpty();
    }

    private static boolean mainSlot(MinecraftClient c,Slot s){
        return s.inventory==c.player.getInventory() && s.getIndex()>=0 && s.getIndex()<36;
    }

    private static boolean room(MinecraftClient c,GenericContainerScreenHandler chest,ItemStack stack,boolean deposit){
        for(Slot dst:chest.slots){
            if(!(deposit ? dst.inventory==chest.getInventory() : mainSlot(c,dst)))continue;
            if(!dst.isEnabled() || !dst.canInsert(stack))continue;
            ItemStack old=dst.getStack();
            if(old.isEmpty() || (old.getCount()<dst.getMaxItemCount(stack)
                    && ItemStack.areItemsAndComponentsEqual(old,stack)))return true;
        }
        return false;
    }

    public static void move(MinecraftClient c,GenericContainerScreen screen,boolean deposit){
        GenericContainerScreenHandler chest=screen.getScreenHandler();
        cancel();
        for(Slot slot:chest.slots){
            if(c.currentScreen!=screen || !ready(c,chest))return;
            if(!(deposit ? mainSlot(c,slot) : slot.inventory==chest.getInventory()))continue;
            if(!slot.isEnabled() || !slot.hasStack() || !slot.canTakeItems(c.player))continue;
            if(!room(c,chest,slot.getStack(),deposit))continue;
            c.interactionManager.clickSlot(chest.syncId,slot.id,0,SlotActionType.QUICK_MOVE,c.player);
        }
    }

    private static boolean eligible(MinecraftClient c,ScreenHandler h){
        if(!ready(c,h))return false;
        if(c.currentScreen instanceof GenericContainerScreen chest)return chest.getScreenHandler()==h;
        return (c.currentScreen==null || c.currentScreen instanceof InventoryScreen)
                && h==c.player.playerScreenHandler;
    }

    private static boolean down(long window,int key){
        return GLFW.glfwGetKey(window,key)==GLFW.GLFW_PRESS;
    }

    /** Consume the initial Q as well as repeats, even if Alt was released first. */
    public static boolean key(MinecraftClient c,long window,int key,int action){
        if(window!=c.getWindow().getHandle())return false;
        if(key==GLFW.GLFW_KEY_LEFT_ALT && action==GLFW.GLFW_RELEASE)cancel();
        if(key!=GLFW.GLFW_KEY_Q)return false;
        if(action==GLFW.GLFW_RELEASE){
            cancel();
            captured=false;
            return false;
        }
        if(action!=GLFW.GLFW_PRESS)return captured;
        reset();
        if(!down(window,GLFW.GLFW_KEY_LEFT_ALT) || down(window,GLFW.GLFW_KEY_F3)
                || c.player==null || (c.currentScreen!=null && !(c.currentScreen instanceof InventoryScreen)
                    && !(c.currentScreen instanceof GenericContainerScreen)))return false;

        captured=true;
        ScreenHandler h=c.player.currentScreenHandler;
        if(eligible(c,h)){
            origin=c.currentScreen;
            armed=h;
            equipment=Studio.dropEquipment && h==c.player.playerScreenHandler;
            start=System.nanoTime();
        }
        return true;
    }

    private static void cancel(){
        armed=null;
        origin=null;
    }

    public static boolean ownsKey(int key){
        return captured && key==GLFW.GLFW_KEY_Q;
    }

    public static void reset(){
        cancel();
        captured=false;
    }

    public static void tick(MinecraftClient c){
        if(armed==null)return;
        long window=c.getWindow().getHandle();
        if(c.currentScreen!=origin || !eligible(c,armed) || !down(window,GLFW.GLFW_KEY_Q)
                || !down(window,GLFW.GLFW_KEY_LEFT_ALT)){
            cancel();
            return;
        }
        if(System.nanoTime()-start<HOLD_NS)return;
        ScreenHandler handler=armed;
        Screen screen=origin;
        cancel(); // One pass per physical press, even if new stacks arrive later.
        for(Slot slot:handler.slots){
            if(screen!=c.currentScreen || !eligible(c,handler))break;
            if(slot.inventory!=c.player.getInventory() || (!equipment && !mainSlot(c,slot)))continue;
            if(!slot.isEnabled() || !slot.hasStack() || !slot.canTakeItems(c.player))continue;
            c.interactionManager.clickSlot(handler.syncId,slot.id,1,SlotActionType.THROW,c.player);
        }
    }

    public static void warning(MinecraftClient c,DrawContext ctx){
        if(armed==null || origin!=c.currentScreen)return;
        int cx=c.getWindow().getScaledWidth()/2;
        int y=origin==null ? c.getWindow().getScaledHeight()/2+21 : 4;
        Text label=Text.translatable(equipment?"fastmod.drop.gear":"fastmod.drop.main");
        int w=c.textRenderer.getWidth(label)+22;
        int x=cx-w/2;
        double fraction=Math.clamp((System.nanoTime()-start)/(double)HOLD_NS,0.0,1.0);
        FastPanels.roundBox(ctx,x,y,w,21,6,0xF6101523);
        ctx.drawCenteredTextWithShadow(c.textRenderer,label,cx,y+5,0xFFFFC1A7);
        ctx.fill(x+8,y+16,x+w-8,y+18,0xFF454050);
        int fill=(int)((w-16)*fraction);
        if(fill>0)ctx.fill(x+8,y+16,x+8+fill,y+18,0xFFFF937E);
    }
}
