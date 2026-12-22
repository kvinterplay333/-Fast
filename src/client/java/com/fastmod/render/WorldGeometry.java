package com.fastmod.render;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/** Snapshot geometry during extraction; submit immutable camera-relative vertices to the renderer. */
final class WorldGeometry {
    private record Vertex(Vec3 pos,int color,Vec3 normal,float width) {}
    private final List<Vertex> quads=new ArrayList<>(), lines=new ArrayList<>();
    void quad(Vec3 position,int color) { quads.add(new Vertex(position,color,null,0)); }
    void line(Vec3 position,int color,Vec3 normal,float width) { lines.add(new Vertex(position,color,normal,width)); }
    void submit(LevelRenderContext ctx) {
        if(!quads.isEmpty()) {
            var vertices=List.copyOf(quads);
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.debugQuads(),(pose,out)->{
                for(var v:vertices) out.addVertex(pose,(float)v.pos.x,(float)v.pos.y,(float)v.pos.z).setColor(v.color);
            });
        }
        if(!lines.isEmpty()) {
            var vertices=List.copyOf(lines);
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.linesTranslucent(),(pose,out)->{
                for(var v:vertices) out.addVertex(pose,(float)v.pos.x,(float)v.pos.y,(float)v.pos.z).setColor(v.color)
                    .setNormal(pose,(float)v.normal.x,(float)v.normal.y,(float)v.normal.z).setLineWidth(v.width);
            });
        }
    }
}
