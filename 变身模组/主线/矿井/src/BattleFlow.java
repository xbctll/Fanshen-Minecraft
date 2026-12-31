package fanshen.mine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class BattleFlow {
    private static final Map<UUID,Tempo> flow=new HashMap<>();
    static final Map<UUID,Integer> steps=new ConcurrentHashMap<>();
    static final Map<UUID,State> visible=new ConcurrentHashMap<>();
    record State(int path,int meter,int chain,int step,int window,int recovery,int progress,long dodge,int direction,boolean show){}
    private static final Map<UUID,Integer> directions=new HashMap<>();
    static long now(ServerPlayer p){return p.m_9236_().m_46467_();}
    static Tempo state(ServerPlayer p){return flow.computeIfAbsent(p.m_20148_(),k->new Tempo());}
    static boolean busy(ServerPlayer p){return state(p).fresh(now(p));}
    static void clear(ServerPlayer p){
        UUID key=p.m_20148_();flow.remove(key);directions.remove(key);steps.remove(key);visible.remove(key);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}
    @SubscribeEvent public static void stopped(ServerStoppedEvent e){flow.clear();steps.clear();visible.clear();directions.clear();}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p);}

    private static void step(ServerPlayer p,Tempo t,long tick,int code){
        if(code<0||code>8||code==4||!p.m_20096_()||p.m_150110_().f_35935_||p.m_20159_()||p.m_20072_()||
                p.m_21255_()||p.m_6147_()||p.m_6144_()||p.m_6117_())return;
        int left=code/3-1,forward=code%3-1;
        double yaw=Math.toRadians(p.m_146908_()),scale=.85/Math.hypot(left,forward);
        double x=(left*Math.cos(yaw)-forward*Math.sin(yaw))*scale;
        double z=(forward*Math.cos(yaw)+left*Math.sin(yaw))*scale;
        // 不瞬移，由游戏做碰撞。脚下无落点时不发动。
        var l=p.m_284548_();
        for(double f:new double[]{.85,1.9}){
            var foot=net.minecraft.core.BlockPos.m_274561_(p.m_20185_()+x*f,p.m_20186_()-.15,p.m_20189_()+z*f);
            if(!l.m_8055_(foot).m_280555_()&&!l.m_8055_(foot.m_7495_()).m_280555_())return;
        }
        if(!t.step(tick))return;
        directions.put(p.m_20148_(),code);
        p.m_20334_(x,Math.min(0,p.m_20184_().f_82480_),z);
        p.f_8906_.m_9829_(new ClientboundSetEntityMotionPacket(p));
        p.m_6330_(SoundEvents.f_12317_,SoundSource.PLAYERS,.32f,1.6f);
        l.m_8624_(p,ParticleTypes.f_123796_,false,p.m_20185_(),p.m_20186_()+.14,p.m_20189_(),5,.18,.04,.18,.014);
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||!p.m_6084_())return;
        UUID key=p.m_20148_();
        if(p.m_5833_()){clear(p);return;}
        Tempo t=state(p);
        long tick=now(p);
        t.expire(tick);
        if(p.m_20142_())t.lastSprint=tick;
        Integer input=steps.remove(key);
        if(input!=null)step(p,t,tick,input);
        Combat c=Mine.fights.getOrDefault(key,Combat.IDLE);
        int path=Delve.path(p);
        if(tick-Math.max(t.lastThreat,t.lastStep)>Tempo.FADE+10&&c.until()<tick&&c.cooldown()<tick){
            visible.remove(key);return;
        }
        visible.put(key,new State(path,t.power,t.chain,(int)Math.max(0,t.lastStep+Tempo.STEP_CD-tick),
                (int)Math.max(0,c.until()-tick),(int)Math.max(0,c.cooldown()-tick),
                Mine.get(p,HuntBoard.STEPS),t.lastStep,directions.getOrDefault(key,4),Mine.get(p,BattleData.HIDE)==0));
    }

    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void dodge(LivingAttackEvent e){
        if(e.getAmount()<=0||!(e.getEntity() instanceof ServerPlayer p)||p.m_5833_()||
                !(e.getSource().m_7640_() instanceof Monster m)||m.m_7307_(p))return;
        Tempo t=state(p);
        long tick=now(p);
        t.lastThreat=tick;
        if(t.evade(tick)){
            e.setCanceled(true);
            p.m_5661_(Component.m_237113_("§b闪开"),true);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void guarded(ShieldBlockEvent e){
        if(e.getBlockedDamage()>0&&e.getEntity() instanceof ServerPlayer p&&e.getDamageSource().m_7640_() instanceof Monster)
            state(p).lastThreat=now(p);
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void connect(LivingDamageEvent e){
        if(!(e.getAmount()>0)||!(e.getEntity() instanceof Monster m)||!(e.getSource().m_7640_() instanceof ServerPlayer p)
            ||p.m_5833_()||m.m_7307_(p)||!e.getSource().m_276093_(DamageTypes.f_268464_))return;
        Tempo t=state(p);long tick=now(p);
        int path=Delve.path(p);
        Combat c=Mine.fights.get(p.m_20148_());
        boolean counter=c!=null&&c.bonus()>0;
        if(path!=7&&path!=8){t.lastThreat=tick;return;}
        if(p.m_20142_())t.lastSprint=tick;
        if(t.canSpend(tick)){
            t.spend(tick);
            if(path==7){
                e.setAmount(e.getAmount()+4);
                p.m_7292_(new MobEffectInstance(MobEffects.f_19606_,45,1));
                for(var other:p.m_9236_().m_45976_(Monster.class,m.m_20191_().m_82400_(3))){
                    if(other==m||other.m_7307_(p)||!other.m_6084_()||other.m_5448_()!=p||!p.m_142582_(other))continue;
                    other.m_147240_(.85,p.m_20185_()-other.m_20185_(),p.m_20189_()-other.m_20189_());
                }
            }else{
                e.setAmount(e.getAmount()+3);
                p.m_5634_(3);
                p.m_7292_(new MobEffectInstance(MobEffects.f_19596_,48,1));
            }
            p.m_5661_(Component.m_237113_(path==7?"§6破阵 · 震退援兵":"§c噬息 · 汲取生命"),true);
            p.m_284548_().m_8767_(path==7?ParticleTypes.f_175830_:ParticleTypes.f_123797_,
                    m.m_20185_(),m.m_20186_()+.9,m.m_20189_(),14,.46,.28,.46,.13);
        }
        int before=t.power;
        t.landed(tick,counter);
        if(before<3&&t.power==3)p.m_5661_(Component.m_237113_("§6蓄势已满 · 疾跑攻击释放"),true);
    }
}
