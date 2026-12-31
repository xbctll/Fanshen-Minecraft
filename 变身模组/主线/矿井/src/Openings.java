package fanshen.mine;

import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 冰盾朝下。只处理本包武器的判定，投射物和其他模组仍使用原首领的碰撞。
 * 破冰后追击，三种攻击可以互相衔接。只保存当前目标，不永久叠伤。 */
@Mod.EventBusSubscriber(modid="fanshen_mine")
public final class Openings {
    enum Move { BLADE, ARC, BORROW, ARROW }
    record Chain(UUID enemy,Move move,long tick,long spent){}
    static final Map<UUID,Chain> recent=new HashMap<>();
    static final Map<UUID,Long> notices=new HashMap<>();
    static float ice(double height,double radius){
        if(height<=1.75||radius>=height*.96)return 1;
        if(radius<height*.54)return .24F;
        return .6F;
    }
    static float bonus(Move old,Move next,long elapsed,long lock){
        if(old==next||elapsed<3||elapsed>64||lock<45)return 0;
        if(old==Move.BORROW&&next==Move.BLADE)return 5;
        if(old==Move.BLADE||next==Move.BLADE)return 3;
        return 2;
    }
    static Move move(LivingHurtEvent event,ServerPlayer player){
        var s=event.getSource();
        if(s.m_7640_() instanceof Projectile)return Move.ARROW;
        if(s.m_7640_()!=player)return null;
        if(s.m_276093_(DamageTypes.f_268464_))return Move.BLADE;
        if(s.m_276093_(DamageTypes.f_268566_))return Move.BORROW;
        var data=JourneyData.data(player);
        if(s.m_276093_(DamageTypes.f_268530_)&&data.m_128451_(JourneyData.STYLE)==2&&
            data.m_128454_(JourneyData.P+"nextSpell")>player.m_9236_().m_46467_())return Move.ARC;
        return null;
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void strike(LivingHurtEvent e){
        if(!(e.getSource().m_7639_() instanceof ServerPlayer p)||p.m_5833_()||!(e.getEntity() instanceof Mob m)||!(m instanceof Enemy)||
            e.getAmount()<=0||p.m_7307_(m)||m.m_7307_(p))return;
        Move now=move(e,p);if(now==null)return;
        long tick=p.m_9236_().m_46467_();UUID id=p.m_20148_();
        if(now==Move.ARC&&p.m_21205_().m_150930_(net.minecraft.world.item.Items.f_151049_)){
            var tag=JourneyData.data(p);tag.m_128405_(Trails.KEY+"arc",1);
        }
        if(now==Move.ARC&&"twilightforest:snow_queen".equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(m.m_6095_())))){
            double dx=m.m_20185_()-p.m_20185_(),dz=m.m_20189_()-p.m_20189_();
            float ratio=ice(m.m_20186_()-p.m_20186_(),Math.hypot(dx,dz));
            if(ratio<1){
                e.setAmount(e.getAmount()*ratio);
                if(tick-notices.getOrDefault(id,-100L)>53){
                    notices.put(id,tick);p.m_5661_(Component.m_237113_("§b打在冰盾上了。横移几步，瞄准她的肩。"),false);
                    p.m_6330_(SoundEvents.f_12316_,SoundSource.HOSTILE,.5f,.7f);
                }
                p.m_284548_().m_8767_(ParticleTypes.f_175821_,m.m_20185_(),m.m_20186_()-.5,m.m_20189_(),11,.55,.1,.55,.025);
                return;
            }
        }
        if(m instanceof EndWyrm)return;
        Chain prior=recent.get(id);boolean same=prior!=null&&prior.enemy.equals(m.m_20148_());
        long last=prior==null?-100:prior.spent;
        float add=same?bonus(prior.move,now,tick-prior.tick,tick-last):0;
        if(add>0){
            if(add==5&&p.m_21223_()<p.m_21233_())p.m_5634_(1);
            last=tick;e.setAmount(e.getAmount()+add);
            p.m_6330_(SoundEvents.f_12316_,SoundSource.PLAYERS,.58f,1.31f);
            p.m_284548_().m_8767_(ParticleTypes.f_175830_,m.m_20185_(),m.m_20186_()+.9,m.m_20189_(),9,.38,.35,.38,.03);
            String text=add==5?"借势斩":add==3?"换手追击":"交错";
            p.m_5661_(Component.m_237113_("§6"+text+"  §f+"+(int)add),true);
        }
        recent.put(id,new Chain(m.m_20148_(),now,tick,last));
    }
    static void clear(UUID id){recent.remove(id);notices.remove(id);}
    @SubscribeEvent public static void death(LivingDeathEvent e){if(e.getEntity() instanceof ServerPlayer p)clear(p.m_20148_());}
    @SubscribeEvent public static void exit(PlayerEvent.PlayerLoggedOutEvent e){clear(e.getEntity().m_20148_());}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){clear(e.getEntity().m_20148_());}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){recent.clear();notices.clear();}
    private Openings(){}
}
