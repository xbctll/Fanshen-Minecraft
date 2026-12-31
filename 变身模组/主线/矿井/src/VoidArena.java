package fanshen.mine;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static fanshen.mine.Mine.get;
import static fanshen.mine.Mine.put;
import static fanshen.mine.JourneyData.P;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class VoidArena {
    static final ResourceKey<Level> WORLD=ResourceKey.m_135785_(Registries.f_256858_,new ResourceLocation("fanshen_mine:terminus"));
    static final String WAY=P+"summit",WIN=P+"victory",BITES=P+"bites",PACT=P+"pact",WORM=P+"worm";
    static final String HOST=P+"master";
    static final Map<UUID,Duel> fights=new HashMap<>();
    record Sky(boolean flesh,int mask,long start){}
    static final Map<UUID,Sky> skies=new java.util.concurrent.ConcurrentHashMap<>();
    static boolean here(Level l){return l.m_46472_()==WORLD;}
    static boolean owned(ServerPlayer p,EndWyrm dragon){
        Duel duel=fights.get(p.m_20148_());
        return duel!=null&&duel.dragon==dragon;
    }
    static float bonus(ServerPlayer p){
        Duel d=fights.get(p.m_20148_());
        return d==null||!d.flesh?1:1+RealmLegacy.power(d.lit,d.oaths)/100f;
    }
    static void tell(ServerPlayer p,String s){p.m_5661_(Component.m_237113_("§6终焉星庭 §r"+s),false);}
    static void hint(ServerPlayer p,String s){p.m_5661_(Component.m_237113_(s),true);}
    static boolean worm(Entity e){
        if(!"alexsmobs:void_worm".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.m_6095_()))))return false;
        try{return !Boolean.TRUE.equals(e.getClass().getMethod("isSplitter").invoke(e));}
        catch(ReflectiveOperationException ex){return false;}
    }

    static void tame(ServerPlayer p){
        if(p.m_9236_().m_46472_()!=Level.f_46430_||p.m_5833_()||!p.m_6084_())return;
        if(get(p,PACT)>0){hint(p,"你已经有一位裂界同伴。");return;}
        var stack=p.m_21205_();
        if(!stack.m_150930_(Items.f_42730_)||stack.m_41613_()<4){hint(p,"每次献上 4 枚紫颂果，需三次。");return;}
        long now=p.m_9236_().m_46467_();
        var data=JourneyData.data(p);
        if(now<data.m_128454_(P+"feed"))return;
        Mob head=null;
        for(Mob m:p.m_9236_().m_45976_(Mob.class,p.m_20191_().m_82400_(16))){
            if(!worm(m)||!m.m_6084_()||p.m_20280_(m)>256||!p.m_142582_(m))continue;
            if(head==null||p.m_20280_(head)>p.m_20280_(m))head=m;
        }
        if(head==null){hint(p,"靠近十六格内看得见的虚空蠕虫头部。");return;}
        if(!p.m_7500_())stack.m_41774_(4);
        String id=head.m_20148_().toString();
        int feeds=id.equals(data.m_128461_(P+"bond"))?get(p,BITES)+1:1;
        data.m_128359_(P+"bond",id);data.m_128405_(BITES,feeds);data.m_128356_(P+"feed",now+60);
        if(feeds>=3){
            data.m_128405_(PACT,1);head.getPersistentData().m_128359_(HOST,p.m_20148_().toString());head.m_6710_(null);
            tell(p,"蠕虫在你掌心留下环印。回主世界，在哭泣黑曜石上开启星门。");
        }else tell(p,"同一只虚空蠕虫 · "+feeds+"/3，三秒后继续。");
        JourneyData.save(p,data);
        p.m_284548_().m_8767_(ParticleTypes.f_123750_,head.m_20185_(),head.m_20186_()+1,head.m_20189_(),9,1,1,1,.16);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void offer(PlayerInteractEvent.RightClickItem e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!e.getEntity().m_6144_()||e.getLevel().m_46472_()!=Level.f_46430_||!e.getItemStack().m_150930_(Items.f_42730_))return;
        e.setCancellationResult(InteractionResult.SUCCESS);e.setCanceled(true);
        if(e.getEntity() instanceof ServerPlayer p)tame(p);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void feed(PlayerInteractEvent.EntityInteract e){
        if(e.getHand()!=InteractionHand.MAIN_HAND||!e.getEntity().m_6144_()||!worm(e.getTarget())||!e.getItemStack().m_150930_(Items.f_42730_))return;
        e.setCancellationResult(InteractionResult.SUCCESS);e.setCanceled(true);
        if(e.getEntity() instanceof ServerPlayer p)tame(p);
    }
    @SubscribeEvent public static void peace(LivingAttackEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getSource().m_7639_() instanceof Mob m&&worm(m)
            &&p.m_20148_().toString().equals(m.getPersistentData().m_128461_(HOST))){
            e.setCanceled(true);if(m.m_5448_()==p)m.m_6710_(null);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void portal(PlayerInteractEvent.RightClickBlock e){
        var user=e.getEntity();
        if(!user.m_6144_()||user.m_5833_()||e.getHand()!=InteractionHand.MAIN_HAND||
             !e.getLevel().m_8055_(e.getPos()).m_60713_(Blocks.f_50723_))return;
        if(!here(e.getLevel())&&e.getLevel().m_46472_()!=Level.f_46428_)return;
        e.setCancellationResult(InteractionResult.SUCCESS);e.setCanceled(true);
        if(!(user instanceof ServerPlayer p)||!p.m_6084_())return;
        if(here(p.m_9236_())){exit(p);return;}
        boolean flesh=e.getItemStack().m_150930_(Items.f_42584_);
        if(!flesh&&!e.getItemStack().m_150930_(Items.f_151049_)){
            tell(p,"潜行点哭泣黑曜石 · 末影珍珠走肢体掠夺，紫水晶碎片走肉身成圣。入场不扣物。");return;
        }
        enter(p,flesh);
    }
    static void enter(ServerPlayer p,boolean flesh){
        if(p.m_20159_()||p.m_9236_().m_46472_()!=Level.f_46428_)return;
        if(!JourneyData.data(p).m_128471_(P+"done.47")){tell(p,"先完成远征图第八章的落龙和裂界前路。");return;}
        if(get(p,PACT)==0&&get(p,WORM)==0){tell(p,"在末地击杀虚空蠕虫本体，或潜行向同一蠕虫献三次紫颂果。");return;}
        if(!JourneyData.data(p).m_128471_(P+"done.56")){tell(p,"远征图 · 第九章百炼与第十章终焉，查看「两途」。");return;}
        var level=p.m_20194_().m_129880_(WORLD);
        if(level==null||level.m_46791_()==Difficulty.PEACEFUL||!level.m_6907_().isEmpty()){
            tell(p,"需要独立星庭、非和平难度，且场内没有其他玩家。");return;
        }
        StarCourt.build(level);
        var t=JourneyData.data(p);t.m_128356_(P+"origin",p.m_20183_().m_121878_());t.m_128405_(WAY,flesh?1:2);
        t.m_128405_(P+"entered",1);t.m_128405_(P+(flesh?"devour":"rally"),1);t.m_128405_(P+"fighting",1);
        JourneyData.save(p,t);
        Score.cue(p,"signal",.82F);
        p.m_8999_(level,.5,96,-15.5,0,-12);
        tell(p,(flesh?"肢体掠夺 · 踏入四角光印，吞噬位面强化自身。":"肉身成圣 · 踏入四角光印，唤来各界援军。")+
          "\n至少激活三处才能击破最后的皇鳞。空手潜行点中心哭泣黑曜石撤离。");
    }
    static void exit(ServerPlayer p){
        if(!here(p.m_9236_()))return;
        cleanup(p);
        var l=p.m_20194_().m_129783_();var t=JourneyData.data(p);
        var dest=t.m_128441_(P+"origin")?BlockPos.m_122022_(t.m_128454_(P+"origin")):l.m_220360_();
        int y=dest.m_123342_();
        if(!l.m_46859_(dest)||!l.m_46859_(dest.m_7494_())||!l.m_8055_(dest.m_7495_()).m_280555_())
            y=l.m_6924_(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,dest.m_123341_(),dest.m_123343_())+1;
        put(p,P+"fighting",0);
        p.m_8999_(l,dest.m_123341_()+.5,y,dest.m_123343_()+.5,0,0);
    }
    static void cleanup(ServerPlayer p){
        skies.remove(p.m_20148_());
        Duel q=fights.remove(p.m_20148_());
        if(q!=null){q.bar.m_7706_();if(q.dragon.m_6084_())q.dragon.m_146870_();q.dismiss();}
    }
    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)cleanup(p);}
    @SubscribeEvent public static void warp(PlayerEvent.PlayerChangedDimensionEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&!here(p.m_9236_()))cleanup(p);
    }
    @SubscribeEvent public static void shutdown(net.minecraftforge.event.server.ServerStoppedEvent e){fights.clear();skies.clear();}
    @SubscribeEvent public static void protect(net.minecraftforge.event.level.BlockEvent.BreakEvent e){
        if(here(e.getPlayer().m_9236_()))e.setCanceled(true);
    }
    @SubscribeEvent public static void place(net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent e){
        if(e.getLevel() instanceof ServerLevel l&&here(l))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void count(LivingDeathEvent e){
        if(e.getEntity() instanceof ServerPlayer p){cleanup(p);return;}
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        if(worm(e.getEntity())&&get(p,WORM)==0){
            put(p,WORM,1);tell(p,"已夺取裂界能力。完成落龙后可在主世界的哭泣黑曜石前撕开星门。");
        }
        Duel d=fights.get(p.m_20148_());
        if(d==null||d.dragon!=e.getEntity()||d.win)return;
        skies.remove(p.m_20148_());d.win=true;d.bar.m_7706_();d.dismiss();
        put(p,P+"fighting",0);put(p,WIN,1);
        int way=d.flesh?1:2;
        if((get(p,P+"wins")&way)==0){
            put(p,P+"wins",get(p,P+"wins")|way);
            put(p,BattleData.SEALS,get(p,BattleData.SEALS)+6);p.m_6756_(500);
        }
        p.m_284548_().m_8767_(ParticleTypes.f_123810_,.5,101,14.5,170,6,4,5,.28);
        Score.cue(p,"signal",1);
        tell(p,(d.flesh?"万界归于一身。":"诸天同举，凡躯成圣。")+" 龙皇已陨。潜行点场心哭泣黑曜石回家。");
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void scale(LivingDamageEvent e){
        if(!(e.getEntity() instanceof EndWyrm dragon)||!(e.getSource().m_7639_() instanceof ServerPlayer p))return;
        Duel d=fights.get(p.m_20148_());
        if(d==null||d.dragon!=dragon)return;
        if(Integer.bitCount(d.lit)<3&&dragon.m_21223_()-e.getAmount()<dragon.m_21233_()*.25F){
            e.setAmount(Math.max(0,dragon.m_21223_()-dragon.m_21233_()*.25F));
            hint(p,"§e皇鳞封锁 · 踏入至少三处星印");
        }
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.m_5833_()||!p.m_6084_()||!here(p.m_9236_()))return;
        if(p.m_20186_()<90||Math.hypot(p.m_20185_()-.5,p.m_20189_()-.5)>28){
            p.f_19789_=0;p.m_20334_(0,0,0);p.m_6021_(.5,96,-14.5);
        }
        if(get(p,P+"fighting")==0)return;
        if(p.m_284548_().m_46791_()==Difficulty.PEACEFUL){exit(p);return;}
        Duel d=fights.computeIfAbsent(p.m_20148_(),k->new Duel(p));d.tick(p);
    }
    static final class Duel {
        final EndWyrm dragon;
        final boolean flesh;
        final int oaths;
        final ServerBossEvent bar=new ServerBossEvent(Component.m_237113_("龙皇"),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.NOTCHED_10);
        int lit,age,phase;
        final List<Mob> allies=new ArrayList<>();
        boolean win;
        Duel(ServerPlayer p){
            flesh=get(p,WAY)==1;
            // 入场只读过去的战绩。本场仍须亲自点亮星印，重登不会累计加成。
            oaths=RealmLegacy.count(JourneyData.data(p),flesh);
            var l=p.m_284548_();
            // 从异常退出的测试副本重进时，仅回收本战的视觉化援军。
            var ghosts=new ArrayList<Entity>();
            for(var mob:l.m_8583_())if(mob!=null&&mob.m_19880_().contains("hexi.ancestor"))ghosts.add(mob);
            ghosts.forEach(Entity::m_146870_);
            dragon=new EndWyrm(EndWyrm.type(),l);dragon.m_7678_(.5,96,14.5,180,0);dragon.m_5616_(180);
            l.m_7967_(dragon);bar.m_6543_(p);
            skies.put(p.m_20148_(),new Sky(flesh,0,l.m_46467_()));
        }
        void dismiss(){for(var a:allies)if(a.m_6084_())a.m_146870_();allies.clear();}
        void anchor(ServerPlayer p,int i,double x,double z){
            var l=p.m_284548_();
            if((lit&(1<<i))!=0)return;
            if(age%12==0){
                l.m_8767_(flesh?ParticleTypes.f_123771_:ParticleTypes.f_123810_,x,97,z,6,.46,.65,.46,.02);
            }
            if(Math.hypot(p.m_20185_()-x,p.m_20189_()-z)>2.35||p.m_20186_()>99)return;
            lit|=1<<i;
            put(p,Trails.KEY+(flesh?"feast":"rally")+ChapterRoad.CORNERS.get(i),1);
            skies.put(p.m_20148_(),new Sky(flesh,lit,l.m_46467_()-age));
            int n=Integer.bitCount(lit);
            if(flesh){
                l.m_8767_(ParticleTypes.f_123789_,x,97,z,75,1.1,.8,1.1,.2);
                p.m_5634_(5);
                tell(p,"噬界 · "+n+"/4  力量 +"+RealmLegacy.power(lit,oaths)+"%，恢复 5 点生命。"+(n==1&&oaths>0?"  王印共鸣 ×"+oaths:""));
            }else{
                Mob ally=switch(i){
                    case 0 -> EntityType.f_20460_.m_20615_(l);
                    case 1 -> EntityType.f_20499_.m_20615_(l);
                    case 2 -> EntityType.f_217014_.m_20615_(l);
                    default -> EntityType.f_20492_.m_20615_(l);
                };
                if(ally!=null){
                    ally.m_20049_("hexi.ancestor");ally.m_21557_(true);ally.m_20331_(true);
                    ally.m_20242_(true);ally.m_20225_(true);ally.m_146915_(true);
                    ally.m_7678_(.5+1.6*(x-.5),97,.5+1.6*(z-.5),0,0);
                    ally.m_6593_(Component.m_237113_(new String[]{"城关守军","山林兽潮","星海灵群","万家灯火"}[i]));
                    ally.m_20340_(true);l.m_7967_(ally);allies.add(ally);
                }
                tell(p,"万灵应召 · "+n+"/4  诸界生灵开始合击。"+(n==1&&oaths>0?"  远军增援 · 合击 +"+oaths:""));
            }
            p.m_6330_(SoundEvents.f_11736_,SoundSource.PLAYERS,.55F,.8F+n*.12F);
        }
        void tick(ServerPlayer p){
            if(win)return;
            if(!dragon.m_6084_()||dragon.m_213877_()){tell(p,"星庭断开，返回主世界。");exit(p);return;}
            if(phase!=dragon.stage()){
                phase=dragon.stage();Score.cue(p,"roar",1.05f-.07f*phase);
                tell(p,switch(phase){case 1->"一相 · 持星";case 2->"二相 · 裂界";default->"三相 · 吞天";});
            }
            for(int i=0;i<4;i++)anchor(p,i,(i%2==0?-8.5:9.5),(i<2?-8.5:9.5));
            if(age%5==0){
                bar.m_142711_(dragon.m_21223_()/dragon.m_21233_());
                bar.m_6456_(Component.m_237113_("龙皇  "+(int)Math.ceil(dragon.m_21223_())+"  ·  "+(flesh?"噬界 ":"万灵 ")+Integer.bitCount(lit)+"/4"+(dragon.exposed()?"  俯首":"  皇鳞")));
                dragon.m_6034_(.5,96,14.5);dragon.m_20334_(0,0,0);
            }
            VoidMoves.tick(dragon,p,age++);
            if(!flesh&&!allies.isEmpty()&&age%60==0){
                for(Mob m:allies){
                    double x=m.m_20185_(),z=m.m_20189_();
                    for(int i=0;i<16;i++)p.m_284548_().m_8767_(ParticleTypes.f_123810_,
                        x+(.5-x)*i/16,98+3*Math.sin(i*Math.PI/16),z+(14.5-z)*i/16,1,.1,.1,.1,0);
                }
                dragon.m_6469_(p.m_269291_().m_269104_(p,p),RealmLegacy.volley(allies.size(),oaths));
            }
        }
    }
}
