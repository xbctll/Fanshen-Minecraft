package fanshen.mine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import static fanshen.mine.Mine.*;

/** 单人驿路。客户端只提交页码，服端重查进度、物品、落点和击杀归属。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Relay {
    private static final String KEY="fanshen.relay.", MASK=KEY+"read", NEXT=KEY+"wait", FLAG=KEY+"visitor";
    private static final String[] IDS={"reed_call","letter_ember","return_blade"};
    static final String[] NAMES={"折枝哨","不熄的信火","归雁刀"};
    private static final class Token extends Item {
        final int id;
        Token(int i){super(new Item.Properties().m_41487_(i==0?1:64));id=i;}
        public Component m_7626_(ItemStack s){return Component.m_237113_(NAMES[id]);}
    }
    private static final class Saber extends SwordItem {
        Saber(){super(Tiers.IRON,3,-2.25f,new Item.Properties());}
        public Component m_7626_(ItemStack s){return Component.m_237113_(NAMES[2]);}
    }
    @Mod.EventBusSubscriber(modid="fanshen_mine",bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Register {
        @SubscribeEvent public static void items(RegisterEvent e){
            for(int i=0;i<IDS.length;i++){
                int k=i;
                e.register(ForgeRegistries.Keys.ITEMS,new ResourceLocation("fanshen_mine",IDS[i]),()->k==2?new Saber():new Token(k));
            }
        }
    }
    @SubscribeEvent public static void tooltip(ItemTooltipEvent e){
        var it=e.getItemStack().m_41720_();
        String line=it instanceof Saber?"连续三刀命中同一敌怪，第三刀追加 4 点伤害并回 1 点生命":
            it instanceof Token t?t.id==0?"右击接新信。无新信时潜行右击可重战，也能在驿路页选信。":"和一把铁剑无序合成归雁刀，或与面包合成三块熟牛排":null;
        if(line!=null)e.getToolTip().add(Component.m_237113_("§6驿路 §7"+line));
    }
    record News(int mask,int active,int waiting,boolean owns){}
    static final Map<UUID,News> mail=new ConcurrentHashMap<>();
    static final Map<UUID,Integer> ask=new ConcurrentHashMap<>();
    static final Map<UUID,Run> runs=new HashMap<>();
    static final Map<UUID,Cut> cuts=new HashMap<>();
    static News news(UUID id){return mail.getOrDefault(id,new News(0,-1,0,false));}
    static void request(UUID id,int page){if(Dispatch.valid(page))ask.putIfAbsent(id,page);}
    static final class Run {
        final int page;
        final Vec3 home;
        final String[] order;
        int age,stage,delay=12;
        Mob foe;
        Run(ServerPlayer p,int page){home=p.m_20182_();this.page=page;order=Dispatch.PAGES.get(page).enemies();}
    }
    record Cut(UUID enemy,long last,int count){}
    static void sayTo(ServerPlayer p,String s){p.m_5661_(Component.m_237113_("§6驿路 §r"+s),false);}
    private static boolean eligible(CompoundTag t,int i){
        return Dispatch.valid(i)&&t.m_128471_(JourneyData.P+"done."+Dispatch.PAGES.get(i).gate());
    }
    static boolean eligible(ServerPlayer p,int i){return eligible(JourneyData.data(p),i);}

    static final int LOCKED=-1,NO_NEW=-2;
    static final String CAUGHT_UP="暂无新信。潜行吹哨可重战，胜后得一枚信火。";
    private static final String BUSY="附近还有拦路人。离开二十四格可以撤退。";
    // 信件可跳读。优先接已开放的未读信；全读后，潜行才重战最后一封可接的信。
    static int whistlePage(CompoundTag t,boolean sneaking){
        int mask=t.m_128451_(MASK),last=LOCKED;
        for(int i=0;i<Dispatch.PAGES.size();i++)if(eligible(t,i)){
            if((mask&(1<<i))==0)return i;
            last=i;
        }
        return last==LOCKED||sneaking?last:NO_NEW;
    }
    // 按住右键只提示一次。间隔只管文字，不占战斗冷却，也不拦新解锁的信。
    record Reminder(long tick,String text){}
    private static final Map<UUID,Reminder> reminders=new HashMap<>();
    static boolean allowReminder(UUID id,long now,String text){
        var prior=reminders.put(id,new Reminder(now,text));
        return prior==null||!prior.text().equals(text)||now<prior.tick()||now-prior.tick()>=40;
    }
    private static void remind(ServerPlayer p,String text){remind(p,text,0);}
    private static void remind(ServerPlayer p,String text,int seconds){
        if(allowReminder(p.m_20148_(),p.m_9236_().m_46467_(),text))
            sayTo(p,seconds>0?"稍等 "+seconds+" 秒，"+text:text);
    }
    static String encounter(int page,int mask){
        return ((mask&(1<<page))==0?"":"重战 · ")+Dispatch.PAGES.get(page).title();
    }
    static boolean whistle(ItemStack s){return s.m_41720_() instanceof Token t&&t.id==0;}
    static boolean owns(ServerPlayer p){
        var items=p.m_150109_();
        for(int i=0;i<items.m_6643_();i++)if(whistle(items.m_8020_(i)))return true;
        return false;
    }
    static int rest(ServerPlayer p){
        long ticks=JourneyData.data(p).m_128454_(NEXT)-p.m_9236_().m_46467_();
        return ticks<=0?0:(int)Math.min(120,(ticks+19)/20);
    }
    static void publish(ServerPlayer p){
        UUID id=p.m_20148_();Run r=runs.get(id);
        mail.put(id,new News(get(p,MASK),r==null?-1:r.page,rest(p),owns(p)));
    }
    static void start(ServerPlayer p,int i){
        if(!Dispatch.valid(i)||p.m_5833_()||!p.m_6084_()||p.m_7500_())return;
        if(p.m_9236_().m_46472_()!=Level.f_46428_||p.m_9236_().m_46791_()==Difficulty.PEACEFUL){
            remind(p,"请回主世界，在非和平难度的开阔处吹哨。");return;}
        if(runs.containsKey(p.m_20148_())){remind(p,BUSY);return;}
        if(!eligible(p,i)){sayTo(p,"先完成远征图中的前置任务。");return;}
        if(!owns(p)){sayTo(p,"工作台无序放两块圆石、一根木棍和一块任意木板，合成折枝哨。");return;}
        int seconds=rest(p);
        if(seconds>0){remind(p,"上一队的脚步声还没散。",seconds);return;}
        runs.put(p.m_20148_(),new Run(p,i));
        p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.9f,.55f);
        sayTo(p,encounter(i,get(p,MASK))+"   别离开这里太远。敌人会依次现身。");
        publish(p);
    }
    @SubscribeEvent public static void use(PlayerInteractEvent.RightClickItem e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!whistle(e.getItemStack()))return;
        e.setCancellationResult(InteractionResult.SUCCESS);e.setCanceled(true);
        if(!(e.getEntity() instanceof ServerPlayer p)||!p.m_6084_()||p.m_5833_()||p.m_7500_())return;
        int page=whistlePage(JourneyData.data(p),p.m_6144_());
        if(page==LOCKED)remind(p,"收齐四块原木，才有第一封信。");
        else if(page==NO_NEW)remind(p,runs.containsKey(p.m_20148_())?BUSY:CAUGHT_UP);
        else start(p,page);
    }
    static void finish(ServerPlayer p,String reason,int cooldown){
        UUID id=p.m_20148_();Run r=runs.remove(id);
        if(r==null)return;
        if(r.foe!=null&&r.foe.m_6084_())r.foe.m_146870_();
        var t=JourneyData.data(p);t.m_128356_(NEXT,p.m_9236_().m_46467_()+cooldown);
        JourneyData.save(p,t);publish(p);
        if(!reason.isEmpty())sayTo(p,reason);
    }
    // 仅在新波次检查落点，不在每刻扫描世界。
    static boolean arrive(ServerPlayer p,Run r){
        ServerLevel w=p.m_284548_();String id=r.order[r.stage];
        EntityType<?> kind=ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("minecraft",id));
        if(kind==null||!(kind.m_20615_(w) instanceof Mob mob))return false;
        double heading=Math.atan2(p.m_20154_().f_82479_,p.m_20154_().f_82481_);
        for(int radius:new int[]{7,5,9,4})for(int lane=0;lane<16;lane++){
            double a=heading+(lane%2==0?lane:-lane-1)*Math.PI/16;
            int x=(int)Math.floor(p.m_20185_()+Math.sin(a)*radius),z=(int)Math.floor(p.m_20189_()+Math.cos(a)*radius);
            for(int dy:new int[]{0,1,-1,2,-2}){
                BlockPos v=new BlockPos(x,p.m_146904_()+dy,z);
                if(Math.hypot(x+.5-r.home.f_82479_,z+.5-r.home.f_82481_)>16)continue;
                if(!w.m_6857_().m_61937_(v)||!w.m_8055_(v.m_7495_()).m_280555_())continue;
                var ground=ForgeRegistries.BLOCKS.getKey(w.m_8055_(v.m_7495_()).m_60734_());
                if(ground==null||Set.of("magma_block","campfire","cactus","soul_campfire","powder_snow").contains(ground.m_135815_()))continue;
                if(!w.m_8055_(v).m_60819_().m_76178_()||!w.m_8055_(v.m_7494_()).m_60819_().m_76178_())continue;
                mob.m_6034_(x+.5,v.m_123342_(),z+.5);
                if(!w.m_45756_(mob,mob.m_20191_())||!p.m_142582_(mob))continue;
                mob.m_6593_(Component.m_237113_(r.stage==r.order.length-1?"断驿 · 截信人":"断驿 · 追兵"));
                mob.m_20340_(true);mob.m_21553_(false);
                mob.getPersistentData().m_128359_(FLAG,p.m_20148_().toString());
                if(id.equals("stray")||id.equals("skeleton"))equip(mob,EquipmentSlot.MAINHAND,"bow");
                if(id.equals("stray")||id.equals("skeleton")||id.equals("zombie"))equip(mob,EquipmentSlot.HEAD,"leather_helmet");
                if(id.equals("zombie"))equip(mob,EquipmentSlot.MAINHAND,"wooden_shovel");
                if(id.equals("vindicator")||id.equals("wither_skeleton"))equip(mob,EquipmentSlot.MAINHAND,"iron_axe");
                r.foe=mob;
                if(!w.m_7967_(mob)){r.foe=null;return false;}
                mob.m_6710_(p);
                w.m_8767_(ParticleTypes.f_123797_,x+.5,v.m_123342_()+1,z+.5,18,.38,.5,.38,.03);
                sayTo(p,"第 "+(r.stage+1)+" / "+r.order.length+" 场   "+kind.m_20676_().getString());
                return true;
            }
        }
        return false;
    }
    static void equip(Mob m,EquipmentSlot slot,String name){
        m.m_8061_(slot,Delve.item("minecraft:"+name,1));m.m_21409_(slot,0);
    }
    static void give(ServerPlayer p,String name,int count){
        ItemStack s=Delve.item(name,count);
        if(!p.m_150109_().m_36054_(s)&&!s.m_41619_())p.m_36176_(s,false);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        UUID id=p.m_20148_();
        Integer q=ask.remove(id);if(q!=null)start(p,q);
        if(p.f_19797_%10==0)publish(p);
        Run r=runs.get(id);if(r==null)return;
        if(!p.m_6084_()||p.m_5833_()||p.m_9236_().m_46472_()!=Level.f_46428_||p.m_20182_().m_82554_(r.home)>24||++r.age>3600){
            finish(p,"离开驿路。稍后可以再战。",140);return;}
        if(r.foe!=null){
            if(!r.foe.m_6084_()){finish(p,"追兵失踪了。稍后重试。",100);return;}
            if(r.age%15==0)r.foe.m_6710_(p);
        }else if(--r.delay<=0&&!arrive(p,r))finish(p,"找不到落脚处，换一块空地吹哨。",0);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p){finish(p,"",160);cuts.remove(p.m_20148_());return;}
        if(!e.getEntity().getPersistentData().m_128441_(FLAG)||!(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        Run r=runs.get(p.m_20148_());
        if(r==null||r.foe!=e.getEntity()||!p.m_6084_()||p.m_5833_()||p.m_7500_()||p.m_20182_().m_82554_(r.home)>24)return;
        r.foe=null;
        if(++r.stage<r.order.length){r.delay=40;return;}
        var page=Dispatch.PAGES.get(r.page);
        int bit=1<<r.page,mask=get(p,MASK);
        boolean first=(mask&bit)==0;
        put(p,MASK,mask|bit);finish(p,"",first?200:1200);
        give(p,"fanshen_mine:letter_ember",1);
        if(first){
            for(String part:page.gifts()){
                String[] a=part.split(":");give(p,"minecraft:"+a[0],Integer.parseInt(a[1]));
            }
            sayTo(p,"§e"+page.title()+"  §f"+page.second()+"\n§a"+page.loot()+"、信火。背包满时留意脚下。");
        }else sayTo(p,"带回一枚信火。此处的失物已领过。");
        p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.9f,1.2f);
    }
    @SubscribeEvent(priority=EventPriority.LOW) public static void cut(LivingHurtEvent e){
        if(!(e.getSource().m_7640_() instanceof ServerPlayer p)||!(p.m_21205_().m_41720_() instanceof Saber)
           ||!(e.getEntity() instanceof Monster)||e.getAmount()<=0||!e.getSource().m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268464_))return;
        long now=p.m_9236_().m_46467_();UUID enemy=e.getEntity().m_20148_();Cut before=cuts.get(p.m_20148_());
        int count=before!=null&&before.enemy.equals(enemy)&&now>=before.last&&now-before.last<=45?before.count+1:1;
        cuts.put(p.m_20148_(),new Cut(enemy,now,count%3));
        if(count==3){
            e.setAmount(e.getAmount()+4);p.m_5634_(1);
            p.m_284548_().m_8767_(ParticleTypes.f_123797_,e.getEntity().m_20185_(),e.getEntity().m_20186_()+1,e.getEntity().m_20189_(),15,.45,.35,.45,.04);
            p.m_6330_(SoundEvents.f_11871_,SoundSource.PLAYERS,.65f,1.7f);
        }
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent e){
        if(!e.getLevel().m_5776_()&&e.loadedFromDisk()&&e.getEntity() instanceof Mob mob&&mob.getPersistentData().m_128441_(FLAG))e.setCanceled(true);
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){UUID id=p.m_20148_();finish(p,"",140);ask.remove(id);mail.remove(id);cuts.remove(id);reminders.remove(id);}
    }
    @SubscribeEvent public static void end(ServerStoppedEvent e){mail.clear();runs.clear();cuts.clear();ask.clear();reminders.clear();}
}
