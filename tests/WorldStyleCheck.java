import com.fastmod.render.WorldStyle;
import static com.fastmod.render.WorldStyle.*;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Properties;

/** Standalone Java 21 checks. Run with assertions enabled, see docs/world-visuals.md. */
public class WorldStyleCheck {
    public static void main(String[] args) {
        if(!WorldStyleCheck.class.desiredAssertionStatus())throw new IllegalStateException("Use java -ea");
        String[] old={"Trails","Particles","Ambience","Unrelated"};
        String[] names=withBindings(old);
        assert Arrays.equals(Arrays.copyOf(names,old.length),old);
        assert new HashSet<>(Arrays.asList(names)).size()==names.length;
        for(var effect:ALL)assert Arrays.asList(names).contains(effect.key);
        for(var scene:SCENES)for(int level=0;level<QUALITY.length;level++){
            defaults();
            select(scene);
            applyPreset();
            quality=level;
            flags.add(Effect.BLOOM);
            speed=135;
            amount=level*60; lifetime=1+level*6; motion=260; particleSize=185;
            trajectory=scene.ordinal()%PATHS.length; allDimensions=level%2==0;
            var saved=new Properties();
            write(saved);
            assert saved.stringPropertyNames().stream().allMatch(k->k.startsWith("world."));
            defaults();
            read(saved);
            assert WorldStyle.scene==scene&&quality==level&&speed==135&&on(Effect.BLOOM);
            var copy=new Properties();
            write(copy);
            assert saved.equals(copy);
            var before=flags.clone();
            toggle(Effect.WORLD);
            for(var e:ALL)assert !on(e);
            toggle(Effect.WORLD);
            assert flags.equals(before);
        }
        Properties legacy=new Properties();
        legacy.setProperty("Trails","true");
        legacy.setProperty("Ambience","false");
        read(legacy);
        assert on(Effect.TRAIL)&&!on(Effect.SKY)&&!on(Effect.BLOOM)&&!on(Effect.AURORA);
        var damaged=new Properties();
        damaged.setProperty("world.scene","obsolete");
        damaged.setProperty("world.speed","nan");
        damaged.setProperty("world.density","9999");
        damaged.setProperty("world.quality","-4");
        damaged.setProperty("world.flake","99");
        damaged.setProperty("world.lifetime","0");
        damaged.setProperty("world.amount","9000");
        damaged.setProperty("world.trajectory","99");
        read(damaged);
        assert lifetime==1 && amount==200 && trajectory==PATHS.length-1;
        assert scene==Scene.FAST&&speed==100&&density==100&&quality==0&&kind()==Flake.LEAF;
        assert mix(0xFFFFFF,0x000000,0)==0xFFFFFF;
        assert mix(0xFFFFFF,0x000000,1)==0;
        assert mix(0xFF00FF,0x00FF00,.5)==0x7F7F7F;
        System.out.println("WorldStyle checks passed");
    }
}
