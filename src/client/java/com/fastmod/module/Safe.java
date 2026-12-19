package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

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
    private record Choice(Item item,int slot,Hand hand){}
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
    private static Choice choose(MinecraftClient c,boolean allowInventory,boolean allowSolid){
        var p=c.player;var inv=p.getInventory();
        for(Item item:new Item[]{Items.WATER_BUCKET,Items.SLIME_BLOCK,Items.HONEY_BLOCK,Items.HAY_BLOCK}){
            if(rejected.contains(item) || !allowSolid && item!=Items.WATER_BUCKET)continue;
            if(item==Items.WATER_BUCKET && c.world.getRegistryKey()==World.NETHER)continue;
            if(item==Items.SLIME_BLOCK && (p.isSneaking()||c.options.sneakKey.isPressed()))continue;
            if(p.getOffHandStack().isOf(item))return new Choice(item,-1,Hand.OFF_HAND);
            int selected=inv.getSelectedSlot();
            if(inv.getStack(selected).isOf(item))return new Choice(item,selected,Hand.MAIN_HAND);
            for(int i=0;i<9;i++)if(inv.getStack(i).isOf(item))return new Choice(item,i,Hand.MAIN_HAND);
            if(allowInventory && source<0 && p.currentScreenHandler==p.playerScreenHandler)
                for(int i=9;i<36;i++)if(inv.getStack(i).isOf(item))return new Choice(item,i,Hand.MAIN_HAND);
        }
        return null;
    }
    private static void restore(MinecraftClient c){
        var p=c.player;var inv=p.getInventory();
        if(previous>=0 && inv.getSelectedSlot()==used)inv.setSelectedSlot(previous);
        previous=used=-1;
        if(source>=0 && c.currentScreen==null && p.currentScreenHandler==p.playerScreenHandler){
            // The original hotbar stack must still be in the source slot.
            if(ItemStack.areEqual(inv.getStack(source),original))
                c.interactionManager.clickSlot(p.playerScreenHandler.syncId,source,swapHotbar,SlotActionType.SWAP,p);
            source=swapHotbar=-1;original=ItemStack.EMPTY;
        }
    }
    private static BlockHitResult ground(MinecraftClient c,double x,double z,double depth){
        var p=c.player;var w=c.world;
        var start=new Vec3d(x,p.getY()+.01,z);
        var b=BlockPos.ofFloored(start);
        if(!w.isChunkLoaded(b.getX()>>4,b.getZ()>>4))return null;
        BlockHitResult hit=w.raycast(new RaycastContext(start,start.add(0,-depth,0),
            RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.ANY,p));
        return hit.getType()==HitResult.Type.BLOCK && hit.getSide()==Direction.UP?hit:null;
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
    private static BlockHitResult landing(MinecraftClient c){
        var p=c.player;var v=p.getVelocity();
        // Begin at the next-step column, then refine for the projected landing time.
        BlockHitResult hit=ground(c,p.getX()+v.x,p.getZ()+v.z,16);
        if(hit==null)hit=ground(c,p.getX(),p.getZ(),16);
        for(int i=0;hit!=null && i<3;i++){
            int ticks=ticksToFall(Math.max(0,p.getY()-hit.getPos().y-1),v.y);
            double t=Math.min(8,ticks);
            BlockHitResult next=ground(c,p.getX()+v.x*t,p.getZ()+v.z*t,16);
            if(next==null)return null;
            if(next.getBlockPos().equals(hit.getBlockPos()))return next;
            hit=next;
        }
        return hit;
    }
    public static boolean tick(MinecraftClient c){
        var p=c.player;var w=c.world;
        if(p==null||w==null||c.interactionManager==null){reset();return false;}
        if(player!=p||world!=w){reset();player=p;world=w;}
        if(!p.isAlive()){reset();return false;}
        if(wait>0)wait--;
        if(previous>=0||source>=0 && (attempted||!ModConfig.safeEnabled||p.isOnGround()||c.currentScreen!=null))restore(c);
        if(!ModConfig.safeEnabled || c.currentScreen!=null || !p.isAlive() || p.isSpectator()
                || p.getAbilities().creativeMode || p.getAbilities().flying || p.hasVehicle()
                || p.isGliding() || p.isClimbing() || p.isTouchingWater() || p.isOnGround()){
            if(!attempted)state="Ожидание падения";
            if(source>=0 && c.currentScreen==null)restore(c);
            if(p.isOnGround()||p.isTouchingWater()){attempted=false;placed=null;rejected.clear();}
            return false;
        }
        var velocity=p.getVelocity();
        if(velocity.y>=-.15){
            if(source>=0)restore(c);
            attempted=false;placed=null;rejected.clear();
            return false;
        }
        if(wait>0)return attempted;
        BlockHitResult ground=landing(c);
        if(ground==null){state="Нет доступной поверхности";return false;}
        var support=ground.getBlockPos();
        double distance=p.getY()-ground.getPos().y;
        if(p.fallDistance+distance<3.6){state="Безопасное падение";return false;}
        if(w.getFluidState(support).isIn(net.minecraft.registry.tag.FluidTags.WATER) || (w.getBlockState(support).isOf(Blocks.SLIME_BLOCK)&&!p.isSneaking())){
            state="Уже мягкая поверхность";return false;
        }
        BlockPos at=support.up();
        if(support.equals(placed))return true;
        if(at.equals(placed)){
            if(!w.getBlockState(at).isAir() || !w.getFluidState(at).isEmpty())return true;
            if(lastItem!=null)rejected.add(lastItem);
            placed=null;state="Предмет не разместился";
        }
        if(!w.getBlockState(support).isSideSolidFullSquare(w,support,Direction.UP)
                || !w.getFluidState(support).isEmpty() || !w.getBlockState(at).isAir() || !w.getFluidState(at).isEmpty()){
            state="Поверхность занята";return false;
        }
        boolean solidFits=p.getY()>=support.getY()+2.03 && !w.getBlockState(support).hasBlockEntity();
        Choice choice=choose(c,distance>=1.6,solidFits);
        if(choice==null){state="Нет подходящих предметов";return false;}
        var point=ground.getPos();
        var eye=p.getEyePos();
        var aim=point.subtract(eye);
        double reach=p.getBlockInteractionRange();
        if(choice.slot>=9){
            // Prepare from the main inventory in advance (one standard hotbar swap).
            source=choice.slot;swapHotbar=p.getInventory().getSelectedSlot();
            original=p.getInventory().getStack(swapHotbar).copy();
            c.interactionManager.clickSlot(p.playerScreenHandler.syncId,source,swapHotbar,SlotActionType.SWAP,p);
            attempted=false;wait=1;state="Подготовка: "+name(choice.item);return true;
        }
        if(aim.lengthSquared()>reach*reach)return false;
        // Verify a clear top-face hit before using the item. Rotation is the actual camera rotation.
        BlockHitResult visible=w.raycast(new RaycastContext(eye,point.add(0,-.005,0),
            RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.NONE,p));
        if(visible.getType()!=HitResult.Type.BLOCK || !visible.getBlockPos().equals(support) || visible.getSide()!=Direction.UP)
            return false;
        p.setYaw((float)Math.toDegrees(Math.atan2(-aim.x,aim.z)));
        p.setPitch((float)-Math.toDegrees(Math.atan2(aim.y,Math.hypot(aim.x,aim.z))));
        if(choice.hand==Hand.MAIN_HAND && choice.slot!=p.getInventory().getSelectedSlot()){
            previous=p.getInventory().getSelectedSlot();used=choice.slot;
            p.getInventory().setSelectedSlot(used);
        }
        ActionResult result=choice.item==Items.WATER_BUCKET
            ?c.interactionManager.interactItem(p,choice.hand)
            :c.interactionManager.interactBlock(p,choice.hand,visible);
        attempted=true;wait=2;
        if(result.isAccepted()){
            p.swingHand(choice.hand);placed=at;lastItem=choice.item;state="Использован предмет: "+name(choice.item);
        }else {rejected.add(choice.item);state="Размещение отклонено";}
        return true;
    }
}
