package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.GameMode;
import java.util.*;
import java.util.regex.Pattern;

public final class StaffList {
    private static final Pattern ADMIN=Pattern.compile("(?iu)(?<![\\p{L}\\d_])(admin(?:istrator)?|админ(?:истратор)?|owner|владелец)(?![\\p{L}\\d_])");
    private static final Pattern MOD=Pattern.compile("(?iu)(?<![\\p{L}\\d_])(mod(?:er(?:ator)?)?|модер(?:атор)?)(?![\\p{L}\\d_])");
    public record Row(String name,String role,boolean spectator,boolean unlisted,int distance,String vanish) {
        public String status(){
            String near=distance<0?"дист. ?":(distance<=32?"рядом ":"далеко ")+distance+" м";
            return near+" · "+(spectator?"GM3 ":"")+(unlisted?"−TAB ":"")+"V:"+vanish;
        }
    }
    private static List<Row> rows=List.of();
    private static int delay;
    public static List<Row> rows(){return rows;}
    public static void reset(){rows=List.of();delay=0;}
    public static void tick(MinecraftClient client){
        var handler=client.getNetworkHandler();
        if(!ModConfig.staffListEnabled || handler==null || client.world==null || client.player==null){reset();return;}
        if(delay-- > 0)return;
        delay=9;
        var listed=new HashSet<>(handler.getListedPlayerListEntries());
        ArrayList<Row> result=new ArrayList<>();
        for(var entry:handler.getPlayerList()){
            var profile=entry.getProfile();
            if(profile.id().equals(client.player.getUuid()))continue;
            boolean gm3=entry.getGameMode()==GameMode.SPECTATOR;
            boolean unlisted=!listed.contains(entry);
            var team=entry.getScoreboardTeam();
            String tag=team==null?"":team.getPrefix().getString()+" "+team.getSuffix().getString();
            if(entry.getDisplayName()!=null)tag+=" "+entry.getDisplayName().getString().replace(profile.name()," ");
            tag=tag.replaceAll("§.","").toLowerCase(Locale.ROOT);
            String role=ADMIN.matcher(tag).find()?"Админ":MOD.matcher(tag).find()?"Модер":"?";
            if(role.equals("?")&&!gm3&&!unlisted)continue;
            var player=client.world.getPlayerByUuid(profile.id());
            int distance=player==null?-1:(int)Math.ceil(client.player.distanceTo(player));
            String v=tag.contains("[vanish: off]")?"нет":tag.contains("[vanish: on]")||tag.contains("[vanished]")?"да":"?";
            result.add(new Row(profile.name(),role,gm3,unlisted,distance,v));
        }
        result.sort(Comparator.comparingInt((Row r)->r.distance()<0?Integer.MAX_VALUE:r.distance()).thenComparing(Row::name));
        rows=List.copyOf(result);
    }
}
