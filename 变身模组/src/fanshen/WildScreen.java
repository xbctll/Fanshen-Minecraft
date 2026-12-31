package fanshen;

import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.mojang.blaze3d.platform.InputConstants;
import static fanshen.WildBook.*;

@Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT)
public final class WildScreen extends Screen {
    static KeyMapping open,skill,side;
    @Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class WildBindings {
        @SubscribeEvent public static void registerWild(RegisterKeyMappingsEvent e){
            e.register(open=new KeyMapping("凡躯登神 · 万灵谱",45,"key.categories.gameplay"));
            e.register(skill=new KeyMapping("凡躯登神 · 形态战技",61,"key.categories.gameplay"));
            e.register(side=new KeyMapping("凡躯登神 · 形态战技（鼠标）",InputConstants.Type.MOUSE,4,"key.categories.gameplay"));
        }
    }
    @SubscribeEvent public static void client(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||open==null)return;
        Minecraft mc=Minecraft.m_91087_();
        boolean show=open.m_90859_(),use=skill.m_90859_()|side.m_90859_();
        if(mc.f_91074_==null||mc.m_91092_()==null||mc.f_91080_!=null)return;
        var id=mc.f_91074_.m_20148_();
        String looking=focus.remove(id);View v=views.get(id);
        if(v==null)return;
        if(show||looking!=null)mc.m_91152_(new WildScreen(id,v,looking));
        else if(use)casts.add(id);
    }
    @SubscribeEvent public static void bar(RenderGuiOverlayEvent.Post e){
        if(!e.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()))return;
        Minecraft mc=Minecraft.m_91087_();
        var p=mc.f_91074_;
        if(p==null||mc.f_91080_!=null||mc.f_91066_.f_92062_)return;
        View v=views.get(p.m_20148_());
        if(v==null)return;
        Species display=v.active()==null?Harvest.art(p.m_20148_()):v.active();
        if(display==null)return;
        var g=e.getGuiGraphics();
        long ticks=Math.max(0,v.ready()-p.m_9236_().m_46467_());
        int x=g.m_280182_()-147,y=g.m_280206_()-110;
        g.m_280509_(x-4,y-3,x+139,y+12,0xda10181a);
        String title=(v.active()==null?"借技":display.name())+" · "+display.art();
        if(mc.f_91062_.m_92895_(title)>108)title=display.art();
        g.m_280488_(mc.f_91062_,title,x,y,0xffefc682);
        g.m_280488_(mc.f_91062_,ticks>0?((ticks+19)/20)+"秒":"就绪",x+113,y,ticks>0?0xffd4c8b7:0xff7bf1d5);
    }
    private static final String[] LABELS={"已得","全部","原版","动物","暮色","灾变","赴战","未得"};
    private static final String[] MODS={"","","minecraft:","alexsmobs:","twilightforest:","cataclysm:","meetyourfight:",""};
    private final UUID id;
    private final View v;
    private int tab,page,x,y;
    private Species chosen;
    private boolean confirm;
    private final List<Species> list=new ArrayList<>();
    WildScreen(UUID id,View v,String focus){
        super(Component.m_237113_("万灵谱"));this.id=id;this.v=v;
        chosen=focus==null?v.active():Species.ALL.get(focus);
        tab=focus==null&&v.count()>0?0:1;
        fillList();if(chosen!=null)page=Math.max(0,list.indexOf(chosen)/7);
    }
    private void fillList(){
        list.clear();
        for(var s:Species.ALL.values()){
            boolean known=(v.flags(s)&KNOWN)!=0;
            if(tab==0&&!known||tab==7&&(known||!s.playable())||!s.id().startsWith(MODS[tab]))continue;
            list.add(s);
        }
        if(!list.contains(chosen))chosen=list.isEmpty()?null:list.get(0);
    }
    private void button(int dx,int dy,int w,int h,String text,boolean active,Runnable action){
        var b=Button.m_253074_(Component.m_237113_(text),z->action.run()).m_252987_(x+dx,y+dy,w,h).m_253136_();
        b.f_93623_=active;m_142416_(b);
    }
    private void send(int n){
        commands.putIfAbsent(id,new Choice(chosen==null?"":chosen.id(),n));
        m_7379_();
    }
    private void shift(int d){
        page+=d;chosen=list.get(page*7);confirm=false;m_232761_();
    }
    @Override protected void m_7856_(){
        x=f_96543_/2-156;y=f_96544_/2-114;
        for(int i=0;i<LABELS.length;i++){
            int n=i;
            button(5+38*i,24,37,17,LABELS[i],tab!=i,()->{tab=n;page=0;chosen=null;confirm=false;fillList();m_232761_();});
        }
        for(int i=0;i<7&&i+7*page<list.size();i++){
            Species s=list.get(i+7*page);
            int flags=v.flags(s);
            String label=((flags&KNOWN)!=0?"§a◆ ":flags==0?"":"§e◇ ")+s.name();
            button(5,46+i*19,104,18,label,chosen!=s,()->{chosen=s;confirm=false;m_232761_();});
        }
        button(5,181,23,16,"<",page>0,()->shift(-1));
        button(86,181,23,16,">",(page+1)*7<list.size(),()->shift(1));
        button(5,202,53,20,"恢复人形",true,()->send(0));
        button(59,202,50,20,"掉落表",chosen!=null&&chosen.playable(),()->OrganScreen.open(this,chosen));
        if(chosen==null)return;
        int flags=v.flags(chosen);
        boolean known=(flags&KNOWN)!=0;
        boolean restore=chosen.archive()&&!known;
        button(117,180,91,20,restore?(confirm?"确认扣 3 战印":"战印复原"):known?"化为此形":"尚未解锁",
            known||restore&&v.seals()>=3,()->{if(restore&&!confirm){confirm=true;m_232761_();}else send(restore?3:1);});
        var quote=cost(chosen);
        button(212,180,94,20,v.slot()==chosen?"卸下部位":(flags&PART)!=0&&(!quote.preview()||!blocked(chosen).isEmpty())?"部位冲突":"试接部位",
            (flags&PART)!=0&&(quote.preview()&&blocked(chosen).isEmpty()||v.slot()==chosen),()->send(2));
    }
    private String blocked(Species s){return Harvest.preview(id,Kin.cache.getOrDefault(id,new Growth()),Loadout.cache.getOrDefault(id,new Anatomy()),s);}
    private FleshRules.Plan cost(Species s){return FleshRules.account(Kin.cache.getOrDefault(id,new Growth()),Loadout.cache.getOrDefault(id,new Anatomy()),s);}
    void draw(GuiGraphics g,String text,int dx,int dy,int color,int width){
        var pose=g.m_280168_();pose.m_85836_();pose.m_252880_(x+dx,y+dy,0);
        float s=Math.min(1F,(float)width/Math.max(1,f_96547_.m_92895_(text)));
        pose.m_85841_(s,s,1);g.m_280056_(f_96547_,text,0,0,color,false);pose.m_85849_();
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        m_280273_(g);
        g.m_280509_(x,y,x+312,y+228,0xffbb8e52);
        g.m_280509_(x+1,y+1,x+311,y+227,0xff101f23);
        g.m_280509_(x+114,y+45,x+307,y+176,0xff233539);
        int gold=0xffffcf87,ink=0xfff5e6d0,green=0xff8be4c7;
        draw(g,"万灵谱    "+v.count()+" / "+WildBook.SPECIES_COUNT+"    战印 "+v.seals(),8,8,gold,164);
        draw(g,"当前 · "+(v.active()==null?"人形":v.active().name()),188,8,green,117);
        draw(g,(page+1)+" / "+Math.max(1,(list.size()+6)/7),36,185,ink,45);
        if(chosen==null)draw(g,"本页暂无条目，切到全部查看",120,94,ink,180);
        else{
            var s=chosen;
            draw(g,s.name()+"   ·   "+s.kind(),121,51,gold,180);
            draw(g,"习性  "+s.lore(),121,66,ink,180);
            draw(g,"战技  "+s.art(),121,82,green,180);
            draw(g,MirrorGuard.hint(s)+"  "+(s.cooldown()%20==0?String.valueOf(s.cooldown()/20):String.valueOf(s.cooldown()/20.0))+" 秒",121,95,ink,180);
            draw(g,"部位  "+s.part()+"   ·   "+s.talent(),121,111,gold,180);
            var quote=cost(s);
            String effect=quote.preview()?"占 "+FleshRules.trial(s.trait())+" 意识 · "+FleshRules.describe(s.trait())+" · 余 "+Harvest.after(id,Kin.cache.getOrDefault(id,new Growth()),Loadout.cache.getOrDefault(id,new Anatomy()),s):quote.obstacle();
            if(!blocked(s).isEmpty())effect=blocked(s);
            draw(g,s.playable()?effect:"占位实体，暂不开放",121,125,quote.preview()?ink:0xffff9988,180);
            if(s.playable()){
                if(!s.boss()&&s.gift()!=null)g.m_280203_(new ItemStack(s.gift()),x+121,y+137);
                draw(g,s.boss()?"击败本体，不接受赠礼":"信物  "+s.giftText()+" × 1",141,141,green,160);
                draw(g,s.archive()?"异闻可用 3 战印复原，复原不算击杀":s.legacy()==Form.HUMAN?"潜行拿书观察 · 首杀得部位与 "+s.xp()+" 经验":"试接可卸。变同类再猎同类，按 G 永久移植",121,159,ink,178);
            }
        }
        draw(g,"试接  "+(v.slot()==null?"无  ·  试接卸下返还意识":v.slot().part()+" / "+v.slot().talent()),118,208,green,186);
        super.m_88315_(g,mx,my,dt);
    }
}
