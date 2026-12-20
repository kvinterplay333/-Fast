package com.fastmod.gui;

import com.fastmod.render.WorldStyle;

import com.fastmod.ModConfig;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.*;

final class ModuleSearch extends Screen {
    private final FastModScreen parent;
    private final boolean expanded;
    private final List<ButtonWidget> results=new ArrayList<>();
    private final List<Integer> ids=new ArrayList<>();
    private int page;
    private static final int[] SECTION={0,0,2,2,2,6,1,1,1,1,1,1,0,2,0,9,9,9,11};
    ModuleSearch(FastModScreen parent,boolean expanded){
        super(Text.literal("Поиск модуля"));this.parent=parent;this.expanded=expanded;
    }
    @Override protected void init(){
        results.clear();
        int x=width/2-110;
        var field=addDrawableChild(new TextFieldWidget(textRenderer,x,16,220,20,title));
        field.setPlaceholder(Text.literal("Поиск модуля…"));
        setInitialFocus(field);
        for(int i=0;i<Math.max(1,(height-84)/22);i++){
            int slot=i;
            results.add(addDrawableChild(ButtonWidget.builder(Text.empty(),b->{
                int id=ids.get(slot+page*results.size());
                int combat=CombatMenuOptions.find(ModConfig.BIND_NAMES[id]);
                if(expanded&&combat>=0){parent.jumpCombat(combat);close();return;}
                var effect=WorldStyle.Effect.find(ModConfig.BIND_NAMES[id]);
                if(effect!=null)parent.jump(12,effect.tab);
                else if(ModConfig.BIND_NAMES[id].equals("Safe"))parent.jump(13,0);
                else parent.jump(id==28||ModConfig.BIND_NAMES[id].equals("TrollingStaff")?11:id<SECTION.length?SECTION[id]:3,id==10||id==11?1:0);
                close();
            }).dimensions(x,42+i*22,220,20).build()));
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("<"),b->{if(page>0)page--;refresh();}).dimensions(x,height-32,40,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"),b->close()).dimensions(x+44,height-32,132,20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"),b->{if((page+1)*results.size()<ids.size())page++;refresh();}).dimensions(x+180,height-32,40,20).build());
        field.setChangedListener(this::filter);filter("");
    }
    private void filter(String query){
        ids.clear();page=0;
        for(int i=0;i<ModConfig.BIND_NAMES.length;i++){
            if(!expanded && !Studio.persistent(i))continue;
            var effect=WorldStyle.Effect.find(ModConfig.BIND_NAMES[i]);
            String name=ModConfig.BIND_NAMES[i]+(effect==null?"":" "+effect.label);
            if(name.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))ids.add(i);
        }
        refresh();
    }
    private void refresh(){
        for(int i=0;i<results.size();i++){
            var b=results.get(i);int at=page*results.size()+i;
            b.visible=b.active=at<ids.size();
            if(b.visible)b.setMessage(Text.literal(ModConfig.BIND_NAMES[ids.get(at)]));
        }
    }
    @Override public void close(){client.setScreen(parent);}
    @Override public boolean shouldPause(){return false;}
}

