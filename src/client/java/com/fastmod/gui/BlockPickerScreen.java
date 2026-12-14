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
    private final Map<Identifier,String> names=new HashMap<>();
    private void readNames(){
        names.clear();
        try {
            for(var pack:client.getResourceManager().getAllResources(Identifier.of("minecraft","lang/ru_ru.json"))){
                try(var reader=pack.getReader()){
                    var lang=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                    for(var id:Registries.BLOCK.getIds()){
                        var key=Registries.BLOCK.get(id).getTranslationKey();
                        if(lang.has(key))names.put(id,lang.get(key).getAsString());
                    }
                }
            }
        } catch(Exception e){org.slf4j.LoggerFactory.getLogger("FastMod").warn("Russian block labels unavailable",e);}
        for(var id:Registries.BLOCK.getIds())names.putIfAbsent(id,Registries.BLOCK.get(id).getName().getString());
    }
    public BlockPickerScreen(Screen parent){super(Text.literal("BlockESP · Выбор блоков"));this.parent=parent;}
    @Override protected void init(){
        rows.clear(); readNames(); page=0;
        all=Registries.BLOCK.getIds().stream().sorted(Comparator.comparing((Identifier id)->names.get(id),String.CASE_INSENSITIVE_ORDER)).toList();
        int w=Math.min(340,width-24),x=(width-w)/2;
        search=new TextFieldWidget(textRenderer,x,26,w,20,Text.literal("Название или ID"));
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
            }).dimensions(x+22,50+i*22,w-22,20).build()));
        }
        int b=(w-8)/4;
        addDrawableChild(ButtonWidget.builder(Text.literal("<"),q->{page=Math.max(0,page-1);refreshRows();}).dimensions(x,height-28,b,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"),q->{page=Math.min(Math.max(0,(filtered.size()-1)/count),page+1);refreshRows();}).dimensions(x+b+2,height-28,b,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Очистить"),q->{ModConfig.espBlocks.clear();refreshRows();}).dimensions(x+2*(b+2),height-28,b,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"),q->close()).dimensions(x+3*(b+2),height-28,b,20).build());
        search.setChangedListener(q->{page=0;filter(q);});
        filter("");
    }
    private void filter(String q){
        String needle=q.toLowerCase(Locale.ROOT).trim();
        filtered=all.stream().filter(id->id.toString().contains(needle)||names.get(id).toLowerCase(Locale.ROOT).contains(needle)).toList();
        refreshRows();
    }
    private void refreshRows(){
        for(int i=0;i<rows.size();i++){
            int n=page*count+i;ButtonWidget b=rows.get(i);
            b.visible=n<filtered.size();b.active=b.visible;
            if(b.visible){Identifier id=filtered.get(n);b.setMessage(Text.literal((ModConfig.espBlocks.contains(id)?"[+] ":"[ ] ")+textRenderer.trimToWidth(names.get(id),b.getWidth()-32)));}
        }
    }
    @Override public void render(DrawContext ctx,int mx,int my,float delta){
        ctx.fill(0,0,width,height,0xe51c1924);
        ctx.drawCenteredTextWithShadow(textRenderer,title,width/2,10,0xfff4effb);
        super.render(ctx,mx,my,delta);
        for(int i=0;i<rows.size() && page*count+i<filtered.size();i++){
            var stack=Registries.BLOCK.get(filtered.get(page*count+i)).asItem().getDefaultStack();
            if(!stack.isEmpty())ctx.drawItem(stack,rows.get(i).getX()-20,rows.get(i).getY()+2);
        }
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("Выбрано: "+ModConfig.espBlocks.size()+" | "+(page+1)+"/"+Math.max(1,(filtered.size()+count-1)/count)),width/2,height-40,0xffa879f3);
    }
    @Override public void close(){if(client!=null)client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
}
