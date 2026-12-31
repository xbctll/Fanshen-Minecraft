package fanshen;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT)
public final class FormsScreen extends Screen {
    private static KeyMapping OPEN;
    @Mod.EventBusSubscriber(modid="fanshen",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void registerFormsScreen(RegisterKeyMappingsEvent e){
            OPEN=new KeyMapping("万物化身 · 选择形态",71,"key.categories.gameplay");
            e.register(OPEN);
        }
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.m_91087_();
        while(OPEN!=null && OPEN.m_90859_()) {
            if(mc.f_91074_!=null && mc.f_91080_==null) mc.m_91152_(new FormsScreen());
        }
    }
    enum Page { FORMS, STATS, PARTS, CONFIRM, TRADE }
    private final Page page;
    private final Form selected;
    private final Partner target;
    private final LocalPlayer viewer;
    private final ClientLevel world;
    private final boolean localWorld;
    private int x,y,revision;
    private final java.util.List<String> rows=new java.util.ArrayList<>();
    static void backToForms(){ Minecraft.m_91087_().m_91152_(new FormsScreen()); }
    private FormsScreen(){ this(Page.FORMS,Form.HUMAN,null); }
    private FormsScreen(Page page,Form form,Partner target){
        super(Component.m_237113_("万物化身"));
        this.page=page; this.selected=form; this.target=target;
        var mc=Minecraft.m_91087_();
        viewer=mc.f_91074_;world=mc.f_91073_;
        localWorld=mc.m_91090_()||mc.m_91092_()!=null;
    }
    static void trade(net.minecraft.world.entity.player.Player p,Entity mob){
        Minecraft mc=Minecraft.m_91087_();
        if(mc.f_91074_==p&&mc.f_91080_==null&&mob.m_9236_()==mc.f_91073_)
            mc.m_91152_(new FormsScreen(Page.TRADE,Morph.VIEW.lookup(p.m_20148_()),new Partner(mob.m_19879_(),mob.m_20148_())));
    }
    private void go(Page to,Form f){ Minecraft.m_91087_().m_91152_(new FormsScreen(to,f,null)); }
    private boolean current(Minecraft mc){
        return mc.f_91080_==this&&viewer!=null&&mc.f_91074_==viewer&&world!=null
            &&mc.f_91073_==world&&viewer.m_9236_()==world;
    }
    private void button(int dx,int dy,int width,String label,boolean enabled,Runnable action){
        int version=revision;
        Button b=Button.m_253074_(Component.m_237113_(label),clicked->{
            if(version==revision&&clicked.f_93623_&&current(Minecraft.m_91087_()))action.run();
        })
            .m_252987_(x+dx,y+dy,width,20).m_253136_();
        b.f_93623_=enabled;
        m_142416_(b);
    }
    // 确认页只带目标的两个编号。实体编号被复用时不能向另一只同族献礼。
    record Partner(int id,UUID uuid){
        boolean matches(Entity mob){
            return mob!=null&&mob.m_6084_()&&!mob.m_213877_()&&mob.m_19879_()==id&&uuid.equals(mob.m_20148_());
        }
    }
    record Request(Page page,Form form,Partner target) implements Consumer<ServerPlayer>{
        boolean valid(){
            if(page==null||form==null)return false;
            return switch(page){
                case FORMS -> target==null;
                case CONFIRM -> form!=Form.HUMAN&&target==null;
                case TRADE -> form!=Form.HUMAN&&target!=null&&target.uuid()!=null;
                default -> false;
            };
        }
        @Override public void accept(ServerPlayer p){
            if(!valid())return;
            switch(page){
                case FORMS -> {
                    if(!Morph.load(p).choose(form)){Morph.tell(p,"尚未解锁，请先击杀"+form.title);return;}
                    Species species=form==Form.HUMAN?null:Species.ALL.get("minecraft:"+form.id());
                    if(form!=Form.HUMAN&&(species==null||species.legacy()!=form)){Morph.tell(p,"找不到这个形态。");return;}
                    WildBook.select(p,species);
                }
                case CONFIRM -> Kin.graft(p,form);
                case TRADE -> {
                    if(Kin.tradeForm(p)!=form||!target.matches(p.m_9236_().m_6815_(target.id()))){
                        Morph.tell(p,"形态或交易对象已变，请重新确认。");return;
                    }
                    Kin.exchange(p,target.id());
                }
                default -> { }
            }
        }
    }
    private void submit(Form form){
        var mc=Minecraft.m_91087_();
        if(!current(mc)||page!=Page.FORMS&&form!=selected)return;
        var request=new Request(page,form,target);
        var link=mc.m_91403_();
        if(!request.valid()||link==null||!link.m_6198_()||link!=viewer.f_108617_
            ||link.m_104910_().m_129538_()!=link)return;
        if(target!=null&&!target.matches(world.m_6815_(target.id()))){
            m_7379_();
            viewer.m_5661_(Component.m_237113_("交易对象已离开，请重新确认。"),true);
            return;
        }
        if(localWorld||mc.m_91090_()||mc.m_91092_()!=null||link.m_104910_().m_129531_()){
            boolean queued=LocalAction.submit(this,request);
            m_7379_();
            if(!queued)viewer.m_5661_(Component.m_237113_("当前无法操作，请重新打开形态页。"),true);
            return;
        }
        // 仅已连接的远程服务器沿用原指令。本地请求失败不通过聊天重发。
        String command=switch(page){
            case FORMS -> form.id();
            case CONFIRM -> "graft "+form.id();
            case TRADE -> "exchange "+target.id();
            default -> throw new IllegalStateException();
        };
        m_7379_();
        link.m_246623_("fanshen "+command);
    }
    private static String num(double v){ return String.format(java.util.Locale.ROOT,"%.2f",v); }
    @Override protected void m_7856_(){
        revision++;rows.clear();
        x=f_96543_/2-150; y=f_96544_/2-110;
        var p=Minecraft.m_91087_().f_91074_;
        if(p==null) return;
        var id=p.m_20148_();
        var current=Morph.VIEW.lookup(id);
        var known=Morph.VIEW.known(id);
        var g=Kin.cache.getOrDefault(id,new Growth());
        Anatomy body=Loadout.cache.getOrDefault(id,new Anatomy());
        Species slot=WildBook.slot(id),shape=WildBook.current(id);
        boolean human=current==Form.HUMAN&&shape==null;
        var plan=FleshRules.account(g,body,slot);
        if(page==Page.TRADE || page==Page.CONFIRM){
            boolean trade=page==Page.TRADE;
            boolean allow;
            if(trade){
                var stack=p.m_21205_();
                String item=Kin.gift(selected);
                String offering=Kin.offeringText(selected);
                boolean match=("minecraft:"+item).equals(String.valueOf(
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.m_41720_())));
                int count=match?stack.m_41613_():0;
                boolean done=g.respect.contains(selected);
                var mob=p.m_9236_().m_6815_(target.id());
                boolean same=target.matches(mob)&&current==selected&&Morph.type(selected)==mob.m_6095_();
                boolean near=same&&Deal.inRange(p.m_20280_(mob))&&p.m_142582_(mob);
                allow=!done&&near&&count>=8&&!p.m_5833_()&&p.m_6084_();
                rows.add("献给"+selected.title+"    "+offering+"    主手持有 "+count);
                rows.add("人形奖励    "+Deal.reward(selected,false));
                rows.add(g.grafts.contains(selected)?"已有更强移植，认可不叠加":"每个族群一次，保留全部意识");
                rows.add(done?"已获得认可":!same?"请化作同族后再交易":!near?"请靠近目标并保持视线":
                    count<8?"主手需要"+offering:p.m_7500_()?"创造模式不会扣除材料":"确认后扣除"+offering);
            } else {
                String reason=Harvest.graftWhy(id,g,body,slot,selected);
                allow=human&&Deal.canGraft(g,current,selected)&&reason.isEmpty();
                rows.add("移植部位    "+Growth.part(selected));
                rows.add("人形能力    "+Deal.reward(selected,true));
                rows.add("可用意识    "+Harvest.free(id,plan.free())+" → "+(Harvest.free(id,plan.free())-10)+"   占用"+Anatomy.label(FleshRules.site(selected)));
                rows.add(reason.isEmpty()?FleshRules.permanent(selected)+" · 取代同源认可，无法撤回":reason);
                rows.add("同源血肉、试接与永久移植不能共用");
            }
            button(13,177,132,"取消",true,()->{ if(trade)m_7379_();else go(Page.PARTS,Form.HUMAN); });
            button(155,177,132,trade?"确认交易":"确认永久移植",allow,
                ()->submit(selected));
            return;
        }
        int t=0;
        for(Page tab:new Page[]{Page.FORMS,Page.STATS,Page.PARTS}){
            String label=tab==Page.FORMS?"形态":tab==Page.STATS?"自身属性":"肢体移植";
            button(10+94*t++,32,92,label,page!=tab,()->go(tab,Form.HUMAN));
        }
        if(page==Page.STATS){
            var a=net.minecraft.world.entity.ai.attributes.Attributes.f_22281_;
            rows.add("生命 "+num(p.m_21223_())+" / "+num(p.m_21233_())+"     攻击 "+num(p.m_21051_(a).m_22135_()));
            rows.add("护甲 "+num(p.m_21051_(net.minecraft.world.entity.ai.attributes.Attributes.f_22284_).m_22135_())+
                "     移速 "+num(p.m_21051_(net.minecraft.world.entity.ai.attributes.Attributes.f_22279_).m_22135_()));
            rows.add( "可用意识 "+Harvest.free(id,plan.free())+"/100     人形锻炼 "+g.training+"/100");
            rows.add("人形加成    攻击 +"+num(g.damage())+"   护甲 +"+num(g.armor()+FleshRules.plate(g)));
            rows.add("移速 +"+num(100*(g.speed()+PathPower.speed(g.training)+FleshRules.pace(g)))+"%    认可 "+g.respect.size()+"    移植 "+g.grafts.size());
            rows.add("人形跨步 "+(g.training>=30?"2 格":g.training>=5?"1 格":"未强化")+"    归家套装另计入总护甲");
        }else{
            int i=0;
            boolean parts=page==Page.PARTS;
            rows.add(parts?(human?"化形后猎杀同类取永久部位 · 可用意识 "+Harvest.free(id,plan.free()):"先恢复人形，再选移植部位"):"当前 "+(shape==null?current.title:shape.name())+"    已解锁 "+(known.size()-1)+" / 7");
            for(Form f:Form.values()){
                if(parts && f==Form.HUMAN) continue;
                String label=parts?Growth.part(f)+" · "+(g.grafts.contains(f)?"已移植":g.parts.contains(f)?"可用":"未取得"):
                    f.title+(current==f&&(current!=Form.HUMAN||human)?" · 当前":!known.contains(f)?" · 未解锁":g.respect.contains(f)?" · 已认可":"");
                button(10+i%2*141,82+i/2*24,139,label,parts?human&&Deal.canGraft(g,current,f):known.contains(f)&&(current!=f||f==Form.HUMAN&&!human),
                    ()->{ if(parts)go(Page.CONFIRM,f); else submit(f); });
                i++;
            }
            if(parts)button(151,154,139,"异种移植",true,()->OrganScreen.open(this,null));
            button(10,183,139,"饰品与血肉",true,()->GearScreen.open(0,-1,0));
            button(151,183,139,"关闭",true,this::m_7379_);
        }
    }
    @Override public void m_88315_(GuiGraphics g,int mx,int my,float dt){
        m_280273_(g);
        g.m_280509_(x,y,x+300,y+220,0xf2111e27);
        g.m_280509_(x,y,x+300,y+2,page==Page.CONFIRM?0xffed805e:0xffd4b271);
        String title=page==Page.TRADE?"同族交易":page==Page.CONFIRM?"移植确认":"万物化身";
        g.m_280137_(f_96547_,title,x+150,y+13,0xffe6bd);
        for(int i=0;i<rows.size();i++)
            g.m_280137_(f_96547_,rows.get(i),x+150,y+61+i*22,i==3&&page==Page.CONFIRM?0xff9977:0xc3e8dd);
        super.m_88315_(g,mx,my,dt);
    }
}
