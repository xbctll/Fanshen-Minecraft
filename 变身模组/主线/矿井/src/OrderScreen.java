package fanshen.mine;

import java.util.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.Orders.*;

/** 每页只看一位委托人的一组任务。条件逐项列出，所有领取请求回服端重查。 */
final class OrderScreen extends Screen {
    private static final ResourceLocation PAPER=new ResourceLocation("fanshen_mine","textures/gui/letter.png");
    private static final ResourceLocation SKY=new ResourceLocation("fanshen_mine","textures/gui/sky_road.png");
    static final Map<String,String> SPECIAL=Map.ofEntries(
        Map.entry("menu","尝过的菜"),Map.entry("casts","成功施法"),Map.entry("saved","救出老六"),
        Map.entry("damage_blocked_by_shield","成功盾挡"),Map.entry("boat_one_cm","乘船距离"),Map.entry("fish_caught","钓上鱼"),
        Map.entry("talked_to_villager","与村民谈话"),Map.entry("traded_with_villager","村民交易"),Map.entry("fill_cauldron","往锅中加水"),
        Map.entry("play_record","播放唱片"),Map.entry("sleep_in_bed","在床上休息"),Map.entry("bell_ring","敲响村钟"),
        Map.entry("interact_with_grindstone","使用砂轮"),Map.entry("interact_with_stonecutter","使用切石机"),Map.entry("interact_with_anvil","使用铁砧"));
    final JourneyScreen parent;
    final UUID owner;
    final int chapter;
    final List<Integer> groups=new ArrayList<>();
    final Map<Goal,String> captions=new HashMap<>();
    final Map<String,ItemStack> items=new HashMap<>();
    int page,selected,l,t,w,h,spine,clock;
    Report report,previous;
    String note="";
    OrderScreen(JourneyScreen parent,UUID owner,int chapter){
        super(Component.m_237113_("沿途委托"));
        this.parent=parent;this.owner=owner;this.chapter=chapter;
        for(int i=0;i<BOOK.size();i++)if(BOOK.get(i).get(0).chapter()==chapter)groups.add(i);
        reload();
    }
    static int count(int chapter){
        int n=0;for(var line:BOOK)if(line.get(0).chapter()==chapter)n+=line.size();return n;
    }
    void reload(){
        note="";report=null;selected=0;
        previous=reports.get(owner);
        open(owner,groups.get(page),"");
    }
    List<Job> line(){return BOOK.get(groups.get(page));}
    void turn(int offset){page=Math.floorMod(page+offset,groups.size());reload();m_232761_();}
    @Override public void m_7379_(){Minecraft.m_91087_().m_91152_(parent);}
    @Override public boolean m_7043_(){return false;}
    @Override public boolean m_6050_(double x,double y,double delta){if(delta==0||groups.size()<2)return false;turn(delta<0?1:-1);return true;}
    @Override public boolean m_7933_(int k,int sc,int mods){
        if(k==262||k==263){turn(k==262?1:-1);return true;}return super.m_7933_(k,sc,mods);
    }
    @Override public void m_86600_(){
        var mc=Minecraft.m_91087_();
        if(mc.f_91074_==null||!owner.equals(mc.f_91074_.m_20148_())){mc.m_91152_(null);return;}
        // 委托使用自己的服务端报告。重开同组时不把上回的交付消息当作新回复。
        Report r=reports.get(owner);
        if(JourneyUi.fresh(r,previous,report,groups.get(page))){
            previous=null;report=r;
            if(!r.message().isEmpty()){note=r.message();clock=65;}
            m_232761_();
        }else if(report==null)open(owner,groups.get(page),"");
        if(clock>0&&--clock==0)note="";
    }
    ItemStack stack(String k){return items.computeIfAbsent(k,id->Delve.item(full(id),1));}
    void draw(GuiGraphics g,String s,int x,int y,int space,int color){
        float scale=Math.min(1,space/(float)Math.max(1,f_96547_.m_92895_(s)));
        var pose=g.m_280168_();pose.m_85836_();pose.m_252880_(x,y,0);pose.m_85841_(scale,scale,1);
        g.m_280056_(f_96547_,s,0,0,color,false);pose.m_85849_();
    }
    String caption(Goal goal){
        String k=goal.key();char type=goal.kind();
        if(type=='q')return "远征   "+JourneyUi.title(Integer.parseInt(k));
        if(type=='r')return "取回信件   "+Dispatch.PAGES.get(Integer.parseInt(k)).title();
        if(type=='s'||type=='l')return SPECIAL.getOrDefault(k,k);
        ResourceLocation id=new ResourceLocation(full(k));
        String name=switch(type){
            case 'm'->ForgeRegistries.BLOCKS.getValue(id).m_49954_().getString();
            case 'n','t','k'->ForgeRegistries.ENTITY_TYPES.getValue(id).m_20676_().getString();
            default->stack(k).m_41786_().getString();};
        return switch(type){
            case 'n'->"观察";case 't'->"化形收录";case 'k'->"讨伐";case 'c'->"制作";case 'u'->"使用";
            case 'b'->"用坏";case 'm'->"采掘";default->"带在身上";}+"   "+name;
    }
    private final class Slip extends Button {
        int which;
        Slip(int which,String title,int x,int y,int width,int height,Runnable act){
            super(x,y,width,height,Component.m_237113_(title),b->act.run(),f_252438_);this.which=which;
        }
        @Override protected void m_87963_(GuiGraphics g,int x,int y,float dt){
            int a=m_252754_(),b=m_252907_(),c=m_5711_(),d=m_93694_();
            boolean sel=which==selected||which==-1&&f_93623_,hot=m_198029_()&&f_93623_;
            g.m_280509_(a,b,a+c,b+d,hot?0xff95512e:sel?0xff76361e:0xff162831);
            if(sel||hot)g.m_280509_(a,b,a+2,b+d,0xffffbd65);
            String txt=m_6035_().getString();
            if(which>=0){
                var v=info(which);
                String mark=v==null?"":v.paid()?"✓":!v.open()?"·":v.met()?"◆":"◇";
                draw(g,mark,a+5,b+d/2-4,10,v!=null&&v.paid()?0xff81e293:0xffffd374);
            }
            draw(g,txt,a+(which<0?Math.max(3,(c-f_96547_.m_92895_(txt))/2):17),b+d/2-4,c-(which<0?6:21),!f_93623_?0xff9eb2b1:sel||hot?0xffffdf98:0xffdce9e5);
        }
    }
    Info info(int i){return report==null?null:report.jobs().get(line().get(i).key());}
    @Override protected void m_7856_(){
        w=Math.min(f_96543_-12,474);h=Math.min(f_96544_-8,263);l=(f_96543_-w)/2;t=(f_96544_-h)/2;
        spine=w>390?110:87;int row=(h-61)/line().size();
        for(int i=0;i<line().size();i++){
            int id=i;m_142416_(new Slip(id,line().get(id).title(),l+4,t+29+row*i,spine-7,row-2,()->{selected=id;note="";m_232761_();}));
        }
        var prev=new Slip(-3,"‹",l+4,t+h-25,19,19,()->turn(-1));var next=new Slip(-3,"›",l+spine-22,t+h-25,19,19,()->turn(1));
        prev.f_93623_=next.f_93623_=groups.size()>1;m_142416_(prev);m_142416_(next);
        m_142416_(new Slip(-2,"远征图",l+spine+17,t+h-37,54,18,this::m_7379_));
        var state=info(selected);
        String label=state==null?"核对中":state.paid()?"已经领过":!state.open()?"须先启程":state.met()?"领取报酬":"仍有缺项";
        int group=groups.get(page),job=selected;
        var take=new Slip(-1,label,l+w-93,t+h-37,73,18,()->{
            if(Minecraft.m_91087_().f_91080_!=this||groups.get(page)!=group||selected!=job)return;
            if(state==info(job)&&JourneyUi.takeable(state))
                open(owner,group,line().get(job).key());
        });
        take.f_93623_=JourneyUi.takeable(state);m_142416_(take);
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        g.m_280163_(SKY,0,0,0f,0f,f_96543_,f_96544_,f_96543_,f_96544_);
        int a=l+spine+17,r=l+w-20,space=r-a;
        g.m_280509_(l,t,l+spine,t+h,0xf30a171f);
        g.m_280163_(PAPER,l+spine,t,0f,0f,w-spine,h,w-spine,h);
        var job=line().get(selected);var v=info(selected);
        draw(g,job.group(),l+9,t+10,spine-16,0xffffd281);
        draw(g,(page+1)+" / "+groups.size(),l+spine/2-15,t+h-20,36,0xffe8c189);
        draw(g,job.title(),a,t+21,space-53,0xff702816);
        g.m_280509_(a,t+35,r-30,t+36,0xffb67a4d);
        int y=t+42;
        String s=job.text();
        for(int lines=0;!s.isEmpty()&&lines<3;lines++){
            String part=lines==2?s:f_96547_.m_92834_(s,space);
            draw(g,part,a,y,space,0xff362215);s=s.substring(part.length());y+=12;
        }
        y=t+84;
        for(int i=0;i<job.goals().size();i++){
            Goal goal=job.goals().get(i);int now=v==null?0:v.progress().get(i);
            int col=now>=goal.count()?0xff186146:0xff7b321e;
            draw(g,(now>=goal.count()?"✓  ":"◇  ")+captions.computeIfAbsent(goal,this::caption),a,y,space-53,col);
            String num=goal.key().equals("boat_one_cm")?(now/100)+"/100 米":now+" / "+goal.count();
            draw(g,num,r-48,y,47,col);y+=15;
        }
        int b=t+h;g.m_280509_(a,b-91,r,b-90,0x90895435);
        var gift=stack(job.prize().key());g.m_280203_(gift,a,b-84);
        draw(g,gift.m_41786_().getString()+" ×"+job.prize().count()+"    经验 +8",a+21,b-80,space-21,0xff6c361f);
        String hint="交付只核对随身物品，不扣材料";
        if(v!=null&&!v.open()&&GATE[chapter]>=0)hint=chapter==5?"先过攻破巫塔或炉火通明":"先完成 "+JourneyUi.title(GATE[chapter]);
        draw(g,note.isEmpty()?hint:note,a,b-57,space,0xff70401e);
        super.m_88315_(g,mx,my,dt);
    }
}
