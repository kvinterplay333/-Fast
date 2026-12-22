package com.fastmod.gui;

import com.fastmod.ModConfig;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class BlockPickerScreen extends Screen {
    private final Screen parent;
    private EditBox search;
    private final List<Button> rows=new ArrayList<>();
    private List<Identifier> all=List.of(), filtered=List.of();
    private int page, count;
    private final Map<Identifier,String> names=new HashMap<>();
    private void readNames(){
        names.clear();
        try {
            for(var pack:minecraft.getResourceManager().getResourceStack(Identifier.fromNamespaceAndPath("minecraft","lang/ru_ru.json"))){
                try(var reader=pack.openAsReader()){
                    var lang=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    for(var id:BuiltInRegistries.BLOCK.keySet()){
                        var key=BuiltInRegistries.BLOCK.getValue(id).getDescriptionId();
                        if(lang.has(key))names.put(id,lang.get(key).getAsString());
                    }
                }
            }
        } catch(Exception e){org.slf4j.LoggerFactory.getLogger("FastMod").warn("Russian block labels unavailable",e);}
        for(var id:BuiltInRegistries.BLOCK.keySet())names.putIfAbsent(id,BuiltInRegistries.BLOCK.getValue(id).getName().getString());
    }
    public BlockPickerScreen(Screen parent){super(Component.literal("BlockESP · Выбор блоков"));this.parent=parent;}
    @Override protected void init(){
        rows.clear(); readNames(); page=0;
        all=BuiltInRegistries.BLOCK.keySet().stream().sorted(Comparator.comparing((Identifier id)->names.get(id),String.CASE_INSENSITIVE_ORDER)).toList();
        int w=Math.min(340,width-24),x=(width-w)/2;
        search=new EditBox(font,x,26,w,20,Component.literal("Название или ID"));
        search.setMaxLength(100);
        addRenderableWidget(search);
        count=Math.max(1,(height-92)/22);
        for(int i=0;i<count;i++){
            final int slot=i;
            rows.add(addRenderableWidget(Button.builder(Component.empty(),b->{
                int n=page*count+slot;
                if(n<filtered.size()){
                    Identifier id=filtered.get(n);
                    if(!ModConfig.espBlocks.add(id))ModConfig.espBlocks.remove(id);
                    refreshRows();
                }
            }).bounds(x+22,50+i*22,w-22,20).build()));
        }
        int b=(w-8)/4;
        addRenderableWidget(Button.builder(Component.literal("<"),q->{page=Math.max(0,page-1);refreshRows();}).bounds(x,height-28,b,20).build());
        addRenderableWidget(Button.builder(Component.literal(">"),q->{page=Math.min(Math.max(0,(filtered.size()-1)/count),page+1);refreshRows();}).bounds(x+b+2,height-28,b,20).build());
        addRenderableWidget(Button.builder(Component.literal("Очистить"),q->{ModConfig.espBlocks.clear();refreshRows();}).bounds(x+2*(b+2),height-28,b,20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"),q->onClose()).bounds(x+3*(b+2),height-28,b,20).build());
        search.setResponder(q->{page=0;filter(q);});
        filter("");
    }
    private void filter(String q){
        String needle=q.toLowerCase(Locale.ROOT).trim();
        filtered=all.stream().filter(id->id.toString().contains(needle)||names.get(id).toLowerCase(Locale.ROOT).contains(needle)).toList();
        refreshRows();
    }
    private void refreshRows(){
        for(int i=0;i<rows.size();i++){
            int n=page*count+i;Button b=rows.get(i);
            b.visible=n<filtered.size();b.active=b.visible;
            if(b.visible){Identifier id=filtered.get(n);b.setMessage(Component.literal((ModConfig.espBlocks.contains(id)?"[+] ":"[ ] ")+font.plainSubstrByWidth(names.get(id),b.getWidth()-32)));}
        }
    }
    @Override public void extractRenderState(GuiGraphicsExtractor ctx,int mx,int my,float delta){
        ctx.fill(0,0,width,height,0xe51c1924);
        ctx.centeredText(font,title,width/2,10,0xfff4effb);
        super.extractRenderState(ctx,mx,my,delta);
        for(int i=0;i<rows.size() && page*count+i<filtered.size();i++){
            var stack=BuiltInRegistries.BLOCK.getValue(filtered.get(page*count+i)).asItem().getDefaultInstance();
            if(!stack.isEmpty())ctx.item(stack,rows.get(i).getX()-20,rows.get(i).getY()+2);
        }
        ctx.centeredText(font,Component.literal("Выбрано: "+ModConfig.espBlocks.size()+" | "+(page+1)+"/"+Math.max(1,(filtered.size()+count-1)/count)),width/2,height-40,0xffa879f3);
    }
    @Override public void onClose(){if(minecraft!=null)minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
