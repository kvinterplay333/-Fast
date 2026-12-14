package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.GameMode;
import java.util.*;

public final class StaffList {
    public record Row(String name,boolean spectator,boolean unlisted) {
        public String status(){return spectator?(unlisted?"GM3 / Unlisted":"GM3"):"Unlisted";}
    }
    private static List<Row> rows=List.of();
    public static List<Row> rows(){return rows;}
    public static void reset(){rows=List.of();}
    public static void tick(MinecraftClient client){
        var handler=client.getNetworkHandler();
        if(!ModConfig.staffListEnabled || handler==null || client.world==null || client.player==null){reset();return;}
        var listed=new HashSet<>(handler.getListedPlayerListEntries());
        ArrayList<Row> result=new ArrayList<>();
        for(var entry:handler.getPlayerList()){
            var profile=entry.getProfile();
            if(profile.id().equals(client.player.getUuid()))continue;
            boolean gm3=entry.getGameMode()==GameMode.SPECTATOR;
            boolean unlisted=!listed.contains(entry);
            if(gm3||unlisted)result.add(new Row(profile.name(),gm3,unlisted));
        }
        result.sort(Comparator.comparing(Row::spectator).reversed().thenComparing(Row::name,String.CASE_INSENSITIVE_ORDER));
        rows=List.copyOf(result);
    }
}
