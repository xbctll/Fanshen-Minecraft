package fanshen.mine;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import static fanshen.mine.Delve.*;
import static fanshen.mine.Mine.*;
import static fanshen.mine.Shaft.*;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Quarry {
    static final String ENEMY="hexi.guard";
    static final Map<UUID,Quarry> rounds=new HashMap<>();
    final List<Mob> wave=new ArrayList<>();
    int room=-1,windup=-1,age;
    boolean checked,called;
    final QuarryRound round=new QuarryRound();
    QuarryRound.Slam pending;
    private SlamSignal signal=SlamSignal.IDLE;
    Mob boss;
    final ServerBossEvent health=new ServerBossEvent(net.minecraft.network.chat.Component.m_237113_(signal.title()),
        BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.NOTCHED_10);
    private void setSignal(SlamSignal next){
        if(signal==next)return;
        signal=next;
        health.m_6456_(net.minecraft.network.chat.Component.m_237113_(next.title()));
    }
    private void clearSlam(){
        pending=null;
        setSignal(SlamSignal.IDLE);
    }
    // 矿监先死时仍要等蜘蛛清完，不能在这里丢掉本场的击杀记录。
    private void hideBoss(){
        health.m_7706_();
        clearSlam();
        boss=null;
    }
    static void forget(ServerPlayer p){
        Quarry q=rounds.remove(p.m_20148_());
        if(q==null)return;
        q.round.reset();q.hideBoss();
        for(Mob mob:q.wave)if(mob.m_6084_())mob.m_146870_();
    }
    static void tick(ServerPlayer p){
        Quarry q=rounds.computeIfAbsent(p.m_20148_(),k->new Quarry());
        q.update(p);
    }
    static final class Notices {
        static String reward(int phase,boolean busy){
            if(busy)return null;
            return switch(phase){
                case 2,4 -> "清场 · 右击尽头的镶金黑石，三选一";
                case 6 -> "矿监已倒下 · 右击尽头的镶金黑石选护符";
                default -> null;
            };
        }
        static String cage(int stage){
            return stage>=7?"吊笼稳了，老六也应过声了。":"吊笼已经撑住。右击老六，听他应声。";
        }
        static String smith(int stage){
            if(stage>=7)return "铁匠：“这回点名，六个人都应了。”";
            if(stage>=5)return "铁匠：“老六出来了。你听听他怎么说。”";
            if(stage>0)return "铁匠：“我打木楔，你稳住绞盘。”";
            return "铁匠：“井上听见六声到。你自己数数，我带上去了几个？”\n想帮忙就右击锻造台选工具。救援不影响首领战。";
        }
    }
    static void operate(ServerPlayer p){
        int state=get(p,STAGE);
        Quarry q=rounds.get(p.m_20148_());
        if(q==null)return;
        if(state>=5){say(p,Notices.cage(state),false);return;}
        if(state==0){say(p,"先在铁匠旁的锻造台选一件工具。",false);return;}
        if(!p.m_6144_()){say(p,"潜行右击砂轮，先稳住绞盘。",false);return;}
        if(q.windup>=0)return;
        put(p,STAGE,state<=2?2:4);q.windup=0;
        say(p,state<=2?"咔。咔。等那颗缺牙……":"脉搏越来越近。按住潜行……",true);
    }
    void rescue(ServerPlayer p){
        if(windup<0)return;
        int s=get(p,STAGE);
        boolean h=s==2;
        int t=++windup;
        boolean fail=t>100||p.m_20275_(16.5,28,34.5)>36||(t<20&&!p.m_6144_());
        if(fail||s!=2&&s!=4){
            if(s==2||s==4)put(p,STAGE,h?1:3);
            windup=-1;say(p,"铁匠打入木楔。“别慌，再压一次。”",true);return;
        }
        if(t<20)return;
        if(t%10==0)say(p,h?"缺齿！站起来，贴近铁笼门！":"就是现在，松开潜行！",true);
        if(p.m_6144_()||h&&p.m_20275_(17.5,28,34.5)>4.5)return;
        int stage=h?5:6;
        windup=-1;put(p,STAGE,stage);
        miners(p.m_284548_(),true);
        say(p,h?"铁匠喊：“我早松手了！”老六拄着撬棍出来了。":"你解开束带，那只手终于松开。老六递来水壶。",false);
        say(p,Notices.cage(stage),false);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void speak(PlayerInteractEvent.EntityInteract event){
        if(!(event.getTarget() instanceof Villager v)||!inside(v.m_9236_()))return;
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
        if(!(event.getEntity() instanceof ServerPlayer p)||event.getHand()!=InteractionHand.MAIN_HAND||p.m_5833_()
            ||p.m_20280_(v)>25||!p.m_142582_(v))return;
        int s=get(p,STAGE);
        if(!v.m_19880_().contains(WORKER)){say(p,Notices.smith(s),false);return;}
        if(s==5||s==6){
            put(p,STAGE,s+2);put(p,ORE,get(p,ORE)+3);p.m_6756_(35);
            say(p,"老六：“到！”纸上那声咳嗽断了。\n“那张纸拿去给你家那位看看。她认得先生的字。”\n支线完成 · 矿心 +3，经验 +35。回家拿指南针潜行点床读信。",false);
        }else say(p,s>=7?"老六：“这回上去，我得站在门口，看着他们一个个过。”":"老六：“先把那只绞盘卡住！每响一声，它就往上提一齿。”",false);
    }
    Mob summon(ServerPlayer p,EntityType<? extends Mob> type,String name,double dx,double dz,boolean main){
        ServerLevel l=p.m_284548_();
        Mob mob=Objects.requireNonNull(type.m_20615_(l));
        mob.m_6034_(dx+0.5,floor((int)dz),dz+0.5);
        mob.m_6593_(net.minecraft.network.chat.Component.m_237113_(name));mob.m_20340_(true);
        mob.m_20049_(ENEMY);mob.m_21530_();mob.m_21553_(false);
        int tier=Math.min(get(p,CLEAR),6);
        var hp=mob.m_21051_(net.minecraft.world.entity.ai.attributes.Attributes.f_22276_);
        hp.m_22100_(main?56+6*tier:14+2*room+2*tier);
        mob.m_21153_(mob.m_21233_());
        if(type!=EntityType.f_20479_){
            mob.m_8061_(EquipmentSlot.MAINHAND,item(main?"minecraft:iron_axe":type==EntityType.f_20524_?"minecraft:bow":"minecraft:stone_pickaxe",1));
            mob.m_21409_(EquipmentSlot.MAINHAND,0);
        }
        if(main){
            mob.m_8061_(EquipmentSlot.HEAD,item("minecraft:golden_helmet",1));
            mob.m_21409_(EquipmentSlot.HEAD,0);
            mob.m_146915_(true);
        }
        if(!l.m_7967_(mob))return null;
        wave.add(mob);mob.m_6710_(p);return mob;
    }
    void begin(ServerPlayer p,int r){
        round.reset();hideBoss();
        room=r;wave.clear();called=false;age=0;
        boolean alt=(get(p,SEED)&(1<<r))!=0;
        if(r==0){
            summon(p,EntityType.f_20458_,"塌方的矿奴",-2,18,false);
            summon(p,alt?EntityType.f_20479_:EntityType.f_20501_,"坑道伏兵",2,18,false);
            say(p,"一号采场 · 断轨",false);
        }else if(r==1){
            summon(p,EntityType.f_20524_,"巡夜弓手",0,37,false);
            summon(p,alt?EntityType.f_20479_:EntityType.f_20458_,"押运人",-2,34,false);
            summon(p,EntityType.f_20501_,"押运人",2,34,false);
            say(p,"二号采场 · 断绳",false);
        }else{
            boss=summon(p,EntityType.f_20458_,"§6铸钟矿监 · 沉锤",0,54,true);
            if(boss!=null){
                health.m_142711_(boss.m_21223_()/boss.m_21233_());
                health.m_6543_(p);
                say(p,"矿监：“六个名字，六个勾。你还下来找谁？”",false);
            }
        }
        if(wave.isEmpty()){room=-1;say(p,"守卫未能出现，请退出后重试。",true);}
    }
    void slam(ServerPlayer p){
        if(boss==null)return;
        if(!boss.m_6084_()){hideBoss();return;}
        // 若后续监听器救活了矿监，先前的死亡快照无效。
        round.reset();
        health.m_142711_(boss.m_21223_()/boss.m_21233_());
        ++age;
        boolean half=boss.m_21223_()<=boss.m_21233_()/2;
        if(half&&!called){
            called=true;
            summon(p,EntityType.f_20479_,"裂隙蛛",-3,55,false);
            summon(p,EntityType.f_20479_,"裂隙蛛",3,55,false);
            say(p,"矿监砸断了梁柱，裂隙里爬出两只蜘蛛。",false);
        }
        // 过半血仍立即召蛛，已经预警的这一锤不变。
        if(QuarryRound.warning(age)){
            pending=QuarryRound.warn(p.m_20185_(),p.m_20189_(),half);
            p.m_6330_(net.minecraft.sounds.SoundEvents.f_11668_,net.minecraft.sounds.SoundSource.HOSTILE,0.42F,0.68F);
        }
        var hit=pending;
        if(hit==null)return;
        boolean impact=QuarryRound.impact(age);
        if(!impact)setSignal(SlamSignal.detect(hit,p.m_20185_(),p.m_20189_()));
        if(age%4==2)for(int angle=0;angle<24;angle++){
            double a=angle*Math.PI/12;
            double x=hit.x()+hit.radius()*Math.cos(a),z=hit.z()+hit.radius()*Math.sin(a);
            p.m_284548_().m_8767_(ParticleTypes.f_123744_,x,floor((int)Math.floor(z))+.18,z,1,0,0.04,0,0);
        }
        if(impact){
            clearSlam();
            p.m_284548_().m_8767_(ParticleTypes.f_123796_,hit.x(),floor((int)Math.floor(hit.z()))+.3,hit.z(),42,1.4,0.25,1.4,0.05);
            if(hit.hits(p.m_20185_(),p.m_20189_()))p.m_6469_(p.m_269291_().m_269333_(boss),hit.damage());
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=false)
    public static void foremanDeath(LivingDeathEvent e){
        // 责任玩家可来自箭矢或战技。仅认本人这一场的矿监实体。
        if(!e.getEntity().m_19880_().contains(ENEMY))return;
        Entity killer=e.getSource().m_7639_();
        // 誓盾余烬的最后一跳无直接来源，只补认原版归功的持续燃烧。
        if(killer==null&&e.getSource().m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268468_))
            killer=e.getEntity().m_21232_();
        if(!(killer instanceof ServerPlayer p))return;
        Quarry q=rounds.get(p.m_20148_());
        if(q==null||q.room!=2||get(p,PHASE)!=5)return;
        var victim=e.getEntity();
        boolean owner=inside(p.m_9236_())&&victim.m_9236_()==p.m_9236_()
                &&!p.m_7307_(victim)&&!victim.m_7307_(p);
        if(q.round.accepts(q.boss==victim,owner,p.m_6084_()&&!p.m_5833_()&&!p.m_7500_()))
            q.round.record(QuarryProof.active(p));
    }
    void update(ServerPlayer p){
        int phase=get(p,PHASE),z=p.m_146907_();
        ServerLevel l=p.m_284548_();
        if(!checked&&z>=26){
            miners(l,get(p,STAGE)>=5);checked=true;
        }
        boolean operating=windup>=0;
        rescue(p);
        if(phase<1||phase>6)return;
        if(phase%2==0){
            if(l.m_46467_()%12==0){
                var pos=REWARD[phase/2-1];
                l.m_8767_(ParticleTypes.f_175830_,0.5,pos.m_123342_()+1.4,pos.m_123343_()+0.5,10,0.25,0.3,0.25,0.02);
            }
            // 只让出例行提醒占用的动作栏，声光演示和绞盘提示不被覆盖。
            if(l.m_46467_()%50==0&&!operating){
                String notice=Notices.reward(phase,CopperGallery.busy(p));
                if(notice!=null)say(p,notice,true);
            }
            return;
        }
        int i=(phase-1)/2;
        if(room<0){
            if(z<11+17*i)return;
            if(l.m_46791_()==Difficulty.PEACEFUL){if(l.m_46467_()%60==0)say(p,"和平难度无法挑战，潜行空手点灯笼离开。",true);return;}
            // 再次进入时清掉上次异常退出留下的任务怪，只在开战时查一次。
            List<Entity> stale=new ArrayList<>();
            for(Entity e:l.m_8583_())if(e!=null&&e.m_19880_().contains(ENEMY))stale.add(e);
            stale.forEach(Entity::m_146870_);
            begin(p,i);return;
        }
        if(wave.stream().anyMatch(m->m.m_213877_()&&m.m_21223_()>0)){
            round.reset();hideBoss();
            wave.stream().filter(Entity::m_6084_).forEach(Entity::m_146870_);
            room=-1;wave.clear();return;
        }
        if(wave.stream().anyMatch(Entity::m_6084_)){
            slam(p);
            if(l.m_46467_()%40==0){
                for(Mob mob:wave)if(mob.m_6084_()){
                    if(mob.m_20275_(0,30,16+i*17)>225)mob.m_6021_(0.5,floor(16+i*17),16.5+i*17);
                    mob.m_6710_(p);
                }
                if(boss==null)say(p,"守卫 "+wave.stream().filter(Entity::m_6084_).count()+"   矿心 "+get(p,ORE),true);
            }
            return;
        }
        hideBoss();room=-1;wave.clear();
        int ore=i==2?5:i+1,xp=i==2?80:15+10*i;
        put(p,PHASE,phase+1);put(p,ORE,get(p,ORE)+ore);p.m_6756_(xp);
        if(i==2){
            put(p,CLEAR,get(p,CLEAR)+1);
            QuarryProof.finish(p,round.finish());
        }
        var supply=item(new String[]{"minecraft:raw_iron","minecraft:gold_ingot","minecraft:diamond"}[i],i==2?1:2);
        if(!p.m_150109_().m_36054_(supply)&&!supply.m_41619_())p.m_36176_(supply,false);
        say(p,"清场 · 矿心 +"+ore+"，经验 +"+xp+"。右击尽头的镶金黑石。",false);
    }
    @SubscribeEvent public static void recover(LivingDeathEvent e){
        if(e.getSource().m_7639_() instanceof ServerPlayer p && has(p,1)&&e.getEntity().m_19880_().contains(ENEMY))p.m_5634_(3);
    }
    @SubscribeEvent public static void armor(LivingHurtEvent e){
        if(e.getEntity() instanceof ServerPlayer p &&has(p,2)&&e.getSource().m_7639_() instanceof Monster)e.setAmount(e.getAmount()*0.75F);
    }
}
