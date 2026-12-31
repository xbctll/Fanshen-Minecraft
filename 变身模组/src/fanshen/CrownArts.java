package fanshen;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** 在原战技结算之后留下一个可以衔接走位或换刀的短窗口。 */
@Mod.EventBusSubscriber(modid="fanshen")
public final class CrownArts {
    record Strike(String art,double x,double y,double z,long start){}
    static final Map<UUID,Strike> hits=new HashMap<>();
    static final Map<UUID,Long> ambush=new HashMap<>();
    static final Map<UUID,LivingHurtEvent> checks=new HashMap<>();
    static final List<String> SIGILS=List.of("minecraft:drowned","minecraft:husk","minecraft:stray","minecraft:wither_skeleton","minecraft:enderman");
    static int rank(ServerPlayer p,Species s){
        int i=SIGILS.indexOf(s.id());
        return i>=0&&WildBook.data(p).m_128451_("fanshen.trails.d"+i+"loot")>0?i:-1;
    }
    static void buff(ServerPlayer p,MobEffect fx,int n,int amp){p.m_7292_(new MobEffectInstance(fx,n,amp,false,false,true));}
    static void begin(ServerPlayer p,Species s,List<Mob> enemies){
        var who=p.m_20148_();long now=p.m_9236_().m_46467_();
        switch(rank(p,s)){
            case 0->{buff(p,MobEffects.f_19608_,240,0);buff(p,MobEffects.f_19593_,160,0);}
            case 1->{buff(p,MobEffects.f_19606_,44,0);p.m_5634_(2);}
            case 2->{buff(p,MobEffects.f_19596_,60,1);buff(p,MobEffects.f_19591_,60,0);}
            case 3->{buff(p,MobEffects.f_19607_,160,0);p.m_21195_(MobEffects.f_19614_);}
            case 4->ambush.put(who,now+65);
        }
        if(s.id().equals("twilightforest:knight_phantom"))ambush.put(who,now+45);
        if(enemies.isEmpty())return;
        if(!Set.of("twilightforest:alpha_yeti","twilightforest:ur_ghast","twilightforest:hydra","twilightforest:snow_queen","twilightforest:minoshroom").contains(s.id()))return;
        Mob target=enemies.get(0);
        hits.put(who,new Strike(s.id(),target.m_20185_(),target.m_20186_(),target.m_20189_(),now));
    }
    static float focus(ServerPlayer p,Species s,Mob m,float power){
        int tier=rank(p,s);
        if(tier==0&&p.m_20069_())return power+3;
        if(tier==2)m.m_7292_(new MobEffectInstance(MobEffects.f_19597_,54,5));
        if(tier==3)m.m_20254_(5);
        return power+(tier>=0?1:0);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||hits.isEmpty())return;
        UUID who=p.m_20148_();Strike s=hits.get(who);if(s==null)return;
        int n=(int)(p.m_9236_().m_46467_()-s.start());
        if(n>32||!p.m_6084_()||p.m_5833_()){hits.remove(who);return;}
        var l=p.m_284548_();boolean ice=s.art.endsWith("yeti")||s.art.endsWith("queen");
        boolean slam=s.art.endsWith("minoshroom");boolean breath=s.art.endsWith("hydra");
        int delay=slam?11:ice?15:12;
        if(n<delay){
            if(n%2!=0)return;
            double t=n/(double)delay;
            for(int j=0;j<12;j++){
                double a=j*Math.PI/6+t,r=2.6*(1-t*.5);
                l.m_8767_(ice?ParticleTypes.f_175821_:ParticleTypes.f_123744_,s.x+Math.sin(a)*r,s.y+(slam?.35:5.4*(1-t*t)),s.z+Math.cos(a)*r,1,.03,.05,.03,.01);
            }
            return;
        }
        if(n!=delay&&n!=delay+12)return;
        if(n>=delay+12||slam||s.art.endsWith("yeti"))hits.remove(who);
        double radius=slam?4.6:ice?3.5:3.1;
        double x=s.x,y=s.y,z=s.z;
        if(s.art.endsWith("queen")){x=p.m_20185_();y=p.m_20186_();z=p.m_20189_();radius=5;}
        int count=0;
        for(Mob m:l.m_45976_(Mob.class,new net.minecraft.world.phys.AABB(x-radius,y-1,z-radius,x+radius,y+4,z+radius))){
            if(m.m_20275_(x,y,z)>radius*radius||!BeastArts.valid(p,m)||p.m_20280_(m)>324)continue;
            if(m.m_6469_(p.m_269291_().m_269333_(p),slam?6:ice?5:4)){
                if(ice)m.m_7292_(new MobEffectInstance(MobEffects.f_19597_,48,5));
                else if(!slam)m.m_20254_(breath?6:3);
                if(slam)m.m_5997_(0,.55,0);
                if(++count>=5)break;
            }
        }
        for(int j=0;j<24;j++){
            double a=j*Math.PI/12;
            l.m_8767_(ice?ParticleTypes.f_175821_:ParticleTypes.f_123744_,x+Math.sin(a)*radius,y+.45,z+Math.cos(a)*radius,2,.08,.2,.08,.05);
        }
        p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.72f,ice?1.48f:.64f);
        if(count>0)p.m_5661_(Component.m_237113_("§b"+(ice?"霜裂":slam?"重震":"余焰")+"  §f命中 "+count),true);
    }
    @SubscribeEvent public static void ambush(LivingDamageEvent e){
        if(e.getAmount()<=0||!(e.getEntity() instanceof Enemy)||!(e.getSource().m_7640_() instanceof ServerPlayer p)||
            !e.getSource().m_276093_(net.minecraft.world.damagesource.DamageTypes.f_268464_))return;
        Long until=ambush.remove(p.m_20148_());if(until==null||p.m_9236_().m_46467_()>until)return;
        e.setAmount(e.getAmount()+6);
        p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.65f,1.22f);
    }
    @SubscribeEvent(priority=EventPriority.NORMAL) public static void prepare(LivingHurtEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&MirrorGuard.ready(p))checks.put(p.m_20148_(),e);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST,receiveCanceled=true) public static void finish(LivingHurtEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&checks.remove(p.m_20148_(),e)&&!MirrorGuard.until.containsKey(p.m_20148_())){
            var t=WildBook.data(p);String k="fanshen.trails.counter";t.m_128405_(k,t.m_128451_(k)+1);WildBook.store(p,t);
        }
    }
    static void clear(UUID id){hits.remove(id);checks.remove(id);ambush.remove(id);}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p.m_20148_());}
    @SubscribeEvent public static void exit(PlayerEvent.PlayerLoggedOutEvent e){clear(e.getEntity().m_20148_());}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){clear(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){hits.clear();checks.clear();ambush.clear();}
    private CrownArts(){}
}
