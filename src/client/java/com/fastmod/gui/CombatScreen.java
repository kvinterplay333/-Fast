package com.fastmod.gui;

import com.fastmod.ModConfig;
import com.fastmod.module.CombatExtras;
import com.fastmod.module.CombatExtras.Module;
import com.fastmod.render.HudStyle;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Fast's own combat module browser: left click toggles, right click opens settings. */
public final class CombatScreen extends Screen {
    private record Entry(String name, int bind, BooleanSupplier enabled, Runnable toggle, Module extra) {}
    private record Row(int x, int y, int w, int h, Entry entry) {
        boolean contains(double mx, double my) { return mx >= x && mx < x+w && my >= y && my < y+h; }
    }
    private interface Option { void add(int x, int y, int w); }
    private final Screen parent;
    private final List<Entry> entries = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private Entry selected;
    private int listPage, settingsPage, listCount, settingsCount, waitingBind = -1;
    private int leftX, leftW, rightX, rightW, top, panelH;

    public CombatScreen(Screen parent) {
        super(Text.literal("Fast Combat"));
        this.parent = parent;
        entries.add(new Entry("KillAura",2,()->ModConfig.killAuraEnabled,()->ModConfig.killAuraEnabled=!ModConfig.killAuraEnabled,null));
        entries.add(new Entry("AimAssist",5,()->ModConfig.aimAssistEnabled,()->ModConfig.aimAssistEnabled=!ModConfig.aimAssistEnabled,null));
        entries.add(new Entry("TriggerBot",19,()->ModConfig.triggerBotEnabled,()->ModConfig.triggerBotEnabled=!ModConfig.triggerBotEnabled,null));
        entries.add(new Entry("AutoTotem",20,()->ModConfig.autoTotemEnabled,()->ModConfig.autoTotemEnabled=!ModConfig.autoTotemEnabled,null));
        entries.add(new Entry("AutoPotion",21,()->ModConfig.autoPotionEnabled,()->ModConfig.autoPotionEnabled=!ModConfig.autoPotionEnabled,null));
        entries.add(new Entry("AutoMace",22,()->ModConfig.autoMaceEnabled,()->ModConfig.autoMaceEnabled=!ModConfig.autoMaceEnabled,null));
        entries.add(new Entry("NoFriendDamage",23,()->ModConfig.noFriendDamageEnabled,()->ModConfig.noFriendDamageEnabled=!ModConfig.noFriendDamageEnabled,null));
        for (Module m : Module.values()) entries.add(new Entry(m.label,24+m.ordinal(),()->m.enabled,()->m.enabled=!m.enabled,m));
        selected = entries.getFirst();
    }

    @Override protected void init() { rebuild(); }

    private void rebuild() {
        clearChildren();
        rows.clear();
        int total = Math.min(540, Math.max(160,width-20));
        leftW = (total-10) * 43 / 100;
        rightW = total - 10 - leftW;
        leftX = (width-total)/2;
        rightX = leftX+leftW+10;
        panelH = Math.min(306, Math.max(108,height-48));
        top = (height-panelH)/2;
        listCount = Math.max(1,(panelH-56)/23);
        settingsCount = listCount;
        int pages = Math.max(1,(entries.size()+listCount-1)/listCount);
        listPage = Math.clamp(listPage,0,pages-1);
        for (int i=0;i<listCount;i++) {
            int index = listPage*listCount+i;
            if(index>=entries.size()) break;
            Entry e = entries.get(index);
            int y = top+25+i*23;
            rows.add(new Row(leftX+6,y,leftW-12,20,e));
            ButtonWidget toggle = button(leftX+6,y,leftW-36,moduleLabel(e),()->{e.toggle.run();rebuild();});
            // Separate settings affordance also works with a left click.
            button(leftX+leftW-28,y,22,">",()->open(e));
        }
        int foot = top+panelH-25;
        ButtonWidget prev = button(leftX+6,foot,24,"<",()->{listPage--;rebuild();});
        ButtonWidget next = button(leftX+leftW-30,foot,24,">",()->{listPage++;rebuild();});
        prev.active = listPage>0; next.active=listPage<pages-1;

        List<Option> options = options(selected);
        int sp = Math.max(1,(options.size()+settingsCount-1)/settingsCount);
        settingsPage = Math.clamp(settingsPage,0,sp-1);
        for(int i=0;i<settingsCount;i++) {
            int index=settingsPage*settingsCount+i;
            if(index>=options.size()) break;
            options.get(index).add(rightX+6,top+25+i*23,rightW-12);
        }
        ButtonWidget p = button(rightX+6,foot,24,"<",()->{settingsPage--;rebuild();});
        ButtonWidget n = button(rightX+rightW-30,foot,24,">",()->{settingsPage++;rebuild();});
        p.active=settingsPage>0; n.active=settingsPage<sp-1;
        button(leftX,top+panelH+5,total,"Back to second menu",this::close);
    }

    private String moduleLabel(Entry e) {
        return (e.enabled.getAsBoolean() ? "§a" : "§7") + e.name;
    }

    private ButtonWidget button(int x,int y,int w,String label,Runnable action) {
        String text = textRenderer.trimToWidth(label,Math.max(1,w-8));
        return addDrawableChild(ButtonWidget.builder(Text.literal(text),b->action.run()).dimensions(x,y,w,20).build());
    }

    private void open(Entry e) {
        selected=e; settingsPage=0; waitingBind=-1; rebuild();
    }

    private Option toggle(String name,BooleanSupplier value,Runnable change) {
        return (x,y,w)->button(x,y,w,name+": "+(value.getAsBoolean()?"ON":"OFF"),()->{change.run();rebuild();});
    }
    private Option cycle(String name,IntSupplier get,IntConsumer set,String... labels) {
        return (x,y,w)->button(x,y,w,name+": "+labels[Math.floorMod(get.getAsInt(),labels.length)],
            ()->{set.accept((get.getAsInt()+1)%labels.length);rebuild();});
    }
    private Option slider(String name,int min,int max,IntSupplier get,IntConsumer set,String suffix) {
        return (x,y,w)->addDrawableChild(new SliderWidget(x,y,w,20,Text.empty(),(get.getAsInt()-min)/(double)(max-min)) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(Text.literal(textRenderer.trimToWidth(name+": "+(min+(int)Math.round(value*(max-min)))+suffix,w-8)));
            }
            @Override protected void applyValue() { set.accept(min+(int)Math.round(value*(max-min))); }
        });
    }
    private Option bind(Entry e) {
        return (x,y,w)->button(x,y,w,"Bind: "+(waitingBind==e.bind?"press key":keyName(ModConfig.getBind(e.bind))),
            ()->{waitingBind=e.bind;rebuild();});
    }
    private String keyName(int key) {
        return key==GLFW.GLFW_KEY_UNKNOWN?"None":InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
    }

    private List<Option> options(Entry e) {
        ArrayList<Option> o = new ArrayList<>();
        o.add(toggle("Enabled",e.enabled,e.toggle));
        o.add(bind(e));
        if(e.extra==null) {
            switch(e.bind) {
                case 2 -> {
                    o.add(slider("Range ×0.1",10,45,()->(int)Math.round(ModConfig.killAuraRange*10),v->ModConfig.killAuraRange=v/10.0,""));
                    o.add(slider("FOV",1,360,()->ModConfig.killAuraFov,v->ModConfig.killAuraFov=v,"°"));
                    o.add(cycle("Target",()->ModConfig.targetFilter.ordinal(),v->ModConfig.targetFilter=ModConfig.TargetFilter.values()[v],
                        java.util.Arrays.stream(ModConfig.TargetFilter.values()).map(Enum::name).toArray(String[]::new)));
                    o.add(cycle("PvP",()->ModConfig.pvpMode.ordinal(),v->ModConfig.pvpMode=ModConfig.PvpMode.values()[v],
                        java.util.Arrays.stream(ModConfig.PvpMode.values()).map(Enum::name).toArray(String[]::new)));
                    o.add(slider("Target hold",0,30,()->ModConfig.targetHoldSeconds,v->ModConfig.targetHoldSeconds=v,"s"));
                }
                case 5 -> {
                    o.add(slider("Range",1,6,()->ModConfig.aimRange,v->ModConfig.aimRange=v,""));
                    o.add(slider("FOV",20,360,()->ModConfig.aimFov,v->ModConfig.aimFov=v,"°"));
                    o.add(slider("Attraction strength",1,15,()->ModConfig.aimSpeed,v->ModConfig.aimSpeed=v,""));
                    o.add(toggle("Prediction",()->ModConfig.aimPrediction,()->ModConfig.aimPrediction=!ModConfig.aimPrediction));
                    o.add(toggle("Stop on target",()->ModConfig.aimStopOnTarget,()->ModConfig.aimStopOnTarget=!ModConfig.aimStopOnTarget));
                    o.add(toggle("Aim through walls",()->ModConfig.aimThroughWalls,()->ModConfig.aimThroughWalls=!ModConfig.aimThroughWalls));
                    o.add(cycle("Mode",()->ModConfig.aimMode.ordinal(),v->ModConfig.aimMode=ModConfig.AimMode.values()[v],
                        java.util.Arrays.stream(ModConfig.AimMode.values()).map(Enum::name).toArray(String[]::new)));
                    o.add(cycle("Priority",()->ModConfig.aimPriority.ordinal(),v->ModConfig.aimPriority=ModConfig.AimPriority.values()[v],"Angle","Distance","Health"));
                    o.add(toggle("Friends",()->ModConfig.aimFriends,()->ModConfig.aimFriends=!ModConfig.aimFriends));
                    o.add(toggle("Armored players",()->ModConfig.aimPlayers,()->ModConfig.aimPlayers=!ModConfig.aimPlayers));
                    o.add(toggle("Unarmored players",()->ModConfig.aimUnarmored,()->ModConfig.aimUnarmored=!ModConfig.aimUnarmored));
                    o.add(toggle("Invisible armored",()->ModConfig.aimInvisible,()->ModConfig.aimInvisible=!ModConfig.aimInvisible));
                    o.add(toggle("Invisible unarmored",()->ModConfig.aimInvisibleUnarmored,()->ModConfig.aimInvisibleUnarmored=!ModConfig.aimInvisibleUnarmored));
                    o.add(toggle("Hostile",()->ModConfig.aimHostile,()->ModConfig.aimHostile=!ModConfig.aimHostile));
                    o.add(toggle("Passive",()->ModConfig.aimPassive,()->ModConfig.aimPassive=!ModConfig.aimPassive));
                    o.add(toggle("Last hit only",()->ModConfig.aimLastHitOnly,()->ModConfig.aimLastHitOnly=!ModConfig.aimLastHitOnly));
                    o.add(slider("Target hold",1,30,()->ModConfig.aimHoldSeconds,v->ModConfig.aimHoldSeconds=v,"s"));
                }
                case 19 -> {
                    o.add(toggle("Friends",()->ModConfig.triggerFriends,()->ModConfig.triggerFriends=!ModConfig.triggerFriends));
                    o.add(toggle("Stop while eating",()->ModConfig.triggerEatBlock,()->ModConfig.triggerEatBlock=!ModConfig.triggerEatBlock));
                    o.add(toggle("Armored players",()->ModConfig.triggerPlayers,()->ModConfig.triggerPlayers=!ModConfig.triggerPlayers));
                    o.add(toggle("Unarmored players",()->ModConfig.triggerUnarmored,()->ModConfig.triggerUnarmored=!ModConfig.triggerUnarmored));
                    o.add(toggle("Invisible armored",()->ModConfig.triggerInvisible,()->ModConfig.triggerInvisible=!ModConfig.triggerInvisible));
                    o.add(toggle("Invisible unarmored",()->ModConfig.triggerInvisibleUnarmored,()->ModConfig.triggerInvisibleUnarmored=!ModConfig.triggerInvisibleUnarmored));
                    o.add(toggle("Track target",()->ModConfig.triggerTrack,()->ModConfig.triggerTrack=!ModConfig.triggerTrack));
                    o.add(toggle("Smart criticals",()->ModConfig.triggerSmartCrit,()->ModConfig.triggerSmartCrit=!ModConfig.triggerSmartCrit));
                    o.add(toggle("Release shield",()->ModConfig.triggerReleaseShield,()->ModConfig.triggerReleaseShield=!ModConfig.triggerReleaseShield));
                    o.add(toggle("Mobs",()->ModConfig.triggerMobs,()->ModConfig.triggerMobs=!ModConfig.triggerMobs));
                    o.add(toggle("Weapon only",()->ModConfig.triggerWeaponOnly,()->ModConfig.triggerWeaponOnly=!ModConfig.triggerWeaponOnly));
                    o.add(toggle("Crit only",()->ModConfig.triggerCritOnly,()->ModConfig.triggerCritOnly=!ModConfig.triggerCritOnly));
                    o.add(slider("Target delay",0,10,()->ModConfig.triggerDelayTicks,v->ModConfig.triggerDelayTicks=v,"t"));
                }
                case 20 -> {
                    o.add(slider("Health",1,20,()->ModConfig.totemHealth,v->ModConfig.totemHealth=v," HP"));
                    o.add(toggle("Hotbar only",()->ModConfig.totemHotbarOnly,()->ModConfig.totemHotbarOnly=!ModConfig.totemHotbarOnly));
                }
                case 21 -> {
                    o.add(slider("Health",1,20,()->ModConfig.potionHealth,v->ModConfig.potionHealth=v," HP"));
                    o.add(toggle("Recent attack",()->ModConfig.potionCombatOnly,()->ModConfig.potionCombatOnly=!ModConfig.potionCombatOnly));
                }
                case 22 -> o.add(slider("Minimum fall",1,10,()->ModConfig.maceMinFall,v->ModConfig.maceMinFall=v," blocks"));
                case 23 -> o.add((x,y,w)->button(x,y,w,"Clear friends ("+ModConfig.combatFriends.size()+")",()->{ModConfig.combatFriends.clear();rebuild();}));
            }
            return o;
        }
        switch(e.extra) {
            case AUTO_SWAP -> o.add(cycle("Offhand item",()->CombatExtras.swapItem,v->CombatExtras.swapItem=v,CombatExtras.SWAP_LABELS));
            case ARROW_SWAP -> o.add(cycle("Arrow type",()->CombatExtras.arrowItem,v->CombatExtras.arrowItem=v,CombatExtras.ARROW_LABELS));
            case AURA_SWAP -> {
                o.add(cycle("Switch mode",()->CombatExtras.auraSwapMode,v->CombatExtras.auraSwapMode=v,"Manual","Wheel","Automatic"));
                o.add(cycle("Select aura",()->CombatExtras.auraDestination,v->CombatExtras.auraDestination=v,CombatExtras.AURA_LABELS));
            }
            case ANTI_BOT -> {
                o.add(cycle("Detection",()->CombatExtras.listedOnly?1:0,v->CombatExtras.listedOnly=v==1,"Missing profile","Unlisted"));
                o.add(toggle("Hide suspected bots",()->CombatExtras.hideBots,()->CombatExtras.hideBots=!CombatExtras.hideBots));
            }
            case ANTI_CRYSTAL -> {
                o.add(slider("Min estimated damage",1,20,()->CombatExtras.antiDamage,v->CombatExtras.antiDamage=v," HP"));
                o.add(toggle("Adaptive threshold",()->CombatExtras.antiAdaptive,()->CombatExtras.antiAdaptive=!CombatExtras.antiAdaptive));
                o.add(toggle("Only near crystal",()->CombatExtras.antiOnlyCrystal,()->CombatExtras.antiOnlyCrystal=!CombatExtras.antiOnlyCrystal));
            }
            case ITEM_RELEASE -> o.add(slider("Release after",5,40,()->CombatExtras.itemReleaseTicks,v->CombatExtras.itemReleaseTicks=v,"t"));
            case HIT_BOX -> o.add(slider("Target margin ×.01",0,30,()->CombatExtras.hitBoxMargin,v->CombatExtras.hitBoxMargin=v,""));
            case SYNC_TPS, ELYTRA_LOCK, VELOCITY -> {}
            case CRYSTAL_OPTIMIZER, AUTO_EXPLOSION, CRYSTAL_AURA, ANCHOR_AURA -> {
                if(e.extra==Module.CRYSTAL_AURA) {
                    o.add(toggle("Place crystals",()->CombatExtras.crystalPlace,()->CombatExtras.crystalPlace=!CombatExtras.crystalPlace));
                    o.add(toggle("Break crystals",()->CombatExtras.crystalBreak,()->CombatExtras.crystalBreak=!CombatExtras.crystalBreak));
                }
                o.add(slider("Shared range",3,6,()->CombatExtras.crystalRange,v->CombatExtras.crystalRange=v,""));
                if(e.extra==Module.ANCHOR_AURA)
                    o.add(slider("Anchor min HP",5,20,()->CombatExtras.anchorMinHealth,v->CombatExtras.anchorMinHealth=v,""));
                else o.add(slider("Shared min HP",5,20,()->CombatExtras.minHealth,v->CombatExtras.minHealth=v,""));
                o.add(slider("Min blast dist",2,5,()->CombatExtras.minExplosionDistance,v->CombatExtras.minExplosionDistance=v,""));
                o.add(slider("Shared delay",2,20,()->CombatExtras.actionDelay,v->CombatExtras.actionDelay=v,"t"));
            }
            case WEB_TRAP -> o.add(toggle("Hold use key",()->CombatExtras.webOnlyUse,()->CombatExtras.webOnlyUse=!CombatExtras.webOnlyUse));
            case TARGET_PEARL -> {
                o.add(slider("Min distance",4,24,()->CombatExtras.pearlDistance,v->CombatExtras.pearlDistance=v,""));
                o.add(toggle("Find in hotbar",()->CombatExtras.pearlHotbar,()->CombatExtras.pearlHotbar=!CombatExtras.pearlHotbar));
            }
            case TARGET_STRAFE -> {
                o.add(slider("Distance",2,8,()->CombatExtras.strafeDistance,v->CombatExtras.strafeDistance=v,""));
                o.add(toggle("Auto jump",()->CombatExtras.strafeJump,()->CombatExtras.strafeJump=!CombatExtras.strafeJump));
                o.add(toggle("Press toward target",()->CombatExtras.strafePress,()->CombatExtras.strafePress=!CombatExtras.strafePress));
                o.add(slider("Turn speed",1,15,()->CombatExtras.turnSpeed,v->CombatExtras.turnSpeed=v,""));
            }
            case ELYTRA_TARGET, PROJECTILE_HELPER -> {
                o.add(slider("Shared turn",1,15,()->CombatExtras.turnSpeed,v->CombatExtras.turnSpeed=v,""));
                o.add(slider("Shared lead",0,12,()->CombatExtras.leadTicks,v->CombatExtras.leadTicks=v,"t"));
            }
            case NATURAL_CRITICALS, INTERRUPT_HEALING -> {}
        }
        return o;
    }

    @Override public boolean mouseClicked(Click click,boolean doubled) {
        if(click.button()==GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            for(Row r:rows) if(r.contains(click.x(),click.y())) {open(r.entry);return true;}
        }
        return super.mouseClicked(click,doubled);
    }
    @Override public boolean keyPressed(KeyInput input) {
        if(waitingBind<0) return super.keyPressed(input);
        int key=input.key();
        if(key==GLFW.GLFW_KEY_RIGHT_ALT || key==GLFW.GLFW_KEY_PAGE_DOWN) return true;
        if(key==GLFW.GLFW_KEY_ESCAPE || key==GLFW.GLFW_KEY_DELETE || key==GLFW.GLFW_KEY_BACKSPACE) key=GLFW.GLFW_KEY_UNKNOWN;
        if(key==GLFW.GLFW_KEY_UNKNOWN || key>=GLFW.GLFW_KEY_SPACE && key<=GLFW.GLFW_KEY_LAST) {
            ModConfig.setBind(waitingBind,key); waitingBind=-1; rebuild();
        }
        return true;
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical) {
        if(vertical!=0 && mx>=leftX && mx<leftX+leftW && my>=top && my<top+panelH) {
            listPage=Math.clamp(listPage+(vertical>0?-1:1),0,Math.max(0,(entries.size()-1)/listCount));rebuild();return true;
        }
        if(vertical!=0 && mx>=rightX && mx<rightX+rightW && my>=top && my<top+panelH) {
            settingsPage=Math.clamp(settingsPage+(vertical>0?-1:1),0,Math.max(0,(options(selected).size()-1)/settingsCount));rebuild();return true;
        }
        return super.mouseScrolled(mx,my,horizontal,vertical);
    }
    @Override public void render(DrawContext ctx,int mx,int my,float delta) {
        ctx.fill(0,0,width,height,0xB0101018);
        HudStyle.rounded(ctx,leftX,top,leftW,panelH,6,0xFF201D2A);
        HudStyle.rounded(ctx,rightX,top,rightW,panelH,6,0xFF201D2A);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal("Combat"),leftX+leftW/2,top+9,0xFFE9D9FF);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(textRenderer.trimToWidth(selected.name,rightW-12)),rightX+rightW/2,top+9,0xFFE9D9FF);
        for( Row row:rows) if(row.entry==selected)
            ctx.fill(row.x-2,row.y,row.x,row.y+row.h,0xFFA879F3);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal((listPage+1)+"/"+Math.max(1,(entries.size()+listCount-1)/listCount)),leftX+leftW/2,top+panelH-19,0xFFBDB6CA);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal((settingsPage+1)+"/"+Math.max(1,(options(selected).size()+settingsCount-1)/settingsCount)),rightX+rightW/2,top+panelH-19,0xFFBDB6CA);
        super.render(ctx,mx,my,delta);
    }
    @Override public void close() { if(client!=null)client.setScreen(parent); }
    @Override public boolean shouldPause() {return false;}
}
