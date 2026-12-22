package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Emergency placement through vanilla interaction APIs, with ordinary reach and collision checks. */
public final class Safe {
    private Safe(){}
    private static String state="Ожидание падения";
    private static Object player,world;
    private static int previous=-1,used=-1,source=-1,swapHotbar=-1;
    private static ItemStack original=ItemStack.EMPTY;
    private static int wait;
    private static boolean attempted;
    private static BlockPos placed;
    private static Item lastItem;
    private static final java.util.Set<Item> rejected=new java.util.HashSet<>();
    private record Choice(Item item,int slot,InteractionHand hand){}
    public static String status(){return ModConfig.safeEnabled?state:"Выключено";}
    public static void reset(){
        player=world=null;previous=used=source=swapHotbar=-1;original=ItemStack.EMPTY;
        wait=0;attempted=false;placed=null;rejected.clear();lastItem=null;state="Ожидание падения";
    }
    private static String name(Item item){
        if(item==Items.WATER_BUCKET)return "Вода";
        if(item==Items.SLIME_BLOCK)return "Слизь";
        if(item==Items.HONEY_BLOCK)return "Мёд";
        return "Сено";
    }
    private static Choice choose(Minecraft c,boolean allowInventory,boolean allowSolid){
        var p=c.player;var inv=p.getInventory();
        for(Item item:new Item[]{Items.WATER_BUCKET,Items.SLIME_BLOCK,Items.HONEY_BLOCK,Items.HAY_BLOCK}){
            if(rejected.contains(item) || !allowSolid && item!=Items.WATER_BUCKET)continue;
            if(item==Items.WATER_BUCKET && c.level.dimension()==Level.NETHER)continue;
            if(item==Items.SLIME_BLOCK && (p.isShiftKeyDown()||c.options.keyShift.isDown()))continue;
            if(p.getOffhandItem().is(item))return new Choice(item,-1,InteractionHand.OFF_HAND);
            int selected=inv.getSelectedSlot();
            if(inv.getItem(selected).is(item))return new Choice(item,selected,InteractionHand.MAIN_HAND);
            for(int i=0;i<9;i++)if(inv.getItem(i).is(item))return new Choice(item,i,InteractionHand.MAIN_HAND);
            if(allowInventory && source<0 && p.containerMenu==p.inventoryMenu)
                for(int i=9;i<36;i++)if(inv.getItem(i).is(item))return new Choice(item,i,InteractionHand.MAIN_HAND);
        }
        return null;
    }
    private static void restore(Minecraft c){
        var p=c.player;var inv=p.getInventory();
        if(previous>=0 && inv.getSelectedSlot()==used)inv.setSelectedSlot(previous);
        previous=used=-1;
        if(source>=0 && c.gui.screen()==null && p.containerMenu==p.inventoryMenu){
            // The original hotbar stack must still be in the source slot.
            if(ItemStack.matches(inv.getItem(source),original))
                c.gameMode.handleContainerInput(p.inventoryMenu.containerId,source,swapHotbar,ContainerInput.SWAP,p);
            source=swapHotbar=-1;original=ItemStack.EMPTY;
        }
    }
    private static BlockHitResult ground(Minecraft c,double x,double z,double depth){
        var p=c.player;var w=c.level;
        var start=new Vec3(x,p.getY()+.01,z);
        var b=BlockPos.containing(start);
        if(!w.hasChunk(b.getX()>>4,b.getZ()>>4))return null;
        BlockHitResult hit=w.clip(new ClipContext(start,start.add(0,-depth,0),
            ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,p));
        return hit.getType()==HitResult.Type.BLOCK && hit.getDirection()==Direction.UP?hit:null;
    }
    // Predict the landing column from normal vertical gravity and current horizontal velocity.
    static int ticksToFall(double distance,double velocity){
        for(int tick=1;tick<=20;tick++){
            distance-=Math.max(0,-velocity);
            if(distance<=0)return tick;
            velocity=(velocity-.08)*.98;
        }
        return 20;
    }
    private static BlockHitResult landing(Minecraft c){
        var p=c.player;var v=p.getDeltaMovement();
        // Begin at the next-step column, then refine for the projected landing time.
        BlockHitResult hit=ground(c,p.getX()+v.x,p.getZ()+v.z,16);
        if(hit==null)hit=ground(c,p.getX(),p.getZ(),16);
        for(int i=0;hit!=null && i<3;i++){
            int ticks=ticksToFall(Math.max(0,p.getY()-hit.getLocation().y-1),v.y);
            double t=Math.min(8,ticks);
            BlockHitResult next=ground(c,p.getX()+v.x*t,p.getZ()+v.z*t,16);
            if(next==null)return null;
            if(next.getBlockPos().equals(hit.getBlockPos()))return next;
            hit=next;
        }
        return hit;
    }
    public static boolean tick(Minecraft c){
        var p=c.player;var w=c.level;
        if(p==null||w==null||c.gameMode==null){reset();return false;}
        if(player!=p||world!=w){reset();player=p;world=w;}
        if(!p.isAlive()){reset();return false;}
        if(wait>0)wait--;
        if(previous>=0||source>=0 && (attempted||!ModConfig.safeEnabled||p.onGround()||c.gui.screen()!=null))restore(c);
        if(!ModConfig.safeEnabled || c.gui.screen()!=null || !p.isAlive() || p.isSpectator()
                || p.getAbilities().instabuild || p.getAbilities().flying || p.isPassenger()
                || p.isFallFlying() || p.onClimbable() || p.isInWater() || p.onGround()){
            if(!attempted)state="Ожидание падения";
            if(source>=0 && c.gui.screen()==null)restore(c);
            if(p.onGround()||p.isInWater()){attempted=false;placed=null;rejected.clear();}
            return false;
        }
        var velocity=p.getDeltaMovement();
        if(velocity.y>=-.15){
            if(source>=0)restore(c);
            attempted=false;placed=null;rejected.clear();
            return false;
        }
        if(wait>0)return attempted;
        BlockHitResult ground=landing(c);
        if(ground==null){state="Нет доступной поверхности";return false;}
        var support=ground.getBlockPos();
        double distance=p.getY()-ground.getLocation().y;
        if(p.fallDistance+distance<3.6){state="Безопасное падение";return false;}
        if(w.getFluidState(support).is(net.minecraft.tags.FluidTags.WATER) || (w.getBlockState(support).is(Blocks.SLIME_BLOCK)&&!p.isShiftKeyDown())){
            state="Уже мягкая поверхность";return false;
        }
        BlockPos at=support.above();
        if(support.equals(placed))return true;
        if(at.equals(placed)){
            if(!w.getBlockState(at).isAir() || !w.getFluidState(at).isEmpty())return true;
            if(lastItem!=null)rejected.add(lastItem);
            placed=null;state="Предмет не разместился";
        }
        if(!w.getBlockState(support).isFaceSturdy(w,support,Direction.UP)
                || !w.getFluidState(support).isEmpty() || !w.getBlockState(at).isAir() || !w.getFluidState(at).isEmpty()){
            state="Поверхность занята";return false;
        }
        boolean solidFits=p.getY()>=support.getY()+2.03 && !w.getBlockState(support).hasBlockEntity();
        Choice choice=choose(c,distance>=1.6,solidFits);
        if(choice==null){state="Нет подходящих предметов";return false;}
        var point=ground.getLocation();
        var eye=p.getEyePosition();
        var aim=point.subtract(eye);
        double reach=p.blockInteractionRange();
        if(choice.slot>=9){
            // Prepare from the main inventory in advance (one standard hotbar swap).
            source=choice.slot;swapHotbar=p.getInventory().getSelectedSlot();
            original=p.getInventory().getItem(swapHotbar).copy();
            c.gameMode.handleContainerInput(p.inventoryMenu.containerId,source,swapHotbar,ContainerInput.SWAP,p);
            attempted=false;wait=1;state="Подготовка: "+name(choice.item);return true;
        }
        if(aim.lengthSqr()>reach*reach)return false;
        // Verify a clear top-face hit before using the item. Rotation is the actual camera rotation.
        BlockHitResult visible=w.clip(new ClipContext(eye,point.add(0,-.005,0),
            ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
        if(visible.getType()!=HitResult.Type.BLOCK || !visible.getBlockPos().equals(support) || visible.getDirection()!=Direction.UP)
            return false;
        p.setYRot((float)Math.toDegrees(Math.atan2(-aim.x,aim.z)));
        p.setXRot((float)-Math.toDegrees(Math.atan2(aim.y,Math.hypot(aim.x,aim.z))));
        if(choice.hand==InteractionHand.MAIN_HAND && choice.slot!=p.getInventory().getSelectedSlot()){
            previous=p.getInventory().getSelectedSlot();used=choice.slot;
            p.getInventory().setSelectedSlot(used);
        }
        InteractionResult result=choice.item==Items.WATER_BUCKET
            ?c.gameMode.useItem(p,choice.hand)
            :c.gameMode.useItemOn(p,choice.hand,visible);
        attempted=true;wait=2;
        if(result.consumesAction()){
            p.swing(choice.hand,net.minecraft.world.item.component.SwingAnimation.DEFAULT,false);placed=at;lastItem=choice.item;state="Использован предмет: "+name(choice.item);
        }else {rejected.add(choice.item);state="Размещение отклонено";}
        return true;
    }
}
