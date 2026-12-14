package com.fastmod.render;
import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.Registries;
import net.minecraft.block.Block;
import java.util.*;

public final class BlockEspCache {
    private static final Set<Block> wanted=new HashSet<>();
    private static final ArrayList<BlockPos> building=new ArrayList<>();
    private static List<BlockPos> visible=List.of();
    private static BlockPos center;
    private static Object world;
    private static int cursor,radius;
    private static Set<net.minecraft.util.Identifier> last=Set.of();
    public static List<BlockPos> positions(){return visible;}
    public static void reset(){world=null;center=null;cursor=0;building.clear();visible=List.of();last=Set.of();wanted.clear();}
    public static void tick(MinecraftClient mc){
        if(!ModConfig.blockEspEnabled || mc.world==null || mc.player==null || ModConfig.espBlocks.isEmpty()){reset();return;}
        int r=Math.clamp(ModConfig.blockEspRadius,4,32);
        BlockPos p=mc.player.getBlockPos();
        if(world!=mc.world || center==null || radius!=r || !last.equals(ModConfig.espBlocks)
            || Math.abs(p.getX()-center.getX())>4 || Math.abs(p.getY()-center.getY())>4 || Math.abs(p.getZ()-center.getZ())>4){
            reset();world=mc.world;center=p;radius=r;last=Set.copyOf(ModConfig.espBlocks);
            for(var id:last) wanted.add(Registries.BLOCK.get(id));
        }
        int side=2*radius+1,total=side*side*side;
        BlockPos.Mutable m=new BlockPos.Mutable();
        for(int count=0;count<4096 && cursor<total;count++,cursor++){
            int x=center.getX()+cursor%side-radius;
            int z=center.getZ()+(cursor/side)%side-radius;
            int y=center.getY()+cursor/(side*side)-radius;
            if(!mc.world.isChunkLoaded(x>>4,z>>4)) continue;
            m.set(x,y,z);
            if(building.size()<1024 && wanted.contains(mc.world.getBlockState(m).getBlock())) building.add(m.toImmutable());
        }
        if(cursor>=total){visible=List.copyOf(building);building.clear();cursor=0;}
    }
}
