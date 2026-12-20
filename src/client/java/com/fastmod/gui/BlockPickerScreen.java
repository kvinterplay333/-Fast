package com.fastmod.gui;

import com.fastmod.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.util.*;

public final class BlockPickerScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget search;
    private final List<ButtonWidget> rows=new ArrayList<>();
    private List<Identifier> all=List.of(), filtered=List.of();
    private int page, count;
    private ButtonWidget previousButton, nextButton;
    private String query = "";
    public BlockPickerScreen(Screen parent){super(Text.literal("BlockESP - select blocks"));this.parent=parent;}
    @Override protected void init(){
        rows.clear();
        all=Registries.BLOCK.getIds().stream().sorted(Comparator.comparing(Identifier::toString)).toList();
        int w=Math.min(340,width-24),x=(width-w)/2;
        search=new TextFieldWidget(textRenderer,x,26,w,20,Text.literal("Search block ID"));
        search.setMaxLength(100);
        addDrawableChild(search);
        count=Math.max(1,(height-92)/22);
        for(int i=0;i<count;i++){
            final int slot=i;
            rows.add(addDrawableChild(ButtonWidget.builder(Text.empty(),b->{
                int n=page*count+slot;
                if(n<filtered.size()){
                    Identifier id=filtered.get(n);
                    if(!ModConfig.espBlocks.add(id))ModConfig.espBlocks.remove(id);
                    refreshRows();
                }
            }).dimensions(x,50+i*22,w,20).build()));
        }
        int b=(w-8)/4;
        previousButton=addDrawableChild(ButtonWidget.builder(Text.literal("<"),q->{page=Math.max(0,page-1);refreshRows();}).dimensions(x,height-28,b,20).build());
        nextButton=addDrawableChild(ButtonWidget.builder(Text.literal(">"),q->{page=Math.min(Math.max(0,(filtered.size()-1)/count),page+1);refreshRows();}).dimensions(x+b+2,height-28,b,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Clear"),q->{ModConfig.espBlocks.clear();refreshRows();}).dimensions(x+2*(b+2),height-28,b,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"),q->close()).dimensions(x+3*(b+2),height-28,b,20).build());
        search.setText(query);
        search.setChangedListener(q->{query=q;page=0;filter(q);});
        filter(query);
    }
    private void filter(String q){
        String needle=q.toLowerCase(Locale.ROOT).trim();
        filtered=all.stream().filter(id->id.toString().contains(needle)||Registries.BLOCK.get(id).getName().getString().toLowerCase(Locale.ROOT).contains(needle)).toList();
        page=Math.clamp(page,0,Math.max(0,(filtered.size()-1)/count));
        refreshRows();
    }
    private void refreshRows(){
        if(previousButton!=null) previousButton.active=page>0;
        if(nextButton!=null) nextButton.active=(page+1)*count<filtered.size();
        for(int i=0;i<rows.size();i++){
            int n=page*count+i;ButtonWidget b=rows.get(i);
            b.visible=n<filtered.size();b.active=b.visible;
            if(b.visible){Identifier id=filtered.get(n);b.setMessage(Text.literal((ModConfig.espBlocks.contains(id)?"[+] ":"[ ] ")+id));}
        }
    }
    @Override public void render(DrawContext ctx,int mx,int my,float delta){
        ctx.fill(0,0,width,height,0xe51c1924);
        ctx.drawCenteredTextWithShadow(textRenderer,title,width/2,10,0xfff4effb);
        super.render(ctx,mx,my,delta);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("Selected: "+ModConfig.espBlocks.size()+" | "+(page+1)+"/"+Math.max(1,(filtered.size()+count-1)/count)),width/2,height-40,0xffa879f3);
    }
    @Override public void close(){if(client!=null)client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
}
