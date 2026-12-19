package com.fastmod.render;

import java.util.EnumSet;
import java.util.Properties;

/** Style and budgets only. No world, player, or session-only settings enter a profile. */
public final class WorldStyle {
    private WorldStyle() {}

    public enum Effect {
        WORLD("World Visuals", "Эффекты мира", 0),
        FOG("Dynamic Fog", "Цвет тумана", 0),
        AURORA("Aurora", "Сияние", 0),
        METEORS("Starfall", "Звездопад", 0),
        FIREFLIES("Fireflies", "Светлячки", 1),
        MIST("Ground Mist", "Дымка", 1),
        RIPPLES("Ripples", "Круги на воде", 1),
        STEPS("Footprints", "Следы", 1),
        WINGS("Slipstream", "Элитры", 2),
        LAND("Landing", "Приземление", 2),
        OUTLINE("Block Overlay", "Контур блока", 2),
        BLOOM("Bloom", "Bloom", 0),
        SKY("Ambience", "Небо", 0),
        MOTES("Particles", "Частицы", 1),
        TRAIL("Trails", "Шлейф", 2),
        WIND("Wind Ribbons", "Ленты ветра", 1),
        SPRINT("Sprint Sparks", "Искры движения", 2),
        HORIZON("Horizon Glow", "Свечение горизонта", 0);

        public final String key, label;
        public final int tab;
        Effect(String key,String label,int tab){this.key=key;this.label=label;this.tab=tab;}
        public static Effect find(String name){
            for(Effect e:ALL)if(e.key.equals(name))return e;
            return null;
        }
    }
    public static final Effect[] ALL=Effect.values();
    // The existing names "Ambience", "Particles" and "Trails" retain their IDs.
    public static String[] withBindings(String[] base){
        var names=new java.util.ArrayList<>(java.util.List.of(base));
        for(Effect e:ALL)if(!names.contains(e.key))names.add(e.key);
        return names.toArray(String[]::new);
    }

    public enum Flake { SPARK, PETAL, SNOW, EMBER, LEAF, CRYSTAL, BUBBLE, STAR }
    public enum Scene {
        FAST("Fast",0x101C43,0x459AAA,0x66FFDE,0xA48AFF,Flake.SPARK,true,true,true),
        SAKURA("Sakura",0x514278,0xFFA8A5,0xFFB4DB,0xFFF2C5,Flake.PETAL,false,false,true),
        GALAXY("Galaxy",0x0C0D30,0x53367D,0xB49AFF,0x61E5FF,Flake.SPARK,true,true,false),
        WINTER("Winter",0x254A80,0xBADBEC,0xB0FAFF,0x80A9FF,Flake.SNOW,true,false,false),
        INFERNO("Inferno",0x310F2D,0xDB482C,0xFF763E,0xFFD570,Flake.EMBER,false,true,false),
        NATURE("Nature",0x244D70,0xB9CC90,0xC7FA85,0xFFDE7E,Flake.LEAF,false,false,true),
        AMETHYST("Amethyst",0x241038,0x9262B0,0xF5A5FF,0x955AFE,Flake.SPARK,true,false,true),
        OCEAN("Ocean",0x103566,0x41C7C4,0x6CEBFF,0x5EF3BC,Flake.SPARK,true,false,false),
        ECLIPSE("Eclipse",0x0B0B1C,0x70444E,0xFFE2B1,0xDE728D,Flake.EMBER,false,true,false),
        SUNSET("Sunset",0x29315E,0xF5A06F,0xFFC76E,0xFF779D,Flake.STAR,false,true,true),
        NEBULA("Nebula",0x181A45,0x9E438C,0xFCA5E8,0x6CE8FF,Flake.CRYSTAL,true,true,false),
        LAGOON("Lagoon",0x12607C,0x72C0A2,0x85FBE1,0xD6FFD5,Flake.BUBBLE,false,false,true);

        public final String title;
        public final int sky,horizon,a,b;
        public final Flake flake;
        public final boolean aurora,stars,flies;
        Scene(String title,int sky,int horizon,int a,int b,Flake flake,boolean aurora,boolean stars,boolean flies){
            this.title=title;this.sky=sky;this.horizon=horizon;this.a=a;this.b=b;
            this.flake=flake;this.aurora=aurora;this.stars=stars;this.flies=flies;
        }
    }
    public static final Scene[] SCENES=Scene.values();
    public static final String[] QUALITY={"Low","Medium","High","Ultra"};
    public static final String[] TRAILS={"Лента","Плазма","Кристаллы"};
    public static final String[] JUMPS={"Классика","Разряд","Орбита"};
    public static final String[] PATHS={"По стилю","Снегопад","Вверх","Спираль","Волна","Орбита","Метеорный дождь","Восьмёрка","Пульсар"};
    public static boolean allDimensions;
    public static int trajectory,amount,lifetime,motion,particleSize,spread;
    public static final String[] FLAKES={"По стилю","Искры","Лепестки","Снег","Угли","Листья","Кристаллы","Пузыри","Звёзды"};
    public static final EnumSet<Effect> flags=EnumSet.noneOf(Effect.class);
    public static Scene scene;
    private static int oldSky,oldHorizon,oldA,oldB;
    private static long changed;
    public static double transition(){
        double t=Math.clamp((System.nanoTime()-changed)/620_000_000.0,0.0,1.0);
        return t*t*(3-2*t);
    }
    public static int skyColor(double u){return mix(oldSky,scene.sky,u);}
    public static int horizonColor(double u){return mix(oldHorizon,scene.horizon,u);}
    public static int primary(double u){return mix(oldA,scene.a,u);}
    public static int secondary(double u){return mix(oldB,scene.b,u);}
    public static int quality,density,speed,intensity,radius,scale,length,trail,jump,flake;
    static { defaults(); }
    public static void defaults(){
        flags.clear();
        flags.addAll(EnumSet.of(Effect.WORLD,Effect.FOG,Effect.RIPPLES,Effect.WINGS,
            Effect.LAND,Effect.OUTLINE,Effect.TRAIL,Effect.MIST));
        quality=1;density=75;speed=100;intensity=72;radius=14;scale=100;length=16;
        trail=0;jump=1;
        allDimensions=true;
        trajectory=0;amount=160;lifetime=6;motion=100;particleSize=100;spread=100;
        select(Scene.FAST);
        activateScene();
    }
    public static void select(Scene s){
        if(scene!=null&&scene!=s){
            double u=transition();
            oldSky=skyColor(u);oldHorizon=horizonColor(u);
            oldA=primary(u);oldB=secondary(u);
            changed=System.nanoTime();
        }else if(scene==null){
            oldSky=s.sky;oldHorizon=s.horizon;oldA=s.a;oldB=s.b;
        }
        scene=s;
        flake=0;
    }
    private static void activateScene(){
        Scene s=scene;
        flags.addAll(EnumSet.of(Effect.WORLD,Effect.SKY,Effect.MOTES));
        set(Effect.AURORA,s.aurora);set(Effect.METEORS,s.stars);set(Effect.FIREFLIES,s.flies);
    }
    public static void applyPreset(){
        select(scene);
        activateScene();
        flags.addAll(EnumSet.of(Effect.FOG,Effect.LAND,Effect.WINGS,Effect.RIPPLES,Effect.TRAIL,Effect.OUTLINE));
        set(Effect.MIST,scene!=Scene.INFERNO&&scene!=Scene.GALAXY);
        set(Effect.STEPS,scene==Scene.WINTER||scene==Scene.NATURE);
        set(Effect.WIND,scene==Scene.LAGOON||scene==Scene.SUNSET||scene==Scene.NATURE);
        set(Effect.HORIZON,scene==Scene.SUNSET||scene==Scene.NEBULA);
        set(Effect.SPRINT,true);
        trail=switch(scene){case AMETHYST,WINTER->2;case INFERNO,GALAXY,ECLIPSE->1;default->0;};
        jump=scene.stars?1:2;
        density=scene==Scene.NATURE?90:75;
        intensity=scene==Scene.ECLIPSE?90:72;
    }
    private static void set(Effect e,boolean on){if(on)flags.add(e);else flags.remove(e);}
    public static boolean on(Effect e){return flags.contains(Effect.WORLD)&&flags.contains(e);}
    public static void toggle(Effect e){
        if(e!=Effect.WORLD && !flags.contains(Effect.WORLD)){
            flags.add(Effect.WORLD);flags.add(e);
        }else set(e,!flags.contains(e));
    }
    public static int budget(){return switch(quality){case 0->24;case 1->56;case 2->96;default->160;};}
    public static Flake kind(){return flake==0?scene.flake:Flake.values()[flake-1];}
    public static int mix(int a,int b,double t){
        int w=(int)(Math.clamp(t,0.0,1.0)*256);
        int rb=((a&0xff00ff)*(256-w)+(b&0xff00ff)*w)>>>8;
        int g=((a&0xff00)*(256-w)+(b&0xff00)*w)>>>8;
        return (rb&0xff00ff)|(g&0xff00);
    }

    public static void write(Properties p){
        p.setProperty("world.scene",scene.name());
        p.setProperty("world.allDimensions",Boolean.toString(allDimensions));
        for(Effect e:ALL)p.setProperty("world."+e.name(),Boolean.toString(flags.contains(e)));
        int[] values={quality,density,speed,intensity,radius,scale,length,trail,jump,flake,trajectory,amount,lifetime,motion,particleSize,spread};
        for(int i=0;i<values.length;i++)p.setProperty("world."+KEYS[i],Integer.toString(values[i]));
    }
    private static final String[] KEYS={"quality","density","speed","intensity","radius","scale","length","trail","jump","flake","trajectory","amount","lifetime","motion","particleSize","spread"};
    private static int number(Properties p,String name,int base,int min,int max){
        try{return Math.clamp(Integer.parseInt(p.getProperty("world."+name,"")),min,max);}
        catch(NumberFormatException ex){return base;}
    }
    public static void read(Properties p){
        defaults();
        if(!p.containsKey("world.scene")){
            // Preserve explicit on/off choices in profiles from before World Visuals.
            if(p.containsKey("Ambience")||p.containsKey("Particles")||p.containsKey("Trails")){
                flags.clear();
                flags.add(Effect.WORLD);
                for(Effect e:new Effect[]{Effect.SKY,Effect.MOTES,Effect.TRAIL})
                    set(e,Boolean.parseBoolean(p.getProperty(e.key)));
                jump=0;
            }
            return;
        }
        try{select(Scene.valueOf(p.getProperty("world.scene")));}catch(IllegalArgumentException ignored){}
        for(Effect e:ALL)set(e,Boolean.parseBoolean(p.getProperty("world."+e.name(),""+flags.contains(e))));
        quality=number(p,"quality",quality,0,3);
        density=number(p,"density",density,0,100);
        speed=number(p,"speed",speed,20,200);
        intensity=number(p,"intensity",intensity,0,100);
        radius=number(p,"radius",radius,6,28);
        scale=number(p,"scale",scale,40,180);
        length=number(p,"length",length,5,32);
        trail=number(p,"trail",trail,0,TRAILS.length-1);
        jump=number(p,"jump",jump,0,JUMPS.length-1);
        allDimensions=Boolean.parseBoolean(p.getProperty("world.allDimensions","true"));
        trajectory=number(p,"trajectory",0,0,PATHS.length-1);
        amount=number(p,"amount",amount,0,600);
        lifetime=number(p,"lifetime",6,1,20);
        motion=number(p,"motion",100,0,300);
        particleSize=number(p,"particleSize",100,25,300);
        spread=number(p,"spread",100,25,100);
        flake=number(p,"flake",flake,0,FLAKES.length-1);
    }
}
