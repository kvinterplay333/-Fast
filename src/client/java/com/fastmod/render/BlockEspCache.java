package com.fastmod.render;
import com.fastmod.ModConfig;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

public final class BlockEspCache {
    private static final Set<Block> wanted=new HashSet<>();
    private static final ArrayList<BlockPos> building=new ArrayList<>();
    private static List<BlockPos> visible=List.of();
    private static BlockPos center;
    private static Object world;
    private static int cursor,radius;
    private static Set<net.minecraft.resources.Identifier> last=Set.of();
    public static List<BlockPos> positions(){return visible;}
    public static void reset(){world=null;center=null;cursor=0;building.clear();visible=List.of();last=Set.of();wanted.clear();}
    public static void tick(Minecraft mc){
        if(!ModConfig.blockEspEnabled || mc.level==null || mc.player==null || ModConfig.espBlocks.isEmpty()){reset();return;}
        int r=Math.clamp(ModConfig.blockEspRadius,4,32);
        BlockPos p=mc.player.blockPosition();
        if(world!=mc.level || center==null || radius!=r || !last.equals(ModConfig.espBlocks)
            || Math.abs(p.getX()-center.getX())>4 || Math.abs(p.getY()-center.getY())>4 || Math.abs(p.getZ()-center.getZ())>4){
            reset();world=mc.level;center=p;radius=r;last=Set.copyOf(ModConfig.espBlocks);
            for(var id:last) wanted.add(BuiltInRegistries.BLOCK.getValue(id));
        }
        int side=2*radius+1,total=side*side*side;
        BlockPos.MutableBlockPos m=new BlockPos.MutableBlockPos();
        for(int count=0;count<4096 && cursor<total;count++,cursor++){
            int x=center.getX()+cursor%side-radius;
            int z=center.getZ()+(cursor/side)%side-radius;
            int y=center.getY()+cursor/(side*side)-radius;
            if(!mc.level.hasChunk(x>>4,z>>4)) continue;
            m.set(x,y,z);
            if(building.size()<1024 && wanted.contains(mc.level.getBlockState(m).getBlock())) building.add(m.immutable());
        }
        if(cursor>=total){visible=List.copyOf(building);building.clear();cursor=0;}
    }
}
