package fanshen;

import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static fanshen.WildBook.*;

@Mod.EventBusSubscriber(modid="fanshen")
public final class BeastArts {
    private static final UUID BONUS=UUID.fromString("0f129a31-381a-40c6-8079-95abe8cba943");
    record Hunt(UUID target,long until,long last,int hits){}
    static final Map<UUID,Hunt> hunts=new HashMap<>();
    static void resetCombo(ServerPlayer p){hunts.remove(p.m_20148_());MirrorGuard.until.remove(p.m_20148_());}
    static void refresh(ServerPlayer p){
        Species worn=WildBook.slot(p);
        char ability=worn!=null&&FleshRules.account(Kin.read(p),Loadout.read(p),worn).preview()?worn.trait():' ';
        for(Attribute a:List.of(Attributes.f_22276_,Attributes.f_22279_,Attributes.f_22281_,Attributes.f_22284_,Attributes.f_22278_)){
            var obj=p.m_21051_(a);
            if(obj!=null&&obj.m_22111_(BONUS)!=null)obj.m_22120_(BONUS);
        }
        switch(ability){
            case '血' -> add(p,Attributes.f_22276_,2);
            case '捷' -> add(p,Attributes.f_22279_,.08);
            case '刃' -> add(p,Attributes.f_22281_,1);
            case '甲' -> add(p,Attributes.f_22284_,2);
            case '稳' -> add(p,Attributes.f_22278_,.16);
        }
        switch(ability){
            case '血' -> add(p,Attributes.f_22279_,-.04);
            case '稳' -> add(p,Attributes.f_22279_,-.02);
            case '甲' -> add(p,Attributes.f_22279_,-.03);
            case '刃','捷' -> add(p,Attributes.f_22284_,-1);
        }
        if(p.m_21223_()>p.m_21233_())p.m_21153_(p.m_21233_());
    }
    static void add(ServerPlayer p,Attribute a,double n){
        var obj=p.m_21051_(a);
        if(obj==null)return;
        var modifier=new AttributeModifier(BONUS,"fanshen.species",n,a==Attributes.f_22279_?AttributeModifier.Operation.MULTIPLY_BASE:AttributeModifier.Operation.ADDITION);
        if(a==Attributes.f_22276_)obj.m_22125_(modifier);else obj.m_22118_(modifier);
    }
    static void passive(ServerPlayer p){
        var v=views.get(p.m_20148_());
        if(v==null||v.slot()==null||p.m_5833_())return;
        if(!FleshRules.account(Kin.read(p),Loadout.read(p),v.slot()).preview())return;
        switch(v.slot().trait()){
            case '毒' -> {if(p.m_21023_(MobEffects.f_19614_))p.m_21195_(MobEffects.f_19614_);}
            case '眼' -> effect(p,MobEffects.f_19611_,230,0);
            case '翎' -> {if(!p.m_6144_()&&!p.m_20096_())effect(p,MobEffects.f_19591_,30,0);}
            case '鳃' -> {if(p.m_20069_())effect(p,MobEffects.f_19608_,50,0);}
            case '火' -> effect(p,MobEffects.f_19607_,45,0);
            case '跳' -> effect(p,MobEffects.f_19603_,45,0);
            case '采' -> effect(p,MobEffects.f_19598_,45,0);
        }
    }
    private static void effect(LivingEntity e,MobEffect fx,int ticks,int amp){
        e.m_7292_(new MobEffectInstance(fx,ticks,amp,false,false,true));
    }
    static boolean valid(ServerPlayer p,Mob m){
        // 幻影骑士和恶魂属于 Enemy，但并不继承 Monster。中立生物只在攻击本人时参与。
        return m instanceof Enemy&&m.m_6084_()&&!m.m_20147_()&&(!(m instanceof NeutralMob)||m.m_5448_()==p)&&m.m_6095_()!=EntityType.f_20511_
            && !p.m_7307_(m)&&!m.m_7307_(p)&&p.m_142582_(m)&&m.m_6095_()!=Optional.ofNullable(current(p.m_20148_())).map(Species::type).orElse(null);
    }
    @SubscribeEvent public static void follow(LivingDamageEvent e){
        if(e.getAmount()<=0||!(e.getSource().m_7640_() instanceof ServerPlayer p)||!(e.getEntity() instanceof Mob mob)
            ||!e.getSource().m_276093_(DamageTypes.f_268464_))return;
        Hunt h=hunts.get(p.m_20148_());
        if(h==null)return;
        long now=p.m_9236_().m_46467_();
        if(now>h.until){resetCombo(p);return;}
        if(h.last>=now||!h.target.equals(mob.m_20148_())||!valid(p,mob))return;
        e.setAmount(e.getAmount()+2F);
        if(h.hits==1)resetCombo(p);
        else hunts.put(p.m_20148_(),new Hunt(h.target,h.until,now,1));
        p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.4f,1.14f);
    }
    static void cast(ServerPlayer p){
        UUID who=p.m_20148_();boolean borrowed=Morph.human(p);
        Species s=borrowed?Harvest.art(who):current(who);
        if(s==null){note(p,"先化形，或在人形装配同种生物的两种不同部位。");return;}
        int cooldown=borrowed?s.cooldown()*3/2:s.cooldown();
        long now=p.m_9236_().m_46467_();
        if(data(p).m_128454_(PREFIX+"ready")>now)return;
        char kind=s.move();
        boolean self="隐佑疗潮".indexOf(kind)>=0;
        double range=switch(kind){case '射'->12;case '电','鸣'->8;case '缚','霜','毒','猎'->6;case '噬','跃'->3.6;default->4.6;};
        boolean radial="鸣震羽爆霜".indexOf(kind)>=0;
        if(s.id().equals("twilightforest:hydra"))range=10;
        if(s.id().equals("twilightforest:ur_ghast"))range=9;
        SegmentAim.Hit segment=null;
        List<Mob> enemies=new ArrayList<>();
        if(!self){
            for(var m:p.m_9236_().m_45976_(Mob.class,p.m_20191_().m_82400_(range))){
                if(p.m_20280_(m)>range*range||!valid(p,m))continue;
                if(m instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon||"twilightforest:hydra".equals(String.valueOf(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(m.m_6095_()))))continue;
                double facing=p.m_20154_().m_82526_(m.m_146892_().m_82546_(p.m_146892_()).m_82541_());
                if(!radial&&facing<(kind=='射'?.93:.30))continue;
                enemies.add(m);
            }
            enemies.sort(Comparator.comparingDouble(p::m_20280_));
            if(enemies.isEmpty())segment=SegmentAim.aim(p,range);
            if(segment!=null&&segment.part()==null)segment=null;
            if(enemies.isEmpty()&&segment==null&&!MirrorGuard.isLich(s)){p.m_5661_(Component.m_237113_("准星朝向附近可见的异族敌怪"),true);return;}
        }
        var t=data(p);t.m_128356_(PREFIX+"ready",now+cooldown);
        String metric=PREFIX+(borrowed?"borrowed":"casts");
        t.m_128405_(metric,t.m_128451_(metric)+1);
        String use="fanshen.trails."+(borrowed?"borrow.":"form.")+s.id();
        t.m_128405_(use,t.m_128451_(use)+1);
        store(p,t);
        // 先报招式。随后的伤害事件若触发破绽追击或打断，动作栏保留实际结果。
        p.m_5661_(Component.m_237113_("§6"+s.art()+" · "+MirrorGuard.hint(s)),true);
        CrownArts.begin(p,s,enemies);
        if(segment!=null){
            SegmentAim.beam(p,segment,kind=='焰',kind=='电');
            boolean hit=segment.part().m_6469_(p.m_269291_().m_269333_(p),"噬震跃爆".indexOf(kind)>=0?7:5);
            if(hit&&kind=='噬')p.m_5634_(2);
        }
        flashes.start(who,borrowed?null:s.id(),now);
        views.computeIfPresent(who,(key,v)->new View(v.entries(),v.active(),v.slot(),v.count(),v.seals(),now+cooldown));
        if(MirrorGuard.isLich(s))MirrorGuard.raise(p);
        int count=0,limit=switch(kind){case '猎','噬','跃' -> 1;case '电','射','冲' -> 3;default -> 5;};
        for(Mob m:enemies){
            if(++count>limit)break;
            double force=0;float power=3;
            switch(kind){
                case '猎' -> {hunts.put(who,new Hunt(m.m_20148_(),now+70,now,2));effect(m,MobEffects.f_19619_,70,0);}
                case '噬' -> power=5;
                case '缚' -> effect(m,MobEffects.f_19597_,60,4);
                case '冲' -> {power=4;force=1.4;}
                case '跃' -> {power=5;force=1.1;}
                case '羽' -> {power=2;force=1;}
                case '震' -> {power=5;force=.5;}
                case '焰' -> m.m_20254_(3);
                case '霜' -> {effect(m,MobEffects.f_19597_,70,2);effect(m,MobEffects.f_19613_,70,0);}
                case '毒' -> {effect(m,MobEffects.f_19614_,75,0);effect(m,MobEffects.f_19613_,70,0);}
                case '电' -> power=5;
                case '射' -> power=4;
                case '鸣' -> {effect(m,MobEffects.f_19619_,120,0);effect(m,MobEffects.f_19613_,90,0);power=1;}
                case '爆' -> {power=5;force=.9;}
            }
            power=CrownArts.focus(p,s,m,power);
            // 独立技能伤害不递归计入普通近战连击。
            if(m.m_6469_(p.m_269291_().m_269333_(p),power)&&kind=='噬')p.m_5634_(2);
            if(force>0)m.m_147240_(force,p.m_20185_()-m.m_20185_(),p.m_20189_()-m.m_20189_());
            if(kind=='震')m.m_5997_(0,.36,0);
            SimpleParticleType particle=switch(kind){case '焰'->ParticleTypes.f_123744_;case '电','猎'->ParticleTypes.f_175830_;case '霜'->ParticleTypes.f_175821_;default->ParticleTypes.f_123797_;};
            var l=p.m_284548_();
            if(!radial){
                var d=m.m_146892_().m_82546_(p.m_146892_());
                for(int i=1;i<=7;i++)l.m_8767_(particle,p.m_20185_()+i*d.f_82479_/8,p.m_146892_().f_82480_+i*d.f_82480_/8,p.m_20189_()+i*d.f_82481_/8,1,.03,.03,.03,.01);
            }
            l.m_8767_(particle,m.m_20185_(),m.m_20186_()+.8,m.m_20189_(),10,.28,.3,.28,.08);
        }
        switch(kind){
            case '佑' -> {effect(p,MobEffects.f_19606_,90,0);effect(p,MobEffects.f_19617_,100,0);}
            case '潮' -> {effect(p,MobEffects.f_19593_,180,0);effect(p,MobEffects.f_19608_,200,0);if(p.m_20069_())p.m_5634_(3);}
            case '疗' -> {p.m_21195_(MobEffects.f_19614_);effect(p,MobEffects.f_19605_,90,1);}
            case '隐' -> {effect(p,MobEffects.f_19609_,80,0);effect(p,MobEffects.f_19596_,80,1);}
            case '跃' -> effect(p,MobEffects.f_19603_,60,1);
            case '羽' -> effect(p,MobEffects.f_19591_,90,0);
        }
        if(radial||self)p.m_284548_().m_8767_(self?ParticleTypes.f_123809_:ParticleTypes.f_123796_,p.m_20185_(),p.m_20186_()+.4,p.m_20189_(),28,.9,.35,.9,.13);
        p.m_6330_(radial?SoundEvents.f_12057_:self?SoundEvents.f_11871_:SoundEvents.f_12317_,SoundSource.PLAYERS,.65F,radial?.77F:1.18F);
    }
}
