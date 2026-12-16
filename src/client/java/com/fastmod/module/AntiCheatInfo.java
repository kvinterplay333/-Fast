package com.fastmod.module;

import java.util.ArrayList;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;

/** Labels advertised by the server, not a verification of installed plugins. */
public final class AntiCheatInfo {
    private AntiCheatInfo() {}
    private record Label(String name,Pattern pattern) {
        Label(String name,String aliases){
            this(name,Pattern.compile("(?iu)(?<![\\p{L}\\d_])(?:"+aliases+")(?![\\p{L}\\d_])"));
        }
    }
    private static final Label[] KNOWN={
        new Label("GrimAC","grim[ -]?ac|grim anticheat|(?:античит|anticheat)[: ]+grim"),
        new Label("Shard","shard[ -]?ac|shard anticheat|(?:античит|anticheat)[: ]+shard"),
        new Label("Matrix","matrix(?:[ -]?ac| anticheat)|(?:античит|anticheat)[: ]+matrix"),
        new Label("Vulcan","vulcan(?:[ -]?ac| anticheat)|(?:античит|anticheat)[: ]+vulcan"),
        new Label("Spartan","spartan(?:[ -]?ac| anticheat)|(?:античит|anticheat)[: ]+spartan"),
        new Label("NoCheatPlus","nocheatplus"),
        new Label("AntiGamingChair","antigamingchair"),
        new Label("Watchdog","watchdog cheat detection|watchdog anticheat"),
        new Label("Intave","intave"),
        new Label("Verus","verus(?:[ -]?ac| anticheat)|(?:античит|anticheat)[: ]+verus"),
        new Label("Polar","polar(?:[ -]?ac| anticheat)|(?:античит|anticheat)[: ]+polar"),
        new Label("Karhu","karhu(?:[ -]?ac| anticheat)|(?:античит|anticheat)[: ]+karhu"),
        new Label("AAC","advanced anti cheat|advancedanticheat")
    };
    public record Result(String names,String source){}
    private static final Pattern COLORS=Pattern.compile("§.");
    static String names(String message){
        if(message==null || message.isBlank())return "";
        String clean=COLORS.matcher(message).replaceAll("");
        var hits=new ArrayList<String>();
        for(Label label:KNOWN)if(label.pattern.matcher(clean).find())hits.add(label.name);
        return String.join(", ",hits);
    }

    public static Result read(MinecraftClient client){
        var handler=client.getNetworkHandler();
        if(handler==null)return new Result("Нет соединения","");
        if(client.isInSingleplayer())return new Result("Одиночный мир","");
        var info=client.getCurrentServerEntry();
        String brand=names(handler.getBrand());
        String motd=info==null || info.label==null?"":names(info.label.getString());
        if(brand.isEmpty() && motd.isEmpty())return new Result("Неизвестно","Сервер не указал название");
        String source=brand.isEmpty()?"Описание сервера":motd.isEmpty()?"Бренд сервера":"Бренд и описание";
        var found=new java.util.LinkedHashSet<String>();
        if(!brand.isEmpty())found.addAll(java.util.List.of(brand.split(", ")));
        if(!motd.isEmpty())found.addAll(java.util.List.of(motd.split(", ")));
        return new Result(String.join(", ",found),source);
    }
}
